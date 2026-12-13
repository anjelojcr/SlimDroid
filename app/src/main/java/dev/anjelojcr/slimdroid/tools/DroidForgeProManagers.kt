package dev.anjelojcr.slimdroid.tools

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import dev.anjelojcr.slimdroid.core.PackageArchiveHelper
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.shell.ShizukuEngine
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipFile

// =========================================================================
// 1. Storage & Heavy Files Analyzer
// =========================================================================

data class StorageFolderUsage(
    val label: String,
    val path: String,
    val sizeBytes: Long
)

data class HeavyFileEntry(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val isApk: Boolean
)

data class StorageDeepReport(
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
    val folders: List<StorageFolderUsage>,
    val heavyFiles: List<HeavyFileEntry>,
    val staleApks: List<HeavyFileEntry>
)

object StorageAnalyzerManager {

    private const val HEAVY_THRESHOLD_BYTES = 20L * 1024L * 1024L // 20 MB

    @Volatile
    var cachedQuickSummary: Pair<Long, Long> = 0L to 0L
        private set

    fun quickSummary(): Pair<Long, Long> {
        val result = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes
            val free = stat.availableBytes
            free to total
        }.getOrDefault(0L to 0L)
        if (result.second > 0L) cachedQuickSummary = result
        return result
    }

    fun analyze(): StorageDeepReport {
        val (freeBytes, totalBytes) = quickSummary()
        val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)

        val extRoot = Environment.getExternalStorageDirectory()
        val candidateFolders = listOf(
            "Descargas / Download" to File(extRoot, "Download"),
            "Cámara y Fotos (DCIM)" to File(extRoot, "DCIM"),
            "Imágenes (Pictures)" to File(extRoot, "Pictures"),
            "Videos (Movies)" to File(extRoot, "Movies"),
            "Documentos" to File(extRoot, "Documents"),
            "WhatsApp" to File(extRoot, "Android/media/com.whatsapp/WhatsApp"),
            "Telegram" to File(extRoot, "Android/data/org.telegram.messenger/files"),
            "Android/data (Apps)" to File(extRoot, "Android/data"),
            "Android/obb (Juegos)" to File(extRoot, "Android/obb")
        )

        val folders = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            scanFoldersPrivileged(candidateFolders)
        } else {
            candidateFolders.mapNotNull { (label, dir) ->
                if (!dir.exists()) return@mapNotNull null
                val sz = safeDirSize(dir, maxDepth = 4)
                if (sz > 0L) StorageFolderUsage(label, dir.absolutePath, sz) else null
            }.sortedByDescending { it.sizeBytes }
        }

        val heavyFiles = mutableListOf<HeavyFileEntry>()
        val staleApks = mutableListOf<HeavyFileEntry>()

        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val heavyRes = CommandExecutor.execute(
                arrayOf("sh", "-c", "find /sdcard -maxdepth 5 -type f -size +20M -exec ls -l {} + 2>/dev/null | head -n 60")
            )
            heavyFiles.addAll(parseLsFiles(heavyRes.output, onlyHeavy = true))

            val apkRes = CommandExecutor.execute(
                arrayOf("sh", "-c", "find /sdcard/Download /sdcard/Telegram /sdcard/Android/media/com.whatsapp -maxdepth 4 -type f -iname '*.apk' -exec ls -l {} + 2>/dev/null | head -n 40")
            )
            staleApks.addAll(parseLsFiles(apkRes.output, onlyHeavy = false))
        }

        if (heavyFiles.isEmpty() && extRoot.exists()) {
            walkStorageFiles(extRoot, maxDepth = 4, heavyOut = heavyFiles, apksOut = staleApks)
        }

        return StorageDeepReport(
            totalBytes = totalBytes,
            freeBytes = freeBytes,
            usedBytes = usedBytes,
            folders = folders,
            heavyFiles = heavyFiles.distinctBy { it.path }.sortedByDescending { it.sizeBytes }.take(50),
            staleApks = staleApks.distinctBy { it.path }.sortedByDescending { it.sizeBytes }.take(40)
        )
    }

    private fun scanFoldersPrivileged(candidates: List<Pair<String, File>>): List<StorageFolderUsage> {
        val cmds = candidates.mapIndexed { idx, (_, dir) ->
            arrayOf("sh", "-c", "if [ -d '${dir.absolutePath}' ]; then s=\$(du -sk '${dir.absolutePath}' 2>/dev/null | cut -f1); echo \"$idx|\$s\"; fi")
        }
        val res = CommandExecutor.executeBatch(cmds)
        val sizesByIndex = parseDuOutput(res.output)
        return candidates.mapIndexedNotNull { idx, (label, dir) ->
            val kb = sizesByIndex[idx] ?: return@mapIndexedNotNull null
            if (kb <= 0L) null else StorageFolderUsage(label, dir.absolutePath, kb * 1024L)
        }.sortedByDescending { it.sizeBytes }
    }

    internal fun parseDuOutput(raw: String): Map<Int, Long> {
        val map = HashMap<Int, Long>()
        for (line in raw.lineSequence()) {
            val parts = line.trim().split('|')
            if (parts.size == 2) {
                val idx = parts[0].toIntOrNull() ?: continue
                val kb = parts[1].trim().toLongOrNull() ?: continue
                map[idx] = kb
            }
        }
        return map
    }

    internal fun parseLsFiles(raw: String, onlyHeavy: Boolean): List<HeavyFileEntry> {
        val out = mutableListOf<HeavyFileEntry>()
        val regex = Regex("""^-\S+\s+\d+\s+\S+\s+\S+\s+(\d+)\s+\d{4}-\d{2}-\d{2}\s+\d{2}:\d{2}\s+(.+)$""")
        for (line in raw.lineSequence()) {
            val m = regex.find(line.trim()) ?: continue
            val size = m.groupValues[1].toLongOrNull() ?: continue
            if (onlyHeavy && size < HEAVY_THRESHOLD_BYTES) continue
            val path = m.groupValues[2].trim()
            val name = path.substringAfterLast('/')
            out.add(HeavyFileEntry(name = name, path = path, sizeBytes = size, isApk = name.endsWith(".apk", ignoreCase = true)))
        }
        return out
    }

    private fun safeDirSize(dir: File, maxDepth: Int, depth: Int = 0): Long {
        if (depth > maxDepth) return 0L
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return 0L
        var sum = 0L
        for (c in children) {
            sum += if (c.isDirectory) safeDirSize(c, maxDepth, depth + 1) else c.length()
        }
        return sum
    }

    private fun walkStorageFiles(
        dir: File,
        maxDepth: Int,
        depth: Int = 0,
        heavyOut: MutableList<HeavyFileEntry>,
        apksOut: MutableList<HeavyFileEntry>
    ) {
        if (depth > maxDepth || heavyOut.size > 120) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (c in children) {
            if (c.isDirectory) {
                if (!c.name.startsWith(".")) {
                    walkStorageFiles(c, maxDepth, depth + 1, heavyOut, apksOut)
                }
            } else {
                val len = c.length()
                val isApk = c.name.endsWith(".apk", ignoreCase = true)
                if (len >= HEAVY_THRESHOLD_BYTES) {
                    heavyOut.add(HeavyFileEntry(c.name, c.absolutePath, len, isApk))
                }
                if (isApk) {
                    apksOut.add(HeavyFileEntry(c.name, c.absolutePath, len, true))
                }
            }
        }
    }

    fun deleteFile(path: String): Boolean {
        val safePath = path.trim()
        if (safePath.isBlank() || safePath == "/" || safePath == "/sdcard") return false
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val res = CommandExecutor.execute(arrayOf("rm", "-f", safePath))
            if (res.isSuccess) return true
        }
        return runCatching { File(safePath).delete() }.getOrDefault(false)
    }

    fun deleteAll(paths: List<String>): Int {
        var deleted = 0
        for (p in paths) {
            if (deleteFile(p)) deleted++
        }
        return deleted
    }
}

