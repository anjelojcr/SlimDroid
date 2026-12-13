package dev.anjelojcr.slimdroid.tools

import android.app.ActivityManager
import android.content.ContentResolver
import android.content.Context
import android.provider.Settings
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import java.io.File

enum class CompileFilter(
    val value: String,
    val label: String,
    val description: String,
    val labelEs: String,
    val descriptionEs: String
) {
    SPEED_PROFILE(
        "speed-profile",
        "Speed Profile",
        "Balanced AOT compilation using runtime profiles",
        "Perfil rápido",
        "Compilación AOT equilibrada usando perfiles de uso"
    ),
    SPEED(
        "speed",
        "Speed (Full AOT)",
        "Maximum execution speed, larger storage footprint",
        "Velocidad (AOT completo)",
        "Máxima velocidad de ejecución, ocupa más almacenamiento"
    ),
    EVERYTHING(
        "everything",
        "Everything",
        "Compile all methods aggressively",
        "Todo (Agresivo)",
        "Compila todos los métodos de forma agresiva"
    ),
    QUICKEN(
        "quicken",
        "Quicken",
        "Fast light optimization",
        "Rápido (Ligero)",
        "Optimización rápida y ligera"
    ),
    VERIFY(
        "verify",
        "Verify",
        "Minimal dex verification",
        "Verificar",
        "Verificación DEX mínima"
    ),
    RESET(
        "reset",
        "Reset",
        "Clear compiled artifacts back to default",
        "Restablecer",
        "Limpia los artefactos compilados al estado de fábrica"
    );

    fun displayLabel(es: Boolean): String = if (es) labelEs else label
    fun displayDesc(es: Boolean): String = if (es) descriptionEs else description
}

object DeveloperOptionsManager {
    private const val AM_CONSTANTS_KEY = "activity_manager_constants"
    private const val ANGLE_PKGS_KEY = "angle_gl_driver_selection_pkgs"
    private const val ANGLE_VALUES_KEY = "angle_gl_driver_selection_values"
    private const val CLOCK_SECONDS_KEY = "clock_seconds"
    private const val FANCY_IME_ANIMATIONS_KEY = "fancy_ime_animations"
    private const val FORCE_RTL_PROP = "debug.force_rtl"
    private const val GPU_PROFILE_PROP = "debug.hwui.profile"
    private const val LAYOUT_BOUNDS_PROP = "debug.layout"
    private const val POINTER_LOCATION_KEY = "pointer_location"
    private const val SHOW_TOUCHES_KEY = "show_touches"
    private const val ROTATION_SUGGESTIONS_KEY = "show_rotation_suggestions"
    private const val SAFE_VOLUME_STATE_KEY = "audio_safe_volume_state"
    private const val SAFE_MEDIA_VOL_ENABLED_KEY = "safe_media_volume_enabled"
    private const val UNSAFE_VOLUME_ACTIVE_MS_KEY = "unsafe_volume_music_active_ms"
    private const val SAFE_CSD_NEXT_WARN_KEY = "audio_safe_csd_next_warning"
    private const val PREFS_DEV_STATE = "dev_opts_state"
    private const val KEY_HIGH_VOL_BYPASS = "high_volume_bypass_enabled"
    private const val STAY_AWAKE_KEY = "stay_on_while_plugged_in"
    private const val STRICT_MODE_PROP = "persist.sys.strictmode.visual"
    private const val FORCE_MSAA_PROP = "debug.egl.force_msaa"

    fun isAdbEnabled(context: Context): Boolean =
        SystemSettingsManager.readGlobalInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1

    fun setAdbEnabled(context: Context, enabled: Boolean): Boolean =
        SystemSettingsManager.writeGlobalInt(context, Settings.Global.ADB_ENABLED, if (enabled) 1 else 0)

    fun isAdbWifiEnabled(context: Context): Boolean =
        SystemSettingsManager.readGlobalInt(context.contentResolver, "adb_wifi_enabled", 0) == 1

    fun setAdbWifiEnabled(context: Context, enabled: Boolean): Boolean =
        SystemSettingsManager.writeGlobalInt(context, "adb_wifi_enabled", if (enabled) 1 else 0)

    fun isAlwaysFinishActivities(context: Context): Boolean =
        SystemSettingsManager.readGlobalInt(context.contentResolver, Settings.Global.ALWAYS_FINISH_ACTIVITIES, 0) == 1

