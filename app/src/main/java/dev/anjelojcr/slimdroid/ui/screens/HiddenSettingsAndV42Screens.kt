package dev.anjelojcr.slimdroid.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.isSpanishUi
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.tools.AudioChannelMode
import dev.anjelojcr.slimdroid.tools.AudioToneEngine
import dev.anjelojcr.slimdroid.tools.HiddenSettingCategory
import dev.anjelojcr.slimdroid.tools.HiddenSettingsCatalogManager
import dev.anjelojcr.slimdroid.tools.HomeShortcutPinManager
import dev.anjelojcr.slimdroid.tools.IntentExtraItem
import dev.anjelojcr.slimdroid.tools.IntentSpec
import dev.anjelojcr.slimdroid.tools.IntentTesterManager
import dev.anjelojcr.slimdroid.tools.PrivateDnsManager
import dev.anjelojcr.slimdroid.tools.PrivateDnsMode
import dev.anjelojcr.slimdroid.tools.PrivateDnsState
import dev.anjelojcr.slimdroid.tools.RefreshRateManager
import dev.anjelojcr.slimdroid.tools.ResolvedHiddenEntry
import dev.anjelojcr.slimdroid.tools.SettingsActivityItem
import dev.anjelojcr.slimdroid.ui.components.SectionHeader
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// ═══════════════════════════════════════════════════════════════════════════════
// 1. HIDDEN SETTINGS HUB SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiddenSettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var tab by remember { mutableIntStateOf(0) } // 0 = Curated, 1 = All com.android.settings, 2 = Favorites
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<HiddenSettingCategory?>(null) }
    var onlyAvailable by remember { mutableStateOf(false) }
    var includeNonExported by remember { mutableStateOf(false) }

    var resolvedList by remember { mutableStateOf<List<ResolvedHiddenEntry>>(emptyList()) }
    var allSettingsActivities by remember { mutableStateOf<List<SettingsActivityItem>>(emptyList()) }
    var favorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loadingCurated by remember { mutableStateOf(true) }
    var loadingAll by remember { mutableStateOf(false) }
    val canPin = remember { HomeShortcutPinManager.isPinSupported(context) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            favorites = HiddenSettingsCatalogManager.getFavorites(context)
            resolvedList = HiddenSettingsCatalogManager.resolveCatalog(context)
        }
        loadingCurated = false
    }

    LaunchedEffect(tab, includeNonExported) {
        if (tab == 1) {
            loadingAll = true
            allSettingsActivities = withContext(Dispatchers.IO) {
                HiddenSettingsCatalogManager.scanSystemSettingsActivities(context, includeNonExported)
            }
            loadingAll = false
        }
    }

    val filteredCurated = remember(resolvedList, query, selectedCat, onlyAvailable, tab, favorites, es) {
        resolvedList.filter { item ->
            val e = item.entry
            val tabOk = if (tab == 2) e.id in favorites else true
            val catOk = selectedCat == null || e.category == selectedCat
            val availOk = !onlyAvailable || item.availableDirectly
            val qOk = query.isBlank() ||
                e.title(es).contains(query, true) ||
                e.desc(es).contains(query, true) ||
                e.oemTag.contains(query, true) ||
                e.id.contains(query, true)
            tabOk && catOk && availOk && qOk
        }
    }

    val filteredAll = remember(allSettingsActivities, query, es) {
        allSettingsActivities.filter { act ->
            query.isBlank() ||
                act.label.contains(query, true) ||
                act.className.contains(query, true) ||
                act.categoryLabel(es).contains(query, true)
        }.take(160)
    }

    val availableCount = remember(resolvedList) { resolvedList.count { it.availableDirectly } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Ajustes Ocultos (Hidden Settings)", "Hidden Settings Hub"),
                subtitle = tr(
                    "Menús secretos AOSP, MIUI/HyperOS, Samsung, OnePlus, Snapdragon y MediaTek + explorador de com.android.settings. 100% offline, sin anuncios ni telemetría.",
                    "Secret AOSP, MIUI/HyperOS, Samsung, OnePlus, Snapdragon & MediaTek menus + live com.android.settings browser. 100% offline, zero ads/telemetry."
                ),
                icon = Icons.Filled.SettingsSuggest,
                accent = CategoryAccents.Automation
            )
        }

        // Mode selector tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text(tr("Destacados ($availableCount/${resolvedList.size})", "Curated ($availableCount/${resolvedList.size})")) }
                )
                FilterChip(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text(tr("Todos (Settings)", "All Settings")) }
                )
                FilterChip(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    leadingIcon = { Icon(Icons.Filled.Star, null, Modifier.size(16.dp)) },
                    label = { Text(tr("Favoritos (${favorites.size})", "Favorites (${favorites.size})")) }
                )
            }
        }

        // Search box
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = tr("Limpiar", "Clear"))
                        }
                    }
                },
                placeholder = {
                    Text(
                        if (tab == 1) tr("Buscar entre actividades de com.android.settings…", "Search com.android.settings activities…")
                        else tr("Buscar RadioInfo, 4636, CIT, BandMode, DNS…", "Search RadioInfo, 4636, CIT, BandMode, DNS…")
                    )
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (tab == 0 || tab == 2) {
            // Category filter + available toggle
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCat == null,
                            onClick = { selectedCat = null },
                            label = { Text(tr("Todas", "All")) }
                        )
                        FilterChip(
                            selected = onlyAvailable,
                            onClick = { onlyAvailable = !onlyAvailable },
                            label = { Text(tr("Solo disponibles", "Available Only")) }
                        )
                        HiddenSettingCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCat == cat,
                                onClick = { selectedCat = if (selectedCat == cat) null else cat },
                                label = { Text(cat.label(es)) }
                            )
                        }
                    }
                }
            }

            if (loadingCurated) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            if (!loadingCurated && filteredCurated.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (tab == 2) tr("Toca la estrella en cualquier ajuste oculto para guardarlo aquí.", "Tap the star on any hidden setting to bookmark it here.")
                            else tr("Sin coincidencias para este filtro.", "No matching hidden settings for this filter."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(filteredCurated, key = { it.entry.id }) { item ->
                val e = item.entry
                val isFav = e.id in favorites
                Surface(
                    onClick = {
                        scope.launch {
                            val (ok, via) = withContext(Dispatchers.IO) {
                                HiddenSettingsCatalogManager.launchEntry(context, e)
                            }
                            Toast.makeText(
                                context,
                                if (ok) AppLocaleManager.tr(context, "Abierto ($via)", "Opened ($via)")
                                else AppLocaleManager.tr(context, "No presente o bloqueado en esta ROM (prueba con Shizuku/Root)", "Unavailable or blocked on this ROM (try Shizuku/Root)"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = e.title(es),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            Text(
                                text = e.desc(es),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    label = e.oemTag,
                                    tone = StatusTone.INFO
                                )
                                StatusPill(
                                    label = if (item.availableDirectly) tr("Directo", "Direct") else tr("Shell/OEM", "Shell/OEM"),
                                    tone = if (item.availableDirectly) StatusTone.ACTIVE else StatusTone.WARNING
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    favorites = HiddenSettingsCatalogManager.toggleFavorite(context, e.id)
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Star else Icons.Filled.StarBorder,
                                    contentDescription = tr("Favorito", "Favorite"),
                                    tint = if (isFav) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (canPin) {
                                IconButton(
                                    onClick = {
                                        val ok = HomeShortcutPinManager.pinHiddenSettingShortcut(context, e, e.title(es))
                                        Toast.makeText(
                                            context,
                                            if (ok) AppLocaleManager.tr(context, "Acceso directo enviado al escritorio", "Shortcut sent to Home Screen")
                                            else AppLocaleManager.tr(context, "Tu launcher no admite anclar accesos", "Launcher does not support pinned shortcuts"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = tr("Anclar al escritorio", "Pin to Home"),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Tab 1: Full com.android.settings activity crawler
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                tr("Incluir actividades no exportadas", "Include Non-Exported Activities"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                tr("Requiere Shizuku/Root para lanzar actividades protegidas (${allSettingsActivities.size} encontradas)", "Requires Shizuku/Root to launch internal activities (${allSettingsActivities.size} found)"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = includeNonExported, onCheckedChange = { includeNonExported = it })
                    }
                }
            }

            if (loadingAll) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            items(filteredAll, key = { it.className }) { act ->
                Surface(
                    onClick = {
                        scope.launch {
                            val (ok, via) = withContext(Dispatchers.IO) {
                                HiddenSettingsCatalogManager.launchActivityComponent(context, act.packageName, act.className, act.exported)
                            }
                            Toast.makeText(
                                context,
                                if (ok) AppLocaleManager.tr(context, "Lanzado vía $via", "Launched via $via")
                                else AppLocaleManager.tr(context, "Bloqueado por permisos del sistema (requiere Root/Shizuku)", "Blocked by Android security (requires Root/Shizuku)"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                act.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                act.className,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(label = act.categoryLabel(es), tone = StatusTone.INFO)
                                StatusPill(
                                    label = if (act.exported) tr("Exportada", "Exported") else tr("Interna", "Internal"),
                                    tone = if (act.exported) StatusTone.ACTIVE else StatusTone.WARNING
                                )
                            }
                        }
                        if (canPin) {
                            IconButton(
                                onClick = {
                                    val ok = HomeShortcutPinManager.pinSettingsActivityShortcut(context, act.packageName, act.className, act.label)
                                    Toast.makeText(
                                        context,
                                        if (ok) AppLocaleManager.tr(context, "Acceso enviado al escritorio", "Shortcut sent to Home Screen")
                                        else AppLocaleManager.tr(context, "No compatible con el launcher", "Launcher unsupported"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.PushPin, contentDescription = tr("Anclar", "Pin"), modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.Launch, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 2. 1-TAP PRIVATE DNS MANAGER SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivateDnsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var state by remember { mutableStateOf(PrivateDnsState(PrivateDnsMode.OPPORTUNISTIC, "")) }
    var customHost by remember { mutableStateOf("") }
    var applying by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { PrivateDnsManager.readState(context) }
        state = loaded
        if (customHost.isBlank() && loaded.specifier.isNotBlank()) {
            customHost = loaded.specifier
        }
    }

    fun applyDns(mode: PrivateDnsMode, hostname: String? = null) {
        scope.launch {
            applying = true
            val ok = withContext(Dispatchers.IO) { PrivateDnsManager.apply(context, mode, hostname) }
            if (ok) {
                state = withContext(Dispatchers.IO) { PrivateDnsManager.readState(context) }
                if (!hostname.isNullOrBlank()) customHost = hostname
            }
            applying = false
            Toast.makeText(
                context,
                if (ok) AppLocaleManager.tr(context, "DNS Privado aplicado", "Private DNS updated")
                else AppLocaleManager.tr(context, "Requiere Shizuku/Root o dominio válido", "Requires Shizuku/Root or valid hostname"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Gestor DNS Privado (1-Tap DoT)", "1-Tap Private DNS Manager"),
                subtitle = tr(
                    "Cambia instantáneamente entre AdGuard AdBlock, Cloudflare, Quad9, Mullvad o tu servidor NextDNS sin usar VPN.",
                    "Instantly switch between AdGuard AdBlock, Cloudflare, Quad9, Mullvad or your NextDNS hostname without a VPN."
                ),
                icon = Icons.Filled.Dns,
                accent = CategoryAccents.Connectivity
            )
        }

        // Current status hero card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (state.mode == PrivateDnsMode.HOSTNAME) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("Estado actual", "Current Status"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = when (state.mode) {
                                    PrivateDnsMode.HOSTNAME -> state.specifier.ifBlank { tr("Personalizado", "Hostname") }
                                    else -> state.mode.label(es)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = if (state.mode == PrivateDnsMode.HOSTNAME) FontFamily.Monospace else FontFamily.Default,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusPill(
                            label = state.mode.label(es),
                            tone = when (state.mode) {
                                PrivateDnsMode.HOSTNAME -> StatusTone.ACTIVE
                                PrivateDnsMode.OPPORTUNISTIC -> StatusTone.INFO
                                PrivateDnsMode.OFF -> StatusTone.WARNING
                            }
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrivateDnsMode.entries.forEach { m ->
                            FilterChip(
                                selected = state.mode == m,
                                onClick = {
                                    if (m == PrivateDnsMode.HOSTNAME) {
                                        val h = customHost.ifBlank { state.specifier.ifBlank { "dns.adguard-dns.com" } }
                                        applyDns(m, h)
                                    } else {
                                        applyDns(m)
                                    }
                                },
                                label = { Text(m.label(es), maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    if (applying) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Custom hostname input
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Servidor DNS-over-TLS personalizado", "Custom DNS-over-TLS Hostname"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = customHost,
                        onValueChange = { customHost = it },
                        placeholder = { Text("ej: abc123.dns.nextdns.io") },
                        singleLine = true,
                        isError = customHost.isNotBlank() && !PrivateDnsManager.isValidHostname(customHost),
                        supportingText = {
                            if (customHost.isNotBlank() && !PrivateDnsManager.isValidHostname(customHost)) {
                                Text(tr("Ingresa solo el dominio sin https:// ni espacios", "Enter only the domain without https:// or spaces"))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = PrivateDnsManager.isValidHostname(customHost) && !applying,
                        onClick = { applyDns(PrivateDnsMode.HOSTNAME, customHost.trim()) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Shield, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Aplicar servidor personalizado", "Apply Custom Hostname"))
                    }
                }
            }
        }

        // Curated 1-tap presets
        item {
            Text(
                tr("Proveedores recomendados (1 toque)", "Recommended Providers (1-Tap)"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(PrivateDnsManager.presets, key = { it.id }) { preset ->
            val isActive = state.mode == PrivateDnsMode.HOSTNAME &&
                state.specifier.equals(preset.hostname, ignoreCase = true)
            Surface(
                onClick = { applyDns(PrivateDnsMode.HOSTNAME, preset.hostname) },
                shape = RoundedCornerShape(20.dp),
                color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToolIconBadge(
                        icon = if (isActive) Icons.Filled.Check else Icons.Filled.Dns,
                        accent = if (isActive) MaterialTheme.colorScheme.primary else CategoryAccents.Connectivity,
                        size = 38.dp,
                        iconSize = 18.dp
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(preset.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            StatusPill(label = preset.badge, tone = if (isActive) StatusTone.ACTIVE else StatusTone.INFO)
                        }
                        Text(
                            preset.hostname,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            preset.desc(es),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 3. INTENT & DEEP LINK TESTER SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntentTesterScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val es = isSpanishUi()

    var action by remember { mutableStateOf(Intent.ACTION_VIEW) }
    var dataUri by remember { mutableStateOf("") }
    var packageName by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var extras by remember { mutableStateOf<List<IntentExtraItem>>(emptyList()) }

    var newExtraKey by remember { mutableStateOf("") }
    var newExtraVal by remember { mutableStateOf("") }
    var newExtraType by remember { mutableStateOf("string") }

    var lastResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var history by remember { mutableStateOf<List<IntentSpec>>(emptyList()) }

    LaunchedEffect(Unit) {
        history = withContext(Dispatchers.IO) { IntentTesterManager.getHistory(context) }
    }

    val currentSpec = IntentSpec(
        action = action,
        dataUri = dataUri,
        packageName = packageName,
        className = className,
        category = category,
        extras = extras
    )
    val adbCmd = remember(currentSpec) { IntentTesterManager.formatAdbCommand(currentSpec) }

    fun loadSpec(s: IntentSpec) {
        action = s.action
        dataUri = s.dataUri
        packageName = s.packageName
        className = s.className
        category = s.category
        extras = s.extras
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = tr("Probador de Intents y Deep Links", "Intent & Deep Link Tester"),
                subtitle = tr(
                    "Construye y ejecuta Intents Android con Action, URI, Component y Extras, vía Intent normal o shell am start (Shizuku/Root).",
                    "Craft & fire Android Intents with Action, URI, Component & Extras via standard Intent or privileged am start shell."
                ),
                icon = Icons.Filled.Terminal,
                accent = CategoryAccents.Apps
            )
        }

        // Quick presets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("Plantillas rápidas", "Quick Presets"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    IntentTesterManager.presets.forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = { loadSpec(preset.spec) },
                            label = { Text(preset.title(es), maxLines = 1) }
                        )
                    }
                }
            }
        }

        // Form fields
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = action,
                        onValueChange = { action = it },
                        label = { Text("Action") },
                        placeholder = { Text("android.intent.action.VIEW") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dataUri,
                        onValueChange = { dataUri = it },
                        label = { Text("Data URI / Deep Link") },
                        placeholder = { Text("https://... · tel:... · package:...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = packageName,
                        onValueChange = { packageName = it },
                        label = { Text("Package") },
                        placeholder = { Text("com.android.settings") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Class / Activity") },
                        placeholder = { Text("com.android.settings.RadioInfo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category (opcional)") },
                        placeholder = { Text("android.intent.category.DEFAULT") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Extras builder
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Extras (${extras.size})", "Extras (${extras.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    extras.forEachIndexed { idx, ex ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "[${ex.type}] ${ex.key} = ${ex.value}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { extras = extras.filterIndexed { i, _ -> i != idx } },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = newExtraKey,
                            onValueChange = { newExtraKey = it },
                            label = { Text(tr("Clave", "Key")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newExtraVal,
                            onValueChange = { newExtraVal = it },
                            label = { Text(tr("Valor", "Value")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("string", "int", "boolean", "long", "float").forEach { t ->
                            FilterChip(
                                selected = newExtraType == t,
                                onClick = { newExtraType = t },
                                label = { Text(t) }
                            )
                        }
                    }
                    OutlinedButton(
                        enabled = newExtraKey.isNotBlank(),
                        onClick = {
                            extras = extras + IntentExtraItem(newExtraKey.trim(), newExtraVal, newExtraType)
                            newExtraKey = ""
                            newExtraVal = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Agregar Extra", "Add Extra"))
                    }
                }
            }
        }

        // Generated ADB command + Launch buttons
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("Comando equivalente", "Equivalent Command"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("ADB Intent", adbCmd))
                                Toast.makeText(context, AppLocaleManager.tr(context, "Comando copiado", "Command copied"), Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(32.dp)
                        ) { Icon(Icons.Filled.ContentCopy, contentDescription = tr("Copiar", "Copy"), modifier = Modifier.size(16.dp)) }
                    }
                    Text(
                        adbCmd,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val res = IntentTesterManager.launchDirect(context, currentSpec)
                                lastResult = res
                                history = IntentTesterManager.getHistory(context)
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Intent", "Intent"), maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        IntentTesterManager.launchPrivileged(context, currentSpec)
                                    }
                                    lastResult = res
                                    history = withContext(Dispatchers.IO) { IntentTesterManager.getHistory(context) }
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Terminal, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("am start", maxLines = 1, softWrap = false)
                        }
                    }

                    lastResult?.let { (ok, msg) ->
                        Surface(
                            color = if (ok) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = if (ok) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.History, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(tr("Historial reciente (${history.size})", "Recent History (${history.size})"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
            items(history) { item ->
                Surface(
                    onClick = { loadSpec(item) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.className.ifBlank { item.dataUri.ifBlank { item.action } },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = IntentTesterManager.formatAdbCommand(item),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 4. AUDIO, SPEAKER WATER-EJECT, OLED & MULTI-TOUCH DIAGNOSTICS SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioDisplayCalibrationScreen() {
    val context = LocalContext.current
    val es = isSpanishUi()

    var subTab by remember { mutableIntStateOf(0) } // 0 = Speaker/Audio, 1 = OLED/Display, 2 = Multi-Touch
    var isPlaying by remember { mutableStateOf(AudioToneEngine.isPlaying) }
    var freqHz by remember { mutableFloatStateOf(165f) }
    var sweepMode by remember { mutableStateOf(false) }
    var channelMode by remember { mutableStateOf(AudioChannelMode.STEREO) }

    var showFullscreenDisplayTest by remember { mutableStateOf(false) }
    var displayPatternIdx by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            AudioToneEngine.stop()
        }
    }

    val dm = remember { context.resources.displayMetrics }
    val activeHz = remember { RefreshRateManager.getActiveRate(context).roundToInt() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                leadingIcon = { Icon(Icons.Filled.GraphicEq, null, Modifier.size(16.dp)) },
                label = { Text(tr("Altavoz / Agua Hz", "Speaker / Water Hz")) }
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                leadingIcon = { Icon(Icons.Filled.Tv, null, Modifier.size(16.dp)) },
                label = { Text(tr("Pantalla / OLED", "Display / OLED")) }
            )
            FilterChip(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                leadingIcon = { Icon(Icons.Filled.TouchApp, null, Modifier.size(16.dp)) },
                label = { Text("Multi-Touch") }
            )
        }

        when (subTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = tr("Limpiador de Altavoz y Generador Hz", "Speaker Water-Eject & Tone Generator"),
                            subtitle = tr(
                                "Emite ondas senoidales puras de 100 Hz a 15 kHz para expulsar agua/polvo del altavoz y probar canales estéreo L/R.",
                                "Generates pure 100 Hz–15 kHz sine waves to eject water/dust from speakers and verify L/R stereo channels."
                            ),
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            accent = CategoryAccents.Device
                        )
                    }

                    // Live frequency hero card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isPlaying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (sweepMode) "165 → 420 Hz" else "${freqHz.roundToInt()} Hz",
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (sweepMode) tr("Modo barrido de expulsión de agua activo", "Water-eject frequency sweep mode")
                                    else tr("Onda senoidal pura · ${channelMode.label(es)}", "Pure sine wave · ${channelMode.label(es)}"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        if (isPlaying) {
                                            AudioToneEngine.stop()
                                            isPlaying = false
                                        } else {
                                            AudioToneEngine.start(freqHz.toDouble(), sweepMode, channelMode)
                                            isPlaying = true
                                        }
                                    },
                                    colors = if (isPlaying) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                    else ButtonDefaults.buttonColors(),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isPlaying) tr("Detener sonido", "Stop Tone") else tr("Reproducir tono", "Play Tone"))
                                }
                            }
                        }
                    }

                    // Water eject sweep toggle
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ToolIconBadge(icon = Icons.Filled.WaterDrop, accent = CategoryAccents.Connectivity)
                                Column(Modifier.weight(1f)) {
                                    Text(tr("Modo Expulsar Agua (Barrido)", "Water-Eject Sweep Mode"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        tr("Oscila automáticamente entre 165 Hz y 420 Hz. Pon el volumen al 80–100% con el parlante hacia abajo.", "Auto-sweeps 165–420 Hz. Set volume to 80–100% with speaker facing down."),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = sweepMode,
                                    onCheckedChange = { v ->
                                        sweepMode = v
                                        AudioToneEngine.updateParams(freqHz.toDouble(), v, channelMode)
                                    }
                                )
                            }
                        }
                    }

                    // Manual frequency slider & presets
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(tr("Frecuencia manual", "Manual Frequency"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Slider(
                                    value = freqHz,
                                    enabled = !sweepMode,
                                    onValueChange = { v ->
                                        freqHz = v
                                        AudioToneEngine.updateParams(v.toDouble(), sweepMode, channelMode)
                                    },
                                    valueRange = 100f..15000f
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        165f to tr("165 Hz Agua", "165 Hz Water"),
                                        250f to "250 Hz",
                                        440f to "440 Hz (A4)",
                                        1000f to "1 kHz",
                                        4000f to "4 kHz",
                                        8000f to "8 kHz",
                                        14000f to "14 kHz"
                                    ).forEach { (hz, label) ->
                                        FilterChip(
                                            selected = !sweepMode && freqHz.roundToInt() == hz.roundToInt(),
                                            onClick = {
                                                sweepMode = false
                                                freqHz = hz
                                                AudioToneEngine.updateParams(hz.toDouble(), false, channelMode)
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                Text(tr("Balance Estéreo (Altavoz superior / inferior)", "Stereo Channel Balance (L / R)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AudioChannelMode.entries.forEach { ch ->
                                        FilterChip(
                                            selected = channelMode == ch,
                                            onClick = {
                                                channelMode = ch
                                                AudioToneEngine.updateParams(freqHz.toDouble(), sweepMode, ch)
                                            },
                                            label = { Text(ch.label(es)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = tr("Calibración de Pantalla y Test OLED", "Display & OLED Burn-In Tester"),
                            subtitle = tr(
                                "Detecta píxeles muertos, retención/quemado OLED (gris 5%), tinte verde y bandas de color a pantalla completa.",
                                "Detect dead pixels, OLED burn-in & uniformity (5% gray), green tint and color banding fullscreen."
                            ),
                            icon = Icons.Filled.Tv,
                            accent = CategoryAccents.SystemUi
                        )
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(tr("Panel detectado", "Detected Display"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${dm.widthPixels} × ${dm.heightPixels} px · ${dm.densityDpi} dpi (${String.format("%.2f", dm.density)}x) · $activeHz Hz",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    val patterns = listOf(
                        Triple(0, if (es) "Rojo puro (Subpíxel R)" else "Pure Red (R Subpixel)", Color.Red),
                        Triple(1, if (es) "Verde puro (Subpíxel G)" else "Pure Green (G Subpixel)", Color.Green),
                        Triple(2, if (es) "Azul puro (Subpíxel B)" else "Pure Blue (B Subpixel)", Color.Blue),
                        Triple(3, if (es) "Blanco puro (Quemado OLED)" else "Pure White (OLED Burn-In)", Color.White),
                        Triple(4, if (es) "Gris 5% (Uniformidad OLED)" else "5% Dark Gray (OLED Uniformity)", Color(0xFF141414)),
                        Triple(5, if (es) "Gris 50% (Banding / Tinte)" else "50% Neutral Gray (Tint / Banding)", Color(0xFF808080)),
                        Triple(6, if (es) "Negro puro (Fugas de luz LCD)" else "Pure Black (LCD Backlight Bleed)", Color.Black),
                        Triple(7, if (es) "Barras de color + Cuadrícula" else "Color Bars & Grid", Color(0xFF0EA5E9))
                    )
                    items(patterns) { (idx, label, swatch) ->
                        Surface(
                            onClick = {
                                displayPatternIdx = idx
                                showFullscreenDisplayTest = true
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(swatch)
                                )
                                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Icon(Icons.AutoMirrored.Filled.Launch, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            else -> {
                MultiTouchTesterView(es = es)
            }
        }
    }

    if (showFullscreenDisplayTest) {
        val solidColors = listOf(
            Color.Red,
            Color.Green,
            Color.Blue,
            Color.White,
            Color(0xFF141414),
            Color(0xFF808080),
            Color.Black
        )
        Dialog(
            onDismissRequest = { showFullscreenDisplayTest = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        if (displayPatternIdx < solidColors.size) {
                            displayPatternIdx = (displayPatternIdx + 1) % (solidColors.size + 1)
                        } else {
                            showFullscreenDisplayTest = false
                        }
                    }
            ) {
                if (displayPatternIdx < solidColors.size) {
                    Box(modifier = Modifier.fillMaxSize().background(solidColors[displayPatternIdx]))
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bars = listOf(Color.White, Color.Yellow, Color.Cyan, Color.Green, Color.Magenta, Color.Red, Color.Blue, Color.Black)
                        val bw = size.width / bars.size
                        bars.forEachIndexed { i, c ->
                            drawRect(color = c, topLeft = Offset(i * bw, 0f), size = Size(bw + 1f, size.height * 0.65f))
                        }
                        val step = 64f
                        var x = 0f
                        while (x < size.width) {
                            drawLine(Color.White.copy(alpha = 0.25f), Offset(x, size.height * 0.65f), Offset(x, size.height), strokeWidth = 1f)
                            x += step
                        }
                        var y = size.height * 0.65f
                        while (y < size.height) {
                            drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += step
                        }
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 36.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            tr("Toca para cambiar color ·", "Tap to cycle pattern ·"),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                        TextButton(
                            onClick = { showFullscreenDisplayTest = false },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) { Text(tr("Salir", "Exit"), color = Color(0xFF38BDF8)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiTouchTesterView(es: Boolean) {
    val activePointers = remember { mutableStateMapOf<Long, Offset>() }
    var maxSimultaneous by remember { mutableIntStateOf(0) }
    val pointerPalette = remember {
        listOf(
            Color(0xFF38BDF8),
            Color(0xFF34D399),
            Color(0xFFF59E0B),
            Color(0xFFF472B6),
            Color(0xFFA78BFA),
            Color(0xFFFB7185),
            Color(0xFF2DD4BF),
            Color(0xFFFACC15),
            Color(0xFF60A5FA),
            Color(0xFFC084FC)
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (es) "Dedos activos: ${activePointers.size}  ·  Máximo: $maxSimultaneous"
                        else "Active fingers: ${activePointers.size}  ·  Peak: $maxSimultaneous",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (es) "Coloca varios dedos a la vez sobre el panel para probar el digitalizador táctil."
                        else "Place multiple fingers simultaneously on the pad to verify your touch digitizer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { maxSimultaneous = activePointers.size }) {
                    Text(if (es) "Reiniciar" else "Reset")
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0B1120))
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { change ->
                                if (change.pressed) {
                                    activePointers[change.id.value] = change.position
                                } else {
                                    activePointers.remove(change.id.value)
                                }
                            }
                            if (activePointers.size > maxSimultaneous) {
                                maxSimultaneous = activePointers.size
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle calibration grid
                val step = 64f
                var gx = step
                while (gx < size.width) {
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    gx += step
                }
                var gy = step
                while (gy < size.height) {
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    gy += step
                }

                activePointers.entries.forEachIndexed { idx, (_, pos) ->
                    val c = pointerPalette[idx % pointerPalette.size]
                    // Crosshairs
                    drawLine(c.copy(alpha = 0.45f), Offset(0f, pos.y), Offset(size.width, pos.y), strokeWidth = 2f)
                    drawLine(c.copy(alpha = 0.45f), Offset(pos.x, 0f), Offset(pos.x, size.height), strokeWidth = 2f)
                    // Outer ring + inner touch dot
                    drawCircle(color = c.copy(alpha = 0.25f), radius = 92f, center = pos)
                    drawCircle(color = c, radius = 92f, center = pos, style = Stroke(width = 5f))
                    drawCircle(color = c, radius = 16f, center = pos)
                }
            }

            if (activePointers.isEmpty()) {
                Text(
                    text = if (es) "Toca con 1 a 10 dedos aquí" else "Touch with 1 to 10 fingers here",
                    color = Color.White.copy(alpha = 0.45f),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    activePointers.entries.forEachIndexed { idx, (id, pos) ->
                        val c = pointerPalette[idx % pointerPalette.size]
                        Text(
                            text = "#${idx + 1} (id $id): X=${pos.x.roundToInt()} Y=${pos.y.roundToInt()}",
                            color = c,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
