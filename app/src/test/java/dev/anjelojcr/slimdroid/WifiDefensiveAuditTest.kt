package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.tools.WifiAccessPoint
import dev.anjelojcr.slimdroid.tools.WifiAuditSeverity
import dev.anjelojcr.slimdroid.tools.WifiOuiLookup
import dev.anjelojcr.slimdroid.tools.WifiSecurityAuditor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiDefensiveAuditTest {

    @Test
    fun ouiLookupIdentifiesMajorRouterVendorsAndVirtualMacs() {
        assertEquals("TP-Link", WifiOuiLookup.lookup("50:c7:bf:11:22:33"))
        assertEquals("Huawei", WifiOuiLookup.lookup("28-6E-D4-AA-BB-CC"))
        assertEquals("MikroTik", WifiOuiLookup.lookup("4c:5e:0c:01:02:03"))
        assertEquals("Ubiquiti", WifiOuiLookup.lookup("78:8a:20:44:55:66"))
        assertEquals("Espressif", WifiOuiLookup.lookup("24:0a:c4:77:88:99"))

        // Multi-BSSID virtual VAP with flipped LAA bit on TP-Link 50:C7:BF -> 52:C7:BF
        assertEquals("TP-Link", WifiOuiLookup.lookup("52:c7:bf:11:22:33"))
        assertTrue(WifiOuiLookup.isLocallyAdministered("02:aa:bb:cc:dd:ee"))
        assertEquals("Randomized/Virtual", WifiOuiLookup.lookup("02:aa:bb:cc:dd:ee"))
        assertFalse(WifiOuiLookup.isLocallyAdministered("50:c7:bf:11:22:33"))
        assertEquals("Unknown", WifiOuiLookup.lookup("00:00:01:02:03:04"))
    }

    @Test
    fun auditorProducesZeroFalsePositivesForNormalDualBandMeshRouter() {
        val aps = listOf(
            WifiAccessPoint("MiCasa_WiFi", "50:c7:bf:11:22:33", -52, 2437, 6, "2.4 GHz", "WPA2"),
            WifiAccessPoint("MiCasa_WiFi", "50:c7:bf:11:22:34", -48, 5180, 36, "5 GHz", "WPA2"),
            WifiAccessPoint("Vecino_5G", "28:6e:d4:aa:bb:cc", -70, 5240, 48, "5 GHz", "WPA3")
        )
        val report = WifiSecurityAuditor.analyze(aps)
        assertEquals(3, report.totalNetworks)
        assertEquals(1, report.wpa3Count)
        assertEquals(0, report.openCount)
        assertTrue(report.findings.isEmpty())
        assertNull(report.maxSeverity)
        assertTrue(report.flaggedBssids.isEmpty())
    }

    @Test
    fun auditorDetectsCriticalOpenEvilTwinClone() {
        val aps = listOf(
            WifiAccessPoint("CafeFree", "50:c7:bf:11:22:33", -60, 2412, 1, "2.4 GHz", "WPA2"),
            WifiAccessPoint("CafeFree", "24:0a:c4:99:88:77", -42, 2412, 1, "2.4 GHz", "OPEN")
        )
        val report = WifiSecurityAuditor.analyze(aps)
        assertEquals(WifiAuditSeverity.CRITICAL, report.maxSeverity)
        assertTrue(report.findings.any { it.id == "downgrade_CafeFree" && it.severity == WifiAuditSeverity.CRITICAL })
        assertTrue(report.findings.any { it.id == "vendor_CafeFree" && it.severity == WifiAuditSeverity.CRITICAL })
        assertTrue("24:0a:c4:99:88:77" in report.flaggedBssids)
    }

    @Test
    fun auditorDetectsMixedVendorsAndObsoleteWep() {
        val aps = listOf(
            WifiAccessPoint("Oficina", "50:c7:bf:11:22:33", -55, 2437, 6, "2.4 GHz", "WPA2"),
            WifiAccessPoint("Oficina", "28:6e:d4:44:55:66", -62, 2462, 11, "2.4 GHz", "WPA2"),
            WifiAccessPoint("OldRouter", "00:17:9a:10:20:30", -78, 2412, 1, "2.4 GHz", "WEP")
        )
        val report = WifiSecurityAuditor.analyze(aps)
        assertEquals(WifiAuditSeverity.WARNING, report.maxSeverity)
        assertEquals(1, report.wepCount)
        assertTrue(report.findings.any { it.id == "vendor_Oficina" && it.severity == WifiAuditSeverity.WARNING })
        assertTrue(report.findings.any { it.id == "legacy_wep" && it.severity == WifiAuditSeverity.INFO })
    }
}
