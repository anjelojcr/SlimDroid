package dev.anjelojcr.slimdroid.tools

import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

// ═══════════════════════════════════════════════════════════════════════════════
// 1. RULE AUTOMATION ENGINE ("If X happens -> Do Y")
// ═══════════════════════════════════════════════════════════════════════════════

enum class RuleTriggerType(
    val labelEs: String,
    val labelEn: String,
    val paramHintEs: String,
    val paramHintEn: String,
    val needsParam: Boolean = true
) {
    APP_OPENED("Al abrir app", "When app opens", "paquete (ej. com.tencent.ig)", "package (e.g. com.tencent.ig)"),
    BATTERY_LOW("Batería baja (≤ %)", "Battery low (≤ %)", "porcentaje (ej. 20)", "percent (e.g. 20)"),
    CHARGING_CONNECTED("Al conectar cargador", "Charger connected", "", "", needsParam = false),
    HEADSET_CONNECTED("Al conectar audífonos/BT", "Headset/BT connected", "", "", needsParam = false),
    WIFI_SSID("Al conectar a Wi-Fi", "Connected to Wi-Fi", "SSID (ej. MiCasa)", "SSID (e.g. HomeWiFi)");

    fun label(es: Boolean): String = if (es) labelEs else labelEn
    fun hint(es: Boolean): String = if (es) paramHintEs else paramHintEn
}

enum class RuleActionType(
    val labelEs: String,
    val labelEn: String,
    val paramHintEs: String,
    val paramHintEn: String
) {
    SET_REFRESH_RATE("Fijar Hz pantalla", "Set Screen Hz", "60, 90, 120 o auto", "60, 90, 120 or auto"),
    SET_PRIVATE_DNS("Cambiar DNS Privado", "Set Private DNS", "adguard / cloudflare / auto / off", "adguard / cloudflare / auto / off"),
    SET_GAME_MODE("Modo Juego", "Game Mode", "on / off", "on / off"),
    SET_DOZE_PROFILE("Perfil Doze", "Doze Profile", "aggressive / default", "aggressive / default"),
    SET_MEDIA_VOLUME("Volumen multimedia (%)", "Media Volume (%)", "0 a 100 (ej. 75)", "0 to 100 (e.g. 75)"),
    RUN_SHELL("Ejecutar comando Shell", "Run Shell Command", "comando (ej. am kill-all)", "command (e.g. am kill-all)");

    fun label(es: Boolean): String = if (es) labelEs else labelEn
    fun hint(es: Boolean): String = if (es) paramHintEs else paramHintEn
}

data class AutomationRule(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val trigger: RuleTriggerType,
    val triggerParam: String,
    val action: RuleActionType,
    val actionParam: String
)

object AutomationRuleManager {
    private const val PREFS = "droidforge_automation_rules"
    private const val KEY_RULES = "rules_json"

    val starterTemplates: List<AutomationRule> = listOf(
        AutomationRule(
            id = "tpl_bat_low",
            name = "Batería ≤ 20% → 60 Hz",
            enabled = true,
            trigger = RuleTriggerType.BATTERY_LOW,
            triggerParam = "20",
            action = RuleActionType.SET_REFRESH_RATE,
            actionParam = "60"
        ),
        AutomationRule(
            id = "tpl_headset_vol",
            name = "Audífonos → Volumen 75%",
            enabled = true,
            trigger = RuleTriggerType.HEADSET_CONNECTED,
            triggerParam = "",
            action = RuleActionType.SET_MEDIA_VOLUME,
            actionParam = "75"
        ),
        AutomationRule(
            id = "tpl_wifi_adguard",
            name = "Wi-Fi Casa → DNS AdGuard",
            enabled = true,
            trigger = RuleTriggerType.WIFI_SSID,
            triggerParam = "MiCasa",
            action = RuleActionType.SET_PRIVATE_DNS,
            actionParam = "adguard"
        ),
        AutomationRule(
            id = "tpl_charge_clean",
            name = "Cargador → Liberar fondo",
            enabled = true,
            trigger = RuleTriggerType.CHARGING_CONNECTED,
            triggerParam = "",
            action = RuleActionType.RUN_SHELL,
            actionParam = "am kill-all"
        )
    )

