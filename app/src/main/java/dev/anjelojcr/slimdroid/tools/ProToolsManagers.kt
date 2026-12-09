package dev.anjelojcr.slimdroid.tools

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.core.graphics.drawable.toBitmap
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.DebloatManager
import dev.anjelojcr.slimdroid.core.DebloatProtection
import dev.anjelojcr.slimdroid.core.DebloatStore
import dev.anjelojcr.slimdroid.service.SlimDroidWidgetProvider
import dev.anjelojcr.slimdroid.service.UnfreezeLaunchActivity
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale

data class DebloatPreset(
    val name: String,
    val removePackages: List<String>,
    val disablePackages: List<String>,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class PresetApplySummary(
    val appliedCount: Int,
    val skippedProtected: Int,
    val totalRequested: Int
)

object DebloatPresetManager {
    fun buildPresetJson(name: String, removePkgs: List<String>, disablePkgs: List<String>): String {
        val obj = JSONObject()
            .put("app", "SlimDroid")
            .put("type", "debloat_preset")
            .put("version", 1)
            .put("name", name.ifBlank { "SlimDroid Debloat Preset" })
            .put("createdAt", System.currentTimeMillis())
            .put("remove", JSONArray(removePkgs.distinct().sorted()))
            .put("disable", JSONArray(disablePkgs.distinct().sorted()))
        return obj.toString(2)
    }

    fun exportCurrentPresetJson(context: Context, presetName: String): String {
        val records = DebloatStore(context).all()
        val removed = records.filter { it.removed }.map { it.packageName }
        val disabled = records.filter { !it.removed }.map { it.packageName }
        return buildPresetJson(presetName, removed, disabled)
    }

    fun parsePreset(rawText: String): DebloatPreset? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("{")) {
            return runCatching {
                val o = JSONObject(trimmed)
                val name = o.optString("name", "Imported Preset").ifBlank { "Imported Preset" }
                val remArr = o.optJSONArray("remove") ?: JSONArray()
                val disArr = o.optJSONArray("disable") ?: JSONArray()
                val remove = List(remArr.length()) { remArr.getString(it).trim() }.filter { it.isNotEmpty() }
                val disable = List(disArr.length()) { disArr.getString(it).trim() }.filter { it.isNotEmpty() }
                if (remove.isEmpty() && disable.isEmpty()) null
                else DebloatPreset(name, remove.distinct(), disable.distinct(), o.optLong("createdAt", System.currentTimeMillis()))
            }.getOrNull()
        }
        // Fallback: plain-text package list (one package per line)
        val pkgRegex = Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+$")
        val pkgs = trimmed.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && pkgRegex.matches(it) }
            .distinct()
            .toList()
        return if (pkgs.isEmpty()) null else DebloatPreset("Imported List", pkgs, emptyList())
    }

    fun applyPreset(context: Context, preset: DebloatPreset): PresetApplySummary {
        val protectedPkgs = DebloatProtection.protectedPackages(context)
        val installedApps = DebloatManager.loadApps(context).associateBy { it.packageName }
        var applied = 0
        var skipped = 0
        val total = preset.removePackages.size + preset.disablePackages.size

        for (pkg in preset.removePackages) {
            if (pkg in protectedPkgs) {
                skipped++
                continue
            }
            val appInfo = installedApps[pkg]
            if (appInfo == null) continue
            if (appInfo.isProtected) {
                skipped++
                continue
            }
            if (DebloatManager.remove(context, appInfo)) applied++
        }

        for (pkg in preset.disablePackages) {
            if (pkg in protectedPkgs) {
                skipped++
                continue
            }
            val appInfo = installedApps[pkg]
            if (appInfo == null) continue
            if (appInfo.isProtected) {
                skipped++
                continue
            }
            if (DebloatManager.disable(context, appInfo)) applied++
        }
        ApkExtractorManager.invalidateCache()
        return PresetApplySummary(applied, skipped, total)
    }
}

data class FreezerAppEntry(
    val packageName: String,
    val label: String,
    val isFrozen: Boolean,
    val isAutoRefreeze: Boolean,
    val isSystemApp: Boolean
)

