package dev.anjelojcr.slimdroid.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.CarrierNameManager
import dev.anjelojcr.slimdroid.tools.HotspotClient
import dev.anjelojcr.slimdroid.tools.HotspotManager
import dev.anjelojcr.slimdroid.tools.LinkCleaner
import dev.anjelojcr.slimdroid.tools.OtpCopierManager
import dev.anjelojcr.slimdroid.tools.QrCodeRenderer
import dev.anjelojcr.slimdroid.tools.ScreenshotItem
import dev.anjelojcr.slimdroid.tools.ScreenshotManager
import dev.anjelojcr.slimdroid.tools.WhatsAppCategoryUsage
import dev.anjelojcr.slimdroid.tools.WhatsAppCleanerManager
import dev.anjelojcr.slimdroid.tools.WifiNetworkEntry
import dev.anjelojcr.slimdroid.tools.WifiPasswordsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WifiPasswordsScreen() {
    val context = LocalContext.current
    var networks by remember { mutableStateOf<List<WifiNetworkEntry>>(emptyList()) }
    var notice by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var qrNetwork by remember { mutableStateOf<WifiNetworkEntry?>(null) }

    LaunchedEffect(Unit) {
        val (list, msg) = withContext(Dispatchers.IO) { WifiPasswordsManager.readSavedNetworks() }
        networks = list
        notice = msg
        loading = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        notice?.let { msg ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
        }
        items(networks, key = { it.ssid }) { net ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(net.ssid, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            net.password ?: "(${net.security})",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    net.password?.let { pwd ->
                        IconButton(onClick = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("Wi-Fi Password", pwd))
                            Toast.makeText(context, AppLocaleManager.tr(context, "Contraseña copiada", "Password copied"), Toast.LENGTH_SHORT).show()
                        }) { Icon(Icons.Filled.ContentCopy, contentDescription = tr("Copiar", "Copy")) }
                    }
                    IconButton(onClick = { qrNetwork = net }) {
                        Icon(Icons.Filled.QrCode2, contentDescription = "QR")
                    }
                }
            }
        }
    }

    qrNetwork?.let { net ->
        val bmp = remember(net) { QrCodeRenderer.render(net.toQrPayload(), 512) }
        AlertDialog(
            onDismissRequest = { qrNetwork = null },
            title = { Text(net.ssid) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    bmp?.let { Image(bitmap = it, contentDescription = "Wi-Fi QR", modifier = Modifier.size(220.dp)) }
                    Text(net.toQrPayload(), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            },
            confirmButton = { TextButton(onClick = { qrNetwork = null }) { Text(tr("Cerrar", "Close")) } }
        )
    }
}

@Composable
fun HotspotManagerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var clients by remember { mutableStateOf<List<HotspotClient>>(emptyList()) }
    var summary by remember { mutableStateOf("") }

    suspend fun refresh() {
        clients = withContext(Dispatchers.IO) { HotspotManager.readConnectedClients() }
        summary = withContext(Dispatchers.IO) { HotspotManager.getTetheringSummary() }
    }

    LaunchedEffect(Unit) { refresh() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Monitor de Zona Wi-Fi y Tethering", "Hotspot & Tethering Monitor"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(summary, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f),
                            onClick = { scope.launch { refresh() } }
                        ) { Text(tr("Actualizar", "Refresh"), maxLines = 1, softWrap = false) }
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        ) { Text(tr("Ajustes red", "Net Settings"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }

        item { Text(tr("Clientes detectados (${clients.size})", "Detected Clients (${clients.size})"), style = MaterialTheme.typography.titleSmall) }
        items(clients) { c ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(c.ip, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                    Text("MAC: ${c.mac} · ${c.iface} · ${c.state}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun CarrierNameScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val info = remember { CarrierNameManager.readCarrierInfo(context) }
    var customLabel by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Operadora e información SIM", "Carrier & SIM Info"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(tr("Operador de red: ${info.operatorName}", "Network Operator: ${info.operatorName}"))
                    Text(tr("Operador SIM: ${info.simOperatorName}", "SIM Operator: ${info.simOperatorName}"))
                    Text(tr("País ISO: ${info.networkCountry}", "Country ISO: ${info.networkCountry}"))
                    OutlinedTextField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = { Text(tr("Etiqueta personalizada de operadora", "Custom carrier tag")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = customLabel.isNotBlank(),
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { CarrierNameManager.setCarrierOverrideHint(customLabel.trim()) }
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Etiqueta de operadora guardada", "Saved carrier label preference")
                                    else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) { Text(tr("Guardar etiqueta", "Save Label")) }
                }
            }
        }
    }
}

@Composable
fun WhatsAppCleanerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var itemsList by remember { mutableStateOf<List<WhatsAppCategoryUsage>>(emptyList()) }
    var scanning by remember { mutableStateOf(true) }

    suspend fun scan() {
        scanning = true
        itemsList = withContext(Dispatchers.IO) { WhatsAppCleanerManager.scan() }
        scanning = false
    }

    LaunchedEffect(Unit) { scan() }

    val totalBytes = itemsList.sumOf { it.totalBytes }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Limpiador multimedia de WhatsApp y Business", "WhatsApp & Business Media Cleaner"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(tr("Espacio recuperable: ${Formatter.formatShortFileSize(context, totalBytes)}", "Total reclaimable: ${Formatter.formatShortFileSize(context, totalBytes)}"))
                    if (scanning) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    OutlinedButton(enabled = !scanning, onClick = { scope.launch { scan() } }) { Text(tr("Volver a escanear", "Rescan Folders")) }
                }
            }
        }
        if (!scanning && itemsList.isEmpty()) {
            item {
                Text(
                    tr("No se encontraron archivos multimedia de WhatsApp (o concede acceso de almacenamiento / Shizuku).", "No WhatsApp media files found (or grant storage / Shizuku access)."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(itemsList, key = { it.id }) { cat ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(cat.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            tr("${cat.fileCount} archivos · ${Formatter.formatShortFileSize(context, cat.totalBytes)}", "${cat.fileCount} files · ${Formatter.formatShortFileSize(context, cat.totalBytes)}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { WhatsAppCleanerManager.deleteCategory(cat) }
                            Toast.makeText(
                                context,
                                if (ok) AppLocaleManager.tr(context, "Limpiado: ${cat.title}", "Cleaned ${cat.title}")
                                else AppLocaleManager.tr(context, "No se pudo eliminar", "Unable to delete"),
                                Toast.LENGTH_SHORT
                            ).show()
                            scan()
                        }
                    }) { Icon(Icons.Filled.Delete, contentDescription = tr("Limpiar", "Clean")) }
                }
            }
        }
    }
}

