package dev.anjelojcr.slimdroid.tools

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.PowerManager
import android.view.Display
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONObject

object RefreshRateManager {
    private const val KEY_MIN_REFRESH_RATE = "min_refresh_rate"
    private const val KEY_PEAK_REFRESH_RATE = "peak_refresh_rate"
    private const val PREFS_PER_APP = "per_app_refresh_rate"
    private const val KEY_RULES = "rules_json"

    private fun defaultDisplay(context: Context): Display? {
        val dm = context.getSystemService(DisplayManager::class.java)
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)
    }

    fun getSupportedRates(context: Context): List<Float> {
        val display = defaultDisplay(context) ?: return listOf(60f)
        val rates = display.supportedModes.map { it.refreshRate }
            .distinctBy { it.toInt() }
            .sorted()
        return rates.ifEmpty { listOf(display.refreshRate) }
    }

    fun getActiveRate(context: Context): Float = defaultDisplay(context)?.refreshRate ?: 60f

    fun getMinRate(context: Context): Float? {
        val v = SystemSettingsManager.readSystemFloat(context.contentResolver, KEY_MIN_REFRESH_RATE, -1f)
        return if (v > 0f) v else null
    }

    fun getPeakRate(context: Context): Float? {
        val v = SystemSettingsManager.readSystemFloat(context.contentResolver, KEY_PEAK_REFRESH_RATE, -1f)
        return if (v > 0f) v else null
    }

    fun setMinRate(context: Context, rate: Float?): Boolean =
        SystemSettingsManager.writeSystemFloat(context, KEY_MIN_REFRESH_RATE, rate)

    fun setPeakRate(context: Context, rate: Float?): Boolean =
        SystemSettingsManager.writeSystemFloat(context, KEY_PEAK_REFRESH_RATE, rate)

    fun applyRate(context: Context, rate: Float): Boolean {
        val a = setMinRate(context, rate)
        val b = setPeakRate(context, rate)
        return a && b
    }

    fun resetRates(context: Context): Boolean {
        val a = setMinRate(context, null)
        val b = setPeakRate(context, null)
        return a || b
    }

    fun getPerAppRules(context: Context): Map<String, Float> {
        val raw = context.getSharedPreferences(PREFS_PER_APP, Context.MODE_PRIVATE)
            .getString(KEY_RULES, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = LinkedHashMap<String, Float>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optDouble(k, 60.0).toFloat()
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun setPerAppRule(context: Context, packageName: String, rate: Float?) {
        val current = getPerAppRules(context).toMutableMap()
        if (rate == null) current.remove(packageName) else current[packageName] = rate
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v.toDouble()) }
        context.getSharedPreferences(PREFS_PER_APP, Context.MODE_PRIVATE)
            .edit().putString(KEY_RULES, obj.toString()).apply()
    }
}

object PerAppWidthManager {
    private const val PREFS_NAME = "per_app_width"
    private const val KEY_RULES = "width_rules"

    fun getRules(context: Context): Map<String, Int> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RULES, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = LinkedHashMap<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optInt(k, 411)
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun setRule(context: Context, packageName: String, widthDp: Int?) {
        val current = getRules(context).toMutableMap()
        if (widthDp == null) current.remove(packageName) else current[packageName] = widthDp
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_RULES, obj.toString()).apply()
    }
}

object StatusBarIconsManager {
    private const val ICON_BLACKLIST_KEY = "icon_blacklist"

    data class IconSlot(val key: String, val label: String, val labelEs: String = label) {
        fun displayName(es: Boolean): String = if (es) labelEs else label
    }

