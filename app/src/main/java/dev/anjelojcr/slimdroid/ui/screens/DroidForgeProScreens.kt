package dev.anjelojcr.slimdroid.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.ApkExtractorManager
import dev.anjelojcr.slimdroid.tools.AppBootAutoStartManager
import dev.anjelojcr.slimdroid.tools.AppDeepInspection
import dev.anjelojcr.slimdroid.tools.AppDeepInspectorManager
import dev.anjelojcr.slimdroid.tools.AppFirewallManager
import dev.anjelojcr.slimdroid.tools.AutoStartAppEntry
import dev.anjelojcr.slimdroid.tools.FirewallAppEntry
import dev.anjelojcr.slimdroid.tools.HardwareSensorInfo
import dev.anjelojcr.slimdroid.tools.HeavyFileEntry
import dev.anjelojcr.slimdroid.tools.InstalledAppSummary
import dev.anjelojcr.slimdroid.tools.LayoutInspectorManager
import dev.anjelojcr.slimdroid.tools.LogcatEntry
import dev.anjelojcr.slimdroid.tools.LogcatManager
import dev.anjelojcr.slimdroid.tools.StorageAnalyzerManager
import dev.anjelojcr.slimdroid.tools.StorageDeepReport
import dev.anjelojcr.slimdroid.tools.UiHierarchyNode
import dev.anjelojcr.slimdroid.ui.ToolRoute
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.AppPickerDialog
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.components.UsageBarCard
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun StitchHeroContainer(
    accent: Color,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(cs.surfaceContainerHigh, cs.surfaceContainer, cs.surfaceContainerLow)
                )
            )
            .border(1.dp, accent.copy(alpha = 0.28f), shape)
            .padding(18.dp)
    ) {
        content()
    }
}

@Composable
private fun StitchCardSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f))
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(22.dp),
            color = cs.surfaceContainer,
            border = border,
            modifier = modifier.fillMaxWidth()
        ) { content() }
    } else {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surfaceContainer,
            border = border,
            modifier = modifier.fillMaxWidth()
        ) { content() }
    }
}

@Composable
private fun ForgeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        } else null
    )
}

private fun copyText(context: android.content.Context, label: String, text: String) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(
        context,
        AppLocaleManager.tr(context, "Copiado al portapapeles", "Copied to clipboard"),
        Toast.LENGTH_SHORT
    ).show()
}

// =========================================================================
// 1. Storage & Heavy Files Analyzer Screen
// =========================================================================

