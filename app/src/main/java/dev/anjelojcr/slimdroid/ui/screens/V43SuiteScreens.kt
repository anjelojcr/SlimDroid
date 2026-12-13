package dev.anjelojcr.slimdroid.ui.screens

import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.service.ForegroundAppWatcherService
import dev.anjelojcr.slimdroid.tools.ApkExtractorManager
import dev.anjelojcr.slimdroid.tools.AppBackupManager
import dev.anjelojcr.slimdroid.tools.AppBackupManifest
import dev.anjelojcr.slimdroid.tools.AutomationRule
import dev.anjelojcr.slimdroid.tools.AutomationRuleManager
import dev.anjelojcr.slimdroid.tools.BackupBundleInfo
import dev.anjelojcr.slimdroid.tools.InstalledAppSummary
import dev.anjelojcr.slimdroid.tools.LanScanReport
import dev.anjelojcr.slimdroid.tools.LanScannerManager
import dev.anjelojcr.slimdroid.tools.RuleActionType
import dev.anjelojcr.slimdroid.tools.RuleTriggerType
import dev.anjelojcr.slimdroid.tools.SnapshotDiffItem
import dev.anjelojcr.slimdroid.tools.SystemHealthAuditor
import dev.anjelojcr.slimdroid.tools.SystemHealthReport
import dev.anjelojcr.slimdroid.tools.SystemSnapshot
import dev.anjelojcr.slimdroid.tools.SystemSnapshotManager
import dev.anjelojcr.slimdroid.tools.WakelockMonitorManager
import dev.anjelojcr.slimdroid.tools.WakelockReport
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.java.LiveSensorChartView
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

