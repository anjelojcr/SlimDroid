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
import java.util.Locale

enum class WifiAuditSeverity { CRITICAL, WARNING, INFO }

data class WifiAuditFinding(
    val id: String,
    val ssid: String,
    val severity: WifiAuditSeverity,
    val titleEs: String,
    val titleEn: String,
    val detailEs: String,
    val detailEn: String,
    val bssids: List<String>
) {
    fun title(es: Boolean): String = if (es) titleEs else titleEn
    fun detail(es: Boolean): String = if (es) detailEs else detailEn
}

data class WifiAuditReport(
    val totalNetworks: Int,
    val openCount: Int,
    val wepCount: Int,
    val wpa3Count: Int,
    val findings: List<WifiAuditFinding>
) {
    val flaggedBssids: Set<String>
        get() = findings.filter { it.severity != WifiAuditSeverity.INFO }
            .flatMap { it.bssids }
            .map { it.lowercase(Locale.ROOT) }
            .toSet()

    val maxSeverity: WifiAuditSeverity?
        get() = when {
            findings.any { it.severity == WifiAuditSeverity.CRITICAL } -> WifiAuditSeverity.CRITICAL
            findings.any { it.severity == WifiAuditSeverity.WARNING } -> WifiAuditSeverity.WARNING
            findings.any { it.severity == WifiAuditSeverity.INFO } -> WifiAuditSeverity.INFO
            else -> null
        }
}

/**
 * 100% offline IEEE OUI (MAC prefix) router & device manufacturer lookup.
 */
