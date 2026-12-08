package dev.anjelojcr.slimdroid.tools

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaScannerConnection
import android.os.BatteryManager
import android.os.Environment
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.util.Locale

enum class SystemMeterMetric(
    val key: String,
    val defaultEnabled: Boolean,
    val labelEs: String,
    val labelEn: String,
    val descEs: String,
    val descEn: String
) {
    FPS("fps", true, "FPS", "FPS", "Cuadros por segundo en tiempo real", "Real-time frames per second"),
    CPU_FREQ("cpu_freq", true, "Frecuencia de CPU", "CPU Frequency", "Frecuencia máxima actual de los núcleos CPU", "Live peak CPU core frequency (MHz)"),
    CPU_TEMP("cpu_temp", true, "Temperatura de CPU", "CPU Temperature", "Temperatura del sensor térmico del procesador", "Processor thermal zone temperature (°C)"),
    GPU_FREQ("gpu_freq", false, "Frecuencia de GPU", "GPU Frequency", "Reloj actual del procesador gráfico (Adreno/Mali)", "Current GPU clock speed (MHz)"),
    RAM("ram", true, "Uso de RAM", "RAM Usage", "Memoria RAM usada y total del dispositivo", "Used and total system RAM"),
    BATTERY_LEVEL("battery_level", true, "Nivel de batería", "Battery Level", "Porcentaje de carga actual", "Current battery charge percentage"),
    BATTERY_TEMP("battery_temp", false, "Temperatura de batería", "Battery Temperature", "Temperatura del sensor de batería (°C)", "Battery sensor temperature (°C)"),
    BATTERY_CURRENT("battery_current", false, "Corriente de batería", "Battery Current", "Consumo o flujo de carga en miliamperios (mA)", "Live charge/discharge current (mA)");

    fun displayLabel(es: Boolean): String = if (es) labelEs else labelEn
    fun displayDesc(es: Boolean): String = if (es) descEs else descEn
}

object SystemMeterPrefs {
    private const val PREFS_NAME = "system_meter_prefs"
    private const val KEY_PREFIX = "metric_"
    private const val KEY_POS_X = "overlay_pos_x"
    private const val KEY_POS_Y = "overlay_pos_y"
    private const val KEY_OPACITY = "overlay_opacity"
    private const val KEY_TEXT_SIZE = "overlay_text_size"
    private const val KEY_TOUCH_THROUGH = "overlay_touch_through"

    val versionFlow = MutableStateFlow(0)

    fun isEnabled(context: Context, metric: SystemMeterMetric): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_PREFIX + metric.key, metric.defaultEnabled)
    }

    fun setEnabled(context: Context, metric: SystemMeterMetric, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PREFIX + metric.key, enabled)
            .apply()
        versionFlow.value = versionFlow.value + 1
    }

    fun getEnabledMetrics(context: Context): List<SystemMeterMetric> =
        SystemMeterMetric.entries.filter { isEnabled(context, it) }

    fun getPosX(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_POS_X, 24)

    fun getPosY(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_POS_Y, 96)

    fun savePosition(context: Context, x: Int, y: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_POS_X, x)
            .putInt(KEY_POS_Y, y)
            .apply()
    }

    fun resetPosition(context: Context) = savePosition(context, 24, 96)

    fun getOpacity(context: Context): Float =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getFloat(KEY_OPACITY, 0.84f)
            .coerceIn(0.35f, 1.0f)

    fun setOpacity(context: Context, opacity: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_OPACITY, opacity.coerceIn(0.35f, 1.0f))
            .apply()
        versionFlow.value = versionFlow.value + 1
    }

    fun getTextSizeSp(context: Context): Float =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getFloat(KEY_TEXT_SIZE, 11f)
            .coerceIn(9f, 16f)

    fun setTextSizeSp(context: Context, sp: Float) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_TEXT_SIZE, sp.coerceIn(9f, 16f))
            .apply()
        versionFlow.value = versionFlow.value + 1
    }

    fun isTouchThrough(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TOUCH_THROUGH, false)

    fun setTouchThrough(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TOUCH_THROUGH, enabled)
            .apply()
        versionFlow.value = versionFlow.value + 1
    }
}

data class FullMeterSnapshot(
    val fps: Int,
    val cpuFreqMhz: Int?,
    val cpuTempC: Float?,
    val gpuFreqMhz: Int?,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val ramAvailMb: Long,
    val batteryLevelPct: Int,
    val batteryTempC: Float,
    val batteryCurrentMa: Float
)

object SystemMeterReader {
    private val gpuPaths = listOf(
        "/sys/class/kgsl/kgsl-3d0/gpuclk",
        "/sys/class/kgsl/kgsl-3d0/devfreq/cur_freq",
        "/sys/kernel/gpu/gpu_clock",
        "/sys/devices/platform/gpusysfs/gpu_clock",
        "/sys/devices/platform/mali.0/clock",
        "/sys/class/misc/mali0/device/devfreq/cur_freq"
    )

