package dev.anjelojcr.slimdroid.tools

import android.content.Context
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import org.json.JSONObject

data class SystemProfile(
    val id: String,
    val name: String,
    val windowScale: Float?,
    val transitionScale: Float?,
    val animatorScale: Float?,
    val smallestWidthDp: Int?,
    val refreshRateHz: Float?,
    val dozePresetId: String?,
    val darkMode: SystemDarkMode?,
    val shellCommand: String?
)

object ProfileManager {
    private const val PREFS_NAME = "slimdroid_profiles"
    private const val KEY_PROFILES = "profiles"

    fun getAll(context: Context): List<SystemProfile> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_PROFILES, null)
        if (raw.isNullOrBlank()) return defaultProfiles()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                SystemProfile(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    windowScale = if (o.has("w")) o.getDouble("w").toFloat() else null,
                    transitionScale = if (o.has("t")) o.getDouble("t").toFloat() else null,
                    animatorScale = if (o.has("a")) o.getDouble("a").toFloat() else null,
                    smallestWidthDp = if (o.has("dp")) o.getInt("dp") else null,
                    refreshRateHz = if (o.has("hz")) o.getDouble("hz").toFloat() else null,
                    dozePresetId = o.optString("doze").takeIf { it.isNotBlank() },
                    darkMode = o.optString("dark").takeIf { it.isNotBlank() }?.let {
                        runCatching { SystemDarkMode.valueOf(it) }.getOrNull()
                    },
                    shellCommand = o.optString("cmd").takeIf { it.isNotBlank() }
                )
            }
        }.getOrElse { defaultProfiles() }
    }

    fun saveAll(context: Context, profiles: List<SystemProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            val o = JSONObject().put("id", p.id).put("name", p.name)
            p.windowScale?.let { o.put("w", it.toDouble()) }
            p.transitionScale?.let { o.put("t", it.toDouble()) }
            p.animatorScale?.let { o.put("a", it.toDouble()) }
            p.smallestWidthDp?.let { o.put("dp", it) }
            p.refreshRateHz?.let { o.put("hz", it.toDouble()) }
            p.dozePresetId?.let { o.put("doze", it) }
            p.darkMode?.let { o.put("dark", it.name) }
            p.shellCommand?.let { o.put("cmd", it) }
            arr.put(o)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_PROFILES, arr.toString()).apply()
    }

    fun apply(context: Context, profile: SystemProfile): Boolean {
        var applied = false
        if (profile.windowScale != null && profile.transitionScale != null && profile.animatorScale != null) {
            if (SystemSettingsManager.applyAllScales(context, profile.windowScale, profile.transitionScale, profile.animatorScale)) {
                applied = true
            }
        }
        profile.smallestWidthDp?.let { dp ->
            if (SystemSettingsManager.applySmallestWidth(context, dp)) applied = true
        }
        profile.refreshRateHz?.let { hz ->
            if (RefreshRateManager.applyRate(context, hz)) applied = true
        }
        profile.dozePresetId?.let { id ->
            BatteryTweaksManager.dozePresets.find { it.id == id }?.let { preset ->
                if (BatteryTweaksManager.applyDozePreset(context, preset)) applied = true
            }
        }
        profile.darkMode?.let { dm ->
            if (SystemColorsManager.applyDarkMode(dm)) applied = true
        }
        profile.shellCommand?.takeIf { it.isNotBlank() }?.let { cmd ->
            if (CommandExecutor.execute(arrayOf("sh", "-c", cmd)).isSuccess) applied = true
        }
        return applied
    }

    private fun defaultProfiles() = listOf(
        SystemProfile(
            id = "turbo",
            name = "Turbo Gaming",
            windowScale = 0.25f,
            transitionScale = 0.25f,
            animatorScale = 0.25f,
            smallestWidthDp = null,
            refreshRateHz = 120f,
            dozePresetId = "stock",
            darkMode = SystemDarkMode.DARK,
            shellCommand = "am kill-all"
        ),
        SystemProfile(
            id = "battery",
            name = "Max Battery Saver",
            windowScale = 0f,
            transitionScale = 0f,
            animatorScale = 0f,
            smallestWidthDp = null,
            refreshRateHz = 60f,
            dozePresetId = "aggressive",
            darkMode = SystemDarkMode.DARK,
            shellCommand = null
        ),
        SystemProfile(
            id = "stock",
            name = "Stock Defaults",
            windowScale = 1.0f,
            transitionScale = 1.0f,
            animatorScale = 1.0f,
            smallestWidthDp = null,
            refreshRateHz = null,
            dozePresetId = "stock",
            darkMode = SystemDarkMode.AUTO,
            shellCommand = "wm density reset"
        )
    )
}

