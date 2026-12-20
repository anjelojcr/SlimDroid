package dev.anjelojcr.slimdroid.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.FavoritesManager
import dev.anjelojcr.slimdroid.tools.RotationLock
import dev.anjelojcr.slimdroid.tools.RotationManager
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ToolCategory(
    val titleEn: String,
    val titleEs: String,
    val icon: ImageVector,
    val accent: Color
) {
    APPS("Apps", "Aplicaciones", Icons.Filled.Android, CategoryAccents.Apps),
    APK_TOOLS("APK Tools", "Herramientas de APK", Icons.Filled.InstallMobile, CategoryAccents.Apk),
    SHORTCUTS_AUTO("Shortcuts & Automation", "Accesos directos y automatización", Icons.Filled.AutoAwesome, CategoryAccents.Automation),
    SYSTEM_UI("System UI", "Interfaz del sistema", Icons.Filled.Palette, CategoryAccents.SystemUi),
    DISPLAY_PERF("Display & Performance", "Pantalla y rendimiento", Icons.Filled.Speed, CategoryAccents.Performance),
    DEVICE("Device", "Dispositivo", Icons.Filled.Devices, CategoryAccents.Device),
    CONNECTIVITY("Connectivity", "Conectividad", Icons.Filled.Wifi, CategoryAccents.Connectivity),
    QUICK_TWEAKS("System Tweaks & Settings", "Ajustes rápidos del sistema", Icons.Filled.Tune, CategoryAccents.QuickTweaks);

    fun title(es: Boolean): String = if (es) titleEs else titleEn
}

