package dev.anjelojcr.slimdroid.tools

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Environment
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.InetAddress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

// ═══════════════════════════════════════════════════════════════════════════════
// 1. WAKELOCK & STANDBY DRAIN MONITOR (dumpsys power + batterystats)
// ═══════════════════════════════════════════════════════════════════════════════

data class WakelockEntry(
    val tag: String,
    val owner: String,
    val durationMs: Long,
    val count: Int,
    val isActiveNow: Boolean,
    val isKernel: Boolean
)

data class WakelockReport(
    val dozeState: String,
    val wakefulness: String,
    val activeLocks: List<WakelockEntry>,
    val topDrainers: List<WakelockEntry>,
    val hasPrivilegedData: Boolean
)

object WakelockMonitorManager {
    private val durationTokenRe = Regex("(\\d+)\\s*(d|h|m|ms|s)\\b")
    private val activeLockRe = Regex("(PARTIAL_WAKE_LOCK|FULL_WAKE_LOCK|SCREEN_DIM_WAKE_LOCK|PROXIMITY_SCREEN_OFF_WAKE_LOCK)\\s+'([^']+)'[^\\n]*uid=(\\d+)")
    private val activePkgRe = Regex("WorkSource\\{[^}]*\\s([a-zA-Z0-9._]+)\\}|\\b([a-zA-Z][a-zA-Z0-9_]*\\.[a-zA-Z0-9._]+)\\b")
    private val batteryStatRe = Regex("(Kernel )?Wake lock\\s+(.+?):\\s+([0-9]+(?:d|h|m|s|ms)(?:\\s+[0-9]+(?:d|h|m|s|ms))*)\\s+(?:partial|full|realtime)?\\s*\\((\\d+)\\s+times\\)", RegexOption.IGNORE_CASE)

    fun parseDurationMs(raw: String): Long {
        var total = 0L
        for (m in durationTokenRe.findAll(raw)) {
            val n = m.groupValues[1].toLongOrNull() ?: continue
            total += when (m.groupValues[2]) {
                "d" -> n * 86_400_000L
                "h" -> n * 3_600_000L
                "m" -> n * 60_000L
                "s" -> n * 1_000L
                "ms" -> n
                else -> 0L
            }
        }
        return total
    }

    fun formatDuration(ms: Long): String {
        if (ms < 1000L) return "${ms}ms"
        val sec = ms / 1000L
        val h = sec / 3600L
        val m = (sec % 3600L) / 60L
        val s = sec % 60L
        return when {
            h > 0L -> "${h}h ${m}m ${s}s"
            m > 0L -> "${m}m ${s}s"
            else -> "${s}s"
        }
    }

    internal fun parseActiveLocks(powerOutput: String, uidToPkg: Map<Int, String> = emptyMap()): List<WakelockEntry> {
        val out = mutableListOf<WakelockEntry>()
        for (line in powerOutput.lineSequence()) {
            val m = activeLockRe.find(line) ?: continue
            val tag = m.groupValues[2].trim()
            val uid = m.groupValues[3].toIntOrNull() ?: -1
            val fromLine = activePkgRe.find(line)?.let { it.groupValues[1].ifBlank { it.groupValues[2] } }
            val owner = uidToPkg[uid] ?: fromLine ?: "uid:$uid"
            out.add(WakelockEntry(tag = tag, owner = owner, durationMs = 0L, count = 1, isActiveNow = true, isKernel = false))
        }
        return out.distinctBy { "${it.tag}_${it.owner}" }
    }