data class TerminalPreset(val id: String, val name: String, val command: String)

object TerminalPresetManager {
    private const val PREFS_NAME = "terminal_presets"
    private const val KEY_LIST = "list"

    val quickSuggestions = listOf(
        "pm list packages -3" to "User apps",
        "dumpsys battery" to "Battery dump",
        "wm density" to "Current DPI",
        "wm size" to "Screen size",
        "settings list global" to "Global settings",
        "getprop ro.build.version.release" to "Android version",
        "am kill-all" to "Kill bg apps",
        "dumpsys deviceidle whitelist" to "Doze whitelist"
    )

    fun getAll(context: Context): List<TerminalPreset> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LIST, null)
        if (raw.isNullOrBlank()) return defaults()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TerminalPreset(o.getString("id"), o.getString("name"), o.getString("cmd"))
            }
        }.getOrElse { defaults() }
    }

    fun saveAll(context: Context, list: List<TerminalPreset>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("name", p.name).put("cmd", p.command))
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LIST, arr.toString()).apply()
    }

    private fun defaults() = listOf(
        TerminalPreset("trim", "Trim All Caches", "pm trim-caches 999000000000"),
        TerminalPreset("dexopt", "Compile Speed-Profile", "cmd package compile -m speed-profile -a"),
        TerminalPreset("sysui", "Restart SystemUI", "killall com.android.systemui"),
        TerminalPreset("doze", "Force Deep Doze", "dumpsys deviceidle force-idle")
    )
}

object TerminalHistoryStore {
    private const val PREFS_NAME = "terminal_history"
    private const val KEY_HISTORY = "commands"
    private const val MAX_ITEMS = 20

    internal fun pushCommand(existing: List<String>, command: String): List<String> {
        val clean = command.trim()
        if (clean.isEmpty()) return existing
        return (listOf(clean) + existing.filterNot { it == clean }).take(MAX_ITEMS)
    }

    fun getAll(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_HISTORY, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun record(context: Context, command: String): List<String> {
        val next = pushCommand(getAll(context), command)
        val arr = JSONArray()
        next.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_HISTORY, arr.toString()).apply()
        return next
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_HISTORY, "[]").apply()
    }
}

object BootAutoStartPrefs {
    private const val PREFS_NAME = "boot_autostart_prefs"
    private const val KEY_WATCHER = "auto_start_watcher"
    private const val KEY_OVERLAY = "auto_start_overlay"
    private const val KEY_BOOT_PROFILE_ID = "boot_profile_id"

    fun isAutoStartWatcher(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_WATCHER, false)

    fun setAutoStartWatcher(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_WATCHER, enabled).apply()
    }

    fun isAutoStartOverlay(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_OVERLAY, false)

    fun setAutoStartOverlay(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_OVERLAY, enabled).apply()
    }

    fun getBootProfileId(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_BOOT_PROFILE_ID, null)
            ?.takeIf { it.isNotBlank() }

    fun setBootProfileId(context: Context, id: String?) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_BOOT_PROFILE_ID, id.orEmpty()).apply()
    }
}

