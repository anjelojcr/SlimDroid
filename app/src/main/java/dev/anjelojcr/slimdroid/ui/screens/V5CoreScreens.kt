package dev.anjelojcr.slimdroid.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.tools.ApkPreScanManager
import dev.anjelojcr.slimdroid.tools.ApkPreScanReport
import dev.anjelojcr.slimdroid.tools.ApkScanVerdict
import dev.anjelojcr.slimdroid.tools.BatteryHistoryManager
import dev.anjelojcr.slimdroid.tools.BatteryHistoryPoint
import dev.anjelojcr.slimdroid.tools.HardwareBenchmarkManager
import dev.anjelojcr.slimdroid.tools.InstallOptions
import dev.anjelojcr.slimdroid.tools.LocalWebPanelServer
import dev.anjelojcr.slimdroid.tools.PrivacyAccessEntry
import dev.anjelojcr.slimdroid.tools.PrivacyAuditorManager
import dev.anjelojcr.slimdroid.tools.PrivacySensorType
import dev.anjelojcr.slimdroid.tools.ShellApkInstaller
import dev.anjelojcr.slimdroid.tools.StorageBenchResult
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// =========================================================================
// 1. On-Demand Privacy Auditor Screen (Camera / Mic / GPS / Clipboard)
// =========================================================================

