package dev.anjelojcr.slimdroid.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.BuildConfig
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.core.UpdateCheckResult
import dev.anjelojcr.slimdroid.service.ForegroundAppWatcherService
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.shell.SetupHelper
import dev.anjelojcr.slimdroid.tools.BackupManager
import dev.anjelojcr.slimdroid.tools.BatteryTweaksManager
import dev.anjelojcr.slimdroid.tools.ButtonActionType
import dev.anjelojcr.slimdroid.tools.ButtonRemapperStore
import dev.anjelojcr.slimdroid.tools.NotifyHubStore
import dev.anjelojcr.slimdroid.tools.NotifyRule
import dev.anjelojcr.slimdroid.tools.NotifyRuleAction
import dev.anjelojcr.slimdroid.tools.ProfileManager
import dev.anjelojcr.slimdroid.tools.QsTileConfigStore
import dev.anjelojcr.slimdroid.tools.SystemDarkMode
import dev.anjelojcr.slimdroid.tools.SystemProfile
import dev.anjelojcr.slimdroid.tools.SystemResetManager
import dev.anjelojcr.slimdroid.tools.TerminalPreset
import dev.anjelojcr.slimdroid.tools.TerminalPresetManager
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilesScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profiles by remember { mutableStateOf(ProfileManager.getAll(context)) }
    var watcherRunning by remember { mutableStateOf(ForegroundAppWatcherService.isRunning) }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Foreground App Auto-Actions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "Background watcher applying per-app Refresh Rate, per-app DPI, Auto Force-Stop & Auto Permission Revoke.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = watcherRunning,
                        onCheckedChange = { enable ->
                            val svc = Intent(context, ForegroundAppWatcherService::class.java)
                            if (enable) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(svc)
                                else context.startService(svc)
                            } else {
                                context.stopService(svc)
                            }
                            watcherRunning = enable
                        }
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("System Profiles (${profiles.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = { showAddDialog = true }) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(4.dp))
                    Text("New Profile")
                }
            }
        }

        items(profiles, key = { it.id }) { profile ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(profile.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row {
                            Button(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { ProfileManager.apply(context, profile) }
                                    Toast.makeText(context, if (ok) "Applied ${profile.name}" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                                }
                            }) { Text("Apply") }
                            IconButton(onClick = {
                                val next = profiles.filterNot { it.id == profile.id }
                                profiles = next
                                ProfileManager.saveAll(context, next)
                            }) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        profile.windowScale?.let { StatusPill("Anim ${it}x", StatusTone.INFO) }
                        profile.smallestWidthDp?.let { StatusPill("${it}dp", StatusTone.INFO) }
                        profile.refreshRateHz?.let { StatusPill("${it.toInt()}Hz", StatusTone.ACTIVE) }
                        profile.dozePresetId?.let { StatusPill("Doze: $it", StatusTone.WARNING) }
                        profile.darkMode?.let { StatusPill("Theme: ${it.label}", StatusTone.INFO) }
                    }
                    profile.shellCommand?.let { cmd ->
                        Text("$ $cmd", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var animStr by remember { mutableStateOf("0.5") }
        var dpStr by remember { mutableStateOf("") }
        var hzStr by remember { mutableStateOf("") }
        var shellCmd by remember { mutableStateOf("") }
        var dozeId by remember { mutableStateOf("stock") }
        var darkMode by remember { mutableStateOf<SystemDarkMode?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Create System Profile") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Profile Name") }, singleLine = true)
                    OutlinedTextField(value = animStr, onValueChange = { animStr = it }, label = { Text("Animation Scale (e.g. 0.5, blank to skip)") }, singleLine = true)
                    OutlinedTextField(value = dpStr, onValueChange = { dpStr = it.filter(Char::isDigit) }, label = { Text("Smallest Width dp (optional)") }, singleLine = true)
                    OutlinedTextField(value = hzStr, onValueChange = { hzStr = it.filter(Char::isDigit) }, label = { Text("Refresh Rate Hz (optional)") }, singleLine = true)
                    Text("Doze Preset", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BatteryTweaksManager.dozePresets.forEach { d ->
                            FilterChip(selected = dozeId == d.id, onClick = { dozeId = d.id }, label = { Text(d.name) })
                        }
                    }
                    Text("Dark Mode", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SystemDarkMode.entries.forEach { dm ->
                            FilterChip(selected = darkMode == dm, onClick = { darkMode = if (darkMode == dm) null else dm }, label = { Text(dm.label) })
                        }
                    }
                    OutlinedTextField(value = shellCmd, onValueChange = { shellCmd = it }, label = { Text("Extra Shell Command (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val sc = animStr.toFloatOrNull()
                        val created = SystemProfile(
                            id = "prof_${System.currentTimeMillis()}",
                            name = name.trim(),
                            windowScale = sc,
                            transitionScale = sc,
                            animatorScale = sc,
                            smallestWidthDp = dpStr.toIntOrNull(),
                            refreshRateHz = hzStr.toFloatOrNull(),
                            dozePresetId = dozeId,
                            darkMode = darkMode,
                            shellCommand = shellCmd.trim().takeIf { it.isNotBlank() }
                        )
                        val next = profiles + created
                        profiles = next
                        ProfileManager.saveAll(context, next)
                        showAddDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var commandInput by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("SlimDroid Privileged Shell ready.\nEnter any Android command (pm, am, wm, settings, dumpsys, getprop)…") }
    var running by remember { mutableStateOf(false) }
    var presets by remember { mutableStateOf(TerminalPresetManager.getAll(context)) }
    var showSavePreset by remember { mutableStateOf(false) }

    fun exec(cmd: String) {
        if (cmd.isBlank() || running) return
        scope.launch {
            running = true
            val res = withContext(Dispatchers.IO) {
                CommandExecutor.execute(arrayOf("sh", "-c", cmd))
            }
            running = false
            output = buildString {
                appendLine("$ $cmd")
                appendLine("[exit ${res.exitCode}]")
                append(res.output.ifBlank { "(no output)" })
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commandInput,
                        onValueChange = { commandInput = it },
                        label = { Text("Shell command (Shizuku / Root)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = commandInput.isNotBlank() && !running,
                            onClick = { exec(commandInput.trim()) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Run")
                        }
                        OutlinedButton(
                            enabled = commandInput.isNotBlank(),
                            onClick = { showSavePreset = true }
                        ) { Text("Save") }
                    }
                    if (running) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TerminalPresetManager.quickSuggestions.forEach { (cmd, label) ->
                            AssistChip(
                                onClick = { commandInput = cmd },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Output", style = MaterialTheme.typography.labelLarge)
                        Row {
                            IconButton(onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("Shell Output", output))
                                Toast.makeText(context, "Copied output", Toast.LENGTH_SHORT).show()
                            }) { Icon(Icons.Filled.ContentCopy, contentDescription = "Copy") }
                            TextButton(onClick = { output = "" }) { Text("Clear") }
                        }
                    }
                    Text(
                        text = output,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 280.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }

        item { Text("Saved Terminal Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }

        items(presets, key = { it.id }) { preset ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(preset.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(preset.command, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { commandInput = preset.command; exec(preset.command) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Run")
                    }
                    IconButton(onClick = {
                        presets = presets.filterNot { it.id == preset.id }
                        TerminalPresetManager.saveAll(context, presets)
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
    }

    if (showSavePreset) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePreset = false },
            title = { Text("Save Terminal Preset") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    val next = presets + TerminalPreset("tp_${System.currentTimeMillis()}", name.trim(), commandInput.trim())
                    presets = next
                    TerminalPresetManager.saveAll(context, next)
                    showSavePreset = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSavePreset = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotifyHubScreen() {
    val context = LocalContext.current
    var rules by remember { mutableStateOf(NotifyHubStore.getRules(context)) }
    var logs by remember { mutableStateOf(NotifyHubStore.getLogs(context)) }
    var loggingOn by remember { mutableStateOf(NotifyHubStore.isLoggingEnabled(context)) }
    var showLogsTab by remember { mutableStateOf(false) }
    var showAddRule by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Notification Hub (Rules, Flash, Wake & Log)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }) { Text("Notification Access") }
                        Button(onClick = { showAddRule = true }) { Text("+ Rule") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = !showLogsTab, onClick = { showLogsTab = false }, label = { Text("Rules (${rules.size})") })
                        FilterChip(selected = showLogsTab, onClick = {
                            logs = NotifyHubStore.getLogs(context)
                            showLogsTab = true
                        }, label = { Text("History Log (${logs.size})") })
                    }
                    ToggleRow("Log Incoming Notifications", "Stores recent 80 notifications locally", loggingOn) { v ->
                        loggingOn = v
                        NotifyHubStore.setLoggingEnabled(context, v)
                    }
                }
            }
        }

        if (!showLogsTab) {
            items(rules, key = { it.id }) { rule ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(rule.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Action: ${rule.action.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text(
                                "Pkg: ${rule.packageFilter.ifBlank { "Any" }} · Keyword: ${rule.keywordFilter.ifBlank { "Any" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = rule.enabled, onCheckedChange = { en ->
                            rules = rules.map { if (it.id == rule.id) it.copy(enabled = en) else it }
                            NotifyHubStore.saveRules(context, rules)
                        })
                        IconButton(onClick = {
                            rules = rules.filterNot { it.id == rule.id }
                            NotifyHubStore.saveRules(context, rules)
                        }) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                    }
                }
            }
        } else {
            item {
                if (logs.isNotEmpty()) {
                    TextButton(onClick = { NotifyHubStore.clearLogs(context); logs = emptyList() }) { Text("Clear Log") }
                }
            }
            items(logs) { log ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(log.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(log.text, style = MaterialTheme.typography.bodySmall)
                        Text("${log.packageName}${log.matchedRule?.let { " · Rule: $it" } ?: ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showAddRule) {
        var name by remember { mutableStateOf("") }
        var pkg by remember { mutableStateOf("") }
        var kw by remember { mutableStateOf("") }
        var action by remember { mutableStateOf(NotifyRuleAction.SCREEN_FLASH) }
        var colorHex by remember { mutableStateOf("38BDF8") }

        AlertDialog(
            onDismissRequest = { showAddRule = false },
            title = { Text("New Notification Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Rule Name") }, singleLine = true)
                    OutlinedTextField(value = pkg, onValueChange = { pkg = it }, label = { Text("Package Filter (blank = any)") }, singleLine = true)
                    OutlinedTextField(value = kw, onValueChange = { kw = it }, label = { Text("Keyword Filter (blank = any)") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NotifyRuleAction.entries.forEach { act ->
                            FilterChip(selected = action == act, onClick = { action = act }, label = { Text(act.label) })
                        }
                    }
                    if (action == NotifyRuleAction.SCREEN_FLASH) {
                        OutlinedTextField(value = colorHex, onValueChange = { colorHex = it.take(6).uppercase() }, label = { Text("Flash Color Hex") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    val next = rules + NotifyRule("nr_${System.currentTimeMillis()}", name.trim(), pkg.trim(), kw.trim(), action, colorHex)
                    rules = next
                    NotifyHubStore.saveRules(context, next)
                    showAddRule = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddRule = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ButtonRemapperScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var powerAction by remember { mutableStateOf(ButtonRemapperStore.getAction(context, ButtonRemapperStore.SLOT_POWER_LONG)) }
    var volUpAction by remember { mutableStateOf(ButtonRemapperStore.getAction(context, ButtonRemapperStore.SLOT_VOL_UP_LONG)) }
    var volDownAction by remember { mutableStateOf(ButtonRemapperStore.getAction(context, ButtonRemapperStore.SLOT_VOL_DOWN_LONG)) }
    var customCmd by remember { mutableStateOf(ButtonRemapperStore.getCustomCommand(context)) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ActionSlotCard("Power Long-Press", powerAction, {
                powerAction = it; ButtonRemapperStore.setAction(context, ButtonRemapperStore.SLOT_POWER_LONG, it)
            }) {
                scope.launch { withContext(Dispatchers.IO) { ButtonRemapperStore.executeAction(context, powerAction) } }
            }
        }
        item {
            ActionSlotCard("Volume Up Long-Press", volUpAction, {
                volUpAction = it; ButtonRemapperStore.setAction(context, ButtonRemapperStore.SLOT_VOL_UP_LONG, it)
            }) {
                scope.launch { withContext(Dispatchers.IO) { ButtonRemapperStore.executeAction(context, volUpAction) } }
            }
        }
        item {
            ActionSlotCard("Volume Down Long-Press", volDownAction, {
                volDownAction = it; ButtonRemapperStore.setAction(context, ButtonRemapperStore.SLOT_VOL_DOWN_LONG, it)
            }) {
                scope.launch { withContext(Dispatchers.IO) { ButtonRemapperStore.executeAction(context, volDownAction) } }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Custom Shell Action Command", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = customCmd,
                        onValueChange = {
                            customCmd = it
                            ButtonRemapperStore.setCustomCommand(context, it)
                        },
                        label = { Text("Shell command") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionSlotCard(
    title: String,
    selected: ButtonActionType,
    onSelect: (ButtonActionType) -> Unit,
    onTest: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (selected != ButtonActionType.NONE) {
                    TextButton(onClick = onTest) { Text("Test Action") }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ButtonActionType.entries.forEach { act ->
                    FilterChip(selected = selected == act, onClick = { onSelect(act) }, label = { Text(act.label) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QsTilesScreen() {
    val context = LocalContext.current
    val animPresets = remember { SystemSettingsManager.getAnimationPresets(context) }
    val widthPresets = remember { SystemSettingsManager.getWidthPresets(context) }
    val profiles = remember { ProfileManager.getAll(context) }

    var animTileId by remember { mutableStateOf(QsTileConfigStore.getString(context, QsTileConfigStore.KEY_ANIM_PRESET_ID, "snappy")) }
    var widthTileId by remember { mutableStateOf(QsTileConfigStore.getString(context, QsTileConfigStore.KEY_WIDTH_PRESET_ID, "standard")) }
    var profileTileId by remember { mutableStateOf(QsTileConfigStore.getString(context, QsTileConfigStore.KEY_PROFILE_ID, "turbo")) }
    var termCmd by remember { mutableStateOf(QsTileConfigStore.getString(context, QsTileConfigStore.KEY_TERMINAL_CMD, "am kill-all")) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("10 Built-in Quick Settings Tiles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Pull down your Android Quick Settings shade and tap Edit to add SlimDroid tiles: Caffeine, Always-On Display, Game Mode, Restart SystemUI, Screenshot, Sound Mode, Animation Preset, Display Width, System Profile, and Quick Shell.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Animation Preset Tile Target", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        animPresets.forEach { p ->
                            FilterChip(selected = animTileId == p.id, onClick = {
                                animTileId = p.id
                                QsTileConfigStore.setString(context, QsTileConfigStore.KEY_ANIM_PRESET_ID, p.id)
                            }, label = { Text(p.name) })
                        }
                    }

                    Text("Display Width Tile Target", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        widthPresets.forEach { w ->
                            FilterChip(selected = widthTileId == w.id, onClick = {
                                widthTileId = w.id
                                QsTileConfigStore.setString(context, QsTileConfigStore.KEY_WIDTH_PRESET_ID, w.id)
                            }, label = { Text(w.name) })
                        }
                    }

                    Text("System Profile Tile Target", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        profiles.forEach { prof ->
                            FilterChip(selected = profileTileId == prof.id, onClick = {
                                profileTileId = prof.id
                                QsTileConfigStore.setString(context, QsTileConfigStore.KEY_PROFILE_ID, prof.id)
                            }, label = { Text(prof.name) })
                        }
                    }

                    Text("Quick Shell Tile Command", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = termCmd,
                        onValueChange = {
                            termCmd = it
                            QsTileConfigStore.setString(context, QsTileConfigStore.KEY_TERMINAL_CMD, it)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun ShortcutsScreen(onOpenActivityLauncher: () -> Unit) {
    val context = LocalContext.current
    val itemsList = listOf(
        "Developer Options" to { SetupHelper.openDeveloperOptions(context) },
        "Wireless Debugging" to { SetupHelper.openWirelessDebugging(context) },
        "About Phone" to { SetupHelper.openAboutPhone(context) },
        "Notification Listener Access" to {
            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        },
        "Battery Optimization Settings" to {
            runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        },
        "Display Over Other Apps" to {
            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        },
        "Installed Apps Settings" to {
            runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        },
        "Display Settings" to {
            runCatching { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Button(onClick = onOpenActivityLauncher, modifier = Modifier.fillMaxWidth()) {
                Text("Open Full App Activity Launcher")
            }
        }
        items(itemsList) { (label, action) ->
            Card(onClick = { action() }, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Icon(Icons.Filled.PlayArrow, null)
                }
            }
        }
    }
}

@Composable
fun SettingsAndBackupScreen(
    onOpenSetup: () -> Unit,
    onThemeChanged: () -> Unit,
    updateResult: UpdateCheckResult? = null,
    onCheckUpdates: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pureBlack by remember { mutableStateOf(SystemSettingsManager.isPureBlack(context)) }
    var dynamicColor by remember { mutableStateOf(SystemSettingsManager.isDynamicColor(context)) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = BackupManager.exportJson(context)
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        true
                    }.getOrDefault(false)
                }
                Toast.makeText(context, if (ok) "Backup exported successfully" else "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val count = withContext(Dispatchers.IO) {
                    runCatching {
                        val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                        BackupManager.importJson(context, txt)
                    }.getOrDefault(0)
                }
                Toast.makeText(context, "Imported $count setting entries", Toast.LENGTH_SHORT).show()
                onThemeChanged()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.updater_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        when (updateResult) {
                            is UpdateCheckResult.UpdateAvailable -> StatusPill(
                                label = updateResult.release.tagName,
                                tone = StatusTone.ACTIVE
                            )
                            is UpdateCheckResult.UpToDate -> StatusPill(
                                label = "v${BuildConfig.VERSION_NAME}",
                                tone = StatusTone.INFO
                            )
                            else -> StatusPill(
                                label = "v${BuildConfig.VERSION_NAME}",
                                tone = StatusTone.INFO
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.updater_card_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onCheckUpdates) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_check_updates))
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privileged Execution Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Configure Shizuku (ADB/Root), Direct Root (su), or PC ADB Companion mode.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onOpenSetup) { Text("Configure Shizuku / Root / ADB") }
                }
            }
        }

        item {
            ToggleRow("Material You Dynamic Color", "Android 12+ wallpaper color palette", dynamicColor) { v ->
                dynamicColor = v
                SystemSettingsManager.setDynamicColor(context, v)
                onThemeChanged()
            }
        }
        item {
            ToggleRow("Pure Black AMOLED Dark Theme", "True #000000 background in dark mode", pureBlack) { v ->
                pureBlack = v
                SystemSettingsManager.setPureBlack(context, v)
                onThemeChanged()
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backup & Restore Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Export or import all presets, profiles, debloat history, terminal scripts, and notification rules as JSON.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { exportLauncher.launch("SlimDroid-backup.json") }, modifier = Modifier.weight(1f)) {
                            Text("Export JSON")
                        }
                        OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                            Text("Import JSON")
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("System Reset Manager", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                    Text(
                        "Reverts animations, DPI, refresh rate, status bar icons, Monet colors, HWUI tweaks, Doze constants, ANGLE overrides, and revoked permissions back to Android stock defaults.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) { Text("Revert All System Tweaks") }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Revert all system tweaks?") },
            text = { Text("This will restore stock Android values across display, HWUI, battery/Doze, developer options, and revoked permissions.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showResetConfirm = false
                        scope.launch {
                            val steps = withContext(Dispatchers.IO) { SystemResetManager.revertEverything(context) }
                            Toast.makeText(context, "Reverted $steps subsystem(s)", Toast.LENGTH_LONG).show()
                        }
                    }
                ) { Text("Revert Everything") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
}