    val allSlots: List<IconSlot> = listOf(
        IconSlot("wifi", "Wi-Fi", "Wi-Fi"),
        IconSlot("wifi_standard", "Wi-Fi Standard", "Estándar Wi-Fi"),
        IconSlot("wifi_calling", "Wi-Fi Calling", "Llamadas Wi-Fi"),
        IconSlot("mobile", "Mobile Signal", "Señal móvil"),
        IconSlot("data_connection", "Mobile Data", "Datos móviles"),
        IconSlot("data_saver", "Data Saver", "Ahorro de datos"),
        IconSlot("roaming", "Roaming", "Itinerancia (Roaming)"),
        IconSlot("volte", "VoLTE", "VoLTE"),
        IconSlot("vonr", "VoNR", "VoNR"),
        IconSlot("vowifi", "VoWiFi", "VoWiFi"),
        IconSlot("ims", "IMS", "IMS"),
        IconSlot("internet", "Internet", "Internet"),
        IconSlot("call_strength", "Call Strength", "Señal de llamada"),
        IconSlot("no_calling", "No Calling", "Sin llamadas"),
        IconSlot("cdma_eri", "CDMA ERI", "CDMA ERI"),
        IconSlot("airplane", "Airplane Mode", "Modo avión"),
        IconSlot("bluetooth", "Bluetooth", "Bluetooth"),
        IconSlot("bluetooth_handsfree_battery", "Bluetooth Battery", "Batería Bluetooth"),
        IconSlot("hotspot", "Hotspot", "Zona Wi-Fi (Hotspot)"),
        IconSlot("vpn", "VPN", "VPN"),
        IconSlot("nfc", "NFC", "NFC"),
        IconSlot("cast", "Cast / Screen Mirror", "Transmitir pantalla"),
        IconSlot("connected_display", "External Display", "Pantalla externa"),
        IconSlot("ethernet", "Ethernet", "Ethernet"),
        IconSlot("location", "Location / GPS", "Ubicación / GPS"),
        IconSlot("alarm_clock", "Alarm Clock", "Alarma"),
        IconSlot("clock", "Clock", "Reloj"),
        IconSlot("battery", "Battery", "Batería"),
        IconSlot("volume", "Volume / Vibrate", "Volumen / Vibración"),
        IconSlot("mute", "Mute", "Silencio"),
        IconSlot("zen", "Do Not Disturb (Zen)", "No molestar (Zen)"),
        IconSlot("headset", "Headset", "Auriculares"),
        IconSlot("speakerphone", "Speakerphone", "Altavoz"),
        IconSlot("rotate", "Auto-Rotate", "Rotación automática"),
        IconSlot("screen_record", "Screen Record", "Grabación de pantalla"),
        IconSlot("ime", "Keyboard / IME", "Teclado / IME"),
        IconSlot("managed_profile", "Work Profile", "Perfil de trabajo"),
        IconSlot("secure", "Secure / Lock", "Seguridad / Candado"),
        IconSlot("sensors_off", "Sensors Off", "Sensores desactivados"),
        IconSlot("sync_active", "Sync Active", "Sincronización activa"),
        IconSlot("sync_failing", "Sync Failing", "Error de sincronización"),
        IconSlot("tty", "TTY", "TTY")
    )

    fun getHiddenSlots(context: Context): Set<String> {
        val raw = SystemSettingsManager.readSecureString(context.contentResolver, ICON_BLACKLIST_KEY)
            .orEmpty()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun setHiddenSlots(context: Context, slots: Set<String>): Boolean {
        val value = slots.sorted().joinToString(",")
        return SystemSettingsManager.writeSecureString(context, ICON_BLACKLIST_KEY, value.ifEmpty { null })
    }

    fun setSlotHidden(context: Context, slot: String, hidden: Boolean): Boolean {
        val current = getHiddenSlots(context).toMutableSet()
        if (hidden) current.add(slot) else current.remove(slot)
        return setHiddenSlots(context, current)
    }

    fun hideAll(context: Context): Boolean = setHiddenSlots(context, allSlots.map { it.key }.toSet())

    fun showAll(context: Context): Boolean = setHiddenSlots(context, emptySet())
}

enum class MonetPaletteStyle(val key: String, val label: String, val labelEs: String) {
    TONAL_SPOT("TONAL_SPOT", "Tonal Spot", "Tonal"),
    VIBRANT("VIBRANT", "Vibrant", "Vibrante"),
    EXPRESSIVE("EXPRESSIVE", "Expressive", "Expresivo"),
    SPRITZ("SPRITZ", "Neutral / Spritz", "Neutro / Spritz"),
    RAINBOW("RAINBOW", "Rainbow", "Arcoíris"),
    FRUIT_SALAD("FRUIT_SALAD", "Fruit Salad", "Frutal"),
    MONOCHROMATIC("MONOCHROMATIC", "Monochrome", "Monocromático");

    fun displayLabel(es: Boolean): String = if (es) labelEs else label
}

enum class SystemDarkMode(val cmdValue: String, val label: String, val labelEs: String) {
    AUTO("auto", "Auto", "Automático"),
    LIGHT("no", "Light", "Claro"),
    DARK("yes", "Dark", "Oscuro");

    fun displayLabel(es: Boolean): String = if (es) labelEs else label
}

object SystemColorsManager {
    private const val OVERLAY_SETTING = "theme_customization_overlay_packages"
    private const val CONTRAST_SETTING = "contrast_level"
    private const val ACCENT_COLOR = "android.theme.customization.accent_color"
    private const val SYSTEM_PALETTE = "android.theme.customization.system_palette"
    private const val THEME_STYLE = "android.theme.customization.theme_style"
    private const val COLOR_SOURCE = "android.theme.customization.color_source"
    private const val APPLIED_TIMESTAMP = "_applied_timestamp"
    private const val PREFS_STATE = "system_colors_state"
    private const val KEY_BASELINE = "baseline_overlay"

