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
    val accentHex: Long = 0xFF00E5FF
)

object PianoSlotStore {
    private const val PREFS = "keys_hbt_piano_slots"
    private const val KEY_SLOTS = "slots_json"
    private const val KEY_ACTIVE = "active_slot_id"

    fun loadSlots(context: Context): List<PianoTimbreSlot> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SLOTS, null)
        if (raw.isNullOrBlank()) {
            val defaults = listOf(
                PianoTimbreSlot("slot-1", "Grand Piano", accentHex = 0xFF00E5FF),
                PianoTimbreSlot("slot-2", "E. Piano", accentHex = 0xFFB388FF),
                PianoTimbreSlot("slot-3", "Pad", accentHex = 0xFF2EE6A6)
            )
            saveSlots(context, defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        PianoTimbreSlot(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            label = o.optString("label", "Timbre"),
                            sourceUri = o.optString("sourceUri").ifBlank { null },
                            localPath = o.optString("localPath").ifBlank { null },
                            accentHex = o.optLong("accentHex", 0xFF00E5FF)
                        )
                    )
                }
            }.ifEmpty { loadSlots(context) }
        }.getOrElse {
            listOf(PianoTimbreSlot("slot-1", "Grand Piano"))
        }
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