// =========================================================================
// 2. Per-App Firewall / Internet Blocker (No VPN — NetPolicy + Optional Root iptables)
// =========================================================================

data class FirewallAppEntry(
    val packageName: String,
    val label: String,
    val uid: Int,
    val isSystem: Boolean,
    val isBlocked: Boolean
)

object AppFirewallManager {

    private const val PREFS = "droidforge_firewall"
    private const val KEY_IPTABLES_UIDS = "iptables_uids"

    fun hasRootNetControl(): Boolean {
        val status = CommandExecutor.resolveStatus(checkRoot = false)
        return status == dev.anjelojcr.slimdroid.data.BackendStatus.DIRECT_ROOT ||
            status == dev.anjelojcr.slimdroid.data.BackendStatus.SHIZUKU_ROOT ||
            ShizukuEngine.isRunningAsRoot()
    }

    fun loadApps(context: Context): List<FirewallAppEntry> {
        val blockedUids = HashSet<Int>()
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val res = CommandExecutor.execute(arrayOf("cmd", "netpolicy", "list", "restrict-background-blacklist"))
            blockedUids.addAll(parseBlockedUids(res.output))
        }
        val savedRootUids = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_IPTABLES_UIDS, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
        blockedUids.addAll(savedRootUids)

        val pm = context.packageManager
        val installed = ApkExtractorManager.listInstalledApps(context)
        return installed.mapNotNull { app ->
            val uid = runCatching { pm.getApplicationInfo(app.packageName, 0).uid }.getOrNull() ?: return@mapNotNull null
            FirewallAppEntry(
                packageName = app.packageName,
                label = app.label,
                uid = uid,
                isSystem = app.isSystemApp,
                isBlocked = uid in blockedUids
            )
        }.sortedWith(compareByDescending<FirewallAppEntry> { it.isBlocked }.thenBy { it.label.lowercase(Locale.ROOT) })
    }

    internal fun parseBlockedUids(raw: String): Set<Int> {
        val out = HashSet<Int>()
        val tokenRegex = Regex("""\b(\d{4,6})\b""")
        for (line in raw.lineSequence()) {
            if (line.contains("Restrict background blacklisted", ignoreCase = true) || line.trim().all { it.isDigit() || it.isWhitespace() }) {
                tokenRegex.findAll(line).forEach { m ->
                    m.groupValues[1].toIntOrNull()?.let { uid ->
                        if (uid >= 10_000) out.add(uid)
                    }
                }
            }
        }
        return out
    }

    fun setBlocked(context: Context, entry: FirewallAppEntry, block: Boolean): Boolean {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return false
        val uidStr = entry.uid.toString()
        val cmds = mutableListOf<Array<String>>()
        if (block) {
            cmds.add(arrayOf("cmd", "netpolicy", "set", "restrict-background", "true"))
            cmds.add(arrayOf("cmd", "netpolicy", "add", "restrict-background-blacklist", uidStr))
            cmds.add(arrayOf("cmd", "appops", "set", entry.packageName, "RUN_IN_BACKGROUND", "ignore"))
            if (hasRootNetControl()) {
                cmds.add(arrayOf("iptables", "-I", "OUTPUT", "-m", "owner", "--uid-owner", uidStr, "-j", "REJECT"))
                cmds.add(arrayOf("ip6tables", "-I", "OUTPUT", "-m", "owner", "--uid-owner", uidStr, "-j", "REJECT"))
            }
        } else {
            cmds.add(arrayOf("cmd", "netpolicy", "remove", "restrict-background-blacklist", uidStr))
            cmds.add(arrayOf("cmd", "appops", "set", entry.packageName, "RUN_IN_BACKGROUND", "allow"))
            if (hasRootNetControl()) {
                cmds.add(arrayOf("iptables", "-D", "OUTPUT", "-m", "owner", "--uid-owner", uidStr, "-j", "REJECT"))
                cmds.add(arrayOf("ip6tables", "-D", "OUTPUT", "-m", "owner", "--uid-owner", uidStr, "-j", "REJECT"))
            }
        }
        val res = CommandExecutor.executeBatch(cmds)
        if (hasRootNetControl()) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val set = prefs.getStringSet(KEY_IPTABLES_UIDS, emptySet()).orEmpty().toMutableSet()
            if (block) set.add(uidStr) else set.remove(uidStr)
            prefs.edit().putStringSet(KEY_IPTABLES_UIDS, set).apply()
        }
        return res.isSuccess || !res.output.contains("SecurityException", ignoreCase = true)
    }

    fun unblockAll(context: Context, entries: List<FirewallAppEntry>): Int {
        val blocked = entries.filter { it.isBlocked }
        if (blocked.isEmpty() || !CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return 0
        val rootNet = hasRootNetControl()
        val cmds = buildList {
            for (e in blocked) {
                val uidStr = e.uid.toString()
                add(arrayOf("cmd", "netpolicy", "remove", "restrict-background-blacklist", uidStr))
                add(arrayOf("cmd", "appops", "set", e.packageName, "RUN_IN_BACKGROUND", "allow"))
                if (rootNet) {
                    add(arrayOf("iptables", "-D", "OUTPUT", "-m", "owner", "--uid-owner", uidStr, "-j", "REJECT"))
                    add(arrayOf("ip6tables", "-D", "OUTPUT", "-m", "owner", "--uid-owner", uidStr, "-j", "REJECT"))
                }
            }
        }
        CommandExecutor.executeBatch(cmds)
        if (rootNet) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putStringSet(KEY_IPTABLES_UIDS, emptySet()).apply()
        }
        return blocked.size
    }
}

