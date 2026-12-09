package dev.anjelojcr.slimdroid.tools

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor

data class DozePreset(
    val id: String,
    val name: String,
    val description: String,
    val constants: String?,
    val nameEs: String = name,
    val descriptionEs: String = description
) {
    fun displayName(es: Boolean): String = if (es) nameEs else name
}

data class BatterySaverPreset(
    val id: String,
    val name: String,
    val description: String,
    val constants: String?,
    val nameEs: String = name,
    val descriptionEs: String = description
) {
    fun displayName(es: Boolean): String = if (es) nameEs else name
}

data class BatteryPolicyItem(
    val key: String,
    val namespace: String,
    val label: String,
    val description: String,
    val defaultValue: Int = 0,
    val labelEs: String = label,
    val descriptionEs: String = description
) {
    fun displayLabel(es: Boolean): String = if (es) labelEs else label
    fun displayDesc(es: Boolean): String = if (es) descriptionEs else description
}

object BatteryTweaksManager {
    private const val KEY_DEVICE_IDLE_CONSTANTS = "device_idle_constants"
    private const val KEY_BATTERY_SAVER_CONSTANTS = "battery_saver_constants"

    val dozePresets: List<DozePreset> = listOf(
        DozePreset("stock", "Stock Android", "Default OEM Doze timing", null, "Android stock", "Tiempos Doze por defecto del fabricante"),
        DozePreset(
            "balanced",
            "Balanced Doze",
            "Enters Light Doze in 3 min, Deep Doze in 15 min",
            "light_after_inactive_to=180000,light_pre_idle_to=180000,inactive_to=900000,sensing_to=0,locating_to=0,motion_inactive_to=0",
            "Doze equilibrado",
            "Entra en Doze ligero en 3 min y profundo en 15 min"
        ),
        DozePreset(
            "aggressive",
            "Aggressive Doze",
            "Enters Light Doze in 60s, Deep Doze in 5 min (ignores motion)",
            "light_after_inactive_to=60000,light_pre_idle_to=60000,inactive_to=300000,sensing_to=0,locating_to=0,location_accuracy=20.0,motion_inactive_to=0,idle_after_inactive_to=0",
            "Doze agresivo",
            "Doze ligero en 60s y profundo en 5 min (ignora movimiento)"
        ),
        DozePreset(
            "ultra",
            "Ultra Deep Doze",
            "Immediate deep idle 30s after screen off",
            "light_after_inactive_to=30000,light_pre_idle_to=30000,inactive_to=30000,sensing_to=0,locating_to=0,motion_inactive_to=0,idle_after_inactive_to=0",
            "Doze ultraprofundo",
            "Reposo profundo a los 30s de apagar la pantalla"
        )
    )

    val saverPresets: List<BatterySaverPreset> = listOf(
        BatterySaverPreset("stock", "Stock Saver", "Default Android Battery Saver profile", null, "Ahorro stock", "Perfil de ahorro por defecto de Android"),
        BatterySaverPreset(
            "light_saver",
            "Gentle Saver",
            "Reduces background sync without killing animations or GPS",
            "animation_disabled=false,gps_mode=0,vibration_disabled=false,soundtrigger_disabled=false",
            "Ahorro suave",
            "Reduce sincronización sin quitar animaciones ni GPS"
        ),
        BatterySaverPreset(
            "max_saver",
            "Extreme Saver",
            "Disables animations, vibration, AOD, full backup & background data",
            "animation_disabled=true,vibration_disabled=true,aod_disabled=true,fullbackup_deferred=true,keyvaluebackup_deferred=true,datasaver_disabled=false,launch_boost_disabled=true",
            "Ahorro extremo",
            "Desactiva animaciones, vibración, AOD, copias y datos en segundo plano"
        )
    )

    val policyItems: List<BatteryPolicyItem> = listOf(
        BatteryPolicyItem("low_power", "global", "Battery Saver Active", "Toggle Android Battery Saver immediately", 0, "Ahorro de batería activo", "Activa o desactiva el ahorro de batería al instante"),
        BatteryPolicyItem("low_power_sticky", "global", "Sticky Battery Saver", "Keep Battery Saver active across reboots", 0, "Ahorro persistente", "Mantiene el ahorro de batería tras reiniciar"),
        BatteryPolicyItem("adaptive_battery_management_enabled", "global", "Adaptive Battery", "AI app standby bucket management", 1, "Batería adaptable", "Gestión inteligente de apps en reposo"),
        BatteryPolicyItem("app_standby_enabled", "global", "App Standby", "Restrict rarely-used background apps", 1, "Apps en reposo", "Restringe apps poco usadas en segundo plano"),
        BatteryPolicyItem("app_auto_restriction_enabled", "global", "Auto-Restrict High Drain Apps", "Automatically throttle misbehaving apps", 1, "Restringir apps de alto consumo", "Limita automáticamente apps que consumen mucha batería"),
        BatteryPolicyItem("cached_apps_freezer", "global", "Cached Apps Freezer", "Freeze cached processes to save CPU/RAM", 1, "Congelador de apps en caché", "Congela procesos en caché para ahorrar CPU y RAM"),
        BatteryPolicyItem("ble_scan_always_enabled", "global", "BLE Background Scanning", "Disable to save standby battery", 0, "Escaneo Bluetooth (BLE) en fondo", "Desactívalo para ahorrar batería en reposo"),
        BatteryPolicyItem("adaptive_charging_enabled", "secure", "Adaptive Charging", "Slow overnight charging to extend battery lifespan", 1, "Carga adaptable", "Carga nocturna controlada para cuidar la batería"),
        BatteryPolicyItem("charging_sounds_enabled", "secure", "Charging Sounds", "Play sound when plugging charger", 1, "Sonido al cargar", "Reproduce sonido al conectar el cargador"),
        BatteryPolicyItem("charging_vibration_enabled", "secure", "Charging Vibration", "Vibrate when plugging charger", 1, "Vibración al cargar", "Vibra al conectar el cargador")
    )