enum class NotifyRuleAction(val label: String, val labelEs: String) {
    WAKE_SCREEN("Wake Screen", "Encender pantalla"),
    SCREEN_FLASH("Screen Color Flash", "Destello de color en pantalla"),
    TORCH_FLASH("Camera Torch Flash", "Destello con linterna"),
    AUTO_DISMISS("Auto-Dismiss / Ignore", "Descartar automáticamente");

    fun displayLabel(es: Boolean): String = if (es) labelEs else label
}

data class NotifyRule(
    val id: String,
    val name: String,
    val packageFilter: String,
    val keywordFilter: String,
    val action: NotifyRuleAction,
    val flashColorHex: String = "38BDF8",
    val enabled: Boolean = true
)

data class NotifyLogEntry(
    val packageName: String,
    val title: String,
    val text: String,
    val matchedRule: String?,
    val timestampMs: Long
)

object NotifyHubStore {
    private const val PREFS_NAME = "notify_hub"
    private const val KEY_RULES = "rules"
    private const val KEY_LOGS = "logs"
    private const val KEY_LOGGING = "logging_enabled"

    fun isLoggingEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_LOGGING, true)

    fun setLoggingEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_LOGGING, enabled).apply()
    }

    fun getRules(context: Context): List<NotifyRule> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_RULES, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                NotifyRule(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    packageFilter = o.optString("pkg"),
                    keywordFilter = o.optString("kw"),
                    action = runCatching { NotifyRuleAction.valueOf(o.getString("act")) }
                        .getOrDefault(NotifyRuleAction.WAKE_SCREEN),
                    flashColorHex = o.optString("color", "38BDF8"),
                    enabled = o.optBoolean("enabled", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveRules(context: Context, rules: List<NotifyRule>) {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("name", r.name)
                    .put("pkg", r.packageFilter)
                    .put("kw", r.keywordFilter)
                    .put("act", r.action.name)
                    .put("color", r.flashColorHex)
                    .put("enabled", r.enabled)
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_RULES, arr.toString()).apply()
    }

    fun matchRule(rules: List<NotifyRule>, packageName: String, content: String): NotifyRule? {
        return rules.firstOrNull { rule ->
            if (!rule.enabled) return@firstOrNull false
            val pkgOk = rule.packageFilter.isBlank() || packageName.equals(rule.packageFilter, ignoreCase = true)
            val kwOk = rule.keywordFilter.isBlank() || content.contains(rule.keywordFilter, ignoreCase = true)
            pkgOk && kwOk
        }
    }

    fun appendLog(context: Context, entry: NotifyLogEntry) {
        if (!isLoggingEnabled(context)) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString(KEY_LOGS, "[]")) }.getOrElse { JSONArray() }
        val next = JSONArray()
        next.put(
            JSONObject()
                .put("pkg", entry.packageName)
                .put("title", entry.title)
                .put("text", entry.text)
                .put("rule", entry.matchedRule ?: "")
                .put("ts", entry.timestampMs)
        )
        for (i in 0 until minOf(arr.length(), 79)) {
            next.put(arr.getJSONObject(i))
        }
        prefs.edit().putString(KEY_LOGS, next.toString()).apply()
    }

    fun getLogs(context: Context): List<NotifyLogEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LOGS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                NotifyLogEntry(
                    packageName = o.optString("pkg"),
                    title = o.optString("title"),
                    text = o.optString("text"),
                    matchedRule = o.optString("rule").takeIf { it.isNotBlank() },
                    timestampMs = o.optLong("ts", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun clearLogs(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_LOGS, "[]").apply()
    }
}

