package dev.anjelojcr.slimdroid.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.service.FpsOverlayService
import dev.anjelojcr.slimdroid.tools.ApkExtractorManager
import dev.anjelojcr.slimdroid.tools.AppThreadingManager
import dev.anjelojcr.slimdroid.tools.CompileFilter
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.GameModeController
import dev.anjelojcr.slimdroid.tools.HwuiTweaksManager
import dev.anjelojcr.slimdroid.tools.InstalledAppSummary
import dev.anjelojcr.slimdroid.tools.MemoryBooster
import dev.anjelojcr.slimdroid.tools.RefreshRateManager
import dev.anjelojcr.slimdroid.tools.RunningProc
import dev.anjelojcr.slimdroid.tools.SystemMetricsReader
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DeveloperScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var adb by remember { mutableStateOf(DeveloperOptionsManager.isAdbEnabled(context)) }
    var adbWifi by remember { mutableStateOf(DeveloperOptionsManager.isAdbWifiEnabled(context)) }
    var alwaysFinish by remember { mutableStateOf(DeveloperOptionsManager.isAlwaysFinishActivities(context)) }
    var bgLimit by remember { mutableStateOf(DeveloperOptionsManager.isBackgroundProcessLimited(context)) }
    var showTouches by remember { mutableStateOf(DeveloperOptionsManager.isShowTouches(context)) }
    var pointerLoc by remember { mutableStateOf(DeveloperOptionsManager.isPointerLocation(context)) }
    var clockSeconds by remember { mutableStateOf(DeveloperOptionsManager.isClockSeconds(context)) }
    var disableFancyIme by remember { mutableStateOf(DeveloperOptionsManager.isFancyImeDisabled(context)) }
    var disableRotSuggest by remember { mutableStateOf(DeveloperOptionsManager.isRotationSuggestionsDisabled(context)) }
    var autoRotate by remember { mutableStateOf(DeveloperOptionsManager.isAutoRotation(context)) }
    var disableSafeVol by remember { mutableStateOf(DeveloperOptionsManager.isHighVolumeWarningDisabled(context)) }
    var forceRtl by remember { mutableStateOf(false) }
    var layoutBounds by remember { mutableStateOf(false) }
    var gpuBars by remember { mutableStateOf(false) }
    var sensorsOff by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            forceRtl = DeveloperOptionsManager.isForceRtl()
            layoutBounds = DeveloperOptionsManager.isLayoutBounds()
            gpuBars = DeveloperOptionsManager.isGpuProfiling()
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
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        toggle("SystemUI", { DeveloperOptionsManager.restartSystemUi() }) {}
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(tr("Reiniciar SystemUI", "Restart SystemUI")) }
                OutlinedButton(
                    onClick = {
                        toggle(AppLocaleManager.tr(context, "Caché", "Caches"), { DeveloperOptionsManager.clearAllAppCaches() }) {}
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(tr("Limpiar cachés", "Clear App Caches")) }
            }
        }

        item { ToggleRow(tr("Depuración USB (ADB)", "USB Debugging (ADB)"), "adb_enabled", adb) { v -> toggle("ADB", { DeveloperOptionsManager.setAdbEnabled(context, v) }) { adb = v } } }
        item { ToggleRow(tr("Depuración inalámbrica", "Wireless Debugging"), "adb_wifi_enabled", adbWifi) { v -> toggle("ADB Wi-Fi", { DeveloperOptionsManager.setAdbWifiEnabled(context, v) }) { adbWifi = v } } }
        item { ToggleRow(tr("No conservar actividades", "Don't Keep Activities"), "always_finish_activities", alwaysFinish) { v -> toggle("Activities", { DeveloperOptionsManager.setAlwaysFinishActivities(context, v) }) { alwaysFinish = v } } }
        item { ToggleRow(tr("Limitar procesos en segundo plano", "Limit Background Processes"), "max_cached_processes=1", bgLimit) { v -> toggle("BG Limit", { DeveloperOptionsManager.setBackgroundProcessLimited(context, v) }) { bgLimit = v } } }
        item { ToggleRow(tr("Mostrar toques", "Show Touches"), "show_touches", showTouches) { v -> toggle("Touches", { DeveloperOptionsManager.setShowTouches(context, v) }) { showTouches = v } } }
        item { ToggleRow(tr("Ubicación del puntero", "Pointer Location"), "pointer_location", pointerLoc) { v -> toggle("Pointer", { DeveloperOptionsManager.setPointerLocation(context, v) }) { pointerLoc = v } } }
        item { ToggleRow(tr("Mostrar límites de diseño", "Show Layout Bounds"), "debug.layout", layoutBounds) { v -> toggle("Layout Bounds", { DeveloperOptionsManager.setLayoutBounds(v) }) { layoutBounds = v } } }
        item { ToggleRow(tr("Barras de perfil GPU", "GPU Rendering Profile Bars"), "debug.hwui.profile=visual_bars", gpuBars) { v -> toggle("GPU Profile", { DeveloperOptionsManager.setGpuProfiling(v) }) { gpuBars = v } } }
        item { ToggleRow(tr("Forzar diseño RTL", "Force RTL Layout"), "debug.force_rtl", forceRtl) { v -> toggle("RTL", { DeveloperOptionsManager.setForceRtl(v) }) { forceRtl = v } } }
        item { ToggleRow(tr("Segundos en el reloj de la barra", "Status Bar Clock Seconds"), "clock_seconds", clockSeconds) { v -> toggle("Clock", { DeveloperOptionsManager.setClockSeconds(context, v) }) { clockSeconds = v } } }
        item { ToggleRow(tr("Desactivar animaciones del teclado", "Disable Fancy Keyboard Animations"), "fancy_ime_animations=0", disableFancyIme) { v -> toggle("IME", { DeveloperOptionsManager.setFancyImeDisabled(context, v) }) { disableFancyIme = v } } }
        item { ToggleRow(tr("Desactivar sugerencias de rotación", "Disable Rotation Suggestions"), "show_rotation_suggestions=0", disableRotSuggest) { v -> toggle("Rotation", { DeveloperOptionsManager.setRotationSuggestionsDisabled(context, v) }) { disableRotSuggest = v } } }
        item { ToggleRow(tr("Rotación automática de pantalla", "Auto-Rotate Screen"), "accelerometer_rotation", autoRotate) { v -> toggle("Auto-Rotate", { DeveloperOptionsManager.setAutoRotation(context, v) }) { autoRotate = v } } }
        item { ToggleRow(tr("Quitar aviso de volumen alto", "Disable High Volume Warning"), "audio_safe_volume_state=1", disableSafeVol) { v -> toggle("Volume", { DeveloperOptionsManager.setHighVolumeWarningDisabled(context, v) }) { disableSafeVol = v } } }
        item { ToggleRow(tr("Desactivar sensores (Cámara/Mic)", "Sensors Off (Camera/Mic Privacy)"), "sensor_privacy txn 9", sensorsOff) { v -> toggle("Sensors", { DeveloperOptionsManager.setSensorsOff(v) }) { sensorsOff = v } } }
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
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
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Optimizador ART (dex2oat)", "ART Compile Booster (dex2oat)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompileFilter.entries.forEach { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(f.displayLabel(es)) }
                            )
                        }
                    }
                    Text(filter.displayDesc(es), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Forzar recompilación (-f)", "Force recompile (-f)"))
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
                    ) { Text(tr("Compilar todos los paquetes (-a)", "Compile All Packages (-a)")) }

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
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconView(packageName = app.packageName, contentDescription = app.label)
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        enabled = !busy,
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
                    ) { Text(tr("Compilar", "Compile")) }
                }
            }
        }
    }
}

