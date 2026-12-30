package com.mynotes.app.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.mynotes.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

@Serializable
data class RemoteVersionInfo(
    val versionName: String,
    val versionCode: Int = 0,
    val apkUrl: String,
    val releaseNotes: String = "",
    val sizeBytes: Long = 0L,
    val sha256: String = "",
    val publishedAt: String = ""
)

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data object UpToDate : UpdateState()
    data class Available(val info: RemoteVersionInfo) : UpdateState()
    data class Downloading(
        val info: RemoteVersionInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val percent: Int
    ) : UpdateState()
    data class Verifying(val info: RemoteVersionInfo) : UpdateState()
    data class ReadyToInstall(val info: RemoteVersionInfo, val apkFile: File) : UpdateState()
    data class Error(val message: String) : UpdateState()
}

object VersionComparator {
    fun isNewer(remoteVersionName: String, currentVersionName: String, remoteCode: Int = 0, currentCode: Int = 0): Boolean {
        if (remoteCode > 0 && currentCode > 0 && remoteCode != currentCode) {
            return remoteCode > currentCode
        }
        val rParts = parseVersionParts(remoteVersionName)
        val cParts = parseVersionParts(currentVersionName)
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        return version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
            .split(".")
            .map { it.toIntOrNull() ?: 0 }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}

class AppUpdater(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply { if (!exists()) mkdirs() }

    suspend fun checkForUpdate(): Result<RemoteVersionInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val info = fetchVersionJson() ?: fetchFromGitHubReleasesApi()
                ?: throw IllegalStateException("No release information found")

            val newer = VersionComparator.isNewer(
                remoteVersionName = info.versionName,
                currentVersionName = BuildConfig.VERSION_NAME,
                remoteCode = info.versionCode,
                currentCode = BuildConfig.VERSION_CODE
            )
            if (newer) info else null
        }
    }

    private fun fetchVersionJson(): RemoteVersionInfo? {
        return runCatching {
            val body = httpGetString(BuildConfig.VERSION_JSON_URL)
            json.decodeFromString<RemoteVersionInfo>(body)
        }.getOrNull()
    }

    private fun fetchFromGitHubReleasesApi(): RemoteVersionInfo? {
        return runCatching {
            val body = httpGetString(
                BuildConfig.GITHUB_RELEASES_API_URL,
                acceptHeader = "application/vnd.github+json"
            )
            val obj = json.parseToJsonElement(body).jsonObject
            val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v")
                ?: return@runCatching null
            val notes = obj["body"]?.jsonPrimitive?.contentOrNull ?: ""
            val published = obj["published_at"]?.jsonPrimitive?.contentOrNull ?: ""
            val assets = obj["assets"]?.jsonArray ?: return@runCatching null
            val apkAsset = assets.mapNotNull { it.jsonObject }.firstOrNull { asset ->
                val name = asset["name"]?.jsonPrimitive?.contentOrNull ?: ""
                name.endsWith(".apk", ignoreCase = true)
            } ?: return@runCatching null

            val apkUrl = apkAsset["browser_download_url"]?.jsonPrimitive?.contentOrNull
                ?: return@runCatching null
            val size = apkAsset["size"]?.jsonPrimitive?.longOrNull ?: 0L

            RemoteVersionInfo(
                versionName = tag,
                versionCode = 0,
                apkUrl = apkUrl,
                releaseNotes = notes,
                sizeBytes = size,
                publishedAt = published
            )
        }.getOrNull()
    }

    private fun httpGetString(urlString: String, acceptHeader: String = "application/json"): String {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", acceptHeader)
            setRequestProperty("User-Agent", "MyNotes-Android/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun downloadAndVerify(info: RemoteVersionInfo): Flow<UpdateState> = flow {
        emit(UpdateState.Downloading(info, 0L, info.sizeBytes, 0))
        val targetFile = File(updatesDir, "mynotes-${info.versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.apk")
        val tempFile = File(updatesDir, "${targetFile.name}.part")
        if (tempFile.exists()) tempFile.delete()

        val conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "MyNotes-Android/${BuildConfig.VERSION_NAME}")
        }

        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Download failed (HTTP $code)")
            }
            val total = conn.contentLengthLong.takeIf { it > 0L } ?: info.sizeBytes
            var downloaded = 0L
            var lastPercent = -1

            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                        if (pct != lastPercent) {
                            lastPercent = pct
                            emit(UpdateState.Downloading(info, downloaded, total, pct))
                        }
                    }
                    output.flush()
                }
            }

            emit(UpdateState.Verifying(info))

            // 1. Non-empty check & ZIP/APK magic bytes ("PK\x03\x04")
            if (!tempFile.exists() || tempFile.length() < 1024L) {
                tempFile.delete()
                throw IllegalStateException("Downloaded APK file is empty or corrupted")
            }
            val magic = ByteArray(4)
            FileInputStream(tempFile).use { it.read(magic) }
            val isZipMagic = magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()
            if (!isZipMagic) {
                tempFile.delete()
                throw IllegalStateException("Downloaded file is not a valid APK package")
            }

            // 2. SHA-256 verification if provided in version.json
            if (info.sha256.isNotBlank()) {
                val actualHash = computeSha256(tempFile)
                if (!actualHash.equals(info.sha256.trim(), ignoreCase = true)) {
                    tempFile.delete()
                    throw IllegalStateException("APK integrity verification failed (SHA-256 mismatch)")
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            emit(UpdateState.ReadyToInstall(info, targetFile))
        } catch (e: Exception) {
            tempFile.delete()
            emit(UpdateState.Error(e.localizedMessage ?: "Download error"))
        } finally {
            conn.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchPackageInstaller(apkFile: File): Boolean {
        return runCatching {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
