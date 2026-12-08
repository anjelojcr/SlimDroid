package dev.anjelojcr.slimdroid.tools

import android.annotation.SuppressLint
import android.content.Context
import android.net.wifi.WifiManager
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import java.nio.charset.StandardCharsets

data class WifiAccessPoint(
    val ssid: String,
    val bssid: String,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val channel: Int,
    val band: String,
    val security: String
) {
    val signalPercent: Int
        get() = ((rssiDbm + 100).coerceIn(0, 60) * 100) / 60
}

data class ActiveWifiSnapshot(
    val ssid: String,
    val bssid: String,
    val ipAddress: String,
    val linkSpeedMbps: Int,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val channel: Int
)

object WifiAnalyzerManager {
    fun frequencyToChannel(freqMhz: Int): Int {
        return when {
            freqMhz == 2484 -> 14
            freqMhz in 2412..2472 -> (freqMhz - 2407) / 5
            freqMhz in 5170..5885 -> (freqMhz - 5000) / 5
            freqMhz in 5955..7115 -> (freqMhz - 5950) / 5
            else -> 0
        }
    }

    fun frequencyToBand(freqMhz: Int): String {
        return when {
            freqMhz in 2400..2500 -> "2.4 GHz"
            freqMhz in 4900..5900 -> "5 GHz"
            freqMhz in 5925..7125 -> "6 GHz"
            else -> "${freqMhz} MHz"
        }
    }

    fun parseShellScanResults(output: String): List<WifiAccessPoint> {
        val list = mutableListOf<WifiAccessPoint>()
        val macRegex = Regex("^([0-9a-fA-F]{2}(?::[0-9a-fA-F]{2}){5})\\s+(\\d+)\\s+(-?\\d+)\\s+\\S+\\s+(\\[[^\\s]*]|\\S+)\\s*(.*)$")
        output.lineSequence().forEach { raw ->
            val line = raw.trim()
            val m = macRegex.find(line) ?: return@forEach
            val bssid = m.groupValues[1]
            val freq = m.groupValues[2].toIntOrNull() ?: 0
            val rssi = m.groupValues[3].toIntOrNull() ?: -90
            val flags = m.groupValues[4]
            val ssid = m.groupValues[5].trim().ifBlank { "(Hidden)" }
            val sec = parseSecurity(flags)
            list.add(
                WifiAccessPoint(
                    ssid = ssid,
                    bssid = bssid,
                    rssiDbm = rssi,
                    frequencyMhz = freq,
                    channel = frequencyToChannel(freq),
                    band = frequencyToBand(freq),
                    security = sec
                )
            )
        }
        return list.sortedByDescending { it.rssiDbm }
    }