object WifiOuiLookup {
    private val ouiMap: Map<String, String> = mapOf(
        // TP-Link / Mercusys
        "50C7BF" to "TP-Link", "C025E9" to "TP-Link", "EC086B" to "TP-Link", "98DAC4" to "TP-Link",
        "B0BE76" to "TP-Link", "D80D17" to "TP-Link", "14CC20" to "TP-Link", "60E327" to "TP-Link",
        "E4C32A" to "TP-Link", "74DA88" to "TP-Link", "A42BB0" to "TP-Link", "F4F26D" to "TP-Link",
        "54AF97" to "TP-Link", "AC84C6" to "TP-Link", "90F652" to "TP-Link", "C4E984" to "TP-Link",
        "18D6C7" to "TP-Link", "30B5C2" to "TP-Link", "002719" to "TP-Link", "B04E26" to "TP-Link",
        "984827" to "TP-Link", "3C52A1" to "TP-Link", "F81A67" to "TP-Link", "E894F6" to "TP-Link",
        "A0F3C1" to "TP-Link", "647002" to "TP-Link", "10FEED" to "TP-Link", "6C5AB0" to "TP-Link",
        // Huawei
        "00E0FC" to "Huawei", "286ED4" to "Huawei", "4846FB" to "Huawei", "70723C" to "Huawei",
        "88CEFA" to "Huawei", "A49947" to "Huawei", "C8D15E" to "Huawei", "E0247F" to "Huawei",
        "F4E3FB" to "Huawei", "20F3A3" to "Huawei", "548998" to "Huawei", "84A8E4" to "Huawei",
        "D46AA8" to "Huawei", "04BD70" to "Huawei", "643E8C" to "Huawei", "AC4E91" to "Huawei",
        "00464B" to "Huawei", "C07009" to "Huawei", "4C5499" to "Huawei", "80B686" to "Huawei",
        // ZTE
        "0019C6" to "ZTE", "002293" to "ZTE", "344DEA" to "ZTE", "4C16F1" to "ZTE",
        "6C8B2F" to "ZTE", "789682" to "ZTE", "9C6F52" to "ZTE", "C864C7" to "ZTE",
        "D476EA" to "ZTE", "F864B8" to "ZTE", "2C26C5" to "ZTE", "8C68C8" to "ZTE",
        "5422F8" to "ZTE", "94A7B7" to "ZTE", "B49842" to "ZTE", "E47CF9" to "ZTE",
        // Xiaomi / Redmi
        "640980" to "Xiaomi", "28E31F" to "Xiaomi", "34CE00" to "Xiaomi", "50642B" to "Xiaomi",
        "7811DC" to "Xiaomi", "8CBEBE" to "Xiaomi", "98FAE3" to "Xiaomi", "F8A45F" to "Xiaomi",
        "04CF8C" to "Xiaomi", "584498" to "Xiaomi", "64CC2E" to "Xiaomi", "9C99A0" to "Xiaomi",
        "B0E235" to "Xiaomi", "D4970B" to "Xiaomi", "286C07" to "Xiaomi", "606D3C" to "Xiaomi",
        // MikroTik
        "4C5E0C" to "MikroTik", "6C3B6B" to "MikroTik", "D4CA6D" to "MikroTik", "E48D8C" to "MikroTik",
        "B869F4" to "MikroTik", "CC2DE0" to "MikroTik", "744D28" to "MikroTik", "085531" to "MikroTik",
        "2CC81B" to "MikroTik", "488F5A" to "MikroTik", "18FD74" to "MikroTik", "DC2C6E" to "MikroTik",
        // Ubiquiti (UniFi / airMAX)
        "002722" to "Ubiquiti", "24A43C" to "Ubiquiti", "44D9E7" to "Ubiquiti", "687251" to "Ubiquiti",
        "788A20" to "Ubiquiti", "802AA8" to "Ubiquiti", "B4FBE4" to "Ubiquiti", "DC9FDB" to "Ubiquiti",
        "F09FC2" to "Ubiquiti", "FCECDA" to "Ubiquiti", "74ACB9" to "Ubiquiti", "E063DA" to "Ubiquiti",
        "602232" to "Ubiquiti", "AC8BA9" to "Ubiquiti",
        // Arris / Motorola / ISP Gateways
        "001DD3" to "Arris", "001E46" to "Arris", "1C1B68" to "Arris", "203D66" to "Arris",
        "5C571A" to "Arris", "745612" to "Arris", "9050CA" to "Arris", "A897DC" to "Arris",
        "C42795" to "Arris", "DC0B1A" to "Arris", "F88B37" to "Arris", "B077AC" to "Arris",
        // Technicolor / Thomson
        "00147F" to "Technicolor", "002644" to "Technicolor", "101331" to "Technicolor",
        "30918F" to "Technicolor", "589835" to "Technicolor", "A4B1E9" to "Technicolor",
        "C4EA1D" to "Technicolor", "E8BE81" to "Technicolor", "F46BEF" to "Technicolor",
        "9C9726" to "Technicolor",
        // Sagemcom
        "001E74" to "Sagemcom", "18622C" to "Sagemcom", "289EFC" to "Sagemcom",
        "44CE7D" to "Sagemcom", "681590" to "Sagemcom", "7C034C" to "Sagemcom",
        "90013B" to "Sagemcom", "B8266C" to "Sagemcom", "E8F1B0" to "Sagemcom",
        "348AA5" to "Sagemcom",
        // Hitron / Askey / MitraStar (ISP Fiber/HFC)
        "00265B" to "Hitron", "107C61" to "Hitron", "2008ED" to "Hitron", "7054F5" to "Hitron",
        "C8B373" to "Askey", "404A03" to "Askey", "A0E4CB" to "MitraStar", "E04136" to "MitraStar",
        "F8C39E" to "MitraStar",
        // Nokia / Alcatel-Lucent ONT
        "001915" to "Nokia", "209052" to "Nokia", "7825AD" to "Nokia",
        "CC03FA" to "Nokia", "E48399" to "Nokia", "3894ED" to "Nokia",
        // Cisco / Linksys / Meraki
        "001A2B" to "Cisco", "002369" to "Cisco-Linksys", "00259C" to "Cisco-Linksys",
        "20AA4B" to "Linksys", "586D8F" to "Linksys", "C0C1C0" to "Linksys",
        "E89F80" to "Linksys", "00180A" to "Cisco Meraki", "881544" to "Cisco Meraki",
        "E0553D" to "Cisco Meraki",
        // ASUS
        "001FC6" to "ASUS", "04D4C4" to "ASUS", "1C872C" to "ASUS", "2C56DC" to "ASUS",
        "38D547" to "ASUS", "50465D" to "ASUS", "708BCD" to "ASUS", "AC9E17" to "ASUS",
        "BCEE7B" to "ASUS", "F07959" to "ASUS", "049226" to "ASUS", "B06EBF" to "ASUS",
        // NETGEAR
        "00146C" to "NETGEAR", "0024B2" to "NETGEAR", "204E7F" to "NETGEAR", "4494FC" to "NETGEAR",
        "841B5E" to "NETGEAR", "A06391" to "NETGEAR", "C03F0E" to "NETGEAR", "E0469A" to "NETGEAR",
        "9C3DCF" to "NETGEAR", "B03956" to "NETGEAR",
        // D-Link
        "00179A" to "D-Link", "0022B0" to "D-Link", "1C7EE5" to "D-Link", "28107B" to "D-Link",
        "5CD998" to "D-Link", "84C9B2" to "D-Link", "B8A386" to "D-Link", "C8BE19" to "D-Link",
        "F07D68" to "D-Link", "14D64D" to "D-Link",
        // Tenda / FiberHome
        "C83A35" to "Tenda", "D83214" to "Tenda", "0495E6" to "Tenda", "500FF5" to "Tenda",
        "CC2D21" to "Tenda", "587F66" to "FiberHome", "485519" to "FiberHome", "A45046" to "FiberHome",
        // Starlink / Google / Apple / Samsung
        "74249F" to "Starlink", "2486F4" to "Starlink", "9CE722" to "Starlink",
        "546009" to "Google", "F4F5D8" to "Google", "3C5AB4" to "Google", "94EB2C" to "Google",
        "001CB3" to "Apple", "28CFE9" to "Apple", "3C15C2" to "Apple", "60C547" to "Apple",
        "8863DF" to "Apple", "A45E60" to "Apple", "DC2B2A" to "Apple", "F0B479" to "Apple",
        "001247" to "Samsung", "1C5A3E" to "Samsung", "3423BA" to "Samsung", "5C0A5B" to "Samsung",
        "8425DB" to "Samsung", "B479A7" to "Samsung", "D022BE" to "Samsung", "F409D8" to "Samsung",
        // DIY / IoT / SBC (useful passive Evil Twin signal when mixed with router vendor)
        "240AC4" to "Espressif", "30AEA4" to "Espressif", "84CCA8" to "Espressif",
        "A4CF12" to "Espressif", "C44F33" to "Espressif", "DC4F22" to "Espressif",
        "ECFABC" to "Espressif", "5CCF7F" to "Espressif", "18FE34" to "Espressif",
        "B827EB" to "Raspberry Pi", "DCA632" to "Raspberry Pi", "E45F01" to "Raspberry Pi",
        "28CDC1" to "Raspberry Pi", "D83ADD" to "Raspberry Pi"
    )

