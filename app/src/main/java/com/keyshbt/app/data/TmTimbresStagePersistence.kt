package com.keyshbt.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class PersistedLayerSnapshot(
    val layerId: Int,
    val slotName: String,
    val volume: Float,
    val octave: Int,
    val muted: Boolean = false,
    val solo: Boolean = false,
    val soundFontId: String? = null,
    val soundFontName: String? = null
)

object TmTimbresStagePersistence {
    private const val LAYERS_SLOT_KEY = "tm_stage_layers_v1"

    fun saveLayersState(context: Context, layers: List<PersistedLayerSnapshot>) {
        val arr = JSONArray()
        layers.forEach { l ->
            val obj = JSONObject().apply {
                put("layerId", l.layerId)
                put("slotName", l.slotName)
                put("volume", l.volume.toDouble())
                put("octave", l.octave)
                put("muted", l.muted)
                put("solo", l.solo)
                put("soundFontId", l.soundFontId ?: JSONObject.NULL)
                put("soundFontName", l.soundFontName ?: JSONObject.NULL)
            }
            arr.put(obj)
        }
        val payload = JSONObject().apply {
            put("layers", arr)
        }.toString()

        val existing = TmTimbresLibraryStore.getSlotConfig(context, LAYERS_SLOT_KEY)
        TmTimbresLibraryStore.upsertSlotConfig(
            context,
            SavedSlotMedia(
                slotKey = LAYERS_SLOT_KEY,
                category = "timbre",
                displayName = "Camadas e Timbres TM TIMBRES",
                localFilePath = existing?.localFilePath,
                volume = layers.firstOrNull()?.volume ?: 0.85f,
                pan = existing?.pan ?: 0.0f,
                octaveShift = layers.firstOrNull()?.octave ?: 0,
                knobValuesJson = payload
            )
        )
    }

    fun loadLayersState(context: Context): List<PersistedLayerSnapshot> {
        val saved = TmTimbresLibraryStore.getSlotConfig(context, LAYERS_SLOT_KEY) ?: return emptyList()
        if (saved.knobValuesJson.isBlank()) return emptyList()
        return try {
            val root = JSONObject(saved.knobValuesJson)
            val arr = root.optJSONArray("layers") ?: return emptyList()
            val list = mutableListOf<PersistedLayerSnapshot>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list += PersistedLayerSnapshot(
                    layerId = obj.optInt("layerId", i + 1),
                    slotName = obj.optString("slotName", "SLOT ${i + 1}"),
                    volume = obj.optDouble("volume", 0.85).toFloat().coerceIn(0f, 1.5f),
                    octave = obj.optInt("octave", 0).coerceIn(-4, 4),
                    muted = obj.optBoolean("muted", false),
                    solo = obj.optBoolean("solo", false),
                    soundFontId = obj.optString("soundFontId", "").takeIf { it.isNotBlank() && it != "null" },
                    soundFontName = obj.optString("soundFontName", "").takeIf { it.isNotBlank() && it != "null" }
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
