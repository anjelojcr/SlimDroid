package dev.anjelojcr.slimdroid.tools

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import dev.anjelojcr.slimdroid.core.PackageArchiveHelper
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class InstalledAppSummary(
    val packageName: String,
    val label: String,
    val versionName: String,
    val isSystemApp: Boolean,
    val apkFiles: List<File>,
    val totalBytes: Long
) {
    val isSplit: Boolean get() = apkFiles.size > 1
}

object ApkExtractorManager {
    private const val CACHE_TTL_MS = 300_000L

    @Volatile
    private var cachedApps: List<InstalledAppSummary>? = null

    @Volatile
    private var cachedAtMs: Long = 0L

    fun invalidateCache() {
        cachedApps = null
        cachedAtMs = 0L
    }

    @Suppress("DEPRECATION")
    fun listInstalledApps(context: Context, forceRefresh: Boolean = false): List<InstalledAppSummary> {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val snap = cachedApps
            if (snap != null && (now - cachedAtMs) < CACHE_TTL_MS) {
                return snap
            }
        }
        val pm = context.packageManager
        val packages = runCatching { pm.getInstalledPackages(0) }.getOrDefault(emptyList())
        val loaded = packages.mapNotNull { pkg ->
            val app = pkg.applicationInfo ?: return@mapNotNull null
            val files = mutableListOf<File>()
            app.publicSourceDir?.let { File(it) }?.takeIf { it.exists() }?.let { files.add(it) }
            app.splitPublicSourceDirs?.forEach { split ->
                File(split).takeIf { it.exists() }?.let { files.add(it) }
            }
            val total = files.sumOf { it.length() }
            val label = runCatching { pm.getApplicationLabel(app).toString() }.getOrDefault(pkg.packageName)
            val isSys = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            InstalledAppSummary(
                packageName = pkg.packageName,
                label = label,
                versionName = pkg.versionName.orEmpty(),
                isSystemApp = isSys,
                apkFiles = files,
                totalBytes = total
            )
        }.sortedBy { it.label.lowercase(Locale.ROOT) }
        cachedApps = loaded
        cachedAtMs = System.currentTimeMillis()
        return loaded
    }

    fun extract(app: InstalledAppSummary, asZipBundle: Boolean): String? {
        if (app.apkFiles.isEmpty()) return null
        val root = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "${PackageArchiveHelper.EXPORT_DIR}/Extracted"
        )
        if (!root.exists()) root.mkdirs()

        val safeName = "${app.packageName}_${app.versionName.ifBlank { "apk" }}".replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return runCatching {
            if (!app.isSplit && !asZipBundle) {
                val out = File(root, "$safeName.apk")
                app.apkFiles.first().copyTo(out, overwrite = true)
                out.absolutePath
            } else {
                val out = File(root, "$safeName.apks")
                ZipOutputStream(BufferedOutputStream(FileOutputStream(out))).use { zos ->
                    app.apkFiles.forEach { file ->
                        zos.putNextEntry(ZipEntry(file.name))
                        FileInputStream(file).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
                out.absolutePath
            }
        }.getOrNull()
    }
}

data class InstallOptions(
    val replaceExisting: Boolean = true,
    val allowDowngrade: Boolean = false,
    val grantAllPermissions: Boolean = false,
    val bypassLowTargetSdk: Boolean = false
)

data class InstallOutcome(
    val success: Boolean,
    val message: String
)

object ShellApkInstaller {
    private val sessionIdRegex = Regex("\\[(\\d+)]")

