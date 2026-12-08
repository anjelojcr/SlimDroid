package dev.anjelojcr.slimdroid.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AnimationPreset
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.core.WidthPreset
import dev.anjelojcr.slimdroid.tools.AlwaysOnDisplayManager
import dev.anjelojcr.slimdroid.tools.CaffeineManager
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.MemoryBooster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var windowScale by remember { mutableFloatStateOf(SystemSettingsManager.getWindowScale(context)) }
    var transitionScale by remember { mutableFloatStateOf(SystemSettingsManager.getTransitionScale(context)) }
    var animatorScale by remember { mutableFloatStateOf(SystemSettingsManager.getAnimatorScale(context)) }
    var animPresets by remember { mutableStateOf(SystemSettingsManager.getAnimationPresets(context)) }
    var showSaveAnimDialog by remember { mutableStateOf(false) }

    var widthDp by remember { mutableIntStateOf(SystemSettingsManager.getCurrentSmallestWidthDp(context)) }
    var widthInput by remember { mutableStateOf(widthDp.toString()) }
    var widthPresets by remember { mutableStateOf(SystemSettingsManager.getWidthPresets(context)) }
    var showSaveWidthDialog by remember { mutableStateOf(false) }

    var aodEnabled by remember { mutableStateOf(AlwaysOnDisplayManager.isEnabled(context)) }
    var caffeineActive by remember { mutableStateOf(CaffeineManager.isActive()) }

    fun applyScales(w: Float, t: Float, a: Float) {
        windowScale = w; transitionScale = t; animatorScale = a
        scope.launch {
            val ok = withContext(Dispatchers.IO) { SystemSettingsManager.applyAllScales(context, w, t, a) }
            Toast.makeText(
                context,
                if (ok) "Applied scales: ${fmt(w)}x / ${fmt(t)}x / ${fmt(a)}x"
                else "Requires Shizuku, Root, or WRITE_SECURE_SETTINGS",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick System Actions Strip
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Quick Controls",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = caffeineActive,
                            onClick = { caffeineActive = CaffeineManager.toggle(context) },
                            label = { Text(if (caffeineActive) "Caffeine ON" else "Caffeine") },
                            leadingIcon = { Icon(Icons.Filled.Coffee, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = aodEnabled,
                            onClick = {
                                val next = !aodEnabled
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { AlwaysOnDisplayManager.setEnabled(context, next) }
                                    if (ok) aodEnabled = next
                                    Toast.makeText(context, if (ok) "AOD ${if (next) "enabled" else "disabled"}" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                                }
                            },
                            label = { Text("AOD") },
                            leadingIcon = { Icon(Icons.Filled.Brightness6, null, Modifier.size(16.dp)) }
                        )
                        AssistChip(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { MemoryBooster.boost() }
                                    Toast.makeText(context, if (ok) "RAM boosted & caches trimmed" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                                }
                            },
                            label = { Text("Boost RAM") },
                            leadingIcon = { Icon(Icons.Filled.Bolt, null, Modifier.size(16.dp)) }
                        )
                        AssistChip(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { DeveloperOptionsManager.restartSystemUi() }
                                    Toast.makeText(context, if (ok) "Restarting SystemUI…" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                                }
                            },
                            label = { Text("Restart SystemUI") },
                            leadingIcon = { Icon(Icons.Filled.RestartAlt, null, Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }

        // Animation Scales Card
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Animation Scales",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { applyScales(1f, 1f, 1f) }) {
                            Text("Reset 1.0x")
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

                    ScaleSliderRow("Window Animation", windowScale) { windowScale = it }
                    ScaleSliderRow("Transition Animation", transitionScale) { transitionScale = it }
                    ScaleSliderRow("Animator Duration", animatorScale) { animatorScale = it }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { applyScales(windowScale, transitionScale, animatorScale) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Apply Scales")
                        }
                        OutlinedButton(onClick = { showSaveAnimDialog = true }) {
                            Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Preset")
                        }
                    }

                    Text(
                        text = "Saved Presets",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    animPresets.forEach { preset ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "W:${fmt(preset.windowScale)}x · T:${fmt(preset.transitionScale)}x · A:${fmt(preset.animatorScale)}x",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                applyScales(preset.windowScale, preset.transitionScale, preset.animatorScale)
                            }) { Text("Apply") }
                            IconButton(onClick = {
                                animPresets = animPresets.filterNot { it.id == preset.id }
                                SystemSettingsManager.saveAnimationPresets(context, animPresets)
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Display Density & Smallest Width Card
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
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
                        Column {
                            Text(
                                text = "Display Width (DPI)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Current: ${SystemSettingsManager.getCurrentSmallestWidthDp(context)}dp · ${currentDpi}dpi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { SystemSettingsManager.resetDensity() }
                                Toast.makeText(context, if (ok) "Display density reset" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset")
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
                            label = { Text("Smallest Width (320–1024 dp)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val target = widthInput.toIntOrNull()
                                ?.coerceIn(SystemSettingsManager.MIN_SMALLEST_WIDTH, SystemSettingsManager.MAX_SMALLEST_WIDTH)
                                ?: widthDp
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { SystemSettingsManager.applySmallestWidth(context, target) }
                                Toast.makeText(context, if (ok) "Applied ${target}dp" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Text("Apply")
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
                                        Toast.makeText(context, if (ok) "Applied ${preset.name}" else "Requires Shizuku/Root", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                label = { Text(preset.name) }
                            )
                        }
                        AssistChip(
                            onClick = { showSaveWidthDialog = true },
                            label = { Text("+ Save") }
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
            title = { Text("Save Animation Preset") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset name") },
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
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveAnimDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSaveWidthDialog) {
        var name by remember { mutableStateOf("${widthDp}dp") }
        AlertDialog(
            onDismissRequest = { showSaveWidthDialog = false },
            title = { Text("Save Width Preset") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset label") },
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
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveWidthDialog = false }) { Text("Cancel") } }
        )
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