    private fun extractPrefix6(bssid: String): String? {
        val hex = bssid.uppercase(Locale.ROOT).filter { it in '0'..'9' || it in 'A'..'F' }
        return if (hex.length >= 6) hex.substring(0, 6) else null
    }

    fun isLocallyAdministered(bssid: String): Boolean {
        val p = extractPrefix6(bssid) ?: return false
        val firstByte = p.substring(0, 2).toIntOrNull(16) ?: return false
        return (firstByte and 0x02) != 0
    }

    fun lookup(bssid: String): String {
        val p = extractPrefix6(bssid) ?: return "Unknown"
        ouiMap[p]?.let { return it }
        // Some multi-BSSID routers toggle the IEEE LAA bit (0x02) on virtual SSIDs
        val firstByte = p.substring(0, 2).toIntOrNull(16) ?: return "Unknown"
        if ((firstByte and 0x02) != 0) {
            val universalFirst = "%02X".format(firstByte and 0xFC)
            ouiMap[universalFirst + p.substring(2)]?.let { return it }
            return "Randomized/Virtual"
        }
        return "Unknown"
    }
}

/**
 * Purely passive, read-only Wi-Fi audit (Evil Twin / Rogue AP / Security Downgrade).
 * Inspects only the scan list already collected by Android — never transmits any frames.
 */
object WifiSecurityAuditor {
    private val diyVendors = setOf("Espressif", "Raspberry Pi")

