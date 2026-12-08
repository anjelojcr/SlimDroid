package dev.anjelojcr.slimdroid.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Environment
import android.telephony.TelephonyManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class WifiNetworkEntry(
    val ssid: String,
    val password: String?,
    val security: String
) {
    fun toQrPayload(): String {
        val sec = when {
            security.contains("WPA", ignoreCase = true) || security.contains("SAE", ignoreCase = true) -> "WPA"
            security.contains("WEP", ignoreCase = true) -> "WEP"
            password.isNullOrBlank() -> "nopass"
            else -> "WPA"
        }
        val escSsid = ssid.replace("\\", "\\\\").replace(";", "\\;").replace(":", "\\:")
        val escPass = password.orEmpty().replace("\\", "\\\\").replace(";", "\\;").replace(":", "\\:")
        return "WIFI:T:$sec;S:$escSsid;P:$escPass;;"
    }
}

object WifiPasswordsManager {
    private val configPaths = listOf(
        "/data/misc/apexdata/com.android.wifi/WifiConfigStore.xml",
        "/data/misc/wifi/WifiConfigStore.xml"
    )

    fun readSavedNetworks(): Pair<List<WifiNetworkEntry>, String?> {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = true)) {
            return emptyList<WifiNetworkEntry>() to "Requires Root (su) or Shizuku"
        }

        // Try reading WifiConfigStore.xml directly (Root / Shizuku-Root)
        for (path in configPaths) {
            val res = CommandExecutor.execute(arrayOf("cat", path))
            if (res.isSuccess && res.output.contains("<Network>")) {
                val parsed = parseWifiConfigXml(res.output)
                if (parsed.isNotEmpty()) return parsed to null
            }
        }

        // Fallback: cmd wifi list-networks (works on ADB Shizuku, lists SSIDs + security without PSK)
        val cmdRes = CommandExecutor.execute(arrayOf("cmd", "wifi", "list-networks"))
        if (cmdRes.isSuccess && cmdRes.output.isNotBlank()) {
            val parsed = cmdRes.output.lineSequence()
                .drop(1)
                .mapNotNull { line ->
                    val parts = line.trim().split(Regex("\\s{2,}"))
                    if (parts.size < 2) null
                    else WifiNetworkEntry(
                        ssid = parts[1].trim('"'),
                        password = null,
                        security = parts.getOrNull(2)?.trim().orEmpty().ifBlank { "Saved (Root needed for PSK)" }
                    )
                }
                .toList()
            return parsed to "Showing saved SSIDs via ADB shell. Root access is required by Android to read Wi-Fi passwords."
        }

        return emptyList<WifiNetworkEntry>() to "Could not read Wi-Fi configuration (Root required on Android 11+)"
    }

    internal fun parseWifiConfigXml(xml: String): List<WifiNetworkEntry> {
        val networks = mutableListOf<WifiNetworkEntry>()
        val blocks = xml.split("<Network>")
        val ssidRegex = Regex("""<string name="SSID">&quot;(.*?)&quot;</string>|<string name="SSID">"(.*?)"</string>""")
        val pskRegex = Regex("""<string name="PreSharedKey">&quot;(.*?)&quot;</string>|<string name="PreSharedKey">"(.*?)"</string>""")
        val keyMgmtRegex = Regex("""name="AllowedKeyMgmt"[^>]*num="(\d+)"[^>]*>([0-9a-fA-F]+)</byte-array>|ConfigKey">&quot;.*?&quot;([A-Z0-9_]+)""")

        for (block in blocks.drop(1)) {
            val ssidMatch = ssidRegex.find(block) ?: continue
            val ssid = (ssidMatch.groupValues[1].ifEmpty { ssidMatch.groupValues[2] }).trim()
            if (ssid.isEmpty()) continue
            val pskMatch = pskRegex.find(block)
            val pass = pskMatch?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } }
            val sec = when {
                block.contains("SAE") -> "WPA3-SAE"
                block.contains("WPA_PSK") || !pass.isNullOrEmpty() -> "WPA2-PSK"
                keyMgmtRegex.find(block)?.groupValues?.getOrNull(3)?.isNotBlank() == true ->
                    keyMgmtRegex.find(block)!!.groupValues[3]
                else -> "Open"
            }
            networks.add(WifiNetworkEntry(ssid, pass, sec))
        }
        return networks.distinctBy { it.ssid }.sortedBy { it.ssid.lowercase() }
    }
}

object QrCodeRenderer {
    fun render(content: String, sizePx: Int = 512): ImageBitmap? {
        return runCatching {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bitmap.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            bitmap.asImageBitmap()
        }.getOrNull()
    }
}

data class HotspotClient(val ip: String, val mac: String, val iface: String, val state: String)

