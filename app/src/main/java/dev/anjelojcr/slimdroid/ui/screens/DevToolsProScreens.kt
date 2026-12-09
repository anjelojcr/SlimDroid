package dev.anjelojcr.slimdroid.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.tr
import dev.anjelojcr.slimdroid.service.DesignOverlayService
import dev.anjelojcr.slimdroid.tools.ColorDetails
import dev.anjelojcr.slimdroid.tools.ColorFormatHelper
import dev.anjelojcr.slimdroid.tools.DesignOverlayPrefs
import dev.anjelojcr.slimdroid.tools.DevUtilityLab
import dev.anjelojcr.slimdroid.tools.ExtractedTextItem
import dev.anjelojcr.slimdroid.tools.ScreenCaptureHelper
import dev.anjelojcr.slimdroid.tools.ScreenTextExtractor
import dev.anjelojcr.slimdroid.tools.SystemInfoProReader
import dev.anjelojcr.slimdroid.tools.SystemInfoProSnapshot
import dev.anjelojcr.slimdroid.tools.SystemPropEntry
import dev.anjelojcr.slimdroid.ui.components.StatusPill
import dev.anjelojcr.slimdroid.ui.components.StatusTone
import dev.anjelojcr.slimdroid.ui.components.ToolIconBadge
import dev.anjelojcr.slimdroid.ui.java.ColorPickerLoupeView
import dev.anjelojcr.slimdroid.ui.theme.CategoryAccents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(
        context,
        AppLocaleManager.tr(context, "Copiado: $text".take(64), "Copied: $text".take(64)),
        Toast.LENGTH_SHORT
    ).show()
}

private fun pasteFromClipboard(context: Context): String {
    val cm = context.getSystemService(ClipboardManager::class.java)
    val item = cm?.primaryClip?.getItemAt(0) ?: return ""
    return item.coerceToText(context)?.toString().orEmpty()
}

@Composable
private fun DevCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f)),
            modifier = modifier.fillMaxWidth()
        ) { content() }
    } else {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.28f)),
            modifier = modifier.fillMaxWidth()
        ) { content() }
    }
}

@Composable
private fun DevHeroCard(
    accent: Color,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun DevSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        thumbContent = if (checked) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
        } else null
    )
}

// =========================================================================
// 1. Screen Color Picker / Eyedropper (Java Canvas Loupe + HEX/ARGB/CMYK/HSL)
// =========================================================================