    fun analyze(aps: List<WifiAccessPoint>): WifiAuditReport {
        val findings = mutableListOf<WifiAuditFinding>()
        val openCount = aps.count { it.security == "OPEN" }
        val wepCount = aps.count { it.security == "WEP" }
        val wpa3Count = aps.count { it.security == "WPA3" }

        val bySsid = aps
            .filter { it.ssid.isNotBlank() && it.ssid != "(Hidden)" }
            .groupBy { it.ssid }

        for ((ssid, group) in bySsid) {
            val distinctBssids = group.distinctBy { it.bssid.lowercase(Locale.ROOT) }
            if (distinctBssids.size < 2) continue

            val secs = distinctBssids.map { it.security }.toSet()
            val hasStrong = "WPA3" in secs || "WPA2" in secs
            val hasWeakOpen = "OPEN" in secs || "WEP" in secs

            // 1. CRITICAL: Security downgrade / Open clone sharing the exact same SSID
            if (hasStrong && hasWeakOpen) {
                findings.add(
                    WifiAuditFinding(
                        id = "downgrade_$ssid",
                        ssid = ssid,
                        severity = WifiAuditSeverity.CRITICAL,
                        titleEs = "Posible Evil Twin (Clon abierto/inseguro): $ssid",
                        titleEn = "Possible Evil Twin (Open/Weak Clone): $ssid",
                        detailEs = "Se detectaron ${distinctBssids.size} puntos de acceso con el mismo nombre \"$ssid\", pero mezclando cifrado seguro (${secs.filter { it == "WPA2" || it == "WPA3" }.joinToString("/")}) con una red ${secs.filter { it == "OPEN" || it == "WEP" }.joinToString("/")}.",
                        detailEn = "Found ${distinctBssids.size} APs advertising \"$ssid\" while mixing strong encryption (${secs.filter { it == "WPA2" || it == "WPA3" }.joinToString("/")}) with an insecure ${secs.filter { it == "OPEN" || it == "WEP" }.joinToString("/")} clone.",
                        bssids = distinctBssids.map { it.bssid }
                    )
                )
            } else if ("WPA3" in secs && "WPA" in secs) {
                findings.add(
                    WifiAuditFinding(
                        id = "proto_$ssid",
                        ssid = ssid,
                        severity = WifiAuditSeverity.WARNING,
                        titleEs = "Mezcla de cifrado inusual (WPA3 + WPA antiguo): $ssid",
                        titleEn = "Unusual Security Mix (WPA3 + Legacy WPA): $ssid",
                        detailEs = "La red \"$ssid\" aparece simultáneamente con WPA3 y WPA heredado en distintos BSSIDs.",
                        detailEn = "Network \"$ssid\" is advertised simultaneously with WPA3 and legacy WPA across different BSSIDs.",
                        bssids = distinctBssids.map { it.bssid }
                    )
                )
            }

            // 2. WARNING: Different known router vendors advertising the exact same SSID
            val knownVendors = distinctBssids
                .map { it.vendor }
                .filter { it != "Unknown" && it != "Randomized/Virtual" }
                .distinct()
            val hasDiyClone = distinctBssids.any { it.vendor in diyVendors } && knownVendors.size >= 2
            if (knownVendors.size >= 2) {
                findings.add(
                    WifiAuditFinding(
                        id = "vendor_$ssid",
                        ssid = ssid,
                        severity = if (hasDiyClone) WifiAuditSeverity.CRITICAL else WifiAuditSeverity.WARNING,
                        titleEs = if (hasDiyClone) "AP sospechoso de hardware DIY en \"$ssid\"" else "Fabricantes distintos en \"$ssid\"",
                        titleEn = if (hasDiyClone) "Suspicious DIY Hardware AP on \"$ssid\"" else "Mixed Router Vendors on \"$ssid\"",
                        detailEs = "El SSID \"$ssid\" es anunciado por equipos de marcas distintas (${knownVendors.joinToString(", ")}). Puede ser un repetidor de otra marca o un punto de acceso falso (Rogue AP).",
                        detailEn = "SSID \"$ssid\" is advertised by different hardware vendors (${knownVendors.joinToString(", ")}). Could be a third-party repeater or a Rogue AP.",
                        bssids = distinctBssids.map { it.bssid }
                    )
                )
            }
        }

        if (wepCount > 0) {
            val wepBssids = aps.filter { it.security == "WEP" }.map { it.bssid }
            findings.add(
                WifiAuditFinding(
                    id = "legacy_wep",
                    ssid = "",
                    severity = WifiAuditSeverity.INFO,
                    titleEs = "$wepCount red(es) usando cifrado obsoleto WEP",
                    titleEn = "$wepCount network(s) using obsolete WEP encryption",
                    detailEs = "WEP está roto criptográficamente; evita conectarte a estas redes o actualiza el router a WPA2/WPA3.",
                    detailEn = "WEP is cryptographically obsolete; avoid joining these networks or upgrade the router to WPA2/WPA3.",
                    bssids = wepBssids
                )
            )
        }

        val sorted = findings.sortedBy { it.severity.ordinal }
        return WifiAuditReport(
            totalNetworks = aps.size,
            openCount = openCount,
            wepCount = wepCount,
            wpa3Count = wpa3Count,
            findings = sorted
        )
    }
}

data class WifiAccessPoint(
    val ssid: String,
    val bssid: String,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val channel: Int,
    val band: String,
    val security: String,
    val vendor: String = WifiOuiLookup.lookup(bssid)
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
    val channel: Int,
    val vendor: String = WifiOuiLookup.lookup(bssid)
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
