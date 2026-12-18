package com.example.game

import kotlin.math.PI
import kotlin.math.tan

enum class Gear(
    val label: String,
    val ratio: Float,
    val maxSpeedMps: Float,
) {
    REVERSE("R", -3.45f, 5.5f),
    NEUTRAL("N", 0f, 0f),
    FIRST("1", 3.60f, 7.6f),
    SECOND("2", 1.98f, 14.0f),
}

enum class CueTone {
    NEUTRAL,
    AMBER,
    GOOD,
    DANGER,
}

data class FeedbackCue(
    val id: Long,
    val text: String,
    val tone: CueTone,
)

data class FaultEvent(
    val title: String,
    val detail: String,
    val penalty: Int,
)

data class ExhaustParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val alpha: Float,
    val radius: Float,
    val isHoodSmoke: Boolean,
)

data class StageDefinition(
    val id: Int,
    val title: String,
    val subtitle: String,
    val badgeSlope: String,
    val isPractice: Boolean = false,
    val startX: Float = 0f,
    val targetMinX: Float = 18f,
    val targetMaxX: Float = 24f,
    val targetLabel: String = "STOP",
    val dockMinX: Float? = null,
    val dockMaxX: Float? = null,
    val requiresSecondGear: Boolean = false,
    val maxAllowedRollbackM: Float = 1.2f,
    val initialHandbrake: Boolean = true,
    val primerHint: String = "",
    val slopeAt: (Float) -> Float,
)

fun StageDefinition.elevationAt(x: Float, dynamicPracticeSlope: Float? = null): Float {
    if (isPractice && dynamicPracticeSlope != null) {
        val rad = dynamicPracticeSlope * (PI.toFloat() / 180f)
        return x * tan(rad)
    }
    val step = 0.5f
    if (x == 0f) return 0f
    val sign = if (x > 0f) 1f else -1f
    val steps = (kotlin.math.abs(x) / step).toInt()
    var y = 0f
    var cx = 0f
    for (i in 0 until steps) {
        val midX = cx + sign * step * 0.5f
        val rad = slopeAt(midX) * (PI.toFloat() / 180f)
        y += sign * step * tan(rad)
        cx += sign * step
    }
    val rem = kotlin.math.abs(x) - steps * step
    if (rem > 0f) {
        val midX = cx + sign * rem * 0.5f
        val rad = slopeAt(midX) * (PI.toFloat() / 180f)
        y += sign * rem * tan(rad)
    }
    return y
}

data class ExamResult(
    val stageId: Int,
    val stageTitle: String,
    val score: Int,
    val letterGrade: String,
    val stars: Int,
    val passed: Boolean,
    val elapsedSeconds: Float,
    val stallCount: Int,
    val grindCount: Int,
    val maxRollbackMeters: Float,
    val peakClutchTemp: Float,
    val faults: List<FaultEvent>,
    val failReason: String? = null,
)

data class StageProgress(
    val stageId: Int,
    val bestScore: Int,
    val bestStars: Int,
    val bestGrade: String,
    val fewestStalls: Int,
    val completed: Boolean,
)

data class DrivingUiState(
    val stage: StageDefinition = StageCatalog.stages.first(),
    // Inputs
    val clutchPressed: Float = 0f,     // 0 = foot off (engaged), 1 = floor (disengaged)
    val brakePressed: Float = 0f,      // 0..1
    val gasPressed: Float = 0f,        // 0..1
    val gear: Gear = Gear.NEUTRAL,
    val handbrakeEngaged: Boolean = true,
    // Practice controls
    val practiceSlopeDeg: Float = 6f,
    val clutchHoldEnabled: Boolean = false,
    val showBiteGuide: Boolean = true,
    // Simulation state
    val carX: Float = 0f,
    val velocityMps: Float = 0f,
    val rpm: Float = 850f,
    val clutchEngagement: Float = 0f,
    val inBiteZone: Boolean = false,
    val isHillBalanced: Boolean = false,
    val slopeDeg: Float = 0f,
    val wheelAngleRad: Float = 0f,
    val chassisPitchDeg: Float = 0f,
    val shudderAmount: Float = 0f,
    val clutchTemp: Float = 0f,        // 0..1
    val isStalled: Boolean = false,
    val isCranking: Boolean = false,
    val elapsedSeconds: Float = 0f,
    val currentScore: Int = 100,
    val stallCount: Int = 0,
    val grindCount: Int = 0,
    val maxRollbackMeters: Float = 0f,
    val peakClutchTemp: Float = 0f,
    val dockCompleted: Boolean = false,
    val reachedSecondGear: Boolean = false,
    val stopHoldProgress: Float = 0f,  // 0..1 while holding stationary in target box
    val activeCue: FeedbackCue? = null,
    val guidanceText: String? = null,
    val particles: List<ExhaustParticle> = emptyList(),
    val faultEvents: List<FaultEvent> = emptyList(),
    val examResult: ExamResult? = null,
    val screenShake: Float = 0f,
    // Prefs
    val audioEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
) {
    val speedKmh: Float get() = kotlin.math.abs(velocityMps) * 3.6f
    val isComplete: Boolean get() = examResult != null
}