    private fun parseSecurity(caps: String): String {
        return when {
            caps.contains("SAE", ignoreCase = true) || caps.contains("WPA3", ignoreCase = true) -> "WPA3"
            caps.contains("WPA2", ignoreCase = true) -> "WPA2"
            caps.contains("WPA", ignoreCase = true) -> "WPA"
            caps.contains("WEP", ignoreCase = true) -> "WEP"
            else -> "OPEN"
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun readActiveConnection(context: Context): ActiveWifiSnapshot? {
        val wm = context.applicationContext.getSystemService(WifiManager::class.java) ?: return null
        val info = runCatching { wm.connectionInfo }.getOrNull() ?: return null
        if (info.networkId == -1 && info.rssi <= -120) return null
        val ipInt = info.ipAddress
        val ipStr = String.format(
            "%d.%d.%d.%d",
            ipInt and 0xff,
            ipInt shr 8 and 0xff,
            ipInt shr 16 and 0xff,
            ipInt shr 24 and 0xff
        )
        return ActiveWifiSnapshot(
            ssid = info.ssid.orEmpty().removeSurrounding("\"").ifBlank { "Wi-Fi" },
            bssid = info.bssid.orEmpty(),
            ipAddress = ipStr,
            linkSpeedMbps = info.linkSpeed,
            rssiDbm = info.rssi,
            frequencyMhz = info.frequency,
            channel = frequencyToChannel(info.frequency)
        )
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun scanNearby(context: Context): List<WifiAccessPoint> {
        val wm = context.applicationContext.getSystemService(WifiManager::class.java)
        runCatching { wm?.startScan() }
        val apiResults = runCatching { wm?.scanResults.orEmpty() }.getOrDefault(emptyList())
        if (apiResults.isNotEmpty()) {
            return apiResults.map { sr ->
                WifiAccessPoint(
                    ssid = sr.SSID.orEmpty().ifBlank { "(Hidden)" },
                    bssid = sr.BSSID.orEmpty(),
                    rssiDbm = sr.level,
                    frequencyMhz = sr.frequency,
                    channel = frequencyToChannel(sr.frequency),
                    band = frequencyToBand(sr.frequency),
                    security = parseSecurity(sr.capabilities.orEmpty())
                )
            }.sortedByDescending { it.rssiDbm }
        }

        // Privileged shell fallback (works with Shizuku/Root even without location permission)
        CommandExecutor.execute(arrayOf("cmd", "wifi", "start-scan"))
        val shell = CommandExecutor.execute(arrayOf("cmd", "wifi", "list-scan-results"))
        return if (shell.isSuccess) parseShellScanResults(shell.output) else emptyList()
    }
}

data class NfcTagSnapshot(
    val uidHex: String,
    val techs: List<String>,
    val isNdef: Boolean,
    val isWritable: Boolean,
    val maxSizeBytes: Int,
    val records: List<String>
)

object NfcToolsManager {
    fun isSupported(context: Context): Boolean = NfcAdapter.getDefaultAdapter(context) != null

    fun isEnabled(context: Context): Boolean = NfcAdapter.getDefaultAdapter(context)?.isEnabled == true

    fun setNfcViaShell(enabled: Boolean): Boolean {
        return CommandExecutor.execute(arrayOf("svc", "nfc", if (enabled) "enable" else "disable")).isSuccess
    }

    fun inspectTag(tag: Tag): NfcTagSnapshot {
        val uidHex = tag.id?.joinToString(":") { "%02X".format(it) }.orEmpty()
        val techs = tag.techList.map { it.substringAfterLast('.') }
        val ndef = Ndef.get(tag)
        if (ndef == null) {
            return NfcTagSnapshot(uidHex, techs, false, false, 0, emptyList())
        }
        return runCatching {
            ndef.connect()
            val msg = ndef.cachedNdefMessage ?: ndef.ndefMessage
            val decoded = msg?.records?.map { decodeRecord(it) }.orEmpty()
            val snap = NfcTagSnapshot(
                uidHex = uidHex,
                techs = techs,
                isNdef = true,
                isWritable = ndef.isWritable,
                maxSizeBytes = ndef.maxSize,
                records = decoded
            )
            runCatching { ndef.close() }
            snap
        }.getOrElse {
            NfcTagSnapshot(uidHex, techs, true, false, 0, listOf("Read error: ${it.message}"))
        }
    }

    private fun decodeRecord(record: NdefRecord): String {
        record.toUri()?.let { uri -> return "URI: $uri" }
        val payload = record.payload ?: return "(empty)"
        if (record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_TEXT) && payload.isNotEmpty()) {
            val status = payload[0].toInt()
            val isUtf16 = (status and 0x80) != 0
            val langLen = status and 0x3F
            if (1 + langLen <= payload.size) {
                val charset = if (isUtf16) StandardCharsets.UTF_16 else StandardCharsets.UTF_8
                val text = String(payload, 1 + langLen, payload.size - 1 - langLen, charset)
                return "TEXT: $text"
            }
        }
        val mime = record.toMimeType()
        val asText = runCatching { String(payload, StandardCharsets.UTF_8) }.getOrDefault("")
        return if (!mime.isNullOrBlank()) "[$mime] $asText" else asText.ifBlank { payload.joinToString(" ") { "%02X".format(it) } }
    }

    fun writeTextTag(tag: Tag, text: String): Pair<Boolean, String> {
        val record = NdefRecord.createTextRecord("en", text)
        return writeMessage(tag, NdefMessage(arrayOf(record)))
    }

    fun writeUriTag(tag: Tag, url: String): Pair<Boolean, String> {
        val normalized = if (url.contains("://")) url else "https://$url"
        val record = NdefRecord.createUri(normalized)
        return writeMessage(tag, NdefMessage(arrayOf(record)))
    }

    private fun writeMessage(tag: Tag, message: NdefMessage): Pair<Boolean, String> {
        return runCatching {
            val ndef = Ndef.get(tag)
            if (ndef != null) {
                ndef.connect()
                if (!ndef.isWritable) {
                    ndef.close()
                    return false to "Tag is read-only"
                }
                val bytes = message.toByteArray()
                if (bytes.size > ndef.maxSize) {
                    ndef.close()
                    return false to "Payload too large (${bytes.size} / ${ndef.maxSize} B)"
                }
                ndef.writeNdefMessage(message)
                ndef.close()
                true to "NDEF written (${bytes.size} B)"
            } else {
                val formatable = NdefFormatable.get(tag) ?: return false to "Tag does not support NDEF"
                formatable.connect()
                formatable.format(message)
                formatable.close()
                true to "Tag formatted & written"
            }
        }.getOrElse { e ->
            false to (e.message ?: "Write failed")
        }
    }
}
