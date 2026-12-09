package dev.anjelojcr.slimdroid.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import java.io.File
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.NetworkInterface
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// =========================================================================
// 1. Color Picker Conversions (HEX, ARGB, RGB, CMYK, HSL) & Screen Capture
// =========================================================================

data class ColorDetails(
    val colorInt: Int,
    val hexRgb: String,
    val hexArgb: String,
    val alpha: Int,
    val red: Int,
    val green: Int,
    val blue: Int,
    val cmyk: String,
    val hsl: String
)

object ColorFormatHelper {

    fun analyze(colorInt: Int): ColorDetails {
        val a = (colorInt ushr 24) and 0xFF
        val r = (colorInt ushr 16) and 0xFF
        val g = (colorInt ushr 8) and 0xFF
        val b = colorInt and 0xFF

        val hexRgb = String.format(Locale.US, "#%02X%02X%02X", r, g, b)
        val hexArgb = String.format(Locale.US, "#%02X%02X%02X%02X", a, r, g, b)

        // CMYK
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val k = 1f - max(rf, max(gf, bf))
        val c: Float
        val m: Float
        val y: Float
        if (k >= 0.9999f) {
            c = 0f; m = 0f; y = 0f
        } else {
            val inv = 1f - k
            c = (1f - rf - k) / inv
            m = (1f - gf - k) / inv
            y = (1f - bf - k) / inv
        }
        val cmykStr = String.format(
            Locale.US,
            "C %d%% · M %d%% · Y %d%% · K %d%%",
            (c * 100f).roundToInt(),
            (m * 100f).roundToInt(),
            (y * 100f).roundToInt(),
            (k * 100f).roundToInt()
        )

        // HSL
        val cMax = max(rf, max(gf, bf))
        val cMin = min(rf, min(gf, bf))
        val delta = cMax - cMin
        val l = (cMax + cMin) / 2f
        val s = if (delta == 0f) 0f else delta / (1f - kotlin.math.abs(2f * l - 1f))
        var h = when {
            delta == 0f -> 0f
            cMax == rf -> 60f * (((gf - bf) / delta) % 6f)
            cMax == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }
        if (h < 0f) h += 360f
        val hslStr = String.format(
            Locale.US,
            "H %d° · S %d%% · L %d%%",
            h.roundToInt(),
            (s * 100f).roundToInt(),
            (l * 100f).roundToInt()
        )

        return ColorDetails(
            colorInt = colorInt,
            hexRgb = hexRgb,
            hexArgb = hexArgb,
            alpha = a,
            red = r,
            green = g,
            blue = b,
            cmyk = cmykStr,
            hsl = hslStr
        )
    }

    fun parseHexColor(input: String): Int? {
        val cleaned = input.trim().removePrefix("#")
        return when (cleaned.length) {
            6 -> runCatching { (0xFF000000L or cleaned.toLong(16)).toInt() }.getOrNull()
            8 -> runCatching { cleaned.toLong(16).toInt() }.getOrNull()
            else -> null
        }
    }
}

object ScreenCaptureHelper {

    fun captureScreenBitmap(context: Context): Pair<Bitmap?, String> {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            return null to "Requiere Shizuku/Root para capturar pantalla directa (o elige una imagen de galería)"
        }
        val tmpShell = "/data/local/tmp/droidforge_colorpick.png"
        val localCache = File(context.cacheDir, "droidforge_colorpick.png")
        val cmd = "screencap -p $tmpShell && chmod 644 $tmpShell && cp $tmpShell '${localCache.absolutePath}' && rm -f $tmpShell"
        val res = CommandExecutor.execute(arrayOf("sh", "-c", cmd))
        if (!localCache.exists() || localCache.length() < 64L) {
            // Fallback: cat via shell directly into cache if cp permission blocked
            val res2 = CommandExecutor.execute(arrayOf("sh", "-c", "screencap -p $tmpShell && cat $tmpShell | base64 && rm -f $tmpShell"))
            val b64 = res2.output.trim()
            if (b64.length > 64) {
                val decoded = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
                if (decoded != null && decoded.isNotEmpty()) {
                    val bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                    if (bmp != null) return bmp to ""
                }
            }
            return null to (res.output.ifBlank { "No se pudo capturar la pantalla con screencap" })
        }
        val bmp = runCatching { BitmapFactory.decodeFile(localCache.absolutePath) }.getOrNull()
        return if (bmp != null) bmp to "" else (null to "Error decodificando captura PNG")
    }
}

