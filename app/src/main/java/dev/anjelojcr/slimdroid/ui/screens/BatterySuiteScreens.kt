package dev.anjelojcr.slimdroid.ui.screens

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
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
import androidx.compose.ui.viewinterop.AndroidView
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
import dev.anjelojcr.slimdroid.ui.components.AppIconView
import dev.anjelojcr.slimdroid.ui.components.AppPickerDialog
import dev.anjelojcr.slimdroid.ui.components.MetricBadgeTile
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.java.BatteryArcGaugeView
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatteryHealthScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val darkTheme = isSystemInDarkTheme()

    var snap by remember { mutableStateOf(BatteryHealthManager.readFastLocal(context)) }
    var alertEnabled by remember { mutableStateOf(BatteryAlertPrefs.isEnabled(context)) }
    var lowPct by remember { mutableIntStateOf(BatteryAlertPrefs.getLowThreshold(context)) }
    var highPct by remember { mutableIntStateOf(BatteryAlertPrefs.getHighThreshold(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            snap = withContext(Dispatchers.IO) { BatteryHealthManager.read(context) }
            delay(3000L)
        }
    }

    val isCharging = snap.statusText.contains("Charg", ignoreCase = true) ||
        snap.statusText.contains("Carg", ignoreCase = true) ||
        snap.statusText.contains("Full", ignoreCase = true)
    val watts = (snap.voltageMv / 1000.0) * (abs(snap.currentMa) / 1000.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Salud y telemetría de batería", "Battery Health & Telemetry"),
                subtitle = tr("Medidor circular en tiempo real, flujo eléctrico y alertas de protección.", "Real-time circular gauge, electrical telemetry, and charge protection alerts."),
                icon = Icons.Filled.BatteryChargingFull,
                accent = CategoryAccents.Battery
            )
        }

        // Hero Card with Native Java Circular Arc Gauge
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                            StatusPill(
                                label = snap.statusText,
                                tone = if (isCharging) StatusTone.ACTIVE else StatusTone.INFO
                            )
                            StatusPill(label = snap.technology, tone = StatusTone.INFO)
                            StatusPill(label = "Doze: ${snap.dozeState}", tone = StatusTone.WARNING)
                        }
                        IconButton(onClick = {
                            scope.launch { snap = withContext(Dispatchers.IO) { BatteryHealthManager.read(context) } }
                        }) {
                            Icon(Icons.Filled.Refresh, contentDescription = tr("Actualizar", "Refresh"))
                        }
                    }

                    AndroidView(
                        factory = { ctx -> BatteryArcGaugeView(ctx) },
                        update = { view ->
                            view.setData(
                                snap.levelPct,
                                isCharging,
                                String.format(Locale.US, "%s · %.1f °C · %.2f W", snap.healthText, snap.tempCelsius, watts),
                                darkTheme
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp)
                    )
                }
            }
        }

        // 2x2 Expressive Telemetry Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricBadgeTile(
                        label = tr("Temperatura", "Temperature"),
                        value = String.format(Locale.US, "%.1f °C", snap.tempCelsius),
                        icon = Icons.Filled.Thermostat,
                        accent = if (snap.tempCelsius >= 40f) CategoryAccents.Performance else CategoryAccents.Battery,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadgeTile(
                        label = tr("Corriente", "Current"),
                        value = String.format(Locale.US, "%.0f mA", snap.currentMa),
                        icon = Icons.Filled.Bolt,
                        accent = CategoryAccents.Connectivity,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricBadgeTile(
                        label = tr("Voltaje y potencia", "Voltage & Power"),
                        value = String.format(Locale.US, "%d mV · %.1f W", snap.voltageMv, watts),
                        icon = Icons.Filled.Speed,
                        accent = CategoryAccents.Automation,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadgeTile(
                        label = tr("Salud / Ciclos", "Health / Cycles"),
                        value = buildString {
                            append(snap.healthText)
                            snap.cycleCount?.let { append(" · $it cyc") }
                                ?: snap.chargeCounterMah?.let { append(" · ${it}mAh") }
                        },
                        icon = Icons.Filled.MonitorHeart,
                        accent = CategoryAccents.SystemUi,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Charge Limit & Low Battery Alerts Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ToolIconBadge(icon = Icons.Filled.NotificationsActive, accent = CategoryAccents.Automation)
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                tr("Alertas de carga baja y máxima", "Charge Limit & Low Battery Alerts"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                tr("Notifica cuando la batería alcanza el límite bajo o alto configurado.", "Notifies when battery hits your low or high charge threshold."),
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

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Alerta batería baja", "Low battery alert"), style = MaterialTheme.typography.labelLarge)
                        StatusPill("$lowPct%", StatusTone.WARNING)
                    }
                    Slider(
                        value = lowPct.toFloat(),
                        onValueChange = {
                            lowPct = it.roundToInt()
                            BatteryAlertPrefs.setLowThreshold(context, lowPct)
                        },
                        valueRange = 5f..50f
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Alerta límite de carga", "High charge limit"), style = MaterialTheme.typography.labelLarge)
                        StatusPill("$highPct%", StatusTone.ACTIVE)
                    }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatteryTweaksScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var currentDoze by remember { mutableStateOf<String?>(null) }
    var currentSaver by remember { mutableStateOf<String?>(null) }
    var policyStates by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            currentDoze = BatteryTweaksManager.getDeviceIdleConstants(context)
            currentSaver = BatteryTweaksManager.getBatterySaverConstants(context)
            policyStates = BatteryTweaksManager.policyItems.associate { it.key to BatteryTweaksManager.readPolicy(context, it) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Optimización Doze y energía", "Doze & Power Optimization"),
                subtitle = tr("Ajusta la agresividad del reposo profundo y políticas de ahorro del kernel/sistema.", "Tune deep-idle aggressiveness, saver constants, and system power policies."),
                icon = Icons.Filled.Bolt,
                accent = CategoryAccents.Battery
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ToolIconBadge(icon = Icons.Filled.BatteryChargingFull, accent = CategoryAccents.Battery, size = 36.dp, iconSize = 18.dp)
                        Column(Modifier.weight(1f)) {
                            Text(tr("Perfiles Doze (device_idle_constants)", "Doze Presets (device_idle_constants)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(tr("Controla qué tan rápido entra Android en sueño profundo", "Controls how quickly Android enters deep sleep"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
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
                                label = { Text(preset.displayName(es), maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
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
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ToolIconBadge(icon = Icons.Filled.Speed, accent = CategoryAccents.Performance, size = 36.dp, iconSize = 18.dp)
                        Column(Modifier.weight(1f)) {
                            Text(tr("Ahorro de batería y rendimiento fijo", "Battery Saver & Fixed Performance"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(tr("Perfiles de ahorro o bloqueo de relojes para benchmarks/juegos", "Battery saver profiles or fixed clocks for gaming"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                label = { Text(preset.displayName(es), maxLines = 1, softWrap = false) }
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
fun DozeWhitelistScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<DozeWhitelistEntry>>(emptyList()) }
    var pkgInput by remember { mutableStateOf("") }
    var showAppPicker by remember { mutableStateOf(false) }

    suspend fun refresh() {
        entries = withContext(Dispatchers.IO) { DozeWhitelistManager.getWhitelist() }
    }

    LaunchedEffect(Unit) { refresh() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Lista blanca de optimización Doze", "Doze Optimization Whitelist"),
                subtitle = tr("Exime apps críticas de mensajería o alarmas del sueño profundo Doze.", "Exempt critical messaging or alarm apps from Deep Doze restrictions."),
                icon = Icons.Filled.Shield,
                accent = CategoryAccents.Battery
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = pkgInput,
                            onValueChange = { pkgInput = it },
                            label = { Text(tr("Paquete a eximir", "Package to exempt"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr("Agregar a lista blanca (${entries.size})", "Add to Whitelist (${entries.size})"), maxLines = 1, softWrap = false) }
                }
            }
        }

        items(entries, key = { "${it.source}:${it.packageName}" }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppIconView(packageName = item.packageName, size = 36.dp)
                    Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.packageName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        StatusPill(item.source, if (item.isUserAdded) StatusTone.ACTIVE else StatusTone.INFO)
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

    if (showAppPicker) {
        AppPickerDialog(
            title = tr("Elegir app para Doze", "Pick App for Doze Whitelist"),
            onDismiss = { showAppPicker = false },
            onPick = { app ->
                pkgInput = app.packageName
                showAppPicker = false
            }
        )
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    title = tr("Alarmas y despertares", "Scheduled Alarms"),
                    subtitle = tr("${alarms.size} alarma(s) detectadas en AlarmManager", "${alarms.size} scheduled wakeup(s) detected"),
                    icon = Icons.Filled.Alarm,
                    accent = CategoryAccents.Automation,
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
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr("No se detectaron alarmas de reloj programadas actualmente.", "No scheduled alarm clocks detected right now."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(alarms) { alarm ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconView(packageName = alarm.packageName, size = 38.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(alarm.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(alarm.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            alarm.triggerTimeMs?.let { ts ->
                                StatusPill(
                                    label = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ts)),
                                    tone = StatusTone.ACTIVE
                                )
                            }
                            Text(alarm.detail, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
