package dev.anjelojcr.slimdroid.ui.screens

import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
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
                    placeholder = { Text("Search apps to extract…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = showSystem,
                        onClick = { showSystem = !showSystem },
                        label = { Text("Show System Apps") }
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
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
                                    if (path != null) "Extracted to $path" else "Extraction failed",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Extract")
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
                    Text("Shell APK / Split APKS Installer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Silent install single .apk or split .apks/.zip bundles using pm install-create/write/commit via Shizuku or Root.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { picker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (selectedUris.isEmpty()) "Select .apk / .apks / .zip File(s)" else "${selectedUris.size} file(s) selected")
                    }

                    OptionCheck("Replace existing app (-r)", replace) { replace = it }
                    OptionCheck("Allow version downgrade (-d)", downgrade) { downgrade = it }
                    OptionCheck("Grant all runtime permissions (-g)", grantAll) { grantAll = it }
                    OptionCheck("Bypass low targetSdk block (Android 14+)", bypassLowSdk) { bypassLowSdk = it }

                    if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                    Button(
                        enabled = !busy && selectedUris.isNotEmpty(),
                        onClick = {
                            scope.launch {
                                busy = true
                                log = "Staging and installing via pm session…"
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
                    ) { Text("Install Silently") }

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
                        Text("$revokedCount revoked permission(s)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        OutlinedButton(onClick = {
                            scope.launch {
                                val count = withContext(Dispatchers.IO) { PermissionsManager.regrantAllRevoked(context) }
                                revokedCount = PermissionsManager.getRevokedRecords(context).size
                                Toast.makeText(context, "Re-granted $count permission(s)", Toast.LENGTH_SHORT).show()
                            }
                        }) { Text("Re-grant All") }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text("Search app to manage runtime permissions…") },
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (autoRevoke) StatusPill("Auto-revoke on exit", StatusTone.WARNING)
                    }
                    TextButton(onClick = {
                        PermissionsManager.setAutoDisablePackage(context, app.packageName, !autoRevoke)
                        autoDisableSet = PermissionsManager.getAutoDisablePackages(context)
                    }) { Text(if (autoRevoke) "Unwatch" else "Auto-Revoke") }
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
                    Text("No dangerous runtime permissions requested.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(perms, key = { it.name }) { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(p.name.substringAfterLast('.'), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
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
                                                Toast.makeText(context, "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { inspectingApp = null }) { Text("Close") } }
        )
    }
}

@Composable
fun AutoForceStopScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var targets by remember { mutableStateOf(AutoForceStopManager.getTargets(context)) }
    var exclusions by remember { mutableStateOf(AutoForceStopManager.getExclusions(context)) }
    var showExclusionsTab by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            ApkExtractorManager.listInstalledApps(context).filter { !it.isSystemApp }
        }
    }

    val filtered = remember(apps, query) {
        apps.filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Force-Stop & Close-Apps Manager", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val c = withContext(Dispatchers.IO) { AutoForceStopManager.forceStopTargets(context) }
                                    Toast.makeText(context, "Force-stopped $c tracked app(s)", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Stop Tracked (${targets.size})") }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val c = withContext(Dispatchers.IO) { AutoForceStopManager.closeNonExcludedUserApps(context) }
                                    Toast.makeText(context, "Closed $c user app(s)", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Close All Others") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !showExclusionsTab, onClick = { showExclusionsTab = false }, label = { Text("Auto-Stop List") })
                        FilterChip(selected = showExclusionsTab, onClick = { showExclusionsTab = true }, label = { Text("Close Exclusions (${exclusions.size})") })
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text("Search user apps…") },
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
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.forceStopApp(app.packageName) }
                            Toast.makeText(context, if (ok) "Stopped ${app.label}" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Stop") }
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
                placeholder = { Text("Search any app to inspect & launch activities…") },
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
                Column(Modifier.padding(12.dp)) {
                    Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            title = { Text("${app.label} Activities (${activities.size})") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activities, key = { it.className }) { act ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(act.className.substringAfterLast('.'), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                Text(
                                    if (act.exported) "Exported" else "Hidden (Shizuku/Root)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (act.exported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { ActivityLauncherManager.launchActivity(context, act) }
                                    if (!ok) Toast.makeText(context, "Unable to launch activity", Toast.LENGTH_SHORT).show()
                                }
                            }) { Icon(Icons.Filled.PlayArrow, contentDescription = "Launch") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedApp = null }) { Text("Close") } }
        )
    }
}
