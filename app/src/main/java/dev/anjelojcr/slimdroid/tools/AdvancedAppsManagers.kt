package dev.anjelojcr.slimdroid.tools

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.Settings
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import dev.anjelojcr.slimdroid.core.PackageArchiveHelper
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

enum class StandbyBucket(
    val cliName: String,
    val code: Int,
    val labelEn: String,
    val labelEs: String,
    val descEn: String,
    val descEs: String
) {
    EXEMPTED("exempted", 5, "Exempted", "Exento", "Never restricted by Android", "Nunca restringida por Android"),
    ACTIVE("active", 10, "Active", "Activa", "Currently in use; zero restrictions", "En uso frecuente; sin restricciones"),
    WORKING_SET("working_set", 20, "Working Set", "Uso diario", "Used regularly; mild job deferral", "Uso regular; restricciones ligeras"),
    FREQUENT("frequent", 30, "Frequent", "Frecuente", "Used often; throttled background jobs", "Uso ocasional; tareas limitadas"),
    RARE("rare", 40, "Rare", "Poco usada", "Strict background & alarm limits", "Límites estrictos en segundo plano"),
    RESTRICTED("restricted", 45, "Restricted", "Restringida", "Maximum battery restriction", "Máxima restricción de batería"),
    NEVER("never", 50, "Never", "Nunca usada", "Installed but never launched", "Instalada pero nunca abierta");

    fun displayLabel(es: Boolean): String = if (es) labelEs else labelEn
    fun displayDesc(es: Boolean): String = if (es) descEs else descEn

    companion object {
        fun fromRaw(raw: String): StandbyBucket? {
            val clean = raw.trim().lowercase(Locale.ROOT)
            val num = clean.toIntOrNull()
            if (num != null) {
                return entries.minByOrNull { kotlin.math.abs(it.code - num) }
            }
            return entries.firstOrNull {
                it.cliName == clean || it.name.equals(clean, ignoreCase = true)
            }
        }
    }
}

object AppStandbyBucketsManager {
    fun parseBucketsOutput(output: String): Map<String, StandbyBucket> {
        val map = LinkedHashMap<String, StandbyBucket>()
        output.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val idx = trimmed.indexOf(':')
            if (idx > 0 && idx < trimmed.lastIndex) {
                val pkg = trimmed.substring(0, idx).trim()
                val rawBucket = trimmed.substring(idx + 1).trim()
                val bucket = StandbyBucket.fromRaw(rawBucket)
                if (pkg.contains('.') && bucket != null) {
                    map[pkg] = bucket
                }
            }
        }
        return map
    }

    fun readAllBuckets(): Map<String, StandbyBucket> {
        val res = CommandExecutor.execute(arrayOf("am", "get-standby-bucket"))
        if (!res.isSuccess) return emptyMap()
        return parseBucketsOutput(res.output)
    }

    fun getBucket(packageName: String): StandbyBucket? {
        val res = CommandExecutor.execute(arrayOf("am", "get-standby-bucket", packageName))
        if (!res.isSuccess) return null
        return StandbyBucket.fromRaw(res.output.lineSequence().firstOrNull().orEmpty())
    }

    fun setBucket(packageName: String, bucket: StandbyBucket): Boolean {
        return CommandExecutor.execute(
            arrayOf("am", "set-standby-bucket", packageName, bucket.cliName)
        ).isSuccess
    }
}

data class AppUsageRow(
    val packageName: String,
    val label: String,
    val totalForegroundMs: Long,
    val lastTimeUsedMs: Long
)

data class RecentActivityEvent(
    val packageName: String,
    val className: String,
    val timestampMs: Long
)

object ActivityHistoryManager {
    @Suppress("DEPRECATION")
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        return runCatching {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        }.getOrDefault(false)
    }

    fun grantUsageAccessViaShell(context: Context): Boolean {
        return CommandExecutor.execute(
            arrayOf("cmd", "appops", "set", context.packageName, "GET_USAGE_STATS", "allow")
        ).isSuccess
    }

    fun readUsage(context: Context, daysBack: Int = 1): List<AppUsageRow> {
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        val end = System.currentTimeMillis()
        val start = end - daysBack.coerceAtLeast(1) * 24L * 60L * 60L * 1000L
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, start, end)
        }.getOrDefault(emptyList())

        val pm = context.packageManager
        val aggregated = LinkedHashMap<String, Pair<Long, Long>>()
        stats.forEach { s ->
            if (s.totalTimeInForeground <= 0L) return@forEach
            val prev = aggregated[s.packageName]
            val total = (prev?.first ?: 0L) + s.totalTimeInForeground
            val last = maxOf(prev?.second ?: 0L, s.lastTimeUsed)
            aggregated[s.packageName] = total to last
        }

        return aggregated.entries.map { (pkg, pair) ->
            val label = runCatching {
                val ai = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(ai).toString()
            }.getOrDefault(pkg)
            AppUsageRow(pkg, label, pair.first, pair.second)
        }.sortedByDescending { it.totalForegroundMs }
    }

    fun readRecentActivityEvents(context: Context, hoursBack: Int = 12): List<RecentActivityEvent> {
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        val end = System.currentTimeMillis()
        val start = end - hoursBack.coerceAtLeast(1) * 60L * 60L * 1000L
        val events = runCatching { usm.queryEvents(start, end) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<RecentActivityEvent>()
        val ev = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(ev)
            @Suppress("DEPRECATION")
            val isResumed = ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                ev.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            if (isResumed && !ev.packageName.isNullOrBlank()) {
                out.add(
                    RecentActivityEvent(
                        packageName = ev.packageName,
                        className = ev.className.orEmpty(),
                        timestampMs = ev.timeStamp
                    )
                )
            }
        }
        return out.sortedByDescending { it.timestampMs }.take(80)
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0L -> "${hours}h ${mins}m"
            mins > 0L -> "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    }
}

