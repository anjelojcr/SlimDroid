package dev.anjelojcr.slimdroid.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.AppFreezerManager
import dev.anjelojcr.slimdroid.tools.AppRamConsumer
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.FreezerAppEntry
import dev.anjelojcr.slimdroid.tools.LiveProcessInfo
import dev.anjelojcr.slimdroid.tools.MaintenanceManager
import dev.anjelojcr.slimdroid.tools.ProcessMonitorManager
import dev.anjelojcr.slimdroid.tools.RamAnalyzerManager
import dev.anjelojcr.slimdroid.tools.RamDeepReport
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.java.RamSegmentedGaugeView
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RamAnalyzerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var report by remember { mutableStateOf<RamDeepReport?>(null) }
    var loading by remember { mutableStateOf(true) }
    var cleaning by remember { mutableStateOf(false) }
    var filterMode by remember { mutableStateOf("USER") } // ALL, USER, SYSTEM
    var query by remember { mutableStateOf("") }

    suspend fun reload() {
        loading = true
        report = withContext(Dispatchers.IO) { RamAnalyzerManager.analyze(context) }
        loading = false
    }

    LaunchedEffect(Unit) { reload() }

    val r = report
    val filteredApps = remember(r, filterMode, query) {
        r?.topConsumers.orEmpty().filter { item ->
            val matchType = when (filterMode) {
                "USER" -> !item.isSystemApp
                "SYSTEM" -> item.isSystemApp
                else -> true
            }
            matchType && (query.isBlank() || item.label.contains(query, true) || item.packageName.contains(query, true))
        }
    }
    val maxAppMb = (filteredApps.firstOrNull()?.totalPssMb ?: 1f).coerceAtLeast(1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Analizador profundo de RAM", "Deep RAM Usage Analyzer"),
                subtitle = tr(
                    "Descubre exactamente en qué se reparten tus GB de RAM y qué aplicaciones consumen más memoria.",
                    "See exactly where every MB of your RAM goes and which apps consume the most memory."
                ),
                icon = Icons.Filled.Memory,
                accent = CategoryAccents.Performance
            )
        }

        if (loading && r == null) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (r != null) {
            // Hero Segmented RAM Breakdown Card (powered by Java RamSegmentedGaugeView!)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = tr(
                                        "${r.usedTotalMb} MB en uso de ${r.totalRamMb} MB",
                                        "${r.usedTotalMb} MB used of ${r.totalRamMb} MB"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        "${r.availableTotalMb} MB disponibles (${r.cachedReclaimableMb} MB caché + ${r.trulyFreeMb} MB libres)",
                                        "${r.availableTotalMb} MB available (${r.cachedReclaimableMb} MB cached + ${r.trulyFreeMb} MB empty)"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(enabled = !loading && !cleaning, onClick = { scope.launch { reload() } }) {
                                Icon(Icons.Filled.Refresh, contentDescription = tr("Actualizar", "Refresh"))
                            }
                        }

                        // Native Java Canvas Multi-Segment Gauge Bar
                        AndroidView(
                            factory = { ctx -> RamSegmentedGaugeView(ctx) },
                            update = { view ->
                                view.setBreakdown(
                                    r.totalRamMb,
                                    r.kernelAndHardwareMb,
                                    r.systemAndPersistentMb,
                                    r.activeAppsMb,
                                    r.cachedReclaimableMb,
                                    r.trulyFreeMb
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        )

                        // Legend Grid
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            RamLegendLine(Color(0xFF8B5CF6), tr("Kernel, GPU y ZRAM", "Kernel, GPU & ZRAM"), "${r.kernelAndHardwareMb} MB")
                            RamLegendLine(Color(0xFF38BDF8), tr("Sistema Android y servicios base", "Android OS & Core Services"), "${r.systemAndPersistentMb} MB")
                            RamLegendLine(Color(0xFFF59E0B), tr("Apps de usuario activas", "Active User Apps"), "${r.activeAppsMb} MB")
                            RamLegendLine(Color(0xFF14B8A6), tr("Caché lista para liberar (disponible)", "Cached Apps (instantly reclaimable)"), "${r.cachedReclaimableMb} MB")
                            RamLegendLine(Color(0xFF22C55E), tr("RAM vacía libre", "Empty Free RAM"), "${r.trulyFreeMb} MB")
                            if (r.zramSwapUsedMb > 0L) {
                                Text(
                                    text = tr(
                                        "ZRAM Swap: ${r.zramSwapUsedMb} MB comprimidos en ${r.zramPhysicalMb} MB físicos",
                                        "ZRAM Swap: ${r.zramSwapUsedMb} MB compressed into ${r.zramPhysicalMb} MB physical RAM"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            enabled = !cleaning && !loading,
                            onClick = {
                                scope.launch {
                                    cleaning = true
                                    val res = withContext(Dispatchers.IO) {
                                        MaintenanceManager.runQuickClean(context, refreshMedia = false)
                                    }
                                    reload()
                                    cleaning = false
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr(
                                            context,
                                            "Liberados +${res.ramFreedMb} MB (${res.closedAppsCount} apps detenidas)",
                                            "Freed +${res.ramFreedMb} MB (${res.closedAppsCount} apps stopped)"
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr("Liberar RAM de apps en segundo plano", "Free Background App RAM"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Friendly Explanation Banner ("Why is half my 8GB RAM used?")
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tr("¿Por qué mi RAM aparece a la mitad?", "Why is half my RAM used?"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = tr(
                                "En Android, el Kernel + GPU reservan ~${r.kernelAndHardwareMb} MB y el Sistema mantiene ~${r.systemAndPersistentMb} MB activos. Además guarda ~${r.cachedReclaimableMb} MB en caché para abrir tus apps rápido (esa caché cuenta como RAM libre disponible cuando abres un juego pesado).",
                                "On Android, Kernel + GPU reserve ~${r.kernelAndHardwareMb} MB and System services keep ~${r.systemAndPersistentMb} MB resident. Another ~${r.cachedReclaimableMb} MB holds cached apps for instant launches and is automatically freed whenever games need it."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (!r.privilegedSource) {
                            Text(
                                text = tr(
                                    "Consejo: Activa Shizuku o Root para ver el PSS exacto de cada app mediante dumpsys meminfo.",
                                    "Tip: Enable Shizuku or Root for exact per-app PSS via dumpsys meminfo."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Filter chips + Search
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = filterMode == "USER",
                            onClick = { filterMode = "USER" },
                            label = { Text(tr("Apps instaladas", "User Apps"), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = filterMode == "ALL",
                            onClick = { filterMode = "ALL" },
                            label = { Text(tr("Todas (${r.topConsumers.size})", "All (${r.topConsumers.size})"), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = filterMode == "SYSTEM",
                            onClick = { filterMode = "SYSTEM" },
                            label = { Text(tr("Sistema", "System"), maxLines = 1, softWrap = false) }
                        )
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        placeholder = { Text(tr("Buscar qué app consume RAM…", "Search app RAM usage…")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

            items(filteredApps, key = { it.packageName }) { item ->
                RamConsumerCard(
                    item = item,
                    maxMb = maxAppMb,
                    isSelf = item.packageName == context.packageName,
                    onStop = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.forceStopApp(item.packageName) }
                            Toast.makeText(
                                context,
                                if (ok) AppLocaleManager.tr(context, "Detenida: ${item.label}", "Stopped ${item.label}")
                                else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                Toast.LENGTH_SHORT
                            ).show()
                            if (ok) reload()
                        }
                    },
                    onFreeze = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { AppFreezerManager.freeze(context, item.packageName) }
                            Toast.makeText(
                                context,
                                if (ok) AppLocaleManager.tr(context, "Congelada: ${item.label}", "Frozen ${item.label}")
                                else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                Toast.LENGTH_SHORT
                            ).show()
                            if (ok) reload()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun RamLegendLine(dotColor: Color, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RamConsumerCard(
    item: AppRamConsumer,
    maxMb: Float,
    isSelf: Boolean,
    onStop: () -> Unit,
    onFreeze: () -> Unit
) {
    val isAndroidPkg = item.packageName.contains('.') && !item.packageName.startsWith("/")
    val ratio = (item.totalPssMb / maxMb).coerceIn(0.03f, 1f)
    val accent = when {
        item.totalPssMb >= 350f -> MaterialTheme.colorScheme.error
        item.totalPssMb >= 150f -> Color(0xFFF59E0B)
        else -> CategoryAccents.Apps
    }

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
                if (isAndroidPkg) {
                    AppIconView(packageName = item.packageName, contentDescription = item.label, size = 38.dp)
                } else {
                    ToolIconBadge(icon = Icons.Filled.Terminal, accent = CategoryAccents.Performance, size = 38.dp, iconSize = 18.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.packageName}${if (item.processCount > 1) " · ${item.processCount} proc" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format(Locale.US, "%.0f MB", item.totalPssMb),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = accent,
                        maxLines = 1,
                        softWrap = false
                    )
                    StatusPill(
                        label = when {
                            item.isCachedOnly -> tr("En caché", "Cached")
                            item.isSystemApp -> tr("Sistema", "System")
                            else -> tr("Activa", "Active")
                        },
                        tone = when {
                            item.isCachedOnly -> StatusTone.INFO
                            item.isSystemApp -> StatusTone.WARNING
                            else -> StatusTone.ACTIVE
                        }
                    )
                }
            }

            LinearProgressIndicator(
                progress = { ratio },
                color = accent,
                trackColor = accent.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            if (isAndroidPkg && !isSelf) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        onClick = onStop
                    ) {
                        Icon(Icons.Filled.StopCircle, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Detener", "Force-Stop"), maxLines = 1, softWrap = false)
                    }
                    if (!item.isSystemApp) {
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            onClick = onFreeze
                        ) {
                            Icon(Icons.Filled.AcUnit, null, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Congelar", "Freeze"), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