    fun getDeviceIdleConstants(context: Context): String? =
        SystemSettingsManager.readGlobalString(context.contentResolver, KEY_DEVICE_IDLE_CONSTANTS)

    fun applyDozePreset(context: Context, preset: DozePreset): Boolean =
        SystemSettingsManager.writeGlobalString(context, KEY_DEVICE_IDLE_CONSTANTS, preset.constants)

    fun getBatterySaverConstants(context: Context): String? =
        SystemSettingsManager.readGlobalString(context.contentResolver, KEY_BATTERY_SAVER_CONSTANTS)

    fun applySaverPreset(context: Context, preset: BatterySaverPreset): Boolean =
        SystemSettingsManager.writeGlobalString(context, KEY_BATTERY_SAVER_CONSTANTS, preset.constants)

    fun forceIdle(enable: Boolean): Boolean {
        val cmd = if (enable) arrayOf("dumpsys", "deviceidle", "force-idle")
        else arrayOf("dumpsys", "deviceidle", "unforce")
        return CommandExecutor.execute(cmd).isSuccess
    }

    fun setFixedPerformanceMode(enabled: Boolean): Boolean {
        return CommandExecutor.execute(
            arrayOf("cmd", "power", "set-fixed-performance-mode-enabled", enabled.toString())
        ).isSuccess
    }

    fun readPolicy(context: Context, item: BatteryPolicyItem): Boolean {
        return if (item.namespace == "secure") {
            SystemSettingsManager.readSecureInt(context.contentResolver, item.key, item.defaultValue) == 1
        } else {
            val raw = SystemSettingsManager.readGlobalString(context.contentResolver, item.key)
            if (item.key == "cached_apps_freezer") {
                raw == "enabled" || raw == "1"
            } else {
                SystemSettingsManager.readGlobalInt(context.contentResolver, item.key, item.defaultValue) == 1
            }
        }
    }

    fun writePolicy(context: Context, item: BatteryPolicyItem, enabled: Boolean): Boolean {
        if (item.key == "cached_apps_freezer") {
            return SystemSettingsManager.writeGlobalString(context, item.key, if (enabled) "enabled" else "disabled")
        }
        val v = if (enabled) 1 else 0
        return if (item.namespace == "secure") {
            SystemSettingsManager.writeSecureInt(context, item.key, v)
        } else {
            SystemSettingsManager.writeGlobalInt(context, item.key, v)
        }
    }
}

data class BatteryHealthSnapshot(
    val levelPct: Int,
    val statusText: String,
    val healthText: String,
    val voltageMv: Int,
    val tempCelsius: Float,
    val currentMa: Float,
    val chargeCounterMah: Int?,
    val technology: String,
    val cycleCount: Int?,
    val dozeState: String
)

object BatteryHealthManager {
    @Volatile
    private var cachedCycles: Int? = null

    @Volatile
    private var cachedDozeState: String = "—"

    @Volatile
    private var cyclesProbed = false