    internal fun parseBatteryStatsLocks(statsOutput: String): List<WakelockEntry> {
        val out = mutableListOf<WakelockEntry>()
        for (line in statsOutput.lineSequence()) {
            val m = batteryStatRe.find(line) ?: continue
            val isKernel = m.groupValues[1].isNotBlank()
            val rawTag = m.groupValues[2].trim()
            val durMs = parseDurationMs(m.groupValues[3])
            val count = m.groupValues[4].toIntOrNull() ?: 1
            if (durMs <= 0L) continue
            val owner = if (isKernel) "kernel" else rawTag.substringBefore(':').substringBefore('/').trim()
            out.add(
                WakelockEntry(
                    tag = rawTag,
                    owner = owner,
                    durationMs = durMs,
                    count = count,
                    isActiveNow = false,
                    isKernel = isKernel
                )
            )
        }
        return out.sortedByDescending { it.durationMs }.take(40)
    }

    fun inspect(context: Context): WakelockReport {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            return WakelockReport("UNKNOWN", "UNKNOWN", emptyList(), emptyList(), hasPrivilegedData = false)
        }
        // Single batched shell query for power wake locks, Doze state, and standby wakelock drainers
        val script = "echo '===WAKE==='; dumpsys power | grep -E 'mWakefulness=|PARTIAL_WAKE_LOCK|FULL_WAKE_LOCK|PROXIMITY_SCREEN_OFF_WAKE_LOCK' | head -n 45; " +
            "echo '===DOZE==='; dumpsys deviceidle get deep 2>/dev/null; " +
            "echo '===STATS==='; dumpsys batterystats --charged 2>/dev/null | grep -E 'Wake lock ' | head -n 80"
        val res = CommandExecutor.execute(arrayOf("sh", "-c", script))
        val text = res.output
        val wakeSec = text.substringAfter("===WAKE===", "").substringBefore("===DOZE===")
        val dozeSec = text.substringAfter("===DOZE===", "").substringBefore("===STATS===").trim().ifBlank { "ACTIVE" }
        val statsSec = text.substringAfter("===STATS===", "")

