package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Fixed-timestep clutch & manual transmission physics engine tuned for tactile
 * thumb control: supports idle creeping, realistic bite-point balance on hills,
 * engine lugging/stalling, clutch thermal wear, and exam fault evaluation.
 */
class ClutchPhysicsEngine {

    companion object {
        const val BITE_ZONE_TOP = 0.38f     // closer to released
        const val BITE_ZONE_BOTTOM = 0.70f  // closer to floor
        const val SHIFT_CLUTCH_THRESHOLD = 0.68f
        const val IDLE_RPM = 860f
        const val SHUDDER_RPM = 740f
        const val STALL_RPM = 470f
        const val REDLINE_RPM = 5800f
        const val MAX_RPM = 6500f
        const val WHEEL_RADIUS_M = 0.31f
        const val GRAVITY = 9.81f
    }

    sealed interface Event {
        data object BiteEntered : Event
        data class Shudder(val intensity: Float) : Event
        data object ShiftClick : Event
        data object GearGrind : Event
        data object Stall : Event
        data object CrankStart : Event
        data object DockReached : Event
        data object ExamFinished : Event
    }

    private var lowRpmTimer = 0f
    private var overheatPenaltyAccum = 0f
    private var rollbackPenalized = false
    private var overshootPenalized = false
    private var secondStartPenalized = false
    private var missingUpshiftPenalized = false
    private var lastCueTimeMs = 0L
    private var wasInBiteZone = false
    private var peakForwardX = 0f
    private var rollbackStartRefX = 0f
    private var trackingRollback = false
    private var stopHoldTimer = 0f
    private var dockHoldTimer = 0f
    private var exhaustAccum = 0f
    private var crankTimer = 0f
    private var pitchVelocity = 0f
    private var cueIdCounter = 0L

    fun reset(stage: StageDefinition, audioEnabled: Boolean, hapticsEnabled: Boolean, practiceSlope: Float = 6f): DrivingUiState {
        lowRpmTimer = 0f
        overheatPenaltyAccum = 0f
        rollbackPenalized = false
        overshootPenalized = false
        secondStartPenalized = false
        missingUpshiftPenalized = false
        lastCueTimeMs = 0L
        wasInBiteZone = false
        peakForwardX = stage.startX
        rollbackStartRefX = stage.startX
        trackingRollback = false
        stopHoldTimer = 0f
        dockHoldTimer = 0f
        exhaustAccum = 0f
        crankTimer = 0f
        pitchVelocity = 0f
        val startSlope = if (stage.isPractice) practiceSlope else stage.slopeAt(stage.startX)
        return DrivingUiState(
            stage = stage,
            gear = Gear.NEUTRAL,
            handbrakeEngaged = stage.initialHandbrake,
            practiceSlopeDeg = practiceSlope,
            carX = stage.startX,
            slopeDeg = startSlope,
            rpm = IDLE_RPM,
            audioEnabled = audioEnabled,
            hapticsEnabled = hapticsEnabled,
            guidanceText = stage.primerHint.takeIf { it.isNotBlank() },
        )
    }

    fun clutchCouplingFromPressed(clutchPressed: Float): Float {
        // 1.0 pressed = 0 coupling; 0.74 starts engaging; 0.16 fully locked
        val raw = ((0.74f - clutchPressed) / (0.74f - 0.16f)).coerceIn(0f, 1f)
        return raw * raw * (3f - 2f * raw)
    }