enum class ToolRoute(
    val titleEn: String,
    val titleEs: String,
    val subtitleEn: String,
    val subtitleEs: String,
    val category: ToolCategory,
    val icon: ImageVector
) {
    // 1. Aplicaciones (9)
    ACTIVITY_LAUNCHER(
        "Activity Manager", "Administrador de actividades",
        "Inspect & launch exported or hidden app activities", "Explora y abre actividades exportadas u ocultas",
        ToolCategory.APPS, Icons.Filled.AppShortcut
    ),
    COMPILE_BOOSTER(
        "App Compiler (ART)", "Compilador de apps",
        "AOT dex2oat compilation for faster launches", "Compilación ART dex2oat para abrir apps más rápido",
        ToolCategory.APPS, Icons.Filled.Bolt
    ),
    DEBLOATER(
        "Debloater", "Debloater",
        "Remove or disable bloatware (even disabled apps)", "Elimina o desactiva bloatware (incluso desactivadas)",
        ToolCategory.APPS, Icons.Filled.DeleteSweep
    ),
    PERMISSIONS(
        "Auto Permission Disabler", "Desactivador automático de permisos",
        "Grant, revoke & auto-revoke dangerous permissions", "Concede, revoca y autorevoca permisos peligrosos",
        ToolCategory.APPS, Icons.Filled.Security
    ),
    AUTO_FORCE_STOP(
        "Auto Force-Stop", "Detención forzada automática",
        "Force-stop background apps & manage exclusions", "Cierra apps en segundo plano y gestiona exclusiones",
        ToolCategory.APPS, Icons.Filled.StopCircle
    ),
    STANDBY_BUCKETS(
        "App Standby Buckets", "Grupo de espera de apps",
        "Assign Active, Frequent, Rare or Restricted bucket", "Asigna grupos Activa, Frecuente, Poco usada o Restringida",
        ToolCategory.APPS, Icons.Filled.HourglassBottom
    ),
    ACTIVITY_HISTORY(
        "Activity History", "Historial de actividad",
        "Screen time charts & recent activity timeline", "Gráficos de tiempo de uso e historial de actividades",
        ToolCategory.APPS, Icons.Filled.History
    ),
    DATA_LIMITS(
        "Data Limits", "Límite de datos",
        "Global Data Saver & block background data per app", "Ahorro de datos global y bloqueo en segundo plano por app",
        ToolCategory.APPS, Icons.Filled.DataUsage
    ),
    APP_OPS(
        "App Operations (AppOps)", "Operaciones de apps",
        "Allow, ignore or deny hidden AppOps permissions", "Permite, ignora o niega operaciones internas AppOps",
        ToolCategory.APPS, Icons.Filled.Build
    ),
    APP_FREEZER(
        "App Freezer", "Congelador de apps",
        "Freeze heavy apps & pin auto-refreeze shortcuts", "Congela apps pesadas y crea accesos que recongelan al salir",
        ToolCategory.APPS, Icons.Filled.AcUnit
    ),
    APP_AUTOSTART(
        "Boot Auto-Start Manager", "Gestor de autoarranque",
        "Block apps from launching on boot (BOOT_COMPLETED)", "Bloquea apps que arrancan solas al encender Android",
        ToolCategory.APPS, Icons.Filled.PowerSettingsNew
    ),
    INTENT_TESTER(
        "Intent & Deep Link Tester", "Probador de Intents y Deep Links",
        "Craft & fire Android Intents, URIs, extras & am start", "Construye y ejecuta Intents, URIs, extras y comandos am start",
        ToolCategory.APPS, Icons.Filled.Terminal
    ),

    // 2. Herramientas de APK (4)
    APK_ICON_CHANGER(
        "APK Icon Changer", "Cambiador de icono de APK",
        "Customize icon & label or export patched APK", "Personaliza icono/nombre o exporta APK parcheado",
        ToolCategory.APK_TOOLS, Icons.Filled.Image
    ),
    APK_EXTRACTOR(
        "APK Extractor", "Extractor de APK",
        "Export installed .apk or split .apks bundles", "Extrae .apk individuales o paquetes divididos .apks",
        ToolCategory.APK_TOOLS, Icons.Filled.Download
    ),
    APK_INSTALLER(
        "APK Installer", "Instalador de APK",
        "Silent shell install (.apk/.apks) with flags", "Instalación silenciosa por shell con -r, -d, -g y SDK bypass",
        ToolCategory.APK_TOOLS, Icons.Filled.InstallMobile
    ),
    APK_PRE_SCANNER(
        "Pre-Install APK Scanner", "Escáner Pre-Instalación APK",
        "Check CPU ABI, signature match, downgrade, trackers & SHA before install", "Revisa ABI, conflicto de firma, downgrade, trackers y SHA antes de instalar",
        ToolCategory.APK_TOOLS, Icons.Filled.Security
    ),
    APP_DEEP_INSPECTOR(
        "App, Manifest & DEX Inspector", "Inspector APK / Manifest / DEX",
        "Decoded AXML Manifest, DEX classes, Packer detector, X.509 & .so", "Manifest XML real, clases DEX, detector Packer, X.509 y .so",
        ToolCategory.APK_TOOLS, Icons.Filled.Apps
    ),
    APP_BACKUP(
        "Apps Backup & Restore", "Respaldo y restauración de apps",
        "Export user APKs + permissions JSON & restore in 1 tap", "Exporta APKs + permisos en JSON y restaura en 1 toque",
        ToolCategory.APK_TOOLS, Icons.Filled.Backup
    ),

    // 3. Accesos directos y automatización (11)
    AUTOMATION_RULES(
        "Rule Automation (If-X-Then-Y)", "Automatización (Si X → Haz Y)",
        "Auto-trigger Hz, DNS, volume or shell on app/battery/Wi-Fi/BT", "Dispara Hz, DNS, volumen o shell por app, batería, Wi-Fi o BT",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.AutoAwesome
    ),
    HIDDEN_SETTINGS(
        "Hidden Settings Hub", "Ajustes Ocultos (Hidden Settings)",
        "48+ secret AOSP/MIUI/Samsung/OnePlus menus & Settings browser", "48+ menús secretos AOSP/MIUI/Samsung/OnePlus y crawler de Settings",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.SettingsSuggest
    ),
    SHORTCUTS(
        "Shortcuts & Home Pins", "Accesos directos y escritorio",
        "Pin DroidForge tools to Home Screen & quick launchers", "Ancla herramientas al escritorio y accesos rápidos del sistema",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.AppShortcut
    ),
    SCREENSHOTS(
        "Screenshot Actions", "Acciones de captura",
        "Capture via shell, share & clean recent screenshots", "Captura por shell, comparte y limpia capturas recientes",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.Screenshot
    ),
    LIVE_ACTIVITY(
        "Live Updates", "Actualizaciones en vivo",
        "Real-time floating monitor of active Activity", "Monitor flotante en vivo de la actividad actual en pantalla",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.NotificationsActive
    ),
    OTP_COPIER(
        "OTP Auto-Copier", "Copiador de OTP",
        "Auto-detect & copy 2FA codes from notifications", "Detecta y copia códigos 2FA de las notificaciones",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.Password
    ),
    SAVE_TO_DEVICE(
        "Save to Device", "Guardar en el dispositivo",
        "Save shared files & text to your chosen folder", "Guarda archivos y texto compartido en tu carpeta destino",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.SaveAlt
    ),
    BUTTON_REMAPPER(
        "Button Remapper", "Reasignar botones",
        "Custom Power/Volume actions & shell commands", "Acciones para encendido/volumen y comandos Shell",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.PowerSettingsNew
    ),
    LINK_CLEANER(
        "Link Cleaner", "Limpiador de enlaces",
        "Strip UTM trackers & expand short links", "Elimina rastreadores UTM y expande enlaces acortados",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.Link
    ),
    WHATSAPP_CLEANER(
        "WhatsApp Cleaner", "Limpiador de WhatsApp",
        "Scan & reclaim WhatsApp / Business media space", "Escanea y limpia archivos multimedia de WA y Business",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.CleaningServices
    ),
    NOTIFY_HUB(
        "Notification Hub", "Centro de notificaciones",
        "Rules, screen color flash, torch flash & log", "Reglas, flash en pantalla/linterna, ignorar e historial",
        ToolCategory.SHORTCUTS_AUTO, Icons.Filled.NotificationsActive
    ),

    // 4. Interfaz del sistema (6)
    STATUS_BAR_ICONS(
        "Status Bar Icon Manager", "Administrador de iconos de la barra de estado",
        "Hide or show 41 system status bar icon slots", "Oculta o muestra 41 iconos de la barra de estado",
        ToolCategory.SYSTEM_UI, Icons.Filled.VisibilityOff
    ),
    SETTINGS_DATABASE(
        "Settings Database", "Base de datos de ajustes",
        "Browse, edit & add System, Secure and Global keys", "Explora, edita y crea claves en System, Secure y Global",
        ToolCategory.SYSTEM_UI, Icons.Filled.Storage
    ),
    SYSTEM_COLORS(
        "System Colors", "Colores del sistema",
        "Monet hex accent, 7 palette styles, contrast & theme", "Acento Monet hex, 7 estilos, contraste y modo oscuro",
        ToolCategory.SYSTEM_UI, Icons.Filled.Palette
    ),
    HOME_CUSTOMIZER(
        "Customize Home & Theme", "Personalizar Inicio y Tema",
        "Wallpaper, 8 color palettes, reorder blocks & pin apps on Home", "Fondo de galería, 8 paletas, orden de bloques y apps en Inicio",
        ToolCategory.SYSTEM_UI, Icons.Filled.Palette
    ),
    QS_TILES(
        "Quick Settings Tiles", "Mosaicos de ajustes rápidos",
        "Configure all 12 built-in Quick Settings tiles", "Configura los 12 mosaicos integrados de DroidForge",
        ToolCategory.SYSTEM_UI, Icons.Filled.DashboardCustomize
    ),
    CARRIER_NAME(
        "Carrier Name", "Nombre del operador",
        "SIM/network diagnostics & custom carrier label", "Diagnóstico SIM/red y etiqueta personalizada",
        ToolCategory.SYSTEM_UI, Icons.Filled.SimCard
    ),
    ALARM_REVEALER(
        "Alarm Revealer", "Revelador de alarma",
        "Inspect next alarm & scheduled system wakeups", "Muestra la próxima alarma y despertares del sistema",
        ToolCategory.SYSTEM_UI, Icons.Filled.Alarm
    ),
    LAYOUT_INSPECTOR(
        "UI Layout Inspector", "Inspector de Layout UI",
        "Interactive View wireframe, IDs, dp/px bounds & XML export", "Mapa interactivo de vistas, IDs, medidas dp/px y XML",
        ToolCategory.SYSTEM_UI, Icons.Filled.Layers
    ),
    COLOR_PICKER(
        "Screen Color Picker", "Selector de Color en Pantalla",
        "9x pixel loupe: HEX, ARGB, RGB, CMYK, HSL & coordinates", "Lupa 9x de píxeles: HEX, ARGB, RGB, CMYK, HSL y px/dp",
        ToolCategory.SYSTEM_UI, Icons.Filled.Colorize
    ),
    DESIGN_TOOLS(
        "Grid Guides, Ruler & Fonts", "Guías, Regla y Fuentes",
        "Floating dp grid overlay, DP↔PX converter & SP font measurer", "Cuadrícula dp flotante, regla, conversor DP/PX y fuentes SP",
        ToolCategory.SYSTEM_UI, Icons.Filled.GridOn
    ),
    SCREEN_TEXT_COPY(
        "Universal Screen Text Copy", "Copiar Texto de Pantalla",
        "Extract & copy text from any screen (even locked apps)", "Extrae y copia texto de cualquier app aunque bloquee copiar",
        ToolCategory.SYSTEM_UI, Icons.Filled.TextFields
    ),
    DEV_UTILITY_LAB(
        "Developer Utility Lab", "Laboratorio Dev (JSON/Hash/prop)",
        "JSON formatter, MD5/SHA/Base64, Multiline & getprop/VM", "Formateador JSON, MD5/SHA/Base64, Multilínea y getprop/VM",
        ToolCategory.DEVICE, Icons.Filled.DataObject
    ),

    // 5. Pantalla y rendimiento (7)
    GRAPHICS_HWUI(
        "HWUI Tweaks", "Ajuste de HWUI",
        "SkiaGL/Vulkan renderer, texture cache & HW overlays", "Renderizador SkiaGL/Vulkan, caché de texturas y overlays HW",
        ToolCategory.DISPLAY_PERF, Icons.Filled.Tune
    ),
    GRAPHICS_API_OVERRIDE(
        "Graphics API Override", "Anulación de API gráfica",
        "Force ANGLE or Native OpenGL driver per app", "Fuerza driver ANGLE o Nativo de forma individual por app",
        ToolCategory.DISPLAY_PERF, Icons.Filled.Palette
    ),
    APP_THREADING(
        "Per-App Threading", "Hilos por app",
        "CPU cluster topology, core affinity & priority", "Topología CPU, fijado a núcleos grandes y prioridad",
        ToolCategory.DISPLAY_PERF, Icons.Filled.Memory
    ),
    REFRESH_RATE(
        "Refresh Rate", "Tasa de refresco",
        "Lock screen Hz, adaptive reset & per-app Hz", "Fijar Hz de pantalla, modo adaptativo y Hz por app",
        ToolCategory.DISPLAY_PERF, Icons.Filled.Speed
    ),
    PER_APP_WIDTH(
        "Per-App DPI Width", "Ancho DPI por app",
        "Custom smallest width (dp) per package", "Ancho mínimo personalizado (dp) por aplicación",
        ToolCategory.DISPLAY_PERF, Icons.Filled.Tune
    ),
    GAME_MODE(
        "Game Mode", "Modo Juego",
        "Max Hz, 96MB HWUI cache, RAM boost & exclusions", "Máximos Hz, caché 96 MB, liberar RAM y exclusiones",
        ToolCategory.DISPLAY_PERF, Icons.Filled.SportsEsports
    ),
    OPTIMIZER(
        "System Meter & RAM", "Monitor de sistema y RAM",
        "Live CPU/RAM/thermal meter & floating overlay", "Monitor en vivo CPU/RAM/temperatura y overlay flotante",
        ToolCategory.DISPLAY_PERF, Icons.Filled.Memory
    ),
    PROCESS_MONITOR(
        "Live Process Monitor", "Monitor de procesos en vivo",
        "Real-time CPU & RAM per process with 1-tap stop", "Uso en vivo de CPU y RAM por proceso con detención en 1 toque",
        ToolCategory.DISPLAY_PERF, Icons.Filled.Speed
    ),
    RAM_ANALYZER(
        "Deep RAM Analyzer", "Analizador profundo de RAM",
        "See why RAM is used (Kernel, OS, Cache) & top MB apps", "Ve en qué se van tus GB de RAM y qué apps consumen más MB",
        ToolCategory.DISPLAY_PERF, Icons.Filled.Memory
    ),
    LOGCAT_VIEWER(
        "Live Logcat Viewer", "Visor Logcat en vivo",
        "Real-time Android system logs with priority filters", "Logs del sistema Android en tiempo real con filtros E/W/I/D",
        ToolCategory.DISPLAY_PERF, Icons.Filled.BugReport
    ),
    WAKELOCK_MONITOR(
        "Wakelocks & Standby Drain", "Wakelocks y drenaje en reposo",
        "See which apps or kernel locks keep your device awake", "Ve qué apps o procesos del kernel impiden dormir al teléfono",
        ToolCategory.DISPLAY_PERF, Icons.Filled.BatteryAlert
    ),

    // 6. Dispositivo (6)
    SYSTEM_DOCTOR(
        "System Error Doctor", "Doctor de Errores y Fallos",
        "Why apps/APKs crash, touch freezes, overlays & kernel faults", "Explica por qué falla un APK, app, táctil o error del sistema",
        ToolCategory.DEVICE, Icons.Filled.MedicalServices
    ),
    HEALTH_SCORE(
        "1-Tap System Health Score", "Salud Total (Score 0–100)",
        "Audit RAM, thermals, storage, DNS, CA certs & fix in 1 tap", "Audita RAM, temperatura, DNS, certificados CA y optimiza en 1 toque",
        ToolCategory.DEVICE, Icons.Filled.HealthAndSafety
    ),
    SENSORS_MONITOR(
        "Live Sensors & Compass", "Sensores en vivo y Brújula",
        "3-axis Java Canvas waveform, compass, level & sensor list", "Gráfica 3 ejes Canvas, brújula, nivel e inventario de sensores",
        ToolCategory.DEVICE, Icons.Filled.Sensors
    ),
    DEVICE_CHECK(
        "Device Check", "Revisión del dispositivo",
        "Hardware specs, security status & interactive tests", "Diagnóstico hardware, seguridad y pruebas interactivas",
        ToolCategory.DEVICE, Icons.Filled.MonitorHeart
    ),
    STORAGE_ANALYZER(
        "Storage & Heavy Files", "Almacenamiento y archivos pesados",
        "Find largest folders, >20 MB files & old APK installers", "Detecta carpetas pesadas, archivos >20 MB y APKs viejos",
        ToolCategory.DEVICE, Icons.Filled.Storage
    ),
    AUDIO_DISPLAY_TEST(
        "Speaker Water-Eject, OLED & Touch", "Altavoz (Agua Hz), OLED y Táctil",
        "165–420 Hz water eject sweep, OLED burn-in & multi-touch test", "Expulsión de agua 165–420 Hz, test OLED/píxeles y Multi-Touch",
        ToolCategory.DEVICE, Icons.Filled.GraphicEq
    ),
    PRIVACY_AUDITOR(
        "Privacy Access Auditor", "Auditor de Privacidad",
        "On-demand Camera, Mic, GPS & Clipboard AppOps history + 1-tap revoke", "Historial AppOps bajo demanda de Cámara, Mic, GPS y Portapapeles + revocar",
        ToolCategory.DEVICE, Icons.Filled.PrivacyTip
    ),
    HARDWARE_BENCHMARK(
        "Storage, Mic & Haptics Lab", "Benchmark Memoria, Mic y Háptico",
        "On-demand UFS/eMMC MB/s speed, live mic dB meter & vibration test", "Velocidad real UFS/eMMC (MB/s), medidor de micrófono dB y vibración",
        ToolCategory.DEVICE, Icons.Filled.Speed
    ),
    BATTERY_HISTORY(
        "Battery & Thermal History", "Historial de Batería y Temperatura",
        "Zero-background dual chart via batterystats & foreground snapshots", "Gráfica dual sin 2do plano vía batterystats y muestras locales",
        ToolCategory.DEVICE, Icons.Filled.BatteryChargingFull
    ),

    // 7. Conectividad (6)
    PRIVATE_DNS(
        "1-Tap Private DNS (DoT)", "DNS Privado (1-Tap DoT)",
        "AdGuard AdBlock, Cloudflare, Quad9, Mullvad & custom NextDNS", "AdGuard AdBlock, Cloudflare, Quad9, Mullvad o NextDNS en 1 toque",
        ToolCategory.CONNECTIVITY, Icons.Filled.Dns
    ),
    LAN_SCANNER(
        "Local LAN Device Scanner", "Escáner de red local (LAN)",
        "Find devices on your Wi-Fi with IP, MAC, OUI vendor & ping", "Ve los equipos en tu propio Wi-Fi con IP, MAC, marca OUI y ping",
        ToolCategory.CONNECTIVITY, Icons.Filled.Router
    ),
    LOCAL_WEB_PANEL(
        "Local LAN Web Panel (PC)", "Panel Web Local (Control PC)",
        "Temporary PIN-protected Wi-Fi dashboard (auto-stops on exit, 0 BG)", "Panel temporal por Wi-Fi con PIN 6 dígitos (se apaga al salir, 0 en 2do plano)",
        ToolCategory.CONNECTIVITY, Icons.Filled.Laptop
    ),
    APP_FIREWALL(
        "No-VPN Firewall", "Firewall sin VPN",
        "Block per-app internet via NetPolicy & Root iptables", "Bloquea internet por app vía NetPolicy / iptables sin VPN",
        ToolCategory.CONNECTIVITY, Icons.Filled.Shield
    ),
    HOTSPOT(
        "Hotspot Manager", "Administrador de hotspot",
        "Connected clients & tethering diagnostics", "Clientes conectados y diagnóstico de zona Wi-Fi",
        ToolCategory.CONNECTIVITY, Icons.Filled.WifiTethering
    ),
    WIFI_ANALYZER(
        "Wi-Fi Analyzer & Evil Twin Audit", "Analizador de Wi-Fi y Evil Twin",
        "Live dBm scanner, OUI router vendor & passive Rogue AP audit", "Escáner dBm, marca del router (OUI) y auditoría pasiva Evil Twin",
        ToolCategory.CONNECTIVITY, Icons.Filled.WifiFind
    ),
    WIFI_PASSWORDS(
        "Wi-Fi Password Manager", "Gestor de contraseña Wi-Fi",
        "View saved Wi-Fi passwords & share via QR code", "Ver contraseñas Wi-Fi guardadas y compartir por QR",
        ToolCategory.CONNECTIVITY, Icons.Filled.Wifi
    ),
    NFC_TOOLS(
        "NFC Tools", "Herramientas NFC",
        "Read UID/NDEF tags & write Text/URL payloads", "Lee etiquetas UID/NDEF y escribe texto o enlaces URL",
        ToolCategory.CONNECTIVITY, Icons.Filled.Nfc
    ),

    // 8. Ajustes avanzados y respaldo
    SYSTEM_SNAPSHOT(
        "System Snapshot (Before/After)", "Snapshot Antes/Después + Revertir",
        "Capture settings/packages diff & revert tweaks in 1 tap", "Guarda foto de ajustes/apps, mira el diff y revierte en 1 toque",
        ToolCategory.QUICK_TWEAKS, Icons.Filled.CameraAlt
    ),
    DEVELOPER(
        "All Developer Options", "Opciones de desarrollador",
        "15+ instant system & debugging toggles", "Más de 15 interruptores rápidos de depuración y sistema",
        ToolCategory.QUICK_TWEAKS, Icons.Filled.Code
    ),
    SETTINGS_BACKUP(
        "Settings, Language & Backup", "Ajustes, idioma y respaldo",
        "Updates, Spanish/English, AMOLED, JSON & reset", "Actualizaciones, idioma, AMOLED, respaldo JSON y reset",
        ToolCategory.QUICK_TWEAKS, Icons.Filled.Settings
    );

    fun title(es: Boolean): String = if (es) titleEs else titleEn
    fun subtitle(es: Boolean): String = if (es) subtitleEs else subtitleEn
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsHubScreen(
    onOpenTool: (ToolRoute) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ToolCategory?>(null) }
    var favorites by remember { mutableStateOf(FavoritesManager.getFavoriteNames(context)) }

    // Live states for the 6 Quick System Tweaks requested by the user (loaded off main thread)
    var disableImeAnim by remember { mutableStateOf(false) }
    var disableRotSuggest by remember { mutableStateOf(false) }
    var disableHighVol by remember { mutableStateOf(false) }
    var showLockRotationDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            disableImeAnim = DeveloperOptionsManager.isFancyImeDisabled(context)
            disableRotSuggest = DeveloperOptionsManager.isRotationSuggestionsDisabled(context)
            disableHighVol = DeveloperOptionsManager.isHighVolumeWarningDisabled(context)
        }
    }

    val grouped = remember(query, selectedCategory, es) {
        ToolRoute.entries
            .filter { tool ->
                (selectedCategory == null || tool.category == selectedCategory) &&
                    (query.isBlank() ||
                        tool.title(es).contains(query, true) ||
                        tool.subtitle(es).contains(query, true) ||
                        tool.category.title(es).contains(query, true) ||
                        tool.titleEn.contains(query, true))
            }
            .groupBy { it.category }
    }

    val showQuickTweaksBlock = (selectedCategory == null || selectedCategory == ToolCategory.QUICK_TWEAKS) &&
        (query.isBlank() || listOf("rotacion", "rotation", "teclado", "keyboard", "volumen", "volume", "systemui", "ajustes").any { query.contains(it, true) || it.contains(query, true) })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Limpiar", "Clear"))
                        }
                    }
                },
                placeholder = { Text(tr("Buscar entre todas las herramientas…", "Search all 40+ toolbox utilities…")) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(tr("Todas", "All")) }
                )
                ToolCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.title(es)) },
                        leadingIcon = { Icon(cat.icon, null, Modifier.size(16.dp)) }
                    )
                }
            }
        }

        // Render categories in exact order
        ToolCategory.entries.forEach { category ->
            val toolsInCat = grouped[category].orEmpty()
            val includeQuick = category == ToolCategory.QUICK_TWEAKS && showQuickTweaksBlock
            if (toolsInCat.isEmpty() && !includeQuick) return@forEach

            item(key = "cat_${category.name}") {
                SectionHeader(
                    title = category.title(es),
                    icon = category.icon,
                    accent = category.accent,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (includeQuick) {
                item(key = "quick_tweaks_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickActionToolRow(
                            title = tr("Bloquear rotación de pantalla", "Lock Screen Rotation"),
                            subtitle = tr("Fija la orientación en 0°, 90°, 180° o 270°", "Lock display orientation to 0°, 90°, 180° or 270°"),
                            icon = Icons.Filled.ScreenLockRotation,
                            accent = CategoryAccents.QuickTweaks,
                            onClick = { showLockRotationDialog = true }
                        )
                        QuickToggleToolRow(
                            title = tr("Desactivar animación del teclado", "Disable Keyboard Animations"),
                            subtitle = "fancy_ime_animations=0",
                            icon = Icons.Filled.KeyboardHide,
                            accent = CategoryAccents.QuickTweaks,
                            checked = disableImeAnim,
                            onCheckedChange = { v ->
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.setFancyImeDisabled(context, v) }
                                    if (ok) disableImeAnim = v
                                    Toast.makeText(context, if (ok) AppLocaleManager.tr(context, "Actualizado", "Updated") else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        QuickToggleToolRow(
                            title = tr("Desactivar sugerencia de rotación", "Disable Rotation Suggestion"),
                            subtitle = "show_rotation_suggestions=0",
                            icon = Icons.Filled.ScreenRotation,
                            accent = CategoryAccents.QuickTweaks,
                            checked = disableRotSuggest,
                            onCheckedChange = { v ->
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.setRotationSuggestionsDisabled(context, v) }
                                    if (ok) disableRotSuggest = v
                                    Toast.makeText(context, if (ok) AppLocaleManager.tr(context, "Actualizado", "Updated") else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        QuickToggleToolRow(
                            title = tr("Quitar advertencia de volumen alto", "Remove High Volume Warning"),
                            subtitle = tr("audio_safe_volume_state=2 + CSD (persiste al reiniciar)", "audio_safe_volume_state=2 + CSD (auto-reapplies on boot)"),
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            accent = CategoryAccents.QuickTweaks,
                            checked = disableHighVol,
                            onCheckedChange = { v ->
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.setHighVolumeWarningDisabled(context, v) }
                                    if (ok) disableHighVol = v
                                    Toast.makeText(context, if (ok) AppLocaleManager.tr(context, "Actualizado", "Updated") else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        QuickActionToolRow(
                            title = tr("Reiniciar System UI", "Restart System UI"),
                            subtitle = tr("Reinicia la barra de estado y el panel del sistema", "Reloads status bar & system UI immediately"),
                            icon = Icons.Filled.RestartAlt,
                            accent = CategoryAccents.QuickTweaks,
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.restartSystemUi() }
                                    Toast.makeText(context, if (ok) AppLocaleManager.tr(context, "Reiniciando SystemUI…", "Restarting SystemUI…") else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        QuickActionToolRow(
                            title = tr("Restablecer rotación", "Reset Rotation"),
                            subtitle = tr("Libera bloqueos y reactiva la rotación automática", "Frees rotation lock and restores auto-rotate"),
                            icon = Icons.Filled.ScreenRotation,
                            accent = CategoryAccents.QuickTweaks,
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { RotationManager.resetRotation(context) }
                                    Toast.makeText(context, if (ok) AppLocaleManager.tr(context, "Rotación restablecida", "Rotation reset") else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }

            items(toolsInCat, key = { it.name }) { tool ->
                Surface(
                    onClick = { onOpenTool(tool) },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ToolIconBadge(icon = tool.icon, accent = tool.category.accent)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tool.title(es),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tool.subtitle(es),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val isFav = favorites.contains(tool.name)
                        IconButton(
                            onClick = {
                                favorites = FavoritesManager.toggleFavorite(context, tool.name)
                                Toast.makeText(
                                    context,
                                    if (favorites.contains(tool.name)) AppLocaleManager.tr(context, "Fijado en Inicio ⭐", "Pinned to Home ⭐")
                                    else AppLocaleManager.tr(context, "Quitado de favoritos", "Removed from favorites"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Filled.Star else Icons.Filled.StarOutline,
                                contentDescription = tr("Favorito", "Favorite"),
                                tint = if (isFav) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showLockRotationDialog) {
        AlertDialog(
            onDismissRequest = { showLockRotationDialog = false },
            title = { Text(tr("Bloquear rotación de pantalla", "Lock Screen Rotation")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("Elige la orientación en la que deseas bloquear la pantalla:", "Choose the orientation to lock the screen to:"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RotationLock.entries.forEach { lock ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { RotationManager.lockRotation(context, lock) }
                                        showLockRotationDialog = false
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Rotación fijada: ${lock.displayLabel(true)}", "Locked: ${lock.labelEn}")
                                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                label = { Text(lock.displayLabel(es)) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { RotationManager.resetRotation(context) }
                        showLockRotationDialog = false
                        Toast.makeText(
                            context,
                            if (ok) AppLocaleManager.tr(context, "Rotación restablecida", "Rotation reset")
                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }) { Text(tr("Restablecer Auto", "Reset Auto")) }
            },
            dismissButton = {
                TextButton(onClick = { showLockRotationDialog = false }) { Text(tr("Cerrar", "Close")) }
            }
        )
    }
}

@Composable
private fun QuickActionToolRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToolIconBadge(icon = icon, accent = accent)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickToggleToolRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToolIconBadge(icon = icon, accent = accent)
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                thumbContent = if (checked) {
                    { Icon(Icons.Filled.Check, null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
                } else null
            )
        }
    }
}
