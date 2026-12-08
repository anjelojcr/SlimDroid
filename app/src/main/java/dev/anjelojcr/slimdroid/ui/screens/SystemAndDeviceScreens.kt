package dev.anjelojcr.slimdroid.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.service.LiveActivityService
import dev.anjelojcr.slimdroid.tools.ApkExtractorManager
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.DeviceCheckManager
import dev.anjelojcr.slimdroid.tools.DeviceCheckReport
import dev.anjelojcr.slimdroid.tools.InstalledAppSummary
import dev.anjelojcr.slimdroid.tools.LiveActivityManager
import dev.anjelojcr.slimdroid.tools.SaveToDeviceManager
import dev.anjelojcr.slimdroid.tools.SettingRow
import dev.anjelojcr.slimdroid.tools.SettingsDatabaseManager
import dev.anjelojcr.slimdroid.tools.SettingsTable
import dev.anjelojcr.slimdroid.tools.TorchHelper
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.MetricBadgeTile
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDatabaseScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var table by remember { mutableStateOf(SettingsTable.GLOBAL) }
    var rows by remember { mutableStateOf<List<SettingRow>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var editingRow by remember { mutableStateOf<SettingRow?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    suspend fun loadTable() {
        loading = true
        rows = withContext(Dispatchers.IO) { SettingsDatabaseManager.list(table) }
        loading = false
    }

    LaunchedEffect(table) { loadTable() }

    val filtered = remember(rows, query) {
        rows.filter { query.isBlank() || it.key.contains(query, true) || it.value.contains(query, true) }.take(150)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Base de datos de ajustes", "Settings Database Editor"),
                subtitle = tr("Explora, edita, agrega o elimina claves de las tablas System, Secure y Global.", "Browse, edit, add, or delete keys from Android's System, Secure, and Global tables."),
                icon = Icons.Filled.Storage,
                accent = CategoryAccents.SystemUi
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    SettingsTable.entries.forEach { t ->
                        FilterChip(
                            selected = table == t,
                            onClick = { table = t },
                            label = { Text(t.displayLabel(es), maxLines = 1) }
                        )
                    }
                }
                Button(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = { showAddDialog = true }
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Nueva", "Add"), maxLines = 1, softWrap = false)
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text(tr("Buscar clave o valor (${rows.size} claves)…", "Search key or value (${rows.size} keys)…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        if (!loading && rows.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        tr("No se pudo leer la tabla (requiere Shizuku o Root).", "Unable to read table (requires Shizuku or Root)."),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(filtered, key = { it.key }) { row ->
            Card(
                onClick = { editingRow = row },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(row.key, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                    Text(
                        row.value.ifBlank { "(vacío)" },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    editingRow?.let { row ->
        var valueText by remember(row) { mutableStateOf(row.value) }
        AlertDialog(
            onDismissRequest = { editingRow = null },
            title = { Text(row.key, style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${tr("Tabla", "Table")}: ${table.cliName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { valueText = it },
                        label = { Text(tr("Valor", "Value")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText(row.key, "${row.key}=${row.value}"))
                                Toast.makeText(context, AppLocaleManager.tr(context, "Copiado", "Copied"), Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Copiar", "Copy"), maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { SettingsDatabaseManager.delete(table, row.key) }
                                    editingRow = null
                                    if (ok) loadTable()
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Clave eliminada", "Key deleted")
                                        else AppLocaleManager.tr(context, "Error al eliminar", "Delete failed"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Delete, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Eliminar", "Delete"), maxLines = 1, softWrap = false)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { SettingsDatabaseManager.put(table, row.key, valueText) }
                        editingRow = null
                        if (ok) loadTable()
                        Toast.makeText(
                            context,
                            if (ok) AppLocaleManager.tr(context, "Valor guardado", "Value saved")
                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }) { Text(tr("Guardar", "Save")) }
            },
            dismissButton = { TextButton(onClick = { editingRow = null }) { Text(tr("Cancelar", "Cancel")) } }
        )
    }

    if (showAddDialog) {
        var newKey by remember { mutableStateOf("") }
        var newVal by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(tr("Agregar ajuste (${table.cliName})", "Add Setting (${table.cliName})")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newKey, onValueChange = { newKey = it }, label = { Text(tr("Clave", "Key")) }, singleLine = true)
                    OutlinedTextField(value = newVal, onValueChange = { newVal = it }, label = { Text(tr("Valor", "Value")) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = newKey.isNotBlank(), onClick = {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { SettingsDatabaseManager.put(table, newKey.trim(), newVal) }
                        showAddDialog = false
                        if (ok) loadTable()
                        Toast.makeText(
                            context,
                            if (ok) AppLocaleManager.tr(context, "Ajuste creado", "Setting saved")
                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }) { Text(tr("Guardar", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(tr("Cancelar", "Cancel")) } }
        )
    }
}

@Composable
fun LiveActivityScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(LiveActivityService.isRunning) }
    val feed by LiveActivityManager.recentFeed.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Actualizaciones en vivo (Live Activity)", "Live Activity Monitor"),
                subtitle = tr("Muestra en tiempo real el paquete y la actividad activa en pantalla sobre cualquier app.", "Shows the current foreground package and Activity component live over any app."),
                icon = Icons.Filled.NotificationsActive,
                accent = CategoryAccents.Automation
            )
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(tr("Overlay flotante en vivo", "Live Floating Overlay"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(tr("Toca el recuadro flotante en cualquier momento para copiar la actividad.", "Tap the floating pill anytime to copy the component name."), style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = running,
                        onCheckedChange = { enable ->
                            if (enable && !Settings.canDrawOverlays(context)) {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                                Toast.makeText(context, AppLocaleManager.tr(context, "Concede primero el permiso de superposición", "Grant Display Over Other Apps permission first"), Toast.LENGTH_LONG).show()
                            } else {
                                val svc = Intent(context, LiveActivityService::class.java)
                                if (enable) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(svc)
                                    else context.startService(svc)
                                } else {
                                    context.stopService(svc)
                                }
                                running = enable
                            }
                        }
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val snap = withContext(Dispatchers.IO) { LiveActivityManager.queryCurrentActivity() }
                        if (snap == null) {
                            Toast.makeText(context, AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(tr("Capturar actividad actual ahora", "Inspect Current Activity Now")) }
        }

        if (feed.isNotEmpty()) {
            item { Text(tr("Historial en vivo (${feed.size})", "Live Feed (${feed.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            items(feed) { snap ->
                Card(
                    onClick = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("Activity", snap.componentString))
                        Toast.makeText(context, AppLocaleManager.tr(context, "Copiado al portapapeles", "Copied to clipboard"), Toast.LENGTH_SHORT).show()
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppIconView(packageName = snap.packageName, size = 36.dp)
                        Column(Modifier.weight(1f)) {
                            Text(snap.className.substringAfterLast('.'), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(snap.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(snap.timestampMs)), style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
fun SaveToDeviceScreen() {
    val context = LocalContext.current
    var folderUri by remember { mutableStateOf(SaveToDeviceManager.getDefaultFolderUri(context)) }
    var history by remember { mutableStateOf(SaveToDeviceManager.getHistory(context)) }

    val treePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            SaveToDeviceManager.setDefaultFolderUri(context, uri)
            folderUri = uri
            Toast.makeText(context, AppLocaleManager.tr(context, "Carpeta destino actualizada", "Destination folder updated"), Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Guardar en el dispositivo", "Save to Device"),
                subtitle = tr("Comparte cualquier archivo, foto, PDF o texto hacia SlimDroid desde el menú Compartir de Android para guardarlo en 1 toque.", "Share any file, image, PDF, or text to SlimDroid from Android's Share Sheet to save it locally in 1 tap."),
                icon = Icons.Filled.SaveAlt,
                accent = CategoryAccents.Automation
            )
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Carpeta destino predeterminada", "Default Destination Folder"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        SaveToDeviceManager.folderDisplayName(folderUri),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { treePicker.launch(folderUri) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.FolderOpen, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Elegir carpeta", "Choose Folder"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        if (folderUri != null) {
                            OutlinedButton(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                onClick = {
                                    SaveToDeviceManager.setDefaultFolderUri(context, null)
                                    folderUri = null
                                }
                            ) { Text(tr("Defecto", "Default"), maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Guardados recientes (${history.size})", "Recently Saved (${history.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (history.isNotEmpty()) {
                    TextButton(onClick = { SaveToDeviceManager.clearHistory(context); history = emptyList() }) {
                        Text(tr("Limpiar", "Clear"))
                    }
                }
            }
        }
        if (history.isEmpty()) {
            item { Text(tr("Aún no has guardado archivos compartidos.", "No shared items saved yet."), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(history) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                    Text(item, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraphicsApiOverrideScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var angleMap by remember { mutableStateOf(DeveloperOptionsManager.getAngleDriverSelections(context)) }
    var query by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<InstalledAppSummary?>(null) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ApkExtractorManager.listInstalledApps(context).filter { !it.isSystemApp } }
    }

    val filtered = remember(apps, query) {
        apps.filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }.take(80)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Anulación de API gráfica (ANGLE)", "Graphics API Override (ANGLE)"),
                subtitle = tr("Asigna OpenGL sobre Vulkan (ANGLE) o el driver nativo para cada juego o aplicación.", "Assign ANGLE (OpenGL over Vulkan) or Native graphics driver per game or app."),
                icon = Icons.Filled.Palette,
                accent = CategoryAccents.Performance
            )
        }
        if (angleMap.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("${angleMap.size} app(s) con driver", "${angleMap.size} custom override(s)"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        TextButton(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.clearAngleDriverSelections(context) }
                                    if (ok) angleMap = emptyMap()
                                }
                            }
                        ) { Text(tr("Restablecer", "Clear All"), maxLines = 1, softWrap = false) }
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text(tr("Buscar app o juego…", "Search app or game…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.packageName }) { app ->
            val driver = angleMap[app.packageName] ?: "default"
            Card(
                onClick = { editingApp = app },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppIconView(packageName = app.packageName, contentDescription = app.label)
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    StatusPill(
                        label = driver.uppercase(),
                        tone = when (driver) {
                            "angle" -> StatusTone.ACTIVE
                            "native" -> StatusTone.WARNING
                            else -> StatusTone.INFO
                        }
                    )
                }
            }
        }
    }

    editingApp?.let { app ->
        val current = angleMap[app.packageName] ?: "default"
        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text(app.label) },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("default", "angle", "native").forEach { d ->
                        FilterChip(
                            selected = current == d,
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        DeveloperOptionsManager.setAngleDriverSelection(context, app.packageName, d)
                                    }
                                    if (ok) {
                                        angleMap = DeveloperOptionsManager.getAngleDriverSelections(context)
                                        editingApp = null
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Driver: ${d.uppercase()}", "Driver set: ${d.uppercase()}")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            label = { Text(d.uppercase()) }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { editingApp = null }) { Text(tr("Cerrar", "Close")) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceCheckScreen() {
    val context = LocalContext.current
    var report by remember { mutableStateOf<DeviceCheckReport?>(null) }
    var pixelTestColorIdx by remember { mutableIntStateOf(-1) }
    val testColors = listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black)

    LaunchedEffect(Unit) {
        report = withContext(Dispatchers.IO) { DeviceCheckManager.collect(context) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Revisión del dispositivo", "Device Diagnostics & Check"),
                subtitle = tr("Información de hardware, seguridad del sistema y pruebas interactivas.", "Hardware specs, security status, and interactive component checks."),
                icon = Icons.Filled.MonitorHeart,
                accent = CategoryAccents.Device
            )
        }

        val r = report
        if (r == null) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        } else {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${r.manufacturer} ${r.model}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Android ${r.androidVersion} (API ${r.sdkInt}) · ${r.deviceCode} · SoC ${r.socHardware}", style = MaterialTheme.typography.bodySmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill("SELinux: ${r.selinux}", if (r.selinux.equals("Enforcing", true)) StatusTone.ACTIVE else StatusTone.WARNING)
                            StatusPill("Shizuku: ${if (r.shizukuGranted) "ON" else "OFF"}", if (r.shizukuGranted) StatusTone.ACTIVE else StatusTone.INFO)
                            StatusPill("Root: ${if (r.rootGranted) "ON" else "OFF"}", if (r.rootGranted) StatusTone.ACTIVE else StatusTone.INFO)
                            if (r.trebleEnabled) StatusPill("Treble", StatusTone.INFO)
                            if (r.abSeamless) StatusPill("A/B", StatusTone.INFO)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricBadgeTile(
                        label = "RAM",
                        value = "${r.ramUsedMb}/${r.ramTotalMb} MB",
                        icon = Icons.Filled.Memory,
                        accent = CategoryAccents.Performance,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadgeTile(
                        label = tr("Pantalla", "Display"),
                        value = "${r.refreshRateHz}Hz · ${r.densityDpi}dpi",
                        icon = Icons.Filled.PhoneAndroid,
                        accent = CategoryAccents.Connectivity,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("Memoria y almacenamiento", "Memory & Storage"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val ramFrac = if (r.ramTotalMb > 0) r.ramUsedMb.toFloat() / r.ramTotalMb else 0f
                        Text("RAM: ${r.ramUsedMb} MB / ${r.ramTotalMb} MB", style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress = { ramFrac.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)))

                        val stFrac = if (r.storageTotalGb > 0f) r.storageUsedGb / r.storageTotalGb else 0f
                        Text(tr("Almacenamiento: ${String.format("%.1f", r.storageUsedGb)} GB / ${String.format("%.1f", r.storageTotalGb)} GB", "Storage: ${String.format("%.1f", r.storageUsedGb)} GB / ${String.format("%.1f", r.storageTotalGb)} GB"), style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(progress = { stFrac.coerceIn(0f, 1f) }, color = CategoryAccents.Device, modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)))
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr("Pruebas interactivas de hardware", "Interactive Hardware Checks"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { pixelTestColorIdx = 0 }) {
                                Icon(Icons.Filled.PhoneAndroid, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Test pantalla / píxeles", "Display Pixel Test"))
                            }
                            OutlinedButton(onClick = {
                                DeviceCheckManager.testVibration(context)
                                Toast.makeText(context, AppLocaleManager.tr(context, "Vibración probada", "Vibration triggered"), Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Filled.Vibration, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Probar vibración", "Test Vibration"))
                            }
                            OutlinedButton(onClick = { TorchHelper.toggle(context) }) {
                                Icon(Icons.Filled.FlashlightOn, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Probar linterna", "Toggle Torch"))
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("Detalles técnicos y sensores (${r.sensorNames.size})", "Technical Specs & Sensors (${r.sensorNames.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${tr("Resolución", "Resolution")}: ${r.resolutionPx}", style = MaterialTheme.typography.bodySmall)
                        Text("ABIs: ${r.abis}", style = MaterialTheme.typography.bodySmall)
                        Text("${tr("Parche de seguridad", "Security Patch")}: ${r.securityPatch}", style = MaterialTheme.typography.bodySmall)
                        Text("Kernel: ${r.kernelVersion}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                        Text("Verified Boot: ${r.verifiedBoot}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "NFC: ${if (r.hasNfc) "✓" else "✗"} · Bluetooth: ${if (r.hasBluetooth) "✓" else "✗"} · ${tr("Huella", "Fingerprint")}: ${if (r.hasFingerprint) "✓" else "✗"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (r.sensorNames.isNotEmpty()) {
                            Text(
                                r.sensorNames.take(12).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (pixelTestColorIdx in testColors.indices) {
        Dialog(
            onDismissRequest = { pixelTestColorIdx = -1 },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(testColors[pixelTestColorIdx])
                    .clickable {
                        pixelTestColorIdx = if (pixelTestColorIdx + 1 < testColors.size) pixelTestColorIdx + 1 else -1
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                Text(
                    text = tr("Toca para cambiar color (${pixelTestColorIdx + 1}/${testColors.size})", "Tap to cycle color (${pixelTestColorIdx + 1}/${testColors.size})"),
                    color = if (testColors[pixelTestColorIdx] == Color.White) Color.Black else Color.White,
                    modifier = Modifier.padding(32.dp)
                )
            }
        }
    }
}
