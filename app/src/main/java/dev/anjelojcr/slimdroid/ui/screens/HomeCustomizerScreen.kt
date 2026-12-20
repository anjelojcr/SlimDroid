package dev.anjelojcr.slimdroid.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.HomeBgPreset
import dev.anjelojcr.slimdroid.tools.HomeCustomizationConfig
import dev.anjelojcr.slimdroid.tools.HomeCustomizationManager
import dev.anjelojcr.slimdroid.tools.HomeSection
import dev.anjelojcr.slimdroid.tools.InstalledAppSummary
import dev.anjelojcr.slimdroid.tools.ThemePalette
import dev.anjelojcr.slimdroid.ui.ToolRoute
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun CustomBackgroundLayer(
    config: HomeCustomizationConfig,
    customBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    if (config.bgPreset == HomeBgPreset.NONE) return
    Box(modifier = modifier.fillMaxSize()) {
        if (config.bgPreset == HomeBgPreset.CUSTOM_IMAGE && customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(config.bgPreset.startHex), Color(config.bgPreset.endHex))
                        )
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = config.bgDimAlpha.coerceIn(0.15f, 0.85f)))
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeCustomizerScreen(
    onCustomizationChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var config by remember { mutableStateOf(HomeCustomizationManager.loadConfig(context)) }
    var pureBlack by remember { mutableStateOf(SystemSettingsManager.isPureBlack(context)) }
    var hasCustomFile by remember { mutableStateOf(HomeCustomizationManager.hasCustomBackgroundFile(context)) }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    var showAppsPicker by remember { mutableStateOf(false) }
    var showProToolsPicker by remember { mutableStateOf(false) }
    var launchableApps by remember { mutableStateOf<List<InstalledAppSummary>>(emptyList()) }
    var appLabels by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    fun updateConfig(next: HomeCustomizationConfig) {
        config = next
        HomeCustomizationManager.saveConfig(context, next)
        onCustomizationChanged()
    }

    LaunchedEffect(hasCustomFile) {
        if (hasCustomFile) {
            previewBitmap = withContext(Dispatchers.IO) {
                HomeCustomizationManager.loadCustomBackgroundBitmap(context)?.asImageBitmap()
            }
        } else {
            previewBitmap = null
        }
    }

    LaunchedEffect(config.pinnedAppPackages) {
        if (config.pinnedAppPackages.isNotEmpty()) {
            val pm = context.packageManager
            appLabels = withContext(Dispatchers.IO) {
                config.pinnedAppPackages.associateWith { pkg ->
                    runCatching {
                        val ai = pm.getApplicationInfo(pkg, 0)
                        pm.getApplicationLabel(ai).toString()
                    }.getOrDefault(pkg.substringAfterLast('.'))
                }
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    HomeCustomizationManager.saveCustomBackground(context, uri)
                }
                if (ok) {
                    hasCustomFile = true
                    previewBitmap = withContext(Dispatchers.IO) {
                        HomeCustomizationManager.loadCustomBackgroundBitmap(context)?.asImageBitmap()
                    }
                    config = HomeCustomizationManager.loadConfig(context)
                    onCustomizationChanged()
                    Toast.makeText(
                        context,
                        AppLocaleManager.tr(context, "Fondo personalizado aplicado", "Custom wallpaper applied"),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        AppLocaleManager.tr(context, "No se pudo leer esa imagen", "Could not read selected image"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Personalizar Inicio y Tema", "Customize Home & Theme"),
                subtitle = tr(
                    "Elige fondo de galería o degradado, paletas de colores, qué apps aparecen en el Inicio y el orden de cada bloque.",
                    "Pick a gallery wallpaper or gradient, color palettes, which installed apps appear on Home, and section order."
                ),
                icon = Icons.Filled.Palette,
                accent = CategoryAccents.SystemUi
            )
        }

        // 1. Wallpaper & Background card
        item {
            val cs = MaterialTheme.colorScheme
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Image, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                        Text(tr("Fondo de pantalla", "Background & Wallpaper"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    // Live mini preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(cs.surfaceContainerLow)
                            .border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    ) {
                        CustomBackgroundLayer(config = config, customBitmap = previewBitmap)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainer.copy(
                                alpha = if (config.bgPreset != HomeBgPreset.NONE) config.cardOpacity else 1f
                            ),
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth(0.84f)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = config.customHeaderTitle.ifBlank { tr("Vista previa de Inicio", "Home Preview") },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${config.palette.label(es)} · ${config.bgPreset.label(es)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Image, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Elegir imagen", "Pick Image"), maxLines = 1, softWrap = false)
                        }
                        if (config.bgPreset != HomeBgPreset.NONE || hasCustomFile) {
                            OutlinedButton(
                                onClick = {
                                    HomeCustomizationManager.clearCustomBackground(context)
                                    hasCustomFile = false
                                    previewBitmap = null
                                    updateConfig(config.copy(bgPreset = HomeBgPreset.NONE))
                                }
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = tr("Quitar", "Clear"), modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Gradient / preset swatches
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val presets = HomeBgPreset.entries.filter {
                            it != HomeBgPreset.CUSTOM_IMAGE || hasCustomFile
                        }
                        presets.forEach { preset ->
                            val selected = config.bgPreset == preset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { updateConfig(config.copy(bgPreset = preset)) }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .then(
                                            when {
                                                preset == HomeBgPreset.CUSTOM_IMAGE && previewBitmap != null ->
                                                    Modifier
                                                preset == HomeBgPreset.NONE ->
                                                    Modifier.background(cs.surfaceContainerHighest)
                                                else ->
                                                    Modifier.background(
                                                        Brush.linearGradient(
                                                            listOf(Color(preset.startHex), Color(preset.endHex))
                                                        )
                                                    )
                                            }
                                        )
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (preset == HomeBgPreset.CUSTOM_IMAGE && previewBitmap != null) {
                                        Image(
                                            bitmap = previewBitmap!!,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = preset.label(es),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(66.dp)
                                )
                            }
                        }
                    }

                    // Dimming & Card opacity sliders
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr("Oscurecimiento del fondo", "Background Dim"), style = MaterialTheme.typography.bodySmall)
                            Text("${(config.bgDimAlpha * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = config.bgDimAlpha,
                            onValueChange = { updateConfig(config.copy(bgDimAlpha = it.coerceIn(0.15f, 0.85f))) },
                            valueRange = 0.15f..0.85f
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr("Opacidad de tarjetas", "Card Opacity"), style = MaterialTheme.typography.bodySmall)
                            Text("${(config.cardOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = config.cardOpacity,
                            onValueChange = { updateConfig(config.copy(cardOpacity = it.coerceIn(0.55f, 1.0f))) },
                            valueRange = 0.55f..1.0f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(tr("Aplicar fondo en toda la app", "Apply Wallpaper App-Wide"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                tr("Si está apagado, solo se muestra en la pestaña Inicio.", "When off, shown only on the Home tab."),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.applyBgAppWide,
                            onCheckedChange = { updateConfig(config.copy(applyBgAppWide = it)) }
                        )
                    }
                }
            }
        }

        // 2. Color Palettes & Header Title
        item {
            val cs = MaterialTheme.colorScheme
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                        Text(tr("Paleta de colores y estilo", "Color Palette & Style"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemePalette.entries.forEach { pal ->
                            val selected = config.palette == pal
                            Surface(
                                onClick = { updateConfig(config.copy(palette = pal)) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(pal.previewColorHex)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(11.dp))
                                        }
                                    }
                                    Text(
                                        text = pal.label(es),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(tr("Negro puro AMOLED", "Pure Black AMOLED"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(tr("Fondo #000000 para ahorro OLED.", "#000000 background for OLED savings."), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        Switch(
                            checked = pureBlack,
                            onCheckedChange = {
                                pureBlack = it
                                SystemSettingsManager.setPureBlack(context, it)
                                onCustomizationChanged()
                            }
                        )
                    }

                    OutlinedTextField(
                        value = config.customHeaderTitle,
                        onValueChange = { updateConfig(config.copy(customHeaderTitle = it.take(40))) },
                        label = { Text(tr("Título personalizado del Inicio", "Custom Home Header Title")) },
                        placeholder = { Text(tr("Ej. Mi DroidForge, Modo Gamer…", "e.g. My DroidForge, Gaming Rig…")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 3. Pinned Installed Apps Launcher
        item {
            val cs = MaterialTheme.colorScheme
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Apps, null, tint = CategoryAccents.Apps, modifier = Modifier.size(20.dp))
                        Text(
                            tr("Apps fijadas en Inicio (${config.pinnedAppPackages.size}/${HomeCustomizationManager.MAX_PINNED_APPS})", "Pinned Apps on Home (${config.pinnedAppPackages.size}/${HomeCustomizationManager.MAX_PINNED_APPS})"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        tr(
                            "Elige las apps instaladas en tu teléfono que quieres abrir directo desde la pantalla de Inicio.",
                            "Select installed apps on your phone to launch straight from the Home tab."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )

                    if (config.pinnedAppPackages.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            config.pinnedAppPackages.forEach { pkg ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cs.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AppIconView(packageName = pkg, size = 24.dp)
                                        Text(
                                            text = appLabels[pkg] ?: pkg.substringAfterLast('.'),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(
                                            onClick = {
                                                updateConfig(
                                                    config.copy(
                                                        pinnedAppPackages = HomeCustomizationManager.togglePinnedApp(config.pinnedAppPackages, pkg)
                                                    )
                                                )
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = tr("Quitar", "Remove"), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            showAppsPicker = true
                            if (launchableApps.isEmpty()) {
                                scope.launch {
                                    launchableApps = withContext(Dispatchers.IO) {
                                        HomeCustomizationManager.listLaunchableApps(context)
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Elegir apps del teléfono", "Pick Phone Apps"))
                    }
                }
            }
        }

        // 4. Reorderable Home Sections + Custom Pro Shortcuts
        item {
            val cs = MaterialTheme.colorScheme
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.ViewAgenda, null, tint = CategoryAccents.Device, modifier = Modifier.size(20.dp))
                        Text(tr("Orden y bloques del Inicio", "Home Layout & Sections"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    val ordered = HomeCustomizationManager.normalizeSectionOrder(config.sectionOrder)
                    ordered.forEachIndexed { idx, section ->
                        val visible = section !in config.hiddenSections
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(cs.surfaceContainerHigh.copy(alpha = if (visible) 1f else 0.45f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = section.label(es),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                enabled = idx > 0,
                                onClick = { updateConfig(config.copy(sectionOrder = HomeCustomizationManager.moveSection(ordered, section, -1))) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr("Subir", "Move up"))
                            }
                            IconButton(
                                enabled = idx < ordered.lastIndex,
                                onClick = { updateConfig(config.copy(sectionOrder = HomeCustomizationManager.moveSection(ordered, section, 1))) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr("Bajar", "Move down"))
                            }
                            Switch(
                                checked = visible,
                                onCheckedChange = { show ->
                                    val nextHidden = if (show) config.hiddenSections - section else config.hiddenSections + section
                                    updateConfig(config.copy(hiddenSections = nextHidden))
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.25f))

                    OutlinedButton(
                        onClick = { showProToolsPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr("Elegir herramientas Pro en Inicio (${config.proToolRouteNames.size})", "Pick Pro Tool Cards (${config.proToolRouteNames.size})"))
                    }

                    OutlinedButton(
                        onClick = {
                            HomeCustomizationManager.resetConfig(context)
                            SystemSettingsManager.setPureBlack(context, false)
                            pureBlack = false
                            hasCustomFile = false
                            previewBitmap = null
                            config = HomeCustomizationManager.loadConfig(context)
                            onCustomizationChanged()
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr(context, "Inicio y tema restablecidos", "Home & theme reset to default"),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.RestartAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Restablecer todo por defecto", "Reset All to Default"))
                    }
                }
            }
        }
    }

    if (showAppsPicker) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(launchableApps, search) {
            launchableApps.filter {
                search.isBlank() || it.label.contains(search, true) || it.packageName.contains(search, true)
            }
        }
        AlertDialog(
            onDismissRequest = { showAppsPicker = false },
            title = { Text(tr("Elegir apps para el Inicio", "Pick Apps for Home")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        placeholder = { Text(tr("Buscar app…", "Search app…")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(340.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            val checked = app.packageName in config.pinnedAppPackages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = HomeCustomizationManager.togglePinnedApp(config.pinnedAppPackages, app.packageName)
                                        updateConfig(config.copy(pinnedAppPackages = next))
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AppIconView(packageName = app.packageName, size = 34.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        val next = HomeCustomizationManager.togglePinnedApp(config.pinnedAppPackages, app.packageName)
                                        updateConfig(config.copy(pinnedAppPackages = next))
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppsPicker = false }) { Text(tr("Listo", "Done")) }
            }
        )
    }

    if (showProToolsPicker) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search, es) {
            ToolRoute.entries.filter {
                search.isBlank() || it.title(es).contains(search, true) || it.subtitle(es).contains(search, true)
            }
        }
        AlertDialog(
            onDismissRequest = { showProToolsPicker = false },
            title = { Text(tr("Herramientas Pro en Inicio", "Pro Tool Cards on Home")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        leadingIcon = { Icon(Icons.Filled.Search, null) },
                        placeholder = { Text(tr("Buscar herramienta…", "Search tool…")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(340.dp)) {
                        items(filtered, key = { it.name }) { tool ->
                            val checked = tool.name in config.proToolRouteNames
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val cur = config.proToolRouteNames.toMutableList()
                                        if (checked) {
                                            cur.remove(tool.name)
                                        } else if (cur.size < HomeCustomizationManager.MAX_PRO_ROUTES) {
                                            cur.add(tool.name)
                                        }
                                        updateConfig(config.copy(proToolRouteNames = cur))
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(tool.icon, null, tint = tool.category.accent, modifier = Modifier.size(22.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(tool.title(es), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(tool.category.title(es), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        val cur = config.proToolRouteNames.toMutableList()
                                        if (checked) {
                                            cur.remove(tool.name)
                                        } else if (cur.size < HomeCustomizationManager.MAX_PRO_ROUTES) {
                                            cur.add(tool.name)
                                        }
                                        updateConfig(config.copy(proToolRouteNames = cur))
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProToolsPicker = false }) { Text(tr("Listo", "Done")) }
            }
        )
    }
}