// =========================================================================
// 2. Design Overlay Preferences (Grid Guides + Screen Ruler + Crosshair)
// =========================================================================

object DesignOverlayPrefs {
    private const val PREFS = "droidforge_design_overlay"
    private const val KEY_GRID_STEP_DP = "grid_step_dp"
    private const val KEY_SHOW_RULERS = "show_rulers"
    private const val KEY_SHOW_CROSSHAIR = "show_crosshair"
    private const val KEY_COLOR_HEX = "color_hex"
    private const val KEY_OPACITY = "opacity"

    fun getGridStepDp(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_GRID_STEP_DP, 16)

    fun setGridStepDp(context: Context, dp: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_GRID_STEP_DP, dp.coerceIn(4, 96)).apply()
    }

    fun isShowRulers(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SHOW_RULERS, true)

    fun setShowRulers(context: Context, show: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SHOW_RULERS, show).apply()
    }

    fun isShowCrosshair(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SHOW_CROSSHAIR, false)

    fun setShowCrosshair(context: Context, show: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SHOW_CROSSHAIR, show).apply()
    }

    fun getColorHex(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_COLOR_HEX, "#38BDF8") ?: "#38BDF8"

    fun setColorHex(context: Context, hex: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_COLOR_HEX, hex).apply()
    }

    fun getOpacity(context: Context): Float =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_OPACITY, 0.55f)

    fun setOpacity(context: Context, opacity: Float) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putFloat(KEY_OPACITY, opacity.coerceIn(0.15f, 1f)).apply()
    }
}

// =========================================================================
// 3. Developer Utility Lab (JSON Formatter, Hash/Codec, Multiline Processor)
// =========================================================================

data class TextStats(
    val lines: Int,
    val nonEmptyLines: Int,
    val words: Int,
    val chars: Int
)

object DevUtilityLab {