// =========================================================================
// 3. App Boot Auto-Start Blocker (BOOT_COMPLETED + RUN_ANY_IN_BACKGROUND)
// =========================================================================

data class AutoStartAppEntry(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val bootBlocked: Boolean
)

object AppBootAutoStartManager {

    private const val BOOT_PERMISSION = "android.permission.RECEIVE_BOOT_COMPLETED"
    private const val PREFS = "droidforge_autostart_blocker"
    private const val KEY_BLOCKED = "blocked_pkgs"

    @Suppress("DEPRECATION")
    fun loadApps(context: Context): List<AutoStartAppEntry> {
        val pm = context.packageManager
        val savedBlocked = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_BLOCKED, emptySet())
            .orEmpty()

        val pkgs = runCatching {
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        }.getOrDefault(emptyList())

        val result = mutableListOf<AutoStartAppEntry>()
        for (info in pkgs) {
            val appInfo = info.applicationInfo ?: continue
            if (info.packageName == context.packageName) continue
            val req = info.requestedPermissions ?: continue
            if (!req.contains(BOOT_PERMISSION)) continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrNull()?.takeIf { it.isNotBlank() } ?: info.packageName
            result.add(
                AutoStartAppEntry(
                    packageName = info.packageName,
                    label = label,
                    isSystem = isSystem,
                    bootBlocked = info.packageName in savedBlocked
                )
            )
        }
        return result.sortedWith(compareByDescending<AutoStartAppEntry> { it.bootBlocked }.thenBy { it.label.lowercase(Locale.ROOT) })
    }

    fun setBootBlocked(context: Context, packageName: String, blocked: Boolean): Boolean {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return false
        val mode = if (blocked) "ignore" else "allow"
        val res = CommandExecutor.executeBatch(
            listOf(
                arrayOf("cmd", "appops", "set", packageName, "BOOT_COMPLETED", mode),
                arrayOf("cmd", "appops", "set", packageName, "RUN_ANY_IN_BACKGROUND", mode),
                arrayOf("cmd", "appops", "set", packageName, "RUN_IN_BACKGROUND", mode)
            )
        )
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_BLOCKED, emptySet()).orEmpty().toMutableSet()
        if (blocked) set.add(packageName) else set.remove(packageName)
        prefs.edit().putStringSet(KEY_BLOCKED, set).apply()
        return res.isSuccess || !res.output.contains("SecurityException", ignoreCase = true)
    }

    fun allowAll(context: Context, entries: List<AutoStartAppEntry>): Int {
        val blocked = entries.filter { it.bootBlocked }
        if (blocked.isEmpty() || !CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return 0
        val cmds = buildList {
            for (e in blocked) {
                add(arrayOf("cmd", "appops", "set", e.packageName, "BOOT_COMPLETED", "allow"))
                add(arrayOf("cmd", "appops", "set", e.packageName, "RUN_ANY_IN_BACKGROUND", "allow"))
                add(arrayOf("cmd", "appops", "set", e.packageName, "RUN_IN_BACKGROUND", "allow"))
            }
        }
        CommandExecutor.executeBatch(cmds)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_BLOCKED, emptySet()).apply()
        return blocked.size
    }
}

