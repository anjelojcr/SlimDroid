package dev.anjelojcr.slimdroid.ui.screens

import android.os.Build
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AnimationPreset
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.core.WidthPreset
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.AlwaysOnDisplayManager
import dev.anjelojcr.slimdroid.tools.BatteryHealthManager
import dev.anjelojcr.slimdroid.tools.FavoritesManager
import dev.anjelojcr.slimdroid.tools.HomeBgPreset
import dev.anjelojcr.slimdroid.tools.HomeCustomizationManager
import dev.anjelojcr.slimdroid.tools.HomeSection
import dev.anjelojcr.slimdroid.tools.ZeroBackgroundGuard
import dev.anjelojcr.slimdroid.tools.CaffeineManager
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.GameModeController
import dev.anjelojcr.slimdroid.tools.MemoryBooster
import dev.anjelojcr.slimdroid.tools.RefreshRateManager
import dev.anjelojcr.slimdroid.tools.RotationManager
import dev.anjelojcr.slimdroid.tools.StorageAnalyzerManager
import dev.anjelojcr.slimdroid.tools.SystemMetricsReader
import dev.anjelojcr.slimdroid.ui.ToolRoute
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.MetricBadgeTile
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private object HomeStateCache {
    @Volatile var windowScale = 1f
    @Volatile var transitionScale = 1f
    @Volatile var animatorScale = 1f
    @Volatile var aodEnabled = false
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    onOpenRamAnalyzer: () -> Unit = {},
    onOpenStorageAnalyzer: () -> Unit = {},
    onOpenBatteryTab: () -> Unit = {},
    onOpenTool: (ToolRoute) -> Unit = {},
    customizationSignal: Int = 0,
    onOpenCustomizer: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var windowScale by remember { mutableFloatStateOf(HomeStateCache.windowScale) }
    var transitionScale by remember { mutableFloatStateOf(HomeStateCache.transitionScale) }
    var animatorScale by remember { mutableFloatStateOf(HomeStateCache.animatorScale) }
    var animPresets by remember { mutableStateOf(SystemSettingsManager.getAnimationPresets(context)) }
    var showSaveAnimDialog by remember { mutableStateOf(false) }
    var previewToggled by remember { mutableStateOf(false) }

    var widthDp by remember { mutableIntStateOf(SystemSettingsManager.getCurrentSmallestWidthDp(context)) }
    var widthInput by remember { mutableStateOf(widthDp.toString()) }
    var widthPresets by remember { mutableStateOf(SystemSettingsManager.getWidthPresets(context)) }
    var showSaveWidthDialog by remember { mutableStateOf(false) }

    var aodEnabled by remember { mutableStateOf(HomeStateCache.aodEnabled) }
    var caffeineActive by remember { mutableStateOf(CaffeineManager.isActive()) }
    var gameModeActive by remember { mutableStateOf(GameModeController.isActive(context)) }

    var metrics by remember { mutableStateOf(SystemMetricsReader.readFastRamOnly(context)) }
    var batterySnap by remember { mutableStateOf(BatteryHealthManager.readFastLocal(context)) }
    var storageFreeTotal by remember { mutableStateOf(StorageAnalyzerManager.cachedQuickSummary) }
    val activeHz = remember { RefreshRateManager.getActiveRate(context).toInt() }

    val customConfig = remember(customizationSignal) { HomeCustomizationManager.loadConfig(context) }
    var homeBgBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var pinnedAppLabels by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(customizationSignal, customConfig.bgPreset, customConfig.applyBgAppWide) {
        homeBgBitmap = if (!customConfig.applyBgAppWide && customConfig.bgPreset == HomeBgPreset.CUSTOM_IMAGE) {
            withContext(Dispatchers.IO) {
                HomeCustomizationManager.loadCustomBackgroundBitmap(context)?.asImageBitmap()
            }
        } else {
            null
        }
    }

    LaunchedEffect(customConfig.pinnedAppPackages) {
        if (customConfig.pinnedAppPackages.isNotEmpty()) {
            val pm = context.packageManager
            pinnedAppLabels = withContext(Dispatchers.IO) {
                customConfig.pinnedAppPackages.associateWith { pkg ->
                    runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    }.getOrDefault(pkg.substringAfterLast('.'))
                }
            }
        } else {
            pinnedAppLabels = emptyMap()
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val w = SystemSettingsManager.getWindowScale(context)
            val t = SystemSettingsManager.getTransitionScale(context)
            val a = SystemSettingsManager.getAnimatorScale(context)
            val aod = AlwaysOnDisplayManager.isEnabled(context)
            val m = SystemMetricsReader.read(context)
            val b = BatteryHealthManager.readFastLocal(context)
            val st = StorageAnalyzerManager.quickSummary()
            HomeStateCache.windowScale = w
            HomeStateCache.transitionScale = t
            HomeStateCache.animatorScale = a
            HomeStateCache.aodEnabled = aod
            windowScale = w
            transitionScale = t
            animatorScale = a
            aodEnabled = aod
            metrics = m
            batterySnap = b
            storageFreeTotal = st
        }
    }

    val previewDurationMs = (500f * animatorScale.coerceIn(0f, 3f)).roundToInt().coerceAtLeast(1)
    val previewOffset by animateFloatAsState(
        targetValue = if (previewToggled) 1f else 0f,
        animationSpec = tween(durationMillis = previewDurationMs),
        label = "anim_preview"
    )

    fun applyScales(w: Float, t: Float, a: Float) {
        windowScale = w; transitionScale = t; animatorScale = a
        scope.launch {
            val ok = withContext(Dispatchers.IO) { SystemSettingsManager.applyAllScales(context, w, t, a) }
            Toast.makeText(
                context,
                if (ok) AppLocaleManager.tr(
                    context,
                    "Escalas aplicadas: ${fmt(w)}x / ${fmt(t)}x / ${fmt(a)}x",
                    "Applied scales: ${fmt(w)}x / ${fmt(t)}x / ${fmt(a)}x"
                ) else AppLocaleManager.tr(
                    context,
                    "Requiere Shizuku, Root o WRITE_SECURE_SETTINGS",
                    "Requires Shizuku, Root, or WRITE_SECURE_SETTINGS"
                ),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val hasHomeBg = customConfig.bgPreset != HomeBgPreset.NONE
    val cardAlpha = if (hasHomeBg) customConfig.cardOpacity else 1f
    val cardBg = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = cardAlpha)
    val orderedSections = remember(customConfig.sectionOrder, customConfig.hiddenSections) {
        HomeCustomizationManager.normalizeSectionOrder(customConfig.sectionOrder)
            .filterNot { it in customConfig.hiddenSections }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasHomeBg && !customConfig.applyBgAppWide) {
            CustomBackgroundLayer(config = customConfig, customBitmap = homeBgBitmap)
        }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        orderedSections.forEach { section ->
            when (section) {
        HomeSection.TELEMETRY -> item(key = "sec_TELEMETRY") {
            val cs = MaterialTheme.colorScheme
            val heroShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                cs.surfaceContainerHigh.copy(alpha = cardAlpha),
                                cs.surfaceContainer.copy(alpha = cardAlpha),
                                cs.surfaceContainerLow.copy(alpha = cardAlpha)
                            )
                        )
                    )
                    .border(1.dp, cs.outlineVariant.copy(alpha = 0.30f), heroShape)
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(cs.primary)
                                )
                                Text(
                                    text = customConfig.customHeaderTitle.ifBlank { tr("Estado del sistema", "System Status") },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} · ${metrics.cpuCoreCount} cores",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = onOpenCustomizer,
                                shape = CircleShape,
                                color = cs.surfaceContainerHighest,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Palette, contentDescription = tr("Personalizar", "Customize"), tint = cs.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Surface(
                                onClick = {
                                    scope.launch {
                                        metrics = withContext(Dispatchers.IO) { SystemMetricsReader.read(context) }
                                        batterySnap = withContext(Dispatchers.IO) { BatteryHealthManager.read(context) }
                                        storageFreeTotal = withContext(Dispatchers.IO) { StorageAnalyzerManager.quickSummary() }
                                    }
                                },
                                shape = CircleShape,
                                color = cs.surfaceContainerHighest,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Refresh, contentDescription = tr("Actualizar", "Refresh"), tint = cs.primary, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricBadgeTile(
                            label = tr("RAM libre ›", "Free RAM ›"),
                            value = "${String.format(Locale.US, "%.1f", metrics.availRamMb / 1024f)} / ${String.format(Locale.US, "%.0f", metrics.totalRamMb / 1024f)} GB",
                            icon = Icons.Filled.Memory,
                            accent = cs.primary,
                            onClick = onOpenRamAnalyzer,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeTile(
                            label = tr("Batería ›", "Battery ›"),
                            value = "${batterySnap.levelPct}% · ${String.format(Locale.US, "%.0f°C", batterySnap.tempCelsius)}",
                            icon = Icons.Filled.BatteryChargingFull,
                            accent = CategoryAccents.Battery,
                            onClick = onOpenBatteryTab,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        val freeStorageText = if (storageFreeTotal.first > 0L) {
                            Formatter.formatShortFileSize(context, storageFreeTotal.first)
                        } else "—"
                        MetricBadgeTile(
                            label = tr("Espacio libre ›", "Free Space ›"),
                            value = freeStorageText,
                            icon = Icons.Filled.Storage,
                            accent = CategoryAccents.Automation,
                            onClick = onOpenStorageAnalyzer,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeTile(
                            label = tr("Pantalla", "Display"),
                            value = "$activeHz Hz · ${SystemSettingsManager.getCurrentSmallestWidthDp(context)} dp",
                            icon = Icons.Filled.Speed,
                            accent = CategoryAccents.Apps,
                            onClick = { onOpenTool(ToolRoute.REFRESH_RATE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        HomeSection.PINNED_APPS -> item(key = "sec_PINNED_APPS") {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("Mis Apps", "My Apps"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = onOpenCustomizer,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(tr("Editar", "Edit"))
                        }
                    }
                    if (customConfig.pinnedAppPackages.isEmpty()) {
                        OutlinedButton(
                            onClick = onOpenCustomizer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Elegir apps para el Inicio", "Choose Apps for Home"))
                        }
                    } else {
                        customConfig.pinnedAppPackages.chunked(4).forEach { rowPkgs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowPkgs.forEach { pkg ->
                                    val label = pinnedAppLabels[pkg] ?: pkg.substringAfterLast('.')
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                val ok = HomeCustomizationManager.launchApp(context, pkg)
                                                if (!ok) {
                                                    Toast.makeText(
                                                        context,
                                                        AppLocaleManager.tr(context, "No se pudo abrir $label", "Unable to launch $label"),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                            .padding(vertical = 6.dp, horizontal = 2.dp)
                                    ) {
                                        AppIconView(packageName = pkg, contentDescription = label, size = 44.dp)
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                repeat(4 - rowPkgs.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Controls Grid
        HomeSection.QUICK_CONTROLS -> item(key = "sec_QUICK_CONTROLS") {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr("Controles rápidos", "Quick Controls"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickDashboardTile(
                            label = tr("Cafeína", "Caffeine"),
                            icon = Icons.Filled.Coffee,
                            accent = CategoryAccents.Automation,
                            active = caffeineActive,
                            onClick = { caffeineActive = CaffeineManager.toggle(context) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickDashboardTile(
                            label = "AOD",
                            icon = Icons.Filled.Brightness6,
                            accent = CategoryAccents.SystemUi,
                            active = aodEnabled,
                            onClick = {
                                val next = !aodEnabled
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { AlwaysOnDisplayManager.setEnabled(context, next) }
                                    if (ok) aodEnabled = next
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "AOD ${if (next) "activado" else "desactivado"}", "AOD ${if (next) "enabled" else "disabled"}")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickDashboardTile(
                            label = tr("Juegos", "Game"),
                            icon = Icons.Filled.SportsEsports,
                            accent = CategoryAccents.Performance,
                            active = gameModeActive,
                            onClick = {
                                val next = !gameModeActive
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        if (next) GameModeController.enable(context) else GameModeController.disable(context)
                                    }
                                    gameModeActive = GameModeController.isActive(context)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickDashboardTile(
                            label = tr("RAM", "RAM"),
                            icon = Icons.Filled.Bolt,
                            accent = CategoryAccents.Device,
                            active = false,
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { MemoryBooster.boost() }
                                    metrics = withContext(Dispatchers.IO) { SystemMetricsReader.read(context) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "RAM liberada y cachés limpiadas", "RAM boosted & caches trimmed")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickDashboardTile(
                            label = "SystemUI",
                            icon = Icons.Filled.RestartAlt,
                            accent = CategoryAccents.QuickTweaks,
                            active = false,
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.restartSystemUi() }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Reiniciando SystemUI…", "Restarting SystemUI…")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickDashboardTile(
                            label = tr("Rotación", "Rotation"),
                            icon = Icons.Filled.ScreenRotation,
                            accent = CategoryAccents.Connectivity,
                            active = false,
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { RotationManager.resetRotation(context) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Rotación restablecida", "Rotation reset")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Animation Scales Card with Interactive Speed Tester
        HomeSection.ANIMATION_SCALES -> item(key = "sec_ANIMATION_SCALES") {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = tr("Escalas de animación", "Animation Scales"),
                            icon = Icons.Filled.Animation,
                            accent = CategoryAccents.Apps,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = { applyScales(1f, 1f, 1f) }
                        ) {
                            Text(tr("1.0x", "1.0x"), maxLines = 1, softWrap = false)
                        }
                    }

                    // Live Interactive Preview Track
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                    .padding(4.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = (120f * previewOffset).dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                onClick = { previewToggled = !previewToggled }
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, Modifier.size(16.dp))
                                Text(tr("Probar", "Preview"), maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(0f, 0.25f, 0.5f, 0.75f, 1f, 1.5f, 2f).forEach { scale ->
                            FilterChip(
                                selected = windowScale == scale && transitionScale == scale && animatorScale == scale,
                                onClick = { applyScales(scale, scale, scale) },
                                label = { Text("${fmt(scale)}x") }
                            )
                        }
                    }

                    ScaleSliderRow(tr("Animación de ventana", "Window Animation"), windowScale) { windowScale = it }
                    ScaleSliderRow(tr("Animación de transición", "Transition Animation"), transitionScale) { transitionScale = it }
                    ScaleSliderRow(tr("Duración del animador", "Animator Duration"), animatorScale) { animatorScale = it }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { applyScales(windowScale, transitionScale, animatorScale) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(tr("Aplicar escalas", "Apply Scales"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = { showSaveAnimDialog = true }
                        ) {
                            Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Guardar", "Save"), maxLines = 1, softWrap = false)
                        }
                    }

                    Text(
                        text = tr("Presets guardados", "Saved Presets"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    animPresets.forEach { preset ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Text(preset.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "W:${fmt(preset.windowScale)}x · T:${fmt(preset.transitionScale)}x · A:${fmt(preset.animatorScale)}x",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                onClick = {
                                    applyScales(preset.windowScale, preset.transitionScale, preset.animatorScale)
                                }
                            ) { Text(tr("Aplicar", "Apply"), maxLines = 1, softWrap = false) }
                            IconButton(onClick = {
                                animPresets = animPresets.filterNot { it.id == preset.id }
                                SystemSettingsManager.saveAnimationPresets(context, animPresets)
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = tr("Eliminar", "Delete"), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Display Density & Smallest Width Card (Stitch M3 Expressive — clean numeric input + Apply)
        HomeSection.DPI_DENSITY -> item(key = "sec_DPI_DENSITY") {
            val cs = MaterialTheme.colorScheme
            val currentSw = SystemSettingsManager.getCurrentSmallestWidthDp(context)
            val currentDpi = SystemSettingsManager.getCurrentDensityDpi(context)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = tr("Densidad de pantalla (DPI)", "Display Density (DPI)"),
                            subtitle = tr(
                                "Ancho más pequeño · ${currentDpi} dpi",
                                "Smallest width · ${currentDpi} dpi"
                            ),
                            icon = Icons.Filled.AspectRatio,
                            accent = CategoryAccents.SystemUi,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = cs.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "$currentSw dp",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { SystemSettingsManager.resetDensity() }
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Densidad restablecida", "Display density reset")
                                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                shape = CircleShape,
                                color = cs.surfaceContainerHigh,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Refresh, contentDescription = tr("Restablecer", "Reset"), tint = cs.primary, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = widthInput,
                            onValueChange = { txt ->
                                widthInput = txt.filter { it.isDigit() }.take(4)
                                widthInput.toIntOrNull()?.let {
                                    if (it in SystemSettingsManager.MIN_SMALLEST_WIDTH..SystemSettingsManager.MAX_SMALLEST_WIDTH) {
                                        widthDp = it
                                    }
                                }
                            },
                            label = { Text(tr("Escribe el DPI (320–1024)", "Enter DPI (320–1024)")) },
                            suffix = { Text("dp", color = cs.onSurfaceVariant) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                            modifier = Modifier.height(50.dp),
                            onClick = {
                                val target = widthInput.toIntOrNull()
                                    ?.coerceIn(SystemSettingsManager.MIN_SMALLEST_WIDTH, SystemSettingsManager.MAX_SMALLEST_WIDTH)
                                    ?: widthDp
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { SystemSettingsManager.applySmallestWidth(context, target) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Aplicado ${target}dp", "Applied ${target}dp")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        ) {
                            Text(
                                text = tr("Aplicar", "Apply"),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Slider(
                        value = widthDp.toFloat().coerceIn(320f, 720f),
                        onValueChange = {
                            widthDp = it.roundToInt()
                            widthInput = widthDp.toString()
                        },
                        valueRange = 320f..720f
                    )
                }
            }
        }

        // Zero-Background Guarantee + Favorites & Recents Strip (DroidForge v5.0)
        HomeSection.ZERO_BG_FAVS -> item(key = "sec_ZERO_BG_FAVS") {
            val esUi = isSpanishUi()
            var bgStatus by remember { mutableStateOf(ZeroBackgroundGuard.inspectActiveServices(esUi)) }
            val pinnedRoutes = remember {
                val favs = FavoritesManager.getFavoriteNames(context)
                val recents = FavoritesManager.getRecentNames(context)
                val merged = (favs + recents).distinct().take(6)
                merged.mapNotNull { name -> ToolRoute.entries.firstOrNull { it.name == name } }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = {
                        if (!bgStatus.isZeroBackground) {
                            val stopped = ZeroBackgroundGuard.stopAllBackgroundServices(context)
                            bgStatus = ZeroBackgroundGuard.inspectActiveServices(esUi)
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr(context, "$stopped servicio(s) detenido(s) · 0 en 2do plano", "Stopped $stopped service(s) · 0 background"),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr(context, "0 servicios activos en 2do plano ✓", "0 active background services ✓"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (bgStatus.isZeroBackground) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (bgStatus.isZeroBackground) tr("⚡ 0 servicios en 2do plano · 100% bajo demanda", "⚡ 0 background services · 100% on-demand")
                            else tr("${bgStatus.activeCount} servicio(s) activo(s) — Toca para apagar todo", "${bgStatus.activeCount} service(s) running — Tap to stop all"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (pinnedRoutes.isNotEmpty()) {
                    Text(
                        text = tr("⭐ Favoritos y recientes", "⭐ Favorites & Recent"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pinnedRoutes.forEach { route ->
                            AssistChip(
                                onClick = { onOpenTool(route) },
                                label = { Text(route.title(esUi), maxLines = 1, softWrap = false) },
                                leadingIcon = { Icon(route.icon, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        // Pro Quick Access Cards (customizable in v5.1)
        HomeSection.PRO_SHORTCUTS -> item(key = "sec_PRO_SHORTCUTS") {
            val esUi = isSpanishUi()
            val proTools = remember(customConfig.proToolRouteNames) {
                val resolved = customConfig.proToolRouteNames.mapNotNull { name ->
                    ToolRoute.entries.firstOrNull { it.name == name }
                }
                if (resolved.isNotEmpty()) resolved else HomeCustomizationManager.defaultProRoutes.mapNotNull { name ->
                    ToolRoute.entries.firstOrNull { it.name == name }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Accesos rápidos Pro", "Pro Quick Access"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    TextButton(
                        onClick = onOpenCustomizer,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(tr("Editar", "Edit"), style = MaterialTheme.typography.labelMedium)
                    }
                }
                proTools.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { route ->
                            ProQuickShortcutCard(
                                title = route.title(esUi),
                                subtitle = route.subtitle(esUi),
                                icon = route.icon,
                                accent = route.category.accent,
                                containerColor = cardBg,
                                onClick = { onOpenTool(route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
            }
        }
    }
    }

    if (showSaveAnimDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveAnimDialog = false },
            title = { Text(tr("Guardar preset de animación", "Save Animation Preset")) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Nombre del preset", "Preset name")) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val next = animPresets + AnimationPreset(
                            id = "p_${System.currentTimeMillis()}",
                            name = name.trim(),
                            windowScale = windowScale,
                            transitionScale = transitionScale,
                            animatorScale = animatorScale
                        )
                        animPresets = next
                        SystemSettingsManager.saveAnimationPresets(context, next)
                        showSaveAnimDialog = false
                    }
                ) { Text(tr("Guardar", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showSaveAnimDialog = false }) { Text(tr("Cancelar", "Cancel")) } }
        )
    }

    if (showSaveWidthDialog) {
        var name by remember { mutableStateOf("${widthDp}dp") }
        AlertDialog(
            onDismissRequest = { showSaveWidthDialog = false },
            title = { Text(tr("Guardar preset de ancho", "Save Width Preset")) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Etiqueta del preset", "Preset label")) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val next = widthPresets + WidthPreset(
                            id = "w_${System.currentTimeMillis()}",
                            name = name.trim(),
                            smallestWidthDp = widthDp
                        )
                        widthPresets = next
                        SystemSettingsManager.saveWidthPresets(context, next)
                        showSaveWidthDialog = false
                    }
                ) { Text(tr("Guardar", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showSaveWidthDialog = false }) { Text(tr("Cancelar", "Cancel")) } }
        )
    }
}

@Composable
private fun ProQuickShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolIconBadge(icon = icon, accent = accent, size = 38.dp, iconSize = 20.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickDashboardTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (active) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ToolIconBadge(icon = icon, accent = accent, size = 34.dp, iconSize = 18.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScaleSliderRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("${fmt(value)}x", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(0f, 3f),
            onValueChange = { raw -> onChange((raw * 20f).roundToInt() / 20f) },
            valueRange = 0f..3f
        )
    }
}

private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
