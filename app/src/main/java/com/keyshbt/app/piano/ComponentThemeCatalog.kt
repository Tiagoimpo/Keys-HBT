package com.keyshbt.app.piano

import android.content.Context
import androidx.compose.ui.graphics.Color

enum class KeyboardThemeStyle(
    val label: String,
    val whiteTop: Long,
    val whiteBottom: Long,
    val blackBase: Long,
    val glow: Long,
    val frameBorder: Long,
    val rainbow: Boolean = false
) {
    NEON_CYAN("Ciano Palco", 0xFFF4F8FC, 0xFFDCE6F2, 0xFF121722, 0xFF00E5FF, 0xFF00E5FF),
    IVORY_CLASSIC("Marfim Real", 0xFFFFFDF7, 0xFFEAE2D3, 0xFF231E1A, 0xFFD4A359, 0xFFB8925A),
    NORD_CHARCOAL("Carvão Nord", 0xFFEDEFF2, 0xFFC9CFD8, 0xFF1B1014, 0xFFFF4D6D, 0xFFFF4D6D),
    GOLD_GRAND("Ouro Fantom", 0xFFFBF6E9, 0xFFE2D3B0, 0xFF19150E, 0xFFFFB703, 0xFFFFB703),
    MINT_STAGE("Menta ao Vivo", 0xFFF2FBF7, 0xFFD2ECE2, 0xFF0D1D18, 0xFF2EE6A6, 0xFF2EE6A6),
    ALL_BLACK("Teclas Pretas", 0xFF353B46, 0xFF171C25, 0xFF05070B, 0xFF55D9D1, 0xFF55D9D1),
    PURPLE_NEON("Roxo Neon", 0xFFD8B8FF, 0xFF503080, 0xFF10091B, 0xFFB16AFF, 0xFFB16AFF),
    RED_NEON("Vermelho Neon", 0xFFFFC2C7, 0xFF6D2634, 0xFF17070B, 0xFFFF485D, 0xFFFF485D),
    BLUE_ICE("Azul Gelo", 0xFFD7F5FF, 0xFF397EA6, 0xFF071725, 0xFF35C9FF, 0xFF35C9FF),
    RAINBOW("Arco-íris RGB", 0xFFFFFFFF, 0xFFE8E8F2, 0xFF100D1A, 0xFFB16AFF, 0xFFB16AFF, rainbow = true)
}

enum class KnobThemeStyle(
    val label: String,
    val primary: Long,
    val secondary: Long,
    val cap: Long,
    val track: Long
) {
    ELECTRIC_ARC("Arco Elétrico", 0xFF00E5FF, 0xFF38BDF8, 0xFF182232, 0x33FFFFFF),
    AMBER_ANALOG("Âmbar Analógico", 0xFFFFB74D, 0xFFFF8A65, 0xFF2B2219, 0x33FFE0B2),
    STEEL_CONSOLE("Aço Console", 0xFFCFD8DC, 0xFF90A4AE, 0xFF22272E, 0x33FFFFFF),
    VIOLET_SYNTH("Violeta Synth", 0xFFB388FF, 0xFFE040FB, 0xFF211833, 0x33E1BEE7),
    EMERALD_LED("Esmeralda LED", 0xFF2EE6A6, 0xFF64FFDA, 0xFF112620, 0x33B9F6CA)
}

object ComponentThemePrefs {
    private const val PREFS = "keys_hbt_component_themes"
    private const val KEY_KB = "keyboard_theme"
    private const val KEY_KNOB = "knob_theme"

    fun loadKeyboardTheme(context: Context): KeyboardThemeStyle {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_KB, null)
        return runCatching { KeyboardThemeStyle.valueOf(raw ?: "") }.getOrDefault(KeyboardThemeStyle.NEON_CYAN)
    }

    fun saveKeyboardTheme(context: Context, style: KeyboardThemeStyle) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_KB, style.name).apply()
    }

    fun loadKnobTheme(context: Context): KnobThemeStyle {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_KNOB, null)
        return runCatching { KnobThemeStyle.valueOf(raw ?: "") }.getOrDefault(KnobThemeStyle.ELECTRIC_ARC)
    }

    fun saveKnobTheme(context: Context, style: KnobThemeStyle) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_KNOB, style.name).apply()
    }
}

fun KeyboardThemeStyle.glowColor(): Color = Color(glow)
fun KnobThemeStyle.primaryColor(): Color = Color(primary)


enum class WorkstationPanelStyle(val label: String, val cornerDp: Int) {
    CLASSIC("Clássico", 10), ROUNDED("Arredondado", 20), FUTURISTIC("Futurista", 4)
}
object WorkstationPanelPrefs {
    private const val PREFS = "keys_hbt_component_themes"
    private const val KEY_PANEL = "workstation_panel_style"
    fun load(context: Context): WorkstationPanelStyle {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PANEL, null)
        return runCatching { WorkstationPanelStyle.valueOf(raw ?: "") }.getOrDefault(WorkstationPanelStyle.ROUNDED)
    }
    fun save(context: Context, style: WorkstationPanelStyle) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_PANEL, style.name).apply()
    }
}
