package com.keyshbt.app.piano

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PianoTimbreSlot(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Piano",
    val sourceUri: String? = null,
    val localPath: String? = null,
    val accentHex: Long = 0xFF00E5FF,
    val presetIndex: Int = 0
)

object PianoSlotStore {
    private const val PREFS = "keys_hbt_piano_slots"
    private const val KEY_SLOTS = "slots_json"
    private const val KEY_ACTIVE = "active_slot_id"

    fun loadSlots(context: Context): List<PianoTimbreSlot> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SLOTS, null)
        val parsed = if (raw.isNullOrBlank()) emptyList() else runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        PianoTimbreSlot(
                            id = o.optString("id", "slot-${i + 1}"),
                            label = o.optString("label", "PART ${i + 1}"),
                            sourceUri = o.optString("sourceUri").ifBlank { null },
                            localPath = o.optString("localPath").ifBlank { null },
                            accentHex = o.optLong("accentHex", 0xFF00E5FF),
                            presetIndex = o.optInt("presetIndex", 0).coerceAtLeast(0)
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }

        val defaults = listOf(
            "Grand Piano", "E. Piano", "Strings", "Warm Pad",
            "Organ", "Brass", "Synth Lead", "User"
        )
        val normalized = List(8) { index ->
            parsed.getOrNull(index) ?: PianoTimbreSlot(
                id = "slot-${index + 1}",
                label = defaults[index],
                accentHex = listOf(
                    0xFF00E5FF, 0xFFB388FF, 0xFF2EE6A6, 0xFFFFB74D,
                    0xFFF5D08A, 0xFFFFD166, 0xFF38BDF8, 0xFFFF6E7F
                )[index]
            )
        }
        if (parsed.size != 8 || raw.isNullOrBlank()) saveSlots(context, normalized)
        return normalized
    }

    fun saveSlots(context: Context, slots: List<PianoTimbreSlot>) {
        val arr = JSONArray()
        slots.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("label", s.label)
                    put("sourceUri", s.sourceUri ?: "")
                    put("localPath", s.localPath ?: "")
                    put("accentHex", s.accentHex)
                    put("presetIndex", s.presetIndex)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SLOTS, arr.toString()).apply()
    }

    fun loadActiveId(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ACTIVE, null)

    fun saveActiveId(context: Context, id: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ACTIVE, id).apply()
    }
}
