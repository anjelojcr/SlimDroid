package dev.anjelojcr.slimdroid.tools

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import dev.anjelojcr.slimdroid.MainActivity
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

// ═══════════════════════════════════════════════════════════════════════════════
// 1. HIDDEN SETTINGS HUB (Curated Multi-OEM + Full com.android.settings Crawler)
//    Inspired by REA of com.netvor.hiddensettings, com.hidden.settings & procesamos
//    100% offline, zero ads, zero Firebase telemetry, plus Shizuku/Root fallback!
// ═══════════════════════════════════════════════════════════════════════════════

enum class HiddenSettingCategory(val labelEs: String, val labelEn: String) {
    DIAGNOSTICS("Diagnóstico y Radio", "Diagnostics & Radio"),
    OEM("OEM (MIUI/Samsung/OP/MTK)", "OEM (MIUI/Samsung/OP/MTK)"),
    NETWORK("Red, Wi-Fi y DNS", "Network, Wi-Fi & DNS"),
    APPS_SYSTEM("Apps y Servicios", "Apps & Services"),
    DISPLAY_SOUND("Pantalla y Sonido", "Display & Sound"),
    BATTERY_POWER("Batería y Energía", "Battery & Power"),
    PRIVACY_SECURITY("Seguridad y Privacidad", "Security & Privacy"),
    EASTER_EGGS("Extras y Easter Eggs", "Extras & Easter Eggs");

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

data class HiddenTarget(
    val pkg: String? = null,
    val cls: String? = null,
    val action: String? = Intent.ACTION_MAIN
)

data class HiddenSettingEntry(
    val id: String,
    val titleEs: String,
    val titleEn: String,
    val descEs: String,
    val descEn: String,
    val oemTag: String,
    val category: HiddenSettingCategory,
    val targets: List<HiddenTarget>
) {
    fun title(es: Boolean): String = if (es) titleEs else titleEn
    fun desc(es: Boolean): String = if (es) descEs else descEn
}

data class ResolvedHiddenEntry(
    val entry: HiddenSettingEntry,
    val availableDirectly: Boolean,
    val resolvedTarget: HiddenTarget?
)

data class SettingsActivityItem(
    val packageName: String,
    val className: String,
    val label: String,
    val categoryEs: String,
    val categoryEn: String,
    val exported: Boolean,
    val enabled: Boolean
) {
    fun categoryLabel(es: Boolean): String = if (es) categoryEs else categoryEn
}

object HiddenSettingsCatalogManager {
    private const val PREFS_NAME = "hidden_settings_hub_prefs"
    private const val KEY_FAVORITES = "favorite_ids"

