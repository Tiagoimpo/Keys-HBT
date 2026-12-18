package com.keyshbt.app.fadersknobs

import android.content.Context
import org.json.JSONArray

enum class KnobStyle(val label: String) {
    NEON_ARC("Arco Neon"),
    ANALOG_CAP("Console Analógico"),
    DOT_RING("Pontilhado Digital")
}

data class FaderKnobState(
    val knobStyle: KnobStyle = KnobStyle.NEON_ARC,
    val faders: List<Float> = List(8) { 0.8f },
    val knobs: List<Float> = List(8) { 0.5f },
    val knobEnabled: List<Boolean> = List(8) { true }
)

object FaderKnobPrefs {
    private const val PREFS = "keys_hbt_fader_knob_prefs"
    private const val KEY_STYLE = "knob_style"
    private const val KEY_ENABLED = "knob_enabled_json"

    fun loadStyle(context: Context): KnobStyle {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_STYLE, null)
        return runCatching { KnobStyle.valueOf(raw ?: "") }.getOrDefault(KnobStyle.NEON_ARC)
    }

    fun saveStyle(context: Context, style: KnobStyle) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_STYLE, style.name).apply()
    }

    fun loadKnobEnabled(context: Context): List<Boolean> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ENABLED, null) ?: return List(8) { true }
        return runCatching {
            val arr = JSONArray(raw)
            List(8) { idx -> if (idx < arr.length()) arr.optBoolean(idx, true) else true }
        }.getOrElse { List(8) { true } }
    }

    fun saveKnobEnabled(context: Context, enabled: List<Boolean>) {
        val arr = JSONArray()
        List(8) { idx -> enabled.getOrElse(idx) { true } }.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ENABLED, arr.toString()).apply()
    }
}