    fun setAlwaysFinishActivities(context: Context, enabled: Boolean): Boolean =
        SystemSettingsManager.writeGlobalInt(context, Settings.Global.ALWAYS_FINISH_ACTIVITIES, if (enabled) 1 else 0)

    fun isBackgroundProcessLimited(context: Context): Boolean {
        val raw = SystemSettingsManager.readGlobalString(context.contentResolver, AM_CONSTANTS_KEY).orEmpty()
        return raw.contains("max_cached_processes=1")
    }

    fun setBackgroundProcessLimited(context: Context, limited: Boolean): Boolean {
        val value = if (limited) "max_cached_processes=1" else null
        return SystemSettingsManager.writeGlobalString(context, AM_CONSTANTS_KEY, value)
    }

    fun isShowTouches(context: Context): Boolean =
        SystemSettingsManager.readSystemInt(context.contentResolver, SHOW_TOUCHES_KEY, 0) == 1

    fun setShowTouches(context: Context, enabled: Boolean): Boolean =
        SystemSettingsManager.writeSystemInt(context, SHOW_TOUCHES_KEY, if (enabled) 1 else 0)

    fun isPointerLocation(context: Context): Boolean =
        SystemSettingsManager.readSystemInt(context.contentResolver, POINTER_LOCATION_KEY, 0) == 1

    fun setPointerLocation(context: Context, enabled: Boolean): Boolean =
        SystemSettingsManager.writeSystemInt(context, POINTER_LOCATION_KEY, if (enabled) 1 else 0)

    fun isClockSeconds(context: Context): Boolean =
        SystemSettingsManager.readSecureInt(context.contentResolver, CLOCK_SECONDS_KEY, 0) == 1

    fun setClockSeconds(context: Context, enabled: Boolean): Boolean =
        SystemSettingsManager.writeSecureInt(context, CLOCK_SECONDS_KEY, if (enabled) 1 else 0)

    fun isFancyImeDisabled(context: Context): Boolean =
        SystemSettingsManager.readGlobalInt(context.contentResolver, FANCY_IME_ANIMATIONS_KEY, 1) == 0

    fun setFancyImeDisabled(context: Context, disabled: Boolean): Boolean =
        SystemSettingsManager.writeGlobalInt(context, FANCY_IME_ANIMATIONS_KEY, if (disabled) 0 else 1)

    fun isRotationSuggestionsDisabled(context: Context): Boolean =
        SystemSettingsManager.readSecureInt(context.contentResolver, ROTATION_SUGGESTIONS_KEY, 1) == 0

    fun setRotationSuggestionsDisabled(context: Context, disabled: Boolean): Boolean =
        SystemSettingsManager.writeSecureInt(context, ROTATION_SUGGESTIONS_KEY, if (disabled) 0 else 1)

    fun isAutoRotation(context: Context): Boolean =
        SystemSettingsManager.readSystemInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1

    fun setAutoRotation(context: Context, enabled: Boolean): Boolean =
        SystemSettingsManager.writeSystemInt(context, Settings.System.ACCELEROMETER_ROTATION, if (enabled) 1 else 0)

    fun buildHighVolumeBypassScript(disabled: Boolean): String = if (disabled) {
        "settings put global $SAFE_VOLUME_STATE_KEY 2; " +
            "settings put global $SAFE_MEDIA_VOL_ENABLED_KEY 0; " +
            "settings put global $UNSAFE_VOLUME_ACTIVE_MS_KEY 0; " +
            "settings put global $SAFE_CSD_NEXT_WARN_KEY 999999.0; " +
            "setprop audio.safemedia.bypass true 2>/dev/null; true"
    } else {
        "settings put global $SAFE_VOLUME_STATE_KEY 3; " +
            "settings delete global $SAFE_MEDIA_VOL_ENABLED_KEY; " +
            "settings delete global $UNSAFE_VOLUME_ACTIVE_MS_KEY; " +
            "settings delete global $SAFE_CSD_NEXT_WARN_KEY; " +
            "setprop audio.safemedia.bypass false 2>/dev/null; true"
    }

    fun isHighVolumeBypassPersisted(context: Context): Boolean =
        context.getSharedPreferences(PREFS_DEV_STATE, Context.MODE_PRIVATE)
            .getBoolean(KEY_HIGH_VOL_BYPASS, false)