object AppFreezerManager {
    private const val PREFS_NAME = "app_freezer_prefs"
    private const val KEY_FROZEN_LIST = "frozen_tracked"
    private const val KEY_AUTO_REFREEZE = "auto_refreeze_pkgs"
    private const val KEY_PENDING_REFREEZE = "pending_refreeze_pkgs"

    fun getTrackedFrozen(context: Context): Set<String> = readSet(context, KEY_FROZEN_LIST)
    fun getAutoRefreezeSet(context: Context): Set<String> = readSet(context, KEY_AUTO_REFREEZE)
    fun getPendingRefreeze(context: Context): Set<String> = readSet(context, KEY_PENDING_REFREEZE)

    fun setAutoRefreeze(context: Context, packageName: String, enabled: Boolean) {
        val set = getAutoRefreezeSet(context).toMutableSet()
        if (enabled) set.add(packageName) else set.remove(packageName)
        writeSet(context, KEY_AUTO_REFREEZE, set)
    }

    fun markPendingRefreeze(context: Context, packageName: String) {
        val set = getPendingRefreeze(context).toMutableSet()
        set.add(packageName)
        writeSet(context, KEY_PENDING_REFREEZE, set)
    }

    fun clearPendingRefreeze(context: Context, packageName: String) {
        val set = getPendingRefreeze(context).toMutableSet()
        if (set.remove(packageName)) writeSet(context, KEY_PENDING_REFREEZE, set)
    }

    @Suppress("DEPRECATION")
    fun listApps(context: Context, includeSystem: Boolean = false): List<FreezerAppEntry> {
        val pm = context.packageManager
        val flags = PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_UNINSTALLED_PACKAGES
        val installed = runCatching { pm.getInstalledApplications(flags) }.getOrDefault(emptyList())
        val autoSet = getAutoRefreezeSet(context)
        val disabledShell = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val res = CommandExecutor.execute(arrayOf("pm", "list", "packages", "-d", "--user", "0"))
            if (res.isSuccess) {
                res.output.lineSequence()
                    .map { it.trim() }
                    .filter { it.startsWith("package:") }
                    .map { it.removePrefix("package:").trim() }
                    .toSet()
            } else {
                emptySet()
            }
        } else {
            emptySet()
        }