enum class ButtonActionType(val label: String, val labelEs: String) {
    NONE("Disabled", "Desactivado"),
    TORCH("Toggle Flashlight", "Linterna"),
    SCREENSHOT("Take Screenshot", "Captura de pantalla"),
    KILL_FOREGROUND("Force-Stop Foreground App", "Cerrar app en primer plano"),
    MEDIA_PLAY_PAUSE("Media Play / Pause", "Reproducir / Pausar"),
    RESTART_SYSUI("Restart SystemUI", "Reiniciar SystemUI"),
    CUSTOM_SHELL("Custom Shell Command", "Comando Shell personalizado");

    fun displayLabel(es: Boolean): String = if (es) labelEs else label
}

object ButtonRemapperStore {
    private const val PREFS_NAME = "button_remapper"
    private const val KEY_POWER_LONG = "power_long"
    private const val KEY_VOL_UP_LONG = "vol_up_long"
    private const val KEY_VOL_DOWN_LONG = "vol_down_long"
    private const val KEY_CUSTOM_CMD = "custom_cmd"

    fun getAction(context: Context, slot: String): ButtonActionType {
        val name = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(slot, null)
        return runCatching { ButtonActionType.valueOf(name ?: "") }.getOrDefault(ButtonActionType.NONE)
    }

    fun setAction(context: Context, slot: String, action: ButtonActionType) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(slot, action.name).apply()
    }

    fun getCustomCommand(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_CUSTOM_CMD, "").orEmpty()

    fun setCustomCommand(context: Context, cmd: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_CUSTOM_CMD, cmd).apply()
    }

    fun executeAction(context: Context, action: ButtonActionType): Boolean {
        return when (action) {
            ButtonActionType.NONE -> false
            ButtonActionType.TORCH -> TorchHelper.toggle(context)
            ButtonActionType.SCREENSHOT -> ScreenshotManager.captureViaShell() != null
            ButtonActionType.KILL_FOREGROUND -> {
                val res = CommandExecutor.execute(arrayOf("sh", "-c", "dumpsys activity activities | grep mResumedActivity"))
                val pkg = Regex("([a-zA-Z0-9._]+)/").find(res.output)?.groupValues?.get(1)
                if (pkg != null && pkg != context.packageName) DeveloperOptionsManager.forceStopApp(pkg) else false
            }
            ButtonActionType.MEDIA_PLAY_PAUSE ->
                CommandExecutor.execute(arrayOf("input", "keyevent", "85")).isSuccess
            ButtonActionType.RESTART_SYSUI -> DeveloperOptionsManager.restartSystemUi()
            ButtonActionType.CUSTOM_SHELL -> {
                val cmd = getCustomCommand(context)
                if (cmd.isNotBlank()) CommandExecutor.execute(arrayOf("sh", "-c", cmd)).isSuccess else false
            }
        }
    }

    const val SLOT_POWER_LONG = KEY_POWER_LONG
    const val SLOT_VOL_UP_LONG = KEY_VOL_UP_LONG
    const val SLOT_VOL_DOWN_LONG = KEY_VOL_DOWN_LONG
}

object TorchHelper {
    @Volatile
    private var torchOn = false

    fun toggle(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(android.hardware.camera2.CameraManager::class.java) ?: return false
            val id = cm.cameraIdList.firstOrNull { cid ->
                cm.getCameraCharacteristics(cid).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            torchOn = !torchOn
            cm.setTorchMode(id, torchOn)
            true
        }.getOrDefault(false)
    }

    fun flashBrief(context: Context) {
        Thread {
            runCatching {
                val cm = context.getSystemService(android.hardware.camera2.CameraManager::class.java) ?: return@runCatching
                val id = cm.cameraIdList.firstOrNull { cid ->
                    cm.getCameraCharacteristics(cid).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                } ?: return@runCatching
                repeat(2) {
                    cm.setTorchMode(id, true)
                    Thread.sleep(160)
                    cm.setTorchMode(id, false)
                    Thread.sleep(120)
                }
            }
        }.start()
    }
}

