package dev.anjelojcr.slimdroid.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.MonetPaletteStyle
import dev.anjelojcr.slimdroid.tools.PerAppWidthManager
import dev.anjelojcr.slimdroid.tools.RefreshRateManager
import dev.anjelojcr.slimdroid.tools.StatusBarIconsManager
import dev.anjelojcr.slimdroid.tools.SystemColorsManager
import dev.anjelojcr.slimdroid.tools.SystemDarkMode
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.AppPickerDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RefreshRateScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val supported = remember { RefreshRateManager.getSupportedRates(context) }
    var activeRate by remember { mutableFloatStateOf(RefreshRateManager.getActiveRate(context)) }
    var minRate by remember { mutableStateOf(RefreshRateManager.getMinRate(context)) }
    var peakRate by remember { mutableStateOf(RefreshRateManager.getPeakRate(context)) }
    var perAppRules by remember { mutableStateOf(RefreshRateManager.getPerAppRules(context)) }
    var pkgInput by remember { mutableStateOf("") }
    var selectedRuleHz by remember { mutableFloatStateOf(supported.maxOrNull() ?: 60f) }
    var showAppPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Tasa de refresco de pantalla", "Display Refresh Rate"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        tr(
                            "Activa: ${activeRate.toInt()} Hz · Mín: ${minRate?.toInt() ?: "Auto"} · Máx: ${peakRate?.toInt() ?: "Auto"}",
                            "Active: ${activeRate.toInt()} Hz · Min: ${minRate?.toInt() ?: "Auto"} · Peak: ${peakRate?.toInt() ?: "Auto"}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(tr("Fijar ambos (Mín y Máx)", "Lock Both (Min & Peak)"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        supported.forEach { hz ->
                            FilterChip(
                                selected = minRate?.toInt() == hz.toInt() && peakRate?.toInt() == hz.toInt(),
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { RefreshRateManager.applyRate(context, hz) }
                                        if (ok) {
                                            minRate = hz; peakRate = hz
                                            activeRate = RefreshRateManager.getActiveRate(context)
                                        }
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Fijado a ${hz.toInt()} Hz", "Locked to ${hz.toInt()} Hz")
                                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                label = { Text("${hz.toInt()} Hz") }
                            )
                        }
                    }

                    OutlinedButton(onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { RefreshRateManager.resetRates(context) }
                            if (ok) { minRate = null; peakRate = null }
                            Toast.makeText(
                                context,
                                if (ok) AppLocaleManager.tr(context, "Restablecido a modo adaptativo", "Reset to Adaptive")
                                else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }) { Text(tr("Restablecer a adaptativo", "Reset to Adaptive")) }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Reglas de Hz por aplicación", "Per-App Refresh Rate Rules"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        tr(
                            "Se aplica automáticamente cuando el Monitor de acciones en primer plano está activo.",
                            "Applied automatically when Auto-Actions Foreground Watcher is active."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = pkgInput,
                            onValueChange = { pkgInput = it },
                            label = { Text(tr("Paquete de app", "App package"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            onClick = { showAppPicker = true }
                        ) {
                            Icon(Icons.Filled.Apps, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Elegir", "Pick"), maxLines = 1, softWrap = false)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        supported.forEach { hz ->
                            FilterChip(
                                selected = selectedRuleHz.toInt() == hz.toInt(),
                                onClick = { selectedRuleHz = hz },
                                label = { Text("${hz.toInt()} Hz") }
                            )
                        }
                    }
                    Button(
                        enabled = pkgInput.isNotBlank(),
                        onClick = {
                            RefreshRateManager.setPerAppRule(context, pkgInput.trim(), selectedRuleHz)
                            perAppRules = RefreshRateManager.getPerAppRules(context)
                            pkgInput = ""
                        }
                    ) { Text(tr("Agregar regla", "Add Rule")) }
                }
            }
        }

        items(perAppRules.entries.toList(), key = { it.key }) { (pkg, hz) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppIconView(packageName = pkg, size = 34.dp)
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(pkg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${hz.toInt()} Hz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                        RefreshRateManager.setPerAppRule(context, pkg, null)
                        perAppRules = RefreshRateManager.getPerAppRules(context)
                    }) { Icon(Icons.Filled.Delete, contentDescription = tr("Eliminar", "Remove")) }
                }
            }
        }
    }

    if (showAppPicker) {
        AppPickerDialog(
            title = tr("Elegir app para Hz", "Pick App for Hz"),
            onDismiss = { showAppPicker = false },
            onPick = { app ->
                pkgInput = app.packageName
                showAppPicker = false
            }
        )
    }
}

