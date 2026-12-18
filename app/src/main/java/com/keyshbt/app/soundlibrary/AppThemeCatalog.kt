package com.keyshbt.app.soundlibrary

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppThemeId(val label: String, val isDark: Boolean) {
    STAGE_NEON("Palco Neon Escuro", true),
    STUDIO_AMBER("Estúdio Âmbar Quente", true),
    OCEAN_PRO("Oceano Profundo", true),
    PIANO_LIGHT("Piano Clássico Claro", false),
    EMERALD_LIVE("Esmeralda ao Vivo", true),
    COPPER_SLATE("Cobre & Grafite", true)
}

object ThemePrefs {
    private const val PREFS = "keys_hbt_theme_prefs"
    private const val KEY = "selected_theme"

    fun load(context: Context): AppThemeId {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return runCatching { AppThemeId.valueOf(raw ?: "") }.getOrDefault(AppThemeId.STAGE_NEON)
    }

    fun save(context: Context, themeId: AppThemeId) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, themeId.name).apply()
    }
}

fun colorSchemeFor(themeId: AppThemeId): ColorScheme = when (themeId) {
    AppThemeId.STAGE_NEON -> darkColorScheme(
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFFB388FF),
        background = Color(0xFF0B0E14),
        surface = Color(0xFF141923)
    )
    AppThemeId.STUDIO_AMBER -> darkColorScheme(
        primary = Color(0xFFFFB74D),
        secondary = Color(0xFFFF8A65),
        background = Color(0xFF120F0C),
        surface = Color(0xFF1E1914)
    )
    AppThemeId.OCEAN_PRO -> darkColorScheme(
        primary = Color(0xFF26C6DA),
        secondary = Color(0xFF80DEEA),
        background = Color(0xFF08141E),
        surface = Color(0xFF102230)
    )
    AppThemeId.PIANO_LIGHT -> lightColorScheme(
        primary = Color(0xFF2B2D42),
        secondary = Color(0xFF8D5B4C),
        background = Color(0xFFF7F4EE),
        surface = Color(0xFFFFFFFF)
    )
    AppThemeId.EMERALD_LIVE -> darkColorScheme(
        primary = Color(0xFF2EE6A6),
        secondary = Color(0xFF80CBC4),
        background = Color(0xFF081410),
        surface = Color(0xFF11221C)
    )
    AppThemeId.COPPER_SLATE -> darkColorScheme(
        primary = Color(0xFFD9825B),
        secondary = Color(0xFF90A4AE),
        background = Color(0xFF111317),
        surface = Color(0xFF1B1F26)
    )
}

@Composable
fun KeysHbtAppTheme(themeId: AppThemeId, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colorSchemeFor(themeId), content = content)
}