// =========================================================================
// 4. Live Logcat Viewer
// =========================================================================

data class LogcatEntry(
    val timestamp: String,
    val level: Char,
    val tag: String,
    val pid: String,
    val message: String
)

object LogcatManager {

    fun readRecent(maxLines: Int = 250): List<LogcatEntry> {
        val count = maxLines.coerceIn(50, 800).toString()
        val raw = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            CommandExecutor.execute(arrayOf("logcat", "-d", "-t", count, "-v", "time")).output
        } else {
            runCatching {
                val p = ProcessBuilder("logcat", "-d", "-t", count, "-v", "time").redirectErrorStream(true).start()
                p.inputStream.bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
        return parseLogcatLines(raw)
    }

    fun clearBuffer(): Boolean {
        return if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            CommandExecutor.execute(arrayOf("logcat", "-c")).isSuccess
        } else {
            runCatching { ProcessBuilder("logcat", "-c").start().waitFor() == 0 }.getOrDefault(false)
        }
    }

    internal fun parseLogcatLines(raw: String): List<LogcatEntry> {
        // Matches: 12-09 18:10:01.123 E/ActivityManager( 1234): message
        val regex = Regex("""^(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3})\s+([VDIWEFA])/([^(]+)\(\s*(\d+)\):\s*(.*)$""")
        val out = mutableListOf<LogcatEntry>()
        for (line in raw.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("---------")) continue
            val m = regex.find(trimmed)
            if (m != null) {
                out.add(
                    LogcatEntry(
                        timestamp = m.groupValues[1],
                        level = m.groupValues[2].firstOrNull() ?: 'I',
                        tag = m.groupValues[3].trim(),
                        pid = m.groupValues[4],
                        message = m.groupValues[5]
                    )
                )
            } else {
                out.add(LogcatEntry("", 'I', "raw", "", trimmed))
            }
        }
        return out
    }
}