    private val cpuThermalKeywords = listOf("cpu", "soc", "tsens", "ap", "mtktscpu", "big", "little", "cluster")

    @Volatile
    private var cachedCpuTempPath: String? = null

    @Volatile
    private var cachedGpuPath: String? = null

    internal fun normalizeFreqToMhz(raw: Long): Int {
        if (raw <= 0L) return 0
        return when {
            raw >= 10_000_000L -> (raw / 1_000_000L).toInt() // Hz -> MHz
            raw >= 10_000L -> (raw / 1_000L).toInt()         // kHz -> MHz
            else -> raw.toInt()                              // already MHz
        }
    }

    internal fun normalizeTempCelsius(raw: Float): Float? {
        val c = when {
            raw > 1000f -> raw / 1000f
            raw > 150f -> raw / 10f
            else -> raw
        }
        return if (c in 5f..125f) c else null
    }

    private fun readSysfsText(path: String): String? {
        val direct = runCatching {
            val f = File(path)
            if (f.canRead()) f.readText().trim().takeIf { it.isNotEmpty() } else null
        }.getOrNull()
        if (direct != null) return direct
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val res = CommandExecutor.execute(arrayOf("cat", path))
            if (res.isSuccess) return res.output.trim().takeIf { it.isNotEmpty() }
        }
        return null
    }

    fun readCpuPeakFreqMhz(): Int? {
        var maxMhz = 0
        val policyDir = File("/sys/devices/system/cpu/cpufreq")
        val policies = runCatching {
            policyDir.listFiles { f -> f.isDirectory && f.name.startsWith("policy") }
        }.getOrNull()

        if (!policies.isNullOrEmpty()) {
            policies.forEach { p ->
                val raw = readSysfsText(File(p, "scaling_cur_freq").absolutePath)?.toLongOrNull()
                if (raw != null) {
                    val mhz = normalizeFreqToMhz(raw)
                    if (mhz > maxMhz) maxMhz = mhz
                }
            }
        }
        if (maxMhz > 0) return maxMhz

        val cores = Runtime.getRuntime().availableProcessors()
        for (i in 0 until cores) {
            val raw = readSysfsText("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")?.toLongOrNull()
            if (raw != null) {
                val mhz = normalizeFreqToMhz(raw)
                if (mhz > maxMhz) maxMhz = mhz
            }
        }
        return maxMhz.takeIf { it > 0 }
    }

    fun readCpuTempC(): Float? {
        cachedCpuTempPath?.let { p ->
            readSysfsText(p)?.toFloatOrNull()?.let { raw ->
                normalizeTempCelsius(raw)?.let { return it }
            }
        }
        val thermalDir = File("/sys/class/thermal")
        val zones = runCatching {
            thermalDir.listFiles { f -> f.isDirectory && f.name.startsWith("thermal_zone") }
        }.getOrNull().orEmpty()

        var fallbackTemp: Float? = null
        for (z in zones.take(30)) {
            val type = runCatching { File(z, "type").readText().trim().lowercase(Locale.ROOT) }.getOrNull().orEmpty()
            val tempFile = File(z, "temp").absolutePath
            val raw = readSysfsText(tempFile)?.toFloatOrNull() ?: continue
            val c = normalizeTempCelsius(raw) ?: continue
            if (cpuThermalKeywords.any { type.contains(it) }) {
                cachedCpuTempPath = tempFile
                return c
            }
            if (fallbackTemp == null || c > fallbackTemp) fallbackTemp = c
        }
        return fallbackTemp
    }

    fun readGpuFreqMhz(): Int? {
        cachedGpuPath?.let { p ->
            readSysfsText(p)?.toLongOrNull()?.let { raw ->
                val mhz = normalizeFreqToMhz(raw)
                if (mhz > 0) return mhz
            }
        }
        for (path in gpuPaths) {
            val raw = readSysfsText(path)?.toLongOrNull() ?: continue
            val mhz = normalizeFreqToMhz(raw)
            if (mhz > 0) {
                cachedGpuPath = path
                return mhz
            }
        }
        val devfreq = File("/sys/class/devfreq")
        val dirs = runCatching { devfreq.listFiles() }.getOrNull().orEmpty()
        for (d in dirs) {
            val n = d.name.lowercase(Locale.ROOT)
            if (n.contains("gpu") || n.contains("kgsl") || n.contains("mali")) {
                val p = File(d, "cur_freq").absolutePath
                val raw = readSysfsText(p)?.toLongOrNull() ?: continue
                val mhz = normalizeFreqToMhz(raw)
                if (mhz > 0) {
                    cachedGpuPath = p
                    return mhz
                }
            }
        }
        return null
    }

    fun readAll(context: Context, currentFps: Int = RefreshRateManager.getActiveRate(context).toInt()): FullMeterSnapshot {
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)

        val batIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = (batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)
        val pct = if (level >= 0) (level * 100) / scale else 0
        val batTempC = (batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f

        val bm = context.getSystemService(BatteryManager::class.java)
        val rawCurrent = runCatching { bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0 }.getOrDefault(0)
        val currentMa = if (kotlin.math.abs(rawCurrent) > 10_000) rawCurrent / 1000f else rawCurrent.toFloat()

        return FullMeterSnapshot(
            fps = currentFps,
            cpuFreqMhz = readCpuPeakFreqMhz(),
            cpuTempC = readCpuTempC(),
            gpuFreqMhz = readGpuFreqMhz(),
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            ramAvailMb = availMb,
            batteryLevelPct = pct,
            batteryTempC = batTempC,
            batteryCurrentMa = currentMa
        )
    }

    fun formatMetricValue(metric: SystemMeterMetric, snap: FullMeterSnapshot): String {
        return when (metric) {
            SystemMeterMetric.FPS -> "${snap.fps} FPS"
            SystemMeterMetric.CPU_FREQ -> snap.cpuFreqMhz?.let { "$it MHz" } ?: "--"
            SystemMeterMetric.CPU_TEMP -> snap.cpuTempC?.let { String.format(Locale.US, "%.1f °C", it) } ?: "--"
            SystemMeterMetric.GPU_FREQ -> snap.gpuFreqMhz?.let { "$it MHz" } ?: "--"
            SystemMeterMetric.RAM -> {
                val pct = if (snap.ramTotalMb > 0) ((snap.ramUsedMb * 100) / snap.ramTotalMb).toInt() else 0
                "${snap.ramUsedMb}/${snap.ramTotalMb} MB ($pct%)"
            }
            SystemMeterMetric.BATTERY_LEVEL -> "${snap.batteryLevelPct}%"
            SystemMeterMetric.BATTERY_TEMP -> String.format(Locale.US, "%.1f °C", snap.batteryTempC)
            SystemMeterMetric.BATTERY_CURRENT -> String.format(Locale.US, "%.0f mA", snap.batteryCurrentMa)
        }
    }

    fun formatOverlayTag(metric: SystemMeterMetric, snap: FullMeterSnapshot): String {
        return when (metric) {
            SystemMeterMetric.FPS -> "FPS ${snap.fps}"
            SystemMeterMetric.CPU_FREQ -> "CPU ${snap.cpuFreqMhz?.let { "${it}MHz" } ?: "--"}"
            SystemMeterMetric.CPU_TEMP -> "CPU ${snap.cpuTempC?.let { String.format(Locale.US, "%.0f°C", it) } ?: "--"}"
            SystemMeterMetric.GPU_FREQ -> "GPU ${snap.gpuFreqMhz?.let { "${it}MHz" } ?: "--"}"
            SystemMeterMetric.RAM -> "RAM ${snap.ramUsedMb}/${snap.ramTotalMb}M"
            SystemMeterMetric.BATTERY_LEVEL -> "BAT ${snap.batteryLevelPct}%"
            SystemMeterMetric.BATTERY_TEMP -> "BAT ${String.format(Locale.US, "%.1f°C", snap.batteryTempC)}"
            SystemMeterMetric.BATTERY_CURRENT -> "${String.format(Locale.US, "%.0f", snap.batteryCurrentMa)}mA"
        }
    }
}

