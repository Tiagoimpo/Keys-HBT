package com.keyshbt.app.soundlibrary

import android.content.Context
import java.io.File
import java.security.MessageDigest

/**
 * Installs the licensed GeneralUser GS factory SoundFont shipped in the APK.
 * The build workflow downloads a pinned upstream revision and verifies its hash.
 */
object FactorySoundFontInstaller {
    private const val ASSET_NAME = "soundfonts/GeneralUser-GS.sf2"
    private const val FILE_NAME = "GeneralUser-GS.sf2"
    private const val EXPECTED_SHA256 = "9575028c7a1f589f5770fccc8cff2734566af40cd26ed836944e9a5152688cfe"

    fun installBundled(context: Context): File? = runCatching {
        val targetDir = SoundLibraryStore.libraryDir(context)
        val target = File(targetDir, FILE_NAME)
        if (target.isFile && sha256(target) == EXPECTED_SHA256) return target

        val temp = File(targetDir, "$FILE_NAME.part")
        context.assets.open(ASSET_NAME).use { input ->
            temp.outputStream().buffered().use { output -> input.copyTo(output) }
        }
        check(sha256(temp) == EXPECTED_SHA256) { "Factory SoundFont checksum mismatch" }
        if (target.exists()) target.delete()
        check(temp.renameTo(target)) { "Could not install factory SoundFont" }
        target
    }.getOrNull()

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