// =========================================================================
// 5. DevTools Pro-style Deep App Inspector (Manifest, Components, Certs, .so Libs & Sensors)
// =========================================================================

data class AppDeepInspection(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val uid: Int,
    val minSdk: Int,
    val targetSdk: Int,
    val applicationClass: String,
    val apkPath: String,
    val apkSizeBytes: Long,
    val apkMd5: String,
    val dataDir: String,
    val nativeLibDir: String,
    val firstInstallMs: Long,
    val lastUpdateMs: Long,
    val sha256Cert: String,
    val md5Cert: String,
    val certDetails: X509CertDetails?,
    val packer: PackerDetectionResult,
    val activities: List<String>,
    val services: List<String>,
    val receivers: List<String>,
    val providers: List<String>,
    val permissions: List<String>,
    val nativeLibs: List<String>
)

data class HardwareSensorInfo(
    val name: String,
    val vendor: String,
    val typeName: String,
    val powerMa: Float,
    val maxRange: Float
)

object AppDeepInspectorManager {

    @Suppress("DEPRECATION")
    fun inspectPackage(context: Context, packageName: String): AppDeepInspection? {
        val pm = context.packageManager
        val flags = PackageManager.GET_ACTIVITIES or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS or
            PackageManager.GET_PERMISSIONS or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }

        val pi = runCatching { pm.getPackageInfo(packageName, flags) }.getOrNull() ?: return null
        val ai = pi.applicationInfo ?: return null
        val label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrNull().orEmpty().ifBlank { packageName }
        val apkPath = ai.sourceDir.orEmpty()
        val apkSize = runCatching { File(apkPath).length() }.getOrDefault(0L)