        return installed.mapNotNull { info ->
            if (info.packageName == context.packageName) return@mapNotNull null
            val isSys = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (!includeSystem && isSys) return@mapNotNull null
            val frozen = !info.enabled || info.packageName in disabledShell
            val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(info.packageName)
            FreezerAppEntry(
                packageName = info.packageName,
                label = label,
                isFrozen = frozen,
                isAutoRefreeze = info.packageName in autoSet,
                isSystemApp = isSys
            )
        }.sortedWith(compareByDescending<FreezerAppEntry> { it.isFrozen }.thenBy { it.label.lowercase(Locale.ROOT) })
    }

    fun freeze(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return false
        val res = CommandExecutor.execute(arrayOf("pm", "disable-user", "--user", "0", packageName))
        val ok = res.isSuccess && !res.output.contains("Failure", ignoreCase = true)
        if (ok) {
            val tracked = getTrackedFrozen(context).toMutableSet()
            tracked.add(packageName)
            writeSet(context, KEY_FROZEN_LIST, tracked)
            clearPendingRefreeze(context, packageName)
            ApkExtractorManager.invalidateCache()
        }
        return ok
    }

    fun unfreeze(context: Context, packageName: String): Boolean {
        val res = CommandExecutor.execute(arrayOf("pm", "enable", "--user", "0", packageName))
        val ok = res.isSuccess && !res.output.contains("Failure", ignoreCase = true)
        if (ok) {
            ApkExtractorManager.invalidateCache()
        }
        return ok
    }

    fun freezeAllTracked(context: Context): Int {
        val targets = (getTrackedFrozen(context) + getAutoRefreezeSet(context)).filter { it != context.packageName }
        if (targets.isEmpty() || !CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return 0
        var count = 0
        targets.chunked(25).forEach { chunk ->
            val res = CommandExecutor.executeBatch(chunk.map { arrayOf("pm", "disable-user", "--user", "0", it) })
            if (res.isSuccess) count += chunk.size
        }
        ApkExtractorManager.invalidateCache()
        return count
    }

    fun unfreezeAndLaunch(context: Context, packageName: String, refreezeOnExit: Boolean = true): Boolean {
        val ok = unfreeze(context, packageName)
        if (!ok && !isAppEnabled(context, packageName)) return false
        if (refreezeOnExit) {
            setAutoRefreeze(context, packageName, true)
            markPendingRefreeze(context, packageName)
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching { context.startActivity(launchIntent); true }.getOrDefault(false)
        }
        val monkey = CommandExecutor.execute(arrayOf("monkey", "-p", packageName, "-c", "android.intent.category.LAUNCHER", "1"))
        return monkey.isSuccess
    }

    private fun isAppEnabled(context: Context, packageName: String): Boolean =
        runCatching { context.packageManager.getApplicationInfo(packageName, 0).enabled }.getOrDefault(false)

    fun pinUnfreezeShortcut(context: Context, packageName: String, label: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return false
        if (!sm.isRequestPinShortcutSupported) return false

        val intent = Intent(context, UnfreezeLaunchActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(UnfreezeLaunchActivity.EXTRA_PACKAGE, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val badgedBmp = runCatching {
            val base = context.packageManager.getApplicationIcon(packageName).toBitmap(192, 192)
            val out = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            c.drawBitmap(base, 0f, 0f, null)
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0284C7") }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            c.drawCircle(156f, 156f, 28f, badgePaint)
            c.drawCircle(156f, 156f, 10f, dotPaint)
            out
        }.getOrNull()

        val builder = ShortcutInfo.Builder(context, "freeze_${packageName}")
            .setShortLabel(label.ifBlank { packageName })
            .setLongLabel(label.ifBlank { packageName })
            .setIntent(intent)
        if (badgedBmp != null) {
            builder.setIcon(Icon.createWithBitmap(badgedBmp))
        }
        return runCatching { sm.requestPinShortcut(builder.build(), null) }.getOrDefault(false)
    }

    private fun readSet(context: Context, key: String): Set<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(key, null) ?: return emptySet()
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

data class LiveProcessInfo(
    val pid: Int,
    val user: String,
    val cpuPercent: Float,
    val rssMb: Float,
    val name: String
) {
    val isAndroidApp: Boolean
        get() = name.contains('.') && !name.startsWith("/") && !name.startsWith("[")
}

object ProcessMonitorManager {
    private val wsRegex = Regex("\\s+")

    internal fun parsePsOutput(raw: String): List<LiveProcessInfo> {
        val out = mutableListOf<LiveProcessInfo>()
        for (line in raw.lineSequence()) {
            val t = line.trim()
            if (t.isEmpty() || t.startsWith("PID", ignoreCase = true)) continue
            val parts = t.split(wsRegex, limit = 5)
            if (parts.size < 5) continue
            val pid = parts[0].toIntOrNull() ?: continue
            val user = parts[1]
            val cpu = parts[2].toFloatOrNull() ?: 0f
            val rssKb = parts[3].toLongOrNull() ?: 0L
            val name = parts[4].trim()
            if (name.isEmpty()) continue
            out.add(LiveProcessInfo(pid, user, cpu, rssKb / 1024f, name))
        }
        return out.sortedWith(compareByDescending<LiveProcessInfo> { it.cpuPercent }.thenByDescending { it.rssMb })
    }

    fun readTopProcesses(limit: Int = 60): List<LiveProcessInfo> {
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val res = CommandExecutor.execute(arrayOf("ps", "-A", "-o", "PID,USER,PCPU,RSS,NAME"))
            val parsed = if (res.isSuccess) parsePsOutput(res.output) else emptyList()
            if (parsed.isNotEmpty()) return parsed.take(limit)

            val alt = CommandExecutor.execute(arrayOf("sh", "-c", "ps -eo pid,user,%cpu,rss,args 2>/dev/null || ps -A -o PID,USER,RSS,NAME"))
            val parsedAlt = if (alt.isSuccess) parsePsOutput(alt.output) else emptyList()
            if (parsedAlt.isNotEmpty()) return parsedAlt.take(limit)
        }
        // Unprivileged /proc fallback (shows readable processes)
        val fallback = mutableListOf<LiveProcessInfo>()
        val procDir = File("/proc")
        val entries = runCatching { procDir.listFiles { f -> f.isDirectory && f.name.all(Char::isDigit) } }.getOrNull().orEmpty()
        for (dir in entries) {
            val pid = dir.name.toIntOrNull() ?: continue
            val cmdline = runCatching {
                File(dir, "cmdline").readText().replace('\u0000', ' ').trim()
            }.getOrNull().orEmpty().ifBlank {
                runCatching { File(dir, "comm").readText().trim() }.getOrNull().orEmpty()
            }
            if (cmdline.isBlank()) continue
            val rssKb = runCatching {
                File(dir, "status").useLines { lines ->
                    lines.firstOrNull { it.startsWith("VmRSS:") }
                        ?.replace(Regex("[^0-9]"), "")
                        ?.toLongOrNull() ?: 0L
                }
            }.getOrDefault(0L)
            fallback.add(LiveProcessInfo(pid, "app", 0f, rssKb / 1024f, cmdline.substringBefore(' ')))
        }
        return fallback.sortedByDescending { it.rssMb }.take(limit)
    }

    fun stopProcess(proc: LiveProcessInfo): Boolean {
        if (proc.isAndroidApp) {
            val pkg = proc.name.substringBefore(':')
            if (DeveloperOptionsManager.forceStopApp(pkg)) return true
        }
        return CommandExecutor.execute(arrayOf("kill", "-9", proc.pid.toString())).isSuccess
    }
}

object ScheduledMaintenancePrefs {
    private const val PREFS_NAME = "scheduled_maintenance_prefs"
    private const val KEY_DAILY_ENABLED = "daily_enabled"
    private const val KEY_HOUR = "daily_hour"
    private const val KEY_MINUTE = "daily_minute"
    private const val KEY_SCREEN_OFF = "clean_on_screen_off"
    private const val KEY_LAST_RUN_MS = "last_run_ms"

    fun isDailyEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_DAILY_ENABLED, false)

    fun setDailyEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_DAILY_ENABLED, enabled).apply()
        ScheduledMaintenanceManager.syncAlarm(context)
    }

    fun getHour(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_HOUR, 3).coerceIn(0, 23)

    fun getMinute(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_MINUTE, 0).coerceIn(0, 59)

    fun setTime(context: Context, hour: Int, minute: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_MINUTE, minute.coerceIn(0, 59))
            .apply()
        if (isDailyEnabled(context)) ScheduledMaintenanceManager.syncAlarm(context)
    }

    fun isCleanOnScreenOff(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_SCREEN_OFF, false)

    fun setCleanOnScreenOff(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_SCREEN_OFF, enabled).apply()
    }

    fun getLastRunMs(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong(KEY_LAST_RUN_MS, 0L)

    fun recordRun(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST_RUN_MS, System.currentTimeMillis()).apply()
    }
}