    fun isHighVolumeWarningDisabled(context: Context): Boolean {
        val state = SystemSettingsManager.readGlobalInt(context.contentResolver, SAFE_VOLUME_STATE_KEY, 3)
        return state == 2 || state == 1
    }

    fun setHighVolumeWarningDisabled(context: Context, disabled: Boolean): Boolean {
        val targetState = if (disabled) 2 else 3
        val baseOk = SystemSettingsManager.writeGlobalInt(context, SAFE_VOLUME_STATE_KEY, targetState)
        val batchOk = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            CommandExecutor.execute(arrayOf("sh", "-c", buildHighVolumeBypassScript(disabled))).isSuccess
        } else {
            if (disabled) {
                SystemSettingsManager.writeGlobalInt(context, SAFE_MEDIA_VOL_ENABLED_KEY, 0)
                SystemSettingsManager.writeGlobalInt(context, UNSAFE_VOLUME_ACTIVE_MS_KEY, 0)
                SystemSettingsManager.writeGlobalString(context, SAFE_CSD_NEXT_WARN_KEY, "999999.0")
            } else {
                SystemSettingsManager.writeGlobalString(context, SAFE_MEDIA_VOL_ENABLED_KEY, null)
                SystemSettingsManager.writeGlobalString(context, UNSAFE_VOLUME_ACTIVE_MS_KEY, null)
                SystemSettingsManager.writeGlobalString(context, SAFE_CSD_NEXT_WARN_KEY, null)
            }
            false
        }
        val ok = baseOk || batchOk
        if (ok) {
            context.getSharedPreferences(PREFS_DEV_STATE, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_HIGH_VOL_BYPASS, disabled).apply()
        }
        return ok
    }

    fun isForceRtl(): Boolean = SystemSettingsManager.getProp(FORCE_RTL_PROP) == "1"

    fun setForceRtl(enabled: Boolean): Boolean {
        val ok = SystemSettingsManager.setProp(FORCE_RTL_PROP, if (enabled) "1" else "0")
        pokeSystemProperties()
        return ok
    }

    fun isLayoutBounds(): Boolean = SystemSettingsManager.getProp(LAYOUT_BOUNDS_PROP) == "true"

    fun setLayoutBounds(enabled: Boolean): Boolean {
        val ok = SystemSettingsManager.setProp(LAYOUT_BOUNDS_PROP, if (enabled) "true" else "false")
        pokeSystemProperties()
        return ok
    }

    fun isGpuProfiling(): Boolean = SystemSettingsManager.getProp(GPU_PROFILE_PROP) == "visual_bars"

    fun setGpuProfiling(enabled: Boolean): Boolean {
        val ok = SystemSettingsManager.setProp(GPU_PROFILE_PROP, if (enabled) "visual_bars" else "false")
        pokeSystemProperties()
        return ok
    }

    fun isStayAwake(context: Context): Boolean =
        SystemSettingsManager.readGlobalInt(context.contentResolver, STAY_AWAKE_KEY, 0) > 0

    fun setStayAwake(context: Context, enabled: Boolean): Boolean =
        SystemSettingsManager.writeGlobalInt(context, STAY_AWAKE_KEY, if (enabled) 7 else 0)

    fun isStrictMode(): Boolean = SystemSettingsManager.getProp(STRICT_MODE_PROP) == "1"

    fun setStrictMode(enabled: Boolean): Boolean {
        val ok = SystemSettingsManager.setProp(STRICT_MODE_PROP, if (enabled) "1" else "")
        pokeSystemProperties()
        return ok
    }

    fun isForceMsaa(): Boolean = SystemSettingsManager.getProp(FORCE_MSAA_PROP) == "true"

    fun setForceMsaa(enabled: Boolean): Boolean {
        val ok = SystemSettingsManager.setProp(FORCE_MSAA_PROP, if (enabled) "true" else "false")
        pokeSystemProperties()
        return ok
    }

    fun openRunningServices(): Boolean {
        return CommandExecutor.execute(
            arrayOf(
                "am", "start",
                "-n", "com.android.settings/.SubSettings",
                "-e", ":settings:show_fragment", "com.android.settings.applications.RunningServices"
            )
        ).isSuccess
    }

    fun openSystemUiTuner(): Boolean {
        return CommandExecutor.execute(
            arrayOf("am", "start", "-n", "com.android.systemui/.DemoMode")
        ).isSuccess
    }

    fun isSensorsOff(context: Context): Boolean =
        context.getSharedPreferences("dev_opts_state", Context.MODE_PRIVATE).getBoolean("sensors_off", false)

    fun setSensorsOff(enabled: Boolean): Boolean {
        return CommandExecutor.execute(
            arrayOf("service", "call", "sensor_privacy", "9", "i32", if (enabled) "1" else "0")
        ).isSuccess
    }

    fun setSensorsOff(context: Context, enabled: Boolean): Boolean {
        val ok = setSensorsOff(enabled)
        if (ok) {
            context.getSharedPreferences("dev_opts_state", Context.MODE_PRIVATE)
                .edit().putBoolean("sensors_off", enabled).apply()
        }
        return ok
    }

    fun restartSystemUi(): Boolean {
        return CommandExecutor.execute(arrayOf("killall", "com.android.systemui")).isSuccess ||
            CommandExecutor.execute(arrayOf("am", "crash", "com.android.systemui")).isSuccess
    }

    fun clearAllAppCaches(): Boolean =
        CommandExecutor.execute(arrayOf("pm", "trim-caches", "999000000000")).isSuccess

    fun forceStopApp(packageName: String): Boolean =
        CommandExecutor.execute(arrayOf("am", "force-stop", packageName)).isSuccess

    fun grantPermission(packageName: String, permission: String): Boolean =
        CommandExecutor.execute(arrayOf("pm", "grant", packageName, permission)).isSuccess

    fun revokePermission(packageName: String, permission: String): Boolean =
        CommandExecutor.execute(arrayOf("pm", "revoke", packageName, permission)).isSuccess

    fun compileApp(packageName: String, filter: CompileFilter, force: Boolean): Boolean {
        val cmd = if (filter == CompileFilter.RESET) {
            arrayOf("cmd", "package", "compile", "--reset", packageName)
        } else {
            buildList {
                add("cmd"); add("package"); add("compile"); add("-m"); add(filter.value)
                if (force) add("-f")
                add(packageName)
            }.toTypedArray()
        }
        return CommandExecutor.execute(cmd).isSuccess
    }

    fun compileAppsBatch(packages: List<String>, filter: CompileFilter, force: Boolean): Boolean {
        if (packages.isEmpty()) return false
        val cmds = packages.map { pkg ->
            if (filter == CompileFilter.RESET) {
                arrayOf("cmd", "package", "compile", "--reset", pkg)
            } else {
                buildList {
                    add("cmd"); add("package"); add("compile"); add("-m"); add(filter.value)
                    if (force) add("-f")
                    add(pkg)
                }.toTypedArray()
            }
        }
        return CommandExecutor.executeBatch(cmds).isSuccess
    }

    fun compileAllApps(filter: CompileFilter, force: Boolean): Boolean {
        val cmd = if (filter == CompileFilter.RESET) {
            arrayOf("cmd", "package", "compile", "--reset", "-a")
        } else {
            buildList {
                add("cmd"); add("package"); add("compile"); add("-m"); add(filter.value)
                if (force) add("-f")
                add("-a")
            }.toTypedArray()
        }
        return CommandExecutor.execute(cmd).isSuccess
    }

    fun getAngleDriverSelections(context: Context): Map<String, String> {
        val pkgs = SystemSettingsManager.readGlobalString(context.contentResolver, ANGLE_PKGS_KEY)
            .orEmpty().split(",").filter { it.isNotBlank() }
        val vals = SystemSettingsManager.readGlobalString(context.contentResolver, ANGLE_VALUES_KEY)
            .orEmpty().split(",").filter { it.isNotBlank() }
        return pkgs.zip(vals).toMap()
    }

    fun setAngleDriverSelection(context: Context, packageName: String, driver: String?): Boolean {
        val map = getAngleDriverSelections(context).toMutableMap()
        if (driver == null || driver == "default") map.remove(packageName) else map[packageName] = driver
        if (map.isEmpty()) return clearAngleDriverSelections(context)
        val a = SystemSettingsManager.writeGlobalString(context, ANGLE_PKGS_KEY, map.keys.joinToString(","))
        val b = SystemSettingsManager.writeGlobalString(context, ANGLE_VALUES_KEY, map.values.joinToString(","))
        return a && b
    }

    fun clearAngleDriverSelections(context: Context): Boolean {
        val a = SystemSettingsManager.writeGlobalString(context, ANGLE_PKGS_KEY, null)
        val b = SystemSettingsManager.writeGlobalString(context, ANGLE_VALUES_KEY, null)
        return a && b
    }

    data class DevPropsSnapshot(
        val forceRtl: Boolean = false,
        val layoutBounds: Boolean = false,
        val gpuBars: Boolean = false,
        val gpuOverdraw: Boolean = false,
        val gpuViewUpdates: Boolean = false,
        val forceMsaa: Boolean = false,
        val strictMode: Boolean = false
    )

    @Volatile
    var cachedDevProps: DevPropsSnapshot = DevPropsSnapshot()
        private set

    /**
     * Reads all 7 developer system properties in ONE single privileged shell call (instead of 7 spawns).
     */
    fun readAllDevPropsBatch(): DevPropsSnapshot {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return cachedDevProps
        val script = "echo \"rtl|\$(getprop debug.force_rtl)\"; " +
            "echo \"bounds|\$(getprop debug.layout)\"; " +
            "echo \"gpu|\$(getprop debug.hwui.profile)\"; " +
            "echo \"overdraw|\$(getprop debug.hwui.overdraw)\"; " +
            "echo \"dirty|\$(getprop debug.hwui.show_dirty_regions)\"; " +
            "echo \"msaa|\$(getprop debug.egl.force_msaa)\"; " +
            "echo \"strict|\$(getprop persist.sys.strictmode.visual)\""
        val res = CommandExecutor.execute(arrayOf("sh", "-c", script))
        if (!res.isSuccess) return cachedDevProps
        val map = HashMap<String, String>()
        for (line in res.output.lineSequence()) {
            val idx = line.indexOf('|')
            if (idx > 0) map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
        }
        val snap = DevPropsSnapshot(
            forceRtl = map["rtl"] == "1",
            layoutBounds = map["bounds"] == "true",
            gpuBars = map["gpu"] == "visual_bars",
            gpuOverdraw = map["overdraw"] == "show",
            gpuViewUpdates = map["dirty"] == "true",
            forceMsaa = map["msaa"] == "true",
            strictMode = map["strict"] == "1"
        )
        cachedDevProps = snap
        return snap
    }

    internal fun pokeSystemProperties() {
        CommandExecutor.execute(arrayOf("service", "call", "SurfaceFlinger", "1599295570"))
    }
}

