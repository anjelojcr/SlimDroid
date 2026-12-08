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
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.tools.MonetPaletteStyle
import dev.anjelojcr.slimdroid.tools.PerAppWidthManager
import dev.anjelojcr.slimdroid.tools.RefreshRateManager
import dev.anjelojcr.slimdroid.tools.StatusBarIconsManager
import dev.anjelojcr.slimdroid.tools.SystemColorsManager
import dev.anjelojcr.slimdroid.tools.SystemDarkMode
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Display Refresh Rate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Active: ${activeRate.toInt()} Hz · Min: ${minRate?.toInt() ?: "Auto"} · Peak: ${peakRate?.toInt() ?: "Auto"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("Lock Both (Min & Peak)", style = MaterialTheme.typography.labelLarge)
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
                                        Toast.makeText(context, if (ok) "Locked to ${hz.toInt()} Hz" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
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
                            Toast.makeText(context, if (ok) "Reset to Adaptive" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Reset to Adaptive") }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Per-App Refresh Rate Rules", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Applied automatically when Auto-Actions Foreground Watcher is active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pkgInput,
                        onValueChange = { pkgInput = it },
                        label = { Text("Package name (e.g. com.google.android.youtube)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                    ) { Text("Add Rule") }
                }
            }
        }

        items(perAppRules.entries.toList(), key = { it.key }) { (pkg, hz) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(pkg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("${hz.toInt()} Hz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                        RefreshRateManager.setPerAppRule(context, pkg, null)
                        perAppRules = RefreshRateManager.getPerAppRules(context)
                    }) { Icon(Icons.Filled.Delete, contentDescription = "Remove") }
                }
            }
        }
    }
}

@Composable
fun PerAppWidthScreen() {
    val context = LocalContext.current
    var rules by remember { mutableStateOf(PerAppWidthManager.getRules(context)) }
    var pkg by remember { mutableStateOf("") }
    var widthStr by remember { mutableStateOf("450") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Per-App Display Width (DPI)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Automatically adjusts smallest width (dp) when launching specific apps (requires Foreground Watcher).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pkg,
                        onValueChange = { pkg = it },
                        label = { Text("Package name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = widthStr,
                        onValueChange = { widthStr = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Smallest Width (320–1024 dp)") },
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
                    ) { Text("Save Per-App Width") }
                }
            }
        }

        items(rules.entries.toList(), key = { it.key }) { (p, dpVal) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(p, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("${dpVal} dp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                        PerAppWidthManager.setRule(context, p, null)
                        rules = PerAppWidthManager.getRules(context)
                    }) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                }
            }
        }
    }
}

@Composable
fun StatusBarIconsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hidden by remember { mutableStateOf(StatusBarIconsManager.getHiddenSlots(context)) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(query) {
        StatusBarIconsManager.allSlots.filter {
            query.isBlank() || it.label.contains(query, true) || it.key.contains(query, true)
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
                    "Toggle any status bar icon slot (icon_blacklist). Hidden icons disappear immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { StatusBarIconsManager.showAll(context) }
                            if (ok) hidden = emptySet()
                            Toast.makeText(context, if (ok) "All icons shown" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Show All") }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { StatusBarIconsManager.hideAll(context) }
                            if (ok) hidden = StatusBarIconsManager.allSlots.map { it.key }.toSet()
                            Toast.makeText(context, if (ok) "All icons hidden" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Hide All") }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text("Search icon slot…") },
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
                    Column(Modifier.weight(1f)) {
                        Text(slot.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(slot.key, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        if (isHidden) "Hidden" else "Visible",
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
                                else Toast.makeText(context, "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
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
                    Text("Monet System Palette (Android 12+)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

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
                        label = { Text("Custom Hex RGB (e.g. 38BDF8)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Palette Style", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        MonetPaletteStyle.entries.forEach { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { selectedStyle = style },
                                label = { Text(style.label) }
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
                                    Toast.makeText(context, if (ok) "Applied Monet palette" else "Invalid hex or requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Apply Palette") }
                        OutlinedButton(onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { SystemColorsManager.restoreBaseline(context) }
                                Toast.makeText(context, if (ok) "Restored original palette" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                            }
                        }) { Text("Restore") }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("System Contrast & Dark Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Contrast Level: ${String.format("%.2f", contrast)}", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = contrast,
                        onValueChange = { contrast = it },
                        valueRange = -1f..1f
                    )
                    OutlinedButton(onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { SystemColorsManager.applyContrast(context, contrast) }
                            Toast.makeText(context, if (ok) "Contrast applied" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Apply Contrast") }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SystemDarkMode.entries.forEach { mode ->
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { SystemColorsManager.applyDarkMode(mode) }
                                    Toast.makeText(context, if (ok) "Dark mode: ${mode.label}" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                                }
                            }) { Text(mode.label) }
                        }
                    }
                }
            }
        }
    }
}