object ScheduledMaintenanceManager {
    private const val REQ_CODE = 4401

    fun syncAlarm(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ScheduledMaintenanceReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
        if (!ScheduledMaintenancePrefs.isDailyEnabled(context)) return

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, ScheduledMaintenancePrefs.getHour(context))
            set(Calendar.MINUTE, ScheduledMaintenancePrefs.getMinute(context))
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        am.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }
}

class ScheduledMaintenanceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        Thread {
            try {
                MaintenanceManager.runQuickClean(context)
                ScheduledMaintenancePrefs.recordRun(context)
                SlimDroidWidgetProvider.updateAll(context)
            } finally {
                pending.finish()
            }
        }.start()
    }
}

data class AppRamConsumer(
    val packageName: String,
    val label: String,
    val totalPssMb: Float,
    val processCount: Int,
    val isSystemApp: Boolean,
    val isCachedOnly: Boolean
)

data class RamDeepReport(
    val totalRamMb: Long,
    val kernelAndHardwareMb: Long,
    val systemAndPersistentMb: Long,
    val activeAppsMb: Long,
    val cachedReclaimableMb: Long,
    val trulyFreeMb: Long,
    val zramPhysicalMb: Long,
    val zramSwapUsedMb: Long,
    val privilegedSource: Boolean,
    val topConsumers: List<AppRamConsumer>
) {
    val availableTotalMb: Long get() = cachedReclaimableMb + trulyFreeMb
    val usedTotalMb: Long get() = (totalRamMb - availableTotalMb).coerceAtLeast(0L)
}