    val presetColors: List<Pair<String, String>> = listOf(
        "Sky Blue" to "38BDF8",
        "Emerald" to "10B981",
        "Indigo" to "6366F1",
        "Rose" to "F43F5E",
        "Amber" to "F59E0B",
        "Violet" to "8B5CF6",
        "Teal" to "14B8A6",
        "Coral" to "FB7185",
        "Crimson" to "EF4444",
        "Slate" to "64748B"
    )

    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun readOverlayJson(context: Context): JSONObject {
        val raw = SystemSettingsManager.readSecureString(context.contentResolver, OVERLAY_SETTING)
        return runCatching { if (raw.isNullOrBlank()) JSONObject() else JSONObject(raw) }
            .getOrElse { JSONObject() }
    }

    fun getCurrentHex(context: Context): String? {
        val json = readOverlayJson(context)
        return json.optString(SYSTEM_PALETTE).takeIf { it.isNotBlank() }
            ?: json.optString(ACCENT_COLOR).takeIf { it.isNotBlank() }
    }

    fun getCurrentStyle(context: Context): MonetPaletteStyle {
        val style = readOverlayJson(context).optString(THEME_STYLE)
        return MonetPaletteStyle.entries.firstOrNull { it.key == style } ?: MonetPaletteStyle.TONAL_SPOT
    }

    fun applyPalette(context: Context, hexRgb: String, style: MonetPaletteStyle): Boolean {
        val clean = hexRgb.removePrefix("#").uppercase().takeLast(6)
        if (clean.length != 6 || clean.any { it !in "0123456789ABCDEF" }) return false

        val prefs = context.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_BASELINE)) {
            val prev = SystemSettingsManager.readSecureString(context.contentResolver, OVERLAY_SETTING)
            prefs.edit().putString(KEY_BASELINE, prev ?: "").apply()
        }

        val json = readOverlayJson(context)
        json.put(SYSTEM_PALETTE, clean)
        json.put(ACCENT_COLOR, clean)
        json.put(THEME_STYLE, style.key)
        json.put(COLOR_SOURCE, "preset")
        json.put(APPLIED_TIMESTAMP, System.currentTimeMillis())
        return SystemSettingsManager.writeSecureString(context, OVERLAY_SETTING, json.toString())
    }

    fun restoreBaseline(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_BASELINE, null)
        return if (saved.isNullOrBlank()) {
            SystemSettingsManager.writeSecureString(context, OVERLAY_SETTING, null)
        } else {
            SystemSettingsManager.writeSecureString(context, OVERLAY_SETTING, saved)
        }
    }

    fun getContrast(context: Context): Float {
        val raw = SystemSettingsManager.readSecureString(context.contentResolver, CONTRAST_SETTING)
        return raw?.toFloatOrNull() ?: 0f
    }

    fun applyContrast(context: Context, contrast: Float): Boolean {
        val clamped = contrast.coerceIn(-1f, 1f)
        return SystemSettingsManager.writeSecureString(context, CONTRAST_SETTING, clamped.toString())
    }

    fun applyDarkMode(mode: SystemDarkMode): Boolean {
        return CommandExecutor.execute(arrayOf("cmd", "uimode", "night", mode.cmdValue)).isSuccess
    }
}

object AlwaysOnDisplayManager {
    private const val KEY_DOZE_ALWAYS_ON = "doze_always_on"

    fun isEnabled(context: Context): Boolean =
        SystemSettingsManager.readSecureInt(context.contentResolver, KEY_DOZE_ALWAYS_ON, 0) == 1

    fun setEnabled(context: Context, enabled: Boolean): Boolean =
        SystemSettingsManager.writeSecureInt(context, KEY_DOZE_ALWAYS_ON, if (enabled) 1 else 0)
}

object CaffeineManager {
    @Volatile
    private var wakeLock: PowerManager.WakeLock? = null

    fun isActive(): Boolean = wakeLock?.isHeld == true

    @Suppress("DEPRECATION")
    fun toggle(context: Context, timeoutMinutes: Int = 30): Boolean {
        return if (isActive()) {
            stop()
            false
        } else {
            start(context, timeoutMinutes)
            true
        }
    }

    @Suppress("DEPRECATION")
    fun start(context: Context, timeoutMinutes: Int = 30) {
        stop()
        val pm = context.applicationContext.getSystemService(PowerManager::class.java) ?: return
        val wl = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
            "SlimDroid:Caffeine"
        )
        wl.acquire(timeoutMinutes * 60_000L)
        wakeLock = wl
    }

    fun stop() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }
}
