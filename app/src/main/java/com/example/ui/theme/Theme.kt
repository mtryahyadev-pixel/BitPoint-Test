package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BitePointColorScheme = darkColorScheme(
    primary = SignalAmber,
    onPrimary = AsphaltDeep,
    primaryContainer = SignalAmberSoft,
    onPrimaryContainer = SignalAmberGlow,
    secondary = RacingEmerald,
    onSecondary = AsphaltDeep,
    secondaryContainer = RacingEmeraldSoft,
    onSecondaryContainer = RacingEmerald,
    tertiary = CoolantSky,
    onTertiary = AsphaltDeep,
    error = TachCrimson,
    onError = CockpitTextPrimary,
    errorContainer = TachCrimsonSoft,
    onErrorContainer = TachCrimson,
    background = AsphaltDeep,
    onBackground = CockpitTextPrimary,
    surface = CockpitPanel,
    onSurface = CockpitTextPrimary,
    surfaceVariant = CockpitBezel,
    onSurfaceVariant = CockpitTextSecondary,
    outline = CockpitHairline,
    outlineVariant = CockpitBezel,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BitePointTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BitePointColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