data class DataLimitState(
    val globalDataSaver: Boolean,
    val blacklistedUids: Set<Int>,
    val whitelistedUids: Set<Int>
)

data class AppUidEntry(
    val packageName: String,
    val label: String,
    val uid: Int,
    val isSystemApp: Boolean
)

object DataLimitsManager {
    fun parseUidList(output: String): Set<Int> {
        val afterColon = output.substringAfter(':', output)
        return Regex("\\b\\d+\\b")
            .findAll(afterColon)
            .mapNotNull { it.value.toIntOrNull() }
            .toSet()
    }

    fun readState(): DataLimitState {
        val saverRes = CommandExecutor.execute(arrayOf("cmd", "netpolicy", "get", "restrict-background"))
        val globalSaver = saverRes.output.contains("enabled", ignoreCase = true) ||
            saverRes.output.contains("true", ignoreCase = true)
        val blackRes = CommandExecutor.execute(arrayOf("cmd", "netpolicy", "list", "restrict-background-blacklist"))
        val whiteRes = CommandExecutor.execute(arrayOf("cmd", "netpolicy", "list", "restrict-background-whitelist"))
        return DataLimitState(
            globalDataSaver = globalSaver,
            blacklistedUids = if (blackRes.isSuccess) parseUidList(blackRes.output) else emptySet(),
            whitelistedUids = if (whiteRes.isSuccess) parseUidList(whiteRes.output) else emptySet()
        )
    }

    fun setGlobalDataSaver(enabled: Boolean): Boolean {
        return CommandExecutor.execute(
            arrayOf("cmd", "netpolicy", "set", "restrict-background", if (enabled) "true" else "false")
        ).isSuccess
    }

    fun setBackgroundRestricted(uid: Int, restricted: Boolean): Boolean {
        val verb = if (restricted) "add" else "remove"
        return CommandExecutor.execute(
            arrayOf("cmd", "netpolicy", verb, "restrict-background-blacklist", uid.toString())
        ).isSuccess
    }

    fun setBackgroundWhitelisted(uid: Int, whitelisted: Boolean): Boolean {
        val verb = if (whitelisted) "add" else "remove"
        return CommandExecutor.execute(
            arrayOf("cmd", "netpolicy", verb, "restrict-background-whitelist", uid.toString())
        ).isSuccess
    }

    @Suppress("DEPRECATION")
    fun listAppUids(context: Context): List<AppUidEntry> {
        val pm = context.packageManager
        val pkgs = runCatching { pm.getInstalledPackages(0) }.getOrDefault(emptyList())
        return pkgs.mapNotNull { pkg ->
            val app = pkg.applicationInfo ?: return@mapNotNull null
            val label = runCatching { pm.getApplicationLabel(app).toString() }.getOrDefault(pkg.packageName)
            val isSys = (app.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
            AppUidEntry(pkg.packageName, label, app.uid, isSys)
        }.sortedBy { it.label.lowercase(Locale.ROOT) }
    }
}

data class AppOpEntry(
    val opName: String,
    val mode: String,
    val detail: String
)

object AppOpsToolManager {
    val opModes = listOf("allow", "ignore", "deny", "foreground", "default")

    val curatedOps = listOf(
        "RUN_IN_BACKGROUND",
        "RUN_ANY_IN_BACKGROUND",
        "WAKE_LOCK",
        "COARSE_LOCATION",
        "FINE_LOCATION",
        "CAMERA",
        "RECORD_AUDIO",
        "READ_CLIPBOARD",
        "WRITE_CLIPBOARD",
        "POST_NOTIFICATION",
        "SYSTEM_ALERT_WINDOW",
        "START_FOREGROUND",
        "READ_CONTACTS",
        "READ_CALL_LOG",
        "READ_SMS",
        "READ_EXTERNAL_STORAGE",
        "WRITE_EXTERNAL_STORAGE",
        "AUTO_REVOKE_PERMISSIONS_IF_UNUSED"
    )

