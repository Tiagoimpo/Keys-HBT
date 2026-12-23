package com.keyshbt.app.soundlibrary

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class LibraryDisplayMode(val label: String, val subtitle: String) {
    WORKSTATION_OLED("Workstation OLED", "Visor de teclado com bancos e toque direto"),
    SYNTH_MATRIX("Synth Matrix", "Grade futurística com badges de formato"),
    MIXER_STRIP("Mixer OLED", "Faixas estilo mesa digital com status ao vivo")
}

data class LibrarySoundItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val fileName: String,
    val filePath: String,
    val format: String = "SF2",
    val accentHex: Long = 0xFF00E5FF,
    val addedAt: Long = System.currentTimeMillis()
)

object SoundLibraryCatalogStore {
    private const val PREFS = "keys_hbt_sound_library_catalog"
    private const val KEY_ITEMS = "items_json"
    private const val KEY_MODE = "display_mode"
    private const val KEY_ACTIVE = "active_sound_id"
    private const val KEY_SLOT_PREFIX = "active_slot_sound_"
    private const val KEY_SLOT_PRESET_PREFIX = "active_slot_preset_"
    private const val KEY_SLOT_PRESET_NAME_PREFIX = "active_slot_preset_name_"
    private const val KEY_FAVORITES = "favorite_sound_ids"

    fun loadMode(context: Context): LibraryDisplayMode {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MODE, null)
        return runCatching { LibraryDisplayMode.valueOf(raw ?: "") }
            .getOrDefault(LibraryDisplayMode.WORKSTATION_OLED)
    }

    fun saveMode(context: Context, mode: LibraryDisplayMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MODE, mode.name).apply()
    }

    fun loadActiveId(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ACTIVE, null)

    fun saveActiveId(context: Context, id: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ACTIVE, id).apply()
    }

    fun loadSlotSoundId(context: Context, slot: Int): String? {
        if (slot !in 0..7) return null
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SLOT_PREFIX + slot, null)
    }

    fun saveSlotSoundId(context: Context, slot: Int, id: String) {
        if (slot !in 0..7) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SLOT_PREFIX + slot, id).apply()
    }

    fun loadSlotPresetIndex(context: Context, slot: Int): Int {
        if (slot !in 0..7) return 0
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_SLOT_PRESET_PREFIX + slot, 0).coerceAtLeast(0)
    }

    fun loadSlotPresetName(context: Context, slot: Int): String? {
        if (slot !in 0..7) return null
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SLOT_PRESET_NAME_PREFIX + slot, null)
    }

    fun saveSlotPreset(context: Context, slot: Int, index: Int, name: String) {
        if (slot !in 0..7) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_SLOT_PRESET_PREFIX + slot, index.coerceAtLeast(0))
            .putString(KEY_SLOT_PRESET_NAME_PREFIX + slot, name)
            .apply()
    }

    fun loadFavoriteIds(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVORITES, emptySet())?.toSet().orEmpty()

    fun saveFavoriteIds(context: Context, ids: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_FAVORITES, ids.toSet()).apply()
    }

    fun loadItems(context: Context): List<LibrarySoundItem> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ITEMS, null)
        val parsed = if (!raw.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val path = o.optString("filePath")
                        val soundFile = File(path)
                        if (path.isNotBlank() && soundFile.exists() &&
                            soundFile.extension.equals("sf2", ignoreCase = true) &&
                            soundFile.length() >= 1024L) {
                            add(
                                LibrarySoundItem(
                                    id = o.optString("id", UUID.randomUUID().toString()),
                                    name = o.optString("name", "Sound"),
                                    fileName = o.optString("fileName", File(path).name),
                                    filePath = path,
                                    format = o.optString("format", "SF2"),
                                    accentHex = o.optLong("accentHex", 0xFF00E5FF),
                                    addedAt = o.optLong("addedAt", 0L)
                                )
                            )
                        }
                    }
                }
            }.getOrElse { emptyList() }
        } else emptyList()

        if (parsed.isNotEmpty()) return parsed

        // Varre arquivos já existentes na pasta sound_library para não perder nada
        val dir = SoundLibraryStore.libraryDir(context)
        val diskFiles = dir.listFiles()
            ?.filter { it.isFile && it.extension.equals("sf2", ignoreCase = true) && it.length() >= 1024L }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
        val palette = listOf(0xFF00E5FF, 0xFFB388FF, 0xFF2EE6A6, 0xFFFFB74D)
        return diskFiles.mapIndexed { idx, file ->
            LibrarySoundItem(
                id = "disk-${file.name}",
                name = file.nameWithoutExtension.replace('_', ' '),
                fileName = file.name,
                filePath = file.absolutePath,
                format = file.extension.uppercase().ifBlank { "SF2" },
                accentHex = palette[idx % palette.size]
            )
        }
    }

    fun saveItems(context: Context, items: List<LibrarySoundItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("fileName", item.fileName)
                    put("filePath", item.filePath)
                    put("format", item.format)
                    put("accentHex", item.accentHex)
                    put("addedAt", item.addedAt)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ITEMS, arr.toString()).apply()
    }
}