object HotspotManager {
    fun readConnectedClients(): List<HotspotClient> {
        val res = CommandExecutor.execute(arrayOf("ip", "neigh"))
        if (!res.isSuccess) return emptyList()
        return res.output.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && (it.contains("wlan") || it.contains("ap0") || it.contains("swlan")) }
            .mapNotNull { line ->
                val tokens = line.split(Regex("\\s+"))
                val ip = tokens.getOrNull(0) ?: return@mapNotNull null
                val devIdx = tokens.indexOf("dev")
                val llIdx = tokens.indexOf("lladdr")
                val iface = if (devIdx >= 0) tokens.getOrNull(devIdx + 1).orEmpty() else ""
                val mac = if (llIdx >= 0) tokens.getOrNull(llIdx + 1).orEmpty() else "Unknown"
                val state = tokens.lastOrNull().orEmpty()
                if (state == "FAILED") null else HotspotClient(ip, mac, iface, state)
            }
            .toList()
    }

    fun getTetheringSummary(): String {
        val res = CommandExecutor.execute(arrayOf("dumpsys", "tethering"))
        if (!res.isSuccess) return "Requires Shizuku or Root to inspect tethering state"
        return res.output.lineSequence()
            .filter { it.contains("Upstream", true) || it.contains("Tether", true) || it.contains("SoftAp", true) }
            .take(12)
            .joinToString("\n")
            .ifBlank { "Tethering idle" }
    }
}

data class CarrierInfo(
    val operatorName: String,
    val simOperatorName: String,
    val networkCountry: String
)

object CarrierNameManager {
    fun readCarrierInfo(context: Context): CarrierInfo {
        val tm = context.getSystemService(TelephonyManager::class.java)
        return CarrierInfo(
            operatorName = runCatching { tm?.networkOperatorName }.getOrNull().orEmpty().ifBlank { "Unknown" },
            simOperatorName = runCatching { tm?.simOperatorName }.getOrNull().orEmpty().ifBlank { "Unknown" },
            networkCountry = runCatching { tm?.networkCountryIso?.uppercase() }.getOrNull().orEmpty().ifBlank { "--" }
        )
    }

    fun setCarrierOverrideHint(customName: String): Boolean {
        return CommandExecutor.execute(
            arrayOf("settings", "put", "global", "slimdroid_carrier_label", customName)
        ).isSuccess
    }
}

data class WhatsAppCategoryUsage(
    val id: String,
    val title: String,
    val path: String,
    val fileCount: Int,
    val totalBytes: Long
)

object WhatsAppCleanerManager {
    private val baseRoots = listOf(
        "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media",
        "/storage/emulated/0/WhatsApp/Media",
        "/storage/emulated/0/Android/media/com.whatsapp.w4b/WhatsApp Business/Media",
        "/storage/emulated/0/WhatsApp Business/Media"
    )

    private val subFolders = listOf(
        "WhatsApp Images" to "Images",
        "WhatsApp Images/Sent" to "Images (Sent)",
        "WhatsApp Video" to "Videos",
        "WhatsApp Video/Sent" to "Videos (Sent)",
        "WhatsApp Voice Notes" to "Voice Notes",
        "WhatsApp Audio" to "Audio",
        "WhatsApp Documents" to "Documents",
        "WhatsApp Animated Gifs" to "GIFs",
        "WhatsApp Stickers" to "Stickers",
        ".Statuses" to "Cached Statuses"
    )

    fun scan(): List<WhatsAppCategoryUsage> {
        val results = mutableListOf<WhatsAppCategoryUsage>()
        for (root in baseRoots) {
            val isBusiness = root.contains("Business")
            val prefix = if (isBusiness) "WA Business · " else "WhatsApp · "
            val rootFile = File(root)
            val rootExists = rootFile.exists() ||
                (CommandExecutor.hasPrivilegedAccess(probeRoot = false) &&
                    CommandExecutor.execute(arrayOf("test", "-d", root)).isSuccess)
            if (!rootExists) continue

            for ((sub, label) in subFolders) {
                val fullPath = "$root/$sub"
                val (count, bytes) = scanFolder(fullPath)
                if (count > 0) {
                    results.add(
                        WhatsAppCategoryUsage(
                            id = fullPath,
                            title = "$prefix$label",
                            path = fullPath,
                            fileCount = count,
                            totalBytes = bytes
                        )
                    )
                }
            }
        }
        return results.sortedByDescending { it.totalBytes }
    }

    private fun scanFolder(path: String): Pair<Int, Long> {
        val dir = File(path)
        if (dir.canRead() && dir.isDirectory) {
            var count = 0
            var bytes = 0L
            dir.walkTopDown().forEach { f ->
                if (f.isFile && f.name != ".nomedia") {
                    count++
                    bytes += f.length()
                }
            }
            if (count > 0) return count to bytes
        }
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            val res = CommandExecutor.execute(
                arrayOf("sh", "-c", "find '$path' -type f ! -name .nomedia -exec stat -c %s {} + 2>/dev/null")
            )
            if (res.isSuccess && res.output.isNotBlank()) {
                val sizes = res.output.lineSequence().mapNotNull { it.trim().toLongOrNull() }.toList()
                return sizes.size to sizes.sum()
            }
        }
        return 0 to 0L
    }

    fun deleteCategory(category: WhatsAppCategoryUsage): Boolean {
        val dir = File(category.path)
        if (dir.canWrite() && dir.isDirectory) {
            var deleted = false
            dir.walkTopDown().forEach { f ->
                if (f.isFile && f.name != ".nomedia" && f.delete()) deleted = true
            }
            if (deleted) return true
        }
        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            return CommandExecutor.execute(
                arrayOf("sh", "-c", "find '${category.path}' -type f ! -name .nomedia -delete")
            ).isSuccess
        }
        return false
    }
}

