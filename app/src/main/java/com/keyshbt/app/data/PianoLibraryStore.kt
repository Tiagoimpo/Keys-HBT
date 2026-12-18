package com.keyshbt.app.data

import android.content.Context
import org.json.JSONObject

data class SavedSlotMedia(
    val slotKey: String = "piano",
    val displayName: String = "Piano",
    val soundFontId: String? = null,
    val soundFontName: String? = "Piano",
    val payloadJson: String = "{}"
)

object PianoLibraryStore {
    private val memory = mutableMapOf<String, SavedSlotMedia>()

    fun getSlotConfig(context: Context, slotKey: String): SavedSlotMedia? = memory[slotKey]

    fun saveSlotConfig(context: Context, slot: SavedSlotMedia) {
        memory[slot.slotKey] = slot
    }

    fun parseJsonObject(raw: String?): JSONObject {
        if (raw.isNullOrBlank()) return JSONObject()
        return runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }
}
