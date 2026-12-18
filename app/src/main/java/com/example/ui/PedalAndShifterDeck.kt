package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ClutchPhysicsEngine
import com.example.game.DrivingUiState
import com.example.game.Gear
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
import com.example.ui.theme.SignalAmberSoft
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TachCrimson
import com.example.ui.theme.TachCrimsonSoft
import kotlin.math.roundToInt

/**
 * Cockpit deck featuring 3 independent multi-touch draggable vertical pedals
 * (Clutch, Brake, Gas) plus an H-gate manual shifter, Handbrake (P), and Ignition Start.
 */
@Composable
fun PedalAndShifterDeck(
    state: DrivingUiState,
    onClutchChange: (Float) -> Unit,
    onBrakeChange: (Float) -> Unit,
    onGasChange: (Float) -> Unit,
    onShiftGear: (Gear) -> Unit,
    onToggleHandbrake: () -> Unit,
    onStartIgnition: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = CockpitPanel,
        border = BorderStroke(1.dp, CockpitHairline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left: Draggable vertical CLUTCH pedal with highlighted bite zone
            VerticalPedal(
                label = stringResource(R.string.label_clutch),
                value = state.clutchPressed,
                accentColor = SignalAmber,
                isClutch = true,
                inBiteZone = state.inBiteZone,
                holdOnRelease = state.clutchHoldEnabled,
                onValueChange = onClutchChange,
                modifier = Modifier
                    .weight(1.12f)
                    .fillMaxHeight()
                    .testTag("pedal_clutch"),
            )

            // Center-Left: BRAKE pedal
            VerticalPedal(
                label = stringResource(R.string.label_brake),
                value = state.brakePressed,
                accentColor = TachCrimson,
                isClutch = false,
                inBiteZone = false,
                holdOnRelease = false,
                onValueChange = onBrakeChange,
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
                    .testTag("pedal_brake"),
            )

            // Center-Right: GAS pedal
            VerticalPedal(
                label = stringResource(R.string.label_gas),
                value = state.gasPressed,
                accentColor = RacingEmerald,
                isClutch = false,
                inBiteZone = false,
                holdOnRelease = false,
                onValueChange = onGasChange,
                modifier = Modifier
                    .weight(0.94f)
                    .fillMaxHeight()
                    .testTag("pedal_gas"),
            )

            // Right: Compact H-Gate Shifter + Handbrake + Ignition Start
            ShifterConsole(
                gear = state.gear,
                clutchReady = state.clutchPressed >= ClutchPhysicsEngine.SHIFT_CLUTCH_THRESHOLD || state.isStalled,
                handbrakeEngaged = state.handbrakeEngaged,
                isStalled = state.isStalled,
                onShiftGear = onShiftGear,
                onToggleHandbrake = onToggleHandbrake,
                onStartIgnition = onStartIgnition,
                modifier = Modifier
                    .width(116.dp)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun VerticalPedal(
    label: String,
    value: Float,
    accentColor: Color,
    isClutch: Boolean,
    inBiteZone: Boolean,
    holdOnRelease: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeBorder by animateColorAsState(
        targetValue = when {
            isClutch && inBiteZone -> SignalAmber
            value > 0.05f -> accentColor.copy(alpha = 0.72f)
            else -> CockpitHairline
        },
        animationSpec = tween(120),
        label = "pedal_border",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Header readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = if (isClutch && inBiteZone) SignalAmber else CockpitTextSecondary,
                letterSpacing = 0.6.sp,
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = if (value > 0.05f) accentColor else CockpitTextMuted,
            )
        }

        // Interactive vertical pedal track with independent per-pointer tracking
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(AsphaltDeep, RoundedCornerShape(16.dp))
                .pointerInput(holdOnRelease) {
                    var activePointer: PointerId? = null
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val pad = h * 0.08f
                            val usable = (h - pad * 2f).coerceAtLeast(1f)

                            if (activePointer == null) {
                                val down = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                                if (down != null) {
                                    activePointer = down.id
                                    val fraction = ((down.position.y - pad) / usable).coerceIn(0f, 1f)
                                    onValueChange(fraction)
                                    down.consume()
                                }
                            } else {
                                val tracked = event.changes.firstOrNull { it.id == activePointer }
                                if (tracked == null || !tracked.pressed) {
                                    activePointer = null
                                    if (!holdOnRelease) {
                                        onValueChange(0f)
                                    }
                                    tracked?.consume()
                                } else {
                                    val fraction = ((tracked.position.y - pad) / usable).coerceIn(0f, 1f)
                                    onValueChange(fraction)
                                    tracked.consume()
                                }
                            }
                        }
                    }
                },
        ) {
            // Render track rails, bite band, machined metal pedal plate & grip grooves
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val pad = h * 0.08f
                val usable = h - pad * 2f

                // Outer frame
                drawRoundRect(
                    color = activeBorder,
                    topLeft = Offset(1f, 1f),
                    size = Size(w - 2f, h - 2f),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = if (isClutch && inBiteZone) 2.5.dp.toPx() else 1.dp.toPx(),
                    ),
                )

                // Machined guide rail
                val railX = w * 0.5f
                drawLine(
                    color = CockpitBezel,
                    start = Offset(railX, pad),
                    end = Offset(railX, h - pad),
                    strokeWidth = 8.dp.toPx(),
                )

                // Glowing amber Bite Zone bracket band on Clutch track
                if (isClutch) {
                    val topY = pad + usable * ClutchPhysicsEngine.BITE_ZONE_TOP
                    val botY = pad + usable * ClutchPhysicsEngine.BITE_ZONE_BOTTOM
                    drawRoundRect(
                        color = if (inBiteZone) SignalAmber.copy(alpha = 0.34f) else SignalAmber.copy(alpha = 0.14f),
                        topLeft = Offset(8.dp.toPx(), topY),
                        size = Size(w - 16.dp.toPx(), botY - topY),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                    drawLine(
                        color = SignalAmber.copy(alpha = 0.72f),
                        start = Offset(8.dp.toPx(), topY),
                        end = Offset(w - 8.dp.toPx(), topY),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                    drawLine(
                        color = SignalAmber.copy(alpha = 0.72f),
                        start = Offset(8.dp.toPx(), botY),
                        end = Offset(w - 8.dp.toPx(), botY),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                }

                // Active travel fill bar
                val plateY = pad + usable * value
                if (value > 0.01f) {
                    drawLine(
                        color = accentColor.copy(alpha = 0.85f),
                        start = Offset(railX, pad),
                        end = Offset(railX, plateY),
                        strokeWidth = 6.dp.toPx(),
                    )
                }

                // Grooved pedal plate sliding vertically
                val plateW = (w - 18.dp.toPx()).coerceAtLeast(36f)
                val plateH = 38.dp.toPx().coerceAtMost(h * 0.25f)
                val topLeft = Offset((w - plateW) * 0.5f, (plateY - plateH * 0.5f).coerceIn(6f, h - plateH - 6f))
                drawRoundRect(
                    color = if (isClutch && inBiteZone) SignalAmber else CockpitBezel,
                    topLeft = topLeft,
                    size = Size(plateW, plateH),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                )
                drawRoundRect(
                    color = if (value > 0.04f) accentColor else CockpitHairline,
                    topLeft = topLeft,
                    size = Size(plateW, plateH),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                )

                // Grip ribs on pedal plate
                val ribColor = if (isClutch && inBiteZone) AsphaltDeep.copy(alpha = 0.7f) else CockpitHairline
                for (i in 1..3) {
                    val ry = topLeft.y + plateH * (i / 4f)
                    drawLine(
                        color = ribColor,
                        start = Offset(topLeft.x + 10.dp.toPx(), ry),
                        end = Offset(topLeft.x + plateW - 10.dp.toPx(), ry),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
            }

            if (isClutch) {
                if (holdOnRelease) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = SignalAmber,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(14.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.label_bite),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = if (inBiteZone) SignalAmber else SignalAmber.copy(alpha = 0.7f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun ShifterConsole(
    gear: Gear,
    clutchReady: Boolean,
    handbrakeEngaged: Boolean,
    isStalled: Boolean,
    onShiftGear: (Gear) -> Unit,
    onToggleHandbrake: () -> Unit,
    onStartIgnition: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (clutchReady) "SHIFT OK" else "CLUTCH IN",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = if (clutchReady) RacingEmerald else CockpitTextMuted,
        )

        // Compact H-gate buttons (1 / 2 on top, N / R below)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(AsphaltDeep, RoundedCornerShape(14.dp))
                .padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                GearTile(
                    gear = Gear.FIRST,
                    selected = gear == Gear.FIRST,
                    onClick = { onShiftGear(Gear.FIRST) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("gear_1_button"),
                )
                GearTile(
                    gear = Gear.SECOND,
                    selected = gear == Gear.SECOND,
                    onClick = { onShiftGear(Gear.SECOND) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("gear_2_button"),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                GearTile(
                    gear = Gear.NEUTRAL,
                    selected = gear == Gear.NEUTRAL,
                    onClick = { onShiftGear(Gear.NEUTRAL) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("gear_n_button"),
                )
                GearTile(
                    gear = Gear.REVERSE,
                    selected = gear == Gear.REVERSE,
                    onClick = { onShiftGear(Gear.REVERSE) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("gear_r_button"),
                )
            }
        }

        // Handbrake (P) toggle button
        val cdHandbrake = stringResource(R.string.cd_handbrake)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (handbrakeEngaged) TachCrimsonSoft else CockpitBezel,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (handbrakeEngaged) TachCrimson else CockpitHairline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(onClick = onToggleHandbrake)
                .semantics { contentDescription = cdHandbrake }
                .testTag("handbrake_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (handbrakeEngaged) "(P) ON" else "(P) OFF",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (handbrakeEngaged) TachCrimson else CockpitTextSecondary,
                )
            }
        }

        // Ignition START button (pulses when stalled!)
        val cdStart = stringResource(R.string.cd_ignition)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isStalled) SignalAmberSoft else CockpitBezel,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (isStalled) SignalAmber else CockpitHairline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(enabled = isStalled, onClick = onStartIgnition)
                .semantics { contentDescription = cdStart }
                .testTag("ignition_start_button"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = if (isStalled) SignalAmber else CockpitTextMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.label_start_engine),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (isStalled) SignalAmber else CockpitTextMuted,
                )
            }
        }
    }
}

@Composable
private fun GearTile(
    gear: Gear,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeColor = when {
        !selected -> CockpitTextSecondary
        gear == Gear.REVERSE -> SignalAmber
        gear == Gear.NEUTRAL -> CockpitTextPrimary
        else -> RacingEmerald
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) activeColor.copy(alpha = 0.2f) else CockpitBezel,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) activeColor else CockpitHairline,
        ),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = gear.label,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = activeColor,
            )
        }
    }
}
