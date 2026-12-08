package dev.anjelojcr.slimdroid.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AppShortcut
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.ActivityHistoryManager
import dev.anjelojcr.slimdroid.tools.ApkExtractorManager
import dev.anjelojcr.slimdroid.tools.ApkIconChangerManager
import dev.anjelojcr.slimdroid.tools.AppOpEntry
import dev.anjelojcr.slimdroid.tools.AppOpsToolManager
import dev.anjelojcr.slimdroid.tools.AppStandbyBucketsManager
import dev.anjelojcr.slimdroid.tools.AppUidEntry
import dev.anjelojcr.slimdroid.tools.AppUsageRow
import dev.anjelojcr.slimdroid.tools.DataLimitState
import dev.anjelojcr.slimdroid.tools.DataLimitsManager
import dev.anjelojcr.slimdroid.tools.InstalledAppSummary
import dev.anjelojcr.slimdroid.tools.RecentActivityEvent
import dev.anjelojcr.slimdroid.tools.StandbyBucket
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.UsageBarCard
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppStandbyBucketsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var buckets by remember { mutableStateOf<Map<String, StandbyBucket>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var showSystem by remember { mutableStateOf(false) }
    var filterBucket by remember { mutableStateOf<StandbyBucket?>(null) }
    var editingApp by remember { mutableStateOf<InstalledAppSummary?>(null) }

    suspend fun reload() {
        loading = true
        apps = withContext(Dispatchers.IO) { ApkExtractorManager.listInstalledApps(context) }
        buckets = withContext(Dispatchers.IO) { AppStandbyBucketsManager.readAllBuckets() }
        loading = false
    }

    LaunchedEffect(Unit) { reload() }

    val filtered = remember(apps, buckets, query, showSystem, filterBucket) {
        apps.filter { app ->
            (showSystem || !app.isSystemApp) &&
                (query.isBlank() || app.label.contains(query, true) || app.packageName.contains(query, true)) &&
                (filterBucket == null || buckets[app.packageName] == filterBucket)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Grupos de espera de apps (Standby Buckets)", "App Standby Buckets"),
                subtitle = tr(
                    "Controla cuánto restringe Android cada app en segundo plano para ahorrar batería.",
                    "Control how aggressively Android restricts each app's background jobs and battery."
                ),
                icon = Icons.Filled.HourglassBottom,
                accent = CategoryAccents.Apps
            )
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(tr("Buscar app o paquete…", "Search app or package…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = showSystem,
                        onClick = { showSystem = !showSystem },
                        label = { Text(tr("Sistema", "System")) }
                    )
                    listOf(
                        StandbyBucket.ACTIVE,
                        StandbyBucket.WORKING_SET,
                        StandbyBucket.FREQUENT,
                        StandbyBucket.RARE,
                        StandbyBucket.RESTRICTED
                    ).forEach { b ->
                        FilterChip(
                            selected = filterBucket == b,
                            onClick = { filterBucket = if (filterBucket == b) null else b },
                            label = { Text(b.displayLabel(es)) }
                        )
                    }
                }
            }
        }

        items(filtered.take(120), key = { it.packageName }) { app ->
            val current = buckets[app.packageName]
            Card(
                onClick = { editingApp = app },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconView(packageName = app.packageName, contentDescription = app.label)
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    StatusPill(
                        label = current?.displayLabel(es) ?: tr("Sin leer", "Unknown"),
                        tone = when (current) {
                            StandbyBucket.ACTIVE, StandbyBucket.EXEMPTED -> StatusTone.ACTIVE
                            StandbyBucket.WORKING_SET, StandbyBucket.FREQUENT -> StatusTone.INFO
                            StandbyBucket.RARE -> StatusTone.WARNING
                            StandbyBucket.RESTRICTED, StandbyBucket.NEVER -> StatusTone.DANGER
                            null -> StatusTone.INFO
                        }
                    )
                }
            }
        }
    }

    editingApp?.let { app ->
        val current = buckets[app.packageName]
        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppIconView(packageName = app.packageName, size = 34.dp)
                    Column {
                        Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        StandbyBucket.ACTIVE,
                        StandbyBucket.WORKING_SET,
                        StandbyBucket.FREQUENT,
                        StandbyBucket.RARE,
                        StandbyBucket.RESTRICTED
                    ).forEach { bucket ->
                        val selected = current == bucket
                        Card(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        AppStandbyBucketsManager.setBucket(app.packageName, bucket)
                                    }
                                    if (ok) {
                                        buckets = buckets + (app.packageName to bucket)
                                        editingApp = null
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Grupo actualizado: ${bucket.displayLabel(true)}", "Bucket set: ${bucket.labelEn}")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(bucket.displayLabel(es), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(bucket.displayDesc(es), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { editingApp = null }) { Text(tr("Cerrar", "Close")) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityHistoryScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasAccess by remember { mutableStateOf(ActivityHistoryManager.hasUsageAccess(context)) }
    var days by remember { mutableIntStateOf(1) }
    var showEvents by remember { mutableStateOf(false) }
    var usageRows by remember { mutableStateOf<List<AppUsageRow>>(emptyList()) }
    var events by remember { mutableStateOf<List<RecentActivityEvent>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    suspend fun reload() {
        loading = true
        hasAccess = ActivityHistoryManager.hasUsageAccess(context)
        if (hasAccess) {
            usageRows = withContext(Dispatchers.IO) { ActivityHistoryManager.readUsage(context, days) }
            events = withContext(Dispatchers.IO) { ActivityHistoryManager.readRecentActivityEvents(context, 12) }
        }
        loading = false
    }

    LaunchedEffect(days) { reload() }

    val totalScreenMs = usageRows.sumOf { it.totalForegroundMs }
    val maxAppMs = (usageRows.firstOrNull()?.totalForegroundMs ?: 1L).coerceAtLeast(1L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Historial de actividad y uso", "Activity & Usage History"),
                subtitle = tr("Tiempo de pantalla por app y línea de tiempo de actividades abiertas.", "Per-app screen time analytics and recent foreground activity timeline."),
                icon = Icons.Filled.History,
                accent = CategoryAccents.Apps
            )
        }

        if (!hasAccess) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr("Permiso de Acceso de Uso requerido", "Usage Access Permission Required"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            tr("Concede el permiso GET_USAGE_STATS para leer estadísticas de uso e historial de actividades.", "Grant GET_USAGE_STATS permission to inspect app usage and activity history."),
                            style = MaterialTheme.typography.bodySmall
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { ActivityHistoryManager.grantUsageAccessViaShell(context) }
                                        if (ok) reload()
                                        else ActivityHistoryManager.openUsageAccessSettings(context)
                                    }
                                }
                            ) { Text(tr("Conceder (Shizuku/Root)", "Grant via Shell"), maxLines = 1, softWrap = false) }
                            OutlinedButton(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                onClick = { ActivityHistoryManager.openUsageAccessSettings(context) }
                            ) {
                                Text(tr("Abrir ajustes", "Open Settings"), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        } else {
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
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(tr("Tiempo total registrado", "Total Tracked Screen Time"), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                ActivityHistoryManager.formatDuration(totalScreenMs),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = { scope.launch { reload() } }
                        ) {
                            Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Actualizar", "Refresh"), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = !showEvents, onClick = { showEvents = false }, label = { Text(tr("Por aplicación", "By App")) })
                    FilterChip(selected = showEvents, onClick = { showEvents = true }, label = { Text(tr("Eventos recientes", "Recent Events")) })
                    if (!showEvents) {
                        listOf(1 to tr("Hoy (24h)", "24h"), 7 to tr("7 días", "7d"), 30 to tr("30 días", "30d")).forEach { (d, lbl) ->
                            FilterChip(selected = days == d, onClick = { days = d }, label = { Text(lbl) })
                        }
                    }
                }
            }

            if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

            if (!showEvents) {
                items(usageRows.take(60), key = { it.packageName }) { row ->
                    val ratio = row.totalForegroundMs.toFloat() / maxAppMs.toFloat()
                    UsageBarCard(
                        title = row.label,
                        subtitle = "${row.packageName} · ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(row.lastTimeUsedMs))}",
                        trailingText = ActivityHistoryManager.formatDuration(row.totalForegroundMs),
                        progress = ratio,
                        accent = CategoryAccents.Apps,
                        packageName = row.packageName
                    )
                }
            } else {
                items(events) { ev ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppIconView(packageName = ev.packageName, size = 34.dp)
                            Column(Modifier.weight(1f)) {
                                Text(ev.className.substringAfterLast('.').ifBlank { ev.packageName }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(ev.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(ev.timestampMs)),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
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
fun DataLimitsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var state by remember { mutableStateOf(DataLimitState(false, emptySet(), emptySet())) }
    var apps by remember { mutableStateOf<List<AppUidEntry>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var onlyRestricted by remember { mutableStateOf(false) }
    var showSystem by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }

    suspend fun reload() {
        loading = true
        apps = withContext(Dispatchers.IO) { DataLimitsManager.listAppUids(context) }
        state = withContext(Dispatchers.IO) { DataLimitsManager.readState() }
        loading = false
    }

    LaunchedEffect(Unit) { reload() }

    val filtered = remember(apps, state, query, onlyRestricted, showSystem) {
        apps.filter { app ->
            (showSystem || !app.isSystemApp) &&
                (!onlyRestricted || app.uid in state.blacklistedUids) &&
                (query.isBlank() || app.label.contains(query, true) || app.packageName.contains(query, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Límite de datos (NetPolicy)", "Data Limits (NetPolicy)"),
                subtitle = tr("Controla el ahorro global de datos y restringe datos en segundo plano por app.", "Toggle global Data Saver and restrict background metered data per app."),
                icon = Icons.Filled.DataUsage,
                accent = CategoryAccents.Apps
            )
        }
        if (loading) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }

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
                        Text(tr("Ahorro de datos global", "Global Data Saver"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            tr("${state.blacklistedUids.size} restringida(s) · ${state.whitelistedUids.size} en lista blanca", "${state.blacklistedUids.size} restricted · ${state.whitelistedUids.size} whitelisted"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = state.globalDataSaver,
                        onCheckedChange = { enable ->
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { DataLimitsManager.setGlobalDataSaver(enable) }
                                if (ok) state = state.copy(globalDataSaver = enable)
                                else Toast.makeText(context, AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(tr("Buscar app…", "Search apps…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = onlyRestricted, onClick = { onlyRestricted = !onlyRestricted }, label = { Text(tr("Solo restringidas", "Restricted Only")) })
                    FilterChip(selected = showSystem, onClick = { showSystem = !showSystem }, label = { Text(tr("Apps de sistema", "System Apps")) })
                }
            }
        }

        items(filtered.take(100), key = { it.packageName }) { app ->
            val restricted = app.uid in state.blacklistedUids
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconView(packageName = app.packageName, contentDescription = app.label)
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("UID ${app.uid} · ${app.packageName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (restricted) {
                            StatusPill(tr("Datos en fondo bloqueados", "Background data blocked"), StatusTone.DANGER)
                        }
                    }
                    Switch(
                        checked = restricted,
                        onCheckedChange = { wantRestrict ->
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { DataLimitsManager.setBackgroundRestricted(app.uid, wantRestrict) }
                                if (ok) {
                                    val next = if (wantRestrict) state.blacklistedUids + app.uid else state.blacklistedUids - app.uid
                                    state = state.copy(blacklistedUids = next)
                                } else {
                                    Toast.makeText(context, AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppOpsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<InstalledAppSummary?>(null) }
    var ops by remember { mutableStateOf<List<AppOpEntry>>(emptyList()) }
    var opQuery by remember { mutableStateOf("") }
    var loadingOps by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ApkExtractorManager.listInstalledApps(context) }
    }

    suspend fun loadOps(pkg: String) {
        loadingOps = true
        val live = withContext(Dispatchers.IO) { AppOpsToolManager.getOps(pkg) }
        val map = live.associateBy { it.opName }.toMutableMap()
        AppOpsToolManager.curatedOps.forEach { opName ->
            if (opName !in map) {
                map[opName] = AppOpEntry(opName, "default", "")
            }
        }
        ops = map.values.sortedBy { it.opName }
        loadingOps = false
    }

    val filteredApps = remember(apps, query) {
        apps.filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }.take(80)
    }

    val app = selectedApp
    if (app == null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                SectionHeader(
                    title = tr("Operaciones de apps (AppOps)", "App Operations (AppOps)"),
                    subtitle = tr("Control granular de operaciones ocultas: segundo plano, portapapeles, wakelock, cámara y ubicación.", "Fine-grained control over hidden app ops: background run, clipboard, wake lock, camera & location."),
                    icon = Icons.Filled.Security,
                    accent = CategoryAccents.Apps
                )
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(tr("Selecciona una app para editar sus AppOps…", "Select an app to edit its AppOps…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filteredApps, key = { it.packageName }) { item ->
                Card(
                    onClick = {
                        selectedApp = item
                        scope.launch { loadOps(item.packageName) }
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppIconView(packageName = item.packageName, contentDescription = item.label)
                        Column(Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    } else {
        val visibleOps = remember(ops, opQuery) {
            ops.filter { opQuery.isBlank() || it.opName.contains(opQuery, true) || it.mode.contains(opQuery, true) }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppIconView(packageName = app.packageName, size = 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                onClick = { selectedApp = null }
                            ) { Text(tr("Cambiar", "Change"), maxLines = 1, softWrap = false) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { AppOpsToolManager.resetOps(app.packageName) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "AppOps restablecidas", "AppOps reset")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    if (ok) loadOps(app.packageName)
                                }
                            }) { Text(tr("Restablecer todo", "Reset All Ops")) }
                        }
                    }
                }
            }
            if (loadingOps) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            item {
                OutlinedTextField(
                    value = opQuery,
                    onValueChange = { opQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(tr("Filtrar operación (ej. CLIPBOARD, WAKE_LOCK)…", "Filter operation (e.g. CLIPBOARD, WAKE_LOCK)…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(visibleOps, key = { it.opName }) { entry ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                entry.opName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            StatusPill(
                                label = entry.mode.uppercase(),
                                tone = when (entry.mode) {
                                    "allow" -> StatusTone.ACTIVE
                                    "ignore", "deny" -> StatusTone.DANGER
                                    "foreground" -> StatusTone.WARNING
                                    else -> StatusTone.INFO
                                }
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppOpsToolManager.opModes.forEach { m ->
                                FilterChip(
                                    selected = entry.mode == m,
                                    onClick = {
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) { AppOpsToolManager.setOp(app.packageName, entry.opName, m) }
                                            if (ok) {
                                                ops = ops.map { if (it.opName == entry.opName) it.copy(mode = m) else it }
                                            } else {
                                                Toast.makeText(context, AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    label = { Text(m) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApkIconChangerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<InstalledAppSummary?>(null) }
    var customLabel by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var bgColor by remember { mutableIntStateOf(ApkIconChangerManager.backgroundPresets.first()) }
    var paddingFraction by remember { mutableFloatStateOf(0.14f) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ApkExtractorManager.listInstalledApps(context).filter { !it.isSystemApp } }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                                .copy(Bitmap.Config.ARGB_8888, false)
                        } else {
                            @Suppress("DEPRECATION")
                            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                        }
                    }.getOrNull()
                }
                if (bmp != null) pickedBitmap = bmp
            }
        }
    }

    val composedPreview = remember(pickedBitmap, selectedApp, bgColor, paddingFraction) {
        val fg = pickedBitmap ?: selectedApp?.let { app ->
            runCatching { context.packageManager.getApplicationIcon(app.packageName).toBitmap(192, 192) }.getOrNull()
        }
        fg?.let { ApkIconChangerManager.composeAdaptiveBitmap(it, bgColor, 256, paddingFraction) }
    }

    val filtered = remember(apps, query) {
        apps.filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }.take(60)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Cambiador de icono de APK", "APK Icon Changer"),
                subtitle = tr("Personaliza el icono y nombre: crea un acceso directo en inicio o exporta un APK parcheado.", "Customize app icons & labels: pin a custom launcher shortcut or export an icon-patched APK."),
                icon = Icons.Filled.Image,
                accent = CategoryAccents.Apk
            )
        }

        val target = selectedApp
        if (target != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            composedPreview?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp))
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(target.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(target.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                TextButton(onClick = { selectedApp = null; pickedBitmap = null }) {
                                    Text(tr("Elegir otra app", "Pick another app"))
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customLabel,
                            onValueChange = { customLabel = it },
                            label = { Text(tr("Nombre personalizado", "Custom Label")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Image, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Elegir imagen de la galería", "Pick Custom Image from Gallery"))
                        }

                        Text(tr("Color de fondo adaptativo", "Adaptive Background Color"), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ApkIconChangerManager.backgroundPresets.forEach { argb ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .then(
                                            if (bgColor == argb) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            else Modifier
                                        )
                                        .clickable { bgColor = argb }
                                )
                            }
                        }

                        Text(tr("Margen interno: ${(paddingFraction * 100).toInt()}%", "Icon Padding: ${(paddingFraction * 100).toInt()}%"), style = MaterialTheme.typography.labelMedium)
                        Slider(value = paddingFraction, onValueChange = { paddingFraction = it }, valueRange = 0f..0.3f)

                        if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                        Button(
                            enabled = composedPreview != null && !busy,
                            onClick = {
                                val bmp = composedPreview ?: return@Button
                                val ok = ApkIconChangerManager.pinCustomShortcut(context, target.packageName, customLabel, bmp)
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Acceso directo creado en inicio", "Custom shortcut requested")
                                    else AppLocaleManager.tr(context, "Tu launcher no soporta accesos directos fijados", "Launcher does not support pinned shortcuts"),
                                    Toast.LENGTH_LONG
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AppShortcut, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Crear icono en pantalla de inicio", "Pin Custom Icon to Home Screen"))
                        }

                        val baseApk = target.apkFiles.firstOrNull()
                        if (baseApk != null) {
                            OutlinedButton(
                                enabled = composedPreview != null && !busy,
                                onClick = {
                                    val bmp = composedPreview ?: return@OutlinedButton
                                    scope.launch {
                                        busy = true
                                        val path = withContext(Dispatchers.IO) {
                                            ApkIconChangerManager.exportIconPatchedApk(baseApk, target.packageName, bmp)
                                        }
                                        busy = false
                                        Toast.makeText(
                                            context,
                                            if (path != null) AppLocaleManager.tr(context, "APK parcheado en $path", "Patched APK saved to $path")
                                            else AppLocaleManager.tr(context, "Error al parchear APK", "Failed to patch APK"),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(tr("Exportar APK con icono parcheado", "Export Icon-Patched APK"))
                            }
                        }
                    }
                }
            }
        } else {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(tr("Buscar app para cambiar su icono…", "Search app to customize icon…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filtered, key = { it.packageName }) { item ->
                Card(
                    onClick = {
                        selectedApp = item
                        customLabel = item.label
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppIconView(packageName = item.packageName, contentDescription = item.label)
                        Column(Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
