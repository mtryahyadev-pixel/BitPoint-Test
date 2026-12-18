package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.StageCatalog
import com.example.game.StageDefinition
import com.example.game.StageProgress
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

@Composable
fun HomeScreen(
    progress: Map<Int, StageProgress>,
    onStartExam: () -> Unit,
    onStartPractice: () -> Unit,
    onSelectStage: (Int) -> Unit,
) {
    val totalStars = progress.values.sumOf { it.bestStars }
    val maxStars = StageCatalog.stages.size * 3

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HeroCard(
                    totalStars = totalStars,
                    maxStars = maxStars,
                    onStartExam = onStartExam,
                    onStartPractice = onStartPractice,
                )
            }

            item {
                PrimerStrip()
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.section_exam_stages).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = CockpitTextSecondary,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = "${progress.count { it.value.completed }} / ${StageCatalog.stages.size} PASSED",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalAmber,
                    )
                }
            }

            items(StageCatalog.stages, key = { it.id }) { stage ->
                StageCard(
                    stage = stage,
                    progress = progress[stage.id],
                    onClick = { onSelectStage(stage.id) },
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun HeroCard(
    totalStars: Int,
    maxStars: Int,
    onStartExam: () -> Unit,
    onStartPractice: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CockpitPanel,
        border = BorderStroke(1.dp, CockpitHairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_road_1797626436567),
                    contentDescription = stringResource(R.string.cd_hero_road),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Clean warm top-to-bottom scrim for crisp title contrast
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to AsphaltDeep.copy(alpha = 0.72f),
                                    0.45f to AsphaltDeep.copy(alpha = 0.12f),
                                    1.0f to CockpitPanel.copy(alpha = 0.96f),
                                ),
                            ),
                        ),
                )

                // Top header row inside hero art
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            color = Color.White,
                            letterSpacing = (-0.5).sp,
                        )
                        Text(
                            text = stringResource(R.string.tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }

                    // Stars tally chip
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AsphaltDeep.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, SignalAmber.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = stringResource(R.string.cd_stage_star),
                                tint = SignalAmber,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "$totalStars/$maxStars",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = CockpitTextPrimary,
                            )
                        }
                    }
                }
            }

            // Action CTA row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onStartExam,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalAmber,
                        contentColor = AsphaltDeep,
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(50.dp)
                        .testTag("start_exam_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_start_exam),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = onStartPractice,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CockpitHairline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CockpitBezel,
                        contentColor = CockpitTextPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("free_practice_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = SignalAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_free_practice),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimerStrip() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CockpitPanel,
        border = BorderStroke(1.dp, CockpitHairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = SignalAmber,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.section_how_it_works).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalAmber,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PrimerBadge(num = "1", text = "Clutch in\n→ Gear 1", modifier = Modifier.weight(1f))
                PrimerBadge(num = "2", text = "Ease up to\nBite Zone", modifier = Modifier.weight(1f))
                PrimerBadge(num = "3", text = "Gentle Gas\nRelease P", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PrimerBadge(num: String, text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CockpitBezel,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(SignalAmberSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = num,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = SignalAmber,
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = CockpitTextPrimary,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun StageCard(
    stage: StageDefinition,
    progress: StageProgress?,
    onClick: () -> Unit,
) {
    val completed = progress?.completed == true
    val borderColor = if (completed) RacingEmerald.copy(alpha = 0.48f) else CockpitHairline

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CockpitPanel,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("stage_card_${stage.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Number badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = if (completed) RacingEmerald.copy(alpha = 0.16f) else CockpitBezel,
                        shape = RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (completed) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = RacingEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text(
                        text = "0${stage.id}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = SignalAmber,
                    )
                }
            }

            // Title & slope metadata
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stage.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CockpitTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CockpitBezel,
                    ) {
                        Text(
                            text = stage.badgeSlope,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = SignalAmber,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = stage.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CockpitTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Right rating cluster
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    val stars = progress?.bestStars ?: 0
                    for (i in 1..3) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (i <= stars) SignalAmber else CockpitHairline,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                if (progress != null && progress.bestGrade.isNotEmpty()) {
                    Text(
                        text = "${progress.bestGrade} · ${progress.bestScore}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (progress.bestScore >= 85) RacingEmerald else CockpitTextPrimary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = CockpitTextMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