    fun formatJson(raw: String, indentSpaces: Int = 2): Pair<String?, String?> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null to "JSON vacío"
        return try {
            val formatted = prettyPrintJson(trimmed, indentSpaces)
            formatted to null
        } catch (e: Exception) {
            null to (e.message ?: "JSON inválido")
        }
    }

    fun minifyJson(raw: String): Pair<String?, String?> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null to "JSON vacío"
        return try {
            minifyJsonStrict(trimmed) to null
        } catch (e: Exception) {
            null to (e.message ?: "JSON inválido")
        }
    }

    /**
     * Pure Kotlin JSON validator + pretty-printer (works identically on Android & JVM tests).
     */
    internal fun prettyPrintJson(input: String, indentSpaces: Int): String {
        val parser = JsonTokenValidator(input)
        parser.validate()
        val sb = StringBuilder(input.length + 64)
        var indent = 0
        var inString = false
        var escape = false
        val unit = " ".repeat(indentSpaces.coerceIn(0, 8))

        for (i in input.indices) {
            val ch = input[i]
            if (inString) {
                sb.append(ch)
                if (escape) {
                    escape = false
                } else if (ch == '\\') {
                    escape = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> {
                    inString = true
                    sb.append(ch)
                }
                '{', '[' -> {
                    sb.append(ch)
                    val nextNonWs = nextNonWhitespace(input, i + 1)
                    if ((ch == '{' && nextNonWs != '}') || (ch == '[' && nextNonWs != ']')) {
                        indent++
                        sb.append('\n')
                        repeat(indent) { sb.append(unit) }
                    }
                }
                '}', ']' -> {
                    val prevNonWs = prevNonWhitespace(input, i - 1)
                    if ((ch == '}' && prevNonWs != '{') || (ch == ']' && prevNonWs != '[')) {
                        indent = (indent - 1).coerceAtLeast(0)
                        sb.append('\n')
                        repeat(indent) { sb.append(unit) }
                    }
                    sb.append(ch)
                }
                ',' -> {
                    sb.append(",\n")
                    repeat(indent) { sb.append(unit) }
                }
                ':' -> sb.append(": ")
                ' ', '\t', '\n', '\r' -> {}
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    internal fun minifyJsonStrict(input: String): String {
        JsonTokenValidator(input).validate()
        val sb = StringBuilder(input.length)
        var inString = false
        var escape = false
        for (ch in input) {
            if (inString) {
                sb.append(ch)
                if (escape) escape = false
                else if (ch == '\\') escape = true
                else if (ch == '"') inString = false
            } else {
                when (ch) {
                    '"' -> {
                        inString = true
                        sb.append(ch)
                    }
                    ' ', '\t', '\n', '\r' -> {}
                    else -> sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    private fun nextNonWhitespace(s: String, start: Int): Char? {
        for (i in start until s.length) {
            if (!s[i].isWhitespace()) return s[i]
        }
        return null
    }

    private fun prevNonWhitespace(s: String, start: Int): Char? {
        for (i in start downTo 0) {
            if (!s[i].isWhitespace()) return s[i]
        }
        return null
    }

    private class JsonTokenValidator(private val src: String) {
        private var pos = 0

        fun validate() {
            skipWs()
            if (pos >= src.length) throw IllegalArgumentException("JSON vacío")
            parseValue()
            skipWs()
            if (pos < src.length) throw IllegalArgumentException("Carácter inesperado '${src[pos]}' en posición $pos")
        }

        private fun parseValue() {
            skipWs()
            if (pos >= src.length) throw IllegalArgumentException("Fin inesperado en posición $pos")
            when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> expectLiteral("true")
                'f' -> expectLiteral("false")
                'n' -> expectLiteral("null")
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Token inválido '${src[pos]}' en posición $pos")
            }
        }

        private fun parseObject() {
            pos++ // '{'
            skipWs()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return
            }
            while (true) {
                skipWs()
                if (pos >= src.length || src[pos] != '"') {
                    throw IllegalArgumentException("Se esperaba clave entre comillas en posición $pos")
                }
                parseString()
                skipWs()
                if (pos >= src.length || src[pos] != ':') {
                    throw IllegalArgumentException("Se esperaba ':' en posición $pos")
                }
                pos++
                parseValue()
                skipWs()
                if (pos >= src.length) throw IllegalArgumentException("Objeto sin cerrar '}'")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return
                    }
                    else -> throw IllegalArgumentException("Se esperaba ',' o '}' en posición $pos")
                }
            }
        }

        private fun parseArray() {
            pos++ // '['
            skipWs()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return
            }
            while (true) {
                parseValue()
                skipWs()
                if (pos >= src.length) throw IllegalArgumentException("Array sin cerrar ']'")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return
                    }
                    else -> throw IllegalArgumentException("Se esperaba ',' o ']' en posición $pos")
                }
            }
        }

        private fun parseString() {
            pos++ // opening quote
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return
                if (ch == '\\') {
                    if (pos >= src.length) throw IllegalArgumentException("Escape incompleto al final")
                    val esc = src[pos++]
                    if (esc == 'u') {
                        if (pos + 4 > src.length) throw IllegalArgumentException("Escape unicode \\u incompleto")
                        repeat(4) {
                            val h = src[pos++]
                            if (h !in '0'..'9' && h !in 'a'..'f' && h !in 'A'..'F') {
                                throw IllegalArgumentException("Hex inválido '$h' en escape unicode")
                            }
                        }
                    } else if (esc !in "\"\\/bfnrt") {
                        throw IllegalArgumentException("Escape inválido '\\$esc' en posición ${pos - 1}")
                    }
                } else if (ch < ' ') {
                    throw IllegalArgumentException("Carácter de control sin escapar en cadena")
                }
            }
            throw IllegalArgumentException("Cadena sin comilla de cierre")
        }

        private fun parseNumber() {
            if (src[pos] == '-') pos++
            if (pos >= src.length || src[pos] !in '0'..'9') {
                throw IllegalArgumentException("Número inválido en posición $pos")
            }
            if (src[pos] == '0') {
                pos++
            } else {
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && src[pos] == '.') {
                pos++
                if (pos >= src.length || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Decimal inválido en posición $pos")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                if (pos >= src.length || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Exponente inválido en posición $pos")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
        }

        private fun expectLiteral(lit: String) {
            if (!src.startsWith(lit, pos)) {
                throw IllegalArgumentException("Se esperaba '$lit' en posición $pos")
            }
            pos += lit.length
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }

    fun hashHex(text: String, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun base64Encode(text: String): String {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val out = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i++].toInt() and 0xFF
            val hasB1 = i < bytes.size
            val b1 = if (hasB1) bytes[i++].toInt() and 0xFF else 0
            val hasB2 = i < bytes.size
            val b2 = if (hasB2) bytes[i++].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            out.append(B64_ALPHABET[(triple ushr 18) and 0x3F])
            out.append(B64_ALPHABET[(triple ushr 12) and 0x3F])
            out.append(if (hasB1) B64_ALPHABET[(triple ushr 6) and 0x3F] else '=')
            out.append(if (hasB2) B64_ALPHABET[triple and 0x3F] else '=')
        }
        return out.toString()
    }

    fun base64Decode(encoded: String): String? = runCatching {
        val clean = encoded.filterNot { it.isWhitespace() }
        if (clean.isEmpty()) return@runCatching ""
        if (clean.length % 4 != 0) return@runCatching null
        val table = IntArray(128) { -1 }
        for (idx in B64_ALPHABET.indices) table[B64_ALPHABET[idx].code] = idx
        val out = ByteArray((clean.length / 4) * 3)
        var outLen = 0
        var i = 0
        while (i < clean.length) {
            val c0 = clean[i].code
            val c1 = clean[i + 1].code
            val c2 = clean[i + 2]
            val c3 = clean[i + 3]
            if (c0 >= 128 || c1 >= 128 || table[c0] < 0 || table[c1] < 0) return@runCatching null
            val v0 = table[c0]
            val v1 = table[c1]
            val v2 = if (c2 == '=') 0 else if (c2.code < 128 && table[c2.code] >= 0) table[c2.code] else return@runCatching null
            val v3 = if (c3 == '=') 0 else if (c3.code < 128 && table[c3.code] >= 0) table[c3.code] else return@runCatching null
            val triple = (v0 shl 18) or (v1 shl 12) or (v2 shl 6) or v3
            out[outLen++] = ((triple ushr 16) and 0xFF).toByte()
            if (c2 != '=') out[outLen++] = ((triple ushr 8) and 0xFF).toByte()
            if (c3 != '=') out[outLen++] = (triple and 0xFF).toByte()
            i += 4
        }
        String(out, 0, outLen, Charsets.UTF_8)
    }.getOrNull()

    fun urlEncode(text: String): String = URLEncoder.encode(text, "UTF-8")

    fun urlDecode(text: String): String? = runCatching { URLDecoder.decode(text, "UTF-8") }.getOrNull()

    fun hexEncode(text: String): String =
        text.toByteArray(Charsets.UTF_8).joinToString(" ") { "%02X".format(it) }

    fun trimLines(text: String): String =
        text.lines().joinToString("\n") { it.trim() }

    fun removeBlankLines(text: String): String =
        text.lines().filter { it.isNotBlank() }.joinToString("\n")

    fun deduplicateLines(text: String): String =
        text.lines().distinct().joinToString("\n")

    fun sortLines(text: String, descending: Boolean = false): String {
        val list = text.lines()
        val sorted = if (descending) list.sortedDescending() else list.sorted()
        return sorted.joinToString("\n")
    }

    fun reverseLines(text: String): String =
        text.lines().reversed().joinToString("\n")

    fun wrapLines(text: String, prefix: String, suffix: String): String =
        text.lines().joinToString("\n") { "$prefix$it$suffix" }

    fun stats(text: String): TextStats {
        if (text.isEmpty()) return TextStats(0, 0, 0, 0)
        val lines = text.lines()
        val nonEmpty = lines.count { it.isNotBlank() }
        val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        return TextStats(lines.size, nonEmpty, words, text.length)
    }
}