internal data class RawMeminfoParsed(
    val totalKb: Long,
    val freePureKb: Long,
    val cachedKb: Long,
    val kernelKb: Long,
    val zramPhysKb: Long,
    val zramSwapKb: Long,
    val processPssKb: Map<String, Pair<Long, Int>>,
    val cachedPkgs: Set<String>
)

object RamAnalyzerManager {
    private val procLineRegex = Regex("^\\s*([0-9.,]+)\\s*[kK][bB]?\\s*:\\s*([^\\s(]+)(?:\\s*\\(pid\\s*\\d+[^)]*\\))?.*$")
    private val kbNumberRegex = Regex("([0-9][0-9.,]*)\\s*[kK][bB]?")
    private val knownSubprocessSuffixes = listOf(".persistent", ".unstable", ".remote", ".ucs")

    internal fun normalizeProcessToPackage(procName: String): String {
        var base = procName.trim().substringBefore(':')
        for (suffix in knownSubprocessSuffixes) {
            if (base.endsWith(suffix) && base.count { it == '.' } >= 3) {
                base = base.removeSuffix(suffix)
                break
            }
        }
        return base
    }

    internal fun parseKbToken(token: String): Long {
        val digitsOnly = token.replace(",", "").replace(".", "").trim()
        return digitsOnly.toLongOrNull() ?: 0L
    }

