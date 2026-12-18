package com.keyshbt.app.fadersknobs

import android.content.Context

enum class KnobStyle(val label: String) {
    NEON_ARC("Arco Neon"),
    ANALOG_CAP("Console Analógico"),
    DOT_RING("Pontilhado Digital")
}

data class FaderKnobState(
    val knobStyle: KnobStyle = KnobStyle.NEON_ARC,
    val faders: List<Float> = List(8) { 0.8f },
    val knobs: List<Float> = List(8) { 0.5f }
)

object FaderKnobPrefs {
    private const val PREFS = "keys_hbt_fader_knob_prefs"
    private const val KEY_STYLE = "knob_style"

    fun loadStyle(context: Context): KnobStyle {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_STYLE, null)
        return runCatching { KnobStyle.valueOf(raw ?: "") }.getOrDefault(KnobStyle.NEON_ARC)
    }

    fun saveStyle(context: Context, style: KnobStyle) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_STYLE, style.name).apply()
    }
}
