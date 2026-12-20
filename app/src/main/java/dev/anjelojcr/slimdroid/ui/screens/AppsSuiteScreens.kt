package dev.anjelojcr.slimdroid.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.tools.ActivityEntry
import dev.anjelojcr.slimdroid.tools.ActivityLauncherManager
import dev.anjelojcr.slimdroid.tools.ApkExtractorManager
import dev.anjelojcr.slimdroid.tools.AutoForceStopManager
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.InstallOptions
import dev.anjelojcr.slimdroid.tools.InstalledAppSummary
import dev.anjelojcr.slimdroid.tools.PermissionItem
import dev.anjelojcr.slimdroid.tools.PermissionsManager
import dev.anjelojcr.slimdroid.tools.ShellApkInstaller
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ApkExtractorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var showSystem by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ApkExtractorManager.listInstalledApps(context) }
    }

    val filtered = remember(apps, query, showSystem) {
        apps.filter { (showSystem || !it.isSystemApp) && (query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true)) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(tr("Buscar apps para extraer…", "Search apps to extract…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = showSystem,
                        onClick = { showSystem = !showSystem },
                        label = { Text(tr("Mostrar apps del sistema", "Show System Apps")) }
                    )
                    Text("${filtered.size} apps", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        items(filtered, key = { it.packageName }) { app ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconView(packageName = app.packageName, contentDescription = app.label)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(Formatter.formatShortFileSize(context, app.totalBytes), style = MaterialTheme.typography.labelSmall)
                            if (app.isSplit) StatusPill("${app.apkFiles.size} splits (.apks)", StatusTone.INFO)
                        }
                    }
                    IconButton(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                val path = withContext(Dispatchers.IO) { ApkExtractorManager.extract(app, asZipBundle = app.isSplit) }
                                busy = false
                                Toast.makeText(
                                    context,
                                    if (path != null) AppLocaleManager.tr(context, "Extraído en $path", "Extracted to $path")
                                    else AppLocaleManager.tr(context, "Error al extraer", "Extraction failed"),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = tr("Extraer", "Extract"))
                    }
                }
            }
        }
    }
}