@Composable
fun StorageAnalyzerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var report by remember { mutableStateOf<StorageDeepReport?>(null) }
    var loading by remember { mutableStateOf(true) }
    var pendingDelete by remember { mutableStateOf<HeavyFileEntry?>(null) }
    var showCleanApksConfirm by remember { mutableStateOf(false) }

    fun scan() {
        scope.launch {
            loading = true
            report = withContext(Dispatchers.IO) { StorageAnalyzerManager.analyze() }
            loading = false
        }
    }

    LaunchedEffect(Unit) { scan() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            val rep = report
            val usedFraction = if (rep != null && rep.totalBytes > 0L) {
                (rep.usedBytes.toFloat() / rep.totalBytes.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val usedPct = (usedFraction * 100f).toInt()

            StitchHeroContainer(accent = CategoryAccents.Automation) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ToolIconBadge(icon = Icons.Filled.Storage, accent = CategoryAccents.Automation, size = 46.dp, iconSize = 23.dp)
                            Column {
                                Text(
                                    text = tr("Almacenamiento interno", "Internal Storage"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (rep != null) {
                                        "${Formatter.formatShortFileSize(context, rep.freeBytes)} ${tr("libres de", "free of")} ${Formatter.formatShortFileSize(context, rep.totalBytes)}"
                                    } else tr("Analizando espacio…", "Analyzing storage…"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            onClick = { if (!loading) scan() },
                            shape = CircleShape,
                            color = cs.surfaceContainerHighest,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (loading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { usedFraction },
                        color = if (usedPct > 85) cs.error else CategoryAccents.Automation,
                        trackColor = cs.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(
                            label = "${tr("Usado", "Used")}: $usedPct%",
                            tone = if (usedPct > 85) StatusTone.DANGER else StatusTone.WARNING
                        )
                        if (rep != null) {
                            StatusPill(
                                label = "${rep.heavyFiles.size} ${tr("archivos >20 MB", "files >20 MB")}",
                                tone = StatusTone.INFO
                            )
                        }
                    }
                }
            }
        }

        val current = report
        if (current != null && current.staleApks.isNotEmpty()) {
            item {
                val apkTotal = current.staleApks.sumOf { it.sizeBytes }
                StitchCardSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ToolIconBadge(icon = Icons.Filled.DeleteSweep, accent = CategoryAccents.Apk, size = 42.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("APKs instaladores antiguos", "Old APK Installers"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${current.staleApks.size} APK(s) · ${Formatter.formatShortFileSize(context, apkTotal)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showCleanApksConfirm = true },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Text(tr("Limpiar", "Clean"), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (current != null && current.folders.isNotEmpty()) {
            item {
                Text(
                    text = tr("Carpetas principales", "Top Folders"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            val maxFolder = current.folders.maxOfOrNull { it.sizeBytes }?.coerceAtLeast(1L) ?: 1L
            items(current.folders, key = { it.path }) { folder ->
                UsageBarCard(
                    title = folder.label,
                    subtitle = folder.path,
                    trailingText = Formatter.formatShortFileSize(context, folder.sizeBytes),
                    progress = folder.sizeBytes.toFloat() / maxFolder.toFloat(),
                    accent = CategoryAccents.Automation,
                    icon = Icons.Filled.Folder
                )
            }
        }

        if (current != null) {
            item {
                Text(
                    text = tr("Archivos pesados (> 20 MB)", "Heavy Files (> 20 MB)"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            if (current.heavyFiles.isEmpty()) {
                item {
                    StitchCardSurface {
                        Text(
                            text = tr("No se detectaron archivos mayores a 20 MB en almacenamiento accesible.", "No files larger than 20 MB found in accessible storage."),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(current.heavyFiles, key = { it.path }) { file ->
                    StitchCardSurface {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ToolIconBadge(
                                icon = if (file.isApk) Icons.Filled.Android else Icons.Filled.InsertDriveFile,
                                accent = if (file.isApk) CategoryAccents.Apk else cs.primary,
                                size = 38.dp,
                                iconSize = 19.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${Formatter.formatShortFileSize(context, file.sizeBytes)} · ${file.path}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { pendingDelete = file }) {
                                Icon(Icons.Filled.Delete, contentDescription = null, tint = cs.error)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text(tr("¿Eliminar archivo?", "Delete file?"), fontWeight = FontWeight.Bold) },
            text = {
                Text("${file.name}\n${Formatter.formatShortFileSize(context, file.sizeBytes)}\n\n${file.path}")
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                    onClick = {
                        val target = file
                        pendingDelete = null
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { StorageAnalyzerManager.deleteFile(target.path) }
                            Toast.makeText(
                                context,
                                if (ok) AppLocaleManager.tr(context, "Archivo eliminado", "File deleted")
                                else AppLocaleManager.tr(context, "No se pudo eliminar (requiere permisos/Shizuku)", "Could not delete file"),
                                Toast.LENGTH_SHORT
                            ).show()
                            if (ok) scan()
                        }
                    }
                ) { Text(tr("Eliminar", "Delete")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(tr("Cancelar", "Cancel")) }
            }
        )
    }

    if (showCleanApksConfirm) {
        val apks = report?.staleApks.orEmpty()
        AlertDialog(
            onDismissRequest = { showCleanApksConfirm = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(tr("¿Limpiar ${apks.size} APKs antiguos?", "Clean ${apks.size} old APKs?"), fontWeight = FontWeight.Bold) },
            text = {
                Text(tr("Se borrarán solo los instaladores .apk guardados en Descargas/WhatsApp/Telegram. Tus apps instaladas no se tocan.", "Deletes only downloaded .apk installer files. Installed apps remain untouched."))
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                    onClick = {
                        showCleanApksConfirm = false
                        scope.launch {
                            val deleted = withContext(Dispatchers.IO) {
                                StorageAnalyzerManager.deleteAll(apks.map { it.path })
                            }
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr(context, "Se eliminaron $deleted APK(s)", "Deleted $deleted APK(s)"),
                                Toast.LENGTH_SHORT
                            ).show()
                            scan()
                        }
                    }
                ) { Text(tr("Borrar APKs", "Delete APKs")) }
            },
            dismissButton = {
                TextButton(onClick = { showCleanApksConfirm = false }) { Text(tr("Cancelar", "Cancel")) }
            }
        )
    }
}

// =========================================================================
// 2. Per-App Firewall / Internet Blocker (No VPN)
// =========================================================================

@Composable
fun AppFirewallScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var apps by remember { mutableStateOf<List<FirewallAppEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0=User, 1=Blocked, 2=All
    val hasRoot = remember { AppFirewallManager.hasRootNetControl() }

    fun load() {
        scope.launch {
            loading = true
            apps = withContext(Dispatchers.IO) { AppFirewallManager.loadApps(context) }
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    val filtered = remember(apps, query, filterMode) {
        val q = query.trim().lowercase()
        apps.filter { entry ->
            val modeOk = when (filterMode) {
                0 -> !entry.isSystem
                1 -> entry.isBlocked
                else -> true
            }
            modeOk && (q.isEmpty() || entry.label.lowercase().contains(q) || entry.packageName.lowercase().contains(q))
        }
    }
    val blockedCount = remember(apps) { apps.count { it.isBlocked } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StitchHeroContainer(accent = CategoryAccents.Connectivity) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ToolIconBadge(icon = Icons.Filled.Shield, accent = CategoryAccents.Connectivity, size = 46.dp, iconSize = 23.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Firewall sin VPN", "No-VPN Firewall"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (hasRoot) {
                                    tr("Modo Root activo: bloqueo total Wi-Fi y Datos (iptables + netpolicy)", "Root mode active: full Wi-Fi & Data block (iptables + netpolicy)")
                                } else {
                                    tr("Modo Shizuku: restringe red en segundo plano y datos medidos (cmd netpolicy)", "Shizuku mode: restricts background & metered network (cmd netpolicy)")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = "$blockedCount ${tr("bloqueada(s)", "blocked")}",
                            tone = if (blockedCount > 0) StatusTone.DANGER else StatusTone.ACTIVE
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (blockedCount > 0) {
                                FilledTonalButton(
                                    onClick = {
                                        scope.launch {
                                            val cleared = withContext(Dispatchers.IO) { AppFirewallManager.unblockAll(context, apps) }
                                            Toast.makeText(
                                                context,
                                                AppLocaleManager.tr(context, "$cleared app(s) desbloqueadas", "Unblocked $cleared app(s)"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            load()
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text(tr("Desbloquear todo", "Unblock all"), maxLines = 1, softWrap = false)
                                }
                            }
                            Surface(
                                onClick = { if (!loading) load() },
                                shape = CircleShape,
                                color = cs.surfaceContainerHighest,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text(tr("Buscar app…", "Search app…")) },
                leadingIcon = { Icon(Icons.Filled.Search, null) }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = filterMode == 0, onClick = { filterMode = 0 }, label = { Text(tr("Apps instaladas", "User Apps"), maxLines = 1, softWrap = false) })
                FilterChip(selected = filterMode == 1, onClick = { filterMode = 1 }, label = { Text("${tr("Bloqueadas", "Blocked")} ($blockedCount)", maxLines = 1, softWrap = false) })
                FilterChip(selected = filterMode == 2, onClick = { filterMode = 2 }, label = { Text(tr("Todas", "All"), maxLines = 1, softWrap = false) })
            }
        }

        if (loading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { entry ->
                StitchCardSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppIconView(packageName = entry.packageName, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "UID ${entry.uid} · ${entry.packageName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ForgeSwitch(
                            checked = entry.isBlocked,
                            onCheckedChange = { block ->
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        AppFirewallManager.setBlocked(context, entry, block)
                                    }
                                    if (ok) {
                                        apps = apps.map {
                                            if (it.packageName == entry.packageName) it.copy(isBlocked = block) else it
                                        }
                                    } else {
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr(context, "Requiere Shizuku o Root activo", "Requires active Shizuku or Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. App Boot Auto-Start Blocker Screen (`BOOT_COMPLETED` / AppOps)
// =========================================================================

@Composable
fun AppAutoStartScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var apps by remember { mutableStateOf<List<AutoStartAppEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0=User, 1=Blocked, 2=All

    fun load() {
        scope.launch {
            loading = true
            apps = withContext(Dispatchers.IO) { AppBootAutoStartManager.loadApps(context) }
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    val filtered = remember(apps, query, filterMode) {
        val q = query.trim().lowercase()
        apps.filter { entry ->
            val modeOk = when (filterMode) {
                0 -> !entry.isSystem
                1 -> entry.bootBlocked
                else -> true
            }
            modeOk && (q.isEmpty() || entry.label.lowercase().contains(q) || entry.packageName.lowercase().contains(q))
        }
    }
    val blockedCount = remember(apps) { apps.count { it.bootBlocked } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StitchHeroContainer(accent = CategoryAccents.Device) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ToolIconBadge(icon = Icons.Filled.PowerSettingsNew, accent = CategoryAccents.Device, size = 46.dp, iconSize = 23.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Gestor de Autoarranque", "Boot Auto-Start Manager"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "Impide que apps arranquen solas al encender Android (BOOT_COMPLETED + RUN_ANY_IN_BACKGROUND).",
                                    "Prevents apps from auto-starting on boot via AppOps (BOOT_COMPLETED + background)."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = "$blockedCount / ${apps.size} ${tr("bloqueadas", "blocked")}",
                            tone = if (blockedCount > 0) StatusTone.ACTIVE else StatusTone.INFO
                        )
                        if (blockedCount > 0) {
                            FilledTonalButton(
                                onClick = {
                                    scope.launch {
                                        val count = withContext(Dispatchers.IO) { AppBootAutoStartManager.allowAll(context, apps) }
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr(context, "$count app(s) restauradas", "Restored $count app(s)"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        load()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text(tr("Permitir todo", "Allow all"), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text(tr("Buscar app con autoarranque…", "Search auto-start app…")) },
                leadingIcon = { Icon(Icons.Filled.Search, null) }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = filterMode == 0, onClick = { filterMode = 0 }, label = { Text(tr("Apps instaladas", "User Apps"), maxLines = 1, softWrap = false) })
                FilterChip(selected = filterMode == 1, onClick = { filterMode = 1 }, label = { Text("${tr("Bloqueadas", "Blocked")} ($blockedCount)", maxLines = 1, softWrap = false) })
                FilterChip(selected = filterMode == 2, onClick = { filterMode = 2 }, label = { Text(tr("Todas", "All"), maxLines = 1, softWrap = false) })
            }
        }

        if (loading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { entry ->
                StitchCardSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppIconView(packageName = entry.packageName, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (entry.bootBlocked) {
                                    tr("Autoarranque bloqueado", "Auto-start blocked")
                                } else {
                                    entry.packageName
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.bootBlocked) cs.tertiary else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ForgeSwitch(
                            checked = entry.bootBlocked,
                            onCheckedChange = { block ->
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        AppBootAutoStartManager.setBootBlocked(context, entry.packageName, block)
                                    }
                                    if (ok) {
                                        apps = apps.map {
                                            if (it.packageName == entry.packageName) it.copy(bootBlocked = block) else it
                                        }
                                    } else {
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr(context, "Requiere Shizuku o Root activo", "Requires active Shizuku or Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. Live Logcat Viewer Screen
// =========================================================================

@Composable
fun LogcatViewerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var entries by remember { mutableStateOf<List<LogcatEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var levelFilter by remember { mutableStateOf('A') } // A=All, E, W, I, D
    var autoRefresh by remember { mutableStateOf(false) }

    suspend fun fetchLogs() {
        loading = true
        entries = withContext(Dispatchers.IO) { LogcatManager.readRecent(300) }
        loading = false
    }

    LaunchedEffect(Unit) { fetchLogs() }

    LaunchedEffect(autoRefresh) {
        while (autoRefresh) {
            delay(2500L)
            entries = withContext(Dispatchers.IO) { LogcatManager.readRecent(300) }
        }
    }

    val filtered = remember(entries, query, levelFilter) {
        val q = query.trim().lowercase()
        entries.filter { e ->
            val lvlOk = levelFilter == 'A' || e.level == levelFilter
            lvlOk && (q.isEmpty() || e.tag.lowercase().contains(q) || e.message.lowercase().contains(q))
        }.reversed()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StitchHeroContainer(accent = CategoryAccents.Performance) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolIconBadge(icon = Icons.Filled.BugReport, accent = CategoryAccents.Performance, size = 40.dp)
                        Column {
                            Text(
                                text = tr("Visor Logcat en vivo", "Live Logcat Viewer"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${filtered.size} ${tr("líneas visibles", "visible lines")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { scope.launch { fetchLogs() } },
                            shape = CircleShape,
                            color = cs.surfaceContainerHighest,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Refresh, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            onClick = {
                                val raw = filtered.take(150).joinToString("\n") { "${it.timestamp} ${it.level}/${it.tag}: ${it.message}" }
                                copyText(context, "DroidForge Logcat", raw)
                            },
                            shape = CircleShape,
                            color = cs.surfaceContainerHighest,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.ContentCopy, null, tint = cs.primary, modifier = Modifier.size(17.dp))
                            }
                        }
                        Surface(
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { LogcatManager.clearBuffer() }
                                    fetchLogs()
                                }
                            },
                            shape = CircleShape,
                            color = cs.errorContainer.copy(alpha = 0.45f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Delete, null, tint = cs.error, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf('A' to tr("Todos", "All"), 'E' to "Error", 'W' to "Warn", 'I' to "Info", 'D' to "Debug").forEach { (lvl, label) ->
                        FilterChip(
                            selected = levelFilter == lvl,
                            onClick = { levelFilter = lvl },
                            label = { Text(label, maxLines = 1, softWrap = false) }
                        )
                    }
                    FilterChip(
                        selected = autoRefresh,
                        onClick = { autoRefresh = !autoRefresh },
                        label = { Text(tr("Auto 2.5s", "Auto 2.5s"), maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text(tr("Filtrar por tag, paquete o error…", "Filter by tag, package, or error…")) },
            leadingIcon = { Icon(Icons.Filled.Search, null) }
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0A101B),
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            if (loading && entries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered) { item ->
                        val lvlColor = when (item.level) {
                            'E', 'F' -> Color(0xFFF87171)
                            'W' -> Color(0xFFFBBF24)
                            'I' -> Color(0xFF38BDF8)
                            else -> Color(0xFF94A3B8)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { copyText(context, item.tag, "${item.timestamp} ${item.level}/${item.tag}: ${item.message}") }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.level}",
                                    color = lvlColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = item.tag,
                                    color = lvlColor,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.timestamp.isNotBlank()) {
                                    Text(
                                        text = item.timestamp.substringAfter(' '),
                                        color = Color(0xFF64748B),
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Text(
                                text = item.message,
                                color = Color(0xFFE2E8F0),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        HorizontalDivider(color = Color(0xFF1A2436))
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. DevTools Pro-style Deep App Inspector & Hardware Sensors Screen
// =========================================================================

@Composable
fun AppDeepInspectorScreen(initialPackage: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var activeTab by remember { mutableIntStateOf(0) } // 0=App Inspector, 1=Hardware Sensors
    var showPicker by remember { mutableStateOf(false) }
    var selectedPkg by remember { mutableStateOf(initialPackage ?: context.packageName) }
    var inspection by remember { mutableStateOf<AppDeepInspection?>(null) }
    var loading by remember { mutableStateOf(true) }
    var section by remember { mutableIntStateOf(0) } // 0=Perms, 1=Activities, 2=Services, 3=Receivers, 4=Providers, 5=.so Libs
    var compSearch by remember { mutableStateOf("") }
    var sensors by remember { mutableStateOf<List<HardwareSensorInfo>>(emptyList()) }

    LaunchedEffect(selectedPkg) {
        loading = true
        inspection = withContext(Dispatchers.IO) { AppDeepInspectorManager.inspectPackage(context, selectedPkg) }
        loading = false
    }

    LaunchedEffect(activeTab) {
        if (activeTab == 1 && sensors.isEmpty()) {
            sensors = withContext(Dispatchers.IO) { AppDeepInspectorManager.listHardwareSensors(context) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    leadingIcon = { Icon(Icons.Filled.Apps, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(tr("Inspector APK/Manifest", "App / Manifest Inspector"), maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    leadingIcon = { Icon(Icons.Filled.Sensors, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(tr("Sensores", "Sensors"), maxLines = 1, softWrap = false) }
                )
            }
        }

        if (activeTab == 1) {
            item {
                StitchHeroContainer(accent = CategoryAccents.Device) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ToolIconBadge(icon = Icons.Filled.Sensors, accent = CategoryAccents.Device, size = 44.dp)
                        Column {
                            Text(tr("Sensores de hardware", "Hardware Sensors"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${sensors.size} ${tr("sensores detectados en el dispositivo", "sensors detected on device")}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
            items(sensors) { sensor ->
                StitchCardSurface {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(sensor.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${sensor.vendor} · ${sensor.typeName}", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                        Text(
                            "${tr("Consumo", "Power")}: ${sensor.powerMa} mA · ${tr("Rango máx", "Max range")}: ${sensor.maxRange}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                val info = inspection
                StitchHeroContainer(accent = CategoryAccents.SystemUi) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppIconView(packageName = selectedPkg, size = 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info?.label ?: selectedPkg,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selectedPkg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { showPicker = true },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Text(tr("Elegir app", "Pick App"), maxLines = 1, softWrap = false)
                            }
                        }

                        if (info != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill("v${info.versionName} (${info.versionCode})", StatusTone.INFO)
                                StatusPill("UID ${info.uid}", StatusTone.ACTIVE)
                                StatusPill("SDK ${info.minSdk}–${info.targetSdk}", StatusTone.INFO)
                                StatusPill(Formatter.formatShortFileSize(context, info.apkSizeBytes), StatusTone.WARNING)
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF0A101B),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("SHA-256", style = MaterialTheme.typography.labelSmall, color = cs.primary, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = info.sha256Cert,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFFE2E8F0)
                                    )
                                    Text(
                                        text = "APK: ${info.apkPath}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFF94A3B8),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        copyText(context, "DroidForge Manifest", AppDeepInspectorManager.buildManifestReport(info))
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Copiar reporte", "Copy Report"), maxLines = 1, softWrap = false)
                                }
                                if (info.nativeLibs.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val path = withContext(Dispatchers.IO) { AppDeepInspectorManager.extractNativeLibs(info) }
                                                Toast.makeText(
                                                    context,
                                                    if (path != null) AppLocaleManager.tr(context, "Librerías .so extraídas en:\n$path", "Extracted .so libs to:\n$path")
                                                    else AppLocaleManager.tr(context, "Error extrayendo librerías .so", "Failed extracting .so libs"),
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.weight(1f).height(42.dp)
                                    ) {
                                        Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("${tr("Extraer .so", "Pull .so")} (${info.nativeLibs.size})", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val info = inspection
            if (info != null) {
                item {
                    val tabs = listOf(
                        "${tr("Permisos", "Permissions")} (${info.permissions.size})",
                        "Activities (${info.activities.size})",
                        "Services (${info.services.size})",
                        "Receivers (${info.receivers.size})",
                        "Providers (${info.providers.size})",
                        "Libs .so (${info.nativeLibs.size})"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            FilterChip(
                                selected = section == idx,
                                onClick = { section = idx },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = compSearch,
                        onValueChange = { compSearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text(tr("Buscar en Manifest / componentes…", "Search Manifest / components…")) },
                        leadingIcon = { Icon(Icons.Filled.Search, null) }
                    )
                }

                val activeList = when (section) {
                    0 -> info.permissions
                    1 -> info.activities
                    2 -> info.services
                    3 -> info.receivers
                    4 -> info.providers
                    else -> info.nativeLibs
                }.filter { compSearch.isBlank() || it.contains(compSearch.trim(), ignoreCase = true) }

                items(activeList) { itemName ->
                    StitchCardSurface(onClick = { copyText(context, "Component", itemName) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = itemName,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Icon(Icons.Filled.ContentCopy, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        AppPickerDialog(
            title = tr("Seleccionar app a inspeccionar", "Select app to inspect"),
            onPick = { app ->
                selectedPkg = app.packageName
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

// =========================================================================
// 6. DevTools Pro-style UI Layout / Hierarchy Inspector Screen
// =========================================================================

@Composable
fun LayoutInspectorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var nodes by remember { mutableStateOf<List<UiHierarchyNode>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var capturing by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    fun capture(delaySec: Int) {
        if (capturing) return
        scope.launch {
            capturing = true
            errorMsg = null
            if (delaySec > 0) {
                for (s in delaySec downTo 1) {
                    countdown = s
                    delay(1000L)
                }
                countdown = 0
            }
            val (parsed, err) = withContext(Dispatchers.IO) { LayoutInspectorManager.captureCurrentHierarchy() }
            nodes = parsed
            errorMsg = err.takeIf { it.isNotBlank() }
            capturing = false
        }
    }

    val filtered = remember(nodes, query) {
        val q = query.trim().lowercase()
        nodes.filter { n ->
            q.isEmpty() ||
                n.className.lowercase().contains(q) ||
                n.resourceId.lowercase().contains(q) ||
                n.text.lowercase().contains(q) ||
                n.contentDesc.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StitchHeroContainer(accent = CategoryAccents.Apps) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ToolIconBadge(icon = Icons.Filled.Layers, accent = CategoryAccents.Apps, size = 46.dp, iconSize = 23.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Inspector de Layout UI", "UI Layout Inspector"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "Captura la jerarquía real de vistas en pantalla (IDs, clases, bounds y tamaños en px) vía uiautomator.",
                                    "Captures live on-screen View hierarchy (IDs, classes, bounds, px sizes) via uiautomator."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            enabled = !capturing,
                            onClick = { capture(0) },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text(
                                if (capturing && countdown == 0) tr("Capturando…", "Capturing…") else tr("Capturar ahora", "Capture Now"),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        FilledTonalButton(
                            enabled = !capturing,
                            onClick = { capture(4) },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Filled.Timer, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (countdown > 0) "${tr("En", "In")} ${countdown}s…" else tr("Capturar en 4s", "Capture in 4s"),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    errorMsg?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = cs.error)
                    }
                }
            }
        }

        if (nodes.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text(tr("Buscar por resource-id, clase o texto…", "Search by resource-id, class, or text…")) },
                    leadingIcon = { Icon(Icons.Filled.Search, null) }
                )
            }
            items(filtered) { node ->
                StitchCardSurface(onClick = {
                    val summary = "${node.className} id=${node.resourceId} bounds=${node.bounds} (${node.widthPx}x${node.heightPx}px) text=\"${node.text}\""
                    copyText(context, "UI Node", summary)
                }) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = node.className,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill("${node.widthPx}×${node.heightPx}px", StatusTone.INFO)
                        }
                        if (node.resourceId.isNotBlank()) {
                            Text(
                                text = "id/${node.resourceId}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = cs.tertiary
                            )
                        }
                        if (node.text.isNotBlank() || node.contentDesc.isNotBlank()) {
                            Text(
                                text = node.text.ifBlank { node.contentDesc },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${node.bounds} · ${if (node.clickable) "clickable" else "view"} · ${node.packageName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 7. Global Search ModalBottomSheet (Tools + Installed Apps)
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchSheet(
    onOpenTool: (ToolRoute) -> Unit,
    onInspectApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val es = isSpanishUi()
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var query by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }

    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) {
            ApkExtractorManager.listInstalledApps(context).filter { !it.isSystemApp }
        }
    }

    val matchingTools = remember(query, es) {
        val q = query.trim().lowercase()
        ToolRoute.entries.filter { route ->
            q.isEmpty() ||
                route.titleEs.lowercase().contains(q) ||
                route.titleEn.lowercase().contains(q) ||
                route.subtitleEs.lowercase().contains(q) ||
                route.subtitleEn.lowercase().contains(q)
        }.take(if (q.isEmpty()) 12 else 30)
    }

    val matchingApps = remember(query, installedApps) {
        val q = query.trim().lowercase()
        if (q.length < 2) emptyList()
        else installedApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }.take(10)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = cs.surfaceContainerLow,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                width = 36.dp,
                height = 4.dp,
                color = cs.outlineVariant.copy(alpha = 0.75f)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(min = 380.dp, max = 640.dp)
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = tr("Búsqueda rápida en DroidForge", "Quick Search in DroidForge"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = null)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                placeholder = { Text(tr("Buscar herramientas, ajustes o apps…", "Search tools, tweaks, or apps…")) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = cs.primary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, null)
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (matchingTools.isNotEmpty()) {
                    item {
                        Text(
                            text = tr("Herramientas (${matchingTools.size})", "Tools (${matchingTools.size})"),
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(matchingTools, key = { it.name }) { route ->
                        StitchCardSurface(onClick = {
                            onDismiss()
                            onOpenTool(route)
                        }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ToolIconBadge(icon = route.icon, accent = route.category.accent, size = 38.dp, iconSize = 19.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = route.title(es),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = route.subtitle(es),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (matchingApps.isNotEmpty()) {
                    item {
                        Text(
                            text = tr("Apps instaladas (abrir en Inspector)", "Installed Apps (open in Inspector)"),
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.tertiary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(matchingApps, key = { it.packageName }) { app ->
                        StitchCardSurface(onClick = {
                            onDismiss()
                            onInspectApp(app.packageName)
                        }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AppIconView(packageName = app.packageName, size = 36.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