        val wakefulness = Regex("mWakefulness=(\\w+)").find(wakeSec)?.groupValues?.get(1) ?: "Awake"
        val uidMap = buildUidPackageMap(context)
        val active = parseActiveLocks(wakeSec, uidMap)
        val drainers = parseBatteryStatsLocks(statsSec)
        return WakelockReport(
            dozeState = dozeSec,
            wakefulness = wakefulness,
            activeLocks = active,
            topDrainers = drainers,
            hasPrivilegedData = true
        )
    }

    private fun buildUidPackageMap(context: Context): Map<Int, String> {
        val pm = context.packageManager
        val map = HashMap<Int, String>()
        runCatching {
            ApkExtractorManager.listInstalledApps(context).forEach { app ->
                val uid = runCatching { pm.getApplicationInfo(app.packageName, 0).uid }.getOrNull() ?: return@forEach
                map.putIfAbsent(uid, app.packageName)
            }
        }
        return map
    }

    fun restrictPackage(pkg: String): Boolean {
        if (!pkg.contains('.')) return false
        return CommandExecutor.executeBatch(
            listOf(
                arrayOf("am", "force-stop", pkg),
                arrayOf("am", "set-standby-bucket", pkg, "restricted")
            )
        ).isSuccess
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 2. LOCAL LAN DEVICE SCANNER (Your Own Wi-Fi Subnet — Reuses WifiOuiLookup!)
// ═══════════════════════════════════════════════════════════════════════════════

data class LanDevice(
    val ip: String,
    val mac: String,
    val vendor: String,
    val rttMs: Int,
    val hostname: String,
    val isGateway: Boolean,
    val isLocalDevice: Boolean
)

data class LanScanReport(
    val localIp: String,
    val gatewayIp: String,
    val subnetPrefix: String,
    val devices: List<LanDevice>
)

object LanScannerManager {
    private val ipNeighRe = Regex("^(\\d+\\.\\d+\\.\\d+\\.\\d+)\\s+dev\\s+\\S+\\s+lladdr\\s+([0-9a-fA-F:]{17})")
    private val procArpRe = Regex("^(\\d+\\.\\d+\\.\\d+\\.\\d+)\\s+0x\\w+\\s+0x\\w+\\s+([0-9a-fA-F:]{17})")

    fun intToIpv4(ip: Int): String = String.format(
        Locale.US,
        "%d.%d.%d.%d",
        ip and 0xff,
        (ip shr 8) and 0xff,
        (ip shr 16) and 0xff,
        (ip shr 24) and 0xff
    )

    internal fun parseIpNeigh(output: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        for (line in output.lineSequence()) {
            val m = ipNeighRe.find(line.trim()) ?: continue
            val mac = m.groupValues[2].uppercase(Locale.ROOT)
            if (mac != "00:00:00:00:00:00") map[m.groupValues[1]] = mac
        }
        return map
    }

    internal fun parseProcArp(output: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        for (line in output.lineSequence()) {
            val m = procArpRe.find(line.trim()) ?: continue
            val mac = m.groupValues[2].uppercase(Locale.ROOT)
            if (mac != "00:00:00:00:00:00") map[m.groupValues[1]] = mac
        }
        return map
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun scanSubnet(context: Context): LanScanReport {
        val wm = context.applicationContext.getSystemService(WifiManager::class.java)
        val dhcp = runCatching { wm?.dhcpInfo }.getOrNull()
        val localIp = dhcp?.ipAddress?.takeIf { it != 0 }?.let { intToIpv4(it) } ?: ""
        val gatewayIp = dhcp?.gateway?.takeIf { it != 0 }?.let { intToIpv4(it) } ?: ""
        if (localIp.isBlank()) {
            return LanScanReport("", "", "", emptyList())
        }
        val prefix = localIp.substringBeforeLast('.')

        // 1. Parallel bounded ping/reachability probe to wake ARP entries across /24 subnet
        // shortcut: scans /24 hosts only (1..254), upgrade to CIDR mask parsing for enterprise /16 subnets
        val pool = Executors.newFixedThreadPool(24)
        val reachableRtt = HashMap<String, Int>()
        val hostNames = HashMap<String, String>()
        try {
            val tasks = (1..254).map { octet ->
                val ip = "$prefix.$octet"
                Callable {
                    val t0 = System.currentTimeMillis()
                    val addr = InetAddress.getByName(ip)
                    val ok = runCatching { addr.isReachable(180) }.getOrDefault(false)
                    val rtt = (System.currentTimeMillis() - t0).toInt().coerceAtLeast(1)
                    val host = if (ok) runCatching { addr.canonicalHostName.takeIf { it != ip } ?: "" }.getOrDefault("") else ""
                    Triple(ip, if (ok) rtt else -1, host)
                }
            }
            val futures = pool.invokeAll(tasks, 8, TimeUnit.SECONDS)
            for (f in futures) {
                if (!f.isCancelled && f.isDone) {
                    val (ip, rtt, host) = runCatching { f.get() }.getOrNull() ?: continue
                    if (rtt > 0) {
                        reachableRtt[ip] = rtt
                        if (host.isNotBlank()) hostNames[ip] = host
                    }
                }
            }
        } finally {
            pool.shutdownNow()
        }

        // 2. Read ARP / neighbor table (direct /proc/net/arp + ip neigh via shell)
        val macByIp = LinkedHashMap<String, String>()
        runCatching {
            val arpFile = File("/proc/net/arp")
            if (arpFile.canRead()) macByIp.putAll(parseProcArp(arpFile.readText()))
        }
        val ipNeighOut = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            CommandExecutor.execute(arrayOf("ip", "neigh", "show")).output
        } else {
            runCatching {
                ProcessBuilder("ip", "neigh", "show").redirectErrorStream(true).start()
                    .inputStream.bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
        macByIp.putAll(parseIpNeigh(ipNeighOut))

        val allIps = linkedSetOf<String>()
        if (gatewayIp.isNotBlank()) allIps.add(gatewayIp)
        allIps.add(localIp)
        allIps.addAll(macByIp.keys.filter { it.startsWith("$prefix.") })
        allIps.addAll(reachableRtt.keys)

        val devices = allIps.map { ip ->
            val mac = macByIp[ip].orEmpty()
            val vendor = if (mac.isNotBlank()) WifiOuiLookup.lookup(mac) else if (ip == localIp) Build.MANUFACTURER else "Unknown"
            LanDevice(
                ip = ip,
                mac = mac,
                vendor = vendor,
                rttMs = reachableRtt[ip] ?: -1,
                hostname = hostNames[ip].orEmpty(),
                isGateway = ip == gatewayIp,
                isLocalDevice = ip == localIp
            )
        }.sortedWith(
            compareByDescending<LanDevice> { it.isGateway }
                .thenByDescending { it.isLocalDevice }
                .thenBy { it.ip.substringAfterLast('.').toIntOrNull() ?: 999 }
        )

        return LanScanReport(
            localIp = localIp,
            gatewayIp = gatewayIp,
            subnetPrefix = "$prefix.0/24",
            devices = devices
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 3. APPS BACKUP & RESTORE MANAGER (Batch APK + Manifest/Permissions JSON)
// ═══════════════════════════════════════════════════════════════════════════════

data class BackedUpAppRecord(
    val packageName: String,
    val label: String,
    val versionName: String,
    val apkFileName: String?,
    val grantedPermissions: List<String>
)

data class AppBackupManifest(
    val createdAtMs: Long,
    val deviceModel: String,
    val androidVersion: String,
    val apps: List<BackedUpAppRecord>
)

data class BackupBundleInfo(
    val dir: File,
    val name: String,
    val createdAtMs: Long,
    val appCount: Int,
    val totalBytes: Long
)

object AppBackupManager {
    private val backupRoot: File
        get() = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "DroidForge/Backups"
        )

    fun serializeManifest(manifest: AppBackupManifest): String {
        val root = JSONObject().apply {
            put("createdAtMs", manifest.createdAtMs)
            put("deviceModel", manifest.deviceModel)
            put("androidVersion", manifest.androidVersion)
            val arr = JSONArray()
            for (app in manifest.apps) {
                arr.put(JSONObject().apply {
                    put("packageName", app.packageName)
                    put("label", app.label)
                    put("versionName", app.versionName)
                    put("apkFileName", app.apkFileName ?: "")
                    val perms = JSONArray()
                    app.grantedPermissions.forEach { perms.put(it) }
                    put("grantedPermissions", perms)
                })
            }
            put("apps", arr)
        }
        return root.toString(2)
    }

    fun parseManifest(json: String): AppBackupManifest? = runCatching {
        val obj = JSONObject(json)
        val arr = obj.optJSONArray("apps") ?: JSONArray()
        val apps = (0 until arr.length()).map { i ->
            val a = arr.getJSONObject(i)
            val pArr = a.optJSONArray("grantedPermissions") ?: JSONArray()
            val perms = (0 until pArr.length()).mapNotNull { j -> pArr.optString(j).takeIf { it.isNotBlank() } }
            BackedUpAppRecord(
                packageName = a.getString("packageName"),
                label = a.optString("label", a.getString("packageName")),
                versionName = a.optString("versionName"),
                apkFileName = a.optString("apkFileName").takeIf { it.isNotBlank() },
                grantedPermissions = perms
            )
        }
        AppBackupManifest(
            createdAtMs = obj.optLong("createdAtMs", 0L),
            deviceModel = obj.optString("deviceModel"),
            androidVersion = obj.optString("androidVersion"),
            apps = apps
        )
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun readGrantedRuntimePermissions(pm: PackageManager, pkg: String): List<String> {
        val info = runCatching { pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS) }.getOrNull() ?: return emptyList()
        val req = info.requestedPermissions ?: return emptyList()
        val flags = info.requestedPermissionsFlags ?: return emptyList()
        val out = mutableListOf<String>()
        for (i in req.indices) {
            if (i < flags.size && (flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0) {
                val p = req[i]
                if (p.startsWith("android.permission.")) out.add(p)
            }
        }
        return out
    }

    fun createBackup(
        context: Context,
        apps: List<InstalledAppSummary>,
        includeApks: Boolean = true,
        onProgress: (done: Int, total: Int, currentLabel: String) -> Unit = { _, _, _ -> }
    ): BackupBundleInfo? {
        if (apps.isEmpty()) return null
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val dir = File(backupRoot, "Backup_$stamp")
        if (!dir.exists() && !dir.mkdirs()) return null

        val pm = context.packageManager
        val records = mutableListOf<BackedUpAppRecord>()
        var totalBytes = 0L

        apps.forEachIndexed { idx, app ->
            onProgress(idx + 1, apps.size, app.label)
            var apkName: String? = null
            if (includeApks && app.apkFiles.isNotEmpty()) {
                val safe = "${app.packageName}_${app.versionName.ifBlank { "1" }}".replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val dest = File(dir, "$safe.apk")
                val copied = runCatching {
                    app.apkFiles.first().copyTo(dest, overwrite = true)
                    true
                }.getOrDefault(false)
                if (copied) {
                    apkName = dest.name
                    totalBytes += dest.length()
                }
            }
            records.add(
                BackedUpAppRecord(
                    packageName = app.packageName,
                    label = app.label,
                    versionName = app.versionName,
                    apkFileName = apkName,
                    grantedPermissions = readGrantedRuntimePermissions(pm, app.packageName)
                )
            )
        }

        val manifest = AppBackupManifest(
            createdAtMs = System.currentTimeMillis(),
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE}",
            apps = records
        )
        val mf = File(dir, "manifest.json")
        mf.writeText(serializeManifest(manifest))
        totalBytes += mf.length()

        return BackupBundleInfo(dir = dir, name = dir.name, createdAtMs = manifest.createdAtMs, appCount = records.size, totalBytes = totalBytes)
    }

    fun listBackups(): List<BackupBundleInfo> {
        val root = backupRoot
        if (!root.exists()) return emptyList()
        return root.listFiles { f -> f.isDirectory && File(f, "manifest.json").exists() }
            .orEmpty()
            .mapNotNull { dir ->
                val manifest = runCatching { parseManifest(File(dir, "manifest.json").readText()) }.getOrNull() ?: return@mapNotNull null
                val bytes = dir.listFiles().orEmpty().sumOf { it.length() }
                BackupBundleInfo(dir, dir.name, manifest.createdAtMs, manifest.apps.size, bytes)
            }
            .sortedByDescending { it.createdAtMs }
    }

    fun loadManifest(bundle: BackupBundleInfo): AppBackupManifest? =
        runCatching { parseManifest(File(bundle.dir, "manifest.json").readText()) }.getOrNull()

    fun restoreApp(bundle: BackupBundleInfo, record: BackedUpAppRecord): Pair<Boolean, String> {
        val apkName = record.apkFileName ?: return false to "No APK archived (metadata only)"
        val apkFile = File(bundle.dir, apkName)
        if (!apkFile.exists()) return false to "APK file missing: $apkName"
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            return false to "Requires Shizuku or Root for silent restore"
        }
        val res = CommandExecutor.execute(arrayOf("sh", "-c", "pm install -r -g '${apkFile.absolutePath.replace("'", "'\\''")}'"))
        val ok = res.isSuccess && res.output.contains("Success", ignoreCase = true)
        if (ok && record.grantedPermissions.isNotEmpty()) {
            val cmds = record.grantedPermissions.take(25).map { p -> arrayOf("pm", "grant", record.packageName, p) }
            CommandExecutor.executeBatch(cmds)
        }
        return ok to res.output.trim().ifBlank { if (ok) "Installed" else "Failed" }
    }
}