data class QuickCleanResult(
    val cachesCleared: Boolean,
    val closedAppsCount: Int,
    val mediaRefreshed: Boolean,
    val ramFreedMb: Long
)

object MaintenanceManager {
    private const val PREFS_NAME = "maintenance_prefs"
    private const val KEY_REFRESH_MEDIA = "refresh_media_library"

    fun isRefreshMediaEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_REFRESH_MEDIA, false)

    fun setRefreshMediaEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_REFRESH_MEDIA, enabled).apply()
    }

    fun refreshMediaLibrary(context: Context): Boolean {
        val dirs = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
        ).filter { it.exists() }.map { it.absolutePath }.toTypedArray()

        if (dirs.isNotEmpty()) {
            runCatching { MediaScannerConnection.scanFile(context.applicationContext, dirs, null, null) }
        }
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            CommandExecutor.execute(
                arrayOf(
                    "am", "broadcast",
                    "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE",
                    "-d", "file:///storage/emulated/0"
                )
            )
        }
        return true
    }

    fun clearAllCaches(): Boolean = DeveloperOptionsManager.clearAllAppCaches()

    fun closeBackgroundApps(context: Context): Int {
        val closed = AutoForceStopManager.closeNonExcludedUserApps(context)
        CommandExecutor.execute(arrayOf("am", "kill-all"))
        return closed
    }

    fun runQuickClean(context: Context, refreshMedia: Boolean = isRefreshMediaEnabled(context)): QuickCleanResult {
        val before = SystemMetricsReader.read(context).availRamMb
        val caches = clearAllCaches()
        val closed = closeBackgroundApps(context)
        val media = if (refreshMedia) refreshMediaLibrary(context) else false
        val after = SystemMetricsReader.read(context).availRamMb
        return QuickCleanResult(
            cachesCleared = caches,
            closedAppsCount = closed,
            mediaRefreshed = media,
            ramFreedMb = (after - before).coerceAtLeast(0L)
        )
    }
}
