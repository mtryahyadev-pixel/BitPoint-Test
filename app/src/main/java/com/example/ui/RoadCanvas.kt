package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.CueTone
import com.example.game.DrivingUiState
import com.example.game.Gear
import com.example.game.elevationAt
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.CarAlloy
import com.example.ui.theme.CarBodyCoral
import com.example.ui.theme.CarBodyShade
import com.example.ui.theme.CarGlass
import com.example.ui.theme.CarTire
import com.example.ui.theme.CockpitHairline
import com.example.ui.theme.CockpitTextPrimary
import com.example.ui.theme.GrassEdge
import com.example.ui.theme.HillFar
import com.example.ui.theme.HillMid
import com.example.ui.theme.InterFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KerbAmber
import com.example.ui.theme.LearnerPlateYellow
import com.example.ui.theme.RacingEmerald
import com.example.ui.theme.RoadAsphalt
import com.example.ui.theme.RoadAsphaltDark
import com.example.ui.theme.RoadMarking
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyTop
import com.example.ui.theme.SunGlow
import com.example.ui.theme.TachCrimson
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RoadCanvas(
    state: DrivingUiState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val ppm = (w / 15.5f).coerceIn(22f, 54f) // pixels per meter

            val shakeX = if (state.screenShake > 0.01f) sin(state.elapsedSeconds * 95f) * state.screenShake * 10f else 0f
            val shakeY = if (state.screenShake > 0.01f) cos(state.elapsedSeconds * 110f) * state.screenShake * 6f else 0f

            // Sky backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(SkyTop, SkyHorizon),
                    startY = 0f,
                    endY = h,
                ),
            )

            // Soft sun halo
            val sunCenter = Offset(w * 0.76f, h * 0.25f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SunGlow.copy(alpha = 0.72f), Color.Transparent),
                    center = sunCenter,
                    radius = h * 0.34f,
                ),
                radius = h * 0.34f,
                center = sunCenter,
            )
            drawCircle(
                color = SunGlow.copy(alpha = 0.92f),
                radius = h * 0.085f,
                center = sunCenter,
            )

            // Parallax distant hills
            drawParallaxHills(
                width = w,
                height = h,
                offsetMeters = state.carX * 0.14f,
                baseY = h * 0.62f,
                amp = h * 0.09f,
                freq = 0.0045f,
                color = HillFar,
            )
            drawParallaxHills(
                width = w,
                height = h,
                offsetMeters = state.carX * 0.32f,
                baseY = h * 0.72f,
                amp = h * 0.065f,
                freq = 0.0075f,
                color = HillMid,
            )

            val carScreenX = w * 0.34f
            val carScreenBaseY = h * 0.74f
            val dynSlope = if (state.stage.isPractice) state.practiceSlopeDeg else null
            val carElev = state.stage.elevationAt(state.carX, dynSlope)

            fun worldToScreen(wx: Float, wy: Float): Offset = Offset(
                x = carScreenX + (wx - state.carX) * ppm + shakeX,
                y = carScreenBaseY - (wy - carElev) * ppm + shakeY,
            )

            // Road surface geometry
            val startWorldX = state.carX - 10f
            val endWorldX = state.carX + (w / ppm) + 6f
            val step = 0.5f

            val roadTopPath = Path()
            val grassPath = Path()
            val kerbPts = mutableListOf<Pair<Offset, Offset>>()

            var wx = startWorldX
            var first = true
            while (wx <= endWorldX) {
                val wy = state.stage.elevationAt(wx, dynSlope)
                val pTop = worldToScreen(wx, wy)
                if (first) {
                    roadTopPath.moveTo(pTop.x, pTop.y)
                    grassPath.moveTo(pTop.x, pTop.y - 6f)
                    first = false
                } else {
                    roadTopPath.lineTo(pTop.x, pTop.y)
                    grassPath.lineTo(pTop.x, pTop.y - 6f)
                }
                kerbPts += pTop to Offset(wx, wy)
                wx += step
            }

            // Close grass strip behind road
            val lastTop = kerbPts.last().first
            val firstTop = kerbPts.first().first
            grassPath.lineTo(lastTop.x, h + 160f)
            grassPath.lineTo(firstTop.x, h + 160f)
            grassPath.close()
            drawPath(path = grassPath, color = GrassEdge.copy(alpha = 0.7f))

            // Fill asphalt deck beneath road surface
            roadTopPath.lineTo(lastTop.x, h + 160f)
            roadTopPath.lineTo(firstTop.x, h + 160f)
            roadTopPath.close()
            drawPath(
                path = roadTopPath,
                brush = Brush.verticalGradient(
                    colors = listOf(RoadAsphalt, RoadAsphaltDark),
                    startY = carScreenBaseY - 40f,
                    endY = h,
                ),
            )

            // Crisp road shoulder kerb blocks & lane dashes
            for (i in 0 until kerbPts.lastIndex) {
                val (p1, world1) = kerbPts[i]
                val (p2, _) = kerbPts[i + 1]
                val meterIdx = kotlin.math.floor(world1.x).toInt()
                val kerbColor = if (meterIdx % 2 == 0) RoadMarking else KerbAmber
                drawLine(
                    color = kerbColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 6f,
                    cap = StrokeCap.Butt,
                )
                // Dashed centerline
                if (abs(meterIdx) % 2 == 0) {
                    drawLine(
                        color = RoadMarking.copy(alpha = 0.65f),
                        start = Offset(p1.x, p1.y + 20f),
                        end = Offset(p2.x, p2.y + 20f),
                        strokeWidth = 3f,
                    )
                }
                // Roadside distance marker cone every 5m
                if (meterIdx % 5 == 0 && abs(world1.x - meterIdx) < 0.05f && !state.stage.isPractice) {
                    drawLine(
                        color = CockpitTextPrimary.copy(alpha = 0.85f),
                        start = Offset(p1.x, p1.y),
                        end = Offset(p1.x, p1.y - 16f),
                        strokeWidth = 3f,
                    )
                    drawCircle(
                        color = SignalAmber,
                        radius = 3.5f,
                        center = Offset(p1.x, p1.y - 16f),
                    )
                }
            }

            // Draw Dock bay for Stage 5
            val dMin = state.stage.dockMinX
            val dMax = state.stage.dockMaxX
            if (dMin != null && dMax != null) {
                drawZoneBand(
                    minX = dMin,
                    maxX = dMax,
                    color = if (state.dockCompleted) RacingEmerald else SignalAmber,
                    state = state,
                    dynSlope = dynSlope,
                    worldToScreen = ::worldToScreen,
                    holdProgress = if (state.dockCompleted) 1f else 0f,
                )
            }

            // Draw Stop / Finish bay for Exam stages
            if (!state.stage.isPractice) {
                val ready = dMin == null || state.dockCompleted
                drawZoneBand(
                    minX = state.stage.targetMinX,
                    maxX = state.stage.targetMaxX,
                    color = if (ready) RacingEmerald else SignalAmber.copy(alpha = 0.55f),
                    state = state,
                    dynSlope = dynSlope,
                    worldToScreen = ::worldToScreen,
                    holdProgress = state.stopHoldProgress,
                )
            }

            // Exhaust & hood smoke particles
            for (p in state.particles) {
                val pt = worldToScreen(p.x, carElev + p.y)
                drawCircle(
                    color = if (p.isHoodSmoke) {
                        Color(0xFFD0D5DD).copy(alpha = p.alpha * 0.85f)
                    } else {
                        Color.White.copy(alpha = p.alpha * 0.72f)
                    },
                    radius = p.radius * ppm,
                    center = pt,
                )
            }

            // Draw car on road tangent
            val carPos = worldToScreen(state.carX, carElev)
            drawLearnerCar(
                center = carPos,
                ppm = ppm,
                slopeDeg = state.slopeDeg,
                chassisPitchDeg = state.chassisPitchDeg,
                wheelAngleRad = state.wheelAngleRad,
                braking = state.brakePressed > 0.1f || state.handbrakeEngaged,
                reversing = state.gear == Gear.REVERSE && !state.isStalled,
                hillBalanced = state.isHillBalanced,
                inBiteZone = state.inBiteZone && state.gear != Gear.NEUTRAL && !state.isStalled,
            )
        }

        // Top overlay pills: Slope badge + Live feedback cue
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Slope inclination indicator
            Surface(
                shape = RoundedCornerShape(50),
                color = AsphaltDeep.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, CockpitHairline),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Landscape,
                        contentDescription = null,
                        tint = if (abs(state.slopeDeg) >= 8f) SignalAmber else RacingEmerald,
                        modifier = Modifier.size(14.dp),
                    )
                    val s = state.slopeDeg.roundToInt()
                    val sign = if (s > 0) "+" else ""
                    Text(
                        text = "$sign${s}°",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = CockpitTextPrimary,
                    )
                }
            }

            // Live Cue Pill
            val cue = state.activeCue
            AnimatedVisibility(
                visible = cue != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
            ) {
                if (cue != null) {
                    val accent = when (cue.tone) {
                        CueTone.GOOD -> RacingEmerald
                        CueTone.AMBER -> SignalAmber
                        CueTone.DANGER -> TachCrimson
                        CueTone.NEUTRAL -> CockpitHairline
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AsphaltDeep.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, accent),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (cue.tone == CueTone.DANGER) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = TachCrimson,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = cue.text,
                                fontFamily = InterFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = if (cue.tone == CueTone.NEUTRAL) CockpitTextPrimary else accent,
                            )
                        }
                    }
                }
            }

            // Distance remaining chip in exam stages
            if (!state.stage.isPractice) {
                val targetMid = if (state.stage.dockMinX != null && !state.dockCompleted) {
                    (state.stage.dockMinX + state.stage.dockMaxX!!) * 0.5f
                } else {
                    (state.stage.targetMinX + state.stage.targetMaxX) * 0.5f
                }
                val dist = targetMid - state.carX
                val label = if (state.stage.dockMinX != null && !state.dockCompleted) "DOCK" else state.stage.targetLabel
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AsphaltDeep.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, CockpitHairline),
                ) {
                    Text(
                        text = "$label ${String.format("%.0f", abs(dist))}m",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (abs(dist) < 3.5f) RacingEmerald else CockpitTextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // Bottom crisp guidance hint banner inside road stage
        val guide = state.guidanceText
        AnimatedVisibility(
            visible = guide != null && state.showBiteGuide && !state.isComplete,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (guide != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AsphaltDeep.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = guide,
                        fontFamily = InterFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = CockpitTextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawParallaxHills(
    width: Float,
    height: Float,
    offsetMeters: Float,
    baseY: Float,
    amp: Float,
    freq: Float,
    color: Color,
) {
    val path = Path()
    path.moveTo(0f, height + 20f)
    val step = 20f
    var px = 0f
    while (px <= width + step) {
        val sample = (px + offsetMeters * 28f) * freq
        val py = baseY + sin(sample) * amp + cos(sample * 2.1f) * (amp * 0.32f)
        path.lineTo(px, py)
        px += step
    }
    path.lineTo(width + step, height + 20f)
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawZoneBand(
    minX: Float,
    maxX: Float,
    color: Color,
    state: DrivingUiState,
    dynSlope: Float?,
    worldToScreen: (Float, Float) -> Offset,
    holdProgress: Float,
) {
    val pLeft = worldToScreen(minX, state.stage.elevationAt(minX, dynSlope))
    val pRight = worldToScreen(maxX, state.stage.elevationAt(maxX, dynSlope))

    // Painted zone kerb strip
    drawLine(
        color = color,
        start = Offset(pLeft.x, pLeft.y - 2f),
        end = Offset(pRight.x, pRight.y - 2f),
        strokeWidth = 10f,
    )
    // Vertical flag posts marking the bay
    drawLine(
        color = color.copy(alpha = 0.85f),
        start = pLeft,
        end = Offset(pLeft.x, pLeft.y - 54f),
        strokeWidth = 3f,
    )
    drawLine(
        color = color.copy(alpha = 0.85f),
        start = pRight,
        end = Offset(pRight.x, pRight.y - 54f),
        strokeWidth = 3f,
    )
    // Progress shimmer bar when holding stop
    if (holdProgress > 0.02f) {
        val mid = pLeft.copy(x = pLeft.x + (pRight.x - pLeft.x) * holdProgress, y = pLeft.y + (pRight.y - pLeft.y) * holdProgress)
        drawLine(
            color = Color.White,
            start = Offset(pLeft.x, pLeft.y - 10f),
            end = Offset(mid.x, mid.y - 10f),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )
    }
    // Checkered diamond markers on top of posts
    drawCircle(color = color, radius = 6f, center = Offset(pLeft.x, pLeft.y - 56f))
    drawCircle(color = color, radius = 6f, center = Offset(pRight.x, pRight.y - 56f))
}

private fun DrawScope.drawLearnerCar(
    center: Offset,
    ppm: Float,
    slopeDeg: Float,
    chassisPitchDeg: Float,
    wheelAngleRad: Float,
    braking: Boolean,
    reversing: Boolean,
    hillBalanced: Boolean,
    inBiteZone: Boolean,
) {
    // Rotate counter-clockwise for uphill (+slopeDeg) in Compose Y-down coordinates
    rotate(degrees = -slopeDeg, pivot = center) {
        val carLen = 4.2f * ppm
        val wheelR = 0.36f * ppm
        val wheelLeftX = center.x - carLen * 0.31f
        val wheelRightX = center.x + carLen * 0.31f
        val wheelCenterY = center.y - wheelR

        // Contact shadow
        drawOval(
            color = AsphaltDeep.copy(alpha = 0.36f),
            topLeft = Offset(center.x - carLen * 0.50f, center.y - 5f),
            size = Size(carLen * 1.0f, 11f),
        )

        // Glowing Hill-Balance or Bite aura beneath sills
        if (hillBalanced || inBiteZone) {
            val glowColor = if (hillBalanced) RacingEmerald else SignalAmber
            drawLine(
                color = glowColor.copy(alpha = 0.85f),
                start = Offset(wheelLeftX, center.y - 2f),
                end = Offset(wheelRightX, center.y - 2f),
                strokeWidth = 6f,
                cap = StrokeCap.Round,
            )
        }

        // Sprung body rotates with chassis pitch (squat/dive/shudder)
        rotate(degrees = chassisPitchDeg, pivot = Offset(center.x, wheelCenterY - 4f)) {
            val bodyBaseY = wheelCenterY - wheelR * 0.16f
            val bodyLeft = center.x - carLen * 0.50f
            val bodyTopH = carLen * 0.34f

            // Hatchback body silhouette
            val body = Path().apply {
                moveTo(bodyLeft + carLen * 0.03f, bodyBaseY)
                lineTo(bodyLeft, bodyBaseY - bodyTopH * 0.45f)
                lineTo(bodyLeft + carLen * 0.10f, bodyBaseY - bodyTopH * 0.92f)
                lineTo(bodyLeft + carLen * 0.54f, bodyBaseY - bodyTopH * 1.00f)
                lineTo(bodyLeft + carLen * 0.72f, bodyBaseY - bodyTopH * 0.58f)
                lineTo(bodyLeft + carLen * 0.97f, bodyBaseY - bodyTopH * 0.48f)
                lineTo(bodyLeft + carLen * 1.00f, bodyBaseY - bodyTopH * 0.16f)
                lineTo(bodyLeft + carLen * 0.95f, bodyBaseY)
                close()
            }
            drawPath(path = body, color = CarBodyCoral)

            // Lower door trim shade
            drawRoundRect(
                color = CarBodyShade,
                topLeft = Offset(bodyLeft + carLen * 0.06f, bodyBaseY - bodyTopH * 0.22f),
                size = Size(carLen * 0.87f, bodyTopH * 0.16f),
                cornerRadius = CornerRadius(4f, 4f),
            )

            // Windows
            val rearWin = Path().apply {
                moveTo(bodyLeft + carLen * 0.13f, bodyBaseY - bodyTopH * 0.55f)
                lineTo(bodyLeft + carLen * 0.17f, bodyBaseY - bodyTopH * 0.86f)
                lineTo(bodyLeft + carLen * 0.37f, bodyBaseY - bodyTopH * 0.88f)
                lineTo(bodyLeft + carLen * 0.37f, bodyBaseY - bodyTopH * 0.55f)
                close()
            }
            val frontWin = Path().apply {
                moveTo(bodyLeft + carLen * 0.41f, bodyBaseY - bodyTopH * 0.55f)
                lineTo(bodyLeft + carLen * 0.41f, bodyBaseY - bodyTopH * 0.88f)
                lineTo(bodyLeft + carLen * 0.54f, bodyBaseY - bodyTopH * 0.88f)
                lineTo(bodyLeft + carLen * 0.67f, bodyBaseY - bodyTopH * 0.55f)
                close()
            }
            drawPath(path = rearWin, color = CarGlass)
            drawPath(path = frontWin, color = CarGlass)

            // Headlight beam & lens
            drawRoundRect(
                color = SunGlow,
                topLeft = Offset(bodyLeft + carLen * 0.91f, bodyBaseY - bodyTopH * 0.40f),
                size = Size(carLen * 0.08f, bodyTopH * 0.14f),
                cornerRadius = CornerRadius(4f, 4f),
            )

            // Tail / Brake / Reverse lights
            val tailColor = when {
                braking -> TachCrimson
                else -> CarBodyShade.copy(alpha = 0.85f)
            }
            drawRoundRect(
                color = tailColor,
                topLeft = Offset(bodyLeft + carLen * 0.01f, bodyBaseY - bodyTopH * 0.46f),
                size = Size(carLen * 0.06f, bodyTopH * 0.18f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            if (braking) {
                drawCircle(
                    color = TachCrimson.copy(alpha = 0.45f),
                    radius = wheelR * 0.72f,
                    center = Offset(bodyLeft + carLen * 0.02f, bodyBaseY - bodyTopH * 0.37f),
                )
            }
            if (reversing) {
                drawCircle(
                    color = Color.White,
                    radius = wheelR * 0.32f,
                    center = Offset(bodyLeft + carLen * 0.015f, bodyBaseY - bodyTopH * 0.24f),
                )
            }

            // Iconic yellow Learner roof plate ("L")
            val plateW = carLen * 0.11f
            val plateH = bodyTopH * 0.28f
            val plateX = center.x - plateW * 0.5f - carLen * 0.08f
            val plateY = bodyBaseY - bodyTopH - plateH + 2f
            drawRoundRect(
                color = LearnerPlateYellow,
                topLeft = Offset(plateX, plateY),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawRoundRect(
                color = AsphaltDeep,
                topLeft = Offset(plateX, plateY),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1.5f),
            )
        }

        // Front & Rear spinning alloy wheels
        drawWheel(Offset(wheelLeftX, wheelCenterY), wheelR, wheelAngleRad)
        drawWheel(Offset(wheelRightX, wheelCenterY), wheelR, wheelAngleRad)
    }
}

private fun DrawScope.drawWheel(center: Offset, radius: Float, angleRad: Float) {
    drawCircle(color = CarTire, radius = radius, center = center)
    drawCircle(color = CarAlloy, radius = radius * 0.58f, center = center)
    val spokes = 5
    for (i in 0 until spokes) {
        val a = angleRad + (i * 2f * PI.toFloat() / spokes)
        val end = Offset(
            center.x + cos(a) * radius * 0.54f,
            center.y + sin(a) * radius * 0.54f,
        )
        drawLine(
            color = CarTire,
            start = center,
            end = end,
            strokeWidth = (radius * 0.16f).coerceAtLeast(2f),
            cap = StrokeCap.Round,
        )
    }
    drawCircle(color = CarBodyCoral, radius = radius * 0.17f, center = center)
}