@Composable
fun LinkCleanerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var cleaned by remember { mutableStateOf("") }
    var resolving by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Limpiador de enlaces y rastreadores", "Link Cleaner & Tracker Stripper"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        tr(
                            "Quita parámetros utm_*, fbclid, gclid, igshid, si y expande redirecciones. ¡También funciona desde el menú Compartir de Android!",
                            "Removes utm_*, fbclid, gclid, igshid, si, tracking params & unwraps redirects. Also works from the Android Share sheet!"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            cleaned = LinkCleaner.cleanUrl(it)
                        },
                        label = { Text(tr("Pegar URL", "Paste URL")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = input.isNotBlank() && !resolving,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                scope.launch {
                                    resolving = true
                                    cleaned = withContext(Dispatchers.IO) { LinkCleaner.resolveAndClean(input) }
                                    resolving = false
                                }
                            }
                        ) { Text(tr("Expandir y limpiar", "Unwrap & Clean"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            enabled = cleaned.isNotBlank(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("Clean URL", cleaned))
                                Toast.makeText(context, AppLocaleManager.tr(context, "URL limpia copiada", "Cleaned URL copied"), Toast.LENGTH_SHORT).show()
                            }
                        ) { Text(tr("Copiar", "Copy"), maxLines = 1, softWrap = false) }
                    }
                    if (cleaned.isNotBlank()) {
                        Text(cleaned, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
fun OtpCopierScreen() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(OtpCopierManager.isEnabled(context)) }
    val defaultSample = tr(
        "Tu código de verificación es 482910. Válido por 5 minutos.",
        "Your verification code is 482910. Valid for 5 minutes."
    )
    var sample by remember(defaultSample) { mutableStateOf(defaultSample) }
    var history by remember { mutableStateOf(OtpCopierManager.getHistory(context)) }
    val extracted = remember(sample) { OtpCopierManager.extractOtp(sample) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(tr("Autocopiador de códigos OTP", "OTP Auto-Copier"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                tr(
                                    "Extrae automáticamente códigos 2FA/OTP de las notificaciones entrantes y los copia al portapapeles.",
                                    "Automatically extracts 2FA/OTP codes from incoming notifications and copies them to clipboard."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = enabled, onCheckedChange = {
                            enabled = it
                            OtpCopierManager.setEnabled(context, it)
                        })
                    }
                    OutlinedButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }) { Text(tr("Conceder acceso a notificaciones", "Grant Notification Access")) }

                    OutlinedTextField(
                        value = sample,
                        onValueChange = { sample = it },
                        label = { Text(tr("Probar detector OTP", "Test OTP Detector")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (extracted != null) tr("OTP detectado: $extracted", "Detected OTP: $extracted")
                        else tr("No se detectó ningún OTP en el texto", "No OTP detected in sample text"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("Códigos capturados (${history.size})", "Captured Codes (${history.size})"),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                if (history.isNotEmpty()) {
                    TextButton(onClick = {
                        OtpCopierManager.clearHistory(context)
                        history = emptyList()
                    }) { Text(tr("Limpiar", "Clear")) }
                }
            }
        }
        items(history) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(item, modifier = Modifier.padding(12.dp), fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
fun ScreenshotActionsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var shots by remember { mutableStateOf<List<ScreenshotItem>>(emptyList()) }

    suspend fun reload() {
        shots = withContext(Dispatchers.IO) { ScreenshotManager.listRecent() }
    }

    LaunchedEffect(Unit) { reload() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = {
                        scope.launch {
                            val path = withContext(Dispatchers.IO) { ScreenshotManager.captureViaShell() }
                            Toast.makeText(
                                context,
                                if (path != null) AppLocaleManager.tr(context, "Capturada: $path", "Captured $path")
                                else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                Toast.LENGTH_SHORT
                            ).show()
                            reload()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(tr("Capturar pantalla", "Capture Screen"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                OutlinedButton(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = { scope.launch { reload() } }
                ) { Text(tr("Actualizar", "Refresh"), maxLines = 1, softWrap = false) }
            }
        }

        if (shots.isEmpty()) {
            item { Text(tr("No hay capturas legibles en Pictures/Screenshots.", "No screenshots readable in Pictures/Screenshots."), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        items(shots, key = { it.file.absolutePath }) { shot ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(shot.file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Formatter.formatShortFileSize(context, shot.sizeBytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        runCatching {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shot.file)
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "image/*"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, AppLocaleManager.tr(context, "Compartir captura", "Share Screenshot")))
                        }
                    }) { Icon(Icons.Filled.Share, contentDescription = tr("Compartir", "Share")) }
                    IconButton(onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { shot.file.delete() }
                            reload()
                        }
                    }) { Icon(Icons.Filled.Delete, contentDescription = tr("Eliminar", "Delete")) }
                }
            }
        }
    }
}
