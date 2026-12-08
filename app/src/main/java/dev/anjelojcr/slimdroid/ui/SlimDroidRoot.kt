package dev.anjelojcr.slimdroid.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppUpdater
import dev.anjelojcr.slimdroid.core.UpdateCheckResult
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.data.BackendStatus
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.shell.RootEngine
import dev.anjelojcr.slimdroid.shell.SetupHelper
import dev.anjelojcr.slimdroid.ui.components.SetupDialog
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.UpdateDialog
import dev.anjelojcr.slimdroid.ui.screens.ActivityHistoryScreen
import dev.anjelojcr.slimdroid.ui.screens.ActivityLauncherScreen
import dev.anjelojcr.slimdroid.ui.screens.AlarmRevealerScreen
import dev.anjelojcr.slimdroid.ui.screens.ApkExtractorScreen
import dev.anjelojcr.slimdroid.ui.screens.ApkIconChangerScreen
import dev.anjelojcr.slimdroid.ui.screens.ApkInstallerScreen
import dev.anjelojcr.slimdroid.ui.screens.AppOpsScreen
import dev.anjelojcr.slimdroid.ui.screens.AppStandbyBucketsScreen
import dev.anjelojcr.slimdroid.ui.screens.AppThreadingScreen
import dev.anjelojcr.slimdroid.ui.screens.AutoForceStopScreen
import dev.anjelojcr.slimdroid.ui.screens.BatteryHealthScreen
import dev.anjelojcr.slimdroid.ui.screens.BatteryTweaksScreen
import dev.anjelojcr.slimdroid.ui.screens.ButtonRemapperScreen
import dev.anjelojcr.slimdroid.ui.screens.CarrierNameScreen
import dev.anjelojcr.slimdroid.ui.screens.CompileBoosterScreen
import dev.anjelojcr.slimdroid.ui.screens.DataLimitsScreen
import dev.anjelojcr.slimdroid.ui.screens.DeveloperScreen
import dev.anjelojcr.slimdroid.ui.screens.DeviceCheckScreen
import dev.anjelojcr.slimdroid.ui.screens.DozeWhitelistScreen
import dev.anjelojcr.slimdroid.ui.screens.GameModeScreen
import dev.anjelojcr.slimdroid.ui.screens.GraphicsApiOverrideScreen
import dev.anjelojcr.slimdroid.ui.screens.GraphicsHwuiScreen
import dev.anjelojcr.slimdroid.ui.screens.HomeDashboardScreen
import dev.anjelojcr.slimdroid.ui.screens.HotspotManagerScreen
import dev.anjelojcr.slimdroid.ui.screens.LinkCleanerScreen
import dev.anjelojcr.slimdroid.ui.screens.LiveActivityScreen
import dev.anjelojcr.slimdroid.ui.screens.NfcToolsScreen
import dev.anjelojcr.slimdroid.ui.screens.NotifyHubScreen
import dev.anjelojcr.slimdroid.ui.screens.OptimizerScreen
import dev.anjelojcr.slimdroid.ui.screens.OtpCopierScreen
import dev.anjelojcr.slimdroid.ui.screens.PerAppWidthScreen
import dev.anjelojcr.slimdroid.ui.screens.PermissionsScreen
import dev.anjelojcr.slimdroid.ui.screens.ProfilesScreen
import dev.anjelojcr.slimdroid.ui.screens.QsTilesScreen
import dev.anjelojcr.slimdroid.ui.screens.RefreshRateScreen
import dev.anjelojcr.slimdroid.ui.screens.SaveToDeviceScreen
import dev.anjelojcr.slimdroid.ui.screens.ScreenshotActionsScreen
import dev.anjelojcr.slimdroid.ui.screens.SettingsAndBackupScreen
import dev.anjelojcr.slimdroid.ui.screens.SettingsDatabaseScreen
import dev.anjelojcr.slimdroid.ui.screens.ShortcutsScreen
import dev.anjelojcr.slimdroid.ui.screens.StatusBarIconsScreen
import dev.anjelojcr.slimdroid.ui.screens.SystemColorsScreen
import dev.anjelojcr.slimdroid.ui.screens.TerminalScreen
import dev.anjelojcr.slimdroid.ui.screens.WhatsAppCleanerScreen
import dev.anjelojcr.slimdroid.ui.screens.WifiAnalyzerScreen
import dev.anjelojcr.slimdroid.ui.screens.WifiPasswordsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab(val labelEs: String, val labelEn: String, val icon: ImageVector) {
    HOME("Inicio", "Home", Icons.Filled.Home),
    DEBLOATER("Debloater", "Debloater", Icons.Filled.DeleteSweep),
    TOOLS("Herram.", "Tools", Icons.Filled.Build),
    BATTERY("Batería", "Battery", Icons.Filled.BatteryChargingFull),
    SHELL("Shell", "Shell", Icons.Filled.Terminal);

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlimDroidRoot(
    shizukuSignal: Int,
    onThemeChanged: () -> Unit,
    onLanguageChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var activeTool by remember { mutableStateOf<ToolRoute?>(null) }
    var showSetupDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }

    var selectedBackend by remember { mutableStateOf(CommandExecutor.getBackend()) }
    var backendStatus by remember { mutableStateOf(CommandExecutor.resolveStatus(checkRoot = false)) }
    var rootAvailable by remember { mutableStateOf(RootEngine.cachedStatus()) }
    var isCheckingRoot by remember { mutableStateOf(false) }

    fun triggerUpdateCheck(openDialog: Boolean) {
        if (openDialog) showUpdateDialog = true
        if (isCheckingUpdate) return
        scope.launch {
            isCheckingUpdate = true
            updateResult = withContext(Dispatchers.IO) { AppUpdater.checkForUpdate() }
            isCheckingUpdate = false
        }
    }

    LaunchedEffect(Unit) {
        if (updateResult == null && !isCheckingUpdate) {
            updateResult = withContext(Dispatchers.IO) { AppUpdater.checkForUpdate() }
        }
    }

    LaunchedEffect(shizukuSignal) {
        withContext(Dispatchers.IO) {
            rootAvailable = RootEngine.isAvailable(forceRecheck = false)
            backendStatus = CommandExecutor.resolveStatus(checkRoot = true)
        }
    }

    BackHandler(enabled = activeTool != null) {
        activeTool = null
    }

    Scaffold(
        topBar = {
            val tool = activeTool
            TopAppBar(
                navigationIcon = {
                    if (tool != null) {
                        IconButton(onClick = { activeTool = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Atrás", "Back"))
                        }
                    }
                },
                title = {
                    if (tool != null) {
                        Text(tool.title(es), fontWeight = FontWeight.Bold)
                    } else {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                label = when (backendStatus) {
                                    BackendStatus.SHIZUKU_ADB -> stringResource(R.string.backend_status_shizuku_adb)
                                    BackendStatus.SHIZUKU_ROOT -> stringResource(R.string.backend_status_shizuku_root)
                                    BackendStatus.DIRECT_ROOT -> stringResource(R.string.backend_status_direct_root)
                                    BackendStatus.ADB_ONLY -> stringResource(R.string.backend_status_adb_only)
                                },
                                tone = if (backendStatus == BackendStatus.ADB_ONLY) StatusTone.WARNING else StatusTone.ACTIVE,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clickable { showSetupDialog = true }
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (updateResult == null || updateResult is UpdateCheckResult.Error) {
                            triggerUpdateCheck(openDialog = true)
                        } else {
                            showUpdateDialog = true
                        }
                    }) {
                        BadgedBox(
                            badge = {
                                if (updateResult is UpdateCheckResult.UpdateAvailable) {
                                    Badge()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = stringResource(R.string.action_check_updates)
                            )
                        }
                    }
                    IconButton(onClick = { showSetupDialog = true }) {
                        Icon(Icons.Filled.Security, contentDescription = stringResource(R.string.action_setup))
                    }
                    if (tool != ToolRoute.SETTINGS_BACKUP) {
                        IconButton(onClick = { activeTool = ToolRoute.SETTINGS_BACKUP }) {
                            Icon(Icons.Filled.Settings, contentDescription = tr("Ajustes", "Settings"))
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (activeTool == null) {
                NavigationBar {
                    MainTab.entries.forEach { tab ->
                        val tabLabel = tab.label(es)
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tabLabel) },
                            label = { Text(tabLabel) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val tool = activeTool
            if (tool != null) {
                when (tool) {
                    // Apps
                    ToolRoute.ACTIVITY_LAUNCHER -> ActivityLauncherScreen()
                    ToolRoute.COMPILE_BOOSTER -> CompileBoosterScreen()
                    ToolRoute.DEBLOATER -> DebloaterScreen(shizukuSignal = shizukuSignal, embedded = true)
                    ToolRoute.PERMISSIONS -> PermissionsScreen()
                    ToolRoute.AUTO_FORCE_STOP -> AutoForceStopScreen()
                    ToolRoute.STANDBY_BUCKETS -> AppStandbyBucketsScreen()
                    ToolRoute.ACTIVITY_HISTORY -> ActivityHistoryScreen()
                    ToolRoute.DATA_LIMITS -> DataLimitsScreen()
                    ToolRoute.APP_OPS -> AppOpsScreen()

                    // APK Tools
                    ToolRoute.APK_ICON_CHANGER -> ApkIconChangerScreen()
                    ToolRoute.APK_EXTRACTOR -> ApkExtractorScreen()
                    ToolRoute.APK_INSTALLER -> ApkInstallerScreen()

                    // Shortcuts & Automation
                    ToolRoute.SHORTCUTS -> ShortcutsScreen(onOpenActivityLauncher = { activeTool = ToolRoute.ACTIVITY_LAUNCHER })
                    ToolRoute.SCREENSHOTS -> ScreenshotActionsScreen()
                    ToolRoute.LIVE_ACTIVITY -> LiveActivityScreen()
                    ToolRoute.OTP_COPIER -> OtpCopierScreen()
                    ToolRoute.SAVE_TO_DEVICE -> SaveToDeviceScreen()
                    ToolRoute.BUTTON_REMAPPER -> ButtonRemapperScreen()
                    ToolRoute.LINK_CLEANER -> LinkCleanerScreen()
                    ToolRoute.WHATSAPP_CLEANER -> WhatsAppCleanerScreen()
                    ToolRoute.NOTIFY_HUB -> NotifyHubScreen()

                    // System UI
                    ToolRoute.STATUS_BAR_ICONS -> StatusBarIconsScreen()
                    ToolRoute.SETTINGS_DATABASE -> SettingsDatabaseScreen()
                    ToolRoute.SYSTEM_COLORS -> SystemColorsScreen()
                    ToolRoute.QS_TILES -> QsTilesScreen()
                    ToolRoute.CARRIER_NAME -> CarrierNameScreen()
                    ToolRoute.ALARM_REVEALER -> AlarmRevealerScreen()

                    // Display & Performance
                    ToolRoute.GRAPHICS_HWUI -> GraphicsHwuiScreen()
                    ToolRoute.GRAPHICS_API_OVERRIDE -> GraphicsApiOverrideScreen()
                    ToolRoute.APP_THREADING -> AppThreadingScreen()
                    ToolRoute.REFRESH_RATE -> RefreshRateScreen()
                    ToolRoute.PER_APP_WIDTH -> PerAppWidthScreen()
                    ToolRoute.GAME_MODE -> GameModeScreen()
                    ToolRoute.OPTIMIZER -> OptimizerScreen()

                    // Device
                    ToolRoute.DEVICE_CHECK -> DeviceCheckScreen()

                    // Connectivity
                    ToolRoute.HOTSPOT -> HotspotManagerScreen()
                    ToolRoute.WIFI_ANALYZER -> WifiAnalyzerScreen()
                    ToolRoute.WIFI_PASSWORDS -> WifiPasswordsScreen()
                    ToolRoute.NFC_TOOLS -> NfcToolsScreen()

                    // Developer & Settings
                    ToolRoute.DEVELOPER -> DeveloperScreen()
                    ToolRoute.SETTINGS_BACKUP -> SettingsAndBackupScreen(
                        onOpenSetup = { showSetupDialog = true },
                        onThemeChanged = onThemeChanged,
                        onLanguageChanged = onLanguageChanged,
                        updateResult = updateResult,
                        onCheckUpdates = { triggerUpdateCheck(openDialog = true) }
                    )
                }
            } else {
                when (currentTab) {
                    MainTab.HOME -> HomeDashboardScreen()
                    MainTab.DEBLOATER -> DebloaterScreen(shizukuSignal = shizukuSignal, embedded = true)
                    MainTab.TOOLS -> ToolsHubScreen(onOpenTool = { selected ->
                        if (selected == ToolRoute.DEBLOATER) {
                            currentTab = MainTab.DEBLOATER
                        } else {
                            activeTool = selected
                        }
                    })
                    MainTab.BATTERY -> BatteryHubTab()
                    MainTab.SHELL -> PowerAutomationHubTab()
                }
            }
        }
    }

    if (showSetupDialog) {
        SetupDialog(
            selectedBackend = selectedBackend,
            shizukuStage = SetupHelper.shizukuStage(context),
            rootAvailable = rootAvailable,
            isCheckingRoot = isCheckingRoot,
            onSelectBackend = { backend ->
                selectedBackend = backend
                CommandExecutor.setBackend(context, backend)
                scope.launch {
                    backendStatus = withContext(Dispatchers.IO) { CommandExecutor.resolveStatus(checkRoot = true) }
                }
            },
            onTestRoot = {
                scope.launch {
                    isCheckingRoot = true
                    val granted = withContext(Dispatchers.IO) { RootEngine.isAvailable(forceRecheck = true) }
                    rootAvailable = granted
                    backendStatus = withContext(Dispatchers.IO) { CommandExecutor.resolveStatus(checkRoot = false) }
                    isCheckingRoot = false
                    Toast.makeText(
                        context,
                        if (granted) R.string.toast_root_granted else R.string.toast_root_denied,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = { showSetupDialog = false }
        )
    }

    if (showUpdateDialog) {
        UpdateDialog(
            isChecking = isCheckingUpdate,
            result = updateResult,
            hasPrivilege = backendStatus != BackendStatus.ADB_ONLY,
            onRecheck = { triggerUpdateCheck(openDialog = true) },
            onDismiss = { showUpdateDialog = false }
        )
    }
}

@Composable
private fun BatteryHubTab() {
    var sub by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr("Salud y alertas", "Health & Alerts"),
        tr("Doze y energía", "Doze & Power"),
        tr("Lista blanca", "Whitelist"),
        tr("Alarmas", "Alarms")
    )
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(selected = sub == idx, onClick = { sub = idx }, label = { Text(label) })
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            when (sub) {
                0 -> BatteryHealthScreen()
                1 -> BatteryTweaksScreen()
                2 -> DozeWhitelistScreen()
                else -> AlarmRevealerScreen()
            }
        }
    }
}

@Composable
private fun PowerAutomationHubTab() {
    var sub by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr("Terminal Shell", "Shell Terminal"),
        tr("Perfiles", "Profiles"),
        tr("Notificaciones", "Notify Hub")
    )
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(selected = sub == idx, onClick = { sub = idx }, label = { Text(label) })
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            when (sub) {
                0 -> TerminalScreen()
                1 -> ProfilesScreen()
                else -> NotifyHubScreen()
            }
        }
    }
}
