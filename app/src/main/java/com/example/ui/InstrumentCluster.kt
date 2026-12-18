package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ClutchPhysicsEngine
import com.example.game.DrivingUiState
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.CockpitBezel
import com.example.ui.theme.CockpitHairline
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.CockpitTextMuted
import com.example.ui.theme.CockpitTextPrimary
import com.example.ui.theme.CockpitTextSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RacingEmerald
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.TachCrimson
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun InstrumentCluster(
    state: DrivingUiState,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CockpitPanel,
        border = BorderStroke(1.dp, CockpitHairline),
        modifier = modifier
            .fillMaxWidth()
            .height(82.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left: Arc RPM Tachometer
            RpmGauge(
                rpm = state.rpm,
                isStalled = state.isStalled,
                modifier = Modifier
                    .width(96.dp)
                    .fillMaxHeight(),
            )

            // Middle: Bite engagement meter + Clutch heat + Rollback
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (state.isHillBalanced) "HILL BALANCED" else if (state.inBiteZone) "BITE ZONE" else "CLUTCH LOCK",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = when {
                            state.isHillBalanced -> RacingEmerald
                            state.inBiteZone -> SignalAmber
                            else -> CockpitTextSecondary
                        },
                    )
                    Text(
                        text = "${(state.clutchEngagement * 100).roundToInt()}%",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = CockpitTextPrimary,
                    )
                }

                // Bite coupling bar with dynamic proportional bite-zone band
                androidx.compose.foundation.layout.BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .background(AsphaltDeep, RoundedCornerShape(6.dp)),
                ) {
                    val zoneStart = maxWidth * 0.14f
                    val zoneWidth = maxWidth * 0.56f
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = zoneStart)
                            .width(zoneWidth)
                            .background(SignalAmber.copy(alpha = 0.24f), RoundedCornerShape(4.dp)),
                    )
                    val barColor = when {
                        state.isHillBalanced -> RacingEmerald
                        state.inBiteZone -> SignalAmber
                        else -> CockpitTextPrimary.copy(alpha = 0.85f)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(state.clutchEngagement.coerceIn(0f, 1f))
                            .background(barColor, RoundedCornerShape(6.dp)),
                    )
                }

                // Clutch temperature & rollback compact telemetry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "TEMP",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = CockpitTextMuted,
                        )
                        Box(
                            modifier = Modifier
                                .width(50.dp)
                                .height(6.dp)
                                .background(AsphaltDeep, RoundedCornerShape(3.dp)),
                        ) {
                            val tempColor = when {
                                state.clutchTemp > 0.7f -> TachCrimson
                                state.clutchTemp > 0.4f -> SignalAmber
                                else -> RacingEmerald
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(state.clutchTemp.coerceIn(0.05f, 1f))
                                    .background(tempColor, RoundedCornerShape(3.dp)),
                            )
                        }
                    }

                    if (!state.stage.isPractice) {
                        Text(
                            text = "ROLL ${String.format("%.1f", state.maxRollbackMeters)}m",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.sp,
                            color = if (state.maxRollbackMeters > state.stage.maxAllowedRollbackM) TachCrimson else CockpitTextSecondary,
                        )
                    }
                }
            }

            // Right: Digital speed + Gear badge + Warning lamp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${state.speedKmh.roundToInt()}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = CockpitTextPrimary,
                        lineHeight = 24.sp,
                    )
                    Text(
                        text = stringResource(R.string.label_kmh),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = CockpitTextSecondary,
                    )
                }

                // Active gear indicator tile
                val gearColor = when {
                    state.isStalled -> TachCrimson
                    state.gear.label == "R" -> SignalAmber
                    state.gear.label == "N" -> CockpitTextSecondary
                    else -> RacingEmerald
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CockpitBezel,
                    border = BorderStroke(1.5.dp, gearColor.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .width(42.dp)
                        .height(54.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = state.gear.label,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = gearColor,
                            lineHeight = 22.sp,
                        )
                        Text(
                            text = if (state.isStalled) "OFF" else if (state.handbrakeEngaged) "P" else "OK",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = if (state.isStalled || state.handbrakeEngaged) TachCrimson else CockpitTextMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RpmGauge(
    rpm: Float,
    isStalled: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx()
            val arcSize = size.height.coerceAtMost(size.width) * 1.12f
            val topLeft = Offset((size.width - arcSize) * 0.5f, 8.dp.toPx())
            val arcRect = Size(arcSize, arcSize)

            val startAngle = 155f
            val sweepTotal = 230f

            // Background track
            drawArc(
                color = AsphaltDeep,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcRect,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            // Optimal bite launch band (1500 - 2800 rpm)
            val launchStart = startAngle + (1500f / ClutchPhysicsEngine.MAX_RPM) * sweepTotal
            val launchSweep = ((2800f - 1500f) / ClutchPhysicsEngine.MAX_RPM) * sweepTotal
            drawArc(
                color = RacingEmerald.copy(alpha = 0.65f),
                startAngle = launchStart,
                sweepAngle = launchSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcRect,
                style = Stroke(width = stroke * 0.72f, cap = StrokeCap.Butt),
            )

            // Redline zone (5400 - 6500 rpm)
            val redStart = startAngle + (5400f / ClutchPhysicsEngine.MAX_RPM) * sweepTotal
            val redSweep = ((6500f - 5400f) / ClutchPhysicsEngine.MAX_RPM) * sweepTotal
            drawArc(
                color = TachCrimson,
                startAngle = redStart,
                sweepAngle = redSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcRect,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            // Live RPM progress arc
            val norm = (rpm / ClutchPhysicsEngine.MAX_RPM).coerceIn(0f, 1f)
            val needleColor = when {
                isStalled -> TachCrimson
                rpm < ClutchPhysicsEngine.SHUDDER_RPM -> SignalAmber
                rpm >= ClutchPhysicsEngine.REDLINE_RPM -> TachCrimson
                else -> SignalAmber
            }
            if (norm > 0.01f) {
                drawArc(
                    color = needleColor,
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * norm,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcRect,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }

            // Needle tick
            val center = Offset(topLeft.x + arcSize * 0.5f, topLeft.y + arcSize * 0.5f)
            val rad = (startAngle + sweepTotal * norm) * (PI.toFloat() / 180f)
            val tip = Offset(center.x + cos(rad) * (arcSize * 0.43f), center.y + sin(rad) * (arcSize * 0.43f))
            val inner = Offset(center.x + cos(rad) * (arcSize * 0.20f), center.y + sin(rad) * (arcSize * 0.20f))
            drawLine(
                color = Color.White,
                start = inner,
                end = tip,
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        Column(
            modifier = Modifier.padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (isStalled) "STALL" else "${rpm.roundToInt()}",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (isStalled) TachCrimson else CockpitTextPrimary,
            )
            Text(
                text = stringResource(R.string.label_rpm),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                color = CockpitTextMuted,
            )
        }
    }
}