        val certBytes = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pi.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                pi.signatures?.firstOrNull()?.toByteArray()
            }
        }.getOrNull()

        val sha256 = certBytes?.let { digestHex(it, "SHA-256") } ?: "N/A"
        val md5 = certBytes?.let { digestHex(it, "MD5") } ?: "N/A"
        val certDetails = X509CertInspector.inspect(certBytes)
        val apkMd5 = if (apkPath.isNotBlank() && apkSize in 1L..(120L * 1024L * 1024L)) {
            X509CertInspector.fileDigestHex(File(apkPath), "MD5")
        } else {
            "N/A"
        }

        val allZipEntries = runCatching {
            if (apkPath.isBlank()) emptyList()
            else ZipFile(apkPath).use { zip ->
                zip.entries().asSequence().map { it.name }.toList()
            }
        }.getOrDefault(emptyList())

        val nativeLibs = allZipEntries
            .filter { it.startsWith("lib/") && it.endsWith(".so") }
            .sorted()

        val packer = ApkPackerDetector.detect(allZipEntries, ai.className)

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pi.longVersionCode
        } else {
            pi.versionCode.toLong()
        }

        return AppDeepInspection(
            packageName = packageName,
            label = label,
            versionName = pi.versionName ?: "?",
            versionCode = versionCode,
            uid = ai.uid,
            minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) ai.minSdkVersion else 0,
            targetSdk = ai.targetSdkVersion,
            applicationClass = ai.className.orEmpty(),
            apkPath = apkPath,
            apkSizeBytes = apkSize,
            apkMd5 = apkMd5,
            dataDir = ai.dataDir.orEmpty(),
            nativeLibDir = ai.nativeLibraryDir.orEmpty(),
            firstInstallMs = pi.firstInstallTime,
            lastUpdateMs = pi.lastUpdateTime,
            sha256Cert = sha256,
            md5Cert = md5,
            certDetails = certDetails,
            packer = packer,
            activities = pi.activities?.map { it.name }.orEmpty().sorted(),
            services = pi.services?.map { it.name }.orEmpty().sorted(),
            receivers = pi.receivers?.map { it.name }.orEmpty().sorted(),
            providers = pi.providers?.map { it.name }.orEmpty().sorted(),
            permissions = pi.requestedPermissions?.toList().orEmpty().sorted(),
            nativeLibs = nativeLibs
        )
    }

    fun extractNativeLibs(inspection: AppDeepInspection): String? {
        if (inspection.apkPath.isBlank() || inspection.nativeLibs.isEmpty()) return null
        val outDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "${PackageArchiveHelper.EXPORT_DIR}/libs/${inspection.packageName}"
        )
        return runCatching {
            if (!outDir.exists()) outDir.mkdirs()
            ZipFile(inspection.apkPath).use { zip ->
                for (entryName in inspection.nativeLibs) {
                    val entry = zip.getEntry(entryName) ?: continue
                    val target = File(outDir, entryName.removePrefix("lib/").replace('/', '_'))
                    zip.getInputStream(entry).use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                }
            }
            outDir.absolutePath
        }.getOrNull()
    }

    fun buildManifestReport(info: AppDeepInspection): String = buildString {
        appendLine("DroidForge App Inspector Report")
        appendLine("Package: ${info.packageName}")
        appendLine("Label: ${info.label}")
        appendLine("Version: ${info.versionName} (${info.versionCode})")
        appendLine("UID: ${info.uid} | minSdk: ${info.minSdk} | targetSdk: ${info.targetSdk}")
        appendLine("APK: ${info.apkPath}")
        appendLine("DataDir: ${info.dataDir}")
        appendLine("SHA-256: ${info.sha256Cert}")
        appendLine("MD5: ${info.md5Cert}")
        appendLine()
        appendLine("Permissions (${info.permissions.size}):")
        info.permissions.forEach { appendLine("  - $it") }
        appendLine()
        appendLine("Activities (${info.activities.size}):")
        info.activities.forEach { appendLine("  - $it") }
        appendLine()
        appendLine("Services (${info.services.size}):")
        info.services.forEach { appendLine("  - $it") }
        appendLine()
        appendLine("Receivers (${info.receivers.size}):")
        info.receivers.forEach { appendLine("  - $it") }
        appendLine()
        appendLine("Providers (${info.providers.size}):")
        info.providers.forEach { appendLine("  - $it") }
        appendLine()
        appendLine("Native .so Libraries (${info.nativeLibs.size}):")
        info.nativeLibs.forEach { appendLine("  - $it") }
    }

    fun listHardwareSensors(context: Context): List<HardwareSensorInfo> {
        val sm = context.getSystemService(SensorManager::class.java) ?: return emptyList()
        return sm.getSensorList(Sensor.TYPE_ALL).map { s ->
            HardwareSensorInfo(
                name = s.name.orEmpty(),
                vendor = s.vendor.orEmpty(),
                typeName = s.stringType.orEmpty().substringAfterLast('.'),
                powerMa = s.power,
                maxRange = s.maximumRange
            )
        }
    }

    internal fun digestHex(bytes: ByteArray, algorithm: String): String {
        val md = MessageDigest.getInstance(algorithm).digest(bytes)
        return md.joinToString(":") { "%02X".format(it) }
    }
}

// =========================================================================
// 6. DevTools Pro-style Live UI Layout / Hierarchy Inspector (`uiautomator`)
// =========================================================================

