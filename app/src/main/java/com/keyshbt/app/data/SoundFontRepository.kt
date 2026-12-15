package com.keyshbt.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

object SoundFontRepository {
    fun soundFontDir(context: Context): File {
        return File(context.filesDir, "soundfonts").apply {
            if (!exists()) mkdirs()
        }
    }

    fun listInstalledSoundFonts(context: Context): List<File> {
        val dir = soundFontDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && (it.extension.equals("sf2", true) || it.extension.equals("sf3", true)) }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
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