    val curatedEntries: List<HiddenSettingEntry> = listOf(
        // ── Diagnostics & Radio ──
        HiddenSettingEntry(
            id = "phone_radio_info",
            titleEs = "Información de Radio (Forzar 4G/5G NR)",
            titleEn = "Phone Radio Info (Force 4G/5G NR)",
            descEs = "Menú *#*#4636#*#*: fija modo LTE/NR Only, VoLTE, ping y señal celular",
            descEn = "*#*#4636#*#* menu: lock LTE/NR Only mode, VoLTE, radio ping & signal",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DIAGNOSTICS,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.RadioInfo", Intent.ACTION_VIEW),
                HiddenTarget("com.android.phone", "com.android.phone.settings.RadioInfo", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.phone.settings.RadioInfo", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.deviceinfo.RadioInfo", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "phone_info_testing",
            titleEs = "Menú Oculto de Pruebas (Testing)",
            titleEn = "Hidden Testing Menu",
            descEs = "Acceso a Info de teléfono, estadísticas de uso e información Wi-Fi",
            descEn = "Gateway to Phone Info, Usage Statistics & Wi-Fi Info",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DIAGNOSTICS,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.TestingSettings", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$TestingSettingsActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "band_mode",
            titleEs = "Selector de Bandas Móviles (BandMode)",
            titleEn = "Cellular Band Mode Selector",
            descEs = "Selecciona bandas de radio GSM / WCDMA / LTE de tu módem",
            descEn = "Choose cellular radio frequency bands for your modem",
            oemTag = "AOSP/MIUI",
            category = HiddenSettingCategory.DIAGNOSTICS,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.BandMode", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.MiuiBandMode", Intent.ACTION_MAIN),
                HiddenTarget("com.android.phone", "com.android.phone.settings.BandMode", Intent.ACTION_MAIN),
                HiddenTarget("com.android.phone", "com.android.phone.settings.MiuiBandMode", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "notification_log",
            titleEs = "Historial Oculto de Notificaciones",
            titleEn = "Hidden Notification Log",
            descEs = "Registro interno de todas las notificaciones (incluso descartadas)",
            descEn = "Internal log of every notification posted or dismissed",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DIAGNOSTICS,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$NotificationStationActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "usage_statistics",
            titleEs = "Estadísticas de Uso Detalladas",
            titleEn = "Detailed Usage Statistics",
            descEs = "Tiempo exacto y último lanzamiento de cada aplicación instalada",
            descEn = "Exact screen time and last launch timestamp of every app",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DIAGNOSTICS,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.UsageStatsActivity", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.UsageStats", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "wifi_info",
            titleEs = "Diagnóstico Wi-Fi (WifiInfo / Status)",
            titleEn = "Wi-Fi Radio Info & Status Test",
            descEs = "API de estado Wi-Fi, configuración guardada y prueba de red",
            descEn = "Internal Wi-Fi API status, config dump & live link test",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DIAGNOSTICS,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.wifi.WifiInfo", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.wifi.WifiStatusTest", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.wifi.WifiAPITest", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "system_ui_tuner",
            titleEs = "SystemUI Tuner (Barra de estado y Demo)",
            titleEn = "SystemUI Tuner (Status Bar & Demo)",
            descEs = "Ajustes ocultos de barra de estado, reloj con segundos y modo demo",
            descEn = "Hidden status bar icon tuner, clock seconds & demo mode",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DIAGNOSTICS,
            targets = listOf(
                HiddenTarget("com.android.systemui", "com.android.systemui.DemoMode", Intent.ACTION_MAIN),
                HiddenTarget("com.android.systemui", "com.android.systemui.tuner.TunerActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "device_info_status",
            titleEs = "Estado de Hardware e Identidad",
            titleEn = "Device Info & Hardware Status",
            descEs = "IMEI, dirección IP, tiempo activo y estado de tarjeta SIM",
            descEn = "IMEI, IP address, uptime and SIM hardware status",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DIAGNOSTICS,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.deviceinfo.Status", Intent.ACTION_MAIN),
                HiddenTarget(null, null, "android.settings.DEVICE_INFO_SETTINGS")
            )
        ),

        // ── OEM Menus (MIUI/HyperOS, Qualcomm, Samsung, OnePlus, MediaTek) ──
        HiddenSettingEntry(
            id = "miui_hardware_testing",
            titleEs = "MIUI / HyperOS CIT (Test Hardware)",
            titleEn = "MIUI / HyperOS CIT Hardware Test",
            descEs = "Menú secreto CIT para calibrar sensores, pantalla, audio y cámaras",
            descEn = "Secret Xiaomi CIT suite for sensors, screen, audio & camera calibration",
            oemTag = "Xiaomi",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.miui.cit", "com.miui.cit.CitLauncherActivity", Intent.ACTION_VIEW),
                HiddenTarget("com.longcheertel.cit", "com.longcheertel.cit.CitMainActivity", Intent.ACTION_VIEW),
                HiddenTarget("com.miui.cit", "com.miui.cit.Home.HomeActivity", Intent.ACTION_VIEW)
            )
        ),
        HiddenSettingEntry(
            id = "qmmi",
            titleEs = "Qualcomm QMMI (Pruebas de Fábrica)",
            titleEn = "Qualcomm QMMI Factory Diagnostics",
            descEs = "Suite de pruebas de fábrica en equipos con chip Snapdragon",
            descEn = "Factory hardware diagnostic suite on Snapdragon devices",
            oemTag = "Snapdragon",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.qualcomm.qti.qmmi", "com.qualcomm.qti.qmmi.framework.MainActivity", Intent.ACTION_MAIN),
                HiddenTarget("com.qualcomm.qti", "com.qualcomm.qti.qmmi", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "factory_kit_testing",
            titleEs = "Factory Kit Testing (Huaqin / ODM)",
            titleEn = "Factory Kit Testing (Huaqin / ODM)",
            descEs = "Centro de control de pruebas de fábrica en equipos ODM",
            descEn = "ODM factory testing control center",
            oemTag = "ODM",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.huaqin.factory", "com.huaqin.factory.ControlCenterActivity", Intent.ACTION_VIEW)
            )
        ),
        HiddenSettingEntry(
            id = "mtk_engineer_mode",
            titleEs = "MediaTek EngineerMode",
            titleEn = "MediaTek EngineerMode",
            descEs = "Menú de ingeniería avanzado para procesadores MediaTek Helio/Dimensity",
            descEn = "Advanced engineering suite for MediaTek Helio & Dimensity SoCs",
            oemTag = "MediaTek",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.mediatek.engineermode", "com.mediatek.engineermode.EngineerMode", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "samsung_service_mode",
            titleEs = "Samsung ServiceMode / HW Test",
            titleEn = "Samsung ServiceMode / HW Module Test",
            descEs = "Menús ocultos de servicio y prueba de módulos en One UI",
            descEn = "Hidden Samsung One UI service mode & hardware module tests",
            oemTag = "Samsung",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.sec.android.app.servicemodeapp", "com.sec.android.app.servicemodeapp.ServiceModeApp", Intent.ACTION_MAIN),
                HiddenTarget("com.sec.android.app.hwmoduletest", "com.sec.android.app.hwmoduletest.HwModuleTest", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "oneplus_camera_features",
            titleEs = "OnePlus Camera Feature Editor",
            titleEn = "OnePlus Camera Feature Editor",
            descEs = "Editor oculto de flags internos de la cámara de OnePlus",
            descEn = "Hidden internal feature flags editor for OnePlus Camera",
            oemTag = "OnePlus",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.oneplus.camera", "com.oneplus.camera.FeatureEditorActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "second_space",
            titleEs = "MIUI Dual Apps / XSpace",
            titleEn = "MIUI Dual Apps / XSpace",
            descEs = "Abre el gestor de apps clonadas oculto en MIUI / HyperOS",
            descEn = "Opens hidden Dual Apps / XSpace settings on MIUI & HyperOS",
            oemTag = "Xiaomi",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.miui.securitycore", "com.miui.xspace.ui.activity.XSpaceSettingActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "miui_power_mode",
            titleEs = "MIUI Modo de Energía / Rendimiento",
            titleEn = "MIUI Power & Performance Mode",
            descEs = "Acceso directo a perfiles de energía ocultos de Xiaomi",
            descEn = "Direct shortcut to hidden Xiaomi power/performance modes",
            oemTag = "Xiaomi",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.fuelgauge.PowerModeSettings", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "miui_system_update",
            titleEs = "Actualizador de Sistema MIUI",
            titleEn = "MIUI / HyperOS System Updater",
            descEs = "Lanza la app interna del actualizador OTA de Xiaomi",
            descEn = "Launches internal Xiaomi OTA system updater",
            oemTag = "Xiaomi",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.android.updater", "com.android.updater.MainActivity", Intent.ACTION_MAIN),
                HiddenTarget("pl.zdunex25.updater", "pl.zdunex25.updater.MainActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "miui_system_settings",
            titleEs = "Ajustes Nativos MIUI",
            titleEn = "MIUI Native Settings",
            descEs = "Abre la actividad raíz MiuiSettings directamente",
            descEn = "Opens root MiuiSettings activity directly",
            oemTag = "Xiaomi",
            category = HiddenSettingCategory.OEM,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.MiuiSettings", Intent.ACTION_MAIN)
            )
        ),

        // ── Network, Wi-Fi & DNS ──
        HiddenSettingEntry(
            id = "private_dns",
            titleEs = "DNS Privado del Sistema",
            titleEn = "System Private DNS Settings",
            descEs = "Abre el panel nativo de DNS privado / red del sistema",
            descEn = "Opens native Android Private DNS / network dashboard",
            oemTag = "AOSP",
            category = HiddenSettingCategory.NETWORK,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.network.PrivateDnsSettingsActivity", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$NetworkDashboardActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "apn_settings",
            titleEs = "Puntos de Acceso (APN)",
            titleEn = "Access Point Names (APN)",
            descEs = "Edita o agrega configuraciones APN de datos móviles",
            descEn = "Edit or add carrier mobile data APN profiles",
            oemTag = "AOSP",
            category = HiddenSettingCategory.NETWORK,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.APN_SETTINGS"),
                HiddenTarget("com.android.settings", "com.android.settings.ApnSettings", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "network_operator",
            titleEs = "Selección Manual de Operador",
            titleEn = "Network Operator Selection",
            descEs = "Escanea y fuerza el registro manual en antenas de operador",
            descEn = "Scan and manually pick carrier radio towers",
            oemTag = "AOSP",
            category = HiddenSettingCategory.NETWORK,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.NETWORK_OPERATOR_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "vpn_settings",
            titleEs = "Configuración VPN",
            titleEn = "VPN Profiles & Always-On",
            descEs = "Gestiona túneles VPN nativos y Kill Switch",
            descEn = "Manage native VPN profiles & Always-On kill switch",
            oemTag = "AOSP",
            category = HiddenSettingCategory.NETWORK,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.VPN_SETTINGS"),
                HiddenTarget("com.android.settings", "com.android.settings.vpn.VpnSettings", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "wifi_ip_settings",
            titleEs = "Ajustes IP Avanzados de Wi-Fi",
            titleEn = "Advanced Wi-Fi IP Settings",
            descEs = "Panel directo de parámetros IP/MAC Wi-Fi",
            descEn = "Direct Wi-Fi IP and advanced network settings",
            oemTag = "AOSP",
            category = HiddenSettingCategory.NETWORK,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.WIFI_IP_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "data_usage",
            titleEs = "Consumo y Restricción de Datos",
            titleEn = "Data Usage & Background Limits",
            descEs = "Resumen de tráfico móvil/Wi-Fi y uso en segundo plano",
            descEn = "Mobile/Wi-Fi traffic summary & background restrictions",
            oemTag = "AOSP",
            category = HiddenSettingCategory.NETWORK,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.DATA_USAGE_SETTINGS"),
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$DataUsageSummaryActivity", Intent.ACTION_VIEW)
            )
        ),
        HiddenSettingEntry(
            id = "nfc_payment",
            titleEs = "Pagos sin Contacto (NFC)",
            titleEn = "Tap & Pay (NFC Payments)",
            descEs = "Configura la app predeterminada de pagos NFC",
            descEn = "Configure default contactless NFC payment app",
            oemTag = "AOSP",
            category = HiddenSettingCategory.NETWORK,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.NFC_PAYMENT_SETTINGS"),
                HiddenTarget("com.android.settings", "com.android.settings.nfc.PaymentDefaultDialog", Intent.ACTION_VIEW)
            )
        ),

        // ── Apps & Services ──
        HiddenSettingEntry(
            id = "running_services",
            titleEs = "Servicios en Ejecución (RAM)",
            titleEn = "Running Services (Live RAM)",
            descEs = "Lista oficial de servicios activos consumiendo RAM en tiempo real",
            descEn = "Official Android list of active background services & RAM usage",
            oemTag = "AOSP",
            category = HiddenSettingCategory.APPS_SYSTEM,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$RunningServicesActivity", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.RunningServices", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$DevRunningServicesActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "manage_applications",
            titleEs = "Gestor Clásico de Apps AOSP",
            titleEn = "Classic AOSP Manage Applications",
            descEs = "Abre el listado nativo de todas las apps (útil si el OEM lo oculta)",
            descEn = "Opens native Android app manager (even when hidden by OEM)",
            oemTag = "AOSP",
            category = HiddenSettingCategory.APPS_SYSTEM,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$ManageApplicationsActivity", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.ManageApplications", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.applications.ManageApplications", Intent.ACTION_MAIN),
                HiddenTarget(null, null, "android.settings.MANAGE_APPLICATIONS_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "default_apps",
            titleEs = "Aplicaciones Predeterminadas",
            titleEn = "Default Apps Manager",
            descEs = "Navegador, launcher, teléfono, SMS y asistente por defecto",
            descEn = "Default browser, home launcher, dialer, SMS & assistant",
            oemTag = "AOSP",
            category = HiddenSettingCategory.APPS_SYSTEM,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.MANAGE_DEFAULT_APPS_SETTINGS"),
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$AdvancedAppsActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "manage_notification",
            titleEs = "Notificaciones por Aplicación",
            titleEn = "Per-App Notification Manager",
            descEs = "Activa o silencia notificaciones de cualquier app",
            descEn = "Enable or silence notifications for any installed app",
            oemTag = "AOSP",
            category = HiddenSettingCategory.APPS_SYSTEM,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$NotificationAppListActivity", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$NotificationAppListSettingsActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "webview_impl",
            titleEs = "Motor WebView del Sistema",
            titleEn = "WebView Implementation",
            descEs = "Cambia el motor WebView (Android System WebView / Chrome / Beta)",
            descEn = "Switch active Android System WebView engine",
            oemTag = "AOSP",
            category = HiddenSettingCategory.APPS_SYSTEM,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.WEBVIEW_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "developer_options",
            titleEs = "Opciones para Desarrolladores",
            titleEn = "Developer Options",
            descEs = "Acceso en 1 toque a Opciones de Desarrollador del sistema",
            descEn = "1-tap jump straight into Android Developer Options",
            oemTag = "AOSP",
            category = HiddenSettingCategory.APPS_SYSTEM,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.APPLICATION_DEVELOPMENT_SETTINGS"),
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$DevelopmentSettingsActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "home_launcher",
            titleEs = "Selector de Launcher (Inicio)",
            titleEn = "Default Home Launcher Picker",
            descEs = "Cambia rápidamente entre lanzadores instalados",
            descEn = "Switch quickly between installed home launchers",
            oemTag = "AOSP",
            category = HiddenSettingCategory.APPS_SYSTEM,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.HOME_SETTINGS")
            )
        ),

        // ── Display & Sound ──
        HiddenSettingEntry(
            id = "refresh_rate",
            titleEs = "Tasa de Refresco Oculta (Hz)",
            titleEn = "Hidden Refresh Rate Selector",
            descEs = "Selector nativo de frecuencia 60/90/120/144 Hz (AOSP/MIUI/Nubia)",
            descEn = "Native 60/90/120/144 Hz selector on AOSP, Xiaomi & Nubia",
            oemTag = "AOSP/MIUI",
            category = HiddenSettingCategory.DISPLAY_SOUND,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$HighRefreshRatesSettingsActivity", Intent.ACTION_MAIN),
                HiddenTarget("com.xiaomi.misettings", "com.xiaomi.misettings.display.RefreshRate.RefreshRateActivity", Intent.ACTION_MAIN),
                HiddenTarget("cn.nubia.factory", "cn.nubia.factory.ChooseFpsActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "display_size",
            titleEs = "Tamaño de Pantalla (ScreenZoom)",
            titleEn = "Display Size / Screen Zoom",
            descEs = "Ajusta la escala visual del sistema nativamente",
            descEn = "Adjust native Android UI display scale / zoom",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DISPLAY_SOUND,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.display.ScreenZoomActivity", Intent.ACTION_MAIN),
                HiddenTarget(null, null, "android.settings.DISPLAY_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "font_type",
            titleEs = "Estilo y Tamaño de Fuente",
            titleEn = "System Font Settings",
            descEs = "Panel oculto de tipografía y fuentes del sistema",
            descEn = "Hidden system font family & typeface selector",
            oemTag = "AOSP/OEM",
            category = HiddenSettingCategory.DISPLAY_SOUND,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$FontSettingsActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "night_display",
            titleEs = "Luz Nocturna (Filtro Azul)",
            titleEn = "Night Display (Blue Light Filter)",
            descEs = "Temperatura cálida y programación de descanso visual",
            descEn = "Warm screen color tint & bedtime schedule",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DISPLAY_SOUND,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.NIGHT_DISPLAY_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "block_visual_disturbance",
            titleEs = "Interrupciones Visuales (No Molestar)",
            titleEn = "DND Visual Interruption Rules",
            descEs = "Oculta avisos emergentes y pantalla encendida en No Molestar",
            descEn = "Block pop-ups & screen wakeups during Do Not Disturb",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DISPLAY_SOUND,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$ZenModeVisualInterruptionSettingsActivity", Intent.ACTION_MAIN),
                HiddenTarget(null, null, "android.settings.ZEN_MODE_PRIORITY_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "cast_screen",
            titleEs = "Transmitir Pantalla (Cast / Miracast)",
            titleEn = "Cast Screen / Wireless Display",
            descEs = "Conecta pantallas inalámbricas Miracast / Chromecast",
            descEn = "Connect to Miracast & Chromecast wireless displays",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DISPLAY_SOUND,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.CAST_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "dream_screensaver",
            titleEs = "Protector de Pantalla (Daydream)",
            titleEn = "Screensaver (Daydream)",
            descEs = "Configura reloj/fotos al cargar el dispositivo",
            descEn = "Configure charging clock or photo screensaver",
            oemTag = "AOSP",
            category = HiddenSettingCategory.DISPLAY_SOUND,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.DREAM_SETTINGS")
            )
        ),

        // ── Battery & Power ──
        HiddenSettingEntry(
            id = "battery_optimization",
            titleEs = "Optimización de Batería (Doze AOSP)",
            titleEn = "Battery Optimization (AOSP Doze)",
            descEs = "Excluye o restringe apps del ahorro Doze nativo de Android",
            descEn = "Whitelist or restrict apps in native Android Doze mode",
            oemTag = "AOSP",
            category = HiddenSettingCategory.BATTERY_POWER,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"),
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$HighPowerApplicationsActivity", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "battery_usage",
            titleEs = "Consumo de Energía Nativo",
            titleEn = "Native Power Usage Summary",
            descEs = "Gráfica de consumo AOSP por app y componente",
            descEn = "AOSP power usage breakdown by app and hardware",
            oemTag = "AOSP",
            category = HiddenSettingCategory.BATTERY_POWER,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.fuelgauge.PowerUsageSummary", Intent.ACTION_MAIN),
                HiddenTarget("com.android.settings", "com.android.settings.BatteryInfo", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "battery_saver",
            titleEs = "Ahorro de Batería Nativo",
            titleEn = "Native Battery Saver",
            descEs = "Configuración y programación del ahorrador AOSP",
            descEn = "Configure & schedule native AOSP battery saver",
            oemTag = "AOSP",
            category = HiddenSettingCategory.BATTERY_POWER,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.BATTERY_SAVER_SETTINGS"),
                HiddenTarget("com.android.settings", "com.android.settings.Settings\$BatterySaverSettingsActivity", Intent.ACTION_MAIN)
            )
        ),

        // ── Privacy & Security ──
        HiddenSettingEntry(
            id = "ads_settings",
            titleEs = "Google Ads y ID de Publicidad",
            titleEn = "Google Ads & Advertising ID",
            descEs = "Restablece o elimina el identificador de anuncios de Google",
            descEn = "Reset or delete your Google Advertising ID",
            oemTag = "GMS",
            category = HiddenSettingCategory.PRIVACY_SECURITY,
            targets = listOf(
                HiddenTarget("com.google.android.gms", "com.google.android.gms.ads.settings.AdsSettingsActivity", Intent.ACTION_MAIN),
                HiddenTarget("com.google.android.gms", "com.google.android.gms.app.settings.GoogleSettingsLink", Intent.ACTION_MAIN)
            )
        ),
        HiddenSettingEntry(
            id = "monitoring_certinfo",
            titleEs = "Certificados CA y Monitoreo de Red",
            titleEn = "Trusted CA & Network Monitoring",
            descEs = "Revisa si existen certificados de usuario interceptando tráfico",
            descEn = "Audit user-installed CA certificates monitoring traffic",
            oemTag = "AOSP",
            category = HiddenSettingCategory.PRIVACY_SECURITY,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.MonitoringCertInfoActivity", Intent.ACTION_VIEW)
            )
        ),
        HiddenSettingEntry(
            id = "special_permissions_overlay",
            titleEs = "Permiso de Superposición (Overlay)",
            titleEn = "Display Over Other Apps Permission",
            descEs = "Controla qué apps pueden dibujar ventanas flotantes",
            descEn = "Control which apps can draw floating windows",
            oemTag = "AOSP",
            category = HiddenSettingCategory.PRIVACY_SECURITY,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.MANAGE_OVERLAY_PERMISSION")
            )
        ),
        HiddenSettingEntry(
            id = "special_permissions_write",
            titleEs = "Modificar Ajustes del Sistema",
            titleEn = "Modify System Settings Permission",
            descEs = "Apps autorizadas a cambiar brillo, tiempo de espera y ajustes",
            descEn = "Apps allowed to modify system settings",
            oemTag = "AOSP",
            category = HiddenSettingCategory.PRIVACY_SECURITY,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.MANAGE_WRITE_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "notification_listener",
            titleEs = "Acceso a Notificaciones (Listeners)",
            titleEn = "Notification Access Listeners",
            descEs = "Audita qué apps leen tus notificaciones (OTP, relojes, etc.)",
            descEn = "Audit apps with permission to read all notifications",
            oemTag = "AOSP",
            category = HiddenSettingCategory.PRIVACY_SECURITY,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "usage_access",
            titleEs = "Acceso a Datos de Uso",
            titleEn = "Usage Access Permissions",
            descEs = "Controla qué apps pueden ver tu historial de uso",
            descEn = "Control which apps can inspect app usage stats",
            oemTag = "AOSP",
            category = HiddenSettingCategory.PRIVACY_SECURITY,
            targets = listOf(
                HiddenTarget(null, null, "android.settings.USAGE_ACCESS_SETTINGS")
            )
        ),
        HiddenSettingEntry(
            id = "icc_lock",
            titleEs = "Bloqueo PIN de Tarjeta SIM",
            titleEn = "SIM Card PIN Lock",
            descEs = "Activa o cambia el PIN de seguridad de tu tarjeta SIM",
            descEn = "Enable or change your SIM card security PIN",
            oemTag = "AOSP",
            category = HiddenSettingCategory.PRIVACY_SECURITY,
            targets = listOf(
                HiddenTarget("com.android.settings", "com.android.settings.IccLockSettings", Intent.ACTION_VIEW)
            )
        ),

        // ── Extras & Easter Eggs ──
        HiddenSettingEntry(
            id = "easter_egg",
            titleEs = "Easter Egg de Android",
            titleEn = "Android Easter Egg",
            descEs = "Lanza el minijuego oculto o DessertCase de tu versión Android",
            descEn = "Launches your Android version's hidden Easter Egg or DessertCase",
            oemTag = "AOSP",
            category = HiddenSettingCategory.EASTER_EGGS,
            targets = listOf(
                HiddenTarget("com.android.egg", "com.android.egg.PlatLogoActivity", Intent.ACTION_MAIN),
                HiddenTarget("com.android.systemui", "com.android.systemui.DessertCase", Intent.ACTION_VIEW),
                HiddenTarget("com.android.egg", "com.android.egg.octo.Ocquarium", Intent.ACTION_VIEW)
            )
        )
    )

    fun getFavorites(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVORITES, emptySet())
            ?.toSet()
            ?: emptySet()

    fun toggleFavorite(context: Context, id: String): Set<String> {
        val current = getFavorites(context).toMutableSet()
        if (!current.add(id)) current.remove(id)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_FAVORITES, current).apply()
        return current
    }

    private fun buildIntent(target: HiddenTarget): Intent {
        val intent = if (!target.action.isNullOrBlank()) Intent(target.action) else Intent(Intent.ACTION_MAIN)
        if (!target.pkg.isNullOrBlank() && !target.cls.isNullOrBlank()) {
            intent.component = ComponentName(target.pkg, target.cls)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return intent
    }

    fun resolveCatalog(context: Context): List<ResolvedHiddenEntry> {
        val pm = context.packageManager
        return curatedEntries.map { entry ->
            var matched: HiddenTarget? = null
            for (t in entry.targets) {
                val resolved = runCatching {
                    pm.resolveActivity(buildIntent(t), PackageManager.MATCH_DEFAULT_ONLY)
                        ?: pm.resolveActivity(buildIntent(t), 0)
                }.getOrNull()
                if (resolved != null) {
                    matched = t
                    break
                }
            }
            ResolvedHiddenEntry(
                entry = entry,
                availableDirectly = matched != null,
                resolvedTarget = matched ?: entry.targets.firstOrNull()
            )
        }
    }

    fun launchEntry(
        context: Context,
        entry: HiddenSettingEntry,
        preferShell: Boolean = false
    ): Pair<Boolean, String> {
        if (!preferShell) {
            for (t in entry.targets) {
                val ok = runCatching {
                    context.startActivity(buildIntent(t))
                    true
                }.getOrDefault(false)
                if (ok) return true to "Intent"
            }
        }
        // Fallback to privileged Shizuku / Root `am start` (can open non-exported hidden activities!)
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            for (t in entry.targets) {
                val args = buildShellStartArgs(t) ?: continue
                val res = CommandExecutor.execute(args)
                if (res.isSuccess && !res.output.contains("Error:", ignoreCase = true) && !res.output.contains("Exception", ignoreCase = true)) {
                    return true to "Shell"
                }
            }
        }
        // Last chance direct try if preferShell failed
        if (preferShell) {
            for (t in entry.targets) {
                val ok = runCatching {
                    context.startActivity(buildIntent(t))
                    true
                }.getOrDefault(false)
                if (ok) return true to "Intent"
            }
        }
        return false to "Unavailable"
    }

    internal fun buildShellStartArgs(target: HiddenTarget): Array<String>? {
        return when {
            !target.pkg.isNullOrBlank() && !target.cls.isNullOrBlank() ->
                arrayOf("am", "start", "-n", "${target.pkg}/${target.cls}")
            !target.action.isNullOrBlank() ->
                arrayOf("am", "start", "-a", target.action)
            else -> null
        }
    }

    fun launchActivityComponent(
        context: Context,
        packageName: String,
        className: String,
        exported: Boolean
    ): Pair<Boolean, String> {
        if (exported) {
            val ok = runCatching {
                val i = Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(packageName, className)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(i)
                true
            }.getOrDefault(false)
            if (ok) return true to "Intent"
        }
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val res = CommandExecutor.execute(arrayOf("am", "start", "-n", "$packageName/$className"))
            if (res.isSuccess && !res.output.contains("Error:", ignoreCase = true) && !res.output.contains("Exception", ignoreCase = true)) {
                return true to "Shell"
            }
        }
        return false to "Blocked"
    }

