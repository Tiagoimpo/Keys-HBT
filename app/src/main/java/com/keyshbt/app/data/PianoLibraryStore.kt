package com.keyshbt.app.data

import android.content.Context
import org.json.JSONObject

    val slotKey: String = "piano",
    val displayName: String = "Piano",
    val soundFontId: String? = null,
    val soundFontName: String? = "Piano",
    val payloadJson: String = "{}"
)



        memory[slot.slotKey] = slot
    }

    fun parseJsonObject(raw: String?): JSONObject {
        if (raw.isNullOrBlank()) return JSONObject()
        return runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }
}
