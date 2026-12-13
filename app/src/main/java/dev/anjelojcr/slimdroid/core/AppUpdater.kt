package dev.anjelojcr.slimdroid.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import dev.anjelojcr.slimdroid.BuildConfig
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val changelog: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkName: String?,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val sha256SumsUrl: String? = null
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object AppUpdater {
    private const val TAG = "AppUpdater"
    private const val TIMEOUT_MS = 15_000
    const val REPO_OWNER = "anjelojcr"
    const val REPO_NAME = "SlimDroid"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val RELEASES_WEB_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"

    fun checkForUpdate(currentVersion: String = BuildConfig.VERSION_NAME): UpdateCheckResult {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SlimDroid/$currentVersion")
            }

            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return UpdateCheckResult.UpToDate(currentVersion, currentVersion)
            }
            if (code != HttpURLConnection.HTTP_OK) {
                return UpdateCheckResult.Error("GitHub API HTTP $code")
            }

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val release = parseReleaseJson(body)
                ?: return UpdateCheckResult.Error("Invalid release response")

            if (isNewerVersion(release.versionName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(release)
            } else {
                UpdateCheckResult.UpToDate(currentVersion, release.versionName)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Update check failed", e)
            UpdateCheckResult.Error(e.message ?: e.javaClass.simpleName)
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseReleaseJson(jsonText: String): ReleaseInfo? {
        return runCatching {
            val obj = JSONObject(jsonText)
            val tag = obj.optString("tag_name").trim()
            if (tag.isBlank()) return null
            val cleanVersion = normalizeVersion(tag)
            val title = obj.optString("name").ifBlank { tag }
            val body = obj.optString("body").trim()
            val htmlUrl = obj.optString("html_url").ifBlank { RELEASES_WEB_URL }
            val publishedAt = obj.optString("published_at")

            val assets = obj.optJSONArray("assets")
            var chosenName: String? = null
            var chosenUrl: String? = null
            var chosenSize = 0L
            var checksumsUrl: String? = null

            if (assets != null) {
                val apkCandidates = mutableListOf<Triple<String, String, Long>>()
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    val size = asset.optLong("size", 0L)
                    if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                        apkCandidates.add(Triple(name, url, size))
                    } else if ((name.equals("SHA256SUMS.txt", ignoreCase = true) || name.endsWith(".sha256", ignoreCase = true)) && url.isNotBlank()) {
                        checksumsUrl = url
                    }
                }
                val best = apkCandidates.firstOrNull { (name, _, _) ->
                    !name.contains("debug", ignoreCase = true)
                } ?: apkCandidates.firstOrNull()

                if (best != null) {
                    chosenName = best.first
                    chosenUrl = best.second
                    chosenSize = best.third
                }
            }

            ReleaseInfo(
                tagName = tag,
                versionName = cleanVersion,
                title = title,
                changelog = body,
                htmlUrl = htmlUrl,
                publishedAt = publishedAt,
                apkName = chosenName,
                apkDownloadUrl = chosenUrl,
                apkSizeBytes = chosenSize,
                sha256SumsUrl = checksumsUrl
            )
        }.getOrNull()
    }

    internal fun normalizeVersion(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V")
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = parseNumericParts(remote)
        val currentParts = parseNumericParts(current)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) {
            return normalizeVersion(remote) != normalizeVersion(current)
        }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseNumericParts(version: String): List<Int> {
        val core = normalizeVersion(version).substringBefore('-').substringBefore('+')
        return core.split('.').mapNotNull { it.trim().toIntOrNull() }
    }

    fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File? {
        val urlStr = release.apkDownloadUrl ?: return null
        val safeName = (release.apkName ?: "SlimDroid-${release.versionName}.apk")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val dir = File(context.cacheDir, "updates").apply {
            if (!exists()) mkdirs()
            listFiles()?.forEach { old -> if (old.name != safeName) old.delete() }
        }
        val tempFile = File(dir, "$safeName.part")
        val targetFile = File(dir, safeName)

        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = 30_000
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", "SlimDroid/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "APK download failed with HTTP ${conn.responseCode}")
                return null
            }

            val total = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        onProgress(downloaded, total)
                    }
                }
            }

            val expectedSha = release.sha256SumsUrl?.let { sumsUrl ->
                fetchExpectedSha256(sumsUrl, release.apkName ?: safeName)
            }
            if (!verifyApkIntegrity(tempFile, expectedSha)) {
                Log.e(TAG, "APK integrity/SHA-256 verification failed for $safeName")
                tempFile.delete()
                return null
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        } catch (e: Exception) {
            Log.e(TAG, "APK download error", e)
            tempFile.delete()
            null
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseSha256Sums(content: String, targetFileName: String): String? {
        val hexRe = Regex("^[0-9a-fA-F]{64}$")
        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split(Regex("\\s+"), limit = 2)
            if (parts.size == 2 && hexRe.matches(parts[0])) {
                val fname = parts[1].trim().removePrefix("*")
                if (fname.equals(targetFileName, ignoreCase = true)) {
                    return parts[0].lowercase(Locale.ROOT)
                }
            }
        }
        return null
    }

    internal fun computeFileSha256(file: File): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    internal fun verifyApkIntegrity(file: File, expectedSha256: String?): Boolean {
        if (!isValidApkZipHeader(file)) return false
        if (expectedSha256.isNullOrBlank()) return true
        val actual = computeFileSha256(file) ?: return false
        return actual.equals(expectedSha256.trim(), ignoreCase = true)
    }

    private fun fetchExpectedSha256(sumsUrl: String, apkName: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(sumsUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", "SlimDroid/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseSha256Sums(body, apkName)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun isValidApkZipHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4) return false
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(4)
                input.read(header) == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchSystemInstaller(context: Context, apkFile: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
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
            true
        }.getOrDefault(false)
    }

    fun installSilently(apkFile: File): Boolean {
        if (!apkFile.exists() || !CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return false
        val size = apkFile.length().toString()
        val createRes = CommandExecutor.execute(arrayOf("pm", "install-create", "-r", "-S", size))
        val sessionId = Regex("\\[(\\d+)]").find(createRes.output)?.groupValues?.get(1) ?: return false
        val writeRes = apkFile.inputStream().use { input ->
            CommandExecutor.executeWithInput(
                arrayOf("pm", "install-write", "-S", size, sessionId, "base.apk", "-"),
                input
            )
        }
        if (!writeRes.isSuccess || !writeRes.output.contains("Success", ignoreCase = true)) {
            CommandExecutor.execute(arrayOf("pm", "install-abandon", sessionId))
            return false
        }
        val commitRes = CommandExecutor.execute(arrayOf("pm", "install-commit", sessionId))
        return commitRes.isSuccess && commitRes.output.contains("Success", ignoreCase = true)
    }

    fun openReleasePage(context: Context, url: String = RELEASES_WEB_URL): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