    internal fun humanizeActivityName(className: String): String {
        val raw = className.substringAfterLast('.')
            .replace("Settings$", "")
            .replace("Activity", "")
            .replace("Dialog", "")
            .replace("$", " ")
            .trim()
        if (raw.isBlank()) return className.substringAfterLast('.')
        return raw.replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), " ").trim()
    }

    internal fun categorizeActivity(className: String, label: String): Pair<String, String> {
        val text = "$className $label".lowercase(Locale.ROOT)
        return when {
            listOf("wifi", "wi-fi", "apn", "hotspot", "vpn", "dns", "bluetooth", "nfc", "radio", "cellular", "network", "sim").any { text.contains(it) } ->
                "Red y Conectividad" to "Network"
            listOf("display", "screen", "refresh", "font", "theme", "night", "dream", "brightness", "color").any { text.contains(it) } ->
                "Pantalla" to "Display"
            listOf("battery", "power", "fuelgauge", "doze", "charging").any { text.contains(it) } ->
                "Batería" to "Battery"
            listOf("notification", "zen", "sound", "volume", "audio").any { text.contains(it) } ->
                "Sonido y Notificaciones" to "Sound & Notify"
            listOf("app", "package", "running", "usage", "service", "manage").any { text.contains(it) } ->
                "Aplicaciones" to "Apps"
            listOf("security", "lock", "crypt", "admin", "fingerprint", "biometric", "cert", "privacy", "permission").any { text.contains(it) } ->
                "Seguridad" to "Security"
            listOf("develop", "debug", "testing", "usb", "adb").any { text.contains(it) } ->
                "Desarrollador" to "Developer"
            else -> "Sistema" to "System"
        }
    }

    fun scanSystemSettingsActivities(
        context: Context,
        includeNonExported: Boolean = false
    ): List<SettingsActivityItem> {
        val pm = context.packageManager
        val flags = PackageManager.GET_ACTIVITIES or PackageManager.MATCH_DISABLED_COMPONENTS
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo("com.android.settings", PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo("com.android.settings", flags)
            }
        }.getOrNull() ?: return emptyList()

        return pkgInfo.activities.orEmpty()
            .filter { info -> info.enabled && (includeNonExported || info.exported) }
            .map { info ->
                val rawLabel = runCatching { info.loadLabel(pm).toString() }.getOrDefault("")
                val cleanCls = humanizeActivityName(info.name)
                val label = if (rawLabel.isNotBlank() && !rawLabel.equals("Settings", ignoreCase = true) && !rawLabel.equals("Ajustes", ignoreCase = true) && !rawLabel.equals("Configuración", ignoreCase = true)) {
                    "$rawLabel ($cleanCls)"
                } else {
                    cleanCls
                }
                val (catEs, catEn) = categorizeActivity(info.name, rawLabel)
                SettingsActivityItem(
                    packageName = info.packageName,
                    className = info.name,
                    label = label,
                    categoryEs = catEs,
                    categoryEn = catEn,
                    exported = info.exported,
                    enabled = info.enabled
                )
            }
            .distinctBy { it.className }
            .sortedBy { it.label.lowercase(Locale.ROOT) }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 2. 1-TAP PRIVATE DNS MANAGER (DNS-over-TLS via Settings.Global)