// =========================================================================
// 4. System Properties (`getprop`), VM, Screen Metrics & Network Reader
// =========================================================================

data class SystemPropEntry(val key: String, val value: String)

data class ScreenMetricsInfo(
    val widthPx: Int,
    val heightPx: Int,
    val widthDp: Int,
    val heightDp: Int,
    val smallestWidthDp: Int,
    val density: Float,
    val densityDpi: Int,
    val scaledDensity: Float,
    val diagonalInches: Double
)

data class SystemInfoProSnapshot(
    val vmName: String,
    val vmVersion: String,
    val kernelVersion: String,
    val fingerprint: String,
    val abis: String,
    val baseband: String,
    val board: String,
    val hardware: String,
    val ipv4List: List<String>,
    val ipv6List: List<String>,
    val screen: ScreenMetricsInfo
)

object SystemInfoProReader {

    fun readGetProp(): List<SystemPropEntry> {
        val raw = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            CommandExecutor.execute(arrayOf("getprop")).output
        } else {
            runCatching {
                val p = ProcessBuilder("getprop").redirectErrorStream(true).start()
                p.inputStream.bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
        return parseGetProp(raw)
    }

    internal fun parseGetProp(raw: String): List<SystemPropEntry> {
        val regex = Regex("""^\[([^\]]+)]:\s*\[(.*)]$""")
        val out = mutableListOf<SystemPropEntry>()
        for (line in raw.lineSequence()) {
            val m = regex.find(line.trim()) ?: continue
            out.add(SystemPropEntry(m.groupValues[1], m.groupValues[2]))
        }
        return out.sortedBy { it.key }
    }

    @Suppress("DEPRECATION")
    fun readScreenMetrics(context: Context): ScreenMetricsInfo {
        val dm = context.resources.displayMetrics
        val cfg = context.resources.configuration
        val wPx = dm.widthPixels
        val hPx = dm.heightPixels
        val xIn = if (dm.xdpi > 10f) wPx / dm.xdpi.toDouble() else wPx / dm.densityDpi.toDouble()
        val yIn = if (dm.ydpi > 10f) hPx / dm.ydpi.toDouble() else hPx / dm.densityDpi.toDouble()
        val diag = hypot(xIn, yIn)
        return ScreenMetricsInfo(
            widthPx = wPx,
            heightPx = hPx,
            widthDp = (wPx / dm.density).roundToInt(),
            heightDp = (hPx / dm.density).roundToInt(),
            smallestWidthDp = cfg.smallestScreenWidthDp,
            density = dm.density,
            densityDpi = dm.densityDpi,
            scaledDensity = dm.scaledDensity,
            diagonalInches = diag
        )
    }

    fun readSystemSnapshot(context: Context): SystemInfoProSnapshot {
        val kernel = runCatching { File("/proc/version").readText().trim() }
            .getOrElse { System.getProperty("os.version").orEmpty() }
        val ipv4 = mutableListOf<String>()
        val ipv6 = mutableListOf<String>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val ni = ifaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val addrs = ni.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    val host = addr.hostAddress?.substringBefore('%') ?: continue
                    if (addr is Inet4Address) ipv4.add("${ni.name}: $host")
                    else if (addr is Inet6Address && !addr.isLinkLocalAddress) ipv6.add("${ni.name}: $host")
                }
            }
        }
        return SystemInfoProSnapshot(
            vmName = System.getProperty("java.vm.name").orEmpty().ifBlank { "ART" },
            vmVersion = System.getProperty("java.vm.version").orEmpty().ifBlank { "?" },
            kernelVersion = kernel,
            fingerprint = Build.FINGERPRINT.orEmpty(),
            abis = Build.SUPPORTED_ABIS.joinToString(", "),
            baseband = runCatching { Build.getRadioVersion().orEmpty() }.getOrDefault(""),
            board = Build.BOARD.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            ipv4List = ipv4,
            ipv6List = ipv6,
            screen = readScreenMetrics(context)
        )
    }
}

// =========================================================================
// 5. Screen Text Extractor (Universal On-Screen Text Copy via uiautomator)
// =========================================================================

data class ExtractedTextItem(
    val text: String,
    val sourceClass: String,
    val resourceId: String,
    val packageName: String
)

object ScreenTextExtractor {

    fun captureScreenTexts(): Pair<List<ExtractedTextItem>, String> {
        val (nodes, err) = LayoutInspectorManager.captureCurrentHierarchy()
        if (err.isNotBlank() && nodes.isEmpty()) return emptyList<ExtractedTextItem>() to err
        return extractFromNodes(nodes) to ""
    }

    internal fun extractFromNodes(nodes: List<UiHierarchyNode>): List<ExtractedTextItem> {
        val out = mutableListOf<ExtractedTextItem>()
        for (n in nodes) {
            val primary = n.text.trim()
            val desc = n.contentDesc.trim()
            if (primary.isNotEmpty()) {
                out.add(ExtractedTextItem(primary, n.className, n.resourceId, n.packageName))
            } else if (desc.isNotEmpty()) {
                out.add(ExtractedTextItem(desc, n.className, n.resourceId, n.packageName))
            }
        }
        return out
    }
}