object HwuiTweaksManager {
    private const val PROP_RENDERER = "debug.hwui.renderer"
    private const val PROP_TEXTURE_CACHE = "debug.hwui.texture_cache_size"
    private const val PROP_DIRTY_REGIONS = "debug.hwui.show_dirty_regions"
    private const val PROP_OVERDRAW = "debug.hwui.overdraw"
    private const val SF_DISABLE_OVERLAYS_TXN = "1008"
    private const val PREFS_NAME = "hwui_tweaks"
    private const val KEY_HW_OVERLAYS = "hw_overlays_disabled"

    val rendererOptions = listOf("default" to "System Default", "skiagl" to "Skia OpenGL", "skiavk" to "Skia Vulkan")
    val textureCacheOptions = listOf(0, 24, 48, 72, 96, 128)

    fun getRenderer(): String = SystemSettingsManager.getProp(PROP_RENDERER).ifBlank { "default" }

    fun setRenderer(renderer: String): Boolean {
        val value = if (renderer == "default") "" else renderer
        val ok = SystemSettingsManager.setProp(PROP_RENDERER, value)
        DeveloperOptionsManager.pokeSystemProperties()
        return ok
    }

    fun getTextureCacheSize(): Int = SystemSettingsManager.getProp(PROP_TEXTURE_CACHE).toIntOrNull() ?: 0