@Composable
fun ColorPickerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val density = context.resources.displayMetrics.density

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var capturing by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf(ColorFormatHelper.analyze(0xFF38BDF8.toInt())) }
    var pxX by remember { mutableIntStateOf(0) }
    var pxY by remember { mutableIntStateOf(0) }
    var history by remember { mutableStateOf<List<Int>>(listOf(0xFF38BDF8.toInt(), 0xFF6366F1.toInt(), 0xFF10B981.toInt(), 0xFFF59E0B.toInt())) }
    var hexInput by remember { mutableStateOf("#38BDF8") }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
                if (decoded != null) {
                    bitmap = decoded
                    errorMsg = null
                } else {
                    errorMsg = AppLocaleManager.tr(context, "No se pudo abrir la imagen", "Could not decode image")
                }
            }
        }
    }

    fun captureScreen(delaySec: Int) {
        if (capturing) return
        scope.launch {
            capturing = true
            errorMsg = null
            if (delaySec > 0) {
                for (s in delaySec downTo 1) {
                    countdown = s
                    delay(1000L)
                }
                countdown = 0
            }
            val (bmp, err) = withContext(Dispatchers.IO) { ScreenCaptureHelper.captureScreenBitmap(context) }
            if (bmp != null) {
                bitmap = bmp
            } else {
                errorMsg = err
            }
            capturing = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DevHeroCard(accent = CategoryAccents.SystemUi) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ToolIconBadge(icon = Icons.Filled.Colorize, accent = CategoryAccents.SystemUi, size = 46.dp, iconSize = 23.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = tr("Selector de Color en Pantalla", "Screen Color Picker"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "Lupa de píxeles 9x en Java Canvas: HEX, ARGB, RGB, CMYK, HSL y coordenadas px/dp.",
                                    "9x Java Canvas pixel loupe: HEX, ARGB, RGB, CMYK, HSL & px/dp coordinates."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !capturing,
                            onClick = { captureScreen(0) },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Icon(Icons.Filled.PhotoCamera, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (capturing && countdown == 0) tr("Capturando…", "Capturing…") else tr("Capturar", "Capture"), maxLines = 1, softWrap = false)
                        }
                        FilledTonalButton(
                            enabled = !capturing,
                            onClick = { captureScreen(4) },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Icon(Icons.Filled.Timer, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (countdown > 0) "${countdown}s…" else tr("En 4s", "In 4s"), maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            enabled = !capturing,
                            onClick = { galleryLauncher.launch("image/*") },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Icon(Icons.Filled.Image, null, Modifier.size(16.dp))
                        }
                    }

                    errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error) }
                }
            }
        }

        // Interactive Java Canvas Loupe
        item {
            DevCard {
                if (bitmap != null) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0A0F1A))
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    ColorPickerLoupeView(ctx).apply {
                                        setOnColorPickedListener { colorInt, x, y ->
                                            picked = ColorFormatHelper.analyze(colorInt)
                                            pxX = x
                                            pxY = y
                                            hexInput = picked.hexRgb
                                            if (history.firstOrNull() != colorInt) {
                                                history = (listOf(colorInt) + history.filter { it != colorInt }).take(10)
                                            }
                                        }
                                    }
                                },
                                update = { view ->
                                    view.setImageBitmap(bitmap)
                                }
                            )
                        }
                        Text(
                            text = tr("Arrastra el dedo sobre la imagen para activar la lupa 9x y muestrear el píxel exacto.", "Drag across the image to show the 9x pixel loupe and sample exact colors."),
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Colorize, null, tint = cs.primary, modifier = Modifier.size(36.dp))
                        Text(
                            text = tr("Captura tu pantalla o abre una imagen de galería", "Capture your screen or pick a gallery image"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr("Usa 'En 4s' para cambiar a otra app y capturar sus colores exactos.", "Use 'In 4s' to switch to another app and sample its exact UI colors."),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Live Color Readout Card
        item {
            DevCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(picked.colorInt))
                                .border(2.dp, cs.outline, RoundedCornerShape(16.dp))
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = picked.hexRgb,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "X: ${pxX}px (${(pxX / density).roundToInt()}dp) · Y: ${pxY}px (${(pxY / density).roundToInt()}dp)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = cs.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { copyToClipboard(context, "HEX", picked.hexRgb) },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("HEX", maxLines = 1, softWrap = false)
                        }
                    }

                    ColorCodeRow("HEX (ARGB)", picked.hexArgb) { copyToClipboard(context, "ARGB", picked.hexArgb) }
                    ColorCodeRow("RGB / ARGB", "argb(${picked.alpha}, ${picked.red}, ${picked.green}, ${picked.blue})") {
                        copyToClipboard(context, "RGB", "rgb(${picked.red}, ${picked.green}, ${picked.blue})")
                    }
                    ColorCodeRow("CMYK", picked.cmyk) { copyToClipboard(context, "CMYK", picked.cmyk) }
                    ColorCodeRow("HSL", picked.hsl) { copyToClipboard(context, "HSL", picked.hsl) }

                    // Manual HEX parser
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { hexInput = it },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            label = { Text(tr("Probar HEX manual (#RRGGBB)", "Test manual HEX (#RRGGBB)")) },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val parsed = ColorFormatHelper.parseHexColor(hexInput)
                                if (parsed != null) {
                                    picked = ColorFormatHelper.analyze(parsed)
                                    history = (listOf(parsed) + history.filter { it != parsed }).take(10)
                                } else {
                                    Toast.makeText(context, AppLocaleManager.tr(context, "HEX inválido (ej: #FFA500)", "Invalid HEX (e.g. #FFA500)"), Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.height(48.dp)
                        ) { Text("OK") }
                    }

                    // Swatch History
                    if (history.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            history.forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(c))
                                        .border(1.5.dp, cs.outline, CircleShape)
                                        .clickable {
                                            picked = ColorFormatHelper.analyze(c)
                                            hexInput = picked.hexRgb
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorCodeRow(label: String, value: String, onCopy: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onCopy,
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = cs.primary, fontWeight = FontWeight.Bold)
                Text(value, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            }
            Icon(Icons.Filled.ContentCopy, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
}

// =========================================================================
// 2. Design Tools: Floating Grid Guides, Screen Ruler, DP/PX/SP & Font Measurer
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignToolsScreen() {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    var activeTab by remember { mutableIntStateOf(0) } // 0=Grid Overlay, 1=Font & DP/PX Converter
    var overlayActive by remember { mutableStateOf(DesignOverlayService.isRunning) }
    var gridStepDp by remember { mutableIntStateOf(DesignOverlayPrefs.getGridStepDp(context)) }
    var showRulers by remember { mutableStateOf(DesignOverlayPrefs.isShowRulers(context)) }
    var showCrosshair by remember { mutableStateOf(DesignOverlayPrefs.isShowCrosshair(context)) }
    var selectedHex by remember { mutableStateOf(DesignOverlayPrefs.getColorHex(context)) }
    var opacity by remember { mutableFloatStateOf(DesignOverlayPrefs.getOpacity(context)) }

    val screen = remember { SystemInfoProReader.readScreenMetrics(context) }
    var dpText by remember { mutableStateOf("16") }
    var pxText by remember { mutableStateOf((16 * screen.density).roundToInt().toString()) }
    var fontSp by remember { mutableFloatStateOf(16f) }
    var fontBold by remember { mutableStateOf(false) }
    var sampleText by remember { mutableStateOf("DroidForge · Texto de prueba 123 AaBb") }

    val palette = listOf("#38BDF8", "#A855F7", "#22C55E", "#F59E0B", "#EF4444", "#FFFFFF")

    fun syncOverlay() {
        DesignOverlayPrefs.setGridStepDp(context, gridStepDp)
        DesignOverlayPrefs.setShowRulers(context, showRulers)
        DesignOverlayPrefs.setShowCrosshair(context, showCrosshair)
        DesignOverlayPrefs.setColorHex(context, selectedHex)
        DesignOverlayPrefs.setOpacity(context, opacity)
        DesignOverlayService.updateStyle(context)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    leadingIcon = { Icon(Icons.Filled.GridOn, null, Modifier.size(16.dp)) },
                    label = { Text(tr("Guías y Regla", "Grid & Ruler"), maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    leadingIcon = { Icon(Icons.Filled.FormatSize, null, Modifier.size(16.dp)) },
                    label = { Text(tr("Fuentes y DP/PX", "Fonts & DP/PX"), maxLines = 1, softWrap = false) }
                )
            }
        }

        if (activeTab == 0) {
            item {
                DevHeroCard(accent = CategoryAccents.SystemUi) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ToolIconBadge(icon = Icons.Filled.Straighten, accent = CategoryAccents.SystemUi, size = 46.dp, iconSize = 23.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = tr("Superposición de Guías y Regla", "Grid Guides & Ruler Overlay"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "Dibuja cuadrícula en dp y regla de bordes sobre cualquier app sin bloquear toques.",
                                    "Draws touch-through dp grid lines & edge rulers over any app."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        DevSwitch(
                            checked = overlayActive,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    if (!Settings.canDrawOverlays(context)) {
                                        Toast.makeText(
                                            context,
                                            AppLocaleManager.tr(context, "Concede permiso de superposición sobre apps", "Grant Draw over other apps permission"),
                                            Toast.LENGTH_LONG
                                        ).show()
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    } else {
                                        syncOverlay()
                                        DesignOverlayService.start(context)
                                        overlayActive = true
                                    }
                                } else {
                                    DesignOverlayService.stop(context)
                                    overlayActive = false
                                }
                            }
                        )
                    }
                }
            }

            item {
                DevCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(tr("Espaciado de cuadrícula (dp)", "Grid Spacing (dp)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(8, 12, 16, 24, 32, 48).forEach { step ->
                                FilterChip(
                                    selected = gridStepDp == step,
                                    onClick = {
                                        gridStepDp = step
                                        syncOverlay()
                                    },
                                    label = { Text("${step}dp") }
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tr("Reglas numéricas en bordes", "Edge DP Rulers"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(tr("Muestra marcas y medidas en dp arriba e izquierda", "Shows dp tick marks along top & left"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            DevSwitch(checked = showRulers, onCheckedChange = { showRulers = it; syncOverlay() })
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tr("Mira central (Crosshair)", "Center Crosshair"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(tr("Líneas de centrado horizontal y vertical", "Vertical & horizontal alignment guides"), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            DevSwitch(checked = showCrosshair, onCheckedChange = { showCrosshair = it; syncOverlay() })
                        }

                        Text(tr("Color de líneas", "Guide Color"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            palette.forEach { hex ->
                                val cInt = ColorFormatHelper.parseHexColor(hex) ?: 0xFF38BDF8.toInt()
                                val sel = selectedHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(cInt))
                                        .border(if (sel) 3.dp else 1.dp, if (sel) cs.onSurface else cs.outline, CircleShape)
                                        .clickable {
                                            selectedHex = hex
                                            syncOverlay()
                                        }
                                )
                            }
                        }

                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(tr("Opacidad", "Opacity"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("${(opacity * 100f).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                            }
                            Slider(
                                value = opacity,
                                onValueChange = { opacity = it; syncOverlay() },
                                valueRange = 0.2f..1f
                            )
                        }
                    }
                }
            }
        } else {
            // Device Display Spec Card
            item {
                DevHeroCard(accent = CategoryAccents.Performance) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("Métricas exactas de esta pantalla", "Exact Device Display Metrics"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill("${screen.widthPx}×${screen.heightPx} px", StatusTone.INFO)
                            StatusPill("${screen.widthDp}×${screen.heightDp} dp", StatusTone.ACTIVE)
                            StatusPill("sw${screen.smallestWidthDp}dp", StatusTone.INFO)
                            StatusPill("${screen.densityDpi} dpi (${String.format(Locale.US, "%.2fx", screen.density)})", StatusTone.WARNING)
                            StatusPill("${String.format(Locale.US, "%.2f", screen.diagonalInches)}\"", StatusTone.INFO)
                        }
                    }
                }
            }

            // DP <-> PX Converter
            item {
                DevCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr("Conversor DP ↔ PX (densidad real)", "DP ↔ PX Converter (device density)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = dpText,
                                onValueChange = { v ->
                                    dpText = v
                                    v.toFloatOrNull()?.let { d -> pxText = (d * screen.density).roundToInt().toString() }
                                },
                                label = { Text("DP / SP") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = pxText,
                                onValueChange = { v ->
                                    pxText = v
                                    v.toFloatOrNull()?.let { p -> dpText = String.format(Locale.US, "%.1f", p / screen.density) }
                                },
                                label = { Text("PX") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Live Font Measurer
            item {
                DevCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("Medidor de tamaño de fuente (SP)", "Font Size Measurer (SP)"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill("${fontSp.roundToInt()}sp · ${(fontSp * screen.scaledDensity).roundToInt()}px", StatusTone.ACTIVE)
                        }
                        Slider(value = fontSp, onValueChange = { fontSp = it }, valueRange = 8f..48f)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(11, 12, 14, 16, 20, 24, 32).forEach { spVal ->
                                FilterChip(
                                    selected = fontSp.roundToInt() == spVal,
                                    onClick = { fontSp = spVal.toFloat() },
                                    label = { Text("${spVal}sp") }
                                )
                            }
                            FilterChip(
                                selected = fontBold,
                                onClick = { fontBold = !fontBold },
                                label = { Text("Bold") }
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = sampleText.ifBlank { "DroidForge" },
                                fontSize = fontSp.sp,
                                fontWeight = if (fontBold) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        OutlinedTextField(
                            value = sampleText,
                            onValueChange = { sampleText = it },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            label = { Text(tr("Texto de muestra", "Sample Text")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. Universal Screen Text Extractor (Copy text from ANY screen via uiautomator)
// =========================================================================

@Composable
fun ScreenTextExtractorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var items by remember { mutableStateOf<List<ExtractedTextItem>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var capturing by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var deduplicate by remember { mutableStateOf(true) }
    var reverseOrder by remember { mutableStateOf(false) }

    fun capture(delaySec: Int) {
        if (capturing) return
        scope.launch {
            capturing = true
            errorMsg = null
            if (delaySec > 0) {
                for (s in delaySec downTo 1) {
                    countdown = s
                    delay(1000L)
                }
                countdown = 0
            }
            val (list, err) = withContext(Dispatchers.IO) { ScreenTextExtractor.captureScreenTexts() }
            items = list
            errorMsg = err.takeIf { it.isNotBlank() }
            capturing = false
        }
    }

    val visible = remember(items, query, deduplicate, reverseOrder) {
        val q = query.trim().lowercase()
        var seq = items.filter { q.isEmpty() || it.text.lowercase().contains(q) || it.resourceId.lowercase().contains(q) }
        if (deduplicate) seq = seq.distinctBy { it.text }
        if (reverseOrder) seq = seq.reversed()
        seq
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DevHeroCard(accent = CategoryAccents.Automation) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ToolIconBadge(icon = Icons.Filled.TextFields, accent = CategoryAccents.Automation, size = 46.dp, iconSize = 23.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = tr("Copiar Texto de Pantalla", "Universal Screen Text Copy"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "Extrae todos los textos visibles de cualquier app (incluso si bloquea seleccionar texto).",
                                    "Extracts all on-screen text from any app (even when selection is disabled)."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !capturing,
                            onClick = { capture(0) },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text(if (capturing && countdown == 0) tr("Extrayendo…", "Extracting…") else tr("Capturar ahora", "Capture Now"), maxLines = 1, softWrap = false)
                        }
                        FilledTonalButton(
                            enabled = !capturing,
                            onClick = { capture(4) },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Icon(Icons.Filled.Timer, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (countdown > 0) "${countdown}s…" else tr("Capturar en 4s", "Capture in 4s"), maxLines = 1, softWrap = false)
                        }
                    }

                    if (visible.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(selected = deduplicate, onClick = { deduplicate = !deduplicate }, label = { Text(tr("Sin duplicados", "Deduplicate"), maxLines = 1, softWrap = false) })
                            FilterChip(selected = reverseOrder, onClick = { reverseOrder = !reverseOrder }, label = { Text(tr("Invertir orden", "Reverse"), maxLines = 1, softWrap = false) })
                            FilledTonalButton(
                                onClick = { copyToClipboard(context, "Screen Text", visible.joinToString("\n") { it.text }) },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, null, Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${tr("Copiar todo", "Copy All")} (${visible.size})", maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error) }
                }
            }
        }

        if (items.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text(tr("Filtrar textos extraídos…", "Search extracted texts…")) },
                    leadingIcon = { Icon(Icons.Filled.Search, null) }
                )
            }
            items(visible) { item ->
                DevCard(onClick = { copyToClipboard(context, "Text", item.text) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = listOf(item.sourceClass, item.resourceId.takeIf { it.isNotBlank() }?.let { "id/$it" })
                                    .filterNotNull().joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Filled.ContentCopy, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

// =========================================================================
// 4. Developer Utility Lab (JSON Formatter, Hash/Codec, Multiline, getprop & VM)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DevUtilityLabScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var activeTab by remember { mutableIntStateOf(0) } // 0=JSON, 1=Hash/Codec, 2=Multiline, 3=getprop & VM

    // JSON state
    var jsonText by remember { mutableStateOf("{\"app\":\"DroidForge\",\"version\":\"4.1.0\",\"features\":[\"AXML\",\"DEX\",\"ColorPicker\"]}") }
    var jsonError by remember { mutableStateOf<String?>(null) }

    // Hash/Codec state
    var codecInput by remember { mutableStateOf("DroidForge") }
    var decodedPreview by remember { mutableStateOf<String?>(null) }

    // Multiline state
    var multiText by remember { mutableStateOf("banana\napple\n  cherry  \napple\n\ndate") }
    var prefixText by remember { mutableStateOf("") }
    var suffixText by remember { mutableStateOf("") }

    // getprop & VM state
    var sysSnapshot by remember { mutableStateOf<SystemInfoProSnapshot?>(null) }
    var props by remember { mutableStateOf<List<SystemPropEntry>>(emptyList()) }
    var propQuery by remember { mutableStateOf("") }
    var loadingProps by remember { mutableStateOf(false) }

    LaunchedEffect(activeTab) {
        if (activeTab == 3 && sysSnapshot == null) {
            loadingProps = true
            val (snap, pList) = withContext(Dispatchers.IO) {
                SystemInfoProReader.readSystemSnapshot(context) to SystemInfoProReader.readGetProp()
            }
            sysSnapshot = snap
            props = pList
            loadingProps = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = activeTab == 0, onClick = { activeTab = 0 }, leadingIcon = { Icon(Icons.Filled.DataObject, null, Modifier.size(16.dp)) }, label = { Text("JSON", maxLines = 1, softWrap = false) })
                FilterChip(selected = activeTab == 1, onClick = { activeTab = 1 }, leadingIcon = { Icon(Icons.Filled.Key, null, Modifier.size(16.dp)) }, label = { Text("Hash / Base64", maxLines = 1, softWrap = false) })
                FilterChip(selected = activeTab == 2, onClick = { activeTab = 2 }, leadingIcon = { Icon(Icons.Filled.TextFields, null, Modifier.size(16.dp)) }, label = { Text(tr("Multilínea", "Multiline"), maxLines = 1, softWrap = false) })
                FilterChip(selected = activeTab == 3, onClick = { activeTab = 3 }, leadingIcon = { Icon(Icons.Filled.Info, null, Modifier.size(16.dp)) }, label = { Text("getprop & VM", maxLines = 1, softWrap = false) })
            }
        }

        when (activeTab) {
            0 -> {
                item {
                    DevCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("Formateador y Validador JSON", "JSON Formatter & Validator"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusPill(
                                    label = if (jsonError == null) tr("Listo", "Valid") else tr("Error", "Error"),
                                    tone = if (jsonError == null) StatusTone.ACTIVE else StatusTone.DANGER
                                )
                            }
                            OutlinedTextField(
                                value = jsonText,
                                onValueChange = { jsonText = it; jsonError = null },
                                modifier = Modifier.fillMaxWidth().height(230.dp),
                                shape = RoundedCornerShape(14.dp),
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                            )
                            jsonError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = cs.error) }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        val (ok, err) = DevUtilityLab.formatJson(jsonText, 2)
                                        if (ok != null) { jsonText = ok; jsonError = null } else jsonError = err
                                    },
                                    shape = RoundedCornerShape(999.dp)
                                ) { Text(tr("Formatear", "Format")) }
                                FilledTonalButton(
                                    onClick = {
                                        val (ok, err) = DevUtilityLab.minifyJson(jsonText)
                                        if (ok != null) { jsonText = ok; jsonError = null } else jsonError = err
                                    },
                                    shape = RoundedCornerShape(999.dp)
                                ) { Text(tr("Minificar", "Minify")) }
                                OutlinedButton(
                                    onClick = { copyToClipboard(context, "JSON", jsonText) },
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Copiar", "Copy"))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val pasted = pasteFromClipboard(context)
                                        if (pasted.isNotEmpty()) { jsonText = pasted; jsonError = null }
                                    },
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Icon(Icons.Filled.ContentPaste, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Pegar", "Paste"))
                                }
                                OutlinedButton(
                                    onClick = { jsonText = ""; jsonError = null },
                                    shape = RoundedCornerShape(999.dp)
                                ) { Icon(Icons.Filled.DeleteSweep, null, Modifier.size(16.dp)) }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    DevCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(tr("Texto de entrada", "Input Text"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = codecInput,
                                onValueChange = { codecInput = it; decodedPreview = null },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 5,
                                shape = RoundedCornerShape(14.dp),
                                placeholder = { Text(tr("Escribe texto, Base64 o URL…", "Enter text, Base64 or URL…")) }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = {
                                        decodedPreview = DevUtilityLab.base64Decode(codecInput)
                                            ?: AppLocaleManager.tr(context, "Base64 inválido", "Invalid Base64")
                                    },
                                    shape = RoundedCornerShape(999.dp)
                                ) { Text("Base64 Decode") }
                                FilledTonalButton(
                                    onClick = {
                                        decodedPreview = DevUtilityLab.urlDecode(codecInput)
                                            ?: AppLocaleManager.tr(context, "URL inválida", "Invalid URL")
                                    },
                                    shape = RoundedCornerShape(999.dp)
                                ) { Text("URL Decode") }
                            }
                            decodedPreview?.let { dec ->
                                ColorCodeRow("Decoded", dec) { copyToClipboard(context, "Decoded", dec) }
                            }
                        }
                    }
                }
                item {
                    val md5 = remember(codecInput) { DevUtilityLab.hashHex(codecInput, "MD5") }
                    val sha1 = remember(codecInput) { DevUtilityLab.hashHex(codecInput, "SHA-1") }
                    val sha256 = remember(codecInput) { DevUtilityLab.hashHex(codecInput, "SHA-256") }
                    val sha512 = remember(codecInput) { DevUtilityLab.hashHex(codecInput, "SHA-512") }
                    val b64 = remember(codecInput) { DevUtilityLab.base64Encode(codecInput) }
                    val urlEnc = remember(codecInput) { DevUtilityLab.urlEncode(codecInput) }
                    val hex = remember(codecInput) { DevUtilityLab.hexEncode(codecInput.take(256)) }

                    DevCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ColorCodeRow("MD5", md5) { copyToClipboard(context, "MD5", md5) }
                            ColorCodeRow("SHA-1", sha1) { copyToClipboard(context, "SHA-1", sha1) }
                            ColorCodeRow("SHA-256", sha256) { copyToClipboard(context, "SHA-256", sha256) }
                            ColorCodeRow("SHA-512", sha512) { copyToClipboard(context, "SHA-512", sha512) }
                            ColorCodeRow("Base64 Encode", b64) { copyToClipboard(context, "Base64", b64) }
                            ColorCodeRow("URL Encode", urlEnc) { copyToClipboard(context, "URL", urlEnc) }
                            ColorCodeRow("UTF-8 HEX", hex) { copyToClipboard(context, "HEX", hex) }
                        }
                    }
                }
            }

            2 -> {
                item {
                    val stats = remember(multiText) { DevUtilityLab.stats(multiText) }
                    DevCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(tr("Procesador de texto multilínea", "Multiline Text Processor"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusPill("${stats.lines}L · ${stats.words}W · ${stats.chars}C", StatusTone.INFO)
                            }
                            OutlinedTextField(
                                value = multiText,
                                onValueChange = { multiText = it },
                                modifier = Modifier.fillMaxWidth().height(190.dp),
                                shape = RoundedCornerShape(14.dp),
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = false, onClick = { multiText = DevUtilityLab.trimLines(multiText) }, label = { Text("Trim") })
                                FilterChip(selected = false, onClick = { multiText = DevUtilityLab.removeBlankLines(multiText) }, label = { Text(tr("Sin vacías", "Drop Blanks")) })
                                FilterChip(selected = false, onClick = { multiText = DevUtilityLab.deduplicateLines(multiText) }, label = { Text(tr("Sin duplicados", "Unique")) })
                                FilterChip(selected = false, onClick = { multiText = DevUtilityLab.sortLines(multiText, false) }, label = { Text("A → Z") })
                                FilterChip(selected = false, onClick = { multiText = DevUtilityLab.sortLines(multiText, true) }, label = { Text("Z → A") })
                                FilterChip(selected = false, onClick = { multiText = DevUtilityLab.reverseLines(multiText) }, label = { Text(tr("Invertir", "Reverse")) })
                                FilterChip(selected = false, onClick = { multiText = multiText.uppercase(Locale.getDefault()) }, label = { Text("UPPER") })
                                FilterChip(selected = false, onClick = { multiText = multiText.lowercase(Locale.getDefault()) }, label = { Text("lower") })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = prefixText,
                                    onValueChange = { prefixText = it },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    label = { Text(tr("Prefijo", "Prefix")) },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = suffixText,
                                    onValueChange = { suffixText = it },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    label = { Text(tr("Sufijo", "Suffix")) },
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { multiText = DevUtilityLab.wrapLines(multiText, prefixText, suffixText) },
                                    shape = RoundedCornerShape(999.dp)
                                ) { Text("+") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { copyToClipboard(context, "Text", multiText) }, shape = RoundedCornerShape(999.dp)) {
                                    Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Copiar", "Copy"))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val p = pasteFromClipboard(context)
                                        if (p.isNotEmpty()) multiText = p
                                    },
                                    shape = RoundedCornerShape(999.dp)
                                ) { Text(tr("Pegar", "Paste")) }
                            }
                        }
                    }
                }
            }

            else -> {
                if (loadingProps) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    sysSnapshot?.let { snap ->
                        item {
                            DevHeroCard(accent = CategoryAccents.Device) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(tr("Entorno VM, Kernel y Red", "VM, Kernel & Network"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        IconButton(onClick = {
                                            scope.launch {
                                                loadingProps = true
                                                val (s, p) = withContext(Dispatchers.IO) {
                                                    SystemInfoProReader.readSystemSnapshot(context) to SystemInfoProReader.readGetProp()
                                                }
                                                sysSnapshot = s; props = p; loadingProps = false
                                            }
                                        }) { Icon(Icons.Filled.Refresh, null) }
                                    }
                                    ColorCodeRow("VM / Runtime", "${snap.vmName} ${snap.vmVersion}") { copyToClipboard(context, "VM", "${snap.vmName} ${snap.vmVersion}") }
                                    ColorCodeRow("ABIs / Hardware", "${snap.abis} · ${snap.hardware} (${snap.board})") { copyToClipboard(context, "ABIs", snap.abis) }
                                    ColorCodeRow("Build Fingerprint", snap.fingerprint) { copyToClipboard(context, "Fingerprint", snap.fingerprint) }
                                    ColorCodeRow("Linux Kernel", snap.kernelVersion) { copyToClipboard(context, "Kernel", snap.kernelVersion) }
                                    if (snap.baseband.isNotBlank()) {
                                        ColorCodeRow("Baseband", snap.baseband) { copyToClipboard(context, "Baseband", snap.baseband) }
                                    }
                                    if (snap.ipv4List.isNotEmpty()) {
                                        ColorCodeRow("IPv4", snap.ipv4List.joinToString("\n")) { copyToClipboard(context, "IPv4", snap.ipv4List.joinToString(", ")) }
                                    }
                                    if (snap.ipv6List.isNotEmpty()) {
                                        ColorCodeRow("IPv6", snap.ipv6List.take(3).joinToString("\n")) { copyToClipboard(context, "IPv6", snap.ipv6List.joinToString(", ")) }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = propQuery,
                            onValueChange = { propQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            placeholder = { Text(tr("Buscar en ${props.size} propiedades getprop…", "Search ${props.size} getprop properties…")) },
                            leadingIcon = { Icon(Icons.Filled.Search, null) }
                        )
                    }
                    val filteredProps = props.filter {
                        propQuery.isBlank() || it.key.contains(propQuery.trim(), true) || it.value.contains(propQuery.trim(), true)
                    }.take(160)
                    items(filteredProps, key = { it.key }) { entry ->
                        DevCard(onClick = { copyToClipboard(context, entry.key, "${entry.key}=${entry.value}") }) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(entry.key, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, color = cs.primary, fontWeight = FontWeight.Bold)
                                Text(entry.value.ifBlank { "(vacío)" }, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