@Composable
fun OptimizerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var metrics by remember { mutableStateOf(SystemMetricsReader.read(context)) }
    var overlayActive by remember { mutableStateOf(FpsOverlayService.isRunning) }

    LaunchedEffect(Unit) {
        while (true) {
            metrics = withContext(Dispatchers.IO) { SystemMetricsReader.read(context) }
            delay(2000L)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Monitor de sistema y optimizador RAM", "Live System Meter & RAM Optimizer"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val ramPct = if (metrics.totalRamMb > 0) metrics.usedRamMb.toFloat() / metrics.totalRamMb else 0f
                    Text(
                        tr(
                            "RAM: ${metrics.usedRamMb} MB / ${metrics.totalRamMb} MB (${metrics.availRamMb} MB libres)",
                            "RAM: ${metrics.usedRamMb} MB / ${metrics.totalRamMb} MB (${metrics.availRamMb} MB free)"
                        )
                    )
                    LinearProgressIndicator(progress = { ramPct.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Text(
                        tr(
                            "Pantalla: ${RefreshRateManager.getActiveRate(context).toInt()} Hz · Núcleos CPU: ${metrics.cpuCoreCount}",
                            "Display: ${RefreshRateManager.getActiveRate(context).toInt()} Hz · CPU Cores: ${metrics.cpuCoreCount}"
                        )
                    )
                    metrics.maxTempCelsius?.let {
                        Text(tr("Sensor térmico máx: ${String.format("%.1f °C", it)}", "Peak Thermal Sensor: ${String.format("%.1f °C", it)}"))
                    }
                    val freqLine = metrics.cpuFreqsMhz.mapIndexed { i, mhz -> "C$i:${mhz}MHz" }.joinToString("  ")
                    Text(freqLine, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { MemoryBooster.boost() }
                                    metrics = withContext(Dispatchers.IO) { SystemMetricsReader.read(context) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "RAM liberada (am kill-all + cachés)", "RAM Boosted (am kill-all + trim caches)")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(tr("Liberar RAM ahora", "Boost RAM Now")) }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("Ventana flotante FPS / RAM / CPU", "Floating FPS / RAM / CPU Overlay"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                tr(
                                    "Muestra Hz en tiempo real, RAM, MHz de CPU y temperatura sobre otras apps.",
                                    "Displays live refresh rate, RAM, CPU MHz and temperature over all apps."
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
                                        AppLocaleManager.tr(context, "Concede primero el permiso de mostrar sobre otras apps", "Grant Display Over Other Apps permission first"),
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
                    containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("Modo Juego", "Game Mode"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                if (active) tr(
                                    "Activo — Máximos Hz, caché de texturas 96 MB, límite en segundo plano, sincronización desactivada y RAM liberada",
                                    "Active — Max Hz, 96MB Texture Cache, BG Limit, Sync Off, RAM Boosted"
                                ) else tr(
                                    "Inactivo — Restaura los Hz, caché HWUI, sincronización y procesos previos al desactivarlo",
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
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Apps protegidas / excluidas en Modo Juego", "Protected / Excluded Apps during Game Mode"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = pkgInput,
                        onValueChange = { pkgInput = it },
                        label = { Text(tr("Nombre del paquete (ej. com.discord)", "Package name (e.g. com.discord)")) },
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
                    ) { Text(tr("Agregar exclusión", "Add Exclusion")) }
                }
            }
        }

        items(exclusions.sorted(), key = { it }) { pkg ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(pkg, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = {
                        val next = exclusions - pkg
                        GameModeController.setExcludedPackages(context, next)
                        exclusions = next
                    }) { Text(tr("Quitar", "Remove")) }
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
    var angleMap by remember { mutableStateOf(DeveloperOptionsManager.getAngleDriverSelections(context)) }
    var anglePkg by remember { mutableStateOf("") }
    var angleDriver by remember { mutableStateOf("angle") }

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
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Renderizador HWUI / Skia", "HWUI / Skia Renderer"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                label = { Text(displayLabel) }
                            )
                        }
                    }

                    Text(tr("Tamaño de caché de texturas (MB)", "Texture Cache Size (MB)"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                "Caché de texturas: ${if (mb == 0) "Por defecto" else "${mb}MB"}",
                                                "Texture cache: ${if (mb == 0) "Default" else "${mb}MB"}"
                                            ) else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                label = { Text(if (mb == 0) tr("Por defecto", "Default") else "${mb} MB") }
                            )
                        }
                    }

                    OutlinedButton(onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { HwuiTweaksManager.resetAll(context) }
                            renderer = "default"; texCache = 0; dirtyRegions = false; overdraw = false; hwOverlaysOff = false
                            Toast.makeText(context, AppLocaleManager.tr(context, "Ajustes HWUI restablecidos", "HWUI tweaks reset"), Toast.LENGTH_SHORT).show()
                        }
                    }) { Text(tr("Restablecer ajustes HWUI", "Reset All HWUI Tweaks")) }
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

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Forzar driver gráfico (ANGLE vs Nativo)", "Graphics API Override (ANGLE vs Native)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = anglePkg,
                        onValueChange = { anglePkg = it },
                        label = { Text(tr("Nombre del paquete objetivo", "Target package name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("angle", "native", "default").forEach { d ->
                            FilterChip(selected = angleDriver == d, onClick = { angleDriver = d }, label = { Text(d.uppercase()) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = anglePkg.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        DeveloperOptionsManager.setAngleDriverSelection(context, anglePkg.trim(), angleDriver)
                                    }
                                    if (ok) {
                                        angleMap = DeveloperOptionsManager.getAngleDriverSelections(context)
                                        anglePkg = ""
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Driver gráfico actualizado", "Graphics driver updated")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        ) { Text(tr("Aplicar driver", "Set Driver")) }
                        OutlinedButton(onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.clearAngleDriverSelections(context) }
                                if (ok) angleMap = emptyMap()
                            }
                        }) { Text(tr("Limpiar todo", "Clear All")) }
                    }
                    angleMap.forEach { (p, d) ->
                        Text("• $p → $d", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
fun AppThreadingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clusters = remember { AppThreadingManager.readCpuClusters() }
    var procs by remember { mutableStateOf<List<RunningProc>>(emptyList()) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        procs = withContext(Dispatchers.IO) { AppThreadingManager.listUserProcesses() }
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
            Card(modifier = Modifier.fillMaxWidth()) {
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
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(proc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text("PID ${proc.pid}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        clusters.lastOrNull()?.let { big ->
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { AppThreadingManager.setAffinity(proc.pid, big.cores) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Fijado a ${big.name}", "Pinned to ${big.name}")
                                        else AppLocaleManager.tr(context, "Requiere Root o Shizuku", "Requires Root/Shizuku"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }) { Text(tr("Fijar núcleos grandes", "Pin Big Cores")) }
                        }
                        OutlinedButton(onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { AppThreadingManager.setPriority(proc.pid, -10) }
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Prioridad aumentada (-10)", "Priority boosted (-10)")
                                    else AppLocaleManager.tr(context, "Requiere Root", "Requires Root"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }) { Text(tr("Alta prioridad", "High Priority")) }
                    }
                }
            }
        }
    }
}