@Composable
fun PrivacyAuditorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var entries by remember { mutableStateOf<List<PrivacyAccessEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var hasPriv by remember { mutableStateOf(true) }
    var selectedSensor by remember { mutableStateOf<PrivacySensorType?>(null) }

    suspend fun scan() {
        loading = true
        hasPriv = withContext(Dispatchers.IO) { CommandExecutor.hasPrivilegedAccess(probeRoot = false) }
        entries = if (hasPriv) withContext(Dispatchers.IO) { PrivacyAuditorManager.scanRecentAccess() } else emptyList()
        loading = false
    }

    LaunchedEffect(Unit) { scan() }

    val visible = remember(entries, selectedSensor) {
        if (selectedSensor == null) entries else entries.filter { it.sensor == selectedSensor }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Auditor de Privacidad", "Privacy Access Auditor"),
                subtitle = tr(
                    "Consulta bajo demanda qué apps accedieron a Cámara, Micrófono, GPS o Portapapeles vía AppOps (0% segundo plano).",
                    "On-demand AppOps audit showing which apps recently accessed Camera, Mic, GPS or Clipboard (0% background drain)."
                ),
                icon = Icons.Filled.PrivacyTip,
                accent = CategoryAccents.Device
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = { scope.launch { scan() } }, enabled = !loading) {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Escanear ahora", "Scan Now"))
                }
                StatusPill(
                    label = tr("${entries.size} accesos", "${entries.size} records"),
                    tone = if (entries.isEmpty()) StatusTone.ACTIVE else StatusTone.WARNING
                )
            }
        }

        if (!hasPriv) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f))) {
                    Text(
                        tr(
                            "Requiere Shizuku o Root para leer el historial completo de `dumpsys appops`.",
                            "Requires Shizuku or Root to inspect full `dumpsys appops` access timestamps."
                        ),
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (loading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedSensor == null,
                    onClick = { selectedSensor = null },
                    label = { Text(tr("Todos", "All")) }
                )
                PrivacySensorType.entries.forEach { sensor ->
                    val count = entries.count { it.sensor == sensor }
                    FilterChip(
                        selected = selectedSensor == sensor,
                        onClick = { selectedSensor = if (selectedSensor == sensor) null else sensor },
                        label = { Text("${sensor.label(es)} ($count)") }
                    )
                }
            }
        }

        items(visible, key = { "${it.packageName}_${it.sensor.name}" }) { item ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppIconView(packageName = item.packageName, size = 38.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.packageName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.sensor.label(es)} · ${item.lastAccessAgo} · ${item.mode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (item.mode != "ignore" && item.mode != "deny") {
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        PrivacyAuditorManager.revokeSensorAccess(item.packageName, item.sensor)
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Acceso bloqueado (ignore)", "Access revoked (ignore)")
                                        else AppLocaleManager.tr(context, "Error al revocar", "Revoke failed"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    if (ok) scan()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.Block, null, Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Revocar", "Revoke"), style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        StatusPill(label = tr("Bloqueado", "Blocked"), tone = StatusTone.ACTIVE)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. Pre-Install APK Security & Compatibility Scanner
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApkPreScannerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var report by remember { mutableStateOf<ApkPreScanReport?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var installing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri
            val displayName = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val col = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && col >= 0) c.getString(col) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "package.apk"
            scope.launch {
                scanning = true
                report = withContext(Dispatchers.IO) { ApkPreScanManager.scanUri(context, uri, displayName) }
                scanning = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Escáner Pre-Instalación APK", "Pre-Install APK Scanner"),
                subtitle = tr(
                    "Analiza cualquier .apk / .apks / .xapk ANTES de instalar: compatibilidad CPU ABI, conflicto de firma, downgrade, trackers y permisos.",
                    "Inspects .apk / .apks / .xapk BEFORE install: CPU ABI match, signature conflict, downgrade, ad trackers & permissions."
                ),
                icon = Icons.Filled.Security,
                accent = CategoryAccents.Apk
            )
        }

        item {
            Button(
                onClick = { picker.launch(arrayOf("application/vnd.android.package-archive", "application/zip", "application/octet-stream", "*/*")) },
                enabled = !scanning,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.FolderOpen, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Elegir archivo APK / APKS / XAPK", "Pick APK / APKS / XAPK File"))
            }
        }

        if (scanning) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        report?.let { r ->
            item {
                val bg = when (r.verdict) {
                    ApkScanVerdict.SAFE -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    ApkScanVerdict.CAUTION -> Color(0xFFF59E0B).copy(alpha = 0.18f)
                    ApkScanVerdict.BLOCKED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                }
                val icon = when (r.verdict) {
                    ApkScanVerdict.SAFE -> Icons.Filled.CheckCircle
                    ApkScanVerdict.CAUTION -> Icons.Filled.Warning
                    ApkScanVerdict.BLOCKED -> Icons.Filled.ErrorOutline
                }
                Card(colors = CardDefaults.cardColors(containerColor = bg), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(icon, null)
                            Text(r.verdict.label(es), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text("${r.fileName} (${String.format(Locale.US, "%.2f", r.fileSizeBytes / 1048576.0)} MB)", style = MaterialTheme.typography.bodySmall)
                        Text("${r.packageName} · v${r.versionName} (${r.versionCode})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                label = if (r.detectedAbis.isEmpty()) "Java/Universal" else r.detectedAbis.joinToString(),
                                tone = if (r.abiCompatible) StatusTone.ACTIVE else StatusTone.WARNING
                            )
                            if (r.isSplitArchive) StatusPill("Split (${r.splitCount} APKs)", StatusTone.INFO)
                            if (r.signatureConflict) StatusPill(tr("Firma distinta", "Sig Mismatch"), StatusTone.WARNING)
                            if (r.isDowngrade) StatusPill("Downgrade (-d)", StatusTone.WARNING)
                        }
                        val warnings = if (es) r.warningsEs else r.warningsEn
                        warnings.forEach { w ->
                            Text("• $w", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (r.detectedTrackers.isNotEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr("SDKs de anuncios / rastreadores detectados", "Detected Ad / Analytics SDKs"), fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                r.detectedTrackers.forEach { t -> StatusPill(t, StatusTone.WARNING) }
                            }
                        }
                    }
                }
            }

            if (r.dangerousPermissions.isNotEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr("Permisos sensibles (${r.dangerousPermissions.size})", "Sensitive Permissions (${r.dangerousPermissions.size})"), fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                r.dangerousPermissions.forEach { p -> StatusPill(p, StatusTone.INFO) }
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SHA-256 (APK):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Text(r.fileSha256, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                        r.certSha256?.let { cert ->
                            Spacer(Modifier.height(4.dp))
                            Text(tr("SHA-256 Certificado de firma:", "Signing Cert SHA-256:"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(cert, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            selectedUri?.let { uri ->
                item {
                    Button(
                        enabled = !installing,
                        onClick = {
                            scope.launch {
                                installing = true
                                val res = withContext(Dispatchers.IO) {
                                    ShellApkInstaller.installFromUris(
                                        context,
                                        listOf(uri),
                                        InstallOptions(
                                            replaceExisting = true,
                                            allowDowngrade = r.isDowngrade,
                                            bypassLowTargetSdk = true
                                        )
                                    )
                                }
                                installing = false
                                Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.InstallMobile, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (installing) tr("Instalando…", "Installing…")
                            else tr("Instalar ahora con Shell (Shizuku/Root)", "Install Now via Shell (Shizuku/Root)")
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. On-Demand Hardware Benchmark (Storage MB/s + Haptics + Mic dB)
// =========================================================================

@Composable
fun HardwareBenchmarkScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var benchSizeMb by remember { mutableIntStateOf(32) }
    var benchRunning by remember { mutableStateOf(false) }
    var benchResult by remember { mutableStateOf<StorageBenchResult?>(null) }

    var micRunning by remember { mutableStateOf(false) }
    var currentDb by remember { mutableFloatStateOf(0f) }
    var peakDb by remember { mutableFloatStateOf(0f) }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) micRunning = true
        else Toast.makeText(context, AppLocaleManager.tr(context, "Permiso de micrófono denegado", "Microphone permission denied"), Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(micRunning) {
        if (!micRunning) return@LaunchedEffect
        while (isActive && micRunning) {
            val db = withContext(Dispatchers.IO) { HardwareBenchmarkManager.sampleMicrophoneDbOnce(context) }
            if (db != null) {
                currentDb = db
                if (db > peakDb) peakDb = db
            }
            delay(220L)
        }
    }

    DisposableEffect(Unit) {
        onDispose { micRunning = false }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Test de Almacenamiento, Micrófono y Háptico", "Storage, Mic & Haptics Lab"),
                subtitle = tr(
                    "Pruebas 100% bajo demanda sin procesos en segundo plano: velocidad UFS/eMMC real, decibelios de micrófono y motor de vibración.",
                    "100% on-demand hardware checks with zero background services: real UFS/eMMC MB/s speed, mic dB meter & haptic motor."
                ),
                icon = Icons.Filled.Speed,
                accent = CategoryAccents.Performance
            )
        }

        // Storage benchmark card
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Storage, null, tint = CategoryAccents.Performance)
                        Text(tr("Velocidad de memoria interna (UFS / eMMC)", "Internal Storage Speed (UFS / eMMC)"), fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(16, 32, 64).forEach { sz ->
                            FilterChip(
                                selected = benchSizeMb == sz,
                                onClick = { benchSizeMb = sz },
                                label = { Text("$sz MB") }
                            )
                        }
                    }
                    Button(
                        enabled = !benchRunning,
                        onClick = {
                            scope.launch {
                                benchRunning = true
                                benchResult = withContext(Dispatchers.IO) {
                                    HardwareBenchmarkManager.runStorageBenchmark(context, benchSizeMb)
                                }
                                benchRunning = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (benchRunning) tr("Midiendo escritura y lectura…", "Measuring write & read…") else tr("Ejecutar Benchmark ($benchSizeMb MB)", "Run Benchmark ($benchSizeMb MB)"))
                    }
                    if (benchRunning) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    benchResult?.let { r ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(tr("Escritura", "Write"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format(Locale.US, "%.1f MB/s", r.writeMbPerSec), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text(tr("Lectura", "Read"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(String.format(Locale.US, "%.1f MB/s", r.readMbPerSec), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                        StatusPill(label = r.tierLabel, tone = StatusTone.ACTIVE)
                    }
                }
            }
        }

        // Microphone dB meter
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Mic, null, tint = CategoryAccents.Device)
                        Text(tr("Medidor de micrófono en vivo (dB)", "Live Microphone Meter (dB)"), fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = String.format(Locale.US, "%.1f dB  (Pico: %.1f dB)", currentDb, peakDb),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { (currentDb / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (micRunning) {
                                    micRunning = false
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) micRunning = true else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        ) {
                            Text(if (micRunning) tr("Detener micrófono", "Stop Mic") else tr("Probar micrófono", "Start Mic Test"))
                        }
                        OutlinedButton(onClick = { peakDb = 0f; currentDb = 0f }) {
                            Text(tr("Reiniciar pico", "Reset Peak"))
                        }
                    }
                }
            }
        }

        // Haptic motor card
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Vibration, null, tint = CategoryAccents.SystemUi)
                        Text(tr("Prueba del motor háptico / vibración", "Haptic & Vibration Motor Test"), fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(onClick = { HardwareBenchmarkManager.triggerHapticPattern(context, 0) }, modifier = Modifier.weight(1f)) {
                            Text(tr("Click", "Click"))
                        }
                        FilledTonalButton(onClick = { HardwareBenchmarkManager.triggerHapticPattern(context, 1) }, modifier = Modifier.weight(1f)) {
                            Text(tr("Pulso", "Rhythm"))
                        }
                        FilledTonalButton(onClick = { HardwareBenchmarkManager.triggerHapticPattern(context, 2) }, modifier = Modifier.weight(1f)) {
                            Text(tr("Fuerte", "Strong"))
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. Zero-Background Battery & Temperature History Chart
// =========================================================================

@Composable
fun BatteryHistoryScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var useSystemStats by remember { mutableStateOf(true) }
    var systemPoints by remember { mutableStateOf<List<BatteryHistoryPoint>>(emptyList()) }
    var localPoints by remember { mutableStateOf<List<BatteryHistoryPoint>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    suspend fun load() {
        loading = true
        withContext(Dispatchers.IO) {
            BatteryHistoryManager.recordForegroundSample(context)
            localPoints = BatteryHistoryManager.loadLocalSamples(context)
            systemPoints = BatteryHistoryManager.loadSystemHistoryOnDemand()
        }
        if (systemPoints.size < 2 && localPoints.isNotEmpty()) useSystemStats = false
        loading = false
    }

    LaunchedEffect(Unit) { load() }

    val activePoints = if (useSystemStats) systemPoints else localPoints
    val maxTemp = activePoints.maxOfOrNull { it.tempCelsius } ?: 0f
    val minBat = activePoints.minOfOrNull { it.levelPct } ?: 0
    val maxBat = activePoints.maxOfOrNull { it.levelPct } ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Historial de Batería y Temperatura", "Battery & Thermal History"),
                subtitle = tr(
                    "Gráfica histórica SIN servicios en 2do plano: usa `dumpsys batterystats` del propio Android + muestras locales al abrir DroidForge.",
                    "Zero-background battery & thermal curve powered by Android's own `batterystats` + foreground-only snapshots."
                ),
                icon = Icons.Filled.BatteryChargingFull,
                accent = CategoryAccents.Device
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = useSystemStats,
                    onClick = { useSystemStats = true },
                    label = { Text(tr("Sistema (${systemPoints.size})", "System (${systemPoints.size})")) }
                )
                FilterChip(
                    selected = !useSystemStats,
                    onClick = { useSystemStats = false },
                    label = { Text(tr("Locales (${localPoints.size})", "Local (${localPoints.size})")) }
                )
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = { scope.launch { load() } }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                }
            }
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusPill(label = tr("Batería: $minBat% – $maxBat%", "Battery: $minBat% – $maxBat%"), tone = StatusTone.ACTIVE)
                        StatusPill(
                            label = String.format(Locale.US, "Max %.1f°C", maxTemp),
                            tone = if (maxTemp >= 42f) StatusTone.WARNING else StatusTone.INFO
                        )
                    }

                    if (activePoints.size < 2) {
                        Text(
                            tr(
                                "Aún hay menos de 2 puntos en esta fuente. Activa Shizuku/Root para leer el historial completo de Android o abre DroidForge varias veces para registrar curva local.",
                                "Fewer than 2 points in this source yet. Enable Shizuku/Root to read Android's built-in history or open DroidForge across sessions."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val batColor = Color(0xFF10B981)
                        val tempColor = Color(0xFFF97316)
                        val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            for (i in 0..4) {
                                val y = h * (i / 4f)
                                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                            }
                            val batPath = Path()
                            val tempPath = Path()
                            val step = w / (activePoints.size - 1).coerceAtLeast(1)
                            activePoints.forEachIndexed { idx, pt ->
                                val x = idx * step
                                val by = h * (1f - (pt.levelPct / 100f).coerceIn(0f, 1f))
                                val ty = h * (1f - ((pt.tempCelsius - 15f) / 45f).coerceIn(0f, 1f))
                                if (idx == 0) {
                                    batPath.moveTo(x, by)
                                    tempPath.moveTo(x, ty)
                                } else {
                                    batPath.lineTo(x, by)
                                    tempPath.lineTo(x, ty)
                                }
                            }
                            drawPath(batPath, color = batColor, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                            drawPath(tempPath, color = tempColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("● " + tr("Nivel batería (%)", "Battery (%)"), color = batColor, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text("● " + tr("Temperatura (15–60°C)", "Temp (15–60°C)"), color = tempColor, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (!useSystemStats && localPoints.isNotEmpty()) {
                        OutlinedButton(onClick = {
                            BatteryHistoryManager.clearLocalSamples(context)
                            localPoints = emptyList()
                        }) {
                            Icon(Icons.Filled.DeleteOutline, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Limpiar historial local", "Clear Local History"))
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. Ephemeral Local LAN Web Panel (Zero Background — Auto-Stops on Exit!)
// =========================================================================

@Composable
fun LocalWebPanelScreen() {
    val context = LocalContext.current

    var running by remember { mutableStateOf(LocalWebPanelServer.isRunning) }
    var ip by remember { mutableStateOf(LocalWebPanelServer.getLocalWifiIp() ?: "127.0.0.1") }
    var pin by remember { mutableStateOf(LocalWebPanelServer.sessionPin) }
    var port by remember { mutableIntStateOf(LocalWebPanelServer.activePort) }
    var reqCount by remember { mutableIntStateOf(LocalWebPanelServer.requestCount) }
    var allowShell by remember { mutableStateOf(LocalWebPanelServer.allowShell) }
    var allowInstall by remember { mutableStateOf(LocalWebPanelServer.allowInstall) }

    // Guarantee ZERO background daemon: stop immediately when leaving this screen!
    DisposableEffect(Unit) {
        onDispose { LocalWebPanelServer.stop() }
    }

    LaunchedEffect(running) {
        while (isActive && running) {
            reqCount = LocalWebPanelServer.requestCount
            delay(1000L)
        }
    }

    val url = "http://$ip:$port"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Panel Web Local (Control desde PC)", "Local LAN Web Panel (PC Control)"),
                subtitle = tr(
                    "Abre DroidForge desde el navegador de tu PC por Wi-Fi sin cables (Doctor, Logcat, Shell y subir/bajar APKs). Se apaga automáticamente al salir de esta pantalla.",
                    "Open DroidForge from your PC browser over Wi-Fi (Doctor, Logcat, Shell & APK upload/pull). Automatically stops on screen exit — 0% background."
                ),
                icon = Icons.Filled.Laptop,
                accent = CategoryAccents.Connectivity
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (running) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            label = if (running) tr("ACTIVO · Solo primer plano", "LIVE · Foreground only") else tr("Detenido (0 RAM)", "Stopped (0 RAM)"),
                            tone = if (running) StatusTone.ACTIVE else StatusTone.INFO
                        )
                        if (running) {
                            Text(tr("$reqCount peticiones", "$reqCount requests"), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (running) {
                        Text(tr("Abre esta dirección en tu PC (mismo Wi-Fi):", "Open this URL on your PC (same Wi-Fi):"), style = MaterialTheme.typography.labelMedium)
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(url, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                FilledTonalButton(
                                    onClick = {
                                        val cm = context.getSystemService(ClipboardManager::class.java)
                                        cm?.setPrimaryClip(ClipData.newPlainText("DroidForge URL", url))
                                        Toast.makeText(context, "URL copiada", Toast.LENGTH_SHORT).show()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, null, Modifier.size(14.dp))
                                }
                            }
                        }

                        Text(tr("PIN temporal de esta sesión (6 dígitos):", "One-time Session PIN (6 digits):"), style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = pin.chunked(3).joinToString(" "),
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = {
                            if (running) {
                                LocalWebPanelServer.stop()
                                running = false
                            } else {
                                ip = LocalWebPanelServer.getLocalWifiIp() ?: "127.0.0.1"
                                val ok = LocalWebPanelServer.start(context)
                                running = ok
                                pin = LocalWebPanelServer.sessionPin
                                port = LocalWebPanelServer.activePort
                                if (!ok) Toast.makeText(context, "Could not bind LAN port", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = if (running) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error) else ButtonDefaults.buttonColors(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (running) tr("Detener Panel Web", "Stop Web Panel") else tr("Iniciar Panel Web Temporal", "Start Ephemeral Web Panel"))
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Controles de seguridad de la sesión", "Session Security Controls"), fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(tr("Permitir consola Shell desde PC", "Allow Remote Shell from PC"), fontWeight = FontWeight.SemiBold)
                            Text(
                                tr("Desactivado por defecto para mayor seguridad.", "Off by default for maximum safety."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = allowShell, onCheckedChange = {
                            allowShell = it
                            LocalWebPanelServer.allowShell = it
                        })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(tr("Permitir subir e instalar APKs desde PC", "Allow APK Upload & Install from PC"), fontWeight = FontWeight.SemiBold)
                            Text(
                                tr("Guarda en Download/DroidForge/Incoming e instala con Shizuku/Root.", "Saves to Download/DroidForge/Incoming & installs via Shizuku/Root."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = allowInstall, onCheckedChange = {
                            allowInstall = it
                            LocalWebPanelServer.allowInstall = it
                        })
                    }
                }
            }
        }
    }
}
