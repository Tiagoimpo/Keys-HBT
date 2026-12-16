package com.keyshbt.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class SavedSlotMedia(
    val slotKey: String,
    val category: String,
    val displayName: String,
    val localFilePath: String?,
    val volume: Float = 0.85f,
    val pan: Float = 0.0f,
    val octaveShift: Int = 0,
    val knobValuesJson: String = "{}"
)

object TmTimbresLibraryStore {
    private const val MEDIA_DIR_NAME = "tm_timbres_media"
    private const val STATE_FILE_NAME = "tm_timbres_library.json"

    private fun mediaDir(context: Context): File {
        return File(context.filesDir, MEDIA_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    private fun stateFile(context: Context): File {
        return File(context.filesDir, STATE_FILE_NAME)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        var name: String? = null
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                name = cursor.getString(idx)
            }
        }
        return name?.takeIf { it.isNotBlank() } ?: (uri.lastPathSegment ?: "audio_asset")
    }

    fun importMediaToAppStorage(
        context: Context,
        uri: Uri,
        slotKey: String,
        category: String
    ): SavedSlotMedia {
        val rawName = resolveDisplayName(context, uri)
        val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(mediaDir(context), "${category}_${slotKey}_$safeName")

        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile, false).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
                output.flush()
            }
        }

        val current = loadAllSlots(context).toMutableMap()
        val existing = current[slotKey]
        val entry = SavedSlotMedia(
            slotKey = slotKey,
            category = category,
            displayName = rawName,
            localFilePath = if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else existing?.localFilePath,
            volume = existing?.volume ?: 0.85f,
            pan = existing?.pan ?: 0.0f,
            octaveShift = existing?.octaveShift ?: 0,
            knobValuesJson = existing?.knobValuesJson ?: "{}"
        )
        current[slotKey] = entry
        saveAllSlots(context, current.values.toList())
        return entry
    }

    fun upsertSlotConfig(context: Context, entry: SavedSlotMedia) {
        val current = loadAllSlots(context).toMutableMap()
        current[entry.slotKey] = entry
        saveAllSlots(context, current.values.toList())
    }

    fun getSlotConfig(context: Context, slotKey: String): SavedSlotMedia? {
        return loadAllSlots(context)[slotKey]
    }

    fun loadAllSlots(context: Context): Map<String, SavedSlotMedia> {
        val file = stateFile(context)
        if (!file.exists()) return emptyMap()
        return try {
            val raw = file.readText(Charsets.UTF_8)
            val root = JSONObject(raw)
            val arr = root.optJSONArray("slots") ?: JSONArray()
            val map = linkedMapOf<String, SavedSlotMedia>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val key = obj.optString("slotKey", "").trim()
                if (key.isEmpty()) continue
                val path = obj.optString("localFilePath", "").takeIf { it.isNotBlank() }
                val validPath = path?.takeIf { File(it).exists() }
                map[key] = SavedSlotMedia(
                    slotKey = key,
                    category = obj.optString("category", "timbre"),
                    displayName = obj.optString("displayName", key),
                    localFilePath = validPath,
                    volume = obj.optDouble("volume", 0.85).toFloat(),
                    pan = obj.optDouble("pan", 0.0).toFloat(),
                    octaveShift = obj.optInt("octaveShift", 0),
                    knobValuesJson = obj.optString("knobValuesJson", "{}")
                )
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveAllSlots(context: Context, entries: List<SavedSlotMedia>) {
        val arr = JSONArray()
        entries.forEach { e ->
            val obj = JSONObject().apply {
                put("slotKey", e.slotKey)
                put("category", e.category)
                put("displayName", e.displayName)
                put("localFilePath", e.localFilePath ?: JSONObject.NULL)
                put("volume", e.volume.toDouble())
                put("pan", e.pan.toDouble())
                put("octaveShift", e.octaveShift)
                put("knobValuesJson", e.knobValuesJson)
            }
            arr.put(obj)
        }
        val root = JSONObject().apply {
            put("version", 1)
            put("slots", arr)
        }
        val target = stateFile(context)
        val tmp = File(context.filesDir, "$STATE_FILE_NAME.tmp")
        tmp.writeText(root.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(root.toString(2), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
