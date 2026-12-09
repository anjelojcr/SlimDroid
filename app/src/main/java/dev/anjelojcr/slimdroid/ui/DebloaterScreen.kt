package dev.anjelojcr.slimdroid.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.DebloatFilterEngine
import dev.anjelojcr.slimdroid.core.DebloatManager
import dev.anjelojcr.slimdroid.core.DebloatProtection
import dev.anjelojcr.slimdroid.core.DebloatRemoteList
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.data.AdbCommandMode
import dev.anjelojcr.slimdroid.data.BackendStatus
import dev.anjelojcr.slimdroid.data.DebloatActionResult
import dev.anjelojcr.slimdroid.data.DebloatAppInfo
import dev.anjelojcr.slimdroid.data.DebloatConfirmation
import dev.anjelojcr.slimdroid.data.DebloatFilters
import dev.anjelojcr.slimdroid.data.DebloatGroup
import dev.anjelojcr.slimdroid.data.DebloatOutcome
import dev.anjelojcr.slimdroid.data.DebloatRisk
import dev.anjelojcr.slimdroid.data.DebloatState
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.shell.RootEngine
import dev.anjelojcr.slimdroid.shell.SetupHelper
import dev.anjelojcr.slimdroid.tools.DebloatPreset
import dev.anjelojcr.slimdroid.tools.DebloatPresetManager
import dev.anjelojcr.slimdroid.ui.components.AdbScriptDialog
import dev.anjelojcr.slimdroid.ui.components.SetupDialog
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebloaterScreen(
    shizukuSignal: Int,
    embedded: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var apps by remember { mutableStateOf<List<DebloatAppInfo>>(emptyList()) }
    var changedCount by remember { mutableIntStateOf(DebloatManager.changedPackageCount(context)) }
    var isLoading by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(DebloatFilters()) }
    var filtersExpanded by remember { mutableStateOf(false) }
    var androidUsers by remember { mutableStateOf(listOf(DebloatManager.AndroidUserInfo("0", "Principal"))) }
    var activeUserId by remember { mutableStateOf("0") }
    var selectedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }

    var detailApp by remember { mutableStateOf<DebloatAppInfo?>(null) }
    var pendingConfirm by remember { mutableStateOf<DebloatConfirmation?>(null) }
    var failedActions by remember { mutableStateOf<List<Pair<DebloatAppInfo, DebloatActionResult>>>(emptyList()) }
    var showRestoreAllConfirm by remember { mutableStateOf(false) }
    var showSetupDialog by remember { mutableStateOf(false) }
    var adbDialogTarget by remember { mutableStateOf<Pair<List<String>, AdbCommandMode>?>(null) }
    var pendingImportPreset by remember { mutableStateOf<DebloatPreset?>(null) }

    val exportPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = DebloatPresetManager.exportCurrentPresetJson(
                            context,
                            "SlimDroid-${android.os.Build.MODEL}"
                        )
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        true
                    }.getOrDefault(false)
                }
                Toast.makeText(
                    context,
                    if (ok) AppLocaleManager.tr(context, "Preset de Debloater exportado", "Debloater preset exported")
                    else AppLocaleManager.tr(context, "Error al exportar preset", "Export failed"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = withContext(Dispatchers.IO) {
                    runCatching {
                        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                        DebloatPresetManager.parsePreset(raw)
                    }.getOrNull()
                }
                if (parsed != null) {
                    pendingImportPreset = parsed
                } else {
                    Toast.makeText(
                        context,
                        AppLocaleManager.tr(context, "Archivo de preset inválido o vacío", "Invalid or empty preset file"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    var selectedBackend by remember { mutableStateOf(CommandExecutor.getBackend()) }
    var backendStatus by remember { mutableStateOf(CommandExecutor.resolveStatus(checkRoot = false)) }
    var rootAvailable by remember { mutableStateOf(RootEngine.cachedStatus()) }
    var isCheckingRoot by remember { mutableStateOf(false) }

    var listCount by remember { mutableIntStateOf(DebloatRemoteList.entryCount(context)) }
    var listUpdatedAt by remember { mutableLongStateOf(DebloatRemoteList.updatedAtMs(context)) }
    var isSyncingList by remember { mutableStateOf(false) }
    var listFailed by remember { mutableStateOf(false) }
    var listCardDismissed by remember { mutableStateOf(false) }

    val filteredApps by remember {
        derivedStateOf {
            DebloatFilterEngine.filterApps(apps, searchQuery, filters)
        }
    }

    val selectedAppObjects by remember {
        derivedStateOf {
            if (selectedPackages.isEmpty()) emptyList()
            else apps.filter { it.packageName in selectedPackages && it.state != DebloatState.REMOVED && !it.isProtected }
        }
    }

    val hasPrivilege = backendStatus != BackendStatus.ADB_ONLY

    suspend fun reloadAll(probeRoot: Boolean = false, forceRefresh: Boolean = false, targetUserId: String = activeUserId) {
        isLoading = true
        val status = withContext(Dispatchers.IO) {
            if (probeRoot) {
                rootAvailable = RootEngine.isAvailable(forceRecheck = false)
            }
            CommandExecutor.resolveStatus(checkRoot = probeRoot)
        }
        backendStatus = status
        val users = withContext(Dispatchers.IO) { DebloatManager.listUsers() }
        androidUsers = users
        val effectiveUser = if (users.any { it.id == targetUserId }) targetUserId else "0"
        activeUserId = effectiveUser
        val loaded = withContext(Dispatchers.IO) { DebloatManager.loadApps(context, userId = effectiveUser, forceRefresh = forceRefresh) }
        val changed = withContext(Dispatchers.IO) { DebloatManager.changedPackageCount(context) }
        apps = loaded
        changedCount = changed
        val validSelectable = loaded.filter { it.state != DebloatState.REMOVED && !it.isProtected }
            .map { it.packageName }
            .toSet()
        selectedPackages = selectedPackages.intersect(validSelectable)
        detailApp?.let { current ->
            detailApp = loaded.find { it.packageName == current.packageName }
        }
        isLoading = false
    }

    fun syncRemoteList(showToast: Boolean) {
        if (isSyncingList) return
        scope.launch {
            isSyncingList = true
            listFailed = false
            val result = withContext(Dispatchers.IO) { DebloatRemoteList.download(context) }
            listFailed = result == DebloatRemoteList.DownloadResult.FAILED
            if (!listFailed) {
                listCount = DebloatRemoteList.entryCount(context)
                listUpdatedAt = DebloatRemoteList.updatedAtMs(context)
            }
            isSyncingList = false
            if (result == DebloatRemoteList.DownloadResult.UPDATED) {
                reloadAll(probeRoot = false)
            }
            if (showToast) {
                val msg = when (result) {
                    DebloatRemoteList.DownloadResult.UPDATED ->
                        context.getString(R.string.toast_list_updated, listCount)
                    DebloatRemoteList.DownloadResult.UNCHANGED ->
                        context.getString(R.string.toast_list_unchanged)
                    DebloatRemoteList.DownloadResult.FAILED ->
                        context.getString(R.string.toast_list_failed)
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun runBatchAction(
        targets: List<DebloatAppInfo>,
        disableOnly: Boolean,
        forceRemove: Boolean = false,
        backupApkFirst: Boolean = false
    ) {
        if (targets.isEmpty() || isBusy) return
        if (!hasPrivilege) {
            Toast.makeText(context, R.string.toast_requires_privilege, Toast.LENGTH_LONG).show()
            adbDialogTarget = targets.map { it.packageName } to
                if (disableOnly) AdbCommandMode.DISABLE else AdbCommandMode.REMOVE
            return
        }
        scope.launch {
            isBusy = true
            val outcomes = withContext(Dispatchers.IO) {
                applyActionDetailed(context, targets, disableOnly, forceRemove, activeUserId, backupApkFirst)
            }
            selectedPackages = emptySet()
            detailApp = null
            reloadAll(probeRoot = false, forceRefresh = true)
            isBusy = false

            val succeeded = outcomes.count { it.second.isSuccess }
            val neutralized = outcomes.count { it.second.outcome == DebloatOutcome.FORCE_DISABLED_HIDDEN }
            val failures = outcomes.filter { !it.second.isSuccess }

            if (failures.isNotEmpty()) {
                failedActions = failures
            }

            val toastMsg = when {
                forceRemove && neutralized > 0 && succeeded == targets.size ->
                    AppLocaleManager.tr(
                        context,
                        "ROM bloqueó uninstall: $neutralized app(s) neutralizada(s) a la fuerza (desactivada + ocultada)",
                        "ROM blocked uninstall: $neutralized app(s) force-neutralized (disabled + hidden)"
                    )
                forceRemove && succeeded > 0 ->
                    AppLocaleManager.tr(
                        context,
                        "Eliminación forzada aplicada a $succeeded de ${targets.size} paquete(s)",
                        "Force removal applied to $succeeded of ${targets.size} package(s)"
                    )
                else ->
                    context.getString(R.string.toast_action_done, succeeded, targets.size)
            }
            Toast.makeText(context, toastMsg, Toast.LENGTH_LONG).show()
        }
    }

    fun restoreSingle(app: DebloatAppInfo) {
        if (isBusy) return
        if (!hasPrivilege) {
            Toast.makeText(context, R.string.toast_requires_privilege, Toast.LENGTH_LONG).show()
            adbDialogTarget = listOf(app.packageName) to AdbCommandMode.RESTORE
            return
        }
        scope.launch {
            isBusy = true
            val ok = withContext(Dispatchers.IO) { DebloatManager.restore(context, app, activeUserId) }
            detailApp = null
            reloadAll(probeRoot = false, forceRefresh = true)
            isBusy = false
            val msg = if (ok) {
                context.getString(R.string.toast_restored_single, app.label)
            } else {
                context.getString(R.string.toast_restore_failed, app.label)
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun restoreAllModified() {
        if (isBusy) return
        if (!hasPrivilege) {
            Toast.makeText(context, R.string.toast_requires_privilege, Toast.LENGTH_LONG).show()
            val changedPkgs = apps.filter { it.isChangedByApp }.map { it.packageName }
            if (changedPkgs.isNotEmpty()) {
                adbDialogTarget = changedPkgs to AdbCommandMode.RESTORE
            }
            return
        }
        scope.launch {
            isBusy = true
            val restored = withContext(Dispatchers.IO) { DebloatManager.restoreAll(context) }
            reloadAll(probeRoot = false)
            isBusy = false
            Toast.makeText(
                context,
                context.getString(R.string.toast_restored_all, restored),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun exportApk(app: DebloatAppInfo) {
        if (isBusy) return
        scope.launch {
            isBusy = true
            val destination = withContext(Dispatchers.IO) { DebloatManager.exportApk(app) }
            isBusy = false
            val msg = if (destination != null) {
                context.getString(R.string.toast_exported_apk, destination)
            } else {
                context.getString(R.string.toast_export_failed, app.label)
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    // Initial load + react to Shizuku lifecycle changes
    LaunchedEffect(shizukuSignal) {
        reloadAll(probeRoot = true)
    }

    // Auto-sync UAD-ng catalog once on screen entry
    LaunchedEffect(Unit) {
        syncRemoteList(showToast = false)
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val selectableVisiblePackages = remember(filteredApps) {
        filteredApps.filter { it.state != DebloatState.REMOVED && !it.isProtected }
            .map { it.packageName }
            .toSet()
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        if (!embedded) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            label = backendStatusLabel(backendStatus),
                            tone = backendStatusTone(backendStatus),
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clickable { showSetupDialog = true }
                        )
                    }
                },
                actions = {
                    IconButton(
                        enabled = !isLoading && !isBusy,
                        onClick = { scope.launch { reloadAll(probeRoot = true) } }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh)
                        )
                    }
                    IconButton(onClick = { showSetupDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = stringResource(R.string.action_setup)
                        )
                    }
                }
            )
        }

        if (isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = if (selectedAppObjects.isNotEmpty()) 12.dp else 16.dp + navBarBottom
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!hasPrivilege) {
                item(key = "setup_banner") {
                    PrivilegeBannerCard(onConfigure = { showSetupDialog = true })
                }
            }

            if (changedCount > 0) {
                item(key = "summary_card") {
                    DebloatSummaryCard(
                        changedCount = changedCount,
                        enabled = !isBusy,
                        onRestoreAll = { showRestoreAllConfirm = true }
                    )
                }
            }

            if (!listCardDismissed || listCount == 0 || listFailed) {
                item(key = "uad_list_card") {
                    DebloatListCard(
                        entryCount = listCount,
                        updatedAtMs = listUpdatedAt,
                        isSyncing = isSyncingList,
                        failed = listFailed,
                        onSync = { syncRemoteList(showToast = true) },
                        onClear = {
                            DebloatRemoteList.clear(context)
                            listCount = 0
                            listUpdatedAt = 0L
                            listFailed = false
                            listCardDismissed = false
                            Toast.makeText(context, R.string.toast_list_cleared, Toast.LENGTH_SHORT).show()
                            scope.launch { reloadAll(probeRoot = false) }
                        },
                        onDismiss = { listCardDismissed = true }
                    )
                }
            }

            item(key = "preset_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = !isBusy && changedCount > 0,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                        onClick = { exportPresetLauncher.launch("SlimDroid-debloat-preset.json") }
                    ) {
                        Text(tr("Exportar preset", "Export Preset"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                        onClick = { importPresetLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                    ) {
                        Text(tr("Importar preset", "Import Preset"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            item(key = "search_field") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_clear)
                                )
                            }
                        }
                    }
                )
            }

            item(key = "filter_rows") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (androidUsers.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Usuario:", "User:"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            androidUsers.forEach { u ->
                                FilterChip(
                                    selected = activeUserId == u.id,
                                    onClick = {
                                        if (activeUserId != u.id && !isBusy) {
                                            selectedPackages = emptySet()
                                            scope.launch { reloadAll(probeRoot = false, forceRefresh = false, targetUserId = u.id) }
                                        }
                                    },
                                    label = { Text("${u.name} (${u.id})", maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FilterChip(
                            selected = filtersExpanded || !filters.isDefault,
                            onClick = { filtersExpanded = !filtersExpanded },
                            label = {
                                Text(
                                    text = if (filtersExpanded) {
                                        tr("Ocultar filtros", "Hide filters")
                                    } else if (!filters.isDefault) {
                                        tr("Filtros activos", "Active filters")
                                    } else {
                                        tr("Filtros", "Filters")
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                        Text(
                            text = stringResource(R.string.apps_count_format, filteredApps.size, apps.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectableVisiblePackages.isNotEmpty()) {
                                val allVisibleSelected = selectableVisiblePackages.all { it in selectedPackages }
                                TextButton(
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    onClick = {
                                        selectedPackages = if (allVisibleSelected) {
                                            selectedPackages - selectableVisiblePackages
                                        } else {
                                            selectedPackages + selectableVisiblePackages
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (allVisibleSelected) {
                                            stringResource(R.string.action_clear)
                                        } else {
                                            stringResource(R.string.action_select_visible)
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            IconButton(
                                enabled = !isLoading && !isBusy,
                                onClick = { scope.launch { reloadAll(probeRoot = true, forceRefresh = true) } },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.action_refresh),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (filtersExpanded) {
                        DebloatFilterRows(
                            filters = filters,
                            onFiltersChange = { filters = it }
                        )
                    }
                }
            }

            if (isLoading && apps.isEmpty()) {
                item(key = "loading_indicator") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = stringResource(R.string.loading_apps),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item(key = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (apps.isEmpty()) {
                                stringResource(R.string.empty_no_apps)
                            } else {
                                stringResource(R.string.empty_no_matches)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(
                    items = filteredApps,
                    key = { it.packageName }
                ) { app ->
                    val isSelected = app.packageName in selectedPackages
                    DebloatRow(
                        app = app,
                        selected = isSelected,
                        onSelectedChange = { checked ->
                            selectedPackages = if (checked) {
                                selectedPackages + app.packageName
                            } else {
                                selectedPackages - app.packageName
                            }
                        },
                        onRestoreClick = { restoreSingle(app) },
                        onClick = { detailApp = app }
                    )
                }
            }
        }

        if (selectedAppObjects.isNotEmpty()) {
            val activeSelected = selectedAppObjects.filter { it.state == DebloatState.ACTIVE }
            DebloatSelectionBar(
                count = selectedAppObjects.size,
                canDisable = activeSelected.isNotEmpty(),
                enabled = !isBusy,
                onClear = { selectedPackages = emptySet() },
                onAdb = {
                    adbDialogTarget = selectedAppObjects.map { it.packageName } to AdbCommandMode.REMOVE
                },
                onDisable = {
                    if (activeSelected.isNotEmpty()) {
                        pendingConfirm = DebloatConfirmation(
                            apps = activeSelected,
                            disableOnly = true
                        )
                    }
                },
                onRemove = {
                    pendingConfirm = DebloatConfirmation(
                        apps = selectedAppObjects,
                        disableOnly = false
                    )
                }
            )
        }
    }

    // Detail dialog
    detailApp?.let { app ->
        DebloatDetailDialog(
            app = app,
            isHardCritical = DebloatProtection.isHardCritical(app.packageName, context.packageName),
            onDismiss = { detailApp = null },
            onDisable = {
                detailApp = null
                pendingConfirm = DebloatConfirmation(apps = listOf(app), disableOnly = true)
            },
            onRemove = {
                detailApp = null
                pendingConfirm = DebloatConfirmation(apps = listOf(app), disableOnly = false)
            },
            onForceRemove = {
                detailApp = null
                pendingConfirm = DebloatConfirmation(apps = listOf(app), disableOnly = false, forceRemove = true)
            },
            onRestore = { restoreSingle(app) },
            onExportApk = { exportApk(app) },
            onCopyAdb = {
                val mode = if (app.state != DebloatState.REMOVED) {
                    AdbCommandMode.REMOVE
                } else {
                    AdbCommandMode.RESTORE
                }
                adbDialogTarget = listOf(app.packageName) to mode
            }
        )
    }

    // Confirm Disable / Remove / Force Remove dialog
    pendingConfirm?.let { confirmation ->
        DebloatConfirmDialog(
            confirmation = confirmation,
            onDismiss = { pendingConfirm = null },
            onConfirm = { backupApkFirst ->
                val toApply = confirmation
                pendingConfirm = null
                runBatchAction(toApply.apps, toApply.disableOnly, toApply.forceRemove, backupApkFirst)
            }
        )
    }

    // Failure Recovery Dialog (shows real Android error + Force Remove escalation)
    if (failedActions.isNotEmpty()) {
        val currentFailures = failedActions
        val forceableApps = currentFailures
            .map { it.first }
            .filter { !DebloatProtection.isHardCritical(it.packageName, context.packageName) }

        AlertDialog(
            onDismissRequest = { failedActions = emptyList() },
            shape = RoundedCornerShape(28.dp),
            icon = {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = tr("No se pudo eliminar normalmente", "Normal removal failed"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr(
                            "Android o la ROM del fabricante bloqueó la desinstalación estándar. Aquí tienes el error exacto:",
                            "Android or the OEM ROM blocked standard uninstall. Exact error reported:"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0A101B),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            currentFailures.forEach { (app, res) ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "• ${app.label} (${app.packageName})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFF8FAFC),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = res.detail.ifBlank { res.outcome.name },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFFFCA5A5)
                                    )
                                }
                            }
                        }
                    }
                    if (forceableApps.isNotEmpty()) {
                        Text(
                            text = tr(
                                "Puedes usar \"Eliminar a la fuerza (bajo tu riesgo)\": limpia datos, quita actualizaciones del sistema, reintenta desinstalar y si la ROM lo impide, desactiva + oculta + suspende la app.",
                                "You can try \"Force Remove (At your own risk)\": clears data, strips system updates, retries aggressive uninstall, and if the ROM still blocks it, disables + hides + suspends the app."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                if (forceableApps.isNotEmpty()) {
                    Button(
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        onClick = {
                            failedActions = emptyList()
                            pendingConfirm = DebloatConfirmation(
                                apps = forceableApps,
                                disableOnly = false,
                                forceRemove = true
                            )
                        }
                    ) {
                        Text(tr("Eliminar a la fuerza", "Force Remove"), maxLines = 1, softWrap = false)
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            val pkgs = currentFailures.map { it.first.packageName }
                            failedActions = emptyList()
                            adbDialogTarget = pkgs to AdbCommandMode.REMOVE
                        }
                    ) {
                        Text("ADB")
                    }
                    TextButton(onClick = { failedActions = emptyList() }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            }
        )
    }

    // Confirm Restore All dialog
    if (showRestoreAllConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreAllConfirm = false },
            title = { Text(stringResource(R.string.confirm_restore_all_title)) },
            text = {
                Text(stringResource(R.string.confirm_restore_all_message, changedCount))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreAllConfirm = false
                        restoreAllModified()
                    }
                ) {
                    Text(stringResource(R.string.action_restore_all))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreAllConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Privileged Access & Setup dialog
    if (showSetupDialog) {
        SetupDialog(
            selectedBackend = selectedBackend,
            shizukuStage = SetupHelper.shizukuStage(context),
            rootAvailable = rootAvailable,
            isCheckingRoot = isCheckingRoot,
            onSelectBackend = { backend ->
                selectedBackend = backend
                CommandExecutor.setBackend(context, backend)
                scope.launch { reloadAll(probeRoot = true) }
            },
            onTestRoot = {
                scope.launch {
                    isCheckingRoot = true
                    val granted = withContext(Dispatchers.IO) {
                        RootEngine.isAvailable(forceRecheck = true)
                    }
                    rootAvailable = granted
                    isCheckingRoot = false
                    Toast.makeText(
                        context,
                        if (granted) R.string.toast_root_granted else R.string.toast_root_denied,
                        Toast.LENGTH_SHORT
                    ).show()
                    reloadAll(probeRoot = false)
                }
            },
            onDismiss = { showSetupDialog = false }
        )
    }

    // ADB Command Generator dialog
    adbDialogTarget?.let { (pkgs, initialMode) ->
        AdbScriptDialog(
            packageNames = pkgs,
            initialMode = initialMode,
            onCopy = { script ->
                copyToClipboard(context, script)
                Toast.makeText(context, R.string.toast_copied_clipboard, Toast.LENGTH_SHORT).show()
            },
            onDismiss = { adbDialogTarget = null }
        )
    }

    // Confirm Import & Apply Debloat Preset dialog
    pendingImportPreset?.let { preset ->
        AlertDialog(
            onDismissRequest = { pendingImportPreset = null },
            title = { Text(tr("Aplicar preset: ${preset.name}", "Apply Preset: ${preset.name}")) },
            text = {
                Text(
                    tr(
                        "Este preset eliminará ${preset.removePackages.size} paquete(s) y desactivará ${preset.disablePackages.size} paquete(s). Los paquetes críticos protegidos del sistema se omitirán automáticamente.",
                        "This preset will remove ${preset.removePackages.size} package(s) and disable ${preset.disablePackages.size} package(s). Protected system packages are skipped automatically."
                    )
                )
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        val target = preset
                        pendingImportPreset = null
                        if (!hasPrivilege) {
                            Toast.makeText(context, R.string.toast_requires_privilege, Toast.LENGTH_LONG).show()
                            adbDialogTarget = (target.removePackages + target.disablePackages) to AdbCommandMode.REMOVE
                        } else {
                            scope.launch {
                                isBusy = true
                                val summary = withContext(Dispatchers.IO) {
                                    DebloatPresetManager.applyPreset(context, target)
                                }
                                reloadAll(probeRoot = false)
                                isBusy = false
                                Toast.makeText(
                                    context,
                                    AppLocaleManager.tr(
                                        context,
                                        "Preset aplicado: ${summary.appliedCount}/${summary.totalRequested} (protegidos omitidos: ${summary.skippedProtected})",
                                        "Preset applied: ${summary.appliedCount}/${summary.totalRequested} (protected skipped: ${summary.skippedProtected})"
                                    ),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                ) { Text(tr("Aplicar preset", "Apply Preset")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportPreset = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PrivilegeBannerCard(
    onConfigure: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = stringResource(R.string.setup_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = stringResource(R.string.setup_banner_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Button(onClick = onConfigure) {
                Text(stringResource(R.string.setup_banner_button))
            }
        }
    }
}

@Composable
private fun DebloatSummaryCard(
    changedCount: Int,
    enabled: Boolean,
    onRestoreAll: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.summary_changed_title, changedCount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.summary_changed_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                enabled = enabled,
                onClick = onRestoreAll,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_restore_all),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DebloatListCard(
    entryCount: Int,
    updatedAtMs: Long,
    isSyncing: Boolean,
    failed: Boolean,
    onSync: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val relativeUpdated = remember(updatedAtMs) {
        if (updatedAtMs > 0L) {
            DateUtils.getRelativeTimeSpanString(
                updatedAtMs,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
            ).toString()
        } else {
            ""
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.list_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (entryCount > 0 && !isSyncing) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_close),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = when {
                    isSyncing -> stringResource(R.string.list_card_syncing)
                    entryCount > 0 -> stringResource(R.string.list_card_ready, entryCount, relativeUpdated)
                    failed -> stringResource(R.string.list_card_failed)
                    else -> stringResource(R.string.list_card_missing)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (failed && entryCount == 0) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Text(
                text = stringResource(R.string.list_card_credit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !isSyncing,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = onSync
                ) {
                    Text(stringResource(R.string.action_update_list), maxLines = 1, softWrap = false)
                }
                if (entryCount > 0) {
                    TextButton(
                        enabled = !isSyncing,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = onClear
                    ) {
                        Text(stringResource(R.string.action_clear_list), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DebloatFilterRows(
    filters: DebloatFilters,
    onFiltersChange: (DebloatFilters) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        DebloatMenuChip(
            title = stringResource(R.string.filter_risk),
            options = DebloatRisk.entries,
            selected = filters.risk,
            labelRes = ::riskLabelRes,
            onSelect = { onFiltersChange(filters.copy(risk = it)) }
        )

        DebloatMenuChip(
            title = stringResource(R.string.filter_state),
            options = DebloatState.entries,
            selected = filters.state,
            labelRes = ::stateLabelRes,
            onSelect = { onFiltersChange(filters.copy(state = it)) }
        )

        DebloatMenuChip(
            title = stringResource(R.string.filter_group),
            options = DebloatGroup.entries,
            selected = filters.group,
            labelRes = ::groupLabelRes,
            onSelect = { onFiltersChange(filters.copy(group = it)) }
        )

        FilterChip(
            selected = filters.showSystem,
            onClick = { onFiltersChange(filters.copy(showSystem = !filters.showSystem)) },
            label = { Text(stringResource(R.string.filter_system_apps), maxLines = 1, softWrap = false) }
        )

        FilterChip(
            selected = filters.hideProtected,
            onClick = { onFiltersChange(filters.copy(hideProtected = !filters.hideProtected)) },
            label = { Text(stringResource(R.string.filter_hide_protected), maxLines = 1, softWrap = false) }
        )

        FilterChip(
            selected = filters.changedOnly,
            onClick = { onFiltersChange(filters.copy(changedOnly = !filters.changedOnly)) },
            label = { Text(stringResource(R.string.filter_changed_only), maxLines = 1, softWrap = false) }
        )

        if (!filters.isDefault) {
            TextButton(onClick = { onFiltersChange(DebloatFilters()) }) {
                Text(stringResource(R.string.action_reset_filters))
            }
        }
    }
}

@Composable
private fun <T> DebloatMenuChip(
    title: String,
    options: List<T>,
    selected: T?,
    labelRes: (T) -> Int,
    onSelect: (T?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val chipText = if (selected != null) {
        "$title: ${stringResource(labelRes(selected))}"
    } else {
        title
    }

    Box {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = { Text(chipText, maxLines = 1, softWrap = false) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.filter_all),
                        fontWeight = if (selected == null) FontWeight.Bold else FontWeight.Normal
                    )
                },
                onClick = {
                    expanded = false
                    onSelect(null)
                }
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(labelRes(option)),
                            fontWeight = if (selected == option) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun DebloatSelectionBar(
    count: Int,
    canDisable: Boolean,
    enabled: Boolean,
    onClear: () -> Unit,
    onAdb: () -> Unit,
    onDisable: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.selection_count, count),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(enabled = enabled, onClick = onClear) {
                    Text(stringResource(R.string.action_clear))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    enabled = enabled,
                    onClick = onAdb,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ADB", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    enabled = enabled && canDisable,
                    onClick = onDisable,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.action_disable),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    enabled = enabled,
                    onClick = onRemove,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_remove),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DebloatRow(
    app: DebloatAppInfo,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    onRestoreClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DebloatAppIcon(
                app = app,
                modifier = Modifier.size(40.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (app.risk != null || app.state != DebloatState.ACTIVE || app.isChangedByApp) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        app.risk?.let { risk ->
                            StatusPill(
                                label = stringResource(riskLabelRes(risk)),
                                tone = riskTone(risk)
                            )
                        }
                        if (app.state != DebloatState.ACTIVE) {
                            StatusPill(
                                label = stringResource(stateLabelRes(app.state)),
                                tone = stateTone(app.state)
                            )
                        }
                        if (app.isChangedByApp) {
                            StatusPill(
                                label = stringResource(R.string.badge_modified),
                                tone = StatusTone.INFO
                            )
                        }
                    }
                }
            }

            when {
                app.state == DebloatState.REMOVED -> {
                    IconButton(onClick = onRestoreClick) {
                        Icon(
                            imageVector = Icons.Filled.Restore,
                            contentDescription = stringResource(R.string.action_restore),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                app.state == DebloatState.DISABLED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onRestoreClick) {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = stringResource(R.string.action_restore),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (!app.isProtected) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = onSelectedChange
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.badge_protected),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }
                app.isProtected -> {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = stringResource(R.string.badge_protected),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(20.dp)
                    )
                }
                else -> {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = onSelectedChange
                    )
                }
            }
        }
    }
}

@Composable
private fun DebloatAppIcon(
    app: DebloatAppInfo,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initialBitmap = remember(app.packageName) {
        DebloatManager.cachedIcon(app.packageName)?.let { drawable ->
            runCatching { drawable.toBitmap(96, 96).asImageBitmap() }.getOrNull()
        }
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = initialBitmap, key1 = app.packageName, key2 = app.apkPath) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                DebloatManager.loadIcon(context, app)?.let { drawable ->
                    runCatching { drawable.toBitmap(96, 96).asImageBitmap() }.getOrNull()
                }
            }
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = app.label,
            modifier = modifier.clip(RoundedCornerShape(10.dp))
        )
    } else {
        Icon(
            imageVector = Icons.Filled.Android,
            contentDescription = app.label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DebloatDetailDialog(
    app: DebloatAppInfo,
    isHardCritical: Boolean,
    onDismiss: () -> Unit,
    onDisable: () -> Unit,
    onRemove: () -> Unit,
    onForceRemove: () -> Unit,
    onRestore: () -> Unit,
    onExportApk: () -> Unit,
    onCopyAdb: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DebloatAppIcon(app = app, modifier = Modifier.size(36.dp))
                Column {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    app.risk?.let { risk ->
                        StatusPill(stringResource(riskLabelRes(risk)), riskTone(risk))
                    }
                    app.group?.let { group ->
                        StatusPill(stringResource(groupLabelRes(group)), StatusTone.INFO)
                    }
                    StatusPill(stringResource(stateLabelRes(app.state)), stateTone(app.state))
                    if (app.isProtected) {
                        StatusPill(stringResource(R.string.badge_protected), StatusTone.DANGER)
                    }
                }

                app.risk?.let { risk ->
                    Text(
                        text = stringResource(riskDescriptionRes(risk)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                app.group?.let { group ->
                    Text(
                        text = stringResource(groupDescriptionRes(group)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()

                Text(
                    text = app.description ?: stringResource(R.string.detail_no_description),
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = if (app.isRestorable) {
                        stringResource(R.string.detail_type_system)
                    } else {
                        stringResource(R.string.detail_type_user)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                if (app.isChangedByApp) {
                    Text(
                        text = stringResource(R.string.detail_changed_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                if (app.isProtected) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = stringResource(R.string.detail_protected_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                app.apkPath?.let { path ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.detail_path_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = path,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (app.apkPath != null) {
                        OutlinedButton(onClick = onExportApk) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_export_apk))
                        }
                    }
                    OutlinedButton(onClick = onCopyAdb) {
                        Icon(
                            imageVector = Icons.Filled.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_copy_adb))
                    }
                }

                if (app.state != DebloatState.REMOVED && !isHardCritical) {
                    Surface(
                        onClick = onForceRemove,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Eliminar a la fuerza (bajo tu riesgo)", "Force Remove (At your own risk)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = tr(
                                        "Limpia datos, quita parches del sistema, fuerza desinstalación u oculta/suspende si la ROM la bloquea",
                                        "Clears data, strips system updates, forces uninstall or hides/suspends if ROM blocks it"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (app.state == DebloatState.DISABLED) {
                    OutlinedButton(
                        onClick = onRestore,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(stringResource(R.string.action_restore), maxLines = 1, softWrap = false)
                    }
                    if (!app.isProtected) {
                        Button(
                            onClick = onRemove,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text(stringResource(R.string.action_remove), maxLines = 1, softWrap = false)
                        }
                    }
                } else if (app.state == DebloatState.ACTIVE) {
                    if (!app.isProtected) {
                        OutlinedButton(
                            onClick = onDisable,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(stringResource(R.string.action_disable), maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = onRemove,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text(stringResource(R.string.action_remove), maxLines = 1, softWrap = false)
                        }
                    }
                } else {
                    Button(
                        onClick = onRestore,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(stringResource(R.string.action_restore), maxLines = 1, softWrap = false)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), maxLines = 1, softWrap = false)
            }
        }
    )
}

@Composable
private fun DebloatConfirmDialog(
    confirmation: DebloatConfirmation,
    onDismiss: () -> Unit,
    onConfirm: (backupApkFirst: Boolean) -> Unit
) {
    val apps = confirmation.apps
    val single = apps.singleOrNull()
    val isForce = confirmation.forceRemove
    val hasUnsafe = apps.any { it.risk == DebloatRisk.UNSAFE || it.isProtected }
    val hasUnrestorable = !confirmation.disableOnly && apps.any { !it.isRestorable }
    var riskAccepted by remember(confirmation) { mutableStateOf(!isForce) }
    var backupApkFirst by remember(confirmation) { mutableStateOf(isForce) }

    val title = when {
        isForce && single != null ->
            tr("¿Eliminar a la fuerza ${single.label}?", "Force remove ${single.label}?")
        isForce ->
            tr("¿Eliminar a la fuerza ${apps.size} apps?", "Force remove ${apps.size} apps?")
        confirmation.disableOnly && single != null ->
            stringResource(R.string.confirm_disable_title_single, single.label)
        confirmation.disableOnly ->
            stringResource(R.string.confirm_disable_title_multi, apps.size)
        single != null ->
            stringResource(R.string.confirm_remove_title_single, single.label)
        else ->
            stringResource(R.string.confirm_remove_title_multi, apps.size)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            if (isForce || hasUnsafe || hasUnrestorable) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            }
        },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isForce) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                "MODO AGRESIVO — BAJO TU PROPIO RIESGO: Se detendrá la app, se borrarán sus datos/actualizaciones del sistema y se forzará su eliminación (o desactivación + ocultado + suspensión si la ROM bloquea pm uninstall). Eliminar componentes críticos puede provocar fallos o reinicios.",
                                "AGGRESSIVE MODE — AT YOUR OWN RISK: Force-stops the app, clears data & system updates, attempts escalated uninstall, and falls back to disable + hide + suspend if the ROM blocks pm uninstall. Removing critical components may cause crashes or bootloops."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Text(
                        text = if (confirmation.disableOnly) {
                            stringResource(R.string.confirm_disable_message)
                        } else {
                            stringResource(R.string.confirm_remove_message)
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (hasUnsafe) {
                    Text(
                        text = stringResource(R.string.confirm_unsafe_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (hasUnrestorable) {
                    Text(
                        text = stringResource(R.string.confirm_unrestorable_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = apps.joinToString("\n") { "• ${it.label} (${it.packageName})" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isForce) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { backupApkFirst = !backupApkFirst }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = backupApkFirst,
                            onCheckedChange = { backupApkFirst = it }
                        )
                        Text(
                            text = tr(
                                "Respaldar APK automáticamente en Descargas antes de forzar",
                                "Auto-backup APK to Downloads before forcing removal"
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { riskAccepted = !riskAccepted }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = riskAccepted,
                            onCheckedChange = { riskAccepted = it }
                        )
                        Text(
                            text = tr(
                                "Entiendo los riesgos y continúo bajo mi propia responsabilidad",
                                "I understand the risks and proceed at my own risk"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = riskAccepted,
                onClick = { onConfirm(backupApkFirst) },
                shape = RoundedCornerShape(999.dp),
                colors = if (confirmation.disableOnly) {
                    ButtonDefaults.buttonColors()
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                }
            ) {
                Text(
                    when {
                        isForce -> tr("Forzar eliminación", "Force Remove")
                        confirmation.disableOnly -> stringResource(R.string.action_disable)
                        else -> stringResource(R.string.action_remove)
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun applyActionDetailed(
    context: Context,
    targets: List<DebloatAppInfo>,
    disableOnly: Boolean,
    forceRemove: Boolean,
    userId: String = "0",
    backupApkFirst: Boolean = false
): List<Pair<DebloatAppInfo, DebloatActionResult>> {
    return targets.map { app ->
        val result = when {
            forceRemove -> DebloatManager.forceRemoveDetailed(context, app, userId = userId, backupApkFirst = backupApkFirst)
            disableOnly -> DebloatManager.disableDetailed(context, app, userId = userId)
            else -> DebloatManager.removeDetailed(context, app, userId = userId)
        }
        app to result
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText("DroidForge ADB", text))
}

@Composable
private fun backendStatusLabel(status: BackendStatus): String {
    return when (status) {
        BackendStatus.SHIZUKU_ADB -> stringResource(R.string.backend_status_shizuku_adb)
        BackendStatus.SHIZUKU_ROOT -> stringResource(R.string.backend_status_shizuku_root)
        BackendStatus.DIRECT_ROOT -> stringResource(R.string.backend_status_direct_root)
        BackendStatus.ADB_ONLY -> stringResource(R.string.backend_status_adb_only)
    }
}

private fun backendStatusTone(status: BackendStatus): StatusTone {
    return when (status) {
        BackendStatus.SHIZUKU_ADB -> StatusTone.ACTIVE
        BackendStatus.SHIZUKU_ROOT -> StatusTone.ACTIVE
        BackendStatus.DIRECT_ROOT -> StatusTone.ACTIVE
        BackendStatus.ADB_ONLY -> StatusTone.WARNING
    }
}

private fun riskLabelRes(risk: DebloatRisk): Int {
    return when (risk) {
        DebloatRisk.RECOMMENDED -> R.string.risk_recommended
        DebloatRisk.ADVANCED -> R.string.risk_advanced
        DebloatRisk.EXPERT -> R.string.risk_expert
        DebloatRisk.UNSAFE -> R.string.risk_unsafe
    }
}

private fun riskDescriptionRes(risk: DebloatRisk): Int {
    return when (risk) {
        DebloatRisk.RECOMMENDED -> R.string.risk_desc_recommended
        DebloatRisk.ADVANCED -> R.string.risk_desc_advanced
        DebloatRisk.EXPERT -> R.string.risk_desc_expert
        DebloatRisk.UNSAFE -> R.string.risk_desc_unsafe
    }
}

private fun riskTone(risk: DebloatRisk): StatusTone {
    return when (risk) {
        DebloatRisk.RECOMMENDED -> StatusTone.ACTIVE
        DebloatRisk.ADVANCED -> StatusTone.INFO
        DebloatRisk.EXPERT -> StatusTone.WARNING
        DebloatRisk.UNSAFE -> StatusTone.DANGER
    }
}

private fun stateLabelRes(state: DebloatState): Int {
    return when (state) {
        DebloatState.ACTIVE -> R.string.state_active
        DebloatState.DISABLED -> R.string.state_disabled
        DebloatState.REMOVED -> R.string.state_removed
    }
}

private fun stateTone(state: DebloatState): StatusTone {
    return when (state) {
        DebloatState.ACTIVE -> StatusTone.ACTIVE
        DebloatState.DISABLED -> StatusTone.WARNING
        DebloatState.REMOVED -> StatusTone.DANGER
    }
}

private fun groupLabelRes(group: DebloatGroup): Int {
    return when (group) {
        DebloatGroup.GOOGLE -> R.string.group_google
        DebloatGroup.OEM -> R.string.group_oem
        DebloatGroup.CARRIER -> R.string.group_carrier
        DebloatGroup.PARTNER -> R.string.group_partner
        DebloatGroup.SYSTEM -> R.string.group_system
    }
}

private fun groupDescriptionRes(group: DebloatGroup): Int {
    return when (group) {
        DebloatGroup.GOOGLE -> R.string.group_desc_google
        DebloatGroup.OEM -> R.string.group_desc_oem
        DebloatGroup.CARRIER -> R.string.group_desc_carrier
        DebloatGroup.PARTNER -> R.string.group_desc_partner
        DebloatGroup.SYSTEM -> R.string.group_desc_system
    }
}
