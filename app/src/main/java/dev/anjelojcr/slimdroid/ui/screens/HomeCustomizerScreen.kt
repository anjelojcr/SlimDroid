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
import androidx.compose.material.icons.filled.Check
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
import dev.anjelojcr.slimdroid.tools.ThemePalette
import dev.anjelojcr.slimdroid.ui.ToolRoute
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

@Composable
fun HomeCustomizerScreen(
    onCustomizationChanged: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Personalización, Fondos y Paletas", "Appearance, Wallpapers & Palettes"),
                subtitle = tr(
                    "Elige entre 5 fondos de ejemplo o tu propia foto, paletas de colores y el orden de los bloques de Inicio.",
                    "Pick from 5 sample wallpapers or your own photo, color palettes, and Home section order."
                ),
                icon = Icons.Filled.Palette,
                accent = CategoryAccents.SystemUi
            )
        }
        item {
            HomeCustomizationSectionContent(onCustomizationChanged = onCustomizationChanged)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeCustomizationSectionContent(
    onCustomizationChanged: () -> Unit,
    isPreview: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var config by remember {
        mutableStateOf(if (isPreview) HomeCustomizationConfig() else HomeCustomizationManager.loadConfig(context))
    }
    var pureBlack by remember {
        mutableStateOf(if (isPreview) false else SystemSettingsManager.isPureBlack(context))
    }
    var hasCustomFile by remember {
        mutableStateOf(if (isPreview) false else HomeCustomizationManager.hasCustomBackgroundFile(context))
    }
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var showProToolsPicker by remember { mutableStateOf(false) }

    fun updateConfig(next: HomeCustomizationConfig) {
        config = next
        if (!isPreview) HomeCustomizationManager.saveConfig(context, next)
        onCustomizationChanged()
    }

    LaunchedEffect(hasCustomFile) {
        if (!isPreview && hasCustomFile) {
            previewBitmap = withContext(Dispatchers.IO) {
                HomeCustomizationManager.loadCustomBackgroundBitmap(context)?.asImageBitmap()
            }
        } else {
            previewBitmap = null
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !isPreview) {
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

    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Wallpaper & 5 Sample Backgrounds
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Image, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                    Text(
                        tr("Fondos (5 ejemplos + tu galería)", "Wallpapers (5 samples + gallery)"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Live mini preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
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
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                        Text(tr("Elegir foto", "Pick Photo"), maxLines = 1, softWrap = false)
                    }
                    if (config.bgPreset != HomeBgPreset.NONE || hasCustomFile) {
                        OutlinedButton(
                            onClick = {
                                if (!isPreview) HomeCustomizationManager.clearCustomBackground(context)
                                hasCustomFile = false
                                previewBitmap = null
                                updateConfig(config.copy(bgPreset = HomeBgPreset.NONE))
                            }
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = tr("Quitar", "Clear"), modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // 5 example backgrounds + Default Theme (+ Custom Image if saved)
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
                                    .width(74.dp)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .then(
                                        when {
                                            preset == HomeBgPreset.CUSTOM_IMAGE && previewBitmap != null -> Modifier
                                            preset == HomeBgPreset.NONE -> Modifier.background(cs.surfaceContainerHighest)
                                            else -> Modifier.background(
                                                Brush.linearGradient(
                                                    listOf(Color(preset.startHex), Color(preset.endHex))
                                                )
                                            )
                                        }
                                    )
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(14.dp)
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
                                modifier = Modifier.width(78.dp)
                            )
                        }
                    }
                }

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
                            tr("Si está apagado, solo se ve en Inicio.", "When off, shown only on the Home tab."),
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

        // 2. Color Palettes, AMOLED & Custom Header Title
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Palette, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                    Text(tr("Paletas de colores", "Color Palettes"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                            if (!isPreview) SystemSettingsManager.setPureBlack(context, it)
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

        // 3. Reorderable Home Sections & Pro Tool Cards
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.30f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.ViewAgenda, null, tint = CategoryAccents.Device, modifier = Modifier.size(20.dp))
                    Text(tr("Bloques y orden del Inicio", "Home Layout & Sections"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                        Text(
                            text = section.label(es),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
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
                        if (!isPreview) {
                            HomeCustomizationManager.resetConfig(context)
                            SystemSettingsManager.setPureBlack(context, false)
                            config = HomeCustomizationManager.loadConfig(context)
                        } else {
                            config = HomeCustomizationConfig()
                        }
                        pureBlack = false
                        hasCustomFile = false
                        previewBitmap = null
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
                                        if (checked) cur.remove(tool.name)
                                        else if (cur.size < HomeCustomizationManager.MAX_PRO_ROUTES) cur.add(tool.name)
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
                                        if (checked) cur.remove(tool.name)
                                        else if (cur.size < HomeCustomizationManager.MAX_PRO_ROUTES) cur.add(tool.name)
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
