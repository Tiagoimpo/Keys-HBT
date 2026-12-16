package com.keyshbt.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.util.UUID

data class SoundFontLibraryItem(
    val id: String,
    val displayName: String,
    val originalPresetName: String,
    val fileName: String,
    val filePath: String,
    val presetIndex: Int,
    val bankIndex: Int = 0
)

object SoundFontRepository {
    private const val LIBRARY_FILE_NAME = "soundfonts_library.json"

    fun soundFontDir(context: Context): File {
        return File(context.filesDir, "soundfonts").apply {
            if (!exists()) mkdirs()
        }
    }

    private fun libraryJsonFile(context: Context): File {
        return File(context.filesDir, LIBRARY_FILE_NAME)
    }

    fun listInstalledSoundFonts(context: Context): List<File> {
        val dir = soundFontDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && (it.extension.equals("sf2", true) || it.extension.equals("sf3", true)) }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }

    fun loadLibraryItems(context: Context): List<SoundFontLibraryItem> {
        val file = libraryJsonFile(context)
        if (!file.exists()) return emptyList()
        return try {
            val text = file.readText(Charsets.UTF_8)
            val arr = JSONArray(text)
            val out = mutableListOf<SoundFontLibraryItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val path = obj.optString("filePath", "")
                val f = File(path)
                if (!f.exists() || !f.isFile) continue
                out += SoundFontLibraryItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    displayName = obj.optString("displayName", f.nameWithoutExtension),
                    originalPresetName = obj.optString("originalPresetName", f.nameWithoutExtension),
                    fileName = obj.optString("fileName", f.name),
                    filePath = f.absolutePath,
                    presetIndex = obj.optInt("presetIndex", 0),
                    bankIndex = obj.optInt("bankIndex", 0)
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun saveLibraryItems(context: Context, items: List<SoundFontLibraryItem>) {
        try {
            val arr = JSONArray()
            for (item in items) {
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("displayName", item.displayName)
                    put("originalPresetName", item.originalPresetName)
                    put("fileName", item.fileName)
                    put("filePath", item.filePath)
                    put("presetIndex", item.presetIndex)
                    put("bankIndex", item.bankIndex)
                }
                arr.put(obj)
            }
            libraryJsonFile(context).writeText(arr.toString(2), Charsets.UTF_8)
        } catch (_: Throwable) {
        }
    }

    fun renameSoundFontItem(context: Context, itemId: String, newName: String): List<SoundFontLibraryItem> {
        val cleaned = newName.trim()
        val current = loadLibraryItems(context)
        if (cleaned.isEmpty()) return current
        val updated = current.map { item ->
            if (item.id == itemId) item.copy(displayName = cleaned) else item
        }
        saveLibraryItems(context, updated)
        return updated
    }

    fun deleteSoundFontItem(context: Context, itemId: String, removeFileIfUnused: Boolean = true): List<SoundFontLibraryItem> {
        val current = loadLibraryItems(context)
        val target = current.find { it.id == itemId }
        val remaining = current.filterNot { it.id == itemId }
        saveLibraryItems(context, remaining)

        if (removeFileIfUnused && target != null) {
            val stillUsed = remaining.any { it.filePath == target.filePath }
            if (!stillUsed) {
                runCatching { File(target.filePath).delete() }
            }
        }
        return remaining
    }

    fun importSoundFontFromUri(context: Context, uri: Uri): File? {
        return try {
            val displayName = queryDisplayName(context, uri)
                ?.takeIf { it.isNotBlank() }
                ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
                ?: "custom_${System.currentTimeMillis()}.sf2"

            val finalName = if (displayName.endsWith(".sf2", true) || displayName.endsWith(".sf3", true)) {
                displayName
            } else {
                "$displayName.sf2"
            }

            val outFile = File(soundFontDir(context), finalName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: return null

            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } catch (_: Throwable) {
            null
        }
    }

    fun importSoundFontsAndRegister(context: Context, uris: List<Uri>): List<SoundFontLibraryItem> {
        val current = loadLibraryItems(context).toMutableList()
        val collectedFiles = mutableListOf<File>()

        for (uri in uris) {
            val treeDoc = runCatching { DocumentFile.fromTreeUri(context, uri) }.getOrNull()
            if (treeDoc != null && treeDoc.isDirectory) {
                collectSoundFontFilesFromTree(context, treeDoc, collectedFiles)
            } else {
                importSoundFontFromUri(context, uri)?.let { collectedFiles += it }
            }
        }

        for (file in collectedFiles) {
            val presets = extractSf2Presets(file)
            if (presets.isNotEmpty()) {
                presets.forEachIndexed { idx, p ->
                    val baseTitle = p.name.ifBlank { "${file.nameWithoutExtension} #${idx + 1}" }
                    val alreadyExists = current.any {
                        it.filePath == file.absolutePath && it.presetIndex == p.presetIndex && it.bankIndex == p.bankIndex
                    }
                    if (!alreadyExists) {
                        current += SoundFontLibraryItem(
                            id = UUID.randomUUID().toString(),
                            displayName = baseTitle,
                            originalPresetName = baseTitle,
                            fileName = file.name,
                            filePath = file.absolutePath,
                            presetIndex = p.presetIndex,
                            bankIndex = p.bankIndex
                        )
                    }
                }
            } else {
                val baseTitle = file.nameWithoutExtension
                val alreadyExists = current.any { it.filePath == file.absolutePath && it.presetIndex == 0 }
                if (!alreadyExists) {
                    current += SoundFontLibraryItem(
                        id = UUID.randomUUID().toString(),
                        displayName = baseTitle,
                        originalPresetName = baseTitle,
                        fileName = file.name,
                        filePath = file.absolutePath,
                        presetIndex = 0,
                        bankIndex = 0
                    )
                }
            }
        }

        saveLibraryItems(context, current)
        return current
    }

    private fun collectSoundFontFilesFromTree(context: Context, dir: DocumentFile, out: MutableList<File>) {
        for (child in dir.listFiles()) {
            if (child.isDirectory) {
                collectSoundFontFilesFromTree(context, child, out)
            } else if (child.isFile) {
                val name = child.name ?: ""
                if (name.endsWith(".sf2", true) || name.endsWith(".sf3", true)) {
                    importSoundFontFromUri(context, child.uri)?.let { out += it }
                }
            }
        }
    }

    private data class ParsedPreset(val name: String, val presetIndex: Int, val bankIndex: Int)

    private fun extractSf2Presets(file: File): List<ParsedPreset> {
        if (!file.exists() || !file.extension.equals("sf2", true)) return emptyList()
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val len = raf.length()
                if (len < 12) return emptyList()
                val header = ByteArray(12)
                raf.readFully(header)
                val riff = String(header, 0, 4, Charsets.US_ASCII)
                val form = String(header, 8, 4, Charsets.US_ASCII)
                if (riff != "RIFF" || form != "sfbk") return emptyList()

                var pos = 12L
                while (pos + 8 <= len) {
                    raf.seek(pos)
                    val chunkHdr = ByteArray(8)
                    raf.readFully(chunkHdr)
                    val chunkId = String(chunkHdr, 0, 4, Charsets.US_ASCII)
                    val chunkSize = ByteBuffer.wrap(chunkHdr, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xffffffffL
                    val dataStart = pos + 8L
                    val nextPos = dataStart + chunkSize + (chunkSize and 1L)

                    if (chunkId == "LIST" && chunkSize >= 4) {
                        val listTypeBytes = ByteArray(4)
                        raf.readFully(listTypeBytes)
                        val listType = String(listTypeBytes, 0, 4, Charsets.US_ASCII)
                        if (listType == "pdta") {
                            return parsePdtaPresets(raf, dataStart + 4L, dataStart + chunkSize)
                        }
                    }
                    pos = nextPos
                }
                emptyList()
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun parsePdtaPresets(raf: RandomAccessFile, start: Long, end: Long): List<ParsedPreset> {
        var pos = start
        while (pos + 8 <= end) {
            raf.seek(pos)
            val subHdr = ByteArray(8)
            raf.readFully(subHdr)
            val subId = String(subHdr, 0, 4, Charsets.US_ASCII)
            val subSize = ByteBuffer.wrap(subHdr, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xffffffffL
            val dataStart = pos + 8L
            val nextPos = dataStart + subSize + (subSize and 1L)

            if (subId == "phdr") {
                // Each SF2 preset header record is 38 bytes; the last record is "EOP"
                val recordSize = 38
                val totalRecords = (subSize / recordSize).toInt()
                val result = mutableListOf<ParsedPreset>()
                val buf = ByteArray(recordSize)
                for (i in 0 until totalRecords) {
                    raf.seek(dataStart + i.toLong() * recordSize)
                    raf.readFully(buf)
                    val rawName = String(buf, 0, 20, Charset.forName("ISO-8859-1"))
                        .substringBefore('\u0000')
                        .trim()
                    val presetNum = (ByteBuffer.wrap(buf, 20, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt()) and 0xffff
                    val bankNum = (ByteBuffer.wrap(buf, 22, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt()) and 0xffff
                    if (i == totalRecords - 1 && rawName.equals("EOP", true)) break
                    result += ParsedPreset(
                        name = rawName.ifBlank { "Preset $i" },
                        presetIndex = i,
                        bankIndex = bankNum
                    ).let { it.copy(presetIndex = presetNum) }
                }
                return result
            }
            pos = nextPos
        }
        return emptyList()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
