package com.keyshbt.app.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class ReleaseUpdate(
    val versionName: String,
    val versionCode: Long,
    val apkUrl: String,
    val notes: String,
    val sha256: String? = null
)

object AppUpdateManager {
    @Volatile var lastCheckStatus: String = "Verificação de atualização pendente"
        private set

    private const val RELEASE_API = "https://api.github.com/repos/Tiagoimpo/Keys-HBT/releases/latest"
    private const val MAX_APK_BYTES = 300L * 1024L * 1024L

    fun checkForUpdate(context: Context): ReleaseUpdate? {
        val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "KEYS-HBT-Android")
        }
        try {
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                lastCheckStatus = if (responseCode == 404) "Nenhuma atualização oficial publicada no GitHub" else "Falha ao consultar atualizações (HTTP $responseCode)"
                return null
            }
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            if (release.optBoolean("draft", true) || release.optBoolean("prerelease", true)) {
                lastCheckStatus = "Nenhuma versão pública disponível"
                return null
            }
            val body = release.optString("body", "")
            val versionCode = Regex("(?im)^\\s*Version-Code:\\s*(\\d+)\\s*$")
                .find(body)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: run {
                    lastCheckStatus = "A Release não informa o código da versão"
                    return null
                }
            val apkAsset = release.optJSONArray("assets")?.let { assets ->
                (0 until assets.length()).asSequence()
                    .map { assets.optJSONObject(it) }
                    .filterNotNull()
                    .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
            } ?: run {
                lastCheckStatus = "A Release não contém um APK válido"
                return null
            }
            val apkUrl = apkAsset.optString("browser_download_url")
                .takeIf { it.startsWith("https://github.com/") } ?: run {
                    lastCheckStatus = "A Release não contém um APK válido"
                    return null
                }
            val sha256 = apkAsset.optString("digest")
                .removePrefix("sha256:")
                .takeIf { it.matches(Regex("(?i)[0-9a-f]{64}")) }
            val installedVersion = if (Build.VERSION.SDK_INT >= 28) {
                context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
            }
            if (versionCode <= installedVersion) {
                lastCheckStatus = "KEYS HBT atualizado"
                return null
            }
            lastCheckStatus = "Nova versão disponível: " + release.optString("tag_name", "Nova versão")
            val notes = body.replace(Regex("(?im)^\\s*Version-Code:\\s*\\d+\\s*$"), "").trim()
            return ReleaseUpdate(
                versionName = release.optString("tag_name", "Nova versão"),
                versionCode = versionCode,
                apkUrl = apkUrl,
                notes = notes.ifBlank { "Melhorias e correções." },
                sha256 = sha256
            )
        } catch (error: Exception) {
            lastCheckStatus = "Falha ao verificar atualização: " + (error.message ?: error.javaClass.simpleName)
            return null
        } finally {
            connection.disconnect()
        }
    }

    fun downloadApk(context: Context, update: ReleaseUpdate): File {
        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        val apk = File(directory, "keyshbt-update.apk")
        val connection = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("User-Agent", "KEYS-HBT-Android")
        }
        try {
            if (connection.responseCode !in 200..299) {
                error("Não foi possível baixar a atualização (HTTP ${connection.responseCode}).")
            }
            val finalHost = connection.url.host.lowercase()
            if (finalHost != "github.com" && !finalHost.endsWith(".githubusercontent.com")) {
                error("O download foi redirecionado para um servidor não autorizado.")
            }
            val length = connection.contentLengthLong
            if (length > MAX_APK_BYTES) error("O arquivo de atualização excede o limite permitido.")
            val temporary = File(directory, "keyshbt-update.apk.part")
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                connection.inputStream.use { input ->
                    temporary.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > MAX_APK_BYTES) error("O arquivo de atualização excede o limite permitido.")
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                        }
                    }
                }
                val signature = ByteArray(4)
                temporary.inputStream().use { if (it.read(signature) != 4) error("Arquivo APK inválido.") }
                if (signature[0] != 0x50.toByte() || signature[1] != 0x4b.toByte()) {
                    error("O download recebido não é um APK válido.")
                }
                val actualSha256 = digest.digest().toHex()
                if (!update.sha256.isNullOrBlank() && !actualSha256.equals(update.sha256, ignoreCase = true)) {
                    error("A verificação SHA-256 da atualização falhou.")
                }
                verifyApkIdentity(context, temporary, update.versionCode)
                if (apk.exists()) apk.delete()
                if (!temporary.renameTo(apk)) error("Não foi possível preparar o instalador.")
                return apk
            } catch (error: Exception) {
                temporary.delete()
                throw error
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun verifyApkIdentity(context: Context, apk: File, expectedVersionCode: Long?) {
        val flags = if (Build.VERSION.SDK_INT >= 28) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archive = context.packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
            ?: error("O Android não reconheceu o APK baixado.")
        if (archive.packageName != context.packageName) {
            error("O APK pertence a outro aplicativo.")
        }
        val archiveVersion = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        if (expectedVersionCode != null && archiveVersion != expectedVersionCode) {
            error("O código de versão do APK não corresponde à Release.")
        }

        @Suppress("DEPRECATION")
        val installed = context.packageManager.getPackageInfo(context.packageName, flags)
        val archiveSignatures = if (Build.VERSION.SDK_INT >= 28) {
            archive.signingInfo?.apkContentsSigners
        } else {
            archive.signatures
        }
        val installedSignatures = if (Build.VERSION.SDK_INT >= 28) {
            installed.signingInfo?.apkContentsSigners
        } else {
            installed.signatures
        }
        val archiveDigests = archiveSignatures?.map { it.toByteArray().sha256Hex() }?.toSet().orEmpty()
        val installedDigests = installedSignatures?.map { it.toByteArray().sha256Hex() }?.toSet().orEmpty()
        if (archiveDigests.isEmpty() || archiveDigests != installedDigests) {
            error("A assinatura digital do APK não corresponde à versão instalada.")
        }
    }

    private fun ByteArray.sha256Hex(): String =
        MessageDigest.getInstance("SHA-256").digest(this).toHex()

    private fun ByteArray.toHex(): String =
        joinToString("") { byte -> "%02x".format(byte) }

    fun installApk(context: Context, apk: File) {
        verifyApkIdentity(context, apk, expectedVersionCode = null)
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