object QsTileConfigStore {
    private const val PREFS_NAME = "qs_tile_config"
    const val KEY_ANIM_PRESET_ID = "tile_anim_preset"
    const val KEY_WIDTH_PRESET_ID = "tile_width_preset"
    const val KEY_PROFILE_ID = "tile_profile_id"
    const val KEY_TERMINAL_CMD = "tile_terminal_cmd"

    fun getString(context: Context, key: String, fallback: String): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(key, fallback) ?: fallback

    fun setString(context: Context, key: String, value: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(key, value).apply()
    }
}

object BackupManager {
    private val trackedPrefs = listOf(
        "slimdroid_system_settings",
        "slimdroid_profiles",
        "terminal_presets",
        "terminal_history",
        "boot_autostart_prefs",
        "system_meter_prefs",
        "maintenance_prefs",
        "scheduled_maintenance_prefs",
        "app_freezer_prefs",
        "notify_hub",
        "button_remapper",
        "qs_tile_config",
        "debloater_state",
        "per_app_refresh_rate",
        "per_app_width",
        "auto_force_stop",
        "battery_alert_prefs",
        "otp_copier_prefs"
    )

    fun exportJson(context: Context): String {
        val root = JSONObject()
        root.put("app", "SlimDroid")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())
        val prefsObj = JSONObject()
        for (name in trackedPrefs) {
            val sp = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val section = JSONObject()
            for ((k, v) in sp.all) {
                when (v) {
                    is Boolean -> section.put(k, JSONObject().put("t", "b").put("v", v))
                    is Int -> section.put(k, JSONObject().put("t", "i").put("v", v))
                    is Long -> section.put(k, JSONObject().put("t", "l").put("v", v))
                    is Float -> section.put(k, JSONObject().put("t", "f").put("v", v.toDouble()))
                    is String -> section.put(k, JSONObject().put("t", "s").put("v", v))
                }
            }
            prefsObj.put(name, section)
        }
        root.put("prefs", prefsObj)
        return root.toString(2)
    }

    fun importJson(context: Context, jsonText: String): Int {
        val root = JSONObject(jsonText)
        val prefsObj = root.optJSONObject("prefs") ?: return 0
        var importedKeys = 0
        val names = prefsObj.keys()
        while (names.hasNext()) {
            val name = names.next()
            if (name !in trackedPrefs) continue
            val section = prefsObj.optJSONObject(name) ?: continue
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            val keys = section.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val item = section.optJSONObject(k) ?: continue
                when (item.optString("t")) {
                    "b" -> editor.putBoolean(k, item.getBoolean("v"))
                    "i" -> editor.putInt(k, item.getInt("v"))
                    "l" -> editor.putLong(k, item.getLong("v"))
                    "f" -> editor.putFloat(k, item.getDouble("v").toFloat())
                    "s" -> editor.putString(k, item.getString("v"))
                }
                importedKeys++
            }
            editor.apply()
        }
        return importedKeys
    }
}

object SystemResetManager {
    fun revertEverything(context: Context): Int {
        var steps = 0
        if (SystemSettingsManager.applyAllScales(context, 1.0f, 1.0f, 1.0f)) steps++
        if (SystemSettingsManager.resetDensity()) steps++
        if (RefreshRateManager.resetRates(context)) steps++
        if (StatusBarIconsManager.showAll(context)) steps++
        if (SystemColorsManager.restoreBaseline(context)) steps++
        HwuiTweaksManager.resetAll(context); steps++
        if (BatteryTweaksManager.applyDozePreset(context, BatteryTweaksManager.dozePresets.first())) steps++
        if (BatteryTweaksManager.applySaverPreset(context, BatteryTweaksManager.saverPresets.first())) steps++
        if (DeveloperOptionsManager.clearAngleDriverSelections(context)) steps++
        if (DeveloperOptionsManager.setBackgroundProcessLimited(context, false)) steps++
        PermissionsManager.regrantAllRevoked(context)
        return steps
    }
}