// ═══════════════════════════════════════════════════════════════════════════════

enum class PrivateDnsMode(val rawValue: String, val labelEs: String, val labelEn: String) {
    OFF("off", "Desactivado", "Off"),
    OPPORTUNISTIC("opportunistic", "Automático", "Automatic"),
    HOSTNAME("hostname", "Personalizado (DoT)", "Hostname (DoT)");

    fun label(es: Boolean): String = if (es) labelEs else labelEn

    companion object {
        fun fromRaw(raw: String?): PrivateDnsMode =
            entries.firstOrNull { it.rawValue.equals(raw?.trim(), ignoreCase = true) } ?: OPPORTUNISTIC
    }
}

data class DnsPreset(
    val id: String,
    val name: String,
    val hostname: String,
    val descEs: String,
    val descEn: String,
    val badge: String
) {
    fun desc(es: Boolean): String = if (es) descEs else descEn
}

data class PrivateDnsState(
    val mode: PrivateDnsMode,
    val specifier: String
)

object PrivateDnsManager {
    private const val KEY_MODE = "private_dns_mode"
    private const val KEY_SPECIFIER = "private_dns_specifier"
    private val HOSTNAME_REGEX = Regex("^[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(\\.[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)+$")

    val presets: List<DnsPreset> = listOf(
        DnsPreset(
            id = "adguard",
            name = "AdGuard DNS",
            hostname = "dns.adguard-dns.com",
            descEs = "Bloquea anuncios, banners y rastreadores en todo el sistema sin VPN",
            descEn = "Blocks ads, banners & trackers system-wide without a VPN",
            badge = "AdBlock"
        ),
        DnsPreset(
            id = "adguard_family",
            name = "AdGuard Family",
            hostname = "family.adguard-dns.com",
            descEs = "Bloquea anuncios, rastreadores y contenido para adultos (SafeSearch)",
            descEn = "Blocks ads, trackers & adult content with SafeSearch",
            badge = "Family"
        ),
        DnsPreset(
            id = "cloudflare",
            name = "Cloudflare 1.1.1.1",
            hostname = "one.one.one.one",
            descEs = "DNS cifrado ultrarrápido de baja latencia con alta privacidad",
            descEn = "Ultra-fast low-latency encrypted DNS with strong privacy",
            badge = "Speed"
        ),
        DnsPreset(
            id = "cloudflare_sec",
            name = "Cloudflare Security",
            hostname = "security.cloudflare-dns.com",
            descEs = "Velocidad de 1.1.1.1 + bloqueo automático de malware y phishing",
            descEn = "1.1.1.1 speed + automatic malware & phishing protection",
            badge = "Security"
        ),
        DnsPreset(
            id = "mullvad_adblock",
            name = "Mullvad Adblock",
            hostname = "adblock.dns.mullvad.net",
            descEs = "Privacidad estricta sin registros (Suecia) + bloqueo de anuncios",
            descEn = "Strict zero-log privacy (Sweden) + ad & tracker blocking",
            badge = "Privacy"
        ),
        DnsPreset(
            id = "quad9",
            name = "Quad9 Security",
            hostname = "dns.quad9.net",
            descEs = "Bloqueo de dominios maliciosos y amenazas, sin registro de IP",
            descEn = "Threat & malware domain blocking with zero IP logging",
            badge = "Security"
        ),
        DnsPreset(
            id = "controld",
            name = "Control D (Ads + Trackers)",
            hostname = "p2.freedns.controld.com",
            descEs = "Filtro agresivo contra telemetría de apps y publicidad móvil",
            descEn = "Aggressive filter against mobile ads & app telemetry",
            badge = "AdBlock"
        ),
        DnsPreset(
            id = "google",
            name = "Google Public DNS",
            hostname = "dns.google",
            descEs = "DNS público global cifrado TLS de alta disponibilidad",
            descEn = "High-availability global encrypted DNS-over-TLS",
            badge = "Standard"
        )
    )