// ═══════════════════════════════════════════════════════════════════════════════
// 1. WAKELOCK & STANDBY DRAIN MONITOR SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WakelockMonitorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<WakelockReport?>(null) }
    var loading by remember { mutableStateOf(true) }

    suspend fun reload() {
        loading = true
        report = withContext(Dispatchers.IO) { WakelockMonitorManager.inspect(context) }
        loading = false
    }

    LaunchedEffect(Unit) { reload() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Monitor de Wakelocks y Reposo", "Wakelock & Standby Drain Monitor"),
                subtitle = tr(
                    "Detecta qué apps o procesos del kernel impiden dormir al teléfono y drenan batería con la pantalla apagada.",
                    "Shows which apps or kernel locks keep your phone awake and drain battery while screen is off."
                ),
                icon = Icons.Filled.BatteryAlert,
                accent = CategoryAccents.Battery
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                report?.let { r ->
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        StatusPill("Doze: ${r.dozeState}", if (r.dozeState.contains("IDLE", true)) StatusTone.ACTIVE else StatusTone.INFO)
                        StatusPill("${r.activeLocks.size} ${tr("activos", "active")}", if (r.activeLocks.size > 3) StatusTone.WARNING else StatusTone.ACTIVE)
                    }
                }
                OutlinedButton(enabled = !loading, onClick = { scope.launch { reload() } }) {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Actualizar", "Refresh"), maxLines = 1, softWrap = false)
                }
            }
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        report?.let { r ->
            if (!r.hasPrivilegedData) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            tr("Conecta Shizuku o Root para inspeccionar dumpsys power y batterystats.", "Connect Shizuku or Root to inspect dumpsys power and batterystats."),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                item {
                    Text(
                        tr("Wakelocks activos ahora (${r.activeLocks.size})", "Active Wake Locks Now (${r.activeLocks.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (r.activeLocks.isEmpty()) {
                    item { Text(tr("Ningún wakelock activo en este instante.", "No active wake locks right now."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(r.activeLocks) { wl ->
                        WakelockRowCard(
                            tag = wl.tag,
                            owner = wl.owner,
                            meta = tr("Activo ahora", "Held now"),
                            isKernel = wl.isKernel,
                            onRestrict = if (wl.owner.contains('.')) {
                                {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { WakelockMonitorManager.restrictPackage(wl.owner) }
                                        Toast.makeText(context, if (ok) AppLocaleManager.tr(context, "App restringida", "App restricted") else AppLocaleManager.tr(context, "Error", "Failed"), Toast.LENGTH_SHORT).show()
                                        reload()
                                    }
                                }
                            } else null
                        )
                    }
                }

                item {
                    Text(
                        tr("Mayores consumidores en reposo (${r.topDrainers.size})", "Top Standby Drainers (${r.topDrainers.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(r.topDrainers) { wl ->
                    WakelockRowCard(
                        tag = wl.tag,
                        owner = wl.owner,
                        meta = "${WakelockMonitorManager.formatDuration(wl.durationMs)} · ${wl.count}x",
                        isKernel = wl.isKernel,
                        onRestrict = if (!wl.isKernel && wl.owner.contains('.')) {
                            {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { WakelockMonitorManager.restrictPackage(wl.owner) }
                                    Toast.makeText(context, if (ok) AppLocaleManager.tr(context, "App restringida", "App restricted") else AppLocaleManager.tr(context, "Error", "Failed"), Toast.LENGTH_SHORT).show()
                                    reload()
                                }
                            }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun WakelockRowCard(
    tag: String,
    owner: String,
    meta: String,
    isKernel: Boolean,
    onRestrict: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tag, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$owner · $meta", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (isKernel) {
                StatusPill("Kernel", StatusTone.INFO)
            } else if (onRestrict != null) {
                TextButton(onClick = onRestrict, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                    Text(tr("Restringir", "Restrict"), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 2. LOCAL LAN DEVICE SCANNER SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun LanScannerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<LanScanReport?>(null) }
    var scanning by remember { mutableStateOf(true) }

    suspend fun scan() {
        scanning = true
        report = withContext(Dispatchers.IO) { LanScannerManager.scanSubnet(context) }
        scanning = false
    }

    LaunchedEffect(Unit) { scan() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Escáner de Red Local (LAN)", "Local LAN Device Scanner"),
                subtitle = tr(
                    "Descubre qué dispositivos están conectados a tu propio Wi-Fi/router con IP, MAC, fabricante OUI y latencia.",
                    "Discover devices connected to your own Wi-Fi router with IP, MAC, OUI vendor and ping RTT."
                ),
                icon = Icons.Filled.Router,
                accent = CategoryAccents.Connectivity
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val r = report
                        Text(
                            if (r == null || r.localIp.isBlank()) tr("Conéctate a Wi-Fi para escanear", "Connect to Wi-Fi to scan")
                            else "${r.subnetPrefix} · ${r.devices.size} ${tr("equipos", "devices")}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (r != null && r.localIp.isNotBlank()) {
                            Text("IP: ${r.localIp} · GW: ${r.gatewayIp}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                    Button(enabled = !scanning, onClick = { scope.launch { scan() } }) {
                        Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Escanear", "Scan"), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        if (scanning) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        report?.let { r ->
            items(r.devices, key = { it.ip }) { dev ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolIconBadge(
                            icon = if (dev.isGateway) Icons.Filled.Router else Icons.Filled.Devices,
                            accent = if (dev.isGateway) CategoryAccents.Connectivity else CategoryAccents.Device,
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(dev.ip, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                if (dev.isGateway) StatusPill("Router", StatusTone.ACTIVE)
                                if (dev.isLocalDevice) StatusPill(tr("Este equipo", "This Phone"), StatusTone.INFO)
                            }
                            Text(
                                buildString {
                                    append(dev.vendor)
                                    if (dev.mac.isNotBlank()) append(" · ${dev.mac}")
                                    if (dev.hostname.isNotBlank()) append(" · ${dev.hostname}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (dev.rttMs > 0) {
                            StatusPill("${dev.rttMs} ms", StatusTone.ACTIVE)
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 3. LIVE HARDWARE SENSORS MONITOR (Native Java Canvas + Compass + Level)
// ═══════════════════════════════════════════════════════════════════════════════

private data class SensorChoice(
    val type: Int,
    val titleEs: String,
    val titleEn: String,
    val unit: String,
    val maxRange: Float
)

@Composable
fun SensorsMonitorScreen() {
    val context = LocalContext.current
    val es = isSpanishUi()
    val sm = remember { context.getSystemService(SensorManager::class.java) }
    val allHardwareSensors = remember { runCatching { sm?.getSensorList(Sensor.TYPE_ALL).orEmpty() }.getOrDefault(emptyList()) }

    val choices = remember {
        listOf(
            SensorChoice(Sensor.TYPE_ACCELEROMETER, "Acelerómetro", "Accelerometer", "m/s²", 15f),
            SensorChoice(Sensor.TYPE_GYROSCOPE, "Giroscopio", "Gyroscope", "rad/s", 6f),
            SensorChoice(Sensor.TYPE_MAGNETIC_FIELD, "Magnetómetro", "Magnetometer", "µT", 80f),
            SensorChoice(Sensor.TYPE_LIGHT, "Luz Ambiental", "Ambient Light", "lux", 500f),
            SensorChoice(Sensor.TYPE_PROXIMITY, "Proximidad", "Proximity", "cm", 10f),
            SensorChoice(Sensor.TYPE_PRESSURE, "Barómetro", "Barometer", "hPa", 1100f)
        )
    }

    var selected by remember { mutableStateOf(choices.first()) }
    var chartViewRef by remember { mutableStateOf<LiveSensorChartView?>(null) }
    var curX by remember { mutableFloatStateOf(0f) }
    var curY by remember { mutableFloatStateOf(0f) }
    var curZ by remember { mutableFloatStateOf(0f) }
    var pitchDeg by remember { mutableFloatStateOf(0f) }
    var rollDeg by remember { mutableFloatStateOf(0f) }
    var azimuthDeg by remember { mutableIntStateOf(0) }

    val hasSelectedSensor = remember(selected) { sm?.getDefaultSensor(selected.type) != null }

    DisposableEffect(selected, chartViewRef) {
        val mgr = sm
        val sensor = mgr?.getDefaultSensor(selected.type)
        val accelSensor = mgr?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = mgr?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val lastAccel = FloatArray(3)
        val lastMag = FloatArray(3)
        var gotAccel = false
        var gotMag = false
        val rotMat = FloatArray(9)
        val orient = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values.getOrElse(0) { 0f }
                val y = event.values.getOrElse(1) { 0f }
                val z = event.values.getOrElse(2) { 0f }
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    lastAccel[0] = x; lastAccel[1] = y; lastAccel[2] = z; gotAccel = true
                    pitchDeg = Math.toDegrees(atan2(y.toDouble(), sqrt((x * x + z * z).toDouble()))).toFloat()
                    rollDeg = Math.toDegrees(atan2(-x.toDouble(), z.toDouble())).toFloat()
                }
                if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    lastMag[0] = x; lastMag[1] = y; lastMag[2] = z; gotMag = true
                }
                if (gotAccel && gotMag && SensorManager.getRotationMatrix(rotMat, null, lastAccel, lastMag)) {
                    SensorManager.getOrientation(rotMat, orient)
                    azimuthDeg = ((Math.toDegrees(orient[0].toDouble()) + 360.0) % 360.0).roundToInt()
                }
                if (event.sensor.type == selected.type) {
                    curX = x; curY = y; curZ = z
                    chartViewRef?.pushSample(x, y, z)
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (mgr != null) {
            sensor?.let { mgr.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            if (accelSensor != null && selected.type != Sensor.TYPE_ACCELEROMETER) {
                mgr.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
            }
            if (magSensor != null && selected.type != Sensor.TYPE_MAGNETIC_FIELD) {
                mgr.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
        onDispose {
            runCatching { mgr?.unregisterListener(listener) }
        }
    }

    val cardinal = remember(azimuthDeg) {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
        dirs[((azimuthDeg + 22) / 45) % 8]
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Monitor de Sensores en Vivo", "Live Hardware Sensors Monitor"),
                subtitle = tr(
                    "Gráfica Java Canvas de 3 ejes, brújula, nivel de inclinación e inventario completo (${allHardwareSensors.size} sensores).",
                    "3-axis Java Canvas waveform, live compass, spirit level & full hardware sensor inventory (${allHardwareSensors.size} sensors)."
                ),
                icon = Icons.Filled.Sensors,
                accent = CategoryAccents.Device
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                choices.forEach { ch ->
                    FilterChip(
                        selected = selected == ch,
                        onClick = { selected = ch },
                        label = { Text(if (es) ch.titleEs else ch.titleEn) }
                    )
                }
            }
        }
        item {
            if (!hasSelectedSensor) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        tr("Este teléfono no tiene sensor de tipo ${selected.titleEs}.", "This device does not include a ${selected.titleEn} sensor."),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        LiveSensorChartView(ctx).also { v ->
                            v.configure(if (es) selected.titleEs else selected.titleEn, selected.unit, selected.maxRange)
                            chartViewRef = v
                        }
                    },
                    update = { v ->
                        v.configure(if (es) selected.titleEs else selected.titleEn, selected.unit, selected.maxRange)
                        chartViewRef = v
                    },
                    modifier = Modifier.fillMaxWidth().height(190.dp)
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Explore, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(tr("Brújula", "Compass"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Text("$azimuthDeg° $cardinal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tr("Nivel (Inclinación)", "Tilt Level"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                            String.format(Locale.US, "P:%.1f° R:%.1f°", pitchDeg, rollDeg),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
        item {
            Text(
                tr("Sensores físicos detectados (${allHardwareSensors.size})", "Detected Hardware Sensors (${allHardwareSensors.size})"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(allHardwareSensors.take(40)) { s ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(s.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${s.vendor} · ${String.format(Locale.US, "%.2f", s.power)} mA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    StatusPill("Type ${s.type}", StatusTone.INFO)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 4. APPS BACKUP & RESTORE SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun AppBackupScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) } // 0 = Create, 1 = Saved Backups
    var userApps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var selectedPkgs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var includeApks by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var progressText by remember { mutableStateOf("") }

    var backups by remember { mutableStateOf<List<BackupBundleInfo>>(emptyList()) }
    var inspectingBundle by remember { mutableStateOf<Pair<BackupBundleInfo, AppBackupManifest>?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            userApps = ApkExtractorManager.listInstalledApps(context).filter { !it.isSystemApp }
            backups = AppBackupManager.listBackups()
        }
    }

    val filteredApps = remember(userApps, query) {
        userApps.filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }.take(120)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Respaldo y Restauración de Apps", "Apps Backup & Restore"),
                subtitle = tr(
                    "Exporta tus APKs de usuario junto con su manifiesto JSON de permisos a Download/DroidForge/Backups y restaura en 1 toque.",
                    "Export user APKs + JSON permission manifests to Download/DroidForge/Backups and restore silently in 1 tap."
                ),
                icon = Icons.Filled.Backup,
                accent = CategoryAccents.Apk
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text(tr("Crear respaldo", "Create Backup")) })
                FilterChip(selected = tab == 1, onClick = {
                    tab = 1
                    scope.launch { backups = withContext(Dispatchers.IO) { AppBackupManager.listBackups() } }
                }, label = { Text(tr("Guardados (${backups.size})", "Saved (${backups.size})")) })
            }
        }

        if (tab == 0) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("Incluir archivos .apk (recomendado)", "Include .apk binaries (recommended)"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(checked = includeApks, onCheckedChange = { includeApks = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { selectedPkgs = if (selectedPkgs.size == userApps.size) emptySet() else userApps.map { it.packageName }.toSet() },
                                modifier = Modifier.weight(1f)
                            ) { Text(if (selectedPkgs.size == userApps.size) tr("Ninguna", "Clear") else tr("Todas (${userApps.size})", "All (${userApps.size})"), maxLines = 1, softWrap = false) }
                            Button(
                                enabled = selectedPkgs.isNotEmpty() && !busy,
                                onClick = {
                                    val chosen = userApps.filter { it.packageName in selectedPkgs }
                                    scope.launch {
                                        busy = true
                                        val created = withContext(Dispatchers.IO) {
                                            AppBackupManager.createBackup(context, chosen, includeApks) { done, tot, lbl ->
                                                progressText = "$done/$tot · $lbl"
                                            }
                                        }
                                        backups = withContext(Dispatchers.IO) { AppBackupManager.listBackups() }
                                        busy = false
                                        progressText = ""
                                        Toast.makeText(
                                            context,
                                            if (created != null) AppLocaleManager.tr(context, "Respaldo creado: ${created.name}", "Backup saved: ${created.name}")
                                            else AppLocaleManager.tr(context, "Error creando respaldo", "Backup failed"),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(tr("Respaldar (${selectedPkgs.size})", "Backup (${selectedPkgs.size})"), maxLines = 1, softWrap = false) }
                        }
                        if (busy) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(progressText, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(tr("Filtrar apps de usuario…", "Filter user apps…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filteredApps, key = { it.packageName }) { app ->
                val checked = app.packageName in selectedPkgs
                Surface(
                    onClick = { selectedPkgs = if (checked) selectedPkgs - app.packageName else selectedPkgs + app.packageName },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Checkbox(checked = checked, onCheckedChange = { selectedPkgs = if (it) selectedPkgs + app.packageName else selectedPkgs - app.packageName })
                        AppIconView(packageName = app.packageName, size = 34.dp)
                        Column(Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${app.packageName} · ${Formatter.formatShortFileSize(context, app.totalBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        } else {
            if (backups.isEmpty()) {
                item { Text(tr("Aún no hay respaldos guardados en Download/DroidForge/Backups.", "No backups saved yet in Download/DroidForge/Backups."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(backups, key = { it.name }) { bundle ->
                Surface(
                    onClick = {
                        scope.launch {
                            val mf = withContext(Dispatchers.IO) { AppBackupManager.loadManifest(bundle) }
                            if (mf != null) inspectingBundle = bundle to mf
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(bundle.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${bundle.appCount} apps · ${Formatter.formatShortFileSize(context, bundle.totalBytes)} · ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(bundle.createdAtMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            scope.launch {
                                withContext(Dispatchers.IO) { bundle.dir.deleteRecursively() }
                                backups = withContext(Dispatchers.IO) { AppBackupManager.listBackups() }
                            }
                        }) { Icon(Icons.Filled.Delete, contentDescription = tr("Eliminar", "Delete")) }
                    }
                }
            }
        }
    }

    inspectingBundle?.let { (bundle, manifest) ->
        AlertDialog(
            onDismissRequest = { inspectingBundle = null },
            title = { Text("${bundle.name} (${manifest.apps.size})") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.height(340.dp)) {
                    items(manifest.apps) { rec ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f).padding(end = 6.dp)) {
                                Text(rec.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${rec.packageName} · ${rec.grantedPermissions.size} perms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (rec.apkFileName != null) {
                                TextButton(onClick = {
                                    scope.launch {
                                        val (ok, msg) = withContext(Dispatchers.IO) { AppBackupManager.restoreApp(bundle, rec) }
                                        Toast.makeText(context, if (ok) AppLocaleManager.tr(context, "Restaurada: ${rec.label}", "Restored: ${rec.label}") else msg, Toast.LENGTH_SHORT).show()
                                    }
                                }) { Text(tr("Restaurar", "Restore")) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inspectingBundle = null }) { Text(tr("Cerrar", "Close")) } }
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 5. RULE AUTOMATION ENGINE SCREEN ("Si pasa X -> Haz Y")
// ═══════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationRulesScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var rules by remember { mutableStateOf(AutomationRuleManager.getAll(context)) }
    var watcherRunning by remember { mutableStateOf(ForegroundAppWatcherService.isRunning) }
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Motor de Automatización (Reglas)", "Rule Automation Engine (If-X-Then-Y)"),
                subtitle = tr(
                    "Dispara acciones automáticas al abrir apps, bajar la batería, conectar audífonos/cargador o unirte a un Wi-Fi.",
                    "Automatically fire actions on app launch, low battery, headset/charger plug, or Wi-Fi SSID connection."
                ),
                icon = Icons.Filled.AutoAwesome,
                accent = CategoryAccents.Automation
            )
        }
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (watcherRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(tr("Motor de eventos activo", "Event Engine Active"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            tr("Ejecuta reglas automáticamente en segundo plano.", "Evaluates enabled rules automatically in background."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = watcherRunning, onCheckedChange = { on ->
                        val svc = Intent(context, ForegroundAppWatcherService::class.java)
                        if (on) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(svc)
                            else context.startService(svc)
                        } else {
                            context.stopService(svc)
                        }
                        watcherRunning = on
                    })
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Plantillas rápidas (1 toque)", "Starter Templates (1-Tap)"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Button(onClick = { showAdd = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Nueva regla", "New Rule"), maxLines = 1, softWrap = false)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AutomationRuleManager.starterTemplates.forEach { tpl ->
                        AssistChip(
                            onClick = {
                                val next = rules + tpl.copy(id = "r_${System.currentTimeMillis()}")
                                rules = next
                                AutomationRuleManager.saveAll(context, next)
                                Toast.makeText(context, AppLocaleManager.tr(context, "Regla agregada", "Rule added"), Toast.LENGTH_SHORT).show()
                            },
                            label = { Text(tpl.name, maxLines = 1) }
                        )
                    }
                }
            }
        }

        if (rules.isEmpty()) {
            item {
                Text(
                    tr("Agrega una plantilla arriba o crea tu propia regla personalizada.", "Pick a starter template above or create your own rule."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(rules, key = { it.id }) { rule ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(rule.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "SI: ${rule.trigger.label(es)} ${rule.triggerParam}\n→ ${rule.action.label(es)}: ${rule.actionParam}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { AutomationRuleManager.executeAction(context, rule) }
                            Toast.makeText(context, if (ok) AppLocaleManager.tr(context, "Acción ejecutada", "Action executed") else AppLocaleManager.tr(context, "Falló (Shizuku/Root)", "Failed (Shizuku/Root)"), Toast.LENGTH_SHORT).show()
                        }
                    }, modifier = Modifier.size(34.dp)) { Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.primary) }
                    Switch(checked = rule.enabled, onCheckedChange = { en ->
                        val next = rules.map { if (it.id == rule.id) it.copy(enabled = en) else it }
                        rules = next
                        AutomationRuleManager.saveAll(context, next)
                    })
                    IconButton(onClick = {
                        val next = rules.filterNot { it.id == rule.id }
                        rules = next
                        AutomationRuleManager.saveAll(context, next)
                    }, modifier = Modifier.size(34.dp)) { Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf(RuleTriggerType.APP_OPENED) }
        var tParam by remember { mutableStateOf("") }
        var action by remember { mutableStateOf(RuleActionType.SET_REFRESH_RATE) }
        var aParam by remember { mutableStateOf("120") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(tr("Nueva regla de automatización", "New Automation Rule")) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(380.dp)) {
                    item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Nombre", "Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { Text(tr("Cuando ocurra (Trigger):", "When (Trigger):"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RuleTriggerType.entries.forEach { t ->
                                FilterChip(selected = trigger == t, onClick = { trigger = t }, label = { Text(t.label(es)) })
                            }
                        }
                    }
                    if (trigger.needsParam) {
                        item { OutlinedTextField(value = tParam, onValueChange = { tParam = it }, label = { Text(trigger.hint(es)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    }
                    item { Text(tr("Entonces ejecutar (Acción):", "Then (Action):"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RuleActionType.entries.forEach { a ->
                                FilterChip(selected = action == a, onClick = { action = a }, label = { Text(a.label(es)) })
                            }
                        }
                    }
                    item { OutlinedTextField(value = aParam, onValueChange = { aParam = it }, label = { Text(action.hint(es)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                }
            },
            confirmButton = {
                Button(enabled = aParam.isNotBlank(), onClick = {
                    val label = name.trim().ifBlank { "${trigger.label(es)} → ${action.label(es)}" }
                    val next = rules + AutomationRule("r_${System.currentTimeMillis()}", label, true, trigger, tParam.trim(), action, aParam.trim())
                    rules = next
                    AutomationRuleManager.saveAll(context, next)
                    showAdd = false
                }) { Text(tr("Guardar", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(tr("Cancelar", "Cancel")) } }
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 6. 1-TAP SYSTEM HEALTH SCORE SCREEN ("Salud Total 0-100")
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun HealthScoreScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var report by remember { mutableStateOf<SystemHealthReport?>(null) }
    var busy by remember { mutableStateOf(true) }

    suspend fun audit() {
        busy = true
        report = withContext(Dispatchers.IO) { SystemHealthAuditor.runAudit(context) }
        busy = false
    }

    LaunchedEffect(Unit) { audit() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Salud Total del Sistema", "System Health Score"),
                subtitle = tr(
                    "Auditoría integral en 1 toque: RAM, temperatura, almacenamiento, DNS cifrado, certificados CA y seguridad ADB.",
                    "1-tap comprehensive audit: RAM, thermals, storage, encrypted DNS, user CA certs and ADB hygiene."
                ),
                icon = Icons.Filled.HealthAndSafety,
                accent = CategoryAccents.Device
            )
        }
        if (busy) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        report?.let { r ->
            val scoreColor = when {
                r.score >= 85 -> Color(0xFF10B981)
                r.score >= 65 -> Color(0xFF38BDF8)
                r.score >= 45 -> Color(0xFFF59E0B)
                else -> Color(0xFFEF4444)
            }
            val hasFixable = r.items.any { !it.passed && it.autoFixable }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("${r.score}/100", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.ExtraBold, color = scoreColor, fontFamily = FontFamily.Monospace)
                        StatusPill(
                            label = r.grade(es),
                            tone = if (r.score >= 80) StatusTone.ACTIVE else if (r.score >= 55) StatusTone.WARNING else StatusTone.DANGER
                        )
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = hasFixable && !busy,
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val (fixed, updated) = withContext(Dispatchers.IO) { SystemHealthAuditor.optimizeAll(context, r) }
                                        report = updated
                                        busy = false
                                        Toast.makeText(context, AppLocaleManager.tr(context, "Optimizaciones aplicadas: $fixed", "Applied $fixed optimization(s)"), Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(tr("Optimizar todo", "Optimize All"), maxLines = 1, softWrap = false) }
                            OutlinedButton(enabled = !busy, onClick = { scope.launch { audit() } }) {
                                Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            items(r.items, key = { it.id }) { check ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = if (check.passed) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (check.passed) Color(0xFF10B981) else Color(0xFFF59E0B),
                            modifier = Modifier.size(22.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(check.title(es), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(check.detail(es), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!check.passed) {
                            StatusPill("-${check.penalty}", StatusTone.WARNING)
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 7. SYSTEM SNAPSHOT ("Antes vs Después" Diff & 1-Tap Revert)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun SystemSnapshotScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var snapshots by remember { mutableStateOf(SystemSnapshotManager.getAll(context)) }
    var snapName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var activeDiff by remember { mutableStateOf<Pair<SystemSnapshot, List<SnapshotDiffItem>>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Snapshot del Sistema (Antes / Después)", "System Snapshot & Diff Revert"),
                subtitle = tr(
                    "Guarda una foto de tus ajustes Global/Secure/System y paquetes desactivados antes de probar tweaks, compara cambios y revierte en 1 toque.",
                    "Capture a snapshot of your system settings & disabled packages before tweaking, inspect exact diffs and revert in 1 tap."
                ),
                icon = Icons.Filled.CameraAlt,
                accent = CategoryAccents.QuickTweaks
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = snapName,
                        onValueChange = { snapName = it },
                        placeholder = { Text(tr("Nombre (ej. Antes de Debloat)", "Label (e.g. Before Tweaks)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                val snap = withContext(Dispatchers.IO) {
                                    SystemSnapshotManager.captureCurrent(context, snapName.trim().ifBlank { "Snapshot ${snapshots.size + 1}" })
                                }
                                snapshots = SystemSnapshotManager.save(context, snap)
                                snapName = ""
                                busy = false
                                Toast.makeText(context, AppLocaleManager.tr(context, "Snapshot guardado", "Snapshot captured"), Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CameraAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Tomar foto del estado actual", "Capture Current Snapshot"))
                    }
                    if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        activeDiff?.let { (snap, diffs) ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                tr("Diff vs \"${snap.name}\" (${diffs.size})", "Diff vs \"${snap.name}\" (${diffs.size})"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (diffs.isNotEmpty()) {
                                Button(
                                    enabled = !busy,
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            val (ok, count) = withContext(Dispatchers.IO) { SystemSnapshotManager.revertDiffs(diffs) }
                                            val nowSnap = withContext(Dispatchers.IO) { SystemSnapshotManager.captureCurrent(context, "now") }
                                            activeDiff = snap to SystemSnapshotManager.diff(snap, nowSnap)
                                            busy = false
                                            Toast.makeText(
                                                context,
                                                if (ok) AppLocaleManager.tr(context, "Revertidos $count cambios", "Reverted $count changes")
                                                else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.Restore, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Revertir", "Revert"), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        if (diffs.isEmpty()) {
                            Text(tr("Sin diferencias: el sistema está idéntico a este snapshot.", "No differences: system matches this snapshot."), style = MaterialTheme.typography.bodySmall)
                        } else {
                            diffs.take(40).forEach { d ->
                                Text(
                                    "[${d.scope}] ${d.key}: ${d.beforeValue} → ${d.afterValue}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                tr("Snapshots guardados (${snapshots.size})", "Saved Snapshots (${snapshots.size})"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(snapshots, key = { it.id }) { snap ->
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(snap.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(snap.createdAtMs))} · ${snap.disabledPackages.size} pkgs off",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        onClick = {
                            scope.launch {
                                busy = true
                                val current = withContext(Dispatchers.IO) { SystemSnapshotManager.captureCurrent(context, "now") }
                                activeDiff = snap to SystemSnapshotManager.diff(snap, current)
                                busy = false
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.CompareArrows, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Diff", maxLines = 1, softWrap = false)
                    }
                    IconButton(onClick = {
                        snapshots = SystemSnapshotManager.delete(context, snap.id)
                        if (activeDiff?.first?.id == snap.id) activeDiff = null
                    }, modifier = Modifier.size(34.dp)) { Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}