    fun attemptShift(
        state: DrivingUiState,
        target: Gear,
        nowMs: Long,
    ): Pair<DrivingUiState, List<Event>> {
        if (state.isComplete || target == state.gear) return state to emptyList()
        // Neutral is always safe
        if (target == Gear.NEUTRAL) {
            return state.copy(gear = Gear.NEUTRAL) to listOf(Event.ShiftClick)
        }
        if (state.clutchPressed >= SHIFT_CLUTCH_THRESHOLD || state.isStalled) {
            val nextCue = if (target == Gear.FIRST && state.stage.dockMinX != null && !state.dockCompleted) {
                cue("Reverse into DOCK first!", CueTone.AMBER)
            } else if (target == Gear.SECOND && state.speedKmh < 11f && !state.stage.isPractice) {
                cue("Shift to 2nd above 12 km/h", CueTone.AMBER)
            } else {
                cue("Shifted to ${target.label}", CueTone.GOOD)
            }
            return state.copy(
                gear = target,
                activeCue = nextCue,
            ) to listOf(Event.ShiftClick)
        } else {
            val penalty = if (state.stage.isPractice) 0 else 10
            val faults = if (penalty > 0) {
                state.faultEvents + FaultEvent("Gear Grind", "Shifted to ${target.label} without clutch", penalty)
            } else state.faultEvents
            lastCueTimeMs = nowMs
            return state.copy(
                grindCount = state.grindCount + 1,
                currentScore = (state.currentScore - penalty).coerceAtLeast(0),
                faultEvents = faults,
                screenShake = 0.65f,
                activeCue = cue("Clutch in to shift!", CueTone.DANGER),
            ) to listOf(Event.GearGrind)
        }
    }

    fun toggleHandbrake(state: DrivingUiState): DrivingUiState {
        val next = !state.handbrakeEngaged
        if (!next) {
            // Started moving off; track rollback from current spot
            rollbackStartRefX = state.carX
            trackingRollback = !state.stage.isPractice && state.slopeDeg > 1.5f
        }
        val cue = if (next) cue("Handbrake ON", CueTone.NEUTRAL) else cue("Handbrake released", CueTone.AMBER)
        return state.copy(handbrakeEngaged = next, activeCue = cue)
    }

    fun startIgnition(state: DrivingUiState): Pair<DrivingUiState, List<Event>> {
        if (!state.isStalled && !state.isCranking) return state to emptyList()
        crankTimer = 0.48f
        return state.copy(
            isCranking = true,
            activeCue = cue("Cranking engine…", CueTone.AMBER),
        ) to listOf(Event.CrankStart)
    }

