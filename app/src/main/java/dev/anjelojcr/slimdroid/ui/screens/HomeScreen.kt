package dev.anjelojcr.slimdroid.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AnimationPreset
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.core.WidthPreset
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.AlwaysOnDisplayManager
import dev.anjelojcr.slimdroid.tools.BatteryHealthManager
import dev.anjelojcr.slimdroid.tools.CaffeineManager
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.GameModeController
import dev.anjelojcr.slimdroid.tools.MemoryBooster
import dev.anjelojcr.slimdroid.tools.RefreshRateManager
import dev.anjelojcr.slimdroid.tools.RotationManager
import dev.anjelojcr.slimdroid.tools.SystemMetricsReader
import dev.anjelojcr.slimdroid.ui.components.MetricBadgeTile
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    onOpenRamAnalyzer: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var windowScale by remember { mutableFloatStateOf(SystemSettingsManager.getWindowScale(context)) }
    var transitionScale by remember { mutableFloatStateOf(SystemSettingsManager.getTransitionScale(context)) }
    var animatorScale by remember { mutableFloatStateOf(SystemSettingsManager.getAnimatorScale(context)) }
    var animPresets by remember { mutableStateOf(SystemSettingsManager.getAnimationPresets(context)) }
    var showSaveAnimDialog by remember { mutableStateOf(false) }
    var previewToggled by remember { mutableStateOf(false) }

    var widthDp by remember { mutableIntStateOf(SystemSettingsManager.getCurrentSmallestWidthDp(context)) }
    var widthInput by remember { mutableStateOf(widthDp.toString()) }
    var widthPresets by remember { mutableStateOf(SystemSettingsManager.getWidthPresets(context)) }
    var showSaveWidthDialog by remember { mutableStateOf(false) }

    var aodEnabled by remember { mutableStateOf(AlwaysOnDisplayManager.isEnabled(context)) }
    var caffeineActive by remember { mutableStateOf(CaffeineManager.isActive()) }
    var gameModeActive by remember { mutableStateOf(GameModeController.isActive(context)) }

    var metrics by remember { mutableStateOf(SystemMetricsReader.read(context)) }
    var batterySnap by remember { mutableStateOf(BatteryHealthManager.read(context)) }
    val activeHz = remember { RefreshRateManager.getActiveRate(context).toInt() }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            metrics = SystemMetricsReader.read(context)
            batterySnap = BatteryHealthManager.read(context)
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Device Telemetry Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${metrics.cpuCoreCount} CPU cores",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            scope.launch {
                                metrics = withContext(Dispatchers.IO) { SystemMetricsReader.read(context) }
                                batterySnap = withContext(Dispatchers.IO) { BatteryHealthManager.read(context) }
                            }
                        }) {
                            Icon(Icons.Filled.Refresh, contentDescription = tr("Actualizar", "Refresh"))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricBadgeTile(
                            label = tr("RAM libre (ver apps)", "Free RAM (tap)"),
                            value = "${metrics.availRamMb} MB",
                            icon = Icons.Filled.Memory,
                            accent = CategoryAccents.Performance,
                            onClick = onOpenRamAnalyzer,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeTile(
                            label = tr("Batería", "Battery"),
                            value = "${batterySnap.levelPct}% · ${String.format("%.0f°C", batterySnap.tempCelsius)}",
                            icon = Icons.Filled.BatteryChargingFull,
                            accent = CategoryAccents.Battery,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricBadgeTile(
                            label = tr("Refresco", "Refresh"),
                            value = "$activeHz Hz",
                            icon = Icons.Filled.Speed,
                            accent = CategoryAccents.Connectivity,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeTile(
                            label = tr("Ancho DPI", "DPI Width"),
                            value = "${SystemSettingsManager.getCurrentSmallestWidthDp(context)} dp",
                            icon = Icons.Filled.AspectRatio,
                            accent = CategoryAccents.SystemUi,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Controls Grid
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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

        // Display Density & Smallest Width Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val currentDpi = SystemSettingsManager.getCurrentDensityDpi(context)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = tr("Ancho de pantalla (DPI)", "Display Width (DPI)"),
                            subtitle = tr(
                                "Actual: ${SystemSettingsManager.getCurrentSmallestWidthDp(context)}dp · ${currentDpi}dpi",
                                "Current: ${SystemSettingsManager.getCurrentSmallestWidthDp(context)}dp · ${currentDpi}dpi"
                            ),
                            icon = Icons.Filled.AspectRatio,
                            accent = CategoryAccents.SystemUi,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { SystemSettingsManager.resetDensity() }
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Densidad restablecida", "Display density reset")
                                    else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }) {
                            Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Reset", "Reset"))
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            label = { Text(tr("Ancho mínimo (320–1024 dp)", "Smallest Width (320–1024 dp)")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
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
                            Text(tr("Aplicar", "Apply"), maxLines = 1, softWrap = false)
                        }
                    }

                    Slider(
                        value = widthDp.toFloat(),
                        onValueChange = {
                            widthDp = it.roundToInt()
                            widthInput = widthDp.toString()
                        },
                        valueRange = 320f..720f
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        widthPresets.forEach { preset ->
                            AssistChip(
                                onClick = {
                                    widthDp = preset.smallestWidthDp
                                    widthInput = preset.smallestWidthDp.toString()
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            SystemSettingsManager.applySmallestWidth(context, preset.smallestWidthDp)
                                        }
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Aplicado ${preset.name}", "Applied ${preset.name}")
                                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                label = { Text(preset.name) }
                            )
                        }
                        AssistChip(
                            onClick = { showSaveWidthDialog = true },
                            label = { Text(tr("+ Guardar", "+ Save")) }
                        )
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
