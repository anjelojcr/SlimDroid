package dev.anjelojcr.slimdroid.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr

enum class ToolRoute(
    val titleEn: String,
    val titleEs: String,
    val subtitleEn: String,
    val subtitleEs: String,
    val categoryEn: String,
    val categoryEs: String,
    val icon: ImageVector
) {
    // Pantalla y visuales
    REFRESH_RATE(
        "Refresh Rate", "Tasa de refresco",
        "Lock Hz, adaptive reset & per-app Hz", "Fijar Hz, modo adaptativo y Hz por app",
        "Display & Visuals", "Pantalla y visuales",
        Icons.Filled.Speed
    ),
    PER_APP_WIDTH(
        "Per-App DPI Width", "Ancho DPI por app",
        "Custom smallest width per package", "Ancho mínimo personalizado por paquete",
        "Display & Visuals", "Pantalla y visuales",
        Icons.Filled.Tune
    ),
    STATUS_BAR_ICONS(
        "Status Bar Icons", "Iconos de barra de estado",
        "Hide or show 41 system icon slots", "Ocultar o mostrar 41 iconos del sistema",
        "Display & Visuals", "Pantalla y visuales",
        Icons.Filled.VisibilityOff
    ),
    SYSTEM_COLORS(
        "System Colors (Monet)", "Colores del sistema (Monet)",
        "Accent hex, palette styles, contrast & dark mode", "Color hex, estilos de paleta, contraste y tema oscuro",
        "Display & Visuals", "Pantalla y visuales",
        Icons.Filled.Palette
    ),

    // Apps y paquetes
    DEBLOATER(
        "Debloater (UAD-ng)", "Debloater (UAD-ng)",
        "Remove/disable bloatware with safety guardrails", "Quitar o desactivar bloatware con protección",
        "Apps & Packages", "Apps y paquetes",
        Icons.Filled.DeleteSweep
    ),
    APK_EXTRACTOR(
        "APK Extractor", "Extractor de APK",
        "Export single .apk or split .apks bundles", "Exporta .apk simples o paquetes .apks divididos",
        "Apps & Packages", "Apps y paquetes",
        Icons.Filled.Download
    ),
    APK_INSTALLER(
        "Shell APK Installer", "Instalador APK por Shell",
        "Silent install with -r, -d, -g & SDK bypass", "Instalación silenciosa con -r, -d, -g y bypass SDK",
        "Apps & Packages", "Apps y paquetes",
        Icons.Filled.InstallMobile
    ),
    PERMISSIONS(
        "Permissions Manager", "Gestor de permisos",
        "Grant/revoke dangerous perms & auto-revoke", "Conceder, revocar y autorevocar permisos peligrosos",
        "Apps & Packages", "Apps y paquetes",
        Icons.Filled.Security
    ),
    AUTO_FORCE_STOP(
        "Auto Force-Stop", "Forzar detención automática",
        "Kill background apps & manage exclusions", "Cerrar apps en segundo plano y gestionar exclusiones",
        "Apps & Packages", "Apps y paquetes",
        Icons.Filled.StopCircle
    ),
    ACTIVITY_LAUNCHER(
        "Activity Launcher", "Lanzador de actividades",
        "Inspect & launch hidden app activities", "Explora y abre actividades ocultas de cualquier app",
        "Apps & Packages", "Apps y paquetes",
        Icons.Filled.AppShortcut
    ),

    // Rendimiento y juegos
    COMPILE_BOOSTER(
        "Compile Booster (ART)", "Optimizador ART (dex2oat)",
        "AOT dex2oat compilation for faster launches", "Compilación AOT para abrir apps más rápido",
        "Performance & Gaming", "Rendimiento y juegos",
        Icons.Filled.Bolt
    ),
    OPTIMIZER(
        "System Meter & RAM", "Monitor de sistema y RAM",
        "Live CPU/RAM/thermal meter & floating overlay", "Monitor en vivo de CPU/RAM/temperatura y ventana flotante",
        "Performance & Gaming", "Rendimiento y juegos",
        Icons.Filled.Memory
    ),
    GAME_MODE(
        "Game Mode", "Modo Juego",
        "Max Hz, 96MB HWUI cache & BG restriction", "Máximos Hz, caché HWUI de 96 MB y límite en segundo plano",
        "Performance & Gaming", "Rendimiento y juegos",
        Icons.Filled.SportsEsports
    ),
    GRAPHICS_HWUI(
        "Graphics & HWUI", "Gráficos y HWUI",
        "SkiaGL/Vulkan, HW overlays, ANGLE drivers", "SkiaGL/Vulkan, superposiciones HW y drivers ANGLE",
        "Performance & Gaming", "Rendimiento y juegos",
        Icons.Filled.Tune
    ),
    APP_THREADING(
        "App Threading (CPU)", "Hilos de CPU por app",
        "CPU cluster topology, taskset & renice", "Topología de núcleos CPU, afinidad taskset y prioridad",
        "Performance & Gaming", "Rendimiento y juegos",
        Icons.Filled.Memory
    ),

    // Batería y energía
    BATTERY_TWEAKS(
        "Battery & Doze Tweaks", "Ajustes de batería y Doze",
        "Doze/Saver presets & 10 power policies", "Perfiles Doze/Ahorro y 10 políticas de energía",
        "Battery & Power", "Batería y energía",
        Icons.Filled.BatterySaver
    ),
    BATTERY_HEALTH(
        "Battery Health & Alerts", "Salud de batería y alertas",
        "Voltage, mA, temp, cycles & charge alerts", "Voltaje, mA, temperatura, ciclos y alertas de carga",
        "Battery & Power", "Batería y energía",
        Icons.Filled.BatteryChargingFull
    ),
    DOZE_WHITELIST(
        "Doze Whitelist", "Lista blanca de Doze",
        "Manage battery optimization whitelist", "Gestiona apps excluidas de la optimización de batería",
        "Battery & Power", "Batería y energía",
        Icons.Filled.BatterySaver
    ),
    ALARM_REVEALER(
        "Alarm Revealer", "Revelador de alarmas",
        "Inspect scheduled system wakeup alarms", "Inspecciona alarmas y despertares programados del sistema",
        "Battery & Power", "Batería y energía",
        Icons.Filled.Alarm
    ),

    // Desarrollador y sistema
    DEVELOPER(
        "Developer Options", "Opciones de desarrollador",
        "15+ quick toggles, SystemUI restart & cache trim", "15+ interruptores rápidos, reiniciar SystemUI y limpiar caché",
        "Developer & System", "Desarrollador y sistema",
        Icons.Filled.Code
    ),
    QS_TILES(
        "Quick Settings Tiles", "Tiles de Ajustes Rápidos",
        "Configure all 10 built-in QS tiles", "Configura los 10 tiles integrados de SlimDroid",
        "Developer & System", "Desarrollador y sistema",
        Icons.Filled.DashboardCustomize
    ),
    BUTTON_REMAPPER(
        "Button Remapper", "Remapeador de botones",
        "Power/Volume actions & shell triggers", "Acciones para encendido/volumen y comandos Shell",
        "Developer & System", "Desarrollador y sistema",
        Icons.Filled.PowerSettingsNew
    ),
    SHORTCUTS(
        "System Shortcuts", "Accesos directos del sistema",
        "Hidden Android settings & quick launchers", "Ajustes ocultos de Android y accesos rápidos",
        "Developer & System", "Desarrollador y sistema",
        Icons.Filled.AppShortcut
    ),
    SETTINGS_BACKUP(
        "Settings, Backup & Reset", "Ajustes, respaldo y restablecer",
        "Language, updates, JSON backup, AMOLED & reset", "Idioma, actualizaciones, copia JSON, tema AMOLED y reset",
        "Developer & System", "Desarrollador y sistema",
        Icons.Filled.Settings
    ),

    // Red y utilidades
    WIFI_PASSWORDS(
        "Wi-Fi Passwords & QR", "Contraseñas Wi-Fi y QR",
        "View saved Wi-Fi networks & share via QR", "Ver redes Wi-Fi guardadas y compartir por código QR",
        "Network & Utilities", "Red y utilidades",
        Icons.Filled.Wifi
    ),
    HOTSPOT(
        "Hotspot Manager", "Gestor de Zona Wi-Fi",
        "Connected clients & tethering diagnostics", "Clientes conectados y diagnóstico de anclaje de red",
        "Network & Utilities", "Red y utilidades",
        Icons.Filled.WifiTethering
    ),
    CARRIER_NAME(
        "Carrier & SIM Info", "Operadora e info SIM",
        "Inspect SIM operator & custom carrier tag", "Ver operador SIM y etiqueta personalizada de red",
        "Network & Utilities", "Red y utilidades",
        Icons.Filled.SimCard
    ),
    WHATSAPP_CLEANER(
        "WhatsApp Cleaner", "Limpiador de WhatsApp",
        "Scan & clean WA / Business media folders", "Escanea y limpia carpetas multimedia de WA y Business",
        "Network & Utilities", "Red y utilidades",
        Icons.Filled.CleaningServices
    ),
    LINK_CLEANER(
        "Link Cleaner", "Limpiador de enlaces",
        "Strip tracking params & unwrap short URLs", "Quita rastreadores UTM y expande enlaces acortados",
        "Network & Utilities", "Red y utilidades",
        Icons.Filled.Link
    ),
    OTP_COPIER(
        "OTP Auto-Copier", "Autocopiador de códigos OTP",
        "Auto-detect & copy 2FA codes from notifications", "Detecta y copia códigos 2FA de notificaciones",
        "Network & Utilities", "Red y utilidades",
        Icons.Filled.Password
    ),
    SCREENSHOTS(
        "Screenshot Actions", "Acciones de capturas",
        "Capture, share & manage recent screenshots", "Captura, comparte y administra capturas recientes",
        "Network & Utilities", "Red y utilidades",
        Icons.Filled.Screenshot
    ),
    NOTIFY_HUB(
        "Notification Hub", "Centro de notificaciones",
        "Rules, screen flash, torch flash, ignore & log", "Reglas, flash de pantalla/linterna, ignorar e historial",
        "Network & Utilities", "Red y utilidades",
        Icons.Filled.NotificationsActive
    );

    fun title(es: Boolean): String = if (es) titleEs else titleEn
    fun subtitle(es: Boolean): String = if (es) subtitleEs else subtitleEn
    fun category(es: Boolean): String = if (es) categoryEs else categoryEn
}

@Composable
fun ToolsHubScreen(
    onOpenTool: (ToolRoute) -> Unit
) {
    val es = isSpanishUi()
    var query by remember { mutableStateOf("") }

    val grouped = remember(query, es) {
        ToolRoute.entries
            .filter {
                query.isBlank() ||
                    it.title(es).contains(query, true) ||
                    it.subtitle(es).contains(query, true) ||
                    it.category(es).contains(query, true) ||
                    it.titleEn.contains(query, true)
            }
            .groupBy { it.category(es) }
    }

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
                placeholder = { Text(tr("Buscar entre las 32 herramientas…", "Search all 32 toolbox utilities…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        grouped.forEach { (category, tools) ->
            item(key = "cat_$category") {
                Text(
                    text = category,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(tools, key = { it.name }) { tool ->
                Card(
                    onClick = { onOpenTool(tool) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(Modifier.weight(1f)) {
                            Text(tool.title(es), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(tool.subtitle(es), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
