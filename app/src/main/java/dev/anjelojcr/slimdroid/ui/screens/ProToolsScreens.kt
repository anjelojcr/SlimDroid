package dev.anjelojcr.slimdroid.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Terminal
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
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.AppFreezerManager
import dev.anjelojcr.slimdroid.tools.FreezerAppEntry
import dev.anjelojcr.slimdroid.tools.LiveProcessInfo
import dev.anjelojcr.slimdroid.tools.ProcessMonitorManager
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppFreezerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<FreezerAppEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var frozenOnly by remember { mutableStateOf(false) }
    var includeSystem by remember { mutableStateOf(false) }

    suspend fun reload() {
        loading = true
        apps = withContext(Dispatchers.IO) { AppFreezerManager.listApps(context, includeSystem) }
        loading = false
    }

    LaunchedEffect(includeSystem) { reload() }

    val frozenCount = remember(apps) { apps.count { it.isFrozen } }
    val filtered = remember(apps, query, frozenOnly) {
        apps.filter { app ->
            (!frozenOnly || app.isFrozen) &&
                (query.isBlank() || app.label.contains(query, true) || app.packageName.contains(query, true))
        }.take(120)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Congelador de apps (IceBox / Hail)", "App Freezer (Hail / IceBox)"),
                subtitle = tr(
                    "Congela apps pesadas para que no consuman batería ni RAM. Crea accesos directos para abrirlas y volverlas a congelar al salir.",
                    "Freeze heavy apps so they consume zero RAM or battery. Pin shortcuts to unfreeze on launch and auto-refreeze on exit."
                ),
                icon = Icons.Filled.AcUnit,
                accent = CategoryAccents.Connectivity
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                tr("$frozenCount app(s) congeladas", "$frozenCount frozen app(s)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                tr("Activa el Monitor en primer plano para recongelar al salir", "Enable Foreground Watcher for automatic refreeze on exit"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(enabled = !loading && !busy, onClick = { scope.launch { reload() } }) {
                            Icon(Icons.Filled.Refresh, contentDescription = tr("Actualizar", "Refresh"))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = !busy,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                scope.launch {
                                    busy = true
                                    val count = withContext(Dispatchers.IO) { AppFreezerManager.freezeAllTracked(context) }
                                    busy = false
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr(context, "Se congelaron $count app(s)", "Froze $count tracked app(s)"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    reload()
                                }
                            }
                        ) {
                            Icon(Icons.Filled.AcUnit, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Congelar marcadas", "Freeze Tracked"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = tr("Limpiar", "Clear"))
                            }
                        }
                    },
                    placeholder = { Text(tr("Buscar app para congelar…", "Search app to freeze…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = frozenOnly,
                        onClick = { frozenOnly = !frozenOnly },
                        label = { Text(tr("Solo congeladas ($frozenCount)", "Frozen Only ($frozenCount)"), maxLines = 1, softWrap = false) }
                    )
                    FilterChip(
                        selected = includeSystem,
                        onClick = { includeSystem = !includeSystem },
                        label = { Text(tr("Apps de sistema", "System Apps"), maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        if (loading || busy) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        items(filtered, key = { it.packageName }) { app ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconView(packageName = app.packageName, contentDescription = app.label, size = 38.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (app.isFrozen) StatusPill(tr("Congelada", "Frozen"), StatusTone.INFO)
                                if (app.isAutoRefreeze) StatusPill(tr("Auto-recongelar", "Auto-refreeze"), StatusTone.WARNING)
                            }
                        }
                        Switch(
                            checked = app.isFrozen,
                            enabled = !busy,
                            onCheckedChange = { wantFreeze ->
                                scope.launch {
                                    busy = true
                                    val ok = withContext(Dispatchers.IO) {
                                        if (wantFreeze) AppFreezerManager.freeze(context, app.packageName)
                                        else AppFreezerManager.unfreeze(context, app.packageName)
                                    }
                                    busy = false
                                    if (ok) reload()
                                    else Toast.makeText(context, AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            enabled = !busy,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            onClick = {
                                scope.launch {
                                    busy = true
                                    val ok = withContext(Dispatchers.IO) {
                                        AppFreezerManager.unfreezeAndLaunch(context, app.packageName, refreezeOnExit = true)
                                    }
                                    busy = false
                                    if (!ok) {
                                        Toast.makeText(context, AppLocaleManager.tr(context, "No se pudo abrir (requiere Shizuku/Root)", "Unable to launch (requires Shizuku/Root)"), Toast.LENGTH_SHORT).show()
                                    } else {
                                        reload()
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Abrir", "Launch"), maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            enabled = !busy,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            onClick = {
                                val ok = AppFreezerManager.pinUnfreezeShortcut(context, app.packageName, app.label)
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Acceso directo creado en inicio", "Pinned shortcut requested")
                                    else AppLocaleManager.tr(context, "Tu launcher no soporta accesos fijados", "Launcher does not support pinned shortcuts"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        ) {
                            Icon(Icons.Filled.AppShortcut, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Acceso inicio", "Pin Shortcut"), maxLines = 1, softWrap = false)
                        }
                        TextButton(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = {
                                AppFreezerManager.setAutoRefreeze(context, app.packageName, !app.isAutoRefreeze)
                                scope.launch { reload() }
                            }
                        ) {
                            Text(
                                if (app.isAutoRefreeze) tr("Quitar auto", "No auto") else tr("Auto-recongelar", "Auto-freeze"),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProcessMonitorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var processes by remember { mutableStateOf<List<LiveProcessInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var autoRefresh by remember { mutableStateOf(true) }
    var sortByCpu by remember { mutableStateOf(true) }
    var appsOnly by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    suspend fun refresh() {
        processes = withContext(Dispatchers.IO) { ProcessMonitorManager.readTopProcesses(100) }
        loading = false
    }

    LaunchedEffect(autoRefresh) {
        refresh()
        while (autoRefresh) {
            delay(2500L)
            refresh()
        }
    }

    val filtered = remember(processes, sortByCpu, appsOnly, query) {
        val base = processes.filter { proc ->
            (!appsOnly || proc.isAndroidApp) &&
                (query.isBlank() || proc.name.contains(query, true) || proc.user.contains(query, true) || proc.pid.toString() == query.trim())
        }
        if (sortByCpu) base.sortedWith(compareByDescending<LiveProcessInfo> { it.cpuPercent }.thenByDescending { it.rssMb })
        else base.sortedByDescending { it.rssMb }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Monitor de procesos en vivo", "Live Process Monitor"),
                subtitle = tr("Inspecciona el uso real de CPU y RAM por proceso y detén procesos activos en 1 toque.", "Inspect real-time per-process CPU & RAM usage and stop active processes in 1 tap."),
                icon = Icons.Filled.Memory,
                accent = CategoryAccents.Performance
            )
        }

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
                        Text(
                            tr("${filtered.size} procesos mostrados", "${filtered.size} processes shown"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr("Auto", "Live"), style = MaterialTheme.typography.labelMedium)
                            Switch(checked = autoRefresh, onCheckedChange = { autoRefresh = it })
                            IconButton(onClick = { scope.launch { refresh() } }) {
                                Icon(Icons.Filled.Refresh, contentDescription = tr("Actualizar", "Refresh"))
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = sortByCpu,
                            onClick = { sortByCpu = true },
                            label = { Text(tr("Orden: CPU %", "Sort: CPU %"), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = !sortByCpu,
                            onClick = { sortByCpu = false },
                            label = { Text(tr("Orden: RAM MB", "Sort: RAM MB"), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = appsOnly,
                            onClick = { appsOnly = !appsOnly },
                            label = { Text(tr("Solo apps", "Apps Only"), maxLines = 1, softWrap = false) }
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
                placeholder = { Text(tr("Filtrar por nombre, paquete o PID…", "Filter by process, package or PID…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        items(filtered, key = { "${it.pid}_${it.name}" }) { proc ->
            val pkgName = proc.name.substringBefore(':')
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (proc.isAndroidApp) {
                        AppIconView(packageName = pkgName, size = 36.dp)
                    } else {
                        ToolIconBadge(icon = Icons.Filled.Terminal, accent = CategoryAccents.Performance, size = 36.dp, iconSize = 18.dp)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(proc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "PID ${proc.pid} · ${proc.user}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(
                                label = String.format(Locale.US, "CPU %.1f%%", proc.cpuPercent),
                                tone = if (proc.cpuPercent >= 15f) StatusTone.DANGER else if (proc.cpuPercent >= 5f) StatusTone.WARNING else StatusTone.INFO
                            )
                            StatusPill(
                                label = String.format(Locale.US, "%.1f MB", proc.rssMb),
                                tone = if (proc.rssMb >= 250f) StatusTone.WARNING else StatusTone.ACTIVE
                            )
                        }
                    }
                    IconButton(
                        enabled = pkgName != context.packageName,
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { ProcessMonitorManager.stopProcess(proc) }
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Detenido: ${proc.name}", "Stopped ${proc.name}")
                                    else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                    Toast.LENGTH_SHORT
                                ).show()
                                if (ok) refresh()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Filled.StopCircle,
                            contentDescription = tr("Detener", "Stop"),
                            tint = if (pkgName == context.packageName) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