    fun serialize(rules: List<AutomationRule>): String {
        val arr = JSONArray()
        for (r in rules) {
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("enabled", r.enabled)
                put("trigger", r.trigger.name)
                put("triggerParam", r.triggerParam)
                put("action", r.action.name)
                put("actionParam", r.actionParam)
            })
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<AutomationRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val tr = runCatching { RuleTriggerType.valueOf(o.getString("trigger")) }.getOrNull() ?: return@mapNotNull null
                val ac = runCatching { RuleActionType.valueOf(o.getString("action")) }.getOrNull() ?: return@mapNotNull null
                AutomationRule(
                    id = o.optString("id", "r_$i"),
                    name = o.optString("name", "Rule"),
                    enabled = o.optBoolean("enabled", true),
                    trigger = tr,
                    triggerParam = o.optString("triggerParam"),
                    action = ac,
                    actionParam = o.optString("actionParam")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun getAll(context: Context): List<AutomationRule> =
        deserialize(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_RULES, null))

    fun saveAll(context: Context, rules: List<AutomationRule>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_RULES, serialize(rules)).apply()
    }

    fun matchesTrigger(rule: AutomationRule, trigger: RuleTriggerType, eventValue: String): Boolean {
        if (!rule.enabled || rule.trigger != trigger) return false
        val p = rule.triggerParam.trim()
        return when (trigger) {
            RuleTriggerType.APP_OPENED -> p.isNotEmpty() && eventValue.equals(p, ignoreCase = true)
            RuleTriggerType.BATTERY_LOW -> {
                val threshold = p.toIntOrNull() ?: return false
                val current = eventValue.toIntOrNull() ?: return false
                current in 1..threshold
            }
            RuleTriggerType.CHARGING_CONNECTED, RuleTriggerType.HEADSET_CONNECTED -> true
            RuleTriggerType.WIFI_SSID -> {
                val clean = eventValue.removeSurrounding("\"").trim()
                p.isEmpty() || clean.equals(p, ignoreCase = true)
            }
        }
    }

    fun executeAction(context: Context, rule: AutomationRule): Boolean {
        val param = rule.actionParam.trim()
        return when (rule.action) {
            RuleActionType.SET_REFRESH_RATE -> {
                if (param.equals("auto", ignoreCase = true)) RefreshRateManager.resetRates(context)
                else param.toFloatOrNull()?.let { RefreshRateManager.applyRate(context, it) } ?: false
            }
            RuleActionType.SET_PRIVATE_DNS -> when (param.lowercase(Locale.ROOT)) {
                "off" -> PrivateDnsManager.apply(context, PrivateDnsMode.OFF)
                "auto", "opportunistic" -> PrivateDnsManager.apply(context, PrivateDnsMode.OPPORTUNISTIC)
                "adguard" -> PrivateDnsManager.apply(context, PrivateDnsMode.HOSTNAME, "dns.adguard-dns.com")
                "cloudflare" -> PrivateDnsManager.apply(context, PrivateDnsMode.HOSTNAME, "one.one.one.one")
                "quad9" -> PrivateDnsManager.apply(context, PrivateDnsMode.HOSTNAME, "dns.quad9.net")
                else -> if (PrivateDnsManager.isValidHostname(param)) {
                    PrivateDnsManager.apply(context, PrivateDnsMode.HOSTNAME, param)
                } else false
            }
            RuleActionType.SET_GAME_MODE -> {
                val enable = param.equals("on", ignoreCase = true) || param == "1" || param.equals("true", ignoreCase = true)
                if (enable) GameModeController.enable(context) else GameModeController.disable(context)
            }
            RuleActionType.SET_DOZE_PROFILE -> {
                val preset = BatteryTweaksManager.dozePresets.firstOrNull {
                    it.id.equals(param, ignoreCase = true)
                } ?: BatteryTweaksManager.dozePresets.first()
                BatteryTweaksManager.applyDozePreset(context, preset)
            }
            RuleActionType.SET_MEDIA_VOLUME -> {
                val pct = param.toIntOrNull()?.coerceIn(0, 100) ?: return false
                runCatching {
                    val am = context.getSystemService(AudioManager::class.java) ?: return false
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    val target = ((max * pct) / 100f).roundToInt().coerceIn(0, max)
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                    true
                }.getOrDefault(false)
            }
            RuleActionType.RUN_SHELL -> {
                if (param.isBlank()) false
                else CommandExecutor.execute(arrayOf("sh", "-c", param)).isSuccess
            }
        }
    }

    fun evaluateAndExecute(context: Context, trigger: RuleTriggerType, eventValue: String = ""): Int {
        var fired = 0
        for (rule in getAll(context)) {
            if (matchesTrigger(rule, trigger, eventValue)) {
                if (executeAction(context, rule)) fired++
            }
        }
        return fired
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 2. 1-TAP SYSTEM HEALTH SCORE ("Salud Total" 0–100)
// ═══════════════════════════════════════════════════════════════════════════════

data class HealthCheckItem(
    val id: String,
    val titleEs: String,
    val titleEn: String,
    val detailEs: String,
    val detailEn: String,
    val passed: Boolean,
    val penalty: Int,
    val autoFixable: Boolean
) {
    fun title(es: Boolean): String = if (es) titleEs else titleEn
    fun detail(es: Boolean): String = if (es) detailEs else detailEn
}

data class SystemHealthReport(
    val score: Int,
    val items: List<HealthCheckItem>
) {
    fun grade(es: Boolean): String = when {
        score >= 85 -> if (es) "Excelente" else "Excellent"
        score >= 65 -> if (es) "Bueno" else "Good"
        score >= 45 -> if (es) "Mejorable" else "Needs Tuning"
        else -> if (es) "Atención" else "Attention"
    }
}

object SystemHealthAuditor {

    internal fun computeScore(items: List<HealthCheckItem>): Int {
        val lost = items.filterNot { it.passed }.sumOf { it.penalty }
        return (100 - lost).coerceIn(0, 100)
    }

    fun runAudit(context: Context): SystemHealthReport {
        val items = mutableListOf<HealthCheckItem>()

        // 1. Free RAM check
        val ram = SystemMetricsReader.readFastRamOnly(context)
        val freeRamPct = if (ram.totalRamMb > 0L) ((ram.availRamMb * 100L) / ram.totalRamMb).toInt() else 50
        val ramOk = freeRamPct >= 22
        items.add(
            HealthCheckItem(
                id = "ram",
                titleEs = "Memoria RAM disponible",
                titleEn = "Available RAM",
                detailEs = "${ram.availRamMb} MB libres de ${ram.totalRamMb} MB ($freeRamPct%)",
                detailEn = "${ram.availRamMb} MB free of ${ram.totalRamMb} MB ($freeRamPct%)",
                passed = ramOk,
                penalty = 18,
                autoFixable = true
            )
        )

        // 2. Battery thermal check
        val bat = BatteryHealthManager.readFastLocal(context)
        val tempOk = bat.tempCelsius <= 40.5f
        items.add(
            HealthCheckItem(
                id = "temp",
                titleEs = "Temperatura de batería",
                titleEn = "Battery Thermal Health",
                detailEs = String.format(Locale.US, "%.1f °C (%s)", bat.tempCelsius, if (tempOk) "óptima" else "alta"),
                detailEn = String.format(Locale.US, "%.1f °C (%s)", bat.tempCelsius, if (tempOk) "optimal" else "warm"),
                passed = tempOk,
                penalty = 15,
                autoFixable = false
            )
        )

        // 3. Storage free space check
        val (freeBytes, totalBytes) = StorageAnalyzerManager.quickSummary()
        val freeStoragePct = if (totalBytes > 0L) ((freeBytes * 100L) / totalBytes).toInt() else 50
        val storageOk = freeStoragePct >= 12
        items.add(
            HealthCheckItem(
                id = "storage",
                titleEs = "Espacio de almacenamiento",
                titleEn = "Free Storage Space",
                detailEs = "$freeStoragePct% disponible (${freeBytes / (1024 * 1024)} MB libres)",
                detailEn = "$freeStoragePct% free (${freeBytes / (1024 * 1024)} MB free)",
                passed = storageOk,
                penalty = 17,
                autoFixable = true
            )
        )

        // 4. Encrypted Private DNS check
        val dns = PrivateDnsManager.readState(context)
        val dnsOk = dns.mode != PrivateDnsMode.OFF
        items.add(
            HealthCheckItem(
                id = "dns",
                titleEs = "DNS Privado cifrado (DoT)",
                titleEn = "Encrypted Private DNS (DoT)",
                detailEs = if (dnsOk) "Activo (${dns.specifier.ifBlank { dns.mode.labelEs }})" else "Desactivado (consultas DNS sin cifrar)",
                detailEn = if (dnsOk) "Active (${dns.specifier.ifBlank { dns.mode.labelEn }})" else "Off (unencrypted DNS lookups)",
                passed = dnsOk,
                penalty = 15,
                autoFixable = true
            )
        )

        // 5. User-installed CA certificates audit
        val userCaCount = runCatching {
            File("/data/misc/user/0/cacerts-added").listFiles()?.size ?: 0
        }.getOrDefault(0)
        val caOk = userCaCount == 0
        items.add(
            HealthCheckItem(
                id = "user_ca",
                titleEs = "Certificados CA de usuario",
                titleEn = "User CA Certificates",
                detailEs = if (caOk) "Sin certificados CA de usuario sospechosos" else "$userCaCount certificado(s) CA instalados por usuario",
                detailEn = if (caOk) "No user-installed CA certificates" else "$userCaCount user CA certificate(s) installed",
                passed = caOk,
                penalty = 15,
                autoFixable = false
            )
        )

        // 6. Wireless ADB hygiene check
        val adbWifi = DeveloperOptionsManager.isAdbWifiEnabled(context)
        items.add(
            HealthCheckItem(
                id = "adb_wifi",
                titleEs = "Exposición ADB Inalámbrico",
                titleEn = "Wireless ADB Exposure",
                detailEs = if (!adbWifi) "Desactivado cuando no está en uso" else "ADB Wi-Fi activo (desactívalo en redes públicas)",
                detailEn = if (!adbWifi) "Off when unused" else "ADB Wi-Fi active (disable on public networks)",
                passed = !adbWifi,
                penalty = 10,
                autoFixable = false
            )
        )

        // 7. High-volume bypass & background clean readiness
        val privOk = CommandExecutor.hasPrivilegedAccess(probeRoot = false)
        items.add(
            HealthCheckItem(
                id = "privilege",
                titleEs = "Motor Shizuku / Root",
                titleEn = "Shizuku / Root Backend",
                detailEs = if (privOk) "Conectado y listo para optimización profunda" else "Modo limitado (conecta Shizuku o Root)",
                detailEn = if (privOk) "Connected and ready for deep tweaks" else "Limited mode (connect Shizuku or Root)",
                passed = privOk,
                penalty = 10,
                autoFixable = false
            )
        )

        return SystemHealthReport(score = computeScore(items), items = items)
    }

    fun optimizeAll(context: Context, report: SystemHealthReport): Pair<Int, SystemHealthReport> {
        var fixed = 0
        val failedIds = report.items.filter { !it.passed && it.autoFixable }.map { it.id }.toSet()
        if ("ram" in failedIds || "storage" in failedIds) {
            MaintenanceManager.runQuickClean(context, refreshMedia = false)
            fixed++
        }
        if ("dns" in failedIds) {
            if (PrivateDnsManager.apply(context, PrivateDnsMode.OPPORTUNISTIC)) fixed++
        }
        return fixed to runAudit(context)
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 3. SYSTEM SNAPSHOT ("Antes vs Después" Diff & 1-Tap Revert)
// ═══════════════════════════════════════════════════════════════════════════════

data class SystemSnapshot(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val globalSettings: Map<String, String>,
    val secureSettings: Map<String, String>,
    val systemSettings: Map<String, String>,
    val disabledPackages: Set<String>
)

data class SnapshotDiffItem(
    val scope: String, // "global", "secure", "system", "package"
    val key: String,
    val beforeValue: String,
    val afterValue: String
)

object SystemSnapshotManager {
    private const val PREFS = "droidforge_system_snapshots"
    private const val KEY_LIST = "snapshots_json"

    val trackedGlobalKeys = listOf(
        "window_animation_scale", "transition_animation_scale", "animator_duration_scale",
        "private_dns_mode", "private_dns_specifier", "audio_safe_volume_state",
        "adb_enabled", "adb_wifi_enabled", "always_finish_activities",
        "stay_on_while_plugged_in", "fancy_ime_animations", "activity_manager_constants"
    )
    val trackedSecureKeys = listOf(
        "icon_blacklist", "clock_seconds", "show_rotation_suggestions", "doze_always_on"
    )
    val trackedSystemKeys = listOf(
        "peak_refresh_rate", "min_refresh_rate", "accelerometer_rotation",
        "user_rotation", "show_touches", "pointer_location", "screen_off_timeout"
    )

    fun captureCurrent(context: Context, name: String): SystemSnapshot {
        val cr = context.contentResolver
        val g = trackedGlobalKeys.associateWith { SystemSettingsManager.readGlobalString(cr, it).orEmpty() }
        val sc = trackedSecureKeys.associateWith { SystemSettingsManager.readSecureString(cr, it).orEmpty() }
        val sy = trackedSystemKeys.associateWith {
            runCatching { Settings.System.getString(cr, it) }.getOrNull().orEmpty()
        }
        val disabled = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            CommandExecutor.execute(arrayOf("pm", "list", "packages", "-d")).output
                .lineSequence()
                .map { it.trim().removePrefix("package:") }
                .filter { it.isNotBlank() }
                .toSet()
        } else emptySet()

        return SystemSnapshot(
            id = "snap_${System.currentTimeMillis()}",
            name = name.ifBlank { "Snapshot" },
            createdAtMs = System.currentTimeMillis(),
            globalSettings = g,
            secureSettings = sc,
            systemSettings = sy,
            disabledPackages = disabled
        )
    }

    fun diff(before: SystemSnapshot, after: SystemSnapshot): List<SnapshotDiffItem> {
        val diffs = mutableListOf<SnapshotDiffItem>()
        fun diffMap(scope: String, a: Map<String, String>, b: Map<String, String>) {
            val keys = (a.keys + b.keys).sorted()
            for (k in keys) {
                val va = a[k].orEmpty()
                val vb = b[k].orEmpty()
                if (va != vb) diffs.add(SnapshotDiffItem(scope, k, va.ifBlank { "(null)" }, vb.ifBlank { "(null)" }))
            }
        }
        diffMap("global", before.globalSettings, after.globalSettings)
        diffMap("secure", before.secureSettings, after.secureSettings)
        diffMap("system", before.systemSettings, after.systemSettings)

        val newlyDisabled = (after.disabledPackages - before.disabledPackages).sorted()
        for (p in newlyDisabled) {
            diffs.add(SnapshotDiffItem("package", p, "enabled", "disabled"))
        }
        val newlyEnabled = (before.disabledPackages - after.disabledPackages).sorted()
        for (p in newlyEnabled) {
            diffs.add(SnapshotDiffItem("package", p, "disabled", "enabled"))
        }
        return diffs
    }

    fun revertDiffs(diffs: List<SnapshotDiffItem>): Pair<Boolean, Int> {
        if (diffs.isEmpty() || !CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return false to 0
        val cmds = buildList {
            for (d in diffs) {
                when (d.scope) {
                    "global", "secure", "system" -> {
                        if (d.beforeValue == "(null)" || d.beforeValue.isBlank()) {
                            add(arrayOf("settings", "delete", d.scope, d.key))
                        } else {
                            add(arrayOf("settings", "put", d.scope, d.key, d.beforeValue))
                        }
                    }
                    "package" -> {
                        if (d.beforeValue == "enabled") {
                            add(arrayOf("pm", "enable", d.key))
                        } else {
                            add(arrayOf("pm", "disable-user", "--user", "0", d.key))
                        }
                    }
                }
            }
        }
        val ok = CommandExecutor.executeBatch(cmds).isSuccess
        return ok to cmds.size
    }

    fun serialize(list: List<SystemSnapshot>): String {
        val arr = JSONArray()
        for (s in list) {
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("ts", s.createdAtMs)
                put("g", JSONObject(s.globalSettings))
                put("sc", JSONObject(s.secureSettings))
                put("sy", JSONObject(s.systemSettings))
                put("dp", JSONArray(s.disabledPackages.toList()))
            })
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<SystemSnapshot> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                fun readMap(k: String): Map<String, String> {
                    val m = LinkedHashMap<String, String>()
                    val jo = o.optJSONObject(k) ?: return m
                    val it = jo.keys()
                    while (it.hasNext()) {
                        val key = it.next()
                        m[key] = jo.optString(key)
                    }
                    return m
                }
                val dpArr = o.optJSONArray("dp") ?: JSONArray()
                val dp = (0 until dpArr.length()).mapNotNull { j -> dpArr.optString(j).takeIf { it.isNotBlank() } }.toSet()
                SystemSnapshot(
                    id = o.optString("id", "snap_$i"),
                    name = o.optString("name", "Snapshot"),
                    createdAtMs = o.optLong("ts", 0L),
                    globalSettings = readMap("g"),
                    secureSettings = readMap("sc"),
                    systemSettings = readMap("sy"),
                    disabledPackages = dp
                )
            }
        }.getOrDefault(emptyList())
    }

    fun getAll(context: Context): List<SystemSnapshot> =
        deserialize(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LIST, null))

    fun save(context: Context, snapshot: SystemSnapshot): List<SystemSnapshot> {
        val next = (listOf(snapshot) + getAll(context)).take(10)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LIST, serialize(next)).apply()
        return next
    }

    fun delete(context: Context, id: String): List<SystemSnapshot> {
        val next = getAll(context).filterNot { it.id == id }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LIST, serialize(next)).apply()
        return next
    }
}
