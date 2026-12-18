package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ExamResult
import com.example.game.StageCatalog
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.CockpitBezel
import com.example.ui.theme.CockpitHairline
import com.example.ui.theme.CockpitPanel
import com.example.ui.theme.CockpitTextMuted
import com.example.ui.theme.CockpitTextPrimary
import com.example.ui.theme.CockpitTextSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RacingEmerald
import com.example.ui.theme.RacingEmeraldSoft
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TachCrimson
import com.example.ui.theme.TachCrimsonSoft
import kotlin.math.roundToInt

@Composable
fun ExamResultOverlay(
    result: ExamResult,
    onRetry: () -> Unit,
    onNextStage: (Int) -> Unit,
    onBackToStages: () -> Unit,
) {
    val nextStage = StageCatalog.nextAfter(result.stageId)
    val accent = if (result.passed) RacingEmerald else TachCrimson
    val accentBg = if (result.passed) RacingEmeraldSoft else TachCrimsonSoft

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep.copy(alpha = 0.78f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CockpitPanel,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Status pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentBg,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = if (result.passed) stringResource(R.string.result_passed) else stringResource(R.string.result_failed),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = accent,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                }

                Text(
                    text = result.stageTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = CockpitTextPrimary,
                )

                // Letter grade emblem + Stars
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(accentBg, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = result.letterGrade,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            color = accent,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (i in 1..3) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (i <= result.stars) SignalAmber else CockpitHairline,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        Text(
                            text = "${result.score} / 100 pts",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = CockpitTextPrimary,
                        )
                    }
                }

                if (result.failReason != null) {
                    Text(
                        text = result.failReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = TachCrimson,
                    )
                }

                // Telemetry grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatChip(
                        label = stringResource(R.string.result_time_label),
                        value = "${String.format("%.1f", result.elapsedSeconds)}s",
                        modifier = Modifier.weight(1f),
                    )
                    StatChip(
                        label = stringResource(R.string.result_stalls_label),
                        value = "${result.stallCount}",
                        highlight = result.stallCount > 0,
                        modifier = Modifier.weight(1f),
                    )
                    StatChip(
                        label = stringResource(R.string.result_rollback_label),
                        value = "${String.format("%.1f", result.maxRollbackMeters)}m",
                        modifier = Modifier.weight(1f),
                    )
                    StatChip(
                        label = stringResource(R.string.result_heat_label),
                        value = "${(result.peakClutchTemp * 100).roundToInt()}%",
                        highlight = result.peakClutchTemp > 0.7f,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Examiner Fault Sheet
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CockpitBezel,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.result_faults_title).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = CockpitTextSecondary,
                        )

                        if (result.faults.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = RacingEmerald,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.result_clean_drive),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RacingEmerald,
                                )
                            }
                        } else {
                            result.faults.forEachIndexed { idx, fault ->
                                if (idx > 0) HorizontalDivider(color = CockpitHairline.copy(alpha = 0.6f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = TachCrimson,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Column {
                                            Text(
                                                text = fault.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = CockpitTextPrimary,
                                            )
                                            Text(
                                                text = fault.detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CockpitTextMuted,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "-${fault.penalty}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = TachCrimson,
                                    )
                                }
                            }
                        }
                    }
                }

                // Actions
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (result.passed && nextStage != null) {
                        Button(
                            onClick = { onNextStage(nextStage.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalAmber,
                                contentColor = AsphaltDeep,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("result_next_stage_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.btn_next_stage),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CockpitHairline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CockpitBezel,
                                contentColor = CockpitTextPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_retry_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_retry), style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onBackToStages,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CockpitHairline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CockpitBezel,
                                contentColor = CockpitTextPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_stages_button"),
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_stages), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = CockpitBezel,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = if (highlight) TachCrimson else CockpitTextPrimary,
            )
            Text(
                text = label.uppercase(),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                color = CockpitTextMuted,
            )
        }
    }
}
