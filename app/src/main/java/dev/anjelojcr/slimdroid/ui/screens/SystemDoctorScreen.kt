package dev.anjelojcr.slimdroid.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.DiagnosticIncident
import dev.anjelojcr.slimdroid.tools.DoctorCategory
import dev.anjelojcr.slimdroid.tools.DoctorQuickAction
import dev.anjelojcr.slimdroid.tools.DoctorSeverity
import dev.anjelojcr.slimdroid.tools.MaintenanceManager
import dev.anjelojcr.slimdroid.tools.SystemDoctorManager
import dev.anjelojcr.slimdroid.tools.SystemDoctorReport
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemDoctorScreen(
    onOpenTouchTester: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var report by remember { mutableStateOf<SystemDoctorReport?>(null) }
    var scanning by remember { mutableStateOf(true) }
    var selectedCategory by remember { mutableStateOf<DoctorCategory?>(null) }
    var query by remember { mutableStateOf("") }
    var expandedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var liveWatch by remember { mutableStateOf(false) }

    suspend fun scan() {
        scanning = true
        report = withContext(Dispatchers.IO) { SystemDoctorManager.runFullDiagnosis(context) }
        scanning = false
    }

    LaunchedEffect(Unit) { scan() }

    // Foreground-only Live Watch: polls ONLY while this screen is visible & toggle is ON (0 background services)
    LaunchedEffect(liveWatch) {
        if (!liveWatch) return@LaunchedEffect
        while (isActive && liveWatch) {
            delay(3500L)
            val fresh = withContext(Dispatchers.IO) { SystemDoctorManager.runFullDiagnosis(context) }
            report = fresh
        }
    }

    val filteredIncidents = remember(report, selectedCategory, query, es) {
        report?.incidents.orEmpty().filter { inc ->
            val catOk = selectedCategory == null || inc.category == selectedCategory
            val qOk = query.isBlank() ||
                inc.title(es).contains(query, true) ||
                inc.explanation(es).contains(query, true) ||
                inc.culpritPackage.orEmpty().contains(query, true) ||
                inc.rawEvidence.contains(query, true)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Doctor de Errores y Fallos", "System Error Doctor"),
                subtitle = tr(
                    "Analiza por qué se cerró una app, falló un APK, se trabó el táctil o ocurrió un error interno — explicado en lenguaje claro con solución.",
                    "Diagnoses app crashes, APK install/launch failures, touch freezes & kernel/hardware faults in plain language with fixes."
                ),
                icon = Icons.Filled.MedicalServices,
                accent = CategoryAccents.Performance
            )
        }

        if (scanning) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        report?.let { r ->
            // Hero diagnostic summary card
            item {
                val hasCritical = r.criticalCount > 0
                val cardBg = when {
                    hasCritical -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                    r.highCount > 0 -> Color(0xFFF59E0B).copy(alpha = 0.14f)
                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                }
                Card(colors = CardDefaults.cardColors(containerColor = cardBg), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (r.incidents.isEmpty()) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (hasCritical) MaterialTheme.colorScheme.error else if (r.highCount > 0) Color(0xFFD97706) else Color(0xFF10B981)
                                )
                                Text(
                                    text = if (r.incidents.isEmpty()) tr("Sin errores críticos recientes", "No recent critical faults")
                                    else tr("${r.incidents.size} evento(s) diagnosticados", "${r.incidents.size} issue(s) diagnosed"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusPill(
                                label = if (r.hasPrivilegedLogs) tr("Análisis profundo", "Deep Logs") else tr("Modo básico", "Basic Mode"),
                                tone = if (r.hasPrivilegedLogs) StatusTone.ACTIVE else StatusTone.WARNING
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (r.criticalCount > 0) StatusPill(tr("Críticos: ${r.criticalCount}", "Critical: ${r.criticalCount}"), StatusTone.DANGER)
                            if (r.highCount > 0) StatusPill(tr("Altos: ${r.highCount}", "High: ${r.highCount}"), StatusTone.WARNING)
                            StatusPill(
                                label = tr("Panel táctil: ${r.touchControllers.size}", "Touchscreen: ${r.touchControllers.size}"),
                                tone = if (r.touchControllers.isNotEmpty()) StatusTone.ACTIVE else StatusTone.INFO
                            )
                            if (r.activeOverlayPackages.isNotEmpty()) {
                                StatusPill(
                                    label = tr("Overlays activos: ${r.activeOverlayPackages.size}", "Active overlays: ${r.activeOverlayPackages.size}"),
                                    tone = StatusTone.WARNING
                                )
                            }
                        }

                        if (!r.hasPrivilegedLogs) {
                            Text(
                                tr(
                                    "Conecta Shizuku o Root para inspeccionar el historial completo de crashes de todas las apps, errores de APK, Dropbox y dmesg del kernel.",
                                    "Connect Shizuku or Root to inspect full cross-app crash logs, APK installer errors, Dropbox history and kernel dmesg."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = liveWatch,
                                onClick = { liveWatch = !liveWatch },
                                label = {
                                    Text(
                                        if (liveWatch) tr("Vigilando aquí (0% 2do plano)", "Live Here (0% BG)")
                                        else tr("Vigilar en vivo (solo aquí)", "Live Watch (here only)"),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = !scanning,
                                onClick = { scope.launch { scan() } },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr("Re-escanear", "Re-Scan"), maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = {
                                    val txt = SystemDoctorManager.formatTextReport(r, es)
                                    val cm = context.getSystemService(ClipboardManager::class.java)
                                    cm?.setPrimaryClip(ClipData.newPlainText("DroidForge Doctor Report", txt))
                                    Toast.makeText(context, AppLocaleManager.tr(context, "Informe copiado", "Report copied"), Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Icon(Icons.Filled.ContentCopy, contentDescription = tr("Copiar", "Copy"), modifier = Modifier.size(16.dp)) }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val path = withContext(Dispatchers.IO) { SystemDoctorManager.exportReportToDownloads(r, es) }
                                        Toast.makeText(
                                            context,
                                            if (path != null) AppLocaleManager.tr(context, "Guardado en $path", "Saved to $path")
                                            else AppLocaleManager.tr(context, "Error guardando informe", "Failed to save report"),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Icon(Icons.Filled.Download, contentDescription = tr("Exportar", "Export"), modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            }

            // Hardware Touch Controller + Active Overlays card
            if (r.touchControllers.isNotEmpty() || r.activeOverlayPackages.isNotEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.TouchApp, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(tr("Estado del Digitalizador Táctil", "Touch Digitizer Health"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = onOpenTouchTester, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                    Text(tr("Test Multi-Touch", "Touch Test"), maxLines = 1, softWrap = false)
                                }
                            }
                            r.touchControllers.forEach { tc ->
                                Text(
                                    "${tc.name} · ${tc.maxX}×${tc.maxY} (VID:${tc.vendorId} PID:${tc.productId})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (r.activeOverlayPackages.isNotEmpty()) {
                                Text(
                                    tr(
                                        "Ventanas flotantes activas (pueden bloquear botones de permisos/instalar): ${r.activeOverlayPackages.joinToString()}",
                                        "Active overlays (may block permission/Install buttons): ${r.activeOverlayPackages.joinToString()}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD97706)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search + category filters
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, null) }
                    }
                },
                placeholder = { Text(tr("Buscar por app, APK, táctil, error…", "Search by app, APK, touch, error…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text(tr("Todos", "All")) })
                DoctorCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label(es)) }
                    )
                }
            }
        }

        if (!scanning && filteredIncidents.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        tr(
                            "¡Todo limpio! No se encontraron fallos en esta categoría. Si acabas de tener un error al abrir un APK o con el táctil, pulsa Re-escanear enseguida.",
                            "All clear! No issues found in this category. If an APK or touch error just happened, tap Re-Scan right away."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(filteredIncidents, key = { it.id }) { inc ->
            val isExpanded = inc.id in expandedIds
            DiagnosticIncidentCard(
                inc = inc,
                es = es,
                expanded = isExpanded,
                onToggleExpand = {
                    expandedIds = if (isExpanded) expandedIds - inc.id else expandedIds + inc.id
                },
                onQuickAction = {
                    when (inc.quickAction) {
                        DoctorQuickAction.OPEN_APP_SETTINGS -> {
                            inc.culpritPackage?.let { pkg ->
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        }
                        DoctorQuickAction.FORCE_STOP_APP -> {
                            inc.culpritPackage?.let { pkg ->
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.forceStopApp(pkg) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Detenida: $pkg", "Force-stopped: $pkg")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                        DoctorQuickAction.RUN_QUICK_CLEAN -> {
                            scope.launch {
                                val res = withContext(Dispatchers.IO) { MaintenanceManager.runQuickClean(context, refreshMedia = false) }
                                Toast.makeText(
                                    context,
                                    AppLocaleManager.tr(context, "Limpieza lista (+${res.ramFreedMb} MB RAM)", "Cleaned (+${res.ramFreedMb} MB RAM)"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        DoctorQuickAction.OPEN_TOUCH_TEST -> onOpenTouchTester()
                        DoctorQuickAction.NONE -> Unit
                    }
                }
            )
        }
    }
}

@Composable
private fun DiagnosticIncidentCard(
    inc: DiagnosticIncident,
    es: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onQuickAction: () -> Unit
) {
    val context = LocalContext.current
    val borderCol = when (inc.severity) {
        DoctorSeverity.CRITICAL -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
        DoctorSeverity.HIGH -> Color(0xFFF59E0B).copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
    }
    val tone = when (inc.severity) {
        DoctorSeverity.CRITICAL -> StatusTone.DANGER
        DoctorSeverity.HIGH, DoctorSeverity.MEDIUM -> StatusTone.WARNING
        DoctorSeverity.INFO -> StatusTone.INFO
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderCol),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!inc.culpritPackage.isNullOrBlank()) {
                    AppIconView(packageName = inc.culpritPackage, size = 34.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(inc.title(es), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(inc.severity.label(es), tone)
                        StatusPill(inc.category.label(es), StatusTone.INFO)
                        if (inc.timestampText.isNotBlank()) {
                            Text(inc.timestampText, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (!inc.culpritPackage.isNullOrBlank()) {
                Text(
                    inc.culpritPackage,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "${if (es) "Qué pasó: " else "What happened: "}${inc.explanation(es)}",
                style = MaterialTheme.typography.bodySmall
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${if (es) "Solución: " else "Recommended fix: "}${inc.solution(es)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (inc.quickAction != DoctorQuickAction.NONE) {
                    val actionLabel = when (inc.quickAction) {
                        DoctorQuickAction.OPEN_APP_SETTINGS -> tr("Ajustes de app", "App Settings")
                        DoctorQuickAction.FORCE_STOP_APP -> tr("Forzar cierre", "Force Stop")
                        DoctorQuickAction.RUN_QUICK_CLEAN -> tr("Limpieza rápida", "Quick Clean")
                        DoctorQuickAction.OPEN_TOUCH_TEST -> tr("Probar táctil", "Touch Test")
                        DoctorQuickAction.NONE -> ""
                    }
                    OutlinedButton(onClick = onQuickAction, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(actionLabel, maxLines = 1, softWrap = false)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                if (inc.rawEvidence.isNotBlank()) {
                    TextButton(onClick = onToggleExpand, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                        Text(tr("Traza técnica", "Raw Trace"), maxLines = 1, softWrap = false)
                        Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.size(16.dp))
                    }
                }
            }

            if (expanded && inc.rawEvidence.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0B1120),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = inc.rawEvidence,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("Raw Error", inc.rawEvidence))
                                Toast.makeText(context, AppLocaleManager.tr(context, "Traza copiada", "Trace copied"), Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}
