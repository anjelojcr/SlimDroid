package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.tools.AppOpsToolManager
import dev.anjelojcr.slimdroid.tools.AppStandbyBucketsManager
import dev.anjelojcr.slimdroid.tools.DataLimitsManager
import dev.anjelojcr.slimdroid.tools.LiveActivityManager
import dev.anjelojcr.slimdroid.tools.SettingsDatabaseManager
import dev.anjelojcr.slimdroid.tools.StandbyBucket
import dev.anjelojcr.slimdroid.tools.WifiAnalyzerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewToolsManagersTest {

    @Test
    fun parsesStandbyBucketsOutput() {
        val sample = """
            com.whatsapp: 10
            com.instagram.android: 20
            com.facebook.katana: 45
            com.example.rare: rare
        """.trimIndent()
        val parsed = AppStandbyBucketsManager.parseBucketsOutput(sample)
        assertEquals(StandbyBucket.ACTIVE, parsed["com.whatsapp"])
        assertEquals(StandbyBucket.WORKING_SET, parsed["com.instagram.android"])
        assertEquals(StandbyBucket.RESTRICTED, parsed["com.facebook.katana"])
        assertEquals(StandbyBucket.RARE, parsed["com.example.rare"])
    }

    @Test
    fun parsesNetpolicyUidsAndAppOps() {
        val uids = DataLimitsManager.parseUidList("Restrict background blacklisted UIDs: 10245 10310 10412")
        assertEquals(setOf(10245, 10310, 10412), uids)

        val opsRaw = """
            Uid mode: COARSE_LOCATION: ignore
            RUN_IN_BACKGROUND: allow; time=+2h3m ago
            WAKE_LOCK: deny; rejectTime=+5m ago
            CAMERA: foreground
        """.trimIndent()
        val ops = AppOpsToolManager.parseAppOpsOutput(opsRaw)
        assertEquals(3, ops.size)
        assertEquals("RUN_IN_BACKGROUND", ops[0].opName)
        assertEquals("allow", ops[0].mode)
        assertEquals("deny", ops[1].mode)
        assertEquals("foreground", ops[2].mode)
    }

    @Test
    fun parsesSettingsListAndResumedActivity() {
        val rows = SettingsDatabaseManager.parseSettingsList("window_animation_scale=0.5\nadb_enabled=1\nbadline\n")
        assertEquals(2, rows.size)
        assertEquals("adb_enabled", rows[0].key)
        assertEquals("1", rows[0].value)

        val act = LiveActivityManager.parseResumedActivity(
            "  topResumedActivity=ActivityRecord{abc u0 com.android.settings/.SubSettings t42}"
        )
        assertNotNull(act)
        assertEquals("com.android.settings", act!!.first)
        assertEquals("com.android.settings.SubSettings", act.second)
    }

    @Test
    fun parsesWifiChannelsAndShellScan() {
        assertEquals(6, WifiAnalyzerManager.frequencyToChannel(2437))
        assertEquals("2.4 GHz", WifiAnalyzerManager.frequencyToBand(2437))
        assertEquals(36, WifiAnalyzerManager.frequencyToChannel(5180))
        assertEquals("5 GHz", WifiAnalyzerManager.frequencyToBand(5180))

        val shellOut = """
            BSSID              Frequency      RSSI           Age(sec)     Flags                                    SSID
            aa:bb:cc:dd:ee:01  5180           -52            1.2          [WPA2-PSK-CCMP][ESS]                     Home5G
            aa:bb:cc:dd:ee:02  2437           -74            1.4          [WPA3-SAE][ESS]                          CafeNet
        """.trimIndent()
        val aps = WifiAnalyzerManager.parseShellScanResults(shellOut)
        assertEquals(2, aps.size)
        assertEquals("Home5G", aps[0].ssid)
        assertEquals(36, aps[0].channel)
        assertEquals("WPA2", aps[0].security)
        assertEquals("WPA3", aps[1].security)
        assertTrue(aps[0].signalPercent > aps[1].signalPercent)
    }
}