    fun step(
        state: DrivingUiState,
        dtRaw: Float,
        nowMs: Long,
    ): Pair<DrivingUiState, List<Event>> {
        if (state.isComplete) return state to emptyList()
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        val events = mutableListOf<Event>()

        var rpm = state.rpm
        var speed = state.velocityMps
        var x = state.carX
        var isStalled = state.isStalled
        var isCranking = state.isCranking
        var clutchTemp = state.clutchTemp
        var peakClutchTemp = state.peakClutchTemp
        var currentScore = state.currentScore
        var stallCount = state.stallCount
        var maxRollback = state.maxRollbackMeters
        var faults = state.faultEvents
        var cueOut = state.activeCue
        var shake = (state.screenShake - dt * 2.4f).coerceAtLeast(0f)
        var reachedSecond = state.reachedSecondGear
        var dockCompleted = state.dockCompleted

        val slopeDeg = if (state.stage.isPractice) state.practiceSlopeDeg else state.stage.slopeAt(x)
        val slopeRad = slopeDeg * (PI.toFloat() / 180f)
        val gravityAccel = -GRAVITY * sin(slopeRad)

        val coupling = clutchCouplingFromPressed(state.clutchPressed)
        val inBiteZone = state.clutchPressed in BITE_ZONE_TOP..BITE_ZONE_BOTTOM
        if (inBiteZone && !wasInBiteZone && state.gear != Gear.NEUTRAL && !isStalled) {
            events += Event.BiteEntered
        }
        wasInBiteZone = inBiteZone

        // Handle ignition cranking transition
        if (isCranking) {
            crankTimer -= dt
            rpm = 380f + (1f - (crankTimer / 0.48f).coerceIn(0f, 1f)) * 520f
            if (crankTimer <= 0f) {
                isStalled = false
                isCranking = false
                rpm = IDLE_RPM + 120f
                lowRpmTimer = 0f
                cueOut = cue("Engine running", CueTone.GOOD)
            }
        }

        val gear = state.gear
        val hasDriveGear = gear != Gear.NEUTRAL
        val gearDir = if (gear == Gear.REVERSE) -1f else if (hasDriveGear) 1f else 0f
        val absRatio = abs(gear.ratio)

        // Wheel-matched RPM (signed relative to engine direction)
        val wheelRpm = if (hasDriveGear) {
            (speed * gearDir) * absRatio * 215f
        } else 0f

        var driveAccel = 0f
        var hillBalanced = false
        var shudder = 0f

        if (!isStalled && !isCranking) {
            val throttle = state.gasPressed
            val targetFreeRpm = IDLE_RPM + throttle * (MAX_RPM - 950f)

            // Torque scaling by gear & RPM curve
            val normRpm = (rpm / 4500f).coerceIn(0.1f, 1.4f)
            val torqueCurve = 0.72f + 0.52f * sin((normRpm * 1.3f).coerceIn(0f, PI.toFloat()))
            val idleCreepBoost = if (throttle < 0.14f && rpm in 600f..1150f) 0.34f else 0f
            val engineTorqueFactor = ((throttle * 0.96f + idleCreepBoost) * torqueCurve).coerceIn(0f, 1.35f)

            // Higher torque in 1st & R, noticeably weaker in 2nd (lugs if starting from rest)
            val gearTorqueMult = when (gear) {
                Gear.FIRST -> 1.25f
                Gear.REVERSE -> 1.18f
                Gear.SECOND -> 0.54f
                Gear.NEUTRAL -> 0f
            }

            if (hasDriveGear && coupling > 0.01f) {
                val slipRpm = rpm - wheelRpm
                val maxGearTorqueAccel = 4.65f * gearTorqueMult * engineTorqueFactor
                val clampedSlipDrive = (slipRpm / 900f).coerceIn(-0.85f, 1.0f)

                // Strong bite force when engine spins faster than wheels
                val baseForce = if (slipRpm >= 0f) {
                    coupling * (maxGearTorqueAccel * (0.48f + 0.52f * clampedSlipDrive))
                } else {
                    // Engine braking when coasting faster than engine speed
                    coupling * (clampedSlipDrive * 2.8f * gearTorqueMult)
                }
                driveAccel = gearDir * baseForce

                // Respect gear speed limit softly
                if (gearDir * speed > gear.maxSpeedMps) {
                    driveAccel = 0f
                }

                // Engine RPM pulled toward wheel speed under clutch load
                val brakeLockLoad = if (state.handbrakeEngaged) 1f else state.brakePressed
                val loadRpmTarget = if (brakeLockLoad > 0.25f && abs(speed) < 0.25f) {
                    // Holding car still against brake: engine drags down hard!
                    (180f + throttle * 2100f)
                } else {
                    wheelRpm.coerceAtLeast(if (gear == Gear.SECOND && abs(speed) < 1.2f) 240f else 360f)
                }

                val rpmResponse = if (throttle > 0.05f) 7.5f else 5.0f
                val freeRpmStep = (targetFreeRpm - rpm) * rpmResponse
                val loadPullStrength = (coupling * (1.0f + brakeLockLoad * 1.4f) * (if (gear == Gear.SECOND) 1.55f else 1.0f))
                val loadStep = (loadRpmTarget - rpm) * (5.2f * loadPullStrength)

                rpm += (freeRpmStep * (1f - coupling * 0.72f) + loadStep) * dt

                // Gentle idle governor helps beginners feel smooth low-speed creep
                if (throttle < 0.1f && coupling < 0.52f && gear != Gear.SECOND && brakeLockLoad < 0.2f && slopeDeg < 8f) {
                    rpm += (IDLE_RPM - rpm).coerceAtLeast(0f) * 2.6f * dt
                }

                // Starting from rest in 2nd warning
                if (gear == Gear.SECOND && abs(speed) < 1.2f && coupling > 0.35f && !secondStartPenalized && !state.stage.isPractice) {
                    secondStartPenalized = true
                    currentScore = (currentScore - 10).coerceAtLeast(0)
                    faults = faults + FaultEvent("Wrong Gear", "Tried launching from standstill in 2nd gear", 10)
                    cueOut = cue("Too high a gear! Use 1st", CueTone.DANGER)
                }

                // Detect Hill Balance (holding stationary on uphill slope with bite point!)
                if (slopeDeg >= 3.5f && !state.handbrakeEngaged && state.brakePressed < 0.1f && abs(speed) < 0.28f && coupling in 0.15f..0.75f && rpm > STALL_RPM + 120f) {
                    hillBalanced = true
                }

                // Clutch heat buildup when slipping heavily at high RPM
                val absSlip = abs(slipRpm)
                if (coupling in 0.08f..0.88f && absSlip > 900f) {
                    val heatRate = ((absSlip - 900f) / 3600f) * coupling * (if (rpm > 3600f) 0.24f else 0.07f)
                    clutchTemp = (clutchTemp + heatRate * dt).coerceIn(0f, 1f)
                    peakClutchTemp = max(peakClutchTemp, clutchTemp)
                    if (rpm > 3800f && !state.stage.isPractice) {
                        overheatPenaltyAccum += dt
                        if (overheatPenaltyAccum >= 1.2f) {
                            overheatPenaltyAccum = 0f
                            currentScore = (currentScore - 2).coerceAtLeast(0)
                            if (faults.none { it.title == "Clutch Over-Rev" }) {
                                faults = faults + FaultEvent("Clutch Over-Rev", "Slipped clutch above 3,800 RPM", 2)
                            } else {
                                faults = faults.map {
                                    if (it.title == "Clutch Over-Rev") it.copy(penalty = it.penalty + 2) else it
                                }
                            }
                            if (nowMs - lastCueTimeMs > 1800L) {
                                lastCueTimeMs = nowMs
                                cueOut = cue("Too much gas on clutch!", CueTone.AMBER)
                            }
                        }
                    }
                } else {
                    clutchTemp = (clutchTemp - 0.09f * dt).coerceIn(0f, 1f)
                }

                // Shudder & Stall logic
                if (rpm < SHUDDER_RPM && coupling > 0.18f) {
                    shudder = ((SHUDDER_RPM - rpm) / (SHUDDER_RPM - STALL_RPM)).coerceIn(0f, 1f)
                    events += Event.Shudder(shudder)
                    lowRpmTimer += dt
                    val instantDumpStall = rpm < STALL_RPM && coupling > 0.55f && abs(speed) < 0.8f
                    if (rpm < STALL_RPM && (lowRpmTimer > 0.12f || instantDumpStall)) {
                        isStalled = true
                        rpm = 0f
                        speed *= 0.2f
                        stallCount += 1
                        shake = 0.9f
                        events += Event.Stall
                        if (!state.stage.isPractice) {
                            currentScore = (currentScore - 20).coerceAtLeast(0)
                            faults = faults + FaultEvent("Engine Stall", "Clutch engaged too quickly or RPM dropped too low", 20)
                        }
                        cueOut = cue("Engine stalled! Tap START", CueTone.DANGER)
                        lowRpmTimer = 0f
                    }
                } else {
                    lowRpmTimer = (lowRpmTimer - dt * 2f).coerceAtLeast(0f)
                }
            } else {
                // Free-revving in Neutral or with clutch pressed in
                val rate = if (targetFreeRpm > rpm) 8.2f else 5.0f
                rpm += (targetFreeRpm - rpm) * rate * dt
                clutchTemp = (clutchTemp - 0.12f * dt).coerceIn(0f, 1f)
                lowRpmTimer = 0f
            }

            rpm = rpm.coerceIn(0f, MAX_RPM)
        } else if (isStalled && !isCranking) {
            rpm = 0f
            clutchTemp = (clutchTemp - 0.1f * dt).coerceIn(0f, 1f)
        }

        // Longitudinal car forces: drive + slope gravity + rolling resistance + brakes
        val rollingDrag = -speed * 0.26f
        val netAccelNoBrake = driveAccel + gravityAccel + rollingDrag
        val brakeDecel = state.brakePressed * 8.6f + if (state.handbrakeEngaged) 10.5f else 0f

        val nextSpeedUnclamped = speed + netAccelNoBrake * dt
        val prevSpeed = speed
        speed = if (brakeDecel > 0.05f) {
            val stopPower = brakeDecel * dt
            if (abs(nextSpeedUnclamped) <= stopPower) {
                0f
            } else {
                nextSpeedUnclamped - kotlin.math.sign(nextSpeedUnclamped) * stopPower
            }
        } else {
            nextSpeedUnclamped
        }

        // Keep stopped car static on tiny creep when handbrake/brake released on flat
        if (abs(speed) < 0.02f && abs(netAccelNoBrake) < 0.15f && abs(driveAccel) < 0.15f) {
            speed = 0f
        }

        // Soft hard-stop clamps so car never leaves the stage world
        val minX = if (state.stage.isPractice) -80f else if (state.stage.dockMinX != null) -16f else -6f
        val maxX = if (state.stage.isPractice) 240f else state.stage.targetMaxX + 9f
        x += speed * dt
        if (x < minX) {
            x = minX
            if (speed < 0f) speed = 0f
        }
        if (x > maxX) {
            x = maxX
            if (speed > 0f) speed = 0f
        }

        // Loop practice track gracefully so player can drive endlessly
        if (state.stage.isPractice && x > 180f) {
            x = 0f
        } else if (state.stage.isPractice && x < -40f) {
            x = 0f
        }

        // Wheel rotation & suspension pitch
        val wheelAngle = state.wheelAngleRad + (speed / WHEEL_RADIUS_M) * dt
        val longitudinalAccel = ((speed - prevSpeed) / dt).coerceIn(-8f, 8f)
        val targetPitch = (-longitudinalAccel * 0.48f) + if (shudder > 0.1f) sin(nowMs * 0.09f) * shudder * 1.4f else 0f
        val pitchError = targetPitch - state.chassisPitchDeg
        pitchVelocity += (pitchError * 95f - pitchVelocity * 11f) * dt
        val nextPitch = (state.chassisPitchDeg + pitchVelocity * dt).coerceIn(-4.5f, 4.5f)

        // Track 2nd gear achievement
        if (gear == Gear.SECOND && speed > 3.2f) {
            reachedSecond = true
        }

        // Track Rollback on hills (Exam mode)
        if (!state.stage.isPractice && trackingRollback) {
            if (x > peakForwardX) {
                peakForwardX = x
            }
            val currentRoll = (rollbackStartRefX - x).coerceAtLeast(0f)
            if (currentRoll > maxRollback) {
                maxRollback = currentRoll
            }
            if (maxRollback > state.stage.maxAllowedRollbackM && !rollbackPenalized) {
                rollbackPenalized = true
                currentScore = (currentScore - 15).coerceAtLeast(0)
                faults = faults + FaultEvent(
                    "Excess Rollback",
                    "Rolled back ${String.format("%.1f", maxRollback)} m (limit ${state.stage.maxAllowedRollbackM} m)",
                    15,
                )
                cueOut = cue("Rollback! Catch bite point", CueTone.DANGER)
            }
            if (x > rollbackStartRefX + 2.5f) {
                trackingRollback = false
            }
        }

        // Dock bay check for Stage 5
        val dMin = state.stage.dockMinX
        val dMax = state.stage.dockMaxX
        if (!dockCompleted && dMin != null && dMax != null) {
            if (x in dMin..dMax && abs(speed) < 0.25f) {
                dockHoldTimer += dt
                if (dockHoldTimer >= 0.45f) {
                    dockCompleted = true
                    events += Event.DockReached
                    cueOut = cue("Dock complete! Shift to 1 → FINISH", CueTone.GOOD)
                }
            } else {
                dockHoldTimer = 0f
            }
        }

        // Overshoot penalty check
        if (!state.stage.isPractice && x > state.stage.targetMaxX + 1.2f && !overshootPenalized) {
            overshootPenalized = true
            currentScore = (currentScore - 15).coerceAtLeast(0)
            faults = faults + FaultEvent("Overshot Bay", "Drove past the ${state.stage.targetLabel} box", 15)
            cueOut = cue("Overshot! Reverse into box", CueTone.DANGER)
        }

        // Contextual live cue messages (throttled)
        if (hillBalanced && nowMs - lastCueTimeMs > 2200L) {
            lastCueTimeMs = nowMs
            cueOut = cue("Hill Balanced!", CueTone.GOOD)
        } else if (inBiteZone && gear != Gear.NEUTRAL && !isStalled && nowMs - lastCueTimeMs > 2600L) {
            lastCueTimeMs = nowMs
            cueOut = cue("In Bite Zone", CueTone.AMBER)
        }

        // Update exhaust & hood smoke particles
        val nextParticles = updateParticles(
            existing = state.particles,
            dt = dt,
            carX = x,
            speed = speed,
            rpm = rpm,
            throttle = state.gasPressed,
            isStalled = isStalled,
            clutchTemp = clutchTemp,
        )

        // Check Exam Fail (3 stalls)
        var examResult: ExamResult? = null
        val elapsed = state.elapsedSeconds + dt
        if (!state.stage.isPractice && stallCount >= 3) {
            examResult = buildResult(
                stage = state.stage,
                score = 0,
                elapsed = elapsed,
                stallCount = stallCount,
                grindCount = state.grindCount,
                maxRollback = maxRollback,
                peakTemp = peakClutchTemp,
                faults = faults,
                failReason = "Stalled 3 times",
            )
            events += Event.ExamFinished
        } else if (!state.stage.isPractice) {
            // Check Target box completion
            val inTarget = x in state.stage.targetMinX..state.stage.targetMaxX
            val readyForFinish = state.stage.dockMinX == null || dockCompleted
            if (inTarget && readyForFinish && abs(speed) < 0.22f) {
                stopHoldTimer += dt
                if (stopHoldTimer >= 0.75f) {
                    if (state.stage.requiresSecondGear && !reachedSecond && !missingUpshiftPenalized) {
                        missingUpshiftPenalized = true
                        currentScore = (currentScore - 20).coerceAtLeast(0)
                        faults = faults + FaultEvent("Missed Up-Shift", "Never shifted into 2nd gear", 20)
                    }
                    examResult = buildResult(
                        stage = state.stage,
                        score = currentScore,
                        elapsed = elapsed,
                        stallCount = stallCount,
                        grindCount = state.grindCount,
                        maxRollback = maxRollback,
                        peakTemp = peakClutchTemp,
                        faults = faults,
                        failReason = if (currentScore < 60) "Score below 60 passing mark" else null,
                    )
                    events += Event.ExamFinished
                }
            } else {
                stopHoldTimer = (stopHoldTimer - dt * 2f).coerceAtLeast(0f)
            }
        }

        // Dynamic guidance pill text
        val guidance = when {
            state.stage.isPractice -> null
            isStalled -> "Engine stalled — tap START to crank"
            state.stage.dockMinX != null && !dockCompleted -> "Shift to R and stop inside the DOCK bay"
            state.handbrakeEngaged && state.gear == Gear.NEUTRAL -> "Press CLUTCH in fully, then tap gear 1"
            state.handbrakeEngaged && state.gear == Gear.FIRST && state.slopeDeg > 2f -> "Lift CLUTCH to Bite Zone + gentle Gas, then release P"
            state.handbrakeEngaged && state.gear == Gear.FIRST -> "Release P handbrake and ease CLUTCH to Bite Zone"
            state.stage.requiresSecondGear && !reachedSecond && speed > 3.6f -> "Clutch in & shift up to 2nd!"
            x in state.stage.targetMinX..state.stage.targetMaxX -> "Hold steady inside ${state.stage.targetLabel}!"
            else -> null
        }

        return state.copy(
            carX = x,
            velocityMps = speed,
            rpm = rpm,
            clutchEngagement = coupling,
            inBiteZone = inBiteZone,
            isHillBalanced = hillBalanced,
            slopeDeg = slopeDeg,
            wheelAngleRad = wheelAngle,
            chassisPitchDeg = nextPitch,
            shudderAmount = shudder,
            clutchTemp = clutchTemp,
            peakClutchTemp = peakClutchTemp,
            isStalled = isStalled,
            isCranking = isCranking,
            elapsedSeconds = elapsed,
            currentScore = currentScore,
            stallCount = stallCount,
            maxRollbackMeters = maxRollback,
            dockCompleted = dockCompleted,
            reachedSecondGear = reachedSecond,
            stopHoldProgress = (stopHoldTimer / 0.75f).coerceIn(0f, 1f),
            activeCue = cueOut,
            guidanceText = guidance,
            particles = nextParticles,
            faultEvents = faults,
            examResult = examResult,
            screenShake = shake,
        ) to events
    }

