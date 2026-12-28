package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF252E47)

val LocalAstralAccent = staticCompositionLocalOf { AstralAccentPalette.GOLD }

private fun buildColorScheme(palette: AstralAccentPalette) = darkColorScheme(
    primary = palette.primary,
    onPrimary = palette.background,
    primaryContainer = palette.container,
    onPrimaryContainer = palette.highlight,
    secondary = when (palette) {
        AstralAccentPalette.JADE -> ChampagneGold
        else -> JadeEmerald
    },
    onSecondary = palette.background,
    secondaryContainer = when (palette) {
        AstralAccentPalette.JADE -> DeepBronze
        else -> DeepJade
    },
    onSecondaryContainer = when (palette) {
        AstralAccentPalette.JADE -> LuminousAmber
        else -> JadeEmerald
    },
    tertiary = when (palette) {
        AstralAccentPalette.AMETHYST -> ChampagneGold
        else -> AstralViolet
    },
    onTertiary = palette.background,
    tertiaryContainer = when (palette) {
        AstralAccentPalette.AMETHYST -> DeepBronze
        else -> DeepViolet
    },
    onTertiaryContainer = when (palette) {
        AstralAccentPalette.AMETHYST -> LuminousAmber
        else -> AstralViolet
    },
    background = palette.background,
    onBackground = IvoryInk,
    surface = palette.surface,
    onSurface = IvoryInk,
    surfaceVariant = palette.surfaceVariant,
    onSurfaceVariant = MutedStarlight,
    surfaceContainerLowest = palette.background,
    surfaceContainerLow = palette.surface,
    surfaceContainer = palette.surfaceVariant,
    surfaceContainerHigh = palette.surfaceVariant,
    surfaceContainerHighest = palette.outline,
    outline = palette.outline,
    outlineVariant = ColorOutlineSubtle,
    error = CrimsonSoft,
    onError = palette.background,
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
    accent: AstralAccentPalette = AstralAccentPalette.GOLD,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAstralAccent provides accent) {
        MaterialTheme(
            colorScheme = buildColorScheme(accent),
            typography = AstralTypography,
            shapes = AstralShapes,
            content = content
        )
    }
}