    fun installFromUris(context: Context, uris: List<Uri>, options: InstallOptions): InstallOutcome {
        if (uris.isEmpty()) return InstallOutcome(false, "No APK files selected")
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = true)) {
            return InstallOutcome(false, "Shizuku or Direct Root (su) is required for silent shell install")
        }

        val stageDir = File(context.cacheDir, "apk_stage_${System.currentTimeMillis()}").apply { mkdirs() }
        val stagedApks = mutableListOf<File>()
        try {
            uris.forEachIndexed { idx, uri ->
                val rawFile = File(stageDir, "input_$idx")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(rawFile).use { output -> input.copyTo(output) }
                } ?: return InstallOutcome(false, "Unable to read selected file")

                val extractedSplits = unpackIfSplitArchive(rawFile, stageDir, idx)
                if (extractedSplits.isNotEmpty()) {
                    stagedApks.addAll(extractedSplits)
                } else {
                    val renamed = File(stageDir, "base_$idx.apk")
                    rawFile.renameTo(renamed)
                    stagedApks.add(renamed)
                }
            }

            if (stagedApks.isEmpty()) return InstallOutcome(false, "No .apk entries found in archive")

            val totalSize = stagedApks.sumOf { it.length() }
            val createCmd = buildList {
                add("pm"); add("install-create"); add("-S"); add(totalSize.toString())
                if (options.replaceExisting) add("-r")
                if (options.allowDowngrade) add("-d")
                if (options.grantAllPermissions) add("-g")
                if (options.bypassLowTargetSdk) add("--bypass-low-target-sdk-block")
            }.toTypedArray()

            val createRes = CommandExecutor.execute(createCmd)
            val sessionId = sessionIdRegex.find(createRes.output)?.groupValues?.get(1)
                ?: return InstallOutcome(false, "Failed to create install session: ${createRes.output}")

            stagedApks.forEachIndexed { index, apk ->
                val writeRes = apk.inputStream().use { input ->
                    CommandExecutor.executeWithInput(
                        arrayOf("pm", "install-write", "-S", apk.length().toString(), sessionId, "split_$index.apk", "-"),
                        input
                    )
                }
                if (!writeRes.isSuccess || !writeRes.output.contains("Success", ignoreCase = true)) {
                    CommandExecutor.execute(arrayOf("pm", "install-abandon", sessionId))
                    return InstallOutcome(false, "Write failed (${apk.name}): ${writeRes.output}")
                }
            }

            val commitRes = CommandExecutor.execute(arrayOf("pm", "install-commit", sessionId))
            val ok = commitRes.isSuccess && commitRes.output.contains("Success", ignoreCase = true)
            if (ok) ApkExtractorManager.invalidateCache()
            return InstallOutcome(ok, commitRes.output.ifBlank { if (ok) "Installed successfully" else "Install failed" })
        } finally {
            stageDir.deleteRecursively()
        }
    }

    private fun unpackIfSplitArchive(rawFile: File, stageDir: File, idx: Int): List<File> {
        val splits = mutableListOf<File>()
        runCatching {
            ZipInputStream(FileInputStream(rawFile)).use { zis ->
                var hasManifest = false
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "AndroidManifest.xml") {
                        hasManifest = true
                        break
                    }
                    if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                        val safeName = File(entry.name).name
                        val target = File(stageDir, "${idx}_$safeName")
                        FileOutputStream(target).use { out -> zis.copyTo(out) }
                        splits.add(target)
                    }
                    entry = zis.nextEntry
                }
                if (hasManifest) {
                    splits.forEach { it.delete() }
                    splits.clear()
                }
            }
        }
        return splits
    }
}

data class PermissionItem(
    val name: String,
    val granted: Boolean
)

object PermissionsManager {
    private const val PREFS_NAME = "permissions_manager"
    private const val KEY_REVOKED = "revoked_log"
    private const val KEY_AUTO_DISABLER = "auto_disabler_pkgs"

    @Suppress("DEPRECATION")
    fun listRuntimePermissions(context: Context, packageName: String): List<PermissionItem> {
        val pm = context.packageManager
        val pkgInfo = runCatching { pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS) }.getOrNull()
            ?: return emptyList()
        val req = pkgInfo.requestedPermissions ?: return emptyList()
        val flags = pkgInfo.requestedPermissionsFlags ?: IntArray(req.size)
        return req.mapIndexedNotNull { idx, perm ->
            val info = runCatching { pm.getPermissionInfo(perm, 0) }.getOrNull()
            val isDangerous = info != null &&
                (info.protectionLevel and android.content.pm.PermissionInfo.PROTECTION_MASK_BASE) ==
                android.content.pm.PermissionInfo.PROTECTION_DANGEROUS
            if (!isDangerous) return@mapIndexedNotNull null
            val granted = (flags.getOrElse(idx) { 0 } and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            PermissionItem(perm, granted)
        }.sortedBy { it.name }
    }

