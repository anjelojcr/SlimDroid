package dev.anjelojcr.slimdroid.ui.screens

import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.BuildConfig
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLanguage
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.AppUpdater
import dev.anjelojcr.slimdroid.core.ReleaseInfo
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.core.UpdateCheckResult
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.data.BackendStatus
import dev.anjelojcr.slimdroid.tools.AppLockMode
import dev.anjelojcr.slimdroid.tools.BackupManager
import dev.anjelojcr.slimdroid.tools.BootAutoStartPrefs
import dev.anjelojcr.slimdroid.tools.HomeCustomizationManager
import dev.anjelojcr.slimdroid.tools.ProfileManager
import dev.anjelojcr.slimdroid.tools.SecurityLockManager
import dev.anjelojcr.slimdroid.tools.SystemResetManager
import dev.anjelojcr.slimdroid.tools.ThemePalette
import dev.anjelojcr.slimdroid.tools.ZeroBackgroundGuard
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import dev.anjelojcr.slimdroid.ui.theme.SlimDroidTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndBackupScreen(
    onOpenSetup: () -> Unit,
    onThemeChanged: () -> Unit,
    onLanguageChanged: () -> Unit = {},
    updateResult: UpdateCheckResult? = null,
    isCheckingUpdate: Boolean = false,
    backendStatus: BackendStatus = BackendStatus.ADB_ONLY,
    onCheckUpdates: () -> Unit = {},
    onOpenHomeCustomizer: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()

    var selectedLanguage by remember {
        mutableStateOf(if (isPreview) AppLanguage.SPANISH else AppLocaleManager.getLanguage(context))
    }
    var pureBlack by remember {
        mutableStateOf(if (isPreview) false else SystemSettingsManager.isPureBlack(context))
    }
    val es = isSpanishUi()
    var lockMode by remember { mutableStateOf(if (isPreview) AppLockMode.OFF else SecurityLockManager.getMode(context)) }
    var bgStatus by remember { mutableStateOf(ZeroBackgroundGuard.inspectActiveServices(es)) }
    var dynamicColor by remember {
        mutableStateOf(if (isPreview) true else SystemSettingsManager.isDynamicColor(context))
    }
    var autoStartWatcher by remember {
        mutableStateOf(if (isPreview) true else BootAutoStartPrefs.isAutoStartWatcher(context))
    }
    var autoStartOverlay by remember {
        mutableStateOf(if (isPreview) false else BootAutoStartPrefs.isAutoStartOverlay(context))
    }
    var bootProfileId by remember {
        mutableStateOf(if (isPreview) null else BootAutoStartPrefs.getBootProfileId(context))
    }
    val allProfiles = remember {
        if (isPreview) emptyList() else ProfileManager.getAll(context)
    }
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. HERO OTA UPDATER & DOWNLOADS
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSectionLabel(tr("Actualizaciones y descargas", "Updates & Downloads"))
                OtaUpdaterHeroCard(
                    updateResult = updateResult,
                    isChecking = isCheckingUpdate,
                    onPrimaryAction = onCheckUpdates,
                    onOpenGitHub = {
                        val targetUrl = (updateResult as? UpdateCheckResult.UpdateAvailable)?.release?.htmlUrl
                            ?: AppUpdater.RELEASES_WEB_URL
                        AppUpdater.openReleasePage(context, targetUrl)
                    }
                )
            }
        }

        // 2. LANGUAGE SELECTOR CARD
        item {
            LanguageSelectorCard(
                selectedLanguage = selectedLanguage,
                onSelectLanguage = { lang ->
                    if (selectedLanguage != lang) {
                        selectedLanguage = lang
                        if (!isPreview) {
                            AppLocaleManager.setLanguage(context, lang)
                        }
                        onLanguageChanged()
                    }
                }
            )
        }

        // 3. APPEARANCE & PRIVILEGED ENGINE
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSectionLabel(tr("Personalización y motor", "Personalization & Engine"))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenHomeCustomizer)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsIconBox(
                                icon = Icons.Filled.Palette,
                                accent = CategoryAccents.SystemUi,
                                size = 38.dp,
                                iconSize = 20.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Personalizar Inicio, Fondos y Paletas", "Customize Home, Wallpaper & Palettes"),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr("Imagen de galería, 8 colores, bloques y apps en Inicio", "Gallery photo, 8 palettes, sections & Home apps"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        SettingsSwitchRow(
                            icon = Icons.Filled.Palette,
                            accent = MaterialTheme.colorScheme.primary,
                            title = tr("Color dinámico Material You", "Material You Dynamic Color"),
                            subtitle = tr("Extrae tonos del fondo de pantalla", "Extracts tones from your wallpaper"),
                            checked = dynamicColor,
                            onCheckedChange = { v ->
                                dynamicColor = v
                                if (!isPreview) {
                                    SystemSettingsManager.setDynamicColor(context, v)
                                    val cfg = HomeCustomizationManager.loadConfig(context)
                                    val nextPal = if (v) ThemePalette.DYNAMIC else {
                                        if (cfg.palette == ThemePalette.DYNAMIC) ThemePalette.CYBER_BLUE else cfg.palette
                                    }
                                    HomeCustomizationManager.saveConfig(context, cfg.copy(palette = nextPal))
                                }
                                onThemeChanged()
                            }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        SettingsSwitchRow(
                            icon = Icons.Filled.Contrast,
                            accent = CategoryAccents.Apps,
                            title = tr("Negro puro AMOLED", "Pure Black AMOLED"),
                            subtitle = tr("Ahorro máximo en paneles OLED (#000000)", "Maximum battery savings on OLED (#000000)"),
                            checked = pureBlack,
                            onCheckedChange = { v ->
                                pureBlack = v
                                if (!isPreview) SystemSettingsManager.setPureBlack(context, v)
                                onThemeChanged()
                            }
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        PrivilegedEngineRow(
                            backendStatus = backendStatus,
                            onClick = onOpenSetup
                        )
                    }
                }
            }
        }

        // 3B. BIOMETRIC LOCK & ZERO-BACKGROUND GUARD (v5.0)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSectionLabel(tr("Privacidad y Cero Segundo Plano", "Privacy & Zero-Background Mode"))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingsIconBox(icon = Icons.Filled.Fingerprint, accent = CategoryAccents.Device, size = 34.dp, iconSize = 18.dp)
                            Column {
                                Text(tr("Bloqueo con Huella / PIN", "Biometric / Device PIN Lock"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    tr("Protege contraseñas Wi-Fi, Debloater, Panel Web y Ajustes.", "Protects Wi-Fi passwords, Debloater, Web Panel & Settings."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLockMode.entries.forEach { m ->
                                FilterChip(
                                    selected = lockMode == m,
                                    onClick = {
                                        if (m != AppLockMode.OFF && !isPreview && !SecurityLockManager.isDeviceSecure(context)) {
                                            Toast.makeText(
                                                context,
                                                AppLocaleManager.tr(context, "Configura primero un PIN o huella en Android", "Set a device PIN or fingerprint in Android first"),
                                                Toast.LENGTH_LONG
                                            ).show()
                                            return@FilterChip
                                        }
                                        lockMode = m
                                        if (!isPreview) SecurityLockManager.setMode(context, m)
                                    },
                                    label = { Text(m.label(es)) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingsIconBox(icon = Icons.Filled.PowerOff, accent = MaterialTheme.colorScheme.primary, size = 34.dp, iconSize = 18.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (bgStatus.isZeroBackground) tr("Cero segundo plano activo ✓", "Zero Background Active ✓")
                                    else tr("${bgStatus.activeCount} servicio(s) en 2do plano", "${bgStatus.activeCount} background service(s) running"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (bgStatus.isZeroBackground) tr("DroidForge no consume RAM ni batería cuando no lo usas.", "DroidForge uses zero RAM or battery when closed.")
                                    else bgStatus.activeNames.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                if (!isPreview) {
                                    val stopped = ZeroBackgroundGuard.stopAllBackgroundServices(context)
                                    autoStartWatcher = false
                                    autoStartOverlay = false
                                    bgStatus = ZeroBackgroundGuard.inspectActiveServices(es)
                                    Toast.makeText(
                                        context,
                                        AppLocaleManager.tr(
                                            context,
                                            if (stopped > 0) "$stopped servicio(s) detenido(s). Modo 0 segundo plano activo."
                                            else "Todo limpio: 0 servicios en segundo plano.",
                                            if (stopped > 0) "Stopped $stopped service(s). Zero-background mode active."
                                            else "Already clean: 0 background services running."
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr("Garantizar 0 servicios en 2do plano", "Enforce 0 Background Services"))
                        }
                    }
                }
            }
        }

        // 4. AUTO-START & JSON BACKUP
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSectionLabel(tr("Arranque y respaldo", "Auto-Start & Backup"))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Auto-start section
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SettingsIconBox(
                                    icon = Icons.Filled.Bolt,
                                    accent = MaterialTheme.colorScheme.primary,
                                    size = 34.dp,
                                    iconSize = 18.dp
                                )
                                Text(
                                    text = tr("Arranque automático", "Auto-Start on Boot"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            CompactBootSwitchRow(
                                title = tr("Monitor de acciones en primer plano", "Foreground Auto-Actions Watcher"),
                                subtitle = tr("Reactiva reglas por app, congelador y limpieza", "Resumes per-app rules, freezer & cleanup"),
                                checked = autoStartWatcher,
                                onCheckedChange = { v ->
                                    autoStartWatcher = v
                                    if (!isPreview) BootAutoStartPrefs.setAutoStartWatcher(context, v)
                                }
                            )

                            CompactBootSwitchRow(
                                title = tr("Medidor flotante del sistema", "Floating System Meter Overlay"),
                                subtitle = tr("Inicia el HUD de métricas tras encender", "Starts the live HUD automatically on boot"),
                                checked = autoStartOverlay,
                                onCheckedChange = { v ->
                                    autoStartOverlay = v
                                    if (!isPreview) BootAutoStartPrefs.setAutoStartOverlay(context, v)
                                }
                            )

                            if (allProfiles.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = tr("Aplicar perfil al iniciar", "Apply Profile on Boot"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FilterChip(
                                            selected = bootProfileId == null,
                                            onClick = {
                                                bootProfileId = null
                                                if (!isPreview) BootAutoStartPrefs.setBootProfileId(context, null)
                                            },
                                            label = { Text(tr("Ninguno", "None"), maxLines = 1, softWrap = false) }
                                        )
                                        allProfiles.forEach { prof ->
                                            FilterChip(
                                                selected = bootProfileId == prof.id,
                                                onClick = {
                                                    bootProfileId = prof.id
                                                    if (!isPreview) BootAutoStartPrefs.setBootProfileId(context, prof.id)
                                                },
                                                label = { Text(prof.name, maxLines = 1, softWrap = false) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                        // JSON Backup section
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tr("Respaldo JSON", "JSON Backup"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = tr(
                                        "Exporta o restaura tus presets, perfiles, historial del debloater y scripts",
                                        "Export or restore presets, profiles, debloat history, and scripts"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { exportLauncher.launch("SlimDroid-backup.json") },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.UploadFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = tr("Exportar", "Export"),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = tr("Importar", "Import"),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. DANGER ZONE — SYSTEM RESET
        item {
            Surface(
                onClick = { showResetConfirm = true },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.32f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsIconBox(
                        icon = Icons.Filled.RestartAlt,
                        accent = MaterialTheme.colorScheme.error,
                        size = 42.dp,
                        iconSize = 22.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tr("Restablecer ajustes del sistema", "Reset System Tweaks"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tr(
                                "Devuelve pantalla, HWUI, Doze y permisos a valores de fábrica",
                                "Restores display, HWUI, Doze, and permissions to stock Android"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            icon = {
                SettingsIconBox(
                    icon = Icons.Filled.RestartAlt,
                    accent = MaterialTheme.colorScheme.error,
                    size = 46.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = tr("¿Revertir todos los ajustes del sistema?", "Revert all system tweaks?"),
                    fontWeight = FontWeight.Bold
                )
            },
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
                    shape = RoundedCornerShape(999.dp),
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
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(tr("Cancelar", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsIconBox(
    icon: ImageVector,
    accent: Color,
    size: androidx.compose.ui.unit.Dp = 40.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    withBorder: Boolean = false
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(accent.copy(alpha = 0.15f))
            .then(
                if (withBorder) Modifier.border(1.dp, accent.copy(alpha = 0.30f), shape) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun OtaUpdaterHeroCard(
    updateResult: UpdateCheckResult?,
    isChecking: Boolean,
    onPrimaryAction: () -> Unit,
    onOpenGitHub: () -> Unit
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val cs = MaterialTheme.colorScheme
    val available = updateResult as? UpdateCheckResult.UpdateAvailable
    val isError = updateResult is UpdateCheckResult.Error

    val badgeLabel = when {
        available != null -> available.release.tagName
        else -> "v${BuildConfig.VERSION_NAME}"
    }
    val badgeAccent = when {
        available != null -> cs.tertiary
        isError -> cs.error
        else -> cs.tertiary
    }
    val channelText = when {
        available != null && available.release.apkSizeBytes > 0L -> {
            val sizeText = if (isPreview) "2.4 MB" else Formatter.formatShortFileSize(context, available.release.apkSizeBytes)
            tr("Canal estable · $sizeText", "Stable channel · $sizeText")
        }
        else -> tr("Canal estable · Firma APK v3", "Stable channel · APK v3 signed")
    }
    val statusText = when {
        isChecking -> tr("Comprobando…", "Checking…")
        available != null -> tr("Nueva", "New")
        isError -> tr("Sin conexión", "Offline")
        updateResult is UpdateCheckResult.UpToDate -> tr("Al día", "Up to date")
        else -> tr("Listo", "Ready")
    }
    val statusColor = when {
        available != null -> cs.tertiary
        isError -> cs.error
        else -> cs.primary
    }
    val buttonLabel = when {
        isChecking -> tr("Buscando actualizaciones…", "Checking for updates…")
        available != null -> tr("Descargar ${available.release.tagName}", "Download ${available.release.tagName}")
        else -> stringResource(R.string.action_check_updates)
    }

    val cardShape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        cs.surfaceContainerHigh,
                        cs.surfaceContainer,
                        cs.surfaceContainerLow
                    )
                )
            )
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.30f), cardShape)
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsIconBox(
                    icon = Icons.Filled.SystemUpdate,
                    accent = cs.primary,
                    size = 48.dp,
                    iconSize = 24.dp,
                    withBorder = true
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("Actualizaciones OTA", "OTA Updates"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        DotStatusPill(label = badgeLabel, accent = badgeAccent)
                    }
                    Text(
                        text = tr(
                            "Descarga directa desde GitHub Releases · Firma verificada v3",
                            "Direct download from GitHub Releases · Verified v3 signature"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Inline channel & status strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerHighest.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Filled.ErrorOutline else Icons.Filled.Verified,
                            contentDescription = null,
                            tint = if (isError) cs.error else cs.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = channelText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Action row: Full-width pill download button + GitHub external icon button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPrimaryAction,
                    enabled = !isChecking,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = cs.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = onOpenGitHub,
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.updater_btn_open_github),
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageSelectorCard(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsIconBox(
                    icon = Icons.Filled.Translate,
                    accent = cs.tertiary,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Idioma de la aplicación", "App Language"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr("Sigue a Android o cambia al instante", "Follows Android or switches instantly"),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LanguageOptionTile(
                    badge = "AUTO",
                    label = tr("Auto", "Auto"),
                    isPillBadge = true,
                    selected = selectedLanguage == AppLanguage.SYSTEM,
                    onClick = { onSelectLanguage(AppLanguage.SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
                LanguageOptionTile(
                    badge = "ES",
                    label = "Español",
                    isPillBadge = false,
                    selected = selectedLanguage == AppLanguage.SPANISH,
                    onClick = { onSelectLanguage(AppLanguage.SPANISH) },
                    modifier = Modifier.weight(1f)
                )
                LanguageOptionTile(
                    badge = "EN",
                    label = "English",
                    isPillBadge = false,
                    selected = selectedLanguage == AppLanguage.ENGLISH,
                    onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LanguageOptionTile(
    badge: String,
    label: String,
    isPillBadge: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) cs.primary.copy(alpha = 0.14f) else cs.surfaceContainerHigh,
        label = "langBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.28f),
        label = "langBorder"
    )
    val shape = RoundedCornerShape(18.dp)

    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, borderColor),
        modifier = modifier.height(94.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                )
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isPillBadge) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) cs.primary else cs.surfaceContainerHighest
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (selected) cs.primary else cs.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) cs.primary else cs.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBox(icon = icon, accent = accent, size = 40.dp, iconSize = 20.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        ExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CompactBootSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        ExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ExpressiveSwitch(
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

@Composable
private fun PrivilegedEngineRow(
    backendStatus: BackendStatus,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isActive = backendStatus != BackendStatus.ADB_ONLY
    val subtitle = when (backendStatus) {
        BackendStatus.SHIZUKU_ADB -> stringResource(R.string.backend_status_shizuku_adb)
        BackendStatus.SHIZUKU_ROOT -> stringResource(R.string.backend_status_shizuku_root)
        BackendStatus.DIRECT_ROOT -> stringResource(R.string.backend_status_direct_root)
        BackendStatus.ADB_ONLY -> stringResource(R.string.backend_status_adb_only)
    }
    val pillAccent = if (isActive) cs.tertiary else CategoryAccents.Automation
    val pillLabel = if (isActive) tr("Activo", "Active") else tr("Configurar", "Setup")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBox(
            icon = Icons.Filled.AdminPanelSettings,
            accent = cs.tertiary,
            size = 40.dp,
            iconSize = 20.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = tr("Motor privilegiado", "Privileged Engine"),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DotStatusPill(label = pillLabel, accent = pillAccent)
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DotStatusPill(
    label: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Preview(name = "Settings Dark - Update Available", showBackground = true, widthDp = 390, heightDp = 920)
@Composable
private fun SettingsAndBackupPreview() {
    SlimDroidTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SettingsAndBackupScreen(
                onOpenSetup = {},
                onThemeChanged = {},
                onLanguageChanged = {},
                backendStatus = BackendStatus.SHIZUKU_ADB,
                updateResult = UpdateCheckResult.UpdateAvailable(
                    ReleaseInfo(
                        tagName = "v3.4.0",
                        versionName = "3.4.0",
                        title = "SlimDroid v3.4.0",
                        changelog = "Rediseño completo de Ajustes, Idiomas y Actualizador OTA.",
                        htmlUrl = AppUpdater.RELEASES_WEB_URL,
                        publishedAt = "2026-12-08T00:00:00Z",
                        apkName = "SlimDroid-v3.4.0-release.apk",
                        apkDownloadUrl = "https://example.com/app.apk",
                        apkSizeBytes = 2_552_593L
                    )
                )
            )
        }
    }
}
