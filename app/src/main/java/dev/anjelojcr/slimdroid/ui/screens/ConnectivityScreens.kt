package dev.anjelojcr.slimdroid.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.nfc.NfcAdapter
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.ActiveWifiSnapshot
import dev.anjelojcr.slimdroid.tools.NfcTagSnapshot
import dev.anjelojcr.slimdroid.tools.NfcToolsManager
import dev.anjelojcr.slimdroid.tools.WifiAccessPoint
import dev.anjelojcr.slimdroid.tools.WifiAnalyzerManager
import dev.anjelojcr.slimdroid.tools.WifiAuditSeverity
import dev.anjelojcr.slimdroid.tools.WifiSecurityAuditor
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.UsageBarCard
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WifiAnalyzerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var active by remember { mutableStateOf<ActiveWifiSnapshot?>(null) }
    var aps by remember { mutableStateOf<List<WifiAccessPoint>>(emptyList()) }
    var selectedBand by remember { mutableStateOf("ALL") }
    var scanning by remember { mutableStateOf(true) }

    suspend fun scan() {
        scanning = true
        active = withContext(Dispatchers.IO) { WifiAnalyzerManager.readActiveConnection(context) }
        aps = withContext(Dispatchers.IO) { WifiAnalyzerManager.scanNearby(context) }
        scanning = false
    }

    val locPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        scope.launch { scan() }
    }

    LaunchedEffect(Unit) { scan() }

    val auditReport = remember(aps) { WifiSecurityAuditor.analyze(aps) }
    val flaggedBssids = remember(auditReport) { auditReport.flaggedBssids }

    val filtered = remember(aps, selectedBand, flaggedBssids) {
        aps.filter { ap ->
            when (selectedBand) {
                "ALL" -> true
                "ALERTS" -> ap.bssid.lowercase() in flaggedBssids
                else -> ap.band == selectedBand
            }
        }
    }

    val channelCounts = remember(filtered) {
        filtered.filter { it.channel > 0 }
            .groupingBy { it.channel }
            .eachCount()
            .entries
            .sortedBy { it.key }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Analizador de Wi-Fi", "Wi-Fi Analyzer"),
                subtitle = tr("Escáner dBm en vivo, bandas 2.4/5/6 GHz, fabricante OUI del router y auditoría pasiva de Evil Twin / Rogue AP.", "Live dBm scanner, 2.4/5/6 GHz bands, router OUI vendor lookup & passive Evil Twin / Rogue AP audit."),
                icon = Icons.Filled.WifiFind,
                accent = CategoryAccents.Connectivity
            )
        }

        active?.let { conn ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                tr("Conectado: ${conn.ssid}", "Connected: ${conn.ssid}"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            if (conn.vendor != "Unknown") {
                                StatusPill(label = conn.vendor, tone = StatusTone.INFO)
                            }
                        }
                        Text(
                            "IP: ${conn.ipAddress} · ${conn.linkSpeedMbps} Mbps · ${conn.rssiDbm} dBm · CH ${conn.channel} (${conn.frequencyMhz} MHz)",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !scanning,
                    onClick = { scope.launch { scan() } },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Escanear", "Scan"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    onClick = { locPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }
                ) {
                    Text(tr("Permiso GPS", "Location"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (scanning) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        // Passive Read-Only Defensive Security Audit Card (Evil Twin / Rogue AP)
        if (!scanning && aps.isNotEmpty()) {
            item {
                val maxSev = auditReport.maxSeverity
                val cardBg = when (maxSev) {
                    WifiAuditSeverity.CRITICAL -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                    WifiAuditSeverity.WARNING -> Color(0xFFF59E0B).copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.surfaceContainer
                }
                val borderCol = when (maxSev) {
                    WifiAuditSeverity.CRITICAL -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                    WifiAuditSeverity.WARNING -> Color(0xFFF59E0B).copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol),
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
                                Icon(
                                    imageVector = when (maxSev) {
                                        WifiAuditSeverity.CRITICAL, WifiAuditSeverity.WARNING -> Icons.Filled.Warning
                                        else -> Icons.Filled.Shield
                                    },
                                    contentDescription = null,
                                    tint = when (maxSev) {
                                        WifiAuditSeverity.CRITICAL -> MaterialTheme.colorScheme.error
                                        WifiAuditSeverity.WARNING -> Color(0xFFD97706)
                                        else -> Color(0xFF10B981)
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    tr("Auditoría Evil Twin / Rogue AP", "Evil Twin / Rogue AP Audit"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                label = when (maxSev) {
                                    WifiAuditSeverity.CRITICAL -> tr("Alerta", "Alert")
                                    WifiAuditSeverity.WARNING -> tr("Revisar", "Check")
                                    else -> tr("Sin clones", "Clean")
                                },
                                tone = when (maxSev) {
                                    WifiAuditSeverity.CRITICAL -> StatusTone.DANGER
                                    WifiAuditSeverity.WARNING -> StatusTone.WARNING
                                    else -> StatusTone.ACTIVE
                                }
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(label = "${aps.size} APs", tone = StatusTone.INFO)
                            if (auditReport.wpa3Count > 0) {
                                StatusPill(label = "WPA3: ${auditReport.wpa3Count}", tone = StatusTone.ACTIVE)
                            }
                            if (auditReport.openCount > 0) {
                                StatusPill(
                                    label = tr("Abiertas: ${auditReport.openCount}", "Open: ${auditReport.openCount}"),
                                    tone = StatusTone.WARNING
                                )
                            }
                            if (auditReport.wepCount > 0) {
                                StatusPill(label = "WEP: ${auditReport.wepCount}", tone = StatusTone.DANGER)
                            }
                        }

                        if (auditReport.findings.isEmpty()) {
                            Text(
                                tr(
                                    "No se detectaron clones abiertos ni mezclas sospechosas de fabricantes entre las redes cercanas. Análisis 100% pasivo (solo lectura).",
                                    "No open clones or suspicious vendor mismatches detected across nearby SSIDs. 100% passive read-only inspection."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            auditReport.findings.forEach { f ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = f.title(es),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                                            )
                                            StatusPill(
                                                label = when (f.severity) {
                                                    WifiAuditSeverity.CRITICAL -> tr("Crítico", "Critical")
                                                    WifiAuditSeverity.WARNING -> tr("Aviso", "Warning")
                                                    WifiAuditSeverity.INFO -> "Info"
                                                },
                                                tone = when (f.severity) {
                                                    WifiAuditSeverity.CRITICAL -> StatusTone.DANGER
                                                    WifiAuditSeverity.WARNING -> StatusTone.WARNING
                                                    WifiAuditSeverity.INFO -> StatusTone.INFO
                                                }
                                            )
                                        }
                                        Text(
                                            text = f.detail(es),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "BSSID: ${f.bssids.take(4).joinToString(" · ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Text(
                                tr("Análisis 100% pasivo de solo lectura (no transmite tramas).", "100% passive read-only analysis (transmits zero frames)."),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val filterChips = buildList {
                    add("ALL" to tr("Todas", "All"))
                    if (flaggedBssids.isNotEmpty()) {
                        add("ALERTS" to tr("Alertas (${flaggedBssids.size})", "Alerts (${flaggedBssids.size})"))
                    }
                    add("2.4 GHz" to "2.4 GHz")
                    add("5 GHz" to "5 GHz")
                    add("6 GHz" to "6 GHz")
                }
                filterChips.forEach { (code, lbl) ->
                    FilterChip(
                        selected = selectedBand == code,
                        onClick = { selectedBand = code },
                        leadingIcon = if (code == "ALERTS") {
                            { Icon(Icons.Filled.Security, null, Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(lbl) }
                    )
                }
            }
        }

        if (channelCounts.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("Congestión por canal", "Channel Congestion"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            channelCounts.forEach { (ch, cnt) ->
                                StatusPill(
                                    label = "CH $ch ($cnt)",
                                    tone = when {
                                        cnt >= 4 -> StatusTone.DANGER
                                        cnt >= 2 -> StatusTone.WARNING
                                        else -> StatusTone.ACTIVE
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!scanning && filtered.isEmpty()) {
            item {
                Text(
                    tr("No se detectaron puntos de acceso. Concede permiso de ubicación o activa Shizuku/Root y pulsa Escanear.", "No access points detected. Grant Location permission or enable Shizuku/Root and tap Scan."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(filtered, key = { "${it.bssid}_${it.frequencyMhz}" }) { ap ->
            val isFlagged = ap.bssid.lowercase() in flaggedBssids
            val accent = when {
                isFlagged -> Color(0xFFEF4444)
                ap.rssiDbm >= -60 -> Color(0xFF10B981)
                ap.rssiDbm >= -75 -> Color(0xFFF59E0B)
                else -> Color(0xFFEF4444)
            }
            val vendorLabel = when (ap.vendor) {
                "Unknown" -> tr("Desconocido", "Unknown")
                "Randomized/Virtual" -> tr("MAC Virtual/Aleatoria", "Randomized/Virtual MAC")
                else -> ap.vendor
            }
            val flagPrefix = if (isFlagged) "⚠ " else ""
            UsageBarCard(
                title = "$flagPrefix${ap.ssid}  [${ap.security}]",
                subtitle = "$vendorLabel · ${ap.band} · CH ${ap.channel} (${ap.frequencyMhz} MHz) · ${ap.bssid}",
                trailingText = "${ap.rssiDbm} dBm",
                progress = ap.signalPercent / 100f,
                accent = accent,
                icon = if (isFlagged) Icons.Filled.Warning else Icons.Filled.Wifi
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun NfcToolsScreen() {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()

    val supported = remember { NfcToolsManager.isSupported(context) }
    var nfcEnabled by remember { mutableStateOf(NfcToolsManager.isEnabled(context)) }
    var writeMode by remember { mutableStateOf(false) }
    var writeTypeUrl by remember { mutableStateOf(false) }
    var writePayload by remember { mutableStateOf("") }
    var lastTag by remember { mutableStateOf<NfcTagSnapshot?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    DisposableEffect(activity, supported, nfcEnabled, writeMode, writeTypeUrl, writePayload) {
        val hostActivity = activity
        val adapter = if (supported && hostActivity != null) NfcAdapter.getDefaultAdapter(hostActivity) else null
        if (adapter != null && hostActivity != null && adapter.isEnabled) {
            val flags = NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V
            runCatching {
                adapter.enableReaderMode(
                    hostActivity,
                    { tag ->
                        if (writeMode && writePayload.isNotBlank()) {
                            val (ok, msg) = if (writeTypeUrl) {
                                NfcToolsManager.writeUriTag(tag, writePayload.trim())
                            } else {
                                NfcToolsManager.writeTextTag(tag, writePayload)
                            }
                            hostActivity.runOnUiThread {
                                statusBanner = (if (ok) "✓ " else "✗ ") + msg
                                lastTag = NfcToolsManager.inspectTag(tag)
                            }
                        } else {
                            val snap = NfcToolsManager.inspectTag(tag)
                            hostActivity.runOnUiThread {
                                lastTag = snap
                                statusBanner = AppLocaleManager.tr(context, "Etiqueta NFC leída: ${snap.uidHex}", "NFC Tag read: ${snap.uidHex}")
                            }
                        }
                    },
                    flags,
                    null
                )
            }
        }
        onDispose {
            if (hostActivity != null) {
                runCatching { adapter?.disableReaderMode(hostActivity) }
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
                title = tr("Herramientas NFC", "NFC Tools"),
                subtitle = tr("Lee UID, tecnologías y registros NDEF, o escribe texto y URLs acercando una etiqueta NFC.", "Read UID, tag technologies & NDEF records, or write Text/URL payloads to NFC tags."),
                icon = Icons.Filled.Nfc,
                accent = CategoryAccents.Connectivity
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                if (!supported) tr("Hardware NFC no disponible", "NFC Hardware Not Present")
                                else if (nfcEnabled) tr("NFC activado y escuchando", "NFC Enabled & Listening")
                                else tr("NFC desactivado", "NFC Disabled"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                tr("Acerca una etiqueta NFC a la parte trasera del teléfono.", "Hold an NFC tag against the back of your phone."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (supported) {
                            Switch(
                                checked = nfcEnabled,
                                onCheckedChange = { enable ->
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { NfcToolsManager.setNfcViaShell(enable) }
                                        if (ok) nfcEnabled = enable
                                        else runCatching { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                    }
                                }
                            )
                        }
                    }
                    if (supported && !nfcEnabled) {
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }) { Text(tr("Abrir ajustes NFC", "Open NFC Settings")) }
                    }
                }
            }
        }

        if (supported) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !writeMode, onClick = { writeMode = false }, label = { Text(tr("Leer etiqueta", "Read Tag")) })
                    FilterChip(selected = writeMode, onClick = { writeMode = true }, label = { Text(tr("Escribir NDEF", "Write NDEF")) })
                }
            }

            if (writeMode) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = !writeTypeUrl, onClick = { writeTypeUrl = false }, label = { Text(tr("Texto", "Text")) })
                                FilterChip(selected = writeTypeUrl, onClick = { writeTypeUrl = true }, label = { Text("URL / Web") })
                            }
                            OutlinedTextField(
                                value = writePayload,
                                onValueChange = { writePayload = it },
                                label = { Text(if (writeTypeUrl) "https://github.com/anjelojcr/SlimDroid" else tr("Texto a escribir", "Text to write")) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = if (writePayload.isBlank()) tr("Escribe contenido y acerca la etiqueta NFC para grabarla.", "Enter content, then tap a writable NFC tag to write.")
                                else tr("¡Listo! Acerca la etiqueta NFC ahora para escribir.", "Ready! Hold an NFC tag to the phone now to write."),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            statusBanner?.let { banner ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
                        Text(banner, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            lastTag?.let { snap ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "UID: ${snap.uidHex}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                IconButton(onClick = {
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    cm?.setPrimaryClip(ClipData.newPlainText("NFC UID", snap.uidHex))
                                    Toast.makeText(context, AppLocaleManager.tr(context, "UID copiado", "UID copied"), Toast.LENGTH_SHORT).show()
                                }) { Icon(Icons.Filled.ContentCopy, contentDescription = tr("Copiar", "Copy")) }
                            }
                            Text("${tr("Tecnologías", "Techs")}: ${snap.techs.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                            Text("NDEF: ${if (snap.isNdef) "✓ (${snap.maxSizeBytes} B · ${if (snap.isWritable) tr("Escribible", "Writable") else tr("Solo lectura", "Read-only")})" else "✗"}", style = MaterialTheme.typography.bodySmall)
                            if (snap.records.isNotEmpty()) {
                                snap.records.forEach { rec ->
                                    Text("• $rec", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
