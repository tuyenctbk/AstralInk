package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF252E47)

private val AstralDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianNight,
    primaryContainer = DeepBronze,
    onPrimaryContainer = LuminousAmber,
    secondary = JadeEmerald,
    onSecondary = ObsidianNight,
    secondaryContainer = DeepJade,
    onSecondaryContainer = JadeEmerald,
    tertiary = AstralViolet,
    onTertiary = ObsidianNight,
    tertiaryContainer = DeepViolet,
    onTertiaryContainer = AstralViolet,
    background = ObsidianNight,
    onBackground = IvoryInk,
    surface = DeepCelestial,
    onSurface = IvoryInk,
    surfaceVariant = SlateVelvet,
    onSurfaceVariant = MutedStarlight,
    surfaceContainerLowest = ObsidianNight,
    surfaceContainerLow = DeepCelestial,
    surfaceContainer = SlateVelvet,
    surfaceContainerHigh = ElevatedIndigo,
    surfaceContainerHighest = ElevatedIndigo,
    outline = BorderGoldSubtle,
    outlineVariant = ColorOutlineSubtle,
    error = CrimsonSoft,
    onError = ObsidianNight,
    errorContainer = DeepCrimson,
    onErrorContainer = CrimsonSoft
)

val AstralShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AstralInkTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AstralDarkColorScheme,
        typography = AstralTypography,
        shapes = AstralShapes,
        content = content
    )
}