    internal fun parseDumpsysMeminfo(raw: String): RawMeminfoParsed? {
        if (raw.isBlank()) return null
        val pkgTotals = LinkedHashMap<String, Pair<Long, Int>>()
        val cachedCandidates = HashSet<String>()
        val activeCandidates = HashSet<String>()

        var section = ""
        var currentOomBucket = ""
        var totalKb = 0L
        var freePureKb = 0L
        var cachedKb = 0L
        var kernelKb = 0L
        var lostKb = 0L
        var zramPhysKb = 0L
        var zramSwapKb = 0L

        for (line in raw.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            when {
                trimmed.startsWith("Total PSS by process", ignoreCase = true) -> {
                    section = "PROCESS"
                    continue
                }
                trimmed.startsWith("Total PSS by OOM adjustment", ignoreCase = true) -> {
                    section = "OOM"
                    continue
                }
                trimmed.startsWith("Total PSS by category", ignoreCase = true) -> {
                    section = "CATEGORY"
                    continue
                }
                trimmed.startsWith("Total RAM:", ignoreCase = true) -> {
                    section = "SUMMARY"
                    totalKb = kbNumberRegex.find(trimmed)?.groupValues?.get(1)?.let(::parseKbToken) ?: 0L
                    continue
                }
            }

            if (section == "PROCESS") {
                val m = procLineRegex.matchEntire(line) ?: continue
                val kb = parseKbToken(m.groupValues[1])
                val procName = m.groupValues[2].trim()
                if (kb <= 0L || procName.isEmpty()) continue
                val basePkg = normalizeProcessToPackage(procName)
                val prev = pkgTotals[basePkg]
                pkgTotals[basePkg] = if (prev == null) (kb to 1) else ((prev.first + kb) to (prev.second + 1))
            } else if (section == "OOM") {
                if (!line.startsWith(" ") && !line.startsWith("\t")) continue
                val m = procLineRegex.matchEntire(line)
                if (m != null) {
                    val procName = m.groupValues[2].trim()
                    val isBucketHeader = line.indexOf(':') == line.lastIndex ||
                        (!procName.contains('.') && !line.contains("(pid", ignoreCase = true))
                    if (isBucketHeader) {
                        currentOomBucket = procName.lowercase(Locale.ROOT)
                    } else {
                        val basePkg = normalizeProcessToPackage(procName)
                        if (currentOomBucket.contains("cached") || currentOomBucket.contains("previous")) {
                            cachedCandidates.add(basePkg)
                        } else {
                            activeCandidates.add(basePkg)
                        }
                    }
                }
            } else if (section == "SUMMARY" || trimmed.startsWith("Free RAM:") || trimmed.startsWith("Used RAM:") || trimmed.startsWith("Lost RAM:") || trimmed.startsWith("ZRAM:")) {
                when {
                    trimmed.startsWith("Free RAM:", ignoreCase = true) -> {
                        val nums = kbNumberRegex.findAll(trimmed).map { parseKbToken(it.groupValues[1]) }.toList()
                        // Format: Free RAM: TOTAL (cached_pss + cached_kernel + free)
                        if (nums.size >= 4) {
                            cachedKb = nums[1] + nums[2]
                            freePureKb = nums[3]
                        } else if (nums.isNotEmpty()) {
                            freePureKb = nums[0]
                        }
                    }
                    trimmed.startsWith("Used RAM:", ignoreCase = true) -> {
                        val nums = kbNumberRegex.findAll(trimmed).map { parseKbToken(it.groupValues[1]) }.toList()
                        // Format: Used RAM: TOTAL (used_pss + kernel)
                        if (nums.size >= 3) {
                            kernelKb = nums[2]
                        }
                    }
                    trimmed.startsWith("Lost RAM:", ignoreCase = true) -> {
                        lostKb = kbNumberRegex.find(trimmed)?.groupValues?.get(1)?.let(::parseKbToken) ?: 0L
                    }
                    trimmed.startsWith("ZRAM:", ignoreCase = true) -> {
                        val nums = kbNumberRegex.findAll(trimmed).map { parseKbToken(it.groupValues[1]) }.toList()
                        if (nums.size >= 2) {
                            zramPhysKb = nums[0]
                            zramSwapKb = nums[1]
                        }
                    }
                }
            }
        }

        if (totalKb <= 0L && pkgTotals.isEmpty()) return null
        val cachedOnly = cachedCandidates - activeCandidates
        return RawMeminfoParsed(
            totalKb = totalKb,
            freePureKb = freePureKb,
            cachedKb = cachedKb,
            kernelKb = kernelKb + lostKb.coerceAtLeast(0L) + zramPhysKb,
            zramPhysKb = zramPhysKb,
            zramSwapKb = zramSwapKb,
            processPssKb = pkgTotals,
            cachedPkgs = cachedOnly
        )
    }

    @Suppress("DEPRECATION")
    fun analyze(context: Context): RamDeepReport {
        val pm = context.packageManager
        val appMap = runCatching {
            pm.getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS).associateBy { it.packageName }
        }.getOrDefault(emptyMap())

