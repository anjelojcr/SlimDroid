package dev.anjelojcr.slimdroid.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.service.FpsOverlayService
import dev.anjelojcr.slimdroid.service.SlimDroidWidgetProvider
import dev.anjelojcr.slimdroid.tools.ApkExtractorManager
import dev.anjelojcr.slimdroid.tools.AppThreadingManager
import dev.anjelojcr.slimdroid.tools.AutoForceStopManager
import dev.anjelojcr.slimdroid.tools.CompileFilter
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.GameModeController
import dev.anjelojcr.slimdroid.tools.HwuiTweaksManager
import dev.anjelojcr.slimdroid.tools.InstalledAppSummary
import dev.anjelojcr.slimdroid.tools.MaintenanceManager
import dev.anjelojcr.slimdroid.tools.QuickCleanResult
import dev.anjelojcr.slimdroid.tools.RunningProc
import dev.anjelojcr.slimdroid.tools.ScheduledMaintenancePrefs
import dev.anjelojcr.slimdroid.tools.SystemMeterMetric
import dev.anjelojcr.slimdroid.tools.SystemMeterPrefs
import dev.anjelojcr.slimdroid.tools.SystemMeterReader
import dev.anjelojcr.slimdroid.tools.SystemMetricsReader
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.java.LiveTelemetryChartView
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun DeveloperScreen(
    onOpenLogcat: () -> Unit = {},
    onOpenLayoutInspector: () -> Unit = {},
    onOpenColorPicker: () -> Unit = {},
    onOpenDesignTools: () -> Unit = {},
    onOpenTextExtractor: () -> Unit = {},
    onOpenDevLab: () -> Unit = {},
    onOpenIntentTester: () -> Unit = {},
    onOpenHiddenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initProps = remember { DeveloperOptionsManager.cachedDevProps }

    var adb by remember { mutableStateOf(false) }
    var adbWifi by remember { mutableStateOf(false) }
    var sensorsOff by remember { mutableStateOf(DeveloperOptionsManager.isSensorsOff(context)) }
    var stayAwake by remember { mutableStateOf(false) }

    var alwaysFinish by remember { mutableStateOf(false) }
    var bgLimit by remember { mutableStateOf(false) }

    var showTouches by remember { mutableStateOf(false) }
    var pointerLoc by remember { mutableStateOf(false) }
    var layoutBounds by remember { mutableStateOf(initProps.layoutBounds) }
    var gpuBars by remember { mutableStateOf(initProps.gpuBars) }
    var gpuOverdraw by remember { mutableStateOf(initProps.gpuOverdraw) }
    var gpuViewUpdates by remember { mutableStateOf(initProps.gpuViewUpdates) }
    var forceMsaa by remember { mutableStateOf(initProps.forceMsaa) }
    var strictMode by remember { mutableStateOf(initProps.strictMode) }
    var forceRtl by remember { mutableStateOf(initProps.forceRtl) }

    var clockSeconds by remember { mutableStateOf(false) }
    var autoRotate by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            adb = DeveloperOptionsManager.isAdbEnabled(context)
            adbWifi = DeveloperOptionsManager.isAdbWifiEnabled(context)
            stayAwake = DeveloperOptionsManager.isStayAwake(context)
            alwaysFinish = DeveloperOptionsManager.isAlwaysFinishActivities(context)
            bgLimit = DeveloperOptionsManager.isBackgroundProcessLimited(context)
            showTouches = DeveloperOptionsManager.isShowTouches(context)
            pointerLoc = DeveloperOptionsManager.isPointerLocation(context)
            clockSeconds = DeveloperOptionsManager.isClockSeconds(context)
            autoRotate = DeveloperOptionsManager.isAutoRotation(context)

            val props = DeveloperOptionsManager.readAllDevPropsBatch()
            forceRtl = props.forceRtl
            layoutBounds = props.layoutBounds
            gpuBars = props.gpuBars
            gpuOverdraw = props.gpuOverdraw
            gpuViewUpdates = props.gpuViewUpdates
            forceMsaa = props.forceMsaa
            strictMode = props.strictMode
        }
    }

    fun toggle(label: String, action: () -> Boolean, onOk: () -> Unit) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { action() }
            if (ok) onOk()
            Toast.makeText(
                context,
                if (ok) AppLocaleManager.tr(context, "$label actualizado", "$label updated")
                else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Herramientas Pro de depuración y diseño (DevTools Pro Suite)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DevShortcutTile("Logcat", tr("Logs en vivo", "Live logs"), Icons.Filled.BugReport, CategoryAccents.Performance, Modifier.weight(1f), onOpenLogcat)
                    DevShortcutTile("Layout UI", tr("Mapa + XML", "Wireframe"), Icons.Filled.Layers, CategoryAccents.Apps, Modifier.weight(1f), onOpenLayoutInspector)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DevShortcutTile(tr("Color Picker", "Color Picker"), tr("Lupa HEX/RGB", "HEX/RGB loupe"), Icons.Filled.Colorize, CategoryAccents.SystemUi, Modifier.weight(1f), onOpenColorPicker)
                    DevShortcutTile(tr("Guías y Regla", "Grid & Ruler"), tr("DP/PX + Fuentes", "DP/PX + Fonts"), Icons.Filled.GridOn, CategoryAccents.Apk, Modifier.weight(1f), onOpenDesignTools)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DevShortcutTile(tr("Copiar Texto", "Screen Text"), tr("De cualquier app", "Any screen"), Icons.Filled.TextFields, CategoryAccents.Automation, Modifier.weight(1f), onOpenTextExtractor)
                    DevShortcutTile("Dev Lab", "JSON · Hash · prop", Icons.Filled.DataObject, CategoryAccents.Device, Modifier.weight(1f), onOpenDevLab)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DevShortcutTile("Intent Tester", "URI · Extras · am", Icons.Filled.Terminal, CategoryAccents.Connectivity, Modifier.weight(1f), onOpenIntentTester)
                    DevShortcutTile(tr("Ajustes Ocultos", "Hidden Settings"), tr("48+ menús OEM", "48+ OEM menus"), Icons.Filled.SettingsSuggest, CategoryAccents.QuickTweaks, Modifier.weight(1f), onOpenHiddenSettings)
                }
            }
        }

        // Sección 1: Opciones para desarrolladores
        item {
            SectionHeader(
                title = tr("Opciones para desarrolladores", "Developer Options"),
                subtitle = tr("Depuración ADB, pantalla activa y privacidad de sensores", "ADB debugging, stay awake & hardware sensor privacy"),
                icon = Icons.Filled.Code,
                accent = CategoryAccents.Apps
            )
        }
        item { ToggleRow(tr("Depuración USB", "USB Debugging"), "adb_enabled", adb) { v -> toggle("ADB USB", { DeveloperOptionsManager.setAdbEnabled(context, v) }) { adb = v } } }
        item { ToggleRow(tr("Depuración inalámbrica", "Wireless Debugging"), "adb_wifi_enabled", adbWifi) { v -> toggle("ADB Wi-Fi", { DeveloperOptionsManager.setAdbWifiEnabled(context, v) }) { adbWifi = v } } }
        item { ToggleRow(tr("Pantalla activa al cargar", "Stay Awake While Charging"), "stay_on_while_plugged_in", stayAwake) { v -> toggle(AppLocaleManager.tr(context, "Pantalla activa", "Stay Awake"), { DeveloperOptionsManager.setStayAwake(context, v) }) { stayAwake = v } } }
        item {
            ToggleRow(
                tr("Sensores desactivados", "Sensors Off"),
                tr("Desactiva cámara, micrófono y sensores (sensor_privacy)", "Disables camera, mic & hardware sensors"),
                sensorsOff
            ) { v -> toggle(AppLocaleManager.tr(context, "Sensores", "Sensors"), { DeveloperOptionsManager.setSensorsOff(context, v) }) { sensorsOff = v } }
        }

        // Sección 2: Apps
        item {
            SectionHeader(
                title = tr("Apps", "Apps"),
                subtitle = tr("Gestión agresiva de actividades y procesos", "Aggressive activity & background process limits"),
                icon = Icons.Filled.Apps,
                accent = CategoryAccents.Apk,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        item {
            ToggleRow(
                tr("No mantener actividades", "Don't Keep Activities"),
                tr("Destruye cada actividad al salir (always_finish_activities)", "Destroys every activity on exit"),
                alwaysFinish
            ) { v -> toggle("Activities", { DeveloperOptionsManager.setAlwaysFinishActivities(context, v) }) { alwaysFinish = v } }
        }
        item {
            ToggleRow(
                tr("Limitar procesos en segundo plano", "Limit Background Processes"),
                "max_cached_processes=1",
                bgLimit
            ) { v -> toggle("BG Limit", { DeveloperOptionsManager.setBackgroundProcessLimited(context, v) }) { bgLimit = v } }
        }

        // Sección 3: Entrada y dibujo
        item {
            SectionHeader(
                title = tr("Entrada, dibujo y GPU", "Input, Drawing & GPU"),
                subtitle = tr("Depuración táctil, límites, sobredibujado GPU, MSAA y RTL", "Touch overlays, bounds, GPU overdraw, MSAA & RTL"),
                icon = Icons.Filled.TouchApp,
                accent = CategoryAccents.SystemUi,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        item { ToggleRow(tr("Mostrar toques", "Show Touches"), "show_touches", showTouches) { v -> toggle(AppLocaleManager.tr(context, "Toques", "Touches"), { DeveloperOptionsManager.setShowTouches(context, v) }) { showTouches = v } } }
        item { ToggleRow(tr("Ubicación del puntero", "Pointer Location"), "pointer_location", pointerLoc) { v -> toggle(AppLocaleManager.tr(context, "Puntero", "Pointer"), { DeveloperOptionsManager.setPointerLocation(context, v) }) { pointerLoc = v } } }
        item { ToggleRow(tr("Mostrar límites de diseño", "Show Layout Bounds"), "debug.layout", layoutBounds) { v -> toggle("Layout Bounds", { DeveloperOptionsManager.setLayoutBounds(v) }) { layoutBounds = v } } }
        item { ToggleRow(tr("Depurar sobredibujado GPU", "Debug GPU Overdraw"), "debug.hwui.overdraw=show", gpuOverdraw) { v -> toggle("GPU Overdraw", { HwuiTweaksManager.setOverdrawDebug(v) }) { gpuOverdraw = v } } }
        item { ToggleRow(tr("Perfil de renderización de GPU", "GPU Rendering Profile"), "debug.hwui.profile=visual_bars", gpuBars) { v -> toggle("GPU Profile", { DeveloperOptionsManager.setGpuProfiling(v) }) { gpuBars = v } } }
        item { ToggleRow(tr("Actualizaciones de vista GPU", "GPU View Updates"), "debug.hwui.show_dirty_regions", gpuViewUpdates) { v -> toggle("GPU Updates", { HwuiTweaksManager.setDirtyRegions(v) }) { gpuViewUpdates = v } } }
        item { ToggleRow(tr("Forzar MSAA 4x (OpenGL)", "Force 4x MSAA"), "debug.egl.force_msaa", forceMsaa) { v -> toggle("4x MSAA", { DeveloperOptionsManager.setForceMsaa(v) }) { forceMsaa = v } } }
        item { ToggleRow(tr("Modo estricto visual", "Strict Mode Visual Flash"), "persist.sys.strictmode.visual", strictMode) { v -> toggle("Strict Mode", { DeveloperOptionsManager.setStrictMode(v) }) { strictMode = v } } }
        item { ToggleRow(tr("Forzar diseño RTL", "Force RTL Layout"), "debug.force_rtl", forceRtl) { v -> toggle("RTL", { DeveloperOptionsManager.setForceRtl(v) }) { forceRtl = v } } }

        // Extras de interfaz rápida y accesos directos de sistema
        item {
            SectionHeader(
                title = tr("Sistema y accesos rápidos", "System & Quick Launchers"),
                icon = Icons.Filled.Bolt,
                accent = CategoryAccents.QuickTweaks,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        item { ToggleRow(tr("Segundos en el reloj", "Clock Seconds"), "clock_seconds", clockSeconds) { v -> toggle(AppLocaleManager.tr(context, "Reloj", "Clock"), { DeveloperOptionsManager.setClockSeconds(context, v) }) { clockSeconds = v } } }
        item { ToggleRow(tr("Rotación automática", "Auto-Rotate"), "accelerometer_rotation", autoRotate) { v -> toggle(AppLocaleManager.tr(context, "Rotación", "Auto-Rotate"), { DeveloperOptionsManager.setAutoRotation(context, v) }) { autoRotate = v } } }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.openRunningServices() }
                            if (!ok) {
                                Toast.makeText(context, AppLocaleManager.tr(context, "Requiere Shizuku/Root o ajustes OEM", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f)
                ) { Text(tr("Servicios activos", "Running Services"), maxLines = 1, softWrap = false) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.openSystemUiTuner() }
                            if (!ok) {
                                Toast.makeText(context, AppLocaleManager.tr(context, "No disponible en esta ROM", "Unavailable on this ROM"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("SystemUI Tuner", maxLines = 1, softWrap = false) }
            }
        }
    }
}

@Composable
private fun DevShortcutTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToolIconBadge(icon = icon, accent = accent, size = 36.dp, iconSize = 18.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    subtitle: String,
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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

@Composable
fun OptimizerScreen() {
    val context = LocalContext.current
    val es = isSpanishUi()

    var overlayActive by remember { mutableStateOf(FpsOverlayService.isRunning) }
    var snap by remember { mutableStateOf(SystemMeterReader.readFastLocal(context)) }
    var metricStates by remember {
        mutableStateOf(SystemMeterMetric.entries.associateWith { SystemMeterPrefs.isEnabled(context, it) })
    }
    var overlayOpacity by remember { mutableFloatStateOf(SystemMeterPrefs.getOpacity(context)) }
    var overlayTextSp by remember { mutableFloatStateOf(SystemMeterPrefs.getTextSizeSp(context)) }
    var touchThrough by remember { mutableStateOf(SystemMeterPrefs.isTouchThrough(context)) }

    val initCpu = snap.cpuTempC ?: 0f
    val initRamPct = if (snap.ramTotalMb > 0L) (snap.ramUsedMb.toFloat() * 100f / snap.ramTotalMb.toFloat()) else 0f
    var cpuHistory by remember { mutableStateOf(listOf(initCpu, initCpu)) }
    var battHistory by remember { mutableStateOf(listOf(snap.batteryTempC, snap.batteryTempC)) }
    var ramHistory by remember { mutableStateOf(listOf(initRamPct, initRamPct)) }

    LaunchedEffect(Unit) {
        while (true) {
            val next = withContext(Dispatchers.IO) { SystemMeterReader.readAll(context) }
            snap = next
            val nextRamPct = if (next.ramTotalMb > 0L) (next.ramUsedMb.toFloat() * 100f / next.ramTotalMb.toFloat()) else 0f
            cpuHistory = (cpuHistory + (next.cpuTempC ?: 0f)).takeLast(24)
            battHistory = (battHistory + next.batteryTempC).takeLast(24)
            ramHistory = (ramHistory + nextRamPct).takeLast(24)
            overlayActive = FpsOverlayService.isRunning
            delay(1500L)
        }
    }

    val enabledList = SystemMeterMetric.entries.filter { metricStates[it] == true }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Medidor del sistema", "System Meter"),
                subtitle = tr("Elige qué métricas mostrar en la superposición flotante arrastrable.", "Choose which live metrics appear on the draggable floating overlay."),
                icon = Icons.Filled.Speed,
                accent = CategoryAccents.Performance
            )
        }

        // Master Overlay Switch + Live Preview Pill
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (overlayActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = tr("Mostrar superposición", "Show Overlay"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "Ventana flotante en vivo sobre apps y juegos (puedes arrastrarla).",
                                    "Live floating HUD over apps & games (drag to reposition)."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = overlayActive,
                            onCheckedChange = { wantOn ->
                                if (wantOn && !Settings.canDrawOverlays(context)) {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr(context, "Concede primero el permiso de superposición", "Grant Display Over Other Apps permission first"),
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    val svc = Intent(context, FpsOverlayService::class.java)
                                    if (wantOn) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(svc)
                                        else context.startService(svc)
                                    } else {
                                        context.stopService(svc)
                                    }
                                    overlayActive = wantOn
                                }
                            }
                        )
                    }

                    // Live overlay preview box
                    Surface(
                        color = Color(0xFF0C121C).copy(alpha = overlayOpacity),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val previewLines = if (enabledList.isEmpty()) {
                            tr("Activa al menos una métrica abajo", "Enable at least one metric below")
                        } else {
                            enabledList.map { SystemMeterReader.formatOverlayTag(it, snap) }
                                .chunked(2)
                                .joinToString("\n") { it.joinToString("  ·  ") }
                        }
                        Text(
                            text = previewLines,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontSize = overlayTextSp.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Live Java Canvas Multi-Series Telemetry Chart (CPU / Battery / RAM)
        item {
            val cpuArr = remember(cpuHistory) { cpuHistory.toFloatArray() }
            val battArr = remember(battHistory) { battHistory.toFloatArray() }
            val ramArr = remember(ramHistory) { ramHistory.toFloatArray() }
            val cpuVal = snap.cpuTempC
            val ramPctInt = if (snap.ramTotalMb > 0L) ((snap.ramUsedMb * 100L) / snap.ramTotalMb).toInt() else 0
            val cpuLabel = if (cpuVal != null && cpuVal > 0f) "CPU ${String.format("%.1f", cpuVal)}°C" else "CPU --°C"
            val battLabel = "BAT ${String.format("%.1f", snap.batteryTempC)}°C"
            val ramLabel = "RAM $ramPctInt%"

            AndroidView(
                factory = { ctx -> LiveTelemetryChartView(ctx) },
                update = { view ->
                    view.setTelemetryData(cpuArr, battArr, ramArr, cpuLabel, battLabel, ramLabel)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            )
        }

        // Overlay Style & Position Customization Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(Icons.Filled.Tune, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                tr("Personalizar superposición", "Customize Overlay"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = {
                                SystemMeterPrefs.resetPosition(context)
                                FpsOverlayService.notifyStyleChanged(context, resetPosition = true)
                                Toast.makeText(
                                    context,
                                    AppLocaleManager.tr(context, "Posición restablecida", "Overlay position reset"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        ) { Text(tr("Centrar", "Reset Pos"), maxLines = 1, softWrap = false) }
                    }

                    Text(
                        tr("Opacidad: ${(overlayOpacity * 100).roundToInt()}%", "Opacity: ${(overlayOpacity * 100).roundToInt()}%"),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = overlayOpacity,
                        onValueChange = { v ->
                            overlayOpacity = v
                            SystemMeterPrefs.setOpacity(context, v)
                            FpsOverlayService.notifyStyleChanged(context)
                        },
                        valueRange = 0.35f..1.0f
                    )

                    Text(
                        tr("Tamaño de texto: ${overlayTextSp.roundToInt()} sp", "Text Size: ${overlayTextSp.roundToInt()} sp"),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = overlayTextSp,
                        onValueChange = { v ->
                            overlayTextSp = v
                            SystemMeterPrefs.setTextSizeSp(context, v)
                            FpsOverlayService.notifyStyleChanged(context)
                        },
                        valueRange = 9f..16f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                tr("Tocar a través (modo juego)", "Click-Through (Game Mode)"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                tr("Bloquea el arrastre para que los toques pasen al juego", "Disables dragging so taps pass straight to games"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = touchThrough,
                            onCheckedChange = { v ->
                                touchThrough = v
                                SystemMeterPrefs.setTouchThrough(context, v)
                                FpsOverlayService.notifyStyleChanged(context)
                            }
                        )
                    }
                }
            }
        }

        // All metric toggles with live values
        item {
            val totalMetrics = SystemMeterMetric.entries.size
            Text(
                text = tr("Métricas en pantalla (${enabledList.size}/$totalMetrics)", "Overlay Metrics (${enabledList.size}/$totalMetrics)"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(SystemMeterMetric.entries, key = { it.key }) { metric ->
            val enabled = metricStates[metric] == true
            val liveVal = SystemMeterReader.formatMetricValue(metric, snap)
            val icon = when (metric) {
                SystemMeterMetric.FPS -> Icons.Filled.Speed
                SystemMeterMetric.CPU_FREQ, SystemMeterMetric.GPU_FREQ -> Icons.Filled.Memory
                SystemMeterMetric.CPU_TEMP, SystemMeterMetric.BATTERY_TEMP -> Icons.Filled.Thermostat
                SystemMeterMetric.RAM -> Icons.Filled.Memory
                SystemMeterMetric.BATTERY_LEVEL, SystemMeterMetric.BATTERY_CURRENT -> Icons.Filled.BatteryChargingFull
                SystemMeterMetric.NET_SPEED -> Icons.Filled.SwapVert
            }
            val accent = when (metric) {
                SystemMeterMetric.FPS -> CategoryAccents.Connectivity
                SystemMeterMetric.CPU_FREQ, SystemMeterMetric.CPU_TEMP -> CategoryAccents.Performance
                SystemMeterMetric.GPU_FREQ -> CategoryAccents.SystemUi
                SystemMeterMetric.RAM -> CategoryAccents.Apps
                SystemMeterMetric.BATTERY_LEVEL, SystemMeterMetric.BATTERY_TEMP, SystemMeterMetric.BATTERY_CURRENT -> CategoryAccents.Battery
                SystemMeterMetric.NET_SPEED -> CategoryAccents.Connectivity
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToolIconBadge(icon = icon, accent = accent, size = 36.dp, iconSize = 18.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = metric.displayLabel(es),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = liveVal,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { v ->
                            SystemMeterPrefs.setEnabled(context, metric, v)
                            metricStates = metricStates + (metric to v)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaintenanceScreen(
    onOpenExclusions: () -> Unit,
    onOpenWhatsAppCleaner: () -> Unit,
    onOpenRamAnalyzer: () -> Unit = {},
    onOpenStorageAnalyzer: () -> Unit = {},
    onOpenAutoStart: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var metrics by remember { mutableStateOf(SystemMetricsReader.readFastRamOnly(context)) }
    var refreshMedia by remember { mutableStateOf(MaintenanceManager.isRefreshMediaEnabled(context)) }
    var exclusionCount by remember { mutableIntStateOf(AutoForceStopManager.getExclusions(context).size) }
    var busy by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<QuickCleanResult?>(null) }

    var dailyScheduleOn by remember { mutableStateOf(ScheduledMaintenancePrefs.isDailyEnabled(context)) }
    var scheduleHour by remember { mutableIntStateOf(ScheduledMaintenancePrefs.getHour(context)) }
    var cleanScreenOff by remember { mutableStateOf(ScheduledMaintenancePrefs.isCleanOnScreenOff(context)) }
    val lastAutoRunMs = remember { ScheduledMaintenancePrefs.getLastRunMs(context) }

    LaunchedEffect(Unit) {
        metrics = withContext(Dispatchers.IO) { SystemMetricsReader.read(context) }
        exclusionCount = AutoForceStopManager.getExclusions(context).size
    }

    val ramPct = if (metrics.totalRamMb > 0) metrics.usedRamMb.toFloat() / metrics.totalRamMb else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Mantenimiento del sistema", "System Maintenance"),
                subtitle = tr("Limpieza rápida de memoria, caché, apps en segundo plano y multimedia.", "One-tap RAM cleanup, cache trim, background stop & media cleaner."),
                icon = Icons.Filled.AutoFixHigh,
                accent = CategoryAccents.Device
            )
        }

        // Quick Clean Hero Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("Limpieza rápida", "Quick Clean"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusPill(
                            label = "${metrics.availRamMb} MB ${tr("libres", "free")}",
                            tone = StatusTone.ACTIVE
                        )
                    }
                    Text(
                        text = "RAM: ${metrics.usedRamMb} MB / ${metrics.totalRamMb} MB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { ramPct.coerceIn(0f, 1f) },
                        color = CategoryAccents.Device,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                    )

                    if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                    Button(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                val res = withContext(Dispatchers.IO) {
                                    val r = MaintenanceManager.runQuickClean(context, refreshMedia)
                                    SlimDroidWidgetProvider.updateAll(context)
                                    r
                                }
                                metrics = withContext(Dispatchers.IO) { SystemMetricsReader.read(context) }
                                lastResult = res
                                busy = false
                                Toast.makeText(
                                    context,
                                    AppLocaleManager.tr(
                                        context,
                                        "Limpieza lista: ${res.closedAppsCount} app(s) cerradas · +${res.ramFreedMb} MB RAM",
                                        "Quick Clean done: ${res.closedAppsCount} app(s) closed · +${res.ramFreedMb} MB RAM"
                                    ),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AutoFixHigh, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Ejecutar limpieza rápida", "Run Quick Clean"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    lastResult?.let { res ->
                        Text(
                            text = tr(
                                "Última limpieza: Caché ${if (res.cachesCleared) "✓" else "—"} · ${res.closedAppsCount} apps cerradas · +${res.ramFreedMb} MB${if (res.mediaRefreshed) " · Medios ✓" else ""}",
                                "Last run: Cache ${if (res.cachesCleared) "✓" else "—"} · ${res.closedAppsCount} apps closed · +${res.ramFreedMb} MB${if (res.mediaRefreshed) " · Media ✓" else ""}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Action 0: Deep RAM Usage Analyzer
        item {
            MaintenanceActionCard(
                title = tr("¿Qué apps consumen mi RAM?", "What Is Using My RAM?"),
                subtitle = tr("Desglose exacto de tus GB (Kernel, Sistema, Caché y ranking MB por app)", "Deep dumpsys meminfo breakdown (Kernel, OS, Cache & per-app MB ranking)"),
                icon = Icons.Filled.Memory,
                accent = CategoryAccents.Performance,
                enabled = true,
                onClick = onOpenRamAnalyzer
            )
        }

        // Action 0b: Storage & Heavy Files Analyzer
        item {
            MaintenanceActionCard(
                title = tr("Almacenamiento y archivos pesados", "Storage & Heavy Files"),
                subtitle = tr("Detecta carpetas grandes, archivos >20 MB y APKs antiguos", "Find top folders, >20 MB files & stale APK installers"),
                icon = Icons.Filled.Storage,
                accent = CategoryAccents.Automation,
                enabled = true,
                onClick = onOpenStorageAnalyzer
            )
        }

        // Action 0c: Boot Auto-Start Manager
        item {
            MaintenanceActionCard(
                title = tr("Gestor de autoarranque al encender", "Boot Auto-Start Manager"),
                subtitle = tr("Bloquea apps que inician solas al prender el teléfono", "Stop background apps from launching on boot"),
                icon = Icons.Filled.PowerSettingsNew,
                accent = CategoryAccents.Device,
                enabled = true,
                onClick = onOpenAutoStart
            )
        }

        // Toggle: Actualizar también la biblioteca multimedia
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToolIconBadge(icon = Icons.Filled.PermMedia, accent = CategoryAccents.Automation, size = 38.dp, iconSize = 19.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("Actualizar también la biblioteca multimedia", "Also Refresh Media Library"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            tr("Vuelve a indexar galería, fotos y descargas durante la limpieza", "Rescans gallery, photos & downloads during Quick Clean"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = refreshMedia,
                        onCheckedChange = { v ->
                            refreshMedia = v
                            MaintenanceManager.setRefreshMediaEnabled(context, v)
                        }
                    )
                }
            }
        }

        // Action 1: Borrar caché de todas las apps
        item {
            MaintenanceActionCard(
                title = tr("Borrar caché de todas las apps", "Clear All App Caches"),
                subtitle = tr("Ejecuta pm trim-caches para liberar espacio temporal", "Runs pm trim-caches to reclaim temporary storage"),
                icon = Icons.Filled.DeleteSweep,
                accent = CategoryAccents.Connectivity,
                enabled = !busy
            ) {
                scope.launch {
                    busy = true
                    val ok = withContext(Dispatchers.IO) { MaintenanceManager.clearAllCaches() }
                    busy = false
                    Toast.makeText(
                        context,
                        if (ok) AppLocaleManager.tr(context, "Caché de todas las apps borrada", "Cleared all app caches")
                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        // Action 2: Cerrar apps en segundo plano
        item {
            MaintenanceActionCard(
                title = tr("Cerrar apps en segundo plano", "Close Background Apps"),
                subtitle = tr("Detiene apps de usuario respetando tus exclusiones", "Force-stops user apps while skipping excluded packages"),
                icon = Icons.Filled.StopCircle,
                accent = CategoryAccents.Performance,
                enabled = !busy
            ) {
                scope.launch {
                    busy = true
                    val closed = withContext(Dispatchers.IO) { MaintenanceManager.closeBackgroundApps(context) }
                    metrics = withContext(Dispatchers.IO) { SystemMetricsReader.read(context) }
                    busy = false
                    Toast.makeText(
                        context,
                        AppLocaleManager.tr(context, "Se cerraron $closed app(s) en segundo plano", "Closed $closed background app(s)"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        // Action 3: Lista de exclusiones
        item {
            MaintenanceActionCard(
                title = tr("Lista de exclusiones", "Exclusions List"),
                subtitle = tr("$exclusionCount app(s) protegidas contra el cierre automático", "$exclusionCount app(s) protected from background closing"),
                icon = Icons.Filled.Shield,
                accent = CategoryAccents.Apps,
                enabled = true,
                onClick = onOpenExclusions
            )
        }

        // Action 4: Limpiador de WhatsApp
        item {
            MaintenanceActionCard(
                title = tr("Limpiador de WhatsApp", "WhatsApp Cleaner"),
                subtitle = tr("Escanea y elimina archivos multimedia de WA y Business", "Scan and clean WhatsApp & Business media folders"),
                icon = Icons.Filled.CleaningServices,
                accent = CategoryAccents.Battery,
                enabled = true,
                onClick = onOpenWhatsAppCleaner
            )
        }

        // Scheduled Maintenance Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ToolIconBadge(icon = Icons.Filled.Schedule, accent = CategoryAccents.SystemUi, size = 36.dp, iconSize = 18.dp)
                        Column(Modifier.weight(1f)) {
                            Text(tr("Mantenimiento programado", "Scheduled Maintenance"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                tr("Automatiza la limpieza diaria o al apagar la pantalla", "Automate daily cleanup or run on screen off"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(tr("Limpieza diaria automática", "Daily Automatic Quick Clean"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                tr("Programada cada día a las ${String.format("%02d:00", scheduleHour)}", "Scheduled daily around ${String.format("%02d:00", scheduleHour)}"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = dailyScheduleOn,
                            onCheckedChange = { v ->
                                dailyScheduleOn = v
                                ScheduledMaintenancePrefs.setDailyEnabled(context, v)
                            }
                        )
                    }

                    if (dailyScheduleOn) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(2, 3, 4, 6, 14, 23).forEach { hr ->
                                FilterChip(
                                    selected = scheduleHour == hr,
                                    onClick = {
                                        scheduleHour = hr
                                        ScheduledMaintenancePrefs.setTime(context, hr, 0)
                                    },
                                    label = { Text(String.format("%02d:00", hr), maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(tr("Limpiar al apagar pantalla", "Clean on Screen Off"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                tr("Ejecuta limpieza ligera cuando el Monitor en primer plano está activo", "Runs lightweight cleanup while Auto-Actions Watcher is running"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = cleanScreenOff,
                            onCheckedChange = { v ->
                                cleanScreenOff = v
                                ScheduledMaintenancePrefs.setCleanOnScreenOff(context, v)
                            }
                        )
                    }

                    if (lastAutoRunMs > 0L) {
                        Text(
                            text = tr(
                                "Última ejecución automática: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(lastAutoRunMs))}",
                                "Last scheduled run: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(lastAutoRunMs))}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MaintenanceActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToolIconBadge(icon = icon, accent = accent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompileBoosterScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var filter by remember { mutableStateOf(CompileFilter.SPEED_PROFILE) }
    var force by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var statusLog by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ApkExtractorManager.listInstalledApps(context) }
    }

    val visibleApps = remember(apps, query) {
        apps.filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }.take(80)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Optimizador ART (dex2oat)", "ART Compile Booster (dex2oat)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompileFilter.entries.forEach { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(f.displayLabel(es), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Text(filter.displayDesc(es), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Forzar recompilación (-f)", "Force recompile (-f)"), modifier = Modifier.weight(1f).padding(end = 12.dp))
                        Switch(checked = force, onCheckedChange = { force = it })
                    }
                    if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                statusLog = AppLocaleManager.tr(
                                    context,
                                    "Ejecutando cmd package compile -m ${filter.value} -a …",
                                    "Running cmd package compile -m ${filter.value} -a …"
                                )
                                val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.compileAllApps(filter, force) }
                                busy = false
                                statusLog = if (ok) {
                                    AppLocaleManager.tr(
                                        context,
                                        "Compilación completada para todos los paquetes (${filter.value})",
                                        "Completed compiling all packages with ${filter.value}"
                                    )
                                } else {
                                    AppLocaleManager.tr(context, "Error (requiere Shizuku o Root)", "Failed (requires Shizuku/Root)")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr("Compilar todos los paquetes (-a)", "Compile All Packages (-a)"), maxLines = 1, overflow = TextOverflow.Ellipsis) }

                    if (statusLog.isNotBlank()) {
                        Text(statusLog, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text(tr("Compilar app específica…", "Compile specific app…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(visibleApps, key = { it.packageName }) { app ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconView(packageName = app.packageName, contentDescription = app.label)
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        onClick = {
                            scope.launch {
                                busy = true
                                val ok = withContext(Dispatchers.IO) {
                                    DeveloperOptionsManager.compileApp(app.packageName, filter, force)
                                }
                                busy = false
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Compilada ${app.label}", "Compiled ${app.label}")
                                    else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) { Text(tr("Compilar", "Compile"), maxLines = 1, softWrap = false) }
                }
            }
        }
    }
}

@Composable
fun GameModeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(GameModeController.isActive(context)) }
    var exclusions by remember { mutableStateOf(GameModeController.getExcludedPackages(context)) }
    var pkgInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(tr("Modo Juego", "Game Mode"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                if (active) tr(
                                    "Activo — Máximos Hz, caché de texturas 96 MB, límite en segundo plano y RAM liberada",
                                    "Active — Max Hz, 96MB Texture Cache, BG Limit, Sync Off & RAM Boosted"
                                ) else tr(
                                    "Inactivo — Restaura los Hz, caché HWUI, sincronización y procesos al apagarlo",
                                    "Inactive — Restores previous refresh rate, HWUI cache, sync & BG limit when off"
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = active,
                            onCheckedChange = { enable ->
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        if (enable) GameModeController.enable(context)
                                        else GameModeController.disable(context)
                                    }
                                    active = GameModeController.isActive(context)
                                }
                            }
                        )
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Apps protegidas en Modo Juego", "Protected Apps during Game Mode"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = pkgInput,
                        onValueChange = { pkgInput = it },
                        label = { Text(tr("Paquete (ej. com.discord)", "Package name (e.g. com.discord)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = pkgInput.isNotBlank(),
                        onClick = {
                            val next = exclusions + pkgInput.trim()
                            GameModeController.setExcludedPackages(context, next)
                            exclusions = next
                            pkgInput = ""
                        }
                    ) { Text(tr("Agregar exclusión", "Add Exclusion"), maxLines = 1) }
                }
            }
        }

        items(exclusions.sorted(), key = { it }) { pkg ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppIconView(packageName = pkg, size = 34.dp)
                    Text(pkg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    OutlinedButton(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        onClick = {
                            val next = exclusions - pkg
                            GameModeController.setExcludedPackages(context, next)
                            exclusions = next
                        }
                    ) { Text(tr("Quitar", "Remove"), maxLines = 1, softWrap = false) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraphicsHwuiScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var renderer by remember { mutableStateOf("default") }
    var texCache by remember { mutableIntStateOf(0) }
    var dirtyRegions by remember { mutableStateOf(false) }
    var overdraw by remember { mutableStateOf(false) }
    var hwOverlaysOff by remember { mutableStateOf(HwuiTweaksManager.areHwOverlaysDisabled(context)) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            renderer = HwuiTweaksManager.getRenderer()
            texCache = HwuiTweaksManager.getTextureCacheSize()
            dirtyRegions = HwuiTweaksManager.isDirtyRegions()
            overdraw = HwuiTweaksManager.isOverdrawDebug()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Renderizador HWUI / Skia", "HWUI / Skia Renderer"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HwuiTweaksManager.rendererOptions.forEach { (key, label) ->
                            val displayLabel = if (key == "default") tr("Por defecto", "System Default") else label
                            FilterChip(
                                selected = renderer == key,
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { HwuiTweaksManager.setRenderer(key) }
                                        if (ok) renderer = key
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Renderizador: $displayLabel", "Renderer: $label")
                                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                label = { Text(displayLabel, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Text(tr("Caché de texturas (MB)", "Texture Cache Size (MB)"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        HwuiTweaksManager.textureCacheOptions.forEach { mb ->
                            FilterChip(
                                selected = texCache == mb,
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { HwuiTweaksManager.setTextureCacheSize(mb) }
                                        if (ok) texCache = mb
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(
                                                context,
                                                "Caché: ${if (mb == 0) "Por defecto" else "${mb}MB"}",
                                                "Texture cache: ${if (mb == 0) "Default" else "${mb}MB"}"
                                            ) else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                label = { Text(if (mb == 0) tr("Auto", "Default") else "${mb} MB", maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    OutlinedButton(onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { HwuiTweaksManager.resetAll(context) }
                            renderer = "default"; texCache = 0; dirtyRegions = false; overdraw = false; hwOverlaysOff = false
                            Toast.makeText(context, AppLocaleManager.tr(context, "Ajustes HWUI restablecidos", "HWUI tweaks reset"), Toast.LENGTH_SHORT).show()
                        }
                    }) { Text(tr("Restablecer HWUI", "Reset HWUI Tweaks"), maxLines = 1) }
                }
            }
        }

        item {
            ToggleRow(
                tr("Desactivar superposiciones HW", "Disable HW Overlays"),
                tr("SurfaceFlinger txn 1008 (usar siempre composición GPU)", "SurfaceFlinger txn 1008 (always use GPU compositing)"),
                hwOverlaysOff
            ) { v ->
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { HwuiTweaksManager.setHwOverlaysDisabled(context, v) }
                    if (ok) hwOverlaysOff = v
                    Toast.makeText(
                        context,
                        if (ok) AppLocaleManager.tr(context, "Superposiciones HW actualizadas", "HW Overlays updated")
                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
        item {
            ToggleRow(tr("Mostrar regiones sucias de GPU", "Show GPU Dirty Regions"), "debug.hwui.show_dirty_regions", dirtyRegions) { v ->
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { HwuiTweaksManager.setDirtyRegions(v) }
                    if (ok) dirtyRegions = v
                }
            }
        }
        item {
            ToggleRow(tr("Depurar sobredibujado GPU", "Debug GPU Overdraw"), "debug.hwui.overdraw=show", overdraw) { v ->
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { HwuiTweaksManager.setOverdrawDebug(v) }
                    if (ok) overdraw = v
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppThreadingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var clusters by remember { mutableStateOf<List<dev.anjelojcr.slimdroid.tools.CpuCluster>>(emptyList()) }
    var procs by remember { mutableStateOf<List<RunningProc>>(emptyList()) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            clusters = AppThreadingManager.readCpuClusters()
            procs = AppThreadingManager.listUserProcesses()
        }
    }

    val filtered = remember(procs, query) {
        procs.filter { query.isBlank() || it.name.contains(query, true) }.take(60)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("Topología de clústeres CPU", "CPU Topology Clusters"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    clusters.forEach { c ->
                        Text(
                            tr(
                                "${c.name}: núcleos ${c.cores.joinToString(",")} (máx ${c.maxFreqMhz} MHz)",
                                "${c.name}: cores ${c.cores.joinToString(",")} (max ${c.maxFreqMhz} MHz)"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text(tr("Filtrar procesos en ejecución…", "Filter running processes…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.pid }) { proc ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppIconView(packageName = proc.name.substringBefore(':'), size = 34.dp)
                        Column(Modifier.weight(1f)) {
                            Text(proc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("PID ${proc.pid}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        clusters.lastOrNull()?.let { big ->
                            OutlinedButton(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { AppThreadingManager.setAffinity(proc.pid, big.cores) }
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Fijado a ${big.name}", "Pinned to ${big.name}")
                                            else AppLocaleManager.tr(context, "Requiere Root o Shizuku", "Requires Root/Shizuku"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            ) { Text(tr("Núcleos grandes", "Pin Big Cores"), maxLines = 1, softWrap = false) }
                        }
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { AppThreadingManager.setPriority(proc.pid, -10) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Prioridad aumentada (-10)", "Priority boosted (-10)")
                                        else AppLocaleManager.tr(context, "Requiere Root", "Requires Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        ) { Text(tr("Alta prioridad", "High Priority"), maxLines = 1, softWrap = false) }
                    }
                }
            }
        }
    }
}