    fun isValidHostname(raw: String): Boolean {
        val h = raw.trim()
        if (h.isEmpty() || h.length > 253) return false
        return HOSTNAME_REGEX.matches(h)
    }

    fun buildApplyScript(mode: PrivateDnsMode, hostname: String?): String? {
        return when (mode) {
            PrivateDnsMode.OFF -> "settings put global $KEY_MODE off"
            PrivateDnsMode.OPPORTUNISTIC -> "settings put global $KEY_MODE opportunistic"
            PrivateDnsMode.HOSTNAME -> {
                val clean = hostname?.trim().orEmpty()
                if (!isValidHostname(clean)) return null
                "settings put global $KEY_SPECIFIER $clean; settings put global $KEY_MODE hostname"
            }
        }
    }

    fun readState(context: Context): PrivateDnsState {
        val modeRaw = SystemSettingsManager.readGlobalString(context.contentResolver, KEY_MODE)
        val spec = SystemSettingsManager.readGlobalString(context.contentResolver, KEY_SPECIFIER).orEmpty()
        return PrivateDnsState(
            mode = PrivateDnsMode.fromRaw(modeRaw),
            specifier = spec
        )
    }

    fun apply(context: Context, mode: PrivateDnsMode, hostname: String? = null): Boolean {
        if (mode == PrivateDnsMode.HOSTNAME) {
            val clean = hostname?.trim().orEmpty()
            if (!isValidHostname(clean)) return false
            val a = SystemSettingsManager.writeGlobalString(context, KEY_SPECIFIER, clean)
            val b = SystemSettingsManager.writeGlobalString(context, KEY_MODE, PrivateDnsMode.HOSTNAME.rawValue)
            return a && b
        }
        return SystemSettingsManager.writeGlobalString(context, KEY_MODE, mode.rawValue)
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 3. INTENT & DEEP LINK TESTER
// ═══════════════════════════════════════════════════════════════════════════════

data class IntentExtraItem(
    val key: String,
    val value: String,
    val type: String = "string" // string, int, boolean, long, float
)

data class IntentSpec(
    val action: String = Intent.ACTION_VIEW,
    val dataUri: String = "",
    val packageName: String = "",
    val className: String = "",
    val category: String = "",
    val extras: List<IntentExtraItem> = emptyList()
)

data class IntentPreset(
    val titleEs: String,
    val titleEn: String,
    val spec: IntentSpec
) {
    fun title(es: Boolean): String = if (es) titleEs else titleEn
}

object IntentTesterManager {
    private const val PREFS_NAME = "intent_tester_prefs"
    private const val KEY_HISTORY = "history_json"

    val presets: List<IntentPreset> = listOf(
        IntentPreset(
            "RadioInfo (*#*#4636#*#*)",
            "RadioInfo (*#*#4636#*#*)",
            IntentSpec(
                action = Intent.ACTION_MAIN,
                packageName = "com.android.settings",
                className = "com.android.settings.RadioInfo"
            )
        ),
        IntentPreset(
            "Opciones Desarrollador",
            "Developer Options",
            IntentSpec(action = "android.settings.APPLICATION_DEVELOPMENT_SETTINGS")
        ),
        IntentPreset(
            "Historial Notificaciones",
            "Notification History",
            IntentSpec(
                action = Intent.ACTION_MAIN,
                packageName = "com.android.settings",
                className = "com.android.settings.Settings\$NotificationStationActivity"
            )
        ),
        IntentPreset(
            "Detalles de App (DroidForge)",
            "App Details (DroidForge)",
            IntentSpec(
                action = "android.settings.APPLICATION_DETAILS_SETTINGS",
                dataUri = "package:dev.anjelojcr.slimdroid"
            )
        ),
        IntentPreset(
            "Deep Link GitHub",
            "GitHub Deep Link",
            IntentSpec(
                action = Intent.ACTION_VIEW,
                dataUri = "https://github.com/anjelojcr/SlimDroid"
            )
        ),
        IntentPreset(
            "Play Store Deep Link",
            "Play Store Deep Link",
            IntentSpec(
                action = Intent.ACTION_VIEW,
                dataUri = "market://details?id=moe.shizuku.privileged.api"
            )
        )
    )

    fun buildAmStartArgs(spec: IntentSpec): Array<String> {
        val args = mutableListOf("am", "start")
        if (spec.action.isNotBlank()) {
            args.add("-a"); args.add(spec.action.trim())
        }
        if (spec.dataUri.isNotBlank()) {
            args.add("-d"); args.add(spec.dataUri.trim())
        }
        if (spec.category.isNotBlank()) {
            args.add("-c"); args.add(spec.category.trim())
        }
        val pkg = spec.packageName.trim()
        val cls = spec.className.trim()
        if (pkg.isNotBlank() && cls.isNotBlank()) {
            args.add("-n"); args.add("$pkg/$cls")
        } else if (pkg.isNotBlank()) {
            args.add("-p"); args.add(pkg)
        }
        for (ex in spec.extras) {
            val k = ex.key.trim()
            if (k.isEmpty()) continue
            val flag = when (ex.type.lowercase(Locale.ROOT)) {
                "int" -> "--ei"
                "boolean", "bool" -> "--ez"
                "long" -> "--el"
                "float" -> "--ef"
                else -> "--es"
            }
            args.add(flag); args.add(k); args.add(ex.value)
        }
        return args.toTypedArray()
    }

    fun formatAdbCommand(spec: IntentSpec): String {
        return "adb shell " + buildAmStartArgs(spec).joinToString(" ") { arg ->
            if (arg.any { it.isWhitespace() || it in setOf('$', '&', ';', '(', ')', '"', '\'') }) {
                "'${arg.replace("'", "'\\''")}'"
            } else {
                arg
            }
        }
    }

    fun buildAndroidIntent(spec: IntentSpec): Intent {
        val intent = Intent()
        if (spec.action.isNotBlank()) intent.action = spec.action.trim()
        if (spec.dataUri.isNotBlank()) intent.data = Uri.parse(spec.dataUri.trim())
        if (spec.category.isNotBlank()) intent.addCategory(spec.category.trim())
        val pkg = spec.packageName.trim()
        val cls = spec.className.trim()
        if (pkg.isNotBlank() && cls.isNotBlank()) {
            intent.component = ComponentName(pkg, cls)
        } else if (pkg.isNotBlank()) {
            intent.setPackage(pkg)
        }
        for (ex in spec.extras) {
            val k = ex.key.trim()
            if (k.isEmpty()) continue
            when (ex.type.lowercase(Locale.ROOT)) {
                "int" -> ex.value.toIntOrNull()?.let { intent.putExtra(k, it) }
                "boolean", "bool" -> intent.putExtra(k, ex.value.equals("true", ignoreCase = true) || ex.value == "1")
                "long" -> ex.value.toLongOrNull()?.let { intent.putExtra(k, it) }
                "float" -> ex.value.toFloatOrNull()?.let { intent.putExtra(k, it) }
                else -> intent.putExtra(k, ex.value)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return intent
    }

    fun launchDirect(context: Context, spec: IntentSpec): Pair<Boolean, String> {
        return try {
            context.startActivity(buildAndroidIntent(spec))
            saveToHistory(context, spec)
            true to "Launched via Android Intent"
        } catch (e: Exception) {
            false to (e.message ?: e.javaClass.simpleName)
        }
    }

    fun launchPrivileged(context: Context, spec: IntentSpec): Pair<Boolean, String> {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            return false to "Requires Shizuku or Root"
        }
        val res = CommandExecutor.execute(buildAmStartArgs(spec))
        val out = res.output.trim().ifBlank { if (res.isSuccess) "OK" else "Exit ${res.exitCode}" }
        val ok = res.isSuccess && !out.contains("Error:", ignoreCase = true) && !out.contains("Exception", ignoreCase = true)
        if (ok) saveToHistory(context, spec)
        return ok to out
    }

    fun getHistory(context: Context): List<IntentSpec> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val extrasArr = obj.optJSONArray("extras") ?: JSONArray()
                val extras = (0 until extrasArr.length()).map { j ->
                    val eo = extrasArr.getJSONObject(j)
                    IntentExtraItem(eo.optString("k"), eo.optString("v"), eo.optString("t", "string"))
                }
                IntentSpec(
                    action = obj.optString("action"),
                    dataUri = obj.optString("data"),
                    packageName = obj.optString("pkg"),
                    className = obj.optString("cls"),
                    category = obj.optString("cat"),
                    extras = extras
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveToHistory(context: Context, spec: IntentSpec) {
        val existing = getHistory(context).filterNot { it == spec }
        val updated = (listOf(spec) + existing).take(12)
        val arr = JSONArray()
        for (item in updated) {
            val obj = JSONObject().apply {
                put("action", item.action)
                put("data", item.dataUri)
                put("pkg", item.packageName)
                put("cls", item.className)
                put("cat", item.category)
                val eArr = JSONArray()
                item.extras.forEach { ex ->
                    eArr.put(JSONObject().apply {
                        put("k", ex.key); put("v", ex.value); put("t", ex.type)
                    })
                }
                put("extras", eArr)
            }
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_HISTORY, arr.toString()).apply()
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 4. HOME SCREEN SHORTCUT PINNER (ShortcutManagerCompat)
// ═══════════════════════════════════════════════════════════════════════════════

object HomeShortcutPinManager {
    const val EXTRA_OPEN_TOOL = "dev.anjelojcr.slimdroid.EXTRA_OPEN_TOOL"
    const val EXTRA_HIDDEN_ID = "dev.anjelojcr.slimdroid.EXTRA_HIDDEN_ID"
    const val EXTRA_HIDDEN_PKG = "dev.anjelojcr.slimdroid.EXTRA_HIDDEN_PKG"
    const val EXTRA_HIDDEN_CLS = "dev.anjelojcr.slimdroid.EXTRA_HIDDEN_CLS"
    const val EXTRA_SHELL_CMD = "dev.anjelojcr.slimdroid.EXTRA_SHELL_CMD"
    const val EXTRA_SHELL_LABEL = "dev.anjelojcr.slimdroid.EXTRA_SHELL_LABEL"

    fun isPinSupported(context: Context): Boolean =
        runCatching { ShortcutManagerCompat.isRequestPinShortcutSupported(context) }.getOrDefault(false)

    fun pinToolShortcut(context: Context, routeName: String, label: String): Boolean {
        if (!isPinSupported(context)) return false
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_OPEN_TOOL, routeName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val info = ShortcutInfoCompat.Builder(context, "df_tool_${routeName.lowercase(Locale.ROOT)}")
            .setShortLabel(label.take(24))
            .setLongLabel(label.take(40))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .build()
        return runCatching { ShortcutManagerCompat.requestPinShortcut(context, info, null) }.getOrDefault(false)
    }

    fun pinHiddenSettingShortcut(context: Context, entry: HiddenSettingEntry, label: String): Boolean {
        if (!isPinSupported(context)) return false
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_HIDDEN_ID, entry.id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val info = ShortcutInfoCompat.Builder(context, "df_hidden_${entry.id}")
            .setShortLabel(label.take(24))
            .setLongLabel(label.take(40))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .build()
        return runCatching { ShortcutManagerCompat.requestPinShortcut(context, info, null) }.getOrDefault(false)
    }

    fun pinSettingsActivityShortcut(context: Context, pkg: String, cls: String, label: String): Boolean {
        if (!isPinSupported(context)) return false
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_HIDDEN_PKG, pkg)
            putExtra(EXTRA_HIDDEN_CLS, cls)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val safeId = "df_act_${cls.hashCode()}"
        val info = ShortcutInfoCompat.Builder(context, safeId)
            .setShortLabel(label.take(24))
            .setLongLabel(label.take(40))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .build()
        return runCatching { ShortcutManagerCompat.requestPinShortcut(context, info, null) }.getOrDefault(false)
    }

    fun pinShellPresetShortcut(context: Context, id: String, label: String, command: String): Boolean {
        if (!isPinSupported(context) || command.isBlank()) return false
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_SHELL_CMD, command)
            putExtra(EXTRA_SHELL_LABEL, label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val info = ShortcutInfoCompat.Builder(context, "df_sh_${id.hashCode()}")
            .setShortLabel(label.take(24))
            .setLongLabel(label.take(40))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .build()
        return runCatching { ShortcutManagerCompat.requestPinShortcut(context, info, null) }.getOrDefault(false)
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 5. AUDIO FREQUENCY & SPEAKER WATER-EJECT ENGINE (Pure Android AudioTrack)
// ═══════════════════════════════════════════════════════════════════════════════

enum class AudioChannelMode(val labelEs: String, val labelEn: String, val leftGain: Float, val rightGain: Float) {
    STEREO("Estéreo (L+R)", "Stereo (L+R)", 1f, 1f),
    LEFT("Solo Izquierdo (L)", "Left Only (L)", 1f, 0f),
    RIGHT("Solo Derecho (R)", "Right Only (R)", 0f, 1f);

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

object AudioToneEngine {
    const val SAMPLE_RATE = 44100

    @Volatile
    var isPlaying: Boolean = false
        private set

    @Volatile
    private var targetFreqHz: Double = 165.0

    @Volatile
    private var sweepMode: Boolean = false

    @Volatile
    private var channelMode: AudioChannelMode = AudioChannelMode.STEREO

    private var workerThread: Thread? = null

    fun generateStereoSinePcm(
        freqHz: Double,
        sampleRate: Int,
        frameCount: Int,
        startPhase: Double,
        leftGain: Float,
        rightGain: Float,
        amplitude: Double = 0.85
    ): Pair<ShortArray, Double> {
        val pcm = ShortArray(frameCount * 2)
        val clampedFreq = freqHz.coerceIn(40.0, 20000.0)
        val phaseInc = (2.0 * PI * clampedFreq) / sampleRate.toDouble()
        var phase = startPhase
        val scale = Short.MAX_VALUE * amplitude.coerceIn(0.0, 1.0)
        for (i in 0 until frameCount) {
            val s = sin(phase) * scale
            pcm[i * 2] = (s * leftGain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            pcm[i * 2 + 1] = (s * rightGain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            phase += phaseInc
            if (phase >= 2.0 * PI) phase -= 2.0 * PI
        }
        return pcm to phase
    }

    fun updateParams(freqHz: Double, sweep: Boolean, channel: AudioChannelMode) {
        targetFreqHz = freqHz.coerceIn(60.0, 16000.0)
        sweepMode = sweep
        channelMode = channel
    }

    fun start(freqHz: Double, sweep: Boolean, channel: AudioChannelMode) {
        updateParams(freqHz, sweep, channel)
        if (isPlaying) return
        isPlaying = true
        workerThread = Thread({
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            if (track == null) {
                isPlaying = false
                return@Thread
            }

            try {
                track.play()
                val chunkFrames = 2048
                var phase = 0.0
                var sweepPhase = 0.0
                while (isPlaying) {
                    val activeFreq = if (sweepMode) {
                        // Classic water-eject sweep oscillating smoothly between 165 Hz and 420 Hz
                        val t = (sin(sweepPhase) + 1.0) * 0.5
                        sweepPhase += 0.14
                        165.0 + t * 255.0
                    } else {
                        targetFreqHz
                    }
                    val ch = channelMode
                    val (pcm, nextPhase) = generateStereoSinePcm(
                        freqHz = activeFreq,
                        sampleRate = SAMPLE_RATE,
                        frameCount = chunkFrames,
                        startPhase = phase,
                        leftGain = ch.leftGain,
                        rightGain = ch.rightGain
                    )
                    phase = nextPhase
                    val written = track.write(pcm, 0, pcm.size)
                    if (written < 0) break
                }
            } catch (_: Throwable) {
                // Clean exit
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
                isPlaying = false
            }
        }, "DroidForgeAudioTone").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        isPlaying = false
        workerThread = null
    }
}
