package dev.anjelojcr.slimdroid.ui.screens

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.service.BatteryAlertService
import dev.anjelojcr.slimdroid.tools.AlarmRevealer
import dev.anjelojcr.slimdroid.tools.AlarmSource
import dev.anjelojcr.slimdroid.tools.BatteryAlertPrefs
import dev.anjelojcr.slimdroid.tools.BatteryHealthManager
import dev.anjelojcr.slimdroid.tools.BatteryTweaksManager
import dev.anjelojcr.slimdroid.tools.DozeWhitelistEntry
import dev.anjelojcr.slimdroid.tools.DozeWhitelistManager
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatteryTweaksScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var currentDoze by remember { mutableStateOf(BatteryTweaksManager.getDeviceIdleConstants(context)) }
    var currentSaver by remember { mutableStateOf(BatteryTweaksManager.getBatterySaverConstants(context)) }
    var policyStates by remember {
        mutableStateOf(BatteryTweaksManager.policyItems.associate { it.key to BatteryTweaksManager.readPolicy(context, it) })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Perfiles Doze (device_idle_constants)", "Doze Presets (device_idle_constants)"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BatteryTweaksManager.dozePresets.forEach { preset ->
                            FilterChip(
                                selected = currentDoze == preset.constants,
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { BatteryTweaksManager.applyDozePreset(context, preset) }
                                        if (ok) currentDoze = preset.constants
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Aplicado: ${preset.displayName(true)}", "Applied ${preset.name}")
                                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                label = { Text(preset.displayName(es)) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { BatteryTweaksManager.forceIdle(true) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Doze profundo forzado", "Forced Deep Doze")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text(tr("Forzar Doze", "Force Doze"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { BatteryTweaksManager.forceIdle(false) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Doze restaurado", "Unforced Doze")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text(tr("Liberar Doze", "Unforce Doze"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Perfiles de ahorro de batería", "Battery Saver Presets"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BatteryTweaksManager.saverPresets.forEach { preset ->
                            FilterChip(
                                selected = currentSaver == preset.constants,
                                onClick = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { BatteryTweaksManager.applySaverPreset(context, preset) }
                                        if (ok) currentSaver = preset.constants
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Aplicado: ${preset.displayName(true)}", "Applied ${preset.name}")
                                            else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                label = { Text(preset.displayName(es)) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { BatteryTweaksManager.setFixedPerformanceMode(true) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Rendimiento fijo ACTIVO", "Fixed Performance ON")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text(tr("Rend. Fijo ON", "Fixed Perf ON"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { BatteryTweaksManager.setFixedPerformanceMode(false) }
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Rendimiento fijo APAGADO", "Fixed Performance OFF")
                                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text(tr("Rend. Fijo OFF", "Fixed Perf OFF"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }

        items(BatteryTweaksManager.policyItems, key = { it.key }) { item ->
            val checked = policyStates[item.key] == true
            ToggleRow(item.displayLabel(es), "${item.displayDesc(es)} (${item.key})", checked) { v ->
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { BatteryTweaksManager.writePolicy(context, item, v) }
                    if (ok) policyStates = policyStates + (item.key to v)
                    Toast.makeText(
                        context,
                        if (ok) AppLocaleManager.tr(context, "${item.displayLabel(true)} actualizado", "${item.label} updated")
                        else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}

@Composable
fun BatteryHealthScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var snap by remember { mutableStateOf(BatteryHealthManager.read(context)) }
    var alertEnabled by remember { mutableStateOf(BatteryAlertPrefs.isEnabled(context)) }
    var lowPct by remember { mutableIntStateOf(BatteryAlertPrefs.getLowThreshold(context)) }
    var highPct by remember { mutableIntStateOf(BatteryAlertPrefs.getHighThreshold(context)) }

    LaunchedEffect(Unit) {
        snap = withContext(Dispatchers.IO) { BatteryHealthManager.read(context) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            tr("Diagnóstico de batería", "Battery Diagnostics"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        OutlinedButton(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = {
                                scope.launch { snap = withContext(Dispatchers.IO) { BatteryHealthManager.read(context) } }
                            }
                        ) { Text(tr("Actualizar", "Refresh"), maxLines = 1, softWrap = false) }
                    }
                    MetricLine(tr("Nivel de carga", "Charge Level"), "${snap.levelPct}% (${snap.statusText})")
                    MetricLine(tr("Salud de batería", "Battery Health"), snap.healthText)
                    MetricLine(tr("Temperatura", "Temperature"), "${String.format("%.1f", snap.tempCelsius)} °C")
                    MetricLine(tr("Voltaje", "Voltage"), "${snap.voltageMv} mV")
                    MetricLine(tr("Corriente", "Current Flow"), "${String.format("%.0f", snap.currentMa)} mA")
                    snap.chargeCounterMah?.let { MetricLine(tr("Contador de carga", "Charge Counter"), "$it mAh") }
                    snap.cycleCount?.let { MetricLine(tr("Ciclos de carga", "Charge Cycles"), "$it") }
                    MetricLine(tr("Tecnología", "Technology"), snap.technology)
                    MetricLine(tr("Estado Deep Doze", "Deep Doze State"), snap.dozeState)
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(tr("Alertas de carga baja y máxima", "Charge Limit & Low Battery Alerts"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                tr("Notifica cuando la batería alcanza el límite bajo o alto configurado.", "Notifies when battery hits low or high charge threshold."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = alertEnabled,
                            onCheckedChange = { enable ->
                                alertEnabled = enable
                                BatteryAlertPrefs.setEnabled(context, enable)
                                val svc = Intent(context, BatteryAlertService::class.java)
                                if (enable) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(svc)
                                    else context.startService(svc)
                                } else {
                                    context.stopService(svc)
                                }
                            }
                        )
                    }
                    Text(tr("Alerta batería baja: $lowPct%", "Low alert: $lowPct%"))
                    Slider(
                        value = lowPct.toFloat(),
                        onValueChange = {
                            lowPct = it.roundToInt()
                            BatteryAlertPrefs.setLowThreshold(context, lowPct)
                        },
                        valueRange = 5f..50f
                    )
                    Text(tr("Alerta carga alta: $highPct%", "High charge alert: $highPct%"))
                    Slider(
                        value = highPct.toFloat(),
                        onValueChange = {
                            highPct = it.roundToInt()
                            BatteryAlertPrefs.setHighThreshold(context, highPct)
                        },
                        valueRange = 60f..100f
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun DozeWhitelistScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<DozeWhitelistEntry>>(emptyList()) }
    var pkgInput by remember { mutableStateOf("") }

    suspend fun refresh() {
        entries = withContext(Dispatchers.IO) { DozeWhitelistManager.getWhitelist() }
    }

    LaunchedEffect(Unit) { refresh() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Lista blanca de optimización Doze", "Doze Battery Optimization Whitelist"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = pkgInput,
                        onValueChange = { pkgInput = it },
                        label = { Text(tr("Agregar paquete a la lista blanca Doze", "Add package to Doze whitelist")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = pkgInput.isNotBlank(),
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { DozeWhitelistManager.add(pkgInput.trim()) }
                                if (ok) { pkgInput = ""; refresh() }
                                Toast.makeText(
                                    context,
                                    if (ok) AppLocaleManager.tr(context, "Agregado a la lista blanca Doze", "Added to Doze whitelist")
                                    else AppLocaleManager.tr(context, "Requiere Shizuku o Root", "Requires Shizuku/Root"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) { Text(tr("Agregar paquete", "Whitelist Package")) }
                }
            }
        }

        items(entries, key = { "${it.source}:${it.packageName}" }) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(item.packageName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        StatusPill(item.source, if (item.isUserAdded) StatusTone.INFO else StatusTone.WARNING)
                    }
                    if (item.isUserAdded) {
                        IconButton(onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { DozeWhitelistManager.remove(item.packageName) }
                                if (ok) refresh()
                            }
                        }) { Icon(Icons.Filled.Delete, contentDescription = tr("Quitar", "Remove")) }
                    }
                }
            }
        }
    }
}

@Composable
fun AlarmRevealerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var alarms by remember { mutableStateOf<List<AlarmSource>>(emptyList()) }

    LaunchedEffect(Unit) {
        alarms = withContext(Dispatchers.IO) { AlarmRevealer.getScheduledAlarms(context) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("Alarmas y despertares", "Scheduled Alarms"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                OutlinedButton(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = {
                        scope.launch { alarms = withContext(Dispatchers.IO) { AlarmRevealer.getScheduledAlarms(context) } }
                    }
                ) { Text(tr("Escanear", "Scan"), maxLines = 1, softWrap = false) }
            }
        }
        if (alarms.isEmpty()) {
            item { Text(tr("No se detectaron alarmas programadas.", "No scheduled alarm clocks detected."), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(alarms) { alarm ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(alarm.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(alarm.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        alarm.triggerTimeMs?.let { ts ->
                            Text(tr("Disparo: ${DateFormat.getDateTimeInstance().format(Date(ts))}", "Trigger: ${DateFormat.getDateTimeInstance().format(Date(ts))}"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(alarm.detail, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
