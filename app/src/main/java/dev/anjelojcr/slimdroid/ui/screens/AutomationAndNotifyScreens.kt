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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.anjelojcr.slimdroid.BuildConfig
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLanguage
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.core.UpdateCheckResult
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.data.BackendStatus
import dev.anjelojcr.slimdroid.service.ForegroundAppWatcherService
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.shell.SetupHelper
import dev.anjelojcr.slimdroid.tools.BackupManager
import dev.anjelojcr.slimdroid.tools.BatteryTweaksManager
import dev.anjelojcr.slimdroid.tools.BootAutoStartPrefs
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
import dev.anjelojcr.slimdroid.tools.TerminalHistoryStore
import dev.anjelojcr.slimdroid.tools.TerminalPreset
import dev.anjelojcr.slimdroid.tools.TerminalPresetManager
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.java.ShellConsoleHeaderView
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilesScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()
    var profiles by remember { mutableStateOf(ProfileManager.getAll(context)) }
    var watcherRunning by remember { mutableStateOf(ForegroundAppWatcherService.isRunning) }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Perfiles y automatización", "System Profiles & Auto-Actions"),
                subtitle = tr("Aplica configuraciones completas en 1 toque o automatiza reglas por app.", "Apply multi-setting system presets in 1 tap or automate per-app rules."),
                icon = Icons.Filled.Tune,
                accent = CategoryAccents.Automation
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (watcherRunning) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToolIconBadge(icon = Icons.Filled.AutoAwesome, accent = CategoryAccents.Automation)
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(tr("Acciones automáticas en primer plano", "Foreground App Auto-Actions"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            tr(
                                "Aplica Hz por app, DPI por app, recongelado automático, cierre forzado y permisos.",
                                "Applies per-app Hz, per-app DPI, auto-refreeze, force-stop & permission revoke."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                Text(
                    tr("Perfiles (${profiles.size})", "Profiles (${profiles.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Button(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = { showAddDialog = true }
                ) {
                    Icon(Icons.Filled.Add, null)
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Nuevo", "New"), maxLines = 1, softWrap = false)
                }
            }
        }

        items(profiles, key = { it.id }) { profile ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            ToolIconBadge(icon = Icons.Filled.Tune, accent = CategoryAccents.Apps, size = 34.dp, iconSize = 17.dp)
                            Text(
                                profile.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { ProfileManager.apply(context, profile) }
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Perfil aplicado: ${profile.name}", "Applied ${profile.name}")
                                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            ) { Text(tr("Aplicar", "Apply"), maxLines = 1, softWrap = false) }
                            IconButton(onClick = {
                                val next = profiles.filterNot { it.id == profile.id }
                                profiles = next
                                ProfileManager.saveAll(context, next)
                            }) { Icon(Icons.Filled.Delete, contentDescription = tr("Eliminar", "Delete")) }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        profile.windowScale?.let { StatusPill("Anim ${it}x", StatusTone.INFO) }
                        profile.smallestWidthDp?.let { StatusPill("${it}dp", StatusTone.INFO) }
                        profile.refreshRateHz?.let { StatusPill("${it.toInt()}Hz", StatusTone.ACTIVE) }
                        profile.dozePresetId?.let { StatusPill("Doze: $it", StatusTone.WARNING) }
                        profile.darkMode?.let { StatusPill("${tr("Tema", "Theme")}: ${it.displayLabel(es)}", StatusTone.INFO) }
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
            title = { Text(tr("Crear perfil del sistema", "Create System Profile")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Nombre del perfil", "Profile Name")) }, singleLine = true)
                    OutlinedTextField(value = animStr, onValueChange = { animStr = it }, label = { Text(tr("Escala de animación (ej. 0.5, vacío para omitir)", "Animation Scale (e.g. 0.5, blank to skip)")) }, singleLine = true)
                    OutlinedTextField(value = dpStr, onValueChange = { dpStr = it.filter(Char::isDigit) }, label = { Text(tr("Ancho mínimo dp (opcional)", "Smallest Width dp (optional)")) }, singleLine = true)
                    OutlinedTextField(value = hzStr, onValueChange = { hzStr = it.filter(Char::isDigit) }, label = { Text(tr("Tasa de refresco Hz (opcional)", "Refresh Rate Hz (optional)")) }, singleLine = true)
                    Text(tr("Perfil Doze", "Doze Preset"), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BatteryTweaksManager.dozePresets.forEach { d ->
                            FilterChip(selected = dozeId == d.id, onClick = { dozeId = d.id }, label = { Text(d.displayName(es)) })
                        }
                    }
                    Text(tr("Modo oscuro", "Dark Mode"), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SystemDarkMode.entries.forEach { dm ->
                            FilterChip(selected = darkMode == dm, onClick = { darkMode = if (darkMode == dm) null else dm }, label = { Text(dm.displayLabel(es)) })
                        }
                    }
                    OutlinedTextField(value = shellCmd, onValueChange = { shellCmd = it }, label = { Text(tr("Comando Shell adicional (opcional)", "Extra Shell Command (optional)")) }, singleLine = true)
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
                ) { Text(tr("Guardar", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(tr("Cancelar", "Cancel")) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val welcomeText = tr(
        "Shell privilegiado de SlimDroid listo.\nEscribe cualquier comando Android (pm, am, wm, settings, dumpsys, getprop)…",
        "SlimDroid Privileged Shell ready.\nEnter any Android command (pm, am, wm, settings, dumpsys, getprop)…"
    )
    var commandInput by remember { mutableStateOf("") }
    var output by remember(welcomeText) { mutableStateOf(welcomeText) }
    var lastExitCode by remember { mutableIntStateOf(0) }
    var lastExecutedCmd by remember { mutableStateOf("ready") }
    var running by remember { mutableStateOf(false) }
    var presets by remember { mutableStateOf(TerminalPresetManager.getAll(context)) }
    var history by remember { mutableStateOf(TerminalHistoryStore.getAll(context)) }
    var showSavePreset by remember { mutableStateOf(false) }

    val backendStatus = remember { CommandExecutor.resolveStatus(checkRoot = false) }
    val hasPriv = backendStatus != BackendStatus.ADB_ONLY
    val engineBadge = when (backendStatus) {
        BackendStatus.SHIZUKU_ROOT -> "SHIZUKU · ROOT"
        BackendStatus.SHIZUKU_ADB -> "SHIZUKU · ADB"
        BackendStatus.DIRECT_ROOT -> "ROOT · SU"
        BackendStatus.ADB_ONLY -> "ADB ONLY"
    }
    val promptChar = if (backendStatus == BackendStatus.DIRECT_ROOT || backendStatus == BackendStatus.SHIZUKU_ROOT) "#" else "$"

    fun exec(cmd: String) {
        if (cmd.isBlank() || running) return
        history = TerminalHistoryStore.record(context, cmd)
        lastExecutedCmd = cmd
        scope.launch {
            running = true
            val res = withContext(Dispatchers.IO) {
                CommandExecutor.execute(arrayOf("sh", "-c", cmd))
            }
            running = false
            lastExitCode = res.exitCode
            output = buildString {
                appendLine("$promptChar $cmd")
                append(res.output.ifBlank { AppLocaleManager.tr(context, "(sin salida)", "(no output)") })
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Native Java Canvas Cyber-Console Header
        item {
            AndroidView(
                factory = { ctx -> ShellConsoleHeaderView(ctx) },
                update = { view ->
                    view.setStatus(
                        engineBadge,
                        "slimdroid@android:/ $promptChar $lastExecutedCmd",
                        hasPriv
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = commandInput,
                        onValueChange = { commandInput = it },
                        prefix = {
                            Text(
                                "$promptChar ",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        placeholder = { Text(tr("Escribe comando (pm, dumpsys, settings)…", "Enter command (pm, dumpsys, settings)…")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = commandInput.isNotBlank() && !running,
                            onClick = { exec(commandInput.trim()) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Ejecutar", "Run"), maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            enabled = commandInput.isNotBlank(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = { showSavePreset = true }
                        ) { Text(tr("Guardar", "Save"), maxLines = 1, softWrap = false) }
                    }
                    if (running) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TerminalPresetManager.quickSuggestions.forEach { (cmd, label) ->
                            AssistChip(
                                onClick = { commandInput = cmd },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }

        // Dark Console Output Window
        item {
            Surface(
                color = Color(0xFF0A101B),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                tr("CONSOLA", "STDOUT"),
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8)
                            )
                            StatusPill(
                                label = "EXIT $lastExitCode",
                                tone = if (lastExitCode == 0) StatusTone.ACTIVE else StatusTone.DANGER
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("Shell Output", output))
                                Toast.makeText(context, AppLocaleManager.tr(context, "Salida copiada", "Copied output"), Toast.LENGTH_SHORT).show()
                            }) { Icon(Icons.Filled.ContentCopy, contentDescription = tr("Copiar", "Copy"), tint = Color(0xFF94A3B8)) }
                            TextButton(onClick = { output = ""; lastExitCode = 0 }) {
                                Text(tr("Limpiar", "Clear"), color = Color(0xFF38BDF8), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    Text(
                        text = output,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 130.dp, max = 300.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tr("Historial reciente (${history.size})", "Recent History (${history.size})"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = {
                                TerminalHistoryStore.clear(context)
                                history = emptyList()
                            }
                        ) { Text(tr("Limpiar", "Clear"), maxLines = 1, softWrap = false) }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        history.take(10).forEach { cmd ->
                            AssistChip(
                                onClick = { commandInput = cmd },
                                label = { Text(cmd, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        }

        item { Text(tr("Comandos guardados", "Saved Terminal Presets"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }

        items(presets, key = { it.id }) { preset ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ToolIconBadge(icon = Icons.Filled.Terminal, accent = CategoryAccents.Apps, size = 36.dp, iconSize = 18.dp)
                    Column(Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(preset.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(preset.command, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { commandInput = preset.command; exec(preset.command) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = tr("Ejecutar", "Run"), tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                        presets = presets.filterNot { it.id == preset.id }
                        TerminalPresetManager.saveAll(context, presets)
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = tr("Eliminar", "Delete"))
                    }
                }
            }
        }
    }

    if (showSavePreset) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePreset = false },
            title = { Text(tr("Guardar comando en Terminal", "Save Terminal Preset")) },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Nombre", "Name")) }, singleLine = true) },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    val next = presets + TerminalPreset("tp_${System.currentTimeMillis()}", name.trim(), commandInput.trim())
                    presets = next
                    TerminalPresetManager.saveAll(context, next)
                    showSavePreset = false
                }) { Text(tr("Guardar", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showSavePreset = false }) { Text(tr("Cancelar", "Cancel")) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotifyHubScreen() {
    val context = LocalContext.current
    val es = isSpanishUi()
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
            SectionHeader(
                title = tr("Centro de notificaciones", "Notification Hub"),
                subtitle = tr("Reglas por app/palabra clave, destello en pantalla o linterna e historial local.", "Per-app/keyword rules, screen/torch flash & incoming notification history."),
                icon = Icons.Filled.NotificationsActive,
                accent = CategoryAccents.Automation
            )
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        ) { Text(tr("Acceso notif.", "Notif. Access"), maxLines = 1, softWrap = false) }
                        Button(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = { showAddRule = true }
                        ) { Text(tr("+ Regla", "+ Rule"), maxLines = 1, softWrap = false) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = !showLogsTab, onClick = { showLogsTab = false }, label = { Text(tr("Reglas (${rules.size})", "Rules (${rules.size})")) })
                        FilterChip(selected = showLogsTab, onClick = {
                            logs = NotifyHubStore.getLogs(context)
                            showLogsTab = true
                        }, label = { Text(tr("Historial (${logs.size})", "History Log (${logs.size})")) })
                    }
                    ToggleRow(
                        tr("Guardar historial de notificaciones", "Log Incoming Notifications"),
                        tr("Almacena localmente las últimas 80 notificaciones", "Stores recent 80 notifications locally"),
                        loggingOn
                    ) { v ->
                        loggingOn = v
                        NotifyHubStore.setLoggingEnabled(context, v)
                    }
                }
            }
        }

        if (!showLogsTab) {
            items(rules, key = { it.id }) { rule ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(rule.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tr("Acción", "Action")}: ${rule.action.displayLabel(es)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text(
                                "${tr("Paquete", "Pkg")}: ${rule.packageFilter.ifBlank { tr("Cualquiera", "Any") }} · ${tr("Palabra", "Keyword")}: ${rule.keywordFilter.ifBlank { tr("Cualquiera", "Any") }}",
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
                        }) { Icon(Icons.Filled.Delete, contentDescription = tr("Eliminar", "Delete")) }
                    }
                }
            }
        } else {
            item {
                if (logs.isNotEmpty()) {
                    TextButton(onClick = { NotifyHubStore.clearLogs(context); logs = emptyList() }) { Text(tr("Limpiar historial", "Clear Log")) }
                }
            }
            items(logs) { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconView(packageName = log.packageName, size = 36.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(log.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(log.text, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Text("${log.packageName}${log.matchedRule?.let { " · ${tr("Regla", "Rule")}: $it" } ?: ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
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
            title = { Text(tr("Nueva regla de notificación", "New Notification Rule")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Nombre de la regla", "Rule Name")) }, singleLine = true)
                    OutlinedTextField(value = pkg, onValueChange = { pkg = it }, label = { Text(tr("Filtro de paquete (vacío = todos)", "Package Filter (blank = any)")) }, singleLine = true)
                    OutlinedTextField(value = kw, onValueChange = { kw = it }, label = { Text(tr("Palabra clave (vacío = cualquiera)", "Keyword Filter (blank = any)")) }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NotifyRuleAction.entries.forEach { act ->
                            FilterChip(selected = action == act, onClick = { action = act }, label = { Text(act.displayLabel(es)) })
                        }
                    }
                    if (action == NotifyRuleAction.SCREEN_FLASH) {
                        OutlinedTextField(value = colorHex, onValueChange = { colorHex = it.take(6).uppercase() }, label = { Text(tr("Color del flash (Hex)", "Flash Color Hex")) }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    val next = rules + NotifyRule("nr_${System.currentTimeMillis()}", name.trim(), pkg.trim(), kw.trim(), action, colorHex)
                    rules = next
                    NotifyHubStore.saveRules(context, next)
                    showAddRule = false
                }) { Text(tr("Guardar", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddRule = false }) { Text(tr("Cancelar", "Cancel")) } }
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
            ActionSlotCard(tr("Pulsación larga: Encendido", "Power Long-Press"), powerAction, {
                powerAction = it; ButtonRemapperStore.setAction(context, ButtonRemapperStore.SLOT_POWER_LONG, it)
            }) {
                scope.launch { withContext(Dispatchers.IO) { ButtonRemapperStore.executeAction(context, powerAction) } }
            }
        }
        item {
            ActionSlotCard(tr("Pulsación larga: Subir volumen", "Volume Up Long-Press"), volUpAction, {
                volUpAction = it; ButtonRemapperStore.setAction(context, ButtonRemapperStore.SLOT_VOL_UP_LONG, it)
            }) {
                scope.launch { withContext(Dispatchers.IO) { ButtonRemapperStore.executeAction(context, volUpAction) } }
            }
        }
        item {
            ActionSlotCard(tr("Pulsación larga: Bajar volumen", "Volume Down Long-Press"), volDownAction, {
                volDownAction = it; ButtonRemapperStore.setAction(context, ButtonRemapperStore.SLOT_VOL_DOWN_LONG, it)
            }) {
                scope.launch { withContext(Dispatchers.IO) { ButtonRemapperStore.executeAction(context, volDownAction) } }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Comando Shell personalizado", "Custom Shell Action Command"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = customCmd,
                        onValueChange = {
                            customCmd = it
                            ButtonRemapperStore.setCustomCommand(context, it)
                        },
                        label = { Text(tr("Comando Shell", "Shell command")) },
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
    val es = isSpanishUi()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                if (selected != ButtonActionType.NONE) {
                    TextButton(
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        onClick = onTest
                    ) { Text(tr("Probar", "Test"), maxLines = 1, softWrap = false) }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ButtonActionType.entries.forEach { act ->
                    FilterChip(selected = selected == act, onClick = { onSelect(act) }, label = { Text(act.displayLabel(es)) })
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
                    Text(tr("10 Tiles de Ajustes Rápidos integrados", "10 Built-in Quick Settings Tiles"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        tr(
                            "Desliza el panel de Ajustes Rápidos de Android y pulsa Editar para añadir los tiles de SlimDroid: Cafeína, Pantalla siempre activa, Modo Juego, Reiniciar SystemUI, Captura, Modo de sonido, Preset de animación, Ancho de pantalla, Perfil del sistema y Shell rápido.",
                            "Pull down your Android Quick Settings shade and tap Edit to add SlimDroid tiles: Caffeine, Always-On Display, Game Mode, Restart SystemUI, Screenshot, Sound Mode, Animation Preset, Display Width, System Profile, and Quick Shell."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Preset objetivo del tile de Animación", "Animation Preset Tile Target"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        animPresets.forEach { p ->
                            FilterChip(selected = animTileId == p.id, onClick = {
                                animTileId = p.id
                                QsTileConfigStore.setString(context, QsTileConfigStore.KEY_ANIM_PRESET_ID, p.id)
                            }, label = { Text(p.name) })
                        }
                    }

                    Text(tr("Preset objetivo del tile de Ancho DPI", "Display Width Tile Target"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        widthPresets.forEach { w ->
                            FilterChip(selected = widthTileId == w.id, onClick = {
                                widthTileId = w.id
                                QsTileConfigStore.setString(context, QsTileConfigStore.KEY_WIDTH_PRESET_ID, w.id)
                            }, label = { Text(w.name) })
                        }
                    }

                    Text(tr("Perfil objetivo del tile de Sistema", "System Profile Tile Target"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        profiles.forEach { prof ->
                            FilterChip(selected = profileTileId == prof.id, onClick = {
                                profileTileId = prof.id
                                QsTileConfigStore.setString(context, QsTileConfigStore.KEY_PROFILE_ID, prof.id)
                            }, label = { Text(prof.name) })
                        }
                    }

                    Text(tr("Comando del tile Shell rápido", "Quick Shell Tile Command"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
        tr("Opciones de desarrollador", "Developer Options") to { SetupHelper.openDeveloperOptions(context) },
        tr("Depuración inalámbrica", "Wireless Debugging") to { SetupHelper.openWirelessDebugging(context) },
        tr("Acerca del teléfono", "About Phone") to { SetupHelper.openAboutPhone(context) },
        tr("Acceso a notificaciones", "Notification Listener Access") to {
            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        },
        tr("Optimización de batería", "Battery Optimization Settings") to {
            runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        },
        tr("Mostrar sobre otras apps", "Display Over Other Apps") to {
            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        },
        tr("Aplicaciones instaladas", "Installed Apps Settings") to {
            runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        },
        tr("Ajustes de pantalla", "Display Settings") to {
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
                Text(tr("Abrir lanzador de actividades", "Open App Activity Launcher"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        items(itemsList) { (label, action) ->
            Card(onClick = { action() }, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    Icon(Icons.Filled.PlayArrow, null)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndBackupScreen(
    onOpenSetup: () -> Unit,
    onThemeChanged: () -> Unit,
    onLanguageChanged: () -> Unit = {},
    updateResult: UpdateCheckResult? = null,
    onCheckUpdates: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedLanguage by remember { mutableStateOf(AppLocaleManager.getLanguage(context)) }
    var pureBlack by remember { mutableStateOf(SystemSettingsManager.isPureBlack(context)) }
    var dynamicColor by remember { mutableStateOf(SystemSettingsManager.isDynamicColor(context)) }
    var autoStartWatcher by remember { mutableStateOf(BootAutoStartPrefs.isAutoStartWatcher(context)) }
    var autoStartOverlay by remember { mutableStateOf(BootAutoStartPrefs.isAutoStartOverlay(context)) }
    var bootProfileId by remember { mutableStateOf(BootAutoStartPrefs.getBootProfileId(context)) }
    val allProfiles = remember { ProfileManager.getAll(context) }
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
                Toast.makeText(
                    context,
                    if (ok) AppLocaleManager.tr(context, "Respaldo exportado correctamente", "Backup exported successfully")
                    else AppLocaleManager.tr(context, "Error al exportar respaldo", "Export failed"),
                    Toast.LENGTH_SHORT
                ).show()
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
                Toast.makeText(
                    context,
                    AppLocaleManager.tr(context, "Se importaron $count entradas de ajustes", "Imported $count setting entries"),
                    Toast.LENGTH_SHORT
                ).show()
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
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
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
                    Text(tr("Idioma de la aplicación", "App Language"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        tr("Sigue automáticamente el idioma de Android o elige Español / English manualmente.", "Follows Android language automatically or switch between Español and English anytime."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AppLanguage.SYSTEM to tr("Sistema (Auto)", "System (Auto)"),
                            AppLanguage.SPANISH to "Español",
                            AppLanguage.ENGLISH to "English"
                        ).forEach { (lang, label) ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = {
                                    if (selectedLanguage != lang) {
                                        selectedLanguage = lang
                                        AppLocaleManager.setLanguage(context, lang)
                                        onLanguageChanged()
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Motor de ejecución privilegiada", "Privileged Execution Engine"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        tr("Configura Shizuku (ADB/Root), Root directo (su) o el modo ADB por PC.", "Configure Shizuku (ADB/Root), Direct Root (su), or PC ADB Companion mode."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onOpenSetup) { Text(tr("Configurar Shizuku / Root / ADB", "Configure Shizuku / Root / ADB")) }
                }
            }
        }

        item {
            ToggleRow(
                tr("Color dinámico Material You", "Material You Dynamic Color"),
                tr("Paleta de colores del fondo de pantalla (Android 12+)", "Android 12+ wallpaper color palette"),
                dynamicColor
            ) { v ->
                dynamicColor = v
                SystemSettingsManager.setDynamicColor(context, v)
                onThemeChanged()
            }
        }
        item {
            ToggleRow(
                tr("Tema oscuro negro puro AMOLED", "Pure Black AMOLED Dark Theme"),
                tr("Fondo #000000 real en modo oscuro", "True #000000 background in dark mode"),
                pureBlack
            ) { v ->
                pureBlack = v
                SystemSettingsManager.setPureBlack(context, v)
                onThemeChanged()
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Arranque automático (al reiniciar)", "Auto-Start on Boot"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(tr("Monitor de acciones en primer plano", "Foreground Auto-Actions Watcher"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(tr("Reactiva reglas por app, congelador y limpieza al apagar pantalla", "Resumes per-app rules, auto-refreeze & screen-off clean"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = autoStartWatcher, onCheckedChange = { v ->
                            autoStartWatcher = v
                            BootAutoStartPrefs.setAutoStartWatcher(context, v)
                        })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(tr("Medidor flotante del sistema", "Floating System Meter Overlay"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(tr("Inicia el HUD de métricas automáticamente tras encender", "Starts the live HUD automatically on boot"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = autoStartOverlay, onCheckedChange = { v ->
                            autoStartOverlay = v
                            BootAutoStartPrefs.setAutoStartOverlay(context, v)
                        })
                    }
                    Text(tr("Aplicar perfil al iniciar", "Apply Profile on Boot"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = bootProfileId == null,
                            onClick = {
                                bootProfileId = null
                                BootAutoStartPrefs.setBootProfileId(context, null)
                            },
                            label = { Text(tr("Ninguno", "None"), maxLines = 1, softWrap = false) }
                        )
                        allProfiles.forEach { prof ->
                            FilterChip(
                                selected = bootProfileId == prof.id,
                                onClick = {
                                    bootProfileId = prof.id
                                    BootAutoStartPrefs.setBootProfileId(context, prof.id)
                                },
                                label = { Text(prof.name, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Respaldar y restaurar configuración", "Backup & Restore Configuration"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        tr(
                            "Exporta o importa todos los presets, perfiles, historial del debloater, scripts de terminal y reglas de notificación en formato JSON.",
                            "Export or import all presets, profiles, debloat history, terminal scripts, and notification rules as JSON."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("SlimDroid-backup.json") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(tr("Exportar JSON", "Export JSON"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(tr("Importar JSON", "Import JSON"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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
                    Text(tr("Restablecer ajustes del sistema", "System Reset Manager"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                    Text(
                        tr(
                            "Revierte animaciones, DPI, tasa de refresco, iconos de barra de estado, colores Monet, ajustes HWUI, constantes Doze, drivers ANGLE y permisos revocados a valores de fábrica.",
                            "Reverts animations, DPI, refresh rate, status bar icons, Monet colors, HWUI tweaks, Doze constants, ANGLE overrides, and revoked permissions back to Android stock defaults."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) { Text(tr("Revertir todos los ajustes", "Revert All System Tweaks")) }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(tr("¿Revertir todos los ajustes del sistema?", "Revert all system tweaks?")) },
            text = {
                Text(
                    tr(
                        "Esto restaurará los valores stock de Android en pantalla, HWUI, batería/Doze, opciones de desarrollador y permisos revocados.",
                        "This will restore stock Android values across display, HWUI, battery/Doze, developer options, and revoked permissions."
                    )
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showResetConfirm = false
                        scope.launch {
                            val steps = withContext(Dispatchers.IO) { SystemResetManager.revertEverything(context) }
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr(context, "Se revirtieron $steps subsistema(s)", "Reverted $steps subsystem(s)"),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                ) { Text(tr("Revertir todo", "Revert Everything")) }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text(tr("Cancelar", "Cancel")) } }
        )
    }
}
