package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
import com.example.ui.theme.TachCrimson
import kotlin.math.roundToInt

@Composable
fun DrivingTestScreen(
    state: DrivingUiState,
    onFrameStep: (Float) -> Unit,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onToggleAudio: () -> Unit,
    onToggleHaptics: () -> Unit,
    onClutchChange: (Float) -> Unit,
    onBrakeChange: (Float) -> Unit,
    onGasChange: (Float) -> Unit,
    onShiftGear: (Gear) -> Unit,
    onToggleHandbrake: () -> Unit,
    onStartIgnition: () -> Unit,
    onPracticeSlopeChange: (Float) -> Unit,
    onToggleClutchHold: () -> Unit,
    onToggleBiteGuide: () -> Unit,
    onNextStage: (Int) -> Unit,
) {
    BackHandler(onBack = onBack)

    // 60 Hz frame-paced physics loop
    LaunchedEffect(state.stage.id, state.isComplete) {
        var lastNanos = 0L
        while (!state.isComplete) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    onFrameStep(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top HUD bar
            TopHudBar(
                title = state.stage.title,
                isPractice = state.stage.isPractice,
                score = state.currentScore,
                audioEnabled = state.audioEnabled,
                hapticsEnabled = state.hapticsEnabled,
                onBack = onBack,
                onReset = onReset,
                onToggleAudio = onToggleAudio,
                onToggleHaptics = onToggleHaptics,
            )

            // Free Practice quick controls bar
            if (state.stage.isPractice) {
                PracticeControlsBar(
                    slopeDeg = state.practiceSlopeDeg,
                    clutchHold = state.clutchHoldEnabled,
                    guideEnabled = state.showBiteGuide,
                    onSlopeChange = onPracticeSlopeChange,
                    onToggleClutchHold = onToggleClutchHold,
                    onToggleGuide = onToggleBiteGuide,
                )
            }

            // Side-view 2D Road Canvas (~46% height)
            RoadCanvas(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (state.stage.isPractice) 0.40f else 0.44f),
            )

            // Instrument Cluster (~12% height)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                InstrumentCluster(state = state)
            }

            // Multi-touch Pedals & H-Gate Shifter Deck (~42% height)
            PedalAndShifterDeck(
                state = state,
                onClutchChange = onClutchChange,
                onBrakeChange = onBrakeChange,
                onGasChange = onGasChange,
                onShiftGear = onShiftGear,
                onToggleHandbrake = onToggleHandbrake,
                onStartIgnition = onStartIgnition,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.43f),
            )
        }

        // Animated Exam Result Sheet overlay
        val result = state.examResult
        if (result != null) {
            ExamResultOverlay(
                result = result,
                onRetry = onReset,
                onNextStage = onNextStage,
                onBackToStages = onBack,
            )
        }
    }
}

@Composable
private fun TopHudBar(
    title: String,
    isPractice: Boolean,
    score: Int,
    audioEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onToggleAudio: () -> Unit,
    onToggleHaptics: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CockpitPanel)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("hud_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back_home),
                tint = CockpitTextPrimary,
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = CockpitTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!isPractice) {
                Text(
                    text = "SCORE $score",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = when {
                        score >= 85 -> RacingEmerald
                        score >= 60 -> SignalAmber
                        else -> TachCrimson
                    },
                )
            }
        }

        IconButton(
            onClick = onToggleAudio,
            modifier = Modifier.testTag("hud_audio_toggle"),
        ) {
            Icon(
                imageVector = if (audioEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(R.string.cd_toggle_audio),
                tint = if (audioEnabled) SignalAmber else CockpitTextMuted,
                modifier = Modifier.size(21.dp),
            )
        }

        IconButton(
            onClick = onToggleHaptics,
            modifier = Modifier.testTag("hud_haptics_toggle"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Vibration,
                contentDescription = stringResource(R.string.cd_toggle_haptics),
                tint = if (hapticsEnabled) SignalAmber else CockpitTextMuted,
                modifier = Modifier.size(21.dp),
            )
        }

        IconButton(
            onClick = onReset,
            modifier = Modifier.testTag("hud_reset_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.cd_reset_stage),
                tint = CockpitTextPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun PracticeControlsBar(
    slopeDeg: Float,
    clutchHold: Boolean,
    guideEnabled: Boolean,
    onSlopeChange: (Float) -> Unit,
    onToggleClutchHold: () -> Unit,
    onToggleGuide: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CockpitBezel)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "${if (slopeDeg.roundToInt() > 0) "+" else ""}${slopeDeg.roundToInt()}°",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = SignalAmber,
            modifier = Modifier.width(36.dp),
        )

        Slider(
            value = slopeDeg,
            onValueChange = onSlopeChange,
            valueRange = -15f..15f,
            colors = SliderDefaults.colors(
                thumbColor = SignalAmber,
                activeTrackColor = SignalAmber,
                inactiveTrackColor = AsphaltDeep,
            ),
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .testTag("practice_slope_slider"),
        )

        ToggleChip(
            label = stringResource(R.string.label_hold),
            active = clutchHold,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (clutchHold) SignalAmber else CockpitTextSecondary,
                    modifier = Modifier.size(14.dp),
                )
            },
            onClick = onToggleClutchHold,
            modifier = Modifier.testTag("practice_hold_toggle"),
        )

        ToggleChip(
            label = stringResource(R.string.label_guide),
            active = guideEnabled,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = if (guideEnabled) SignalAmber else CockpitTextSecondary,
                    modifier = Modifier.size(14.dp),
                )
            },
            onClick = onToggleGuide,
            modifier = Modifier.testTag("practice_guide_toggle"),
        )
    }
}

@Composable
private fun ToggleChip(
    label: String,
    active: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) SignalAmberSoft else CockpitPanel,
        border = BorderStroke(1.dp, if (active) SignalAmber else CockpitHairline),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            icon()
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = if (active) SignalAmber else CockpitTextSecondary,
            )
        }
    }
}