    fun setTextureCacheSize(mb: Int): Boolean {
        val value = if (mb <= 0) "" else mb.toString()
        val ok = SystemSettingsManager.setProp(PROP_TEXTURE_CACHE, value)
        DeveloperOptionsManager.pokeSystemProperties()
        return ok
    }

    fun isDirtyRegions(): Boolean = SystemSettingsManager.getProp(PROP_DIRTY_REGIONS) == "true"

    fun setDirtyRegions(enabled: Boolean): Boolean {
        val ok = SystemSettingsManager.setProp(PROP_DIRTY_REGIONS, if (enabled) "true" else "false")
        DeveloperOptionsManager.pokeSystemProperties()
        return ok
    }

    fun isOverdrawDebug(): Boolean = SystemSettingsManager.getProp(PROP_OVERDRAW) == "show"

    fun setOverdrawDebug(enabled: Boolean): Boolean {
        val ok = SystemSettingsManager.setProp(PROP_OVERDRAW, if (enabled) "show" else "false")
        DeveloperOptionsManager.pokeSystemProperties()
        return ok
    }

    fun areHwOverlaysDisabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_HW_OVERLAYS, false)

    fun setHwOverlaysDisabled(context: Context, disabled: Boolean): Boolean {
        val ok = CommandExecutor.execute(
            arrayOf("service", "call", "SurfaceFlinger", SF_DISABLE_OVERLAYS_TXN, "i32", if (disabled) "1" else "0")
        ).isSuccess
        if (ok) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_HW_OVERLAYS, disabled).apply()
        }
        return ok
    }

    fun resetAll(context: Context) {
        setRenderer("default")
        setTextureCacheSize(0)
        setDirtyRegions(false)
        setOverdrawDebug(false)
        setHwOverlaysDisabled(context, false)
    }
}