        val sysMetrics = SystemMetricsReader.read(context)
        var parsed: RawMeminfoParsed? = null
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val res = CommandExecutor.execute(arrayOf("dumpsys", "meminfo"))
            if (res.isSuccess) {
                parsed = parseDumpsysMeminfo(res.output)
            }
        }

        if (parsed != null) {
            val totalMb = if (parsed.totalKb > 0) parsed.totalKb / 1024L else sysMetrics.totalRamMb
            val consumers = parsed.processPssKb.entries.mapNotNull { (pkg, pair) ->
                val mb = pair.first / 1024f
                if (mb < 2f) return@mapNotNull null
                val appInfo = appMap[pkg]
                val isAndroidPkg = appInfo != null || (pkg.contains('.') && !pkg.startsWith("/"))
                val isSys = when {
                    appInfo != null -> (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    else -> true
                }
                val label = when {
                    appInfo != null -> runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkg)
                    pkg == "system" -> "Android System Server"
                    pkg == "zygote64" || pkg == "zygote" -> "Android Zygote Runtime"
                    pkg == "surfaceflinger" -> "SurfaceFlinger (Compositor)"
                    isAndroidPkg -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                    else -> "$pkg (Nativo)"
                }
                AppRamConsumer(
                    packageName = pkg,
                    label = label,
                    totalPssMb = mb,
                    processCount = pair.second,
                    isSystemApp = isSys,
                    isCachedOnly = pkg in parsed.cachedPkgs
                )
            }.sortedByDescending { it.totalPssMb }

            val sysPssMb = consumers.filter { it.isSystemApp && !it.isCachedOnly }.sumOf { it.totalPssMb.toDouble() }.toLong()
            val userActiveMb = consumers.filter { !it.isSystemApp && !it.isCachedOnly }.sumOf { it.totalPssMb.toDouble() }.toLong()
            val cachedMb = if (parsed.cachedKb > 0) parsed.cachedKb / 1024L
                else consumers.filter { it.isCachedOnly }.sumOf { it.totalPssMb.toDouble() }.toLong()
            val freeMb = (parsed.freePureKb / 1024L).coerceAtLeast(120L)
            val kernelMb = if (parsed.kernelKb > 0) (parsed.kernelKb / 1024L)
                else (totalMb - sysPssMb - userActiveMb - cachedMb - freeMb).coerceAtLeast(300L)

            return RamDeepReport(
                totalRamMb = totalMb,
                kernelAndHardwareMb = kernelMb,
                systemAndPersistentMb = sysPssMb.coerceAtLeast(250L),
                activeAppsMb = userActiveMb.coerceAtLeast(80L),
                cachedReclaimableMb = cachedMb,
                trulyFreeMb = freeMb,
                zramPhysicalMb = parsed.zramPhysKb / 1024L,
                zramSwapUsedMb = parsed.zramSwapKb / 1024L,
                privilegedSource = true,
                topConsumers = consumers.take(80)
            )
        }

        // Unprivileged fallback using /proc/meminfo + ActivityManager
        val memMap = HashMap<String, Long>()
        runCatching {
            File("/proc/meminfo").forEachLine { line ->
                val parts = line.split(":")
                if (parts.size == 2) {
                    val key = parts[0].trim()
                    val v = parts[1].replace(Regex("[^0-9]"), "").toLongOrNull() ?: 0L
                    memMap[key] = v
                }
            }
        }
        val totalMb = ((memMap["MemTotal"] ?: (sysMetrics.totalRamMb * 1024L)) / 1024L).coerceAtLeast(1024L)
        val freeMb = ((memMap["MemFree"] ?: 256_000L) / 1024L).coerceAtLeast(64L)
        val cachedMb = (((memMap["Cached"] ?: 0L) + (memMap["Buffers"] ?: 0L)) / 1024L).coerceAtLeast(200L)
        val kernelMb = (((memMap["Slab"] ?: 0L) + (memMap["KernelStack"] ?: 0L) + (memMap["PageTables"] ?: 0L)) / 1024L).coerceAtLeast(512L)
        val swapTotal = memMap["SwapTotal"] ?: 0L
        val swapFree = memMap["SwapFree"] ?: 0L
        val swapUsedMb = ((swapTotal - swapFree).coerceAtLeast(0L)) / 1024L

        val remainingUsed = (totalMb - freeMb - cachedMb - kernelMb).coerceAtLeast(400L)
        val sysEst = (remainingUsed * 0.55).toLong()
        val appsEst = (remainingUsed - sysEst).coerceAtLeast(100L)

        val fallbackProcs = ProcessMonitorManager.readTopProcesses(40).map { p ->
            val pkg = p.name.substringBefore(':')
            val info = appMap[pkg]
            AppRamConsumer(
                packageName = pkg,
                label = info?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() } ?: p.name,
                totalPssMb = p.rssMb,
                processCount = 1,
                isSystemApp = info == null || (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                isCachedOnly = false
            )
        }.sortedByDescending { it.totalPssMb }

        return RamDeepReport(
            totalRamMb = totalMb,
            kernelAndHardwareMb = kernelMb,
            systemAndPersistentMb = sysEst,
            activeAppsMb = appsEst,
            cachedReclaimableMb = cachedMb,
            trulyFreeMb = freeMb,
            zramPhysicalMb = swapUsedMb / 3L,
            zramSwapUsedMb = swapUsedMb,
            privilegedSource = false,
            topConsumers = fallbackProcs
        )
    }
}