data class UiHierarchyNode(
    val className: String,
    val resourceId: String,
    val text: String,
    val contentDesc: String,
    val packageName: String,
    val bounds: String,
    val widthPx: Int,
    val heightPx: Int,
    val clickable: Boolean,
    val enabled: Boolean,
    val leftPx: Int = 0,
    val topPx: Int = 0,
    val rightPx: Int = 0,
    val bottomPx: Int = 0,
    val scrollable: Boolean = false,
    val focusable: Boolean = false,
    val checkable: Boolean = false,
    val checked: Boolean = false
)

data class LayoutCaptureResult(
    val nodes: List<UiHierarchyNode>,
    val rawXml: String,
    val error: String
)

object LayoutInspectorManager {

    fun captureCurrentHierarchy(): Pair<List<UiHierarchyNode>, String> {
        val full = captureCurrentHierarchyWithRaw()
        return full.nodes to full.error
    }

    fun captureCurrentHierarchyWithRaw(): LayoutCaptureResult {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            return LayoutCaptureResult(emptyList(), "", "Requires Shizuku or Root access")
        }
        val tmpPath = "/data/local/tmp/droidforge_ui.xml"
        val res = CommandExecutor.execute(
            arrayOf("sh", "-c", "uiautomator dump $tmpPath >/dev/null 2>&1 && cat $tmpPath && rm -f $tmpPath")
        )
        if (res.output.isBlank() || !res.output.contains("<hierarchy")) {
            return LayoutCaptureResult(
                emptyList(),
                "",
                res.output.ifBlank { "uiautomator dump returned empty output" }
            )
        }
        return LayoutCaptureResult(parseUiAutomatorXml(res.output), res.output, "")
    }

    fun exportLayoutXml(rawXml: String): String? {
        if (rawXml.isBlank()) return null
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "${PackageArchiveHelper.EXPORT_DIR}/layouts"
        )
        return runCatching {
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, "layout_${System.currentTimeMillis()}.xml")
            outFile.writeText(rawXml, Charsets.UTF_8)
            outFile.absolutePath
        }.getOrNull()
    }

    internal fun parseUiAutomatorXml(xml: String): List<UiHierarchyNode> {
        val nodeRegex = Regex("""<node\s+([^>]+?)/?>""")
        val attrRegex = Regex("""(\w[\w-]*)="([^"]*)"""")
        val boundsRegex = Regex("""\[(\d+),(\d+)]\[(\d+),(\d+)]""")
        val out = mutableListOf<UiHierarchyNode>()

        for (nodeMatch in nodeRegex.findAll(xml)) {
            val attrs = HashMap<String, String>()
            for (attr in attrRegex.findAll(nodeMatch.groupValues[1])) {
                attrs[attr.groupValues[1]] = attr.groupValues[2]
            }
            val bounds = attrs["bounds"].orEmpty()
            var x1 = 0
            var y1 = 0
            var x2 = 0
            var y2 = 0
            var w = 0
            var h = 0
            boundsRegex.find(bounds)?.let { bm ->
                x1 = bm.groupValues[1].toIntOrNull() ?: 0
                y1 = bm.groupValues[2].toIntOrNull() ?: 0
                x2 = bm.groupValues[3].toIntOrNull() ?: 0
                y2 = bm.groupValues[4].toIntOrNull() ?: 0
                w = (x2 - x1).coerceAtLeast(0)
                h = (y2 - y1).coerceAtLeast(0)
            }
            val cls = attrs["class"].orEmpty().substringAfterLast('.')
            val resId = attrs["resource-id"].orEmpty().substringAfter(":id/", attrs["resource-id"].orEmpty())
            val txt = attrs["text"].orEmpty()
            val desc = attrs["content-desc"].orEmpty()
            val pkg = attrs["package"].orEmpty()
            if (cls.isBlank() && resId.isBlank() && txt.isBlank()) continue
            out.add(
                UiHierarchyNode(
                    className = cls,
                    resourceId = resId,
                    text = txt,
                    contentDesc = desc,
                    packageName = pkg,
                    bounds = bounds,
                    widthPx = w,
                    heightPx = h,
                    clickable = attrs["clickable"] == "true",
                    enabled = attrs["enabled"] != "false",
                    leftPx = x1,
                    topPx = y1,
                    rightPx = x2,
                    bottomPx = y2,
                    scrollable = attrs["scrollable"] == "true",
                    focusable = attrs["focusable"] == "true",
                    checkable = attrs["checkable"] == "true",
                    checked = attrs["checked"] == "true"
                )
            )
        }
        return out
    }
}
