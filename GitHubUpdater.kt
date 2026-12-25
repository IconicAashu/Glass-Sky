package com.glasssky.weather.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

@Serializable
data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String,
    val assets: List<GitHubAsset> = emptyList()
)

@Serializable
data class GitHubAsset(
    val name: String,
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String
)

data class UpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?
)

sealed interface UpdateCheckResult {
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object GitHubUpdater {
    private const val RELEASES_API_URL =
        "https://api.github.com/repos/IconicAashu/Glass-Sky/releases/latest"

    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun getInstalledVersion(context: Context): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName ?: "1.0.0"
        } catch (e: Exception) {
            "1.0.0"
        }
    }

    suspend fun checkForUpdates(context: Context): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val currentVersion = getInstalledVersion(context)
            try {
                val request = Request.Builder()
                    .url(RELEASES_API_URL)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "GlassSky-Android/$currentVersion")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext UpdateCheckResult.Error(
                            if (response.code == 404) "No releases published yet"
                            else "GitHub check failed (${response.code})"
                        )
                    }
                    val bodyStr = response.body?.string().orEmpty()
                    val release = json.decodeFromString<GitHubRelease>(bodyStr)
                    val latestClean = release.tagName.trim().removePrefix("v").removePrefix("V")
                    val currentClean = currentVersion.trim().removePrefix("v").removePrefix("V")

                    if (isNewerVersion(latestClean, currentClean)) {
                        val apkAsset = release.assets.firstOrNull {
                            it.name.endsWith(".apk", ignoreCase = true)
                        }
                        UpdateCheckResult.Available(
                            UpdateInfo(
                                currentVersion = currentClean,
                                latestVersion = latestClean,
                                releaseNotes = release.body?.trim()
                                    .takeUnless { it.isNullOrBlank() }
                                    ?: "Bug fixes, visual refinements, and performance improvements.",
                                htmlUrl = release.htmlUrl,
                                apkDownloadUrl = apkAsset?.browserDownloadUrl,
                                apkFileName = apkAsset?.name
                            )
                        )
                    } else {
                        UpdateCheckResult.UpToDate(currentClean)
                    }
                }
            } catch (e: Exception) {
                UpdateCheckResult.Error(e.localizedMessage ?: "Offline or unable to reach GitHub")
            }
        }

    fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = latest.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val currentParts = current.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String,
        onProgress: (percent: Int, downloadedMb: Float, totalMb: Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(dir, fileName.ifBlank { "glass-sky-update.apk" })
            if (targetFile.exists()) targetFile.delete()

            val request = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "GlassSky-Android")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed (${response.code})")
                    )
                }
                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("Empty download body")
                )
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L

                body.byteStream().use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val pct = if (totalBytes > 0) {
                                ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
                            } else 0
                            onProgress(
                                pct,
                                downloadedBytes / (1024f * 1024f),
                                if (totalBytes > 0) totalBytes / (1024f * 1024f) else 0f
                            )
                        }
                        output.flush()
                    }
                }
            }
            Result.success(targetFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun installApk(context: Context, apkFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openReleaseInBrowser(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