object LinkCleaner {
    private const val MAX_REDIRECTS = 5
    private val trackingPrefixes = listOf("utm_", "mc_", "ga_", "pk_", "mtm_", "oly_", "vero_", "hsa_")
    private val trackingKeys = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid", "yclid", "twclid", "ttclid",
        "igshid", "igsh", "si", "s", "t", "ref", "ref_src", "ref_url", "feature", "spm",
        "scm", "algo_pvid", "algo_exp_id", "share_id", "share_token", "tracking_id", "trk",
        "_hsenc", "_hsmi", "mkt_tok", "yclid", "icid", "ncid", "sr_share"
    )

    fun cleanUrl(rawInput: String): String {
        val trimmed = rawInput.trim().trimEnd('.', ',', ';', ':', '!', '?', '\'')
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return trimmed
        if (uri.scheme.isNullOrBlank() || uri.host.isNullOrBlank()) return trimmed
        val queryNames = runCatching { uri.queryParameterNames }.getOrNull() ?: return trimmed
        if (queryNames.isEmpty()) return trimmed

        val builder = uri.buildUpon().clearQuery()
        for (name in queryNames) {
            val lower = name.lowercase()
            val isTracker = lower in trackingKeys || trackingPrefixes.any { lower.startsWith(it) }
            if (!isTracker) {
                uri.getQueryParameters(name).forEach { value ->
                    builder.appendQueryParameter(name, value)
                }
            }
        }
        return builder.build().toString()
    }

    fun resolveAndClean(rawInput: String): String {
        var current = rawInput.trim()
        repeat(MAX_REDIRECTS) {
            val next = runCatching {
                val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "HEAD"
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val code = conn.responseCode
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (code in 300..399 && !loc.isNullOrBlank()) {
                    URL(URL(current), loc).toString()
                } else null
            }.getOrNull() ?: return cleanUrl(current)
            current = next
        }
        return cleanUrl(current)
    }
}

object OtpCopierManager {
    private const val PREFS_NAME = "otp_copier_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HISTORY = "history"

    private val otpContextRegex = Regex(
        "(?i)(?:code|c[oó]digo|otp|pin|verif|passcode|clave|token|auth|2fa)[^0-9]{0,28}(\\d{4,8})"
    )
    private val standaloneOtpRegex = Regex("\\b(\\d{6})\\b")

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun extractOtp(text: String): String? {
        if (text.isBlank()) return null
        otpContextRegex.find(text)?.let { return it.groupValues[1] }
        if (text.contains("code", ignoreCase = true) || text.contains("verif", ignoreCase = true) ||
            text.contains("código", ignoreCase = true) || text.contains("codigo", ignoreCase = true)
        ) {
            standaloneOtpRegex.find(text)?.let { return it.groupValues[1] }
        }
        return null
    }

    fun recordOtp(context: Context, code: String, sourcePkg: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString(KEY_HISTORY, "[]")) }.getOrElse { JSONArray() }
        val next = JSONArray()
        next.put("$code · $sourcePkg")
        for (i in 0 until minOf(arr.length(), 19)) {
            next.put(arr.getString(i))
        }
        prefs.edit().putString(KEY_HISTORY, next.toString()).apply()
    }

    fun getHistory(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun clearHistory(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_HISTORY, "[]").apply()
    }
}

data class ScreenshotItem(val file: File, val sizeBytes: Long, val modifiedMs: Long)

object ScreenshotManager {
    fun listRecent(limit: Int = 30): List<ScreenshotItem> {
        val dirs = listOf(
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Screenshots"),
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "Screenshots")
        )
        return dirs.flatMap { dir ->
            if (dir.exists() && dir.canRead()) {
                dir.listFiles().orEmpty()
                    .filter { it.isFile && (it.name.endsWith(".png", true) || it.name.endsWith(".jpg", true)) }
                    .map { ScreenshotItem(it, it.length(), it.lastModified()) }
            } else emptyList()
        }.sortedByDescending { it.modifiedMs }.take(limit)
    }

    fun captureViaShell(): String? {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Screenshots")
        val path = File(dir, "SlimDroid_${System.currentTimeMillis()}.png").absolutePath
        CommandExecutor.execute(arrayOf("mkdir", "-p", dir.absolutePath))
        val res = CommandExecutor.execute(arrayOf("screencap", "-p", path))
        return if (res.isSuccess) path else null
    }
}