    /**
     * Ultra-fast local battery read (sticky broadcast + BatteryManager only, ZERO shell calls).
     * Safe to use for initial Compose state on the main thread.
     */
    fun readFastLocal(context: Context): BatteryHealthSnapshot {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val pct = if (level >= 0) (level * 100) / scale else 0
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty().ifBlank { "Li-ion" }

        val status = when (intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }
        val health = when (intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        val bm = context.getSystemService(BatteryManager::class.java)
        val currentUa = runCatching { bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0 }.getOrDefault(0)
        val counterUah = runCatching { bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: 0 }.getOrDefault(0)

        return BatteryHealthSnapshot(
            levelPct = pct,
            statusText = status,
            healthText = health,
            voltageMv = voltage,
            tempCelsius = tempTenths / 10f,
            currentMa = currentUa / 1000f,
            chargeCounterMah = if (counterUah > 0) counterUah / 1000 else null,
            technology = tech,
            cycleCount = cachedCycles,
            dozeState = cachedDozeState
        )
    }

    /**
     * Full battery read including privileged Doze state & cycle count (single batched shell call).
     * Call ONLY from Dispatchers.IO.
     */
    fun read(context: Context): BatteryHealthSnapshot {
        val base = readFastLocal(context)
        var cycles = cachedCycles
        var dozeState = cachedDozeState
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val script = if (!cyclesProbed) {
                "echo \"DOZE|\$(dumpsys deviceidle get deep 2>/dev/null)\"; echo \"CYC|\$(dumpsys battery 2>/dev/null | grep -i 'cycle count' | head -n 1)\""
            } else {
                "echo \"DOZE|\$(dumpsys deviceidle get deep 2>/dev/null)\""
            }
            val res = CommandExecutor.execute(arrayOf("sh", "-c", script))
            if (res.isSuccess) {
                for (line in res.output.lineSequence()) {
                    when {
                        line.startsWith("DOZE|") -> {
                            val v = line.removePrefix("DOZE|").trim()
                            if (v.isNotEmpty()) {
                                dozeState = v
                                cachedDozeState = v
                            }
                        }
                        line.startsWith("CYC|") -> {
                            cyclesProbed = true
                            Regex("cycle count:\\s*(\\d+)", RegexOption.IGNORE_CASE).find(line)?.let {
                                cycles = it.groupValues[1].toIntOrNull()
                                cachedCycles = cycles
                            }
                        }
                    }
                }
            }
        }
        return base.copy(cycleCount = cycles, dozeState = dozeState)
    }
}

data class DozeWhitelistEntry(
    val source: String,
    val packageName: String,
    val uid: String
) {
    val isUserAdded: Boolean get() = source == "user"
}

object DozeWhitelistManager {
    fun getWhitelist(): List<DozeWhitelistEntry> {
        val res = CommandExecutor.execute(arrayOf("dumpsys", "deviceidle", "whitelist"))
        if (!res.isSuccess) return emptyList()
        return res.output.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains(",") }
            .mapNotNull { line ->
                val parts = line.split(",")
                if (parts.size < 2) null
                else DozeWhitelistEntry(
                    source = parts[0].trim(),
                    packageName = parts[1].trim(),
                    uid = parts.getOrNull(2)?.trim().orEmpty()
                )
            }
            .sortedWith(compareBy<DozeWhitelistEntry> { !it.isUserAdded }.thenBy { it.packageName })
            .toList()
    }

    fun add(packageName: String): Boolean =
        CommandExecutor.execute(arrayOf("dumpsys", "deviceidle", "whitelist", "+$packageName")).isSuccess

    fun remove(packageName: String): Boolean =
        CommandExecutor.execute(arrayOf("dumpsys", "deviceidle", "whitelist", "-$packageName")).isSuccess
}

data class AlarmSource(
    val packageName: String,
    val label: String,
    val triggerTimeMs: Long?,
    val detail: String
)

object AlarmRevealer {
    fun getScheduledAlarms(context: Context): List<AlarmSource> {
        val results = mutableListOf<AlarmSource>()
        val am = context.getSystemService(AlarmManager::class.java)
        val next = runCatching { am?.nextAlarmClock }.getOrNull()
        if (next != null) {
            val creator = next.showIntent?.creatorPackage ?: "android"
            results.add(
                AlarmSource(
                    packageName = creator,
                    label = labelOf(context, creator),
                    triggerTimeMs = next.triggerTime,
                    detail = "Next system alarm clock"
                )
            )
        }

        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val dump = CommandExecutor.execute(arrayOf("dumpsys", "alarm"))
            if (dump.isSuccess) {
                val pkgRegex = Regex("u0:([a-zA-Z0-9._]+)")
                dump.output.lineSequence()
                    .filter { it.contains("Alarm clock:") || it.contains("RTC_WAKEUP") }
                    .take(40)
                    .forEach { line ->
                        val pkg = pkgRegex.find(line)?.groupValues?.get(1) ?: return@forEach
                        if (results.none { it.packageName == pkg && it.detail == line.trim() }) {
                            results.add(
                                AlarmSource(
                                    packageName = pkg,
                                    label = labelOf(context, pkg),
                                    triggerTimeMs = null,
                                    detail = line.trim().take(120)
                                )
                            )
                        }
                    }
            }
        }
        return results.distinctBy { "${it.packageName}:${it.triggerTimeMs}" }
    }

    private fun labelOf(context: Context, packageName: String): String {
        return runCatching {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)
    }
}

object BatteryAlertPrefs {
    private const val PREFS_NAME = "battery_alert_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LOW = "low_pct"
    private const val KEY_HIGH = "high_pct"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getLowThreshold(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_LOW, 20)

    fun setLowThreshold(context: Context, pct: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_LOW, pct.coerceIn(5, 50)).apply()
    }

    fun getHighThreshold(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_HIGH, 85)

    fun setHighThreshold(context: Context, pct: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putInt(KEY_HIGH, pct.coerceIn(60, 100)).apply()
    }
}