    fun parseAppOpsOutput(output: String): List<AppOpEntry> {
        val list = mutableListOf<AppOpEntry>()
        output.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("Uid mode:", ignoreCase = true)) return@forEach
            val colon = trimmed.indexOf(':')
            if (colon <= 0) return@forEach
            val op = trimmed.substring(0, colon).trim()
            if (op.contains(' ')) return@forEach
            val rest = trimmed.substring(colon + 1).trim()
            val mode = rest.substringBefore(';').substringBefore(' ').trim().lowercase(Locale.ROOT)
            val detail = rest.substringAfter(';', "").trim()
            if (op.isNotEmpty() && mode.isNotEmpty()) {
                list.add(AppOpEntry(op, mode, detail))
            }
        }
        return list
    }

    fun getOps(packageName: String): List<AppOpEntry> {
        val res = CommandExecutor.execute(arrayOf("cmd", "appops", "get", packageName))
        if (!res.isSuccess) return emptyList()
        return parseAppOpsOutput(res.output)
    }

    fun setOp(packageName: String, opName: String, mode: String): Boolean {
        return CommandExecutor.execute(
            arrayOf("cmd", "appops", "set", packageName, opName, mode)
        ).isSuccess
    }

    fun resetOps(packageName: String): Boolean {
        return CommandExecutor.execute(arrayOf("cmd", "appops", "reset", packageName)).isSuccess
    }
}

object ApkIconChangerManager {
    val backgroundPresets = listOf(
        0xFF0EA5E9.toInt(),
        0xFF6366F1.toInt(),
        0xFF10B981.toInt(),
        0xFFF59E0B.toInt(),
        0xFFEF4444.toInt(),
        0xFFA855F7.toInt(),
        0xFFEC4899.toInt(),
        0xFF1E293B.toInt(),
        0xFFFFFFFF.toInt()
    )

    fun composeAdaptiveBitmap(foreground: Bitmap, bgColor: Int, sizePx: Int = 256, paddingFraction: Float = 0.14f): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        canvas.drawRoundRect(rect, sizePx * 0.24f, sizePx * 0.24f, paint)

        val pad = (sizePx * paddingFraction).toInt()
        val innerSize = (sizePx - pad * 2).coerceAtLeast(16)
        val scaled = Bitmap.createScaledBitmap(foreground, innerSize, innerSize, true)
        canvas.drawBitmap(scaled, pad.toFloat(), pad.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    fun pinCustomShortcut(
        context: Context,
        packageName: String,
        customLabel: String,
        iconBitmap: Bitmap
    ): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.action = Intent.ACTION_MAIN
        val shortcut = ShortcutInfoCompat.Builder(context, "custom_icon_${packageName}_${System.currentTimeMillis()}")
            .setShortLabel(customLabel.ifBlank { packageName })
            .setIcon(IconCompat.createWithBitmap(iconBitmap))
            .setIntent(launchIntent)
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    fun exportIconPatchedApk(
        sourceApk: File,
        packageName: String,
        iconBitmap: Bitmap
    ): String? {
        if (!sourceApk.exists()) return null
        val outDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "${PackageArchiveHelper.EXPORT_DIR}/IconChanger"
        )
        if (!outDir.exists()) outDir.mkdirs()

        val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val outFile = File(outDir, "${safePkg}_custom_icon.apk")

        val pngBytesCache = HashMap<Int, ByteArray>()
        fun pngForSize(px: Int): ByteArray = pngBytesCache.getOrPut(px) {
            val scaled = Bitmap.createScaledBitmap(iconBitmap, px, px, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }

        return runCatching {
            ZipFile(sourceApk).use { zf ->
                ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zos ->
                    val entries = zf.entries()
                    while (entries.hasMoreElements()) {
                        val entry = entries.nextElement()
                        val name = entry.name
                        // Strip old JAR signatures so the patched archive is cleanly unsigned
                        if (name.startsWith("META-INF/") && (name.endsWith(".SF") || name.endsWith(".RSA") || name.endsWith(".DSA") || name.endsWith(".EC") || name == "META-INF/MANIFEST.MF")) {
                            continue
                        }
                        val isLauncherPng = name.endsWith(".png", ignoreCase = true) &&
                            (name.contains("ic_launcher", ignoreCase = true) || name.contains("app_icon", ignoreCase = true)) &&
                            (name.startsWith("res/mipmap") || name.startsWith("res/drawable"))

                        val newEntry = ZipEntry(name)
                        zos.putNextEntry(newEntry)
                        if (isLauncherPng) {
                            val px = when {
                                name.contains("xxxhdpi") -> 192
                                name.contains("xxhdpi") -> 144
                                name.contains("xhdpi") -> 96
                                name.contains("hdpi") -> 72
                                else -> 48
                            }
                            zos.write(pngForSize(px))
                        } else {
                            zf.getInputStream(entry).use { it.copyTo(zos) }
                        }
                        zos.closeEntry()
                    }
                }
            }
            outFile.absolutePath
        }.getOrNull()
    }
}
