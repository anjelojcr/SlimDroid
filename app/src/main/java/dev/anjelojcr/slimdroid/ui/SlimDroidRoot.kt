package dev.anjelojcr.slimdroid.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLocaleManager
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
import dev.anjelojcr.slimdroid.tools.AppLockMode
import dev.anjelojcr.slimdroid.tools.BatteryHistoryManager
import dev.anjelojcr.slimdroid.tools.FavoritesManager
import dev.anjelojcr.slimdroid.tools.HomeBgPreset
import dev.anjelojcr.slimdroid.tools.HomeCustomizationManager
import dev.anjelojcr.slimdroid.tools.SecurityLockManager
import dev.anjelojcr.slimdroid.ui.screens.CustomBackgroundLayer
import dev.anjelojcr.slimdroid.ui.screens.HomeCustomizerScreen
import dev.anjelojcr.slimdroid.ui.screens.ActivityHistoryScreen
import dev.anjelojcr.slimdroid.ui.screens.ActivityLauncherScreen
import dev.anjelojcr.slimdroid.ui.screens.AlarmRevealerScreen
import dev.anjelojcr.slimdroid.ui.screens.ApkExtractorScreen
import dev.anjelojcr.slimdroid.ui.screens.ApkIconChangerScreen
import dev.anjelojcr.slimdroid.ui.screens.ApkInstallerScreen
import dev.anjelojcr.slimdroid.ui.screens.ApkPreScannerScreen
import dev.anjelojcr.slimdroid.ui.screens.BatteryHistoryScreen
import dev.anjelojcr.slimdroid.ui.screens.HardwareBenchmarkScreen
import dev.anjelojcr.slimdroid.ui.screens.LocalWebPanelScreen
import dev.anjelojcr.slimdroid.ui.screens.PrivacyAuditorScreen
import dev.anjelojcr.slimdroid.ui.screens.AppAutoStartScreen
import dev.anjelojcr.slimdroid.ui.screens.AppBackupScreen
import dev.anjelojcr.slimdroid.ui.screens.AppDeepInspectorScreen
import dev.anjelojcr.slimdroid.ui.screens.AppFirewallScreen
import dev.anjelojcr.slimdroid.ui.screens.AppFreezerScreen
import dev.anjelojcr.slimdroid.ui.screens.AppOpsScreen
import dev.anjelojcr.slimdroid.ui.screens.AppStandbyBucketsScreen
import dev.anjelojcr.slimdroid.ui.screens.AppThreadingScreen
import dev.anjelojcr.slimdroid.ui.screens.AudioDisplayCalibrationScreen
import dev.anjelojcr.slimdroid.ui.screens.AutoForceStopScreen
import dev.anjelojcr.slimdroid.ui.screens.AutomationRulesScreen
import dev.anjelojcr.slimdroid.ui.screens.BatteryHealthScreen
import dev.anjelojcr.slimdroid.ui.screens.BatteryTweaksScreen
import dev.anjelojcr.slimdroid.ui.screens.ButtonRemapperScreen
import dev.anjelojcr.slimdroid.ui.screens.CarrierNameScreen
import dev.anjelojcr.slimdroid.ui.screens.ColorPickerScreen
import dev.anjelojcr.slimdroid.ui.screens.CompileBoosterScreen
import dev.anjelojcr.slimdroid.ui.screens.DataLimitsScreen
import dev.anjelojcr.slimdroid.ui.screens.DesignToolsScreen
import dev.anjelojcr.slimdroid.ui.screens.DevUtilityLabScreen
import dev.anjelojcr.slimdroid.ui.screens.DeveloperScreen
import dev.anjelojcr.slimdroid.ui.screens.DeviceCheckScreen
import dev.anjelojcr.slimdroid.ui.screens.DozeWhitelistScreen
import dev.anjelojcr.slimdroid.ui.screens.GameModeScreen
import dev.anjelojcr.slimdroid.ui.screens.GlobalSearchSheet
import dev.anjelojcr.slimdroid.ui.screens.GraphicsApiOverrideScreen
import dev.anjelojcr.slimdroid.ui.screens.GraphicsHwuiScreen
import dev.anjelojcr.slimdroid.ui.screens.HealthScoreScreen
import dev.anjelojcr.slimdroid.ui.screens.HiddenSettingsScreen
import dev.anjelojcr.slimdroid.ui.screens.HomeDashboardScreen
import dev.anjelojcr.slimdroid.ui.screens.HotspotManagerScreen
import dev.anjelojcr.slimdroid.ui.screens.IntentTesterScreen
import dev.anjelojcr.slimdroid.ui.screens.LanScannerScreen
import dev.anjelojcr.slimdroid.ui.screens.LayoutInspectorScreen
import dev.anjelojcr.slimdroid.ui.screens.LinkCleanerScreen
import dev.anjelojcr.slimdroid.ui.screens.LiveActivityScreen
import dev.anjelojcr.slimdroid.ui.screens.LogcatViewerScreen
import dev.anjelojcr.slimdroid.ui.screens.MaintenanceScreen
import dev.anjelojcr.slimdroid.ui.screens.NfcToolsScreen
import dev.anjelojcr.slimdroid.ui.screens.NotifyHubScreen
import dev.anjelojcr.slimdroid.ui.screens.OptimizerScreen
import dev.anjelojcr.slimdroid.ui.screens.OtpCopierScreen
import dev.anjelojcr.slimdroid.ui.screens.PerAppWidthScreen
import dev.anjelojcr.slimdroid.ui.screens.PermissionsScreen
import dev.anjelojcr.slimdroid.ui.screens.PrivateDnsScreen
import dev.anjelojcr.slimdroid.ui.screens.ProcessMonitorScreen
import dev.anjelojcr.slimdroid.ui.screens.ProfilesScreen
import dev.anjelojcr.slimdroid.ui.screens.QsTilesScreen
import dev.anjelojcr.slimdroid.ui.screens.RamAnalyzerScreen
import dev.anjelojcr.slimdroid.ui.screens.RefreshRateScreen
import dev.anjelojcr.slimdroid.ui.screens.SaveToDeviceScreen
import dev.anjelojcr.slimdroid.ui.screens.ScreenTextExtractorScreen
import dev.anjelojcr.slimdroid.ui.screens.ScreenshotActionsScreen
import dev.anjelojcr.slimdroid.ui.screens.SensorsMonitorScreen
import dev.anjelojcr.slimdroid.ui.screens.SettingsAndBackupScreen
import dev.anjelojcr.slimdroid.ui.screens.SettingsDatabaseScreen
import dev.anjelojcr.slimdroid.ui.screens.ShortcutsScreen
import dev.anjelojcr.slimdroid.ui.screens.StatusBarIconsScreen
import dev.anjelojcr.slimdroid.ui.screens.StorageAnalyzerScreen
import dev.anjelojcr.slimdroid.ui.screens.SystemColorsScreen
import dev.anjelojcr.slimdroid.ui.screens.SystemDoctorScreen
import dev.anjelojcr.slimdroid.ui.screens.SystemSnapshotScreen
import dev.anjelojcr.slimdroid.ui.screens.TerminalScreen
import dev.anjelojcr.slimdroid.ui.screens.WakelockMonitorScreen
import dev.anjelojcr.slimdroid.ui.screens.WhatsAppCleanerScreen
import dev.anjelojcr.slimdroid.ui.screens.WifiAnalyzerScreen
import dev.anjelojcr.slimdroid.ui.screens.WifiPasswordsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab(val labelEs: String, val labelEn: String, val icon: ImageVector) {
    HOME("Inicio", "Home", Icons.Filled.Home),
    MAINTENANCE("Mantenimiento", "Maintenance", Icons.Filled.AutoFixHigh),
    SYSTEM_METER("Medidor", "Meter", Icons.Filled.Speed),
    DEVELOPER("Desarrollador", "Developer", Icons.Filled.Code),
    TOOLS("Herramientas", "Tools", Icons.Filled.Build),
    BATTERY("Batería", "Battery", Icons.Filled.BatteryChargingFull),
    SHELL("Shell", "Shell", Icons.Filled.Terminal);

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlimDroidRoot(
    shizukuSignal: Int,
    onThemeChanged: () -> Unit,
    onLanguageChanged: () -> Unit = {},
    shortcutToolRoute: String? = null,
    shortcutSignal: Int = 0,
    themeSignal: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var activeTool by remember { mutableStateOf<ToolRoute?>(null) }
    var openExclusionsTab by remember { mutableStateOf(false) }
    var showSetupDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var inspectTargetPackage by remember { mutableStateOf<String?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }

    var selectedBackend by remember { mutableStateOf(CommandExecutor.getBackend()) }
    var backendStatus by remember { mutableStateOf(CommandExecutor.resolveStatus(checkRoot = false)) }
    var rootAvailable by remember { mutableStateOf(RootEngine.cachedStatus()) }
    var isCheckingRoot by remember { mutableStateOf(false) }

    var lockMode by remember { mutableStateOf(SecurityLockManager.getMode(context)) }
    var sessionUnlocked by remember { mutableStateOf(lockMode == AppLockMode.OFF) }
    var pendingUnlockedRoute by remember { mutableStateOf<ToolRoute?>(null) }

    val homeCustomConfig = remember(themeSignal) { HomeCustomizationManager.loadConfig(context) }
    var appWideBgBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(themeSignal, homeCustomConfig.bgPreset, homeCustomConfig.applyBgAppWide) {
        appWideBgBitmap = if (homeCustomConfig.applyBgAppWide && homeCustomConfig.bgPreset == HomeBgPreset.CUSTOM_IMAGE) {
            withContext(Dispatchers.IO) {
                HomeCustomizationManager.loadCustomBackgroundBitmap(context)?.asImageBitmap()
            }
        } else {
            null
        }
    }

    val legacyUnlockLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            sessionUnlocked = true
            pendingUnlockedRoute?.let { r ->
                FavoritesManager.recordRecent(context, r.name)
                activeTool = r
                pendingUnlockedRoute = null
            }
        }
    }

    fun requestUnlock(targetRoute: ToolRoute? = null) {
        pendingUnlockedRoute = targetRoute
        SecurityLockManager.authenticatePlatform(
            context = context,
            title = AppLocaleManager.tr(context, "Desbloquear DroidForge", "Unlock DroidForge"),
            subtitle = AppLocaleManager.tr(context, "Confirma tu huella o PIN del dispositivo", "Confirm your fingerprint or device PIN"),
            onSuccess = {
                sessionUnlocked = true
                pendingUnlockedRoute?.let { r ->
                    FavoritesManager.recordRecent(context, r.name)
                    activeTool = r
                    pendingUnlockedRoute = null
                }
            },
            onFailure = { err ->
                pendingUnlockedRoute = null
                if (err.isNotBlank()) Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            },
            onLegacyIntent = { intent -> legacyUnlockLauncher.launch(intent) }
        )
    }

    fun navigateToTool(selected: ToolRoute) {
        openExclusionsTab = false
        inspectTargetPackage = null
        val curMode = SecurityLockManager.getMode(context)
        lockMode = curMode
        if (SecurityLockManager.requiresUnlockForRoute(curMode, selected.name, sessionUnlocked)) {
            requestUnlock(selected)
            return
        }
        when (selected) {
            ToolRoute.DEVELOPER -> {
                activeTool = null
                currentTab = MainTab.DEVELOPER
            }
            ToolRoute.OPTIMIZER -> {
                activeTool = null
                currentTab = MainTab.SYSTEM_METER
            }
            else -> {
                FavoritesManager.recordRecent(context, selected.name)
                activeTool = selected
            }
        }
    }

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
        withContext(Dispatchers.IO) {
            BatteryHistoryManager.recordForegroundSample(context)
        }
        if (SecurityLockManager.requiresUnlockForRoute(lockMode, null, sessionUnlocked)) {
            requestUnlock(null)
        }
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

    LaunchedEffect(shortcutSignal, shortcutToolRoute) {
        if (!shortcutToolRoute.isNullOrBlank()) {
            val target = ToolRoute.entries.firstOrNull { it.name.equals(shortcutToolRoute, ignoreCase = true) }
            if (target != null) {
                openExclusionsTab = false
                when (target) {
                    ToolRoute.DEVELOPER -> {
                        activeTool = null
                        currentTab = MainTab.DEVELOPER
                    }
                    ToolRoute.OPTIMIZER -> {
                        activeTool = null
                        currentTab = MainTab.SYSTEM_METER
                    }
                    else -> activeTool = target
                }
            }
        }
    }

    BackHandler(enabled = activeTool != null) {
        activeTool = null
        openExclusionsTab = false
    }

    if (SecurityLockManager.requiresUnlockForRoute(lockMode, null, sessionUnlocked)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(tr("DroidForge bloqueado", "DroidForge Locked"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        tr("Usa tu huella, rostro o PIN del dispositivo para continuar.", "Authenticate with fingerprint, face or device PIN to continue."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { requestUnlock(null) }) {
                        Text(tr("Desbloquear ahora", "Unlock Now"))
                    }
                }
            }
        }
        return
    }

    val showAppWideBg = homeCustomConfig.applyBgAppWide && homeCustomConfig.bgPreset != HomeBgPreset.NONE
    Box(modifier = Modifier.fillMaxSize()) {
        if (showAppWideBg) {
            CustomBackgroundLayer(config = homeCustomConfig, customBitmap = appWideBgBitmap)
        }
    Scaffold(
        containerColor = if (showAppWideBg) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            val tool = activeTool
            TopAppBar(
                colors = if (showAppWideBg) {
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    )
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                navigationIcon = {
                    if (tool != null) {
                        IconButton(onClick = {
                            activeTool = null
                            openExclusionsTab = false
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Atrás", "Back"))
                        }
                    }
                },
                title = {
                    if (tool != null) {
                        Text(
                            text = tool.title(es),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                    if (tool == null && currentTab == MainTab.HOME) {
                        IconButton(onClick = { navigateToTool(ToolRoute.HOME_CUSTOMIZER) }) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = tr("Personalizar Inicio", "Customize Home")
                            )
                        }
                    }
                    IconButton(onClick = { showGlobalSearch = true }) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = tr("Búsqueda rápida", "Quick Search")
                        )
                    }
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
                ScrollableFloatingDock(
                    selectedTab = currentTab,
                    es = es,
                    onSelectTab = { currentTab = it }
                )
            }
        }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val edgeToEdgeBottom = activeTool == ToolRoute.DEBLOATER
        val contentPadding = if (edgeToEdgeBottom) {
            PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
                bottom = 0.dp
            )
        } else {
            innerPadding
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding)
        ) {
            val tool = activeTool
            if (tool != null) {
                when (tool) {
                    // Apps
                    ToolRoute.ACTIVITY_LAUNCHER -> ActivityLauncherScreen()
                    ToolRoute.COMPILE_BOOSTER -> CompileBoosterScreen()
                    ToolRoute.DEBLOATER -> DebloaterScreen(shizukuSignal = shizukuSignal, embedded = true)
                    ToolRoute.PERMISSIONS -> PermissionsScreen()
                    ToolRoute.AUTO_FORCE_STOP -> AutoForceStopScreen(initialExclusionsTab = openExclusionsTab)
                    ToolRoute.STANDBY_BUCKETS -> AppStandbyBucketsScreen()
                    ToolRoute.ACTIVITY_HISTORY -> ActivityHistoryScreen()
                    ToolRoute.DATA_LIMITS -> DataLimitsScreen()
                    ToolRoute.APP_OPS -> AppOpsScreen()
                    ToolRoute.APP_FREEZER -> AppFreezerScreen()
                    ToolRoute.APP_AUTOSTART -> AppAutoStartScreen()
                    ToolRoute.INTENT_TESTER -> IntentTesterScreen()

                    // APK Tools
                    ToolRoute.APK_ICON_CHANGER -> ApkIconChangerScreen()
                    ToolRoute.APK_EXTRACTOR -> ApkExtractorScreen()
                    ToolRoute.APK_INSTALLER -> ApkInstallerScreen()
                    ToolRoute.APK_PRE_SCANNER -> ApkPreScannerScreen()
                    ToolRoute.APP_DEEP_INSPECTOR -> AppDeepInspectorScreen(initialPackage = inspectTargetPackage)
                    ToolRoute.APP_BACKUP -> AppBackupScreen()

                    // Shortcuts & Automation
                    ToolRoute.AUTOMATION_RULES -> AutomationRulesScreen()
                    ToolRoute.HIDDEN_SETTINGS -> HiddenSettingsScreen()
                    ToolRoute.SHORTCUTS -> ShortcutsScreen(
                        onOpenActivityLauncher = { activeTool = ToolRoute.ACTIVITY_LAUNCHER },
                        onOpenHiddenSettings = { activeTool = ToolRoute.HIDDEN_SETTINGS }
                    )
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
                    ToolRoute.HOME_CUSTOMIZER -> HomeCustomizerScreen(onCustomizationChanged = onThemeChanged)
                    ToolRoute.QS_TILES -> QsTilesScreen()
                    ToolRoute.CARRIER_NAME -> CarrierNameScreen()
                    ToolRoute.ALARM_REVEALER -> AlarmRevealerScreen()
                    ToolRoute.LAYOUT_INSPECTOR -> LayoutInspectorScreen()
                    ToolRoute.COLOR_PICKER -> ColorPickerScreen()
                    ToolRoute.DESIGN_TOOLS -> DesignToolsScreen()
                    ToolRoute.SCREEN_TEXT_COPY -> ScreenTextExtractorScreen()

                    // Display & Performance
                    ToolRoute.GRAPHICS_HWUI -> GraphicsHwuiScreen()
                    ToolRoute.GRAPHICS_API_OVERRIDE -> GraphicsApiOverrideScreen()
                    ToolRoute.APP_THREADING -> AppThreadingScreen()
                    ToolRoute.REFRESH_RATE -> RefreshRateScreen()
                    ToolRoute.PER_APP_WIDTH -> PerAppWidthScreen()
                    ToolRoute.GAME_MODE -> GameModeScreen()
                    ToolRoute.OPTIMIZER -> OptimizerScreen()
                    ToolRoute.PROCESS_MONITOR -> ProcessMonitorScreen()
                    ToolRoute.RAM_ANALYZER -> RamAnalyzerScreen()
                    ToolRoute.LOGCAT_VIEWER -> LogcatViewerScreen()
                    ToolRoute.WAKELOCK_MONITOR -> WakelockMonitorScreen()

                    // Device
                    ToolRoute.SYSTEM_DOCTOR -> SystemDoctorScreen(
                        onOpenTouchTester = { activeTool = ToolRoute.AUDIO_DISPLAY_TEST }
                    )
                    ToolRoute.HEALTH_SCORE -> HealthScoreScreen()
                    ToolRoute.SENSORS_MONITOR -> SensorsMonitorScreen()
                    ToolRoute.DEVICE_CHECK -> DeviceCheckScreen()
                    ToolRoute.STORAGE_ANALYZER -> StorageAnalyzerScreen()
                    ToolRoute.AUDIO_DISPLAY_TEST -> AudioDisplayCalibrationScreen()
                    ToolRoute.PRIVACY_AUDITOR -> PrivacyAuditorScreen()
                    ToolRoute.HARDWARE_BENCHMARK -> HardwareBenchmarkScreen()
                    ToolRoute.BATTERY_HISTORY -> BatteryHistoryScreen()
                    ToolRoute.DEV_UTILITY_LAB -> DevUtilityLabScreen()

                    // Connectivity
                    ToolRoute.PRIVATE_DNS -> PrivateDnsScreen()
                    ToolRoute.LAN_SCANNER -> LanScannerScreen()
                    ToolRoute.LOCAL_WEB_PANEL -> LocalWebPanelScreen()
                    ToolRoute.APP_FIREWALL -> AppFirewallScreen()
                    ToolRoute.HOTSPOT -> HotspotManagerScreen()
                    ToolRoute.WIFI_ANALYZER -> WifiAnalyzerScreen()
                    ToolRoute.WIFI_PASSWORDS -> WifiPasswordsScreen()
                    ToolRoute.NFC_TOOLS -> NfcToolsScreen()

                    // Developer & Settings
                    ToolRoute.SYSTEM_SNAPSHOT -> SystemSnapshotScreen()
                    ToolRoute.DEVELOPER -> DeveloperScreen(
                        onOpenLogcat = { activeTool = ToolRoute.LOGCAT_VIEWER },
                        onOpenLayoutInspector = { activeTool = ToolRoute.LAYOUT_INSPECTOR },
                        onOpenColorPicker = { activeTool = ToolRoute.COLOR_PICKER },
                        onOpenDesignTools = { activeTool = ToolRoute.DESIGN_TOOLS },
                        onOpenTextExtractor = { activeTool = ToolRoute.SCREEN_TEXT_COPY },
                        onOpenDevLab = { activeTool = ToolRoute.DEV_UTILITY_LAB },
                        onOpenIntentTester = { activeTool = ToolRoute.INTENT_TESTER },
                        onOpenHiddenSettings = { activeTool = ToolRoute.HIDDEN_SETTINGS }
                    )
                    ToolRoute.SETTINGS_BACKUP -> SettingsAndBackupScreen(
                        onOpenSetup = { showSetupDialog = true },
                        onThemeChanged = onThemeChanged,
                        onLanguageChanged = onLanguageChanged,
                        updateResult = updateResult,
                        isCheckingUpdate = isCheckingUpdate,
                        backendStatus = backendStatus,
                        onCheckUpdates = { triggerUpdateCheck(openDialog = true) },
                        onOpenHomeCustomizer = { navigateToTool(ToolRoute.HOME_CUSTOMIZER) }
                    )
                }
            } else {
                when (currentTab) {
                    MainTab.HOME -> HomeDashboardScreen(
                        onOpenRamAnalyzer = { navigateToTool(ToolRoute.RAM_ANALYZER) },
                        onOpenStorageAnalyzer = { navigateToTool(ToolRoute.STORAGE_ANALYZER) },
                        onOpenBatteryTab = { currentTab = MainTab.BATTERY },
                        onOpenTool = { selected -> navigateToTool(selected) },
                        customizationSignal = themeSignal,
                        onOpenCustomizer = { navigateToTool(ToolRoute.HOME_CUSTOMIZER) }
                    )
                    MainTab.MAINTENANCE -> MaintenanceScreen(
                        onOpenExclusions = {
                            openExclusionsTab = true
                            activeTool = ToolRoute.AUTO_FORCE_STOP
                        },
                        onOpenWhatsAppCleaner = {
                            activeTool = ToolRoute.WHATSAPP_CLEANER
                        },
                        onOpenRamAnalyzer = {
                            activeTool = ToolRoute.RAM_ANALYZER
                        },
                        onOpenStorageAnalyzer = {
                            activeTool = ToolRoute.STORAGE_ANALYZER
                        },
                        onOpenAutoStart = {
                            activeTool = ToolRoute.APP_AUTOSTART
                        }
                    )
                    MainTab.SYSTEM_METER -> OptimizerScreen()
                    MainTab.DEVELOPER -> DeveloperScreen(
                        onOpenLogcat = { activeTool = ToolRoute.LOGCAT_VIEWER },
                        onOpenLayoutInspector = { activeTool = ToolRoute.LAYOUT_INSPECTOR },
                        onOpenColorPicker = { activeTool = ToolRoute.COLOR_PICKER },
                        onOpenDesignTools = { activeTool = ToolRoute.DESIGN_TOOLS },
                        onOpenTextExtractor = { activeTool = ToolRoute.SCREEN_TEXT_COPY },
                        onOpenDevLab = { activeTool = ToolRoute.DEV_UTILITY_LAB },
                        onOpenIntentTester = { activeTool = ToolRoute.INTENT_TESTER },
                        onOpenHiddenSettings = { activeTool = ToolRoute.HIDDEN_SETTINGS }
                    )
                    MainTab.TOOLS -> ToolsHubScreen(onOpenTool = { selected -> navigateToTool(selected) })
                    MainTab.BATTERY -> BatteryHubTab()
                    MainTab.SHELL -> PowerAutomationHubTab(backendStatus = backendStatus)
                }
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

    if (showGlobalSearch) {
        GlobalSearchSheet(
            onOpenTool = { selected -> navigateToTool(selected) },
            onInspectApp = { pkg ->
                inspectTargetPackage = pkg
                activeTool = ToolRoute.APP_DEEP_INSPECTOR
            },
            onDismiss = { showGlobalSearch = false }
        )
    }
}

@Composable
private fun ScrollableFloatingDock(
    selectedTab: MainTab,
    es: Boolean,
    onSelectTab: (MainTab) -> Unit
) {
    val listState = rememberLazyListState()
    val selectedIndex = MainTab.entries.indexOf(selectedTab).coerceAtLeast(0)

    LaunchedEffect(selectedIndex) {
        val layoutInfo = listState.layoutInfo
        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
        val fullyVisible = itemInfo != null &&
            itemInfo.offset >= layoutInfo.viewportStartOffset &&
            (itemInfo.offset + itemInfo.size) <= layoutInfo.viewportEndOffset
        if (!fullyVisible) {
            runCatching {
                listState.animateScrollToItem((selectedIndex - 1).coerceAtLeast(0))
            }
        }
    }

    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            itemsIndexed(MainTab.entries, key = { _, t -> t.name }) { _, tab ->
                val isSelected = tab == selectedTab
                val bg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                val fg = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(18.dp),
                    color = bg,
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label(es),
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tab.label(es),
                            color = fg,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryHubTab() {
    var sub by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr("Salud y alertas", "Health & Alerts"),
        tr("Historial", "History"),
        tr("Doze y energía", "Doze & Power"),
        tr("Wakelocks", "Wakelocks"),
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
                FilterChip(
                    selected = sub == idx,
                    onClick = { sub = idx },
                    label = { Text(label, maxLines = 1, softWrap = false) }
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            when (sub) {
                0 -> BatteryHealthScreen()
                1 -> BatteryHistoryScreen()
                2 -> BatteryTweaksScreen()
                3 -> WakelockMonitorScreen()
                4 -> DozeWhitelistScreen()
                else -> AlarmRevealerScreen()
            }
        }
    }
}

@Composable
private fun PowerAutomationHubTab(backendStatus: BackendStatus) {
    var sub by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        tr("Terminal Shell", "Shell Terminal"),
        tr("Perfiles", "Profiles"),
        tr("Reglas", "Rules"),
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
                FilterChip(
                    selected = sub == idx,
                    onClick = { sub = idx },
                    label = { Text(label, maxLines = 1, softWrap = false) }
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            when (sub) {
                0 -> TerminalScreen(initialBackendStatus = backendStatus)
                1 -> ProfilesScreen()
                2 -> AutomationRulesScreen()
                else -> NotifyHubScreen()
            }
        }
    }
}
