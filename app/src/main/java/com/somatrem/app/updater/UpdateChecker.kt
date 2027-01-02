package com.somatrem.app.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.somatrem.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionName: String,
    val title: String,
    val notes: String,
    val apkDownloadUrl: String,
    val releasePageUrl: String
)

object UpdateChecker {
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/amsi72/SomaTrem/releases/latest"

    suspend fun checkLatestRelease(currentVersion: String = BuildConfig.VERSION_NAME): ReleaseInfo? =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(LATEST_RELEASE_API)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "SomaTrem/${BuildConfig.VERSION_NAME}")
                }
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tagName = json.optString("tag_name").removePrefix("v").trim()
                if (tagName.isEmpty() || !isNewerVersion(tagName, currentVersion)) {
                    return@withContext null
                }

                val assets = json.optJSONArray("assets") ?: return@withContext null
                var apkUrl = ""
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val matchesVariant = if (BuildConfig.HAS_CAMERA_SCANNER) {
                        name.endsWith(".apk", ignoreCase = true) &&
                            !name.contains("-lite", ignoreCase = true)
                    } else {
                        name.endsWith("-lite.apk", ignoreCase = true)
                    }
                    if (matchesVariant) {
                        apkUrl = asset.optString("browser_download_url")
                        break
                    }
                }
                if (apkUrl.isEmpty()) return@withContext null

                ReleaseInfo(
                    versionName = tagName,
                    title = json.optString("name", "SomaTrem $tagName"),
                    notes = json.optString("body", "").trim(),
                    apkDownloadUrl = apkUrl,
                    releasePageUrl = json.optString("html_url", "https://github.com/amsi72/SomaTrem/releases")
                )
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }

    suspend fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (Float) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val safeName = release.versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")
            val suffix = if (BuildConfig.HAS_CAMERA_SCANNER) "" else "-lite"
            val targetFile = File(updatesDir, "SomaTrem-$safeName$suffix.apk")
            if (targetFile.exists()) targetFile.delete()

            val url = URL(release.apkDownloadUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 30000
                setRequestProperty("User-Agent", "SomaTrem/${BuildConfig.VERSION_NAME}")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null

            val totalBytes = connection.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            connection.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                    output.flush()
                }
            }
            targetFile
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            Toast.makeText(
                context,
                "Autorize a instalação de fontes desconhecidas para atualizar o SomaTrem.",
                Toast.LENGTH_LONG
            ).show()
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settingsIntent) }
            return
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(installIntent) }
    }

    internal fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = remote.split('.').map { it.toIntOrNull() ?: 0 }
        val lParts = local.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }
}