@Composable
fun PerAppWidthScreen() {
    val context = LocalContext.current
    var rules by remember { mutableStateOf(PerAppWidthManager.getRules(context)) }
    var pkg by remember { mutableStateOf("") }
    var widthStr by remember { mutableStateOf("450") }
    var showAppPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Ancho de pantalla por app (DPI)", "Per-App Display Width (DPI)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        tr(
                            "Ajusta automáticamente el ancho mínimo (dp) al abrir apps específicas (requiere el Monitor en primer plano).",
                            "Automatically adjusts smallest width (dp) when launching specific apps (requires Foreground Watcher)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = pkg,
                            onValueChange = { pkg = it },
                            label = { Text(tr("Paquete de app", "App package"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            onClick = { showAppPicker = true }
                        ) {
                            Icon(Icons.Filled.Apps, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Elegir", "Pick"), maxLines = 1, softWrap = false)
                        }
                    }
                    OutlinedTextField(
                        value = widthStr,
                        onValueChange = { widthStr = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(tr("Ancho mínimo (320–1024 dp)", "Smallest Width (320–1024 dp)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = pkg.isNotBlank() && (widthStr.toIntOrNull() ?: 0) in 320..1024,
                        onClick = {
                            PerAppWidthManager.setRule(context, pkg.trim(), widthStr.toInt())
                            rules = PerAppWidthManager.getRules(context)
                            pkg = ""
                        }
                    ) { Text(tr("Guardar ancho por app", "Save Per-App Width")) }
                }
            }
        }

        items(rules.entries.toList(), key = { it.key }) { (p, dpVal) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppIconView(packageName = p, size = 34.dp)
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(p, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${dpVal} dp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                        PerAppWidthManager.setRule(context, p, null)
                        rules = PerAppWidthManager.getRules(context)
                    }) { Icon(Icons.Filled.Delete, contentDescription = tr("Eliminar", "Delete")) }
                }
            }
        }
    }

    if (showAppPicker) {
        AppPickerDialog(
            title = tr("Elegir app para DPI", "Pick App for DPI"),
            onDismiss = { showAppPicker = false },
            onPick = { app ->
                pkg = app.packageName
                showAppPicker = false
            }
        )
    }
}

@Composable
fun StatusBarIconsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()
    var hidden by remember { mutableStateOf(StatusBarIconsManager.getHiddenSlots(context)) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(query, es) {
        StatusBarIconsManager.allSlots.filter {
            query.isBlank() ||
                it.displayName(es).contains(query, true) ||
                it.label.contains(query, true) ||
                it.key.contains(query, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    tr(
                        "Activa u oculta cualquier icono de la barra de estado (icon_blacklist). Los cambios se aplican al instante.",
                        "Toggle any status bar icon slot (icon_blacklist). Hidden icons disappear immediately."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { StatusBarIconsManager.showAll(context) }
                                if (ok) hidden = emptySet()
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Todos los iconos visibles", "All icons shown")
                                    else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) { Text(tr("Mostrar todos", "Show All"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { StatusBarIconsManager.hideAll(context) }
                                if (ok) hidden = StatusBarIconsManager.allSlots.map { it.key }.toSet()
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Todos los iconos ocultos", "All icons hidden")
                                    else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) { Text(tr("Ocultar todos", "Hide All"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(tr("Buscar icono de barra…", "Search icon slot…")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        items(filtered, key = { it.key }) { slot ->
            val isHidden = slot.key in hidden
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(slot.displayName(es), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(slot.key, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        if (isHidden) tr("Oculto", "Hidden") else tr("Visible", "Visible"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHidden) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = !isHidden,
                        onCheckedChange = { visible ->
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    StatusBarIconsManager.setSlotHidden(context, slot.key, hidden = !visible)
                                }
                                if (ok) hidden = StatusBarIconsManager.getHiddenSlots(context)
                                else Toast.makeText(context, AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemColorsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var selectedHex by remember { mutableStateOf(SystemColorsManager.getCurrentHex(context) ?: "38BDF8") }
    var selectedStyle by remember { mutableStateOf(SystemColorsManager.getCurrentStyle(context)) }
    var contrast by remember { mutableFloatStateOf(SystemColorsManager.getContrast(context)) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("Paleta del sistema Monet (Android 12+)", "Monet System Palette (Android 12+)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SystemColorsManager.presetColors.forEach { (_, hex) ->
                            val parsed = runCatching { Color(android.graphics.Color.parseColor("#$hex")) }.getOrDefault(Color.Cyan)
                            val active = selectedHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(parsed)
                                    .then(
                                        if (active) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { selectedHex = hex }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = selectedHex,
                        onValueChange = { selectedHex = it.removePrefix("#").uppercase().take(6) },
                        label = { Text(tr("Hex RGB personalizado (ej. 38BDF8)", "Custom Hex RGB (e.g. 38BDF8)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(tr("Estilo de paleta", "Palette Style"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MonetPaletteStyle.entries.forEach { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { selectedStyle = style },
                                label = { Text(style.displayLabel(es)) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        SystemColorsManager.applyPalette(context, selectedHex, selectedStyle)
                                    }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Paleta Monet aplicada", "Applied Monet palette")
                                        else AppLocaleManager.tr(context, "Hex inválido o requiere Shizuku/Root", "Invalid hex or requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text(tr("Aplicar paleta", "Apply Palette"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { SystemColorsManager.restoreBaseline(context) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Paleta original restaurada", "Restored original palette")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        ) { Text(tr("Restaurar", "Restore"), maxLines = 1, softWrap = false) }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Contraste del sistema y modo oscuro", "System Contrast & Dark Mode"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(tr("Nivel de contraste: ${String.format("%.2f", contrast)}", "Contrast Level: ${String.format("%.2f", contrast)}"), style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = contrast,
                        onValueChange = { contrast = it },
                        valueRange = -1f..1f
                    )
                    OutlinedButton(onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { SystemColorsManager.applyContrast(context, contrast) }
                            Toast.makeText(
                                context,
                                if (ok) AppLocaleManager.tr(context, "Contraste aplicado", "Contrast applied")
                                else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }) { Text(tr("Aplicar contraste", "Apply Contrast")) }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SystemDarkMode.entries.forEach { mode ->
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { SystemColorsManager.applyDarkMode(mode) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Modo oscuro: ${mode.displayLabel(true)}", "Dark mode: ${mode.label}")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }) { Text(mode.displayLabel(es)) }
                        }
                    }
                }
            }
        }
    }
}