@Composable
fun ApkInstallerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var replace by remember { mutableStateOf(true) }
    var downgrade by remember { mutableStateOf(false) }
    var grantAll by remember { mutableStateOf(false) }
    var bypassLowSdk by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var log by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) selectedUris = uris
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Instalador APK / Split APKS por Shell", "Shell APK / Split APKS Installer"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        tr(
                            "Instala en silencio archivos .apk o paquetes divididos .apks/.zip mediante pm install-create/write/commit usando Shizuku o Root.",
                            "Silent install single .apk or split .apks/.zip bundles using pm install-create/write/commit via Shizuku or Root."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (selectedUris.isEmpty()) tr("Elegir .apk / .apks / .zip", "Select .apk / .apks / .zip")
                            else tr("${selectedUris.size} archivo(s) seleccionado(s)", "${selectedUris.size} file(s) selected"),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OptionCheck(tr("Reemplazar app existente (-r)", "Replace existing app (-r)"), replace) { replace = it }
                    OptionCheck(tr("Permitir bajar de versión (-d)", "Allow version downgrade (-d)"), downgrade) { downgrade = it }
                    OptionCheck(tr("Conceder todos los permisos (-g)", "Grant all runtime permissions (-g)"), grantAll) { grantAll = it }
                    OptionCheck(tr("Omitir bloqueo de targetSdk antiguo (Android 14+)", "Bypass low targetSdk block (Android 14+)"), bypassLowSdk) { bypassLowSdk = it }

                    if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                    Button(
                        enabled = !busy && selectedUris.isNotEmpty(),
                        onClick = {
                            scope.launch {
                                busy = true
                                log = AppLocaleManager.tr(context, "Preparando e instalando sesión pm…", "Staging and installing via pm session…")
                                val outcome = withContext(Dispatchers.IO) {
                                    ShellApkInstaller.installFromUris(
                                        context,
                                        selectedUris,
                                        InstallOptions(replace, downgrade, grantAll, bypassLowSdk)
                                    )
                                }
                                busy = false
                                log = (if (outcome.success) "[OK] " else "[ERROR] ") + outcome.message
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr("Instalar en silencio", "Install Silently")) }

                    if (log.isNotBlank()) {
                        Text(log, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun PermissionsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var inspectingApp by remember { mutableStateOf<InstalledAppSummary?>(null) }
    var perms by remember { mutableStateOf<List<PermissionItem>>(emptyList()) }
    var autoDisableSet by remember { mutableStateOf(PermissionsManager.getAutoDisablePackages(context)) }
    var revokedCount by remember { mutableStateOf(PermissionsManager.getRevokedRecords(context).size) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ApkExtractorManager.listInstalledApps(context) }
    }

    val filtered = remember(apps, query) {
        apps.filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }.take(80)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (revokedCount > 0) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            tr("$revokedCount permiso(s) revocado(s)", "$revokedCount revoked permission(s)"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = {
                                scope.launch {
                                    val count = withContext(Dispatchers.IO) { PermissionsManager.regrantAllRevoked(context) }
                                    revokedCount = PermissionsManager.getRevokedRecords(context).size
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr(context, "Se reconcedieron $count permiso(s)", "Re-granted $count permission(s)"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        ) {
                            Text(
                                tr("Reconceder", "Re-grant All"),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text(tr("Buscar app para gestionar permisos…", "Search app to manage runtime permissions…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.packageName }) { app ->
            val autoRevoke = app.packageName in autoDisableSet
            Card(
                onClick = {
                    inspectingApp = app
                    scope.launch {
                        perms = withContext(Dispatchers.IO) {
                            PermissionsManager.listRuntimePermissions(context, app.packageName)
                        }
                    }
                },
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
                        if (autoRevoke) StatusPill(tr("Autorevocar al salir", "Auto-revoke on exit"), StatusTone.WARNING)
                    }
                    TextButton(
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        onClick = {
                            PermissionsManager.setAutoDisablePackage(context, app.packageName, !autoRevoke)
                            autoDisableSet = PermissionsManager.getAutoDisablePackages(context)
                        }
                    ) {
                        Text(
                            if (autoRevoke) tr("Quitar", "Unwatch")
                            else tr("Vigilar", "Watch"),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    inspectingApp?.let { app ->
        AlertDialog(
            onDismissRequest = { inspectingApp = null },
            title = { Text(app.label) },
            text = {
                if (perms.isEmpty()) {
                    Text(tr("No solicita permisos peligrosos en tiempo de ejecución.", "No dangerous runtime permissions requested."))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(perms, key = { it.name }) { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    p.name.substringAfterLast('.'),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Switch(
                                    checked = p.granted,
                                    onCheckedChange = { grant ->
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                PermissionsManager.setPermission(context, app.packageName, p.name, grant)
                                            }
                                            if (ok) {
                                                perms = withContext(Dispatchers.IO) {
                                                    PermissionsManager.listRuntimePermissions(context, app.packageName)
                                                }
                                                revokedCount = PermissionsManager.getRevokedRecords(context).size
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
            },
            confirmButton = { TextButton(onClick = { inspectingApp = null }) { Text(tr("Cerrar", "Close")) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoForceStopScreen(initialExclusionsTab: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var targets by remember { mutableStateOf(AutoForceStopManager.getTargets(context)) }
    var exclusions by remember { mutableStateOf(AutoForceStopManager.getExclusions(context)) }
    var showExclusionsTab by remember(initialExclusionsTab) { mutableStateOf(initialExclusionsTab) }
    var includeSystemApps by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    fun openAppInfo(pkg: String) {
        val launched = runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.isSuccess
        if (!launched) {
            Toast.makeText(
                context,
                AppLocaleManager.tr(context, "No se pudo abrir Info de la app", "Unable to open App Info"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            ApkExtractorManager.listInstalledApps(context)
        }
    }

    val filtered = remember(apps, query, includeSystemApps) {
        apps.filter {
            (includeSystemApps || !it.isSystemApp) &&
                (query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Gestor de cierre y detención forzada", "Force-Stop & Close-Apps Manager"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val c = withContext(Dispatchers.IO) { AutoForceStopManager.forceStopTargets(context) }
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr(context, "Se detuvieron $c app(s) marcadas", "Force-stopped $c tracked app(s)"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                tr("Detener (${targets.size})", "Stop (${targets.size})"),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val c = withContext(Dispatchers.IO) { AutoForceStopManager.closeNonExcludedUserApps(context) }
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr(context, "Se cerraron $c app(s) de usuario", "Closed $c user app(s)"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                tr("Cerrar resto", "Close Others"),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = !showExclusionsTab, onClick = { showExclusionsTab = false }, label = { Text(tr("Auto-Stop (${targets.size})", "Auto-Stop (${targets.size})"), maxLines = 1) })
                        FilterChip(selected = showExclusionsTab, onClick = { showExclusionsTab = true }, label = { Text(tr("Exclusiones (${exclusions.size})", "Exclusions (${exclusions.size})"), maxLines = 1) })
                        FilterChip(selected = includeSystemApps, onClick = { includeSystemApps = !includeSystemApps }, label = { Text(tr("Apps del sistema", "System apps"), maxLines = 1) })
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text(tr("Buscar app (nombre o paquete)…", "Search app (name or package)…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.packageName }) { app ->
            val checked = if (showExclusionsTab) app.packageName in exclusions else app.packageName in targets
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppIconView(packageName = app.packageName, contentDescription = app.label)
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { openAppInfo(app.packageName) }) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = tr("Info de la app", "App Info"),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    TextButton(
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        onClick = {
                            if (app.packageName == context.packageName) {
                                openAppInfo(app.packageName)
                            } else {
                                scope.launch {
                                    val stopped = withContext(Dispatchers.IO) {
                                        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
                                            DeveloperOptionsManager.forceStopApp(app.packageName)
                                        } else {
                                            false
                                        }
                                    }
                                    if (stopped) {
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr(context, "Detenida ${app.label}", "Stopped ${app.label}"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr(context, "Abriendo Info de la app para Forzar detención", "Opening App Info to Force-Stop"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        openAppInfo(app.packageName)
                                    }
                                }
                            }
                        }
                    ) { Text(tr("Parar", "Stop"), maxLines = 1, softWrap = false) }
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { v ->
                            if (showExclusionsTab) {
                                AutoForceStopManager.toggleExclusion(context, app.packageName, v)
                                exclusions = AutoForceStopManager.getExclusions(context)
                            } else {
                                AutoForceStopManager.toggleTarget(context, app.packageName, v)
                                targets = AutoForceStopManager.getTargets(context)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ActivityLauncherScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<InstalledAppSummary?>(null) }
    var activities by remember { mutableStateOf<List<ActivityEntry>>(emptyList()) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { ApkExtractorManager.listInstalledApps(context) }
    }

    val filtered = remember(apps, query) {
        apps.filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }.take(80)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text(tr("Buscar app para explorar y abrir actividades…", "Search any app to inspect & launch activities…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.packageName }) { app ->
            Card(
                onClick = {
                    selectedApp = app
                    scope.launch {
                        activities = withContext(Dispatchers.IO) {
                            ActivityLauncherManager.listActivities(context, app.packageName)
                        }
                    }
                },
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
                }
            }
        }
    }

    selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            title = { Text(tr("Actividades de ${app.label} (${activities.size})", "${app.label} Activities (${activities.size})")) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activities, key = { it.className }) { act ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(act.className.substringAfterLast('.'), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (act.exported) tr("Exportada", "Exported") else tr("Oculta (Shizuku/Root)", "Hidden (Shizuku/Root)"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (act.exported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { ActivityLauncherManager.launchActivity(context, act) }
                                    if (!ok) Toast.makeText(context, AppLocaleManager.tr(context, "No se pudo abrir la actividad", "Unable to launch activity"), Toast.LENGTH_SHORT).show()
                                }
                            }) { Icon(Icons.Filled.PlayArrow, contentDescription = tr("Abrir", "Launch")) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedApp = null }) { Text(tr("Cerrar", "Close")) } }
        )
    }
}