data class SystemMetricsSnapshot(
    val totalRamMb: Long,
    val usedRamMb: Long,
    val availRamMb: Long,
    val cpuCoreCount: Int,
    val cpuFreqsMhz: List<Int>,
    val maxTempCelsius: Float?
)

object SystemMetricsReader {
    @Volatile
    private var cachedSnapshot: SystemMetricsSnapshot? = null

    /**
     * Instant RAM-only snapshot (<0.5ms, zero /sys file I/O) safe for Compose main-thread initial state.
     */
    fun readFastRamOnly(context: Context): SystemMetricsSnapshot {
        val prev = cachedSnapshot
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024L * 1024L)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)
        return SystemMetricsSnapshot(
            totalRamMb = totalMb,
            usedRamMb = usedMb,
            availRamMb = availMb,
            cpuCoreCount = Runtime.getRuntime().availableProcessors(),
            cpuFreqsMhz = prev?.cpuFreqsMhz ?: emptyList(),
            maxTempCelsius = prev?.maxTempCelsius
        )
    }

    fun read(context: Context): SystemMetricsSnapshot {
        val fast = readFastRamOnly(context)
        val cores = fast.cpuCoreCount
        val freqs = (0 until cores).map { cpu ->
            runCatching {
                val f = File("/sys/devices/system/cpu/cpu$cpu/cpufreq/scaling_cur_freq")
                if (f.canRead()) (f.readText().trim().toIntOrNull() ?: 0) / 1000 else 0
            }.getOrDefault(0)
        }

        val temp = readMaxThermalCelsius()
        val snap = fast.copy(cpuFreqsMhz = freqs, maxTempCelsius = temp)
        cachedSnapshot = snap
        return snap
    }

    private fun readMaxThermalCelsius(): Float? {
        var maxC: Float? = null
        for (i in 0..12) {
            val f = File("/sys/class/thermal/thermal_zone$i/temp")
            val raw = runCatching { if (f.canRead()) f.readText().trim().toFloatOrNull() else null }.getOrNull()
                ?: continue
            val c = if (raw > 200f) raw / 1000f else raw
            if (c in 5f..120f) {
                maxC = if (maxC == null) c else maxOf(maxC, c)
            }
        }
        return maxC
    }
}

object MemoryBooster {
    fun boost(): Boolean {
        val killed = CommandExecutor.execute(arrayOf("am", "kill-all")).isSuccess
        val trimmed = DeveloperOptionsManager.clearAllAppCaches()
        return killed || trimmed
    }
}

data class CpuCluster(val name: String, val cores: List<Int>, val maxFreqMhz: Int)

data class RunningProc(val pid: Int, val name: String)

object AppThreadingManager {
    fun readCpuClusters(): List<CpuCluster> {
        val cores = Runtime.getRuntime().availableProcessors()
        val byMax = LinkedHashMap<Int, MutableList<Int>>()
        for (cpu in 0 until cores) {
            val maxKhz = runCatching {
                File("/sys/devices/system/cpu/cpu$cpu/cpufreq/cpuinfo_max_freq").readText().trim().toIntOrNull() ?: 0
            }.getOrDefault(0)
            byMax.getOrPut(maxKhz / 1000) { mutableListOf() }.add(cpu)
        }
        val sorted = byMax.entries.sortedBy { it.key }
        return sorted.mapIndexed { idx, (mhz, coreList) ->
            val label = when {
                sorted.size == 1 -> "All Cores"
                idx == 0 -> "Efficiency (Little)"
                idx == sorted.lastIndex -> "Prime / Performance"
                else -> "Performance (Big)"
            }
            CpuCluster(label, coreList, mhz)
        }
    }