    fun setPermission(context: Context, packageName: String, permission: String, grant: Boolean): Boolean {
        val ok = if (grant) {
            DeveloperOptionsManager.grantPermission(packageName, permission)
        } else {
            DeveloperOptionsManager.revokePermission(packageName, permission)
        }
        if (ok) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val set = prefs.getStringSet(KEY_REVOKED, emptySet()).orEmpty().toMutableSet()
            val entry = "$packageName|$permission"
            if (grant) set.remove(entry) else set.add(entry)
            prefs.edit().putStringSet(KEY_REVOKED, set).apply()
        }
        return ok
    }

    fun getRevokedRecords(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_REVOKED, emptySet()).orEmpty()

    fun regrantAllRevoked(context: Context): Int {
        var count = 0
        val records = getRevokedRecords(context).toList()
        records.forEach { rec ->
            val parts = rec.split("|")
            if (parts.size == 2 && setPermission(context, parts[0], parts[1], grant = true)) {
                count++
            }
        }
        return count
    }

    fun getAutoDisablePackages(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_AUTO_DISABLER, emptySet()).orEmpty()

    fun setAutoDisablePackage(context: Context, packageName: String, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val set = getAutoDisablePackages(context).toMutableSet()
        if (enabled) set.add(packageName) else set.remove(packageName)
        prefs.edit().putStringSet(KEY_AUTO_DISABLER, set).apply()
    }
}

object AutoForceStopManager {
    private const val PREFS_NAME = "auto_force_stop"
    private const val KEY_TARGETS = "targets"
    private const val KEY_EXCLUSIONS = "exclusions"

    fun getTargets(context: Context): Set<String> = readSet(context, KEY_TARGETS)

    fun toggleTarget(context: Context, packageName: String, enabled: Boolean) {
        val set = getTargets(context).toMutableSet()
        if (enabled) set.add(packageName) else set.remove(packageName)
        writeSet(context, KEY_TARGETS, set)
    }

    fun getExclusions(context: Context): Set<String> = readSet(context, KEY_EXCLUSIONS)

    fun toggleExclusion(context: Context, packageName: String, excluded: Boolean) {
        val set = getExclusions(context).toMutableSet()
        if (excluded) set.add(packageName) else set.remove(packageName)
        writeSet(context, KEY_EXCLUSIONS, set)
    }

    fun forceStopTargets(context: Context): Int {
        val targets = getTargets(context).toList()
        if (targets.isEmpty() || !CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return 0
        var stopped = 0
        targets.chunked(30).forEach { chunk ->
            val res = CommandExecutor.executeBatch(chunk.map { arrayOf("am", "force-stop", it) })
            if (res.isSuccess) stopped += chunk.size
        }
        return stopped
    }

    fun closeNonExcludedUserApps(context: Context): Int {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return 0
        val protectedPkgs = PackageArchiveHelper.getUnsafeToKillPackages(context)
        val excluded = getExclusions(context)
        val pm = context.packageManager
        val apps = runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList())
        val targets = apps.mapNotNull { app ->
            val isSys = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (!isSys && app.packageName !in protectedPkgs && app.packageName !in excluded) {
                app.packageName
            } else {
                null
            }
        }
        var count = 0
        targets.chunked(30).forEach { chunk ->
            val res = CommandExecutor.executeBatch(chunk.map { arrayOf("am", "force-stop", it) })
            if (res.isSuccess) count += chunk.size
        }
        return count
    }

    private fun readSet(context: Context, key: String): Set<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(key, null)
            ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        }.getOrDefault(emptySet())
    }

    private fun writeSet(context: Context, key: String, set: Set<String>) {
        val arr = JSONArray()
        set.sorted().forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(key, arr.toString()).apply()
    }
}

data class ActivityEntry(
    val packageName: String,
    val className: String,
    val exported: Boolean
)

object ActivityLauncherManager {
    @Suppress("DEPRECATION")
    fun listActivities(context: Context, packageName: String): List<ActivityEntry> {
        val pkgInfo = runCatching {
            context.packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
        }.getOrNull() ?: return emptyList()
        return pkgInfo.activities.orEmpty().map { act ->
            ActivityEntry(packageName = packageName, className = act.name, exported = act.exported)
        }.sortedBy { it.className }
    }

    fun launchActivity(context: Context, entry: ActivityEntry): Boolean {
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val res = CommandExecutor.execute(
                arrayOf("am", "start", "-n", "${entry.packageName}/${entry.className}")
            )
            if (res.isSuccess && !res.output.contains("Error", ignoreCase = true)) return true
        }
        return runCatching {
            val intent = android.content.Intent().apply {
                setClassName(entry.packageName, entry.className)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
