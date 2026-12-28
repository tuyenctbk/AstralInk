package com.example.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stores and broadcasts the user's selected Obsidian accent palette (Gold / Amethyst / Jade).
 */
object ThemePreferenceManager {

    private const val PREFS_NAME = "astral_ink_theme_prefs"
    private const val KEY_ACCENT = "selected_obsidian_accent"

    private val _accentFlow = MutableStateFlow(AstralAccentPalette.GOLD)
    val accentFlow: StateFlow<AstralAccentPalette> = _accentFlow.asStateFlow()

    fun load(context: Context): AstralAccentPalette {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedKey = prefs.getString(KEY_ACCENT, AstralAccentPalette.GOLD.key)
        val palette = AstralAccentPalette.fromKey(savedKey)
        _accentFlow.value = palette
        return palette
    }

    fun setAccent(context: Context, palette: AstralAccentPalette) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ACCENT, palette.key).apply()
        _accentFlow.value = palette
    }
}