    private fun updateParticles(
        existing: List<ExhaustParticle>,
        dt: Float,
        carX: Float,
        speed: Float,
        rpm: Float,
        throttle: Float,
        isStalled: Boolean,
        clutchTemp: Float,
    ): List<ExhaustParticle> {
        val list = existing.mapNotNull { p ->
            val nextAlpha = p.alpha - dt * if (p.isHoodSmoke) 0.75f else 1.35f
            if (nextAlpha <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                radius = p.radius + dt * if (p.isHoodSmoke) 0.35f else 0.25f,
                alpha = nextAlpha,
            )
        }.toMutableList()

        if (!isStalled) {
            exhaustAccum += dt * (4f + throttle * 16f + (rpm / 1200f))
            if (exhaustAccum >= 1f && list.size < 28) {
                exhaustAccum = 0f
                list += ExhaustParticle(
                    x = carX - 2.15f,
                    y = 0.28f,
                    vx = -1.1f - throttle * 2.1f + speed * 0.12f,
                    vy = 0.45f + Random.nextFloat() * 0.4f,
                    alpha = (0.28f + throttle * 0.32f).coerceAtMost(0.65f),
                    radius = 0.14f + throttle * 0.10f,
                    isHoodSmoke = false,
                )
            }
        }
        if (clutchTemp > 0.65f && list.size < 34 && Random.nextFloat() < dt * 8f) {
            list += ExhaustParticle(
                x = carX + 1.35f,
                y = 0.86f,
                vx = -0.3f + Random.nextFloat() * 0.6f,
                vy = 1.2f + Random.nextFloat() * 0.5f,
                alpha = (clutchTemp - 0.5f).coerceAtMost(0.65f),
                radius = 0.2f,
                isHoodSmoke = true,
            )
        }
        return list
    }

    private fun buildResult(
        stage: StageDefinition,
        score: Int,
        elapsed: Float,
        stallCount: Int,
        grindCount: Int,
        maxRollback: Float,
        peakTemp: Float,
        faults: List<FaultEvent>,
        failReason: String?,
    ): ExamResult {
        val passed = failReason == null && score >= 60
        val stars = when {
            !passed -> 0
            score >= 90 -> 3
            score >= 75 -> 2
            else -> 1
        }
        val letter = when {
            !passed -> "F"
            score >= 95 -> "A+"
            score >= 88 -> "A"
            score >= 78 -> "B"
            else -> "C"
        }
        return ExamResult(
            stageId = stage.id,
            stageTitle = stage.title,
            score = score,
            letterGrade = letter,
            stars = stars,
            passed = passed,
            elapsedSeconds = elapsed,
            stallCount = stallCount,
            grindCount = grindCount,
            maxRollbackMeters = maxRollback,
            peakClutchTemp = peakTemp,
            faults = faults,
            failReason = failReason,
        )
    }

    private fun cue(text: String, tone: CueTone): FeedbackCue {
        cueIdCounter += 1L
        return FeedbackCue(id = cueIdCounter, text = text, tone = tone)
    }
}
