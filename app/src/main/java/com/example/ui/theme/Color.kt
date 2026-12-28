package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Midnight Celestial Atelier — Luxury Dark Editorial Palette
val ObsidianNight = Color(0xFF0A0E1A)
val DeepCelestial = Color(0xFF11172A)
val SlateVelvet = Color(0xFF182038)
val ElevatedIndigo = Color(0xFF212B4A)
val BorderGoldSubtle = Color(0xFF333B54)

val ChampagneGold = Color(0xFFE4BE73)
val LuminousAmber = Color(0xFFF6D99A)
val DeepBronze = Color(0xFF3D2E10)
val AntiqueGoldMuted = Color(0xFFA8894B)

val JadeEmerald = Color(0xFF4FD1A5)
val DeepJade = Color(0xFF0E352A)

val AstralViolet = Color(0xFFA88BFF)
val DeepViolet = Color(0xFF251A4A)

val RoseQuartz = Color(0xFFEB8B9E)
val CrimsonSoft = Color(0xFFFF7A85)
val DeepCrimson = Color(0xFF47151D)

val IvoryInk = Color(0xFFF4F0E8)
val WarmParchment = Color(0xFFD8D1C4)
val MutedStarlight = Color(0xFF9AA3BA)

// Five Element Semantic Colors (Ngũ Hành)
val ElementWood = Color(0xFF56C994)
val ElementFire = Color(0xFFF07B67)
val ElementEarth = Color(0xFFE3B866)
val ElementMetal = Color(0xFFC8D2E3)
val ElementWater = Color(0xFF5FA8F5)

// Selectable Obsidian Accent Variants
val AmethystPrimary = Color(0xFFC4A7FF)
val AmethystHighlight = Color(0xFFE0D1FF)
val AmethystContainer = Color(0xFF2B1F4D)
val AmethystBg = Color(0xFF0C0A1B)
val AmethystSurface = Color(0xFF14112B)
val AmethystSurfaceVariant = Color(0xFF1E1A3D)
val AmethystOutline = Color(0xFF3E3563)

val JadePrimary = Color(0xFF59DFB5)
val JadeHighlight = Color(0xFF9AF2D4)
val JadeContainer = Color(0xFF103A2E)
val JadeBg = Color(0xFF081412)
val JadeSurface = Color(0xFF0F201D)
val JadeSurfaceVariant = Color(0xFF172D29)
val JadeOutline = Color(0xFF2D4F48)

enum class AstralAccentPalette(
    val key: String,
    val primary: Color,
    val highlight: Color,
    val container: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val outline: Color
) {
    GOLD(
        key = "GOLD",
        primary = ChampagneGold,
        highlight = LuminousAmber,
        container = DeepBronze,
        background = ObsidianNight,
        surface = DeepCelestial,
        surfaceVariant = SlateVelvet,
        outline = BorderGoldSubtle
    ),
    AMETHYST(
        key = "AMETHYST",
        primary = AmethystPrimary,
        highlight = AmethystHighlight,
        container = AmethystContainer,
        background = AmethystBg,
        surface = AmethystSurface,
        surfaceVariant = AmethystSurfaceVariant,
        outline = AmethystOutline
    ),
    JADE(
        key = "JADE",
        primary = JadePrimary,
        highlight = JadeHighlight,
        container = JadeContainer,
        background = JadeBg,
        surface = JadeSurface,
        surfaceVariant = JadeSurfaceVariant,
        outline = JadeOutline
    );

    companion object {
        fun fromKey(key: String?): AstralAccentPalette =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GOLD
    }
}

