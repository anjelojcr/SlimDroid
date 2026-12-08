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

enum class ToolRoute(
    val title: String,
    val subtitle: String,
    val category: String,
    val icon: ImageVector
) {
    // Display & Visuals
    REFRESH_RATE("Refresh Rate", "Lock Hz, adaptive reset & per-app Hz", "Display & Visuals", Icons.Filled.Speed),
    PER_APP_WIDTH("Per-App DPI Width", "Custom smallest width per package", "Display & Visuals", Icons.Filled.Tune),
    STATUS_BAR_ICONS("Status Bar Icons", "Hide or show 41 system icon slots", "Display & Visuals", Icons.Filled.VisibilityOff),
    SYSTEM_COLORS("System Colors (Monet)", "Accent hex, palette styles, contrast & dark mode", "Display & Visuals", Icons.Filled.Palette),

    // Apps & Packages
    DEBLOATER("Debloater (UAD-ng)", "Remove/disable bloatware with safety guardrails", "Apps & Packages", Icons.Filled.DeleteSweep),
    APK_EXTRACTOR("APK Extractor", "Export single .apk or split .apks bundles", "Apps & Packages", Icons.Filled.Download),
    APK_INSTALLER("Shell APK Installer", "Silent install with -r, -d, -g & SDK bypass", "Apps & Packages", Icons.Filled.InstallMobile),
    PERMISSIONS("Permissions Manager", "Grant/revoke dangerous perms & auto-revoke", "Apps & Packages", Icons.Filled.Security),
    AUTO_FORCE_STOP("Auto Force-Stop", "Kill background apps & manage exclusions", "Apps & Packages", Icons.Filled.StopCircle),
    ACTIVITY_LAUNCHER("Activity Launcher", "Inspect & launch hidden app activities", "Apps & Packages", Icons.Filled.AppShortcut),

    // Performance & Gaming
    COMPILE_BOOSTER("Compile Booster (ART)", "AOT dex2oat compilation for faster launches", "Performance & Gaming", Icons.Filled.Bolt),
    OPTIMIZER("System Meter & RAM", "Live CPU/RAM/thermal meter & floating overlay", "Performance & Gaming", Icons.Filled.Memory),
    GAME_MODE("Game Mode", "Max Hz, 96MB HWUI cache & BG restriction", "Performance & Gaming", Icons.Filled.SportsEsports),
    GRAPHICS_HWUI("Graphics & HWUI", "SkiaGL/Vulkan, HW overlays, ANGLE drivers", "Performance & Gaming", Icons.Filled.Tune),
    APP_THREADING("App Threading (CPU)", "CPU cluster topology, taskset & renice", "Performance & Gaming", Icons.Filled.Memory),

    // Battery & Power
    BATTERY_TWEAKS("Battery & Doze Tweaks", "Doze/Saver presets & 10 power policies", "Battery & Power", Icons.Filled.BatterySaver),
    BATTERY_HEALTH("Battery Health & Alerts", "Voltage, mA, temp, cycles & charge alerts", "Battery & Power", Icons.Filled.BatteryChargingFull),
    DOZE_WHITELIST("Doze Whitelist", "Manage battery optimization whitelist", "Battery & Power", Icons.Filled.BatterySaver),
    ALARM_REVEALER("Alarm Revealer", "Inspect scheduled system wakeup alarms", "Battery & Power", Icons.Filled.Alarm),

    // Developer & System
    DEVELOPER("Developer Options", "15+ quick toggles, SystemUI restart & cache trim", "Developer & System", Icons.Filled.Code),
    QS_TILES("Quick Settings Tiles", "Configure all 10 built-in QS tiles", "Developer & System", Icons.Filled.DashboardCustomize),
    BUTTON_REMAPPER("Button Remapper", "Power/Volume actions & shell triggers", "Developer & System", Icons.Filled.PowerSettingsNew),
    SHORTCUTS("System Shortcuts", "Hidden Android settings & quick launchers", "Developer & System", Icons.Filled.AppShortcut),
    SETTINGS_BACKUP("Settings, Backup & Reset", "JSON export/import, AMOLED theme & full reset", "Developer & System", Icons.Filled.Settings),

    // Network & Utilities
    WIFI_PASSWORDS("Wi-Fi Passwords & QR", "View saved Wi-Fi networks & share via QR", "Network & Utilities", Icons.Filled.Wifi),
    HOTSPOT("Hotspot Manager", "Connected clients & tethering diagnostics", "Network & Utilities", Icons.Filled.WifiTethering),
    CARRIER_NAME("Carrier & SIM Info", "Inspect SIM operator & custom carrier tag", "Network & Utilities", Icons.Filled.SimCard),
    WHATSAPP_CLEANER("WhatsApp Cleaner", "Scan & clean WA / Business media folders", "Network & Utilities", Icons.Filled.CleaningServices),
    LINK_CLEANER("Link Cleaner", "Strip tracking params & unwrap short URLs", "Network & Utilities", Icons.Filled.Link),
    OTP_COPIER("OTP Auto-Copier", "Auto-detect & copy 2FA codes from notifications", "Network & Utilities", Icons.Filled.Password),
    SCREENSHOTS("Screenshot Actions", "Capture, share & manage recent screenshots", "Network & Utilities", Icons.Filled.Screenshot),
    NOTIFY_HUB("Notification Hub", "Rules, screen flash, torch flash, ignore & log", "Network & Utilities", Icons.Filled.NotificationsActive)
}

@Composable
fun ToolsHubScreen(
    onOpenTool: (ToolRoute) -> Unit
) {
    var query by remember { mutableStateOf("") }

    val grouped = remember(query) {
        ToolRoute.entries
            .filter {
                query.isBlank() ||
                    it.title.contains(query, true) ||
                    it.subtitle.contains(query, true) ||
                    it.category.contains(query, true)
            }
            .groupBy { it.category }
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
                placeholder = { Text("Search all 32 toolbox utilities…") },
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
                            Text(tool.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(tool.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