    fun listUserProcesses(): List<RunningProc> {
        val res = CommandExecutor.execute(arrayOf("ps", "-A", "-o", "PID,NAME"))
        if (!res.isSuccess) return emptyList()
        return res.output.lineSequence()
            .drop(1)
            .mapNotNull { line ->
                val parts = line.trim().split(Regex("\\s+"), limit = 2)
                if (parts.size < 2) return@mapNotNull null
                val pid = parts[0].toIntOrNull() ?: return@mapNotNull null
                val name = parts[1].trim()
                if (name.contains(".")) RunningProc(pid, name) else null
            }
            .sortedBy { it.name }
            .toList()
    }

    fun setAffinity(pid: Int, coreIndices: List<Int>): Boolean {
        if (coreIndices.isEmpty()) return false
        var mask = 0L
        coreIndices.forEach { mask = mask or (1L shl it) }
        val hex = mask.toString(16)
        return CommandExecutor.execute(arrayOf("taskset", "-p", hex, pid.toString())).isSuccess
    }

    fun setPriority(pid: Int, nice: Int): Boolean {
        val clamped = nice.coerceIn(-20, 19)
        return CommandExecutor.execute(arrayOf("renice", "-n", clamped.toString(), "-p", pid.toString())).isSuccess
    }
}

object GameModeController {
    private const val PREFS_NAME = "game_mode_prefs"
    private const val KEY_ACTIVE = "active"
    private const val KEY_PREV_MIN_HZ = "prev_min_hz"
    private const val KEY_PREV_TEX_CACHE = "prev_tex_cache"
    private const val KEY_PREV_BG_LIMIT = "prev_bg_limit"
    private const val KEY_PREV_SYNC = "prev_sync"
    private const val KEY_EXCLUSIONS = "exclusions"
    private const val GAME_TEXTURE_CACHE_MB = 96

    fun isActive(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ACTIVE, false)

    fun getExcludedPackages(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_EXCLUSIONS, null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        }.getOrDefault(emptySet())
    }

    fun setExcludedPackages(context: Context, pkgs: Set<String>) {
        val arr = JSONArray()
        pkgs.sorted().forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_EXCLUSIONS, arr.toString()).apply()
    }

    fun enable(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevMin = RefreshRateManager.getMinRate(context) ?: -1f
        val prevTex = HwuiTweaksManager.getTextureCacheSize()
        val prevBg = DeveloperOptionsManager.isBackgroundProcessLimited(context)
        val prevSync = ContentResolver.getMasterSyncAutomatically()

        prefs.edit()
            .putFloat(KEY_PREV_MIN_HZ, prevMin)
            .putInt(KEY_PREV_TEX_CACHE, prevTex)
            .putBoolean(KEY_PREV_BG_LIMIT, prevBg)
            .putBoolean(KEY_PREV_SYNC, prevSync)
            .putBoolean(KEY_ACTIVE, true)
            .apply()

        val maxHz = RefreshRateManager.getSupportedRates(context).maxOrNull()
        if (maxHz != null) RefreshRateManager.setMinRate(context, maxHz)
        HwuiTweaksManager.setTextureCacheSize(GAME_TEXTURE_CACHE_MB)
        DeveloperOptionsManager.setBackgroundProcessLimited(context, true)
        MemoryBooster.boost()
        runCatching { ContentResolver.setMasterSyncAutomatically(false) }
        return true
    }

    fun disable(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevMin = prefs.getFloat(KEY_PREV_MIN_HZ, -1f)
        val prevTex = prefs.getInt(KEY_PREV_TEX_CACHE, 0)
        val prevBg = prefs.getBoolean(KEY_PREV_BG_LIMIT, false)
        val prevSync = prefs.getBoolean(KEY_PREV_SYNC, true)

        RefreshRateManager.setMinRate(context, if (prevMin > 0f) prevMin else null)
        HwuiTweaksManager.setTextureCacheSize(prevTex)
        DeveloperOptionsManager.setBackgroundProcessLimited(context, prevBg)
        runCatching { ContentResolver.setMasterSyncAutomatically(prevSync) }

        prefs.edit().putBoolean(KEY_ACTIVE, false).apply()
        return true
    }
}
