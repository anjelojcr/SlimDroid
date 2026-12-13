package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.core.AppUpdater
import dev.anjelojcr.slimdroid.tools.AppBackupManager
import dev.anjelojcr.slimdroid.tools.AppBackupManifest
import dev.anjelojcr.slimdroid.tools.AutomationRule
import dev.anjelojcr.slimdroid.tools.AutomationRuleManager
import dev.anjelojcr.slimdroid.tools.BackedUpAppRecord
import dev.anjelojcr.slimdroid.tools.HealthCheckItem
import dev.anjelojcr.slimdroid.tools.LanScannerManager
import dev.anjelojcr.slimdroid.tools.RuleActionType
import dev.anjelojcr.slimdroid.tools.RuleTriggerType
import dev.anjelojcr.slimdroid.tools.SystemHealthAuditor
import dev.anjelojcr.slimdroid.tools.SystemSnapshot
import dev.anjelojcr.slimdroid.tools.SystemSnapshotManager
import dev.anjelojcr.slimdroid.tools.WakelockMonitorManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class V43SuiteTest {

    @Test
    fun appUpdaterParsesSha256SumsAndVerifiesZipIntegrity() {
        val sampleSums = """
            7e4b8926a4521ebc467525adbc727a857db77eef92a77933941c0c1f149c14b6  DroidForge-v4.2.1-release.apk
            aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa *DroidForge-v4.2.1-debug.apk
        """.trimIndent()

        assertEquals(
            "7e4b8926a4521ebc467525adbc727a857db77eef92a77933941c0c1f149c14b6",
            AppUpdater.parseSha256Sums(sampleSums, "DroidForge-v4.2.1-release.apk")
        )
        assertEquals(
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
            AppUpdater.parseSha256Sums(sampleSums, "DroidForge-v4.2.1-debug.apk")
        )
        assertNull(AppUpdater.parseSha256Sums(sampleSums, "missing.apk"))

        val tmp = File.createTempFile("df_test", ".apk")
        try {
            tmp.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
            val sha = AppUpdater.computeFileSha256(tmp)
            assertNotNull(sha)
            assertTrue(AppUpdater.verifyApkIntegrity(tmp, sha))
            assertFalse(AppUpdater.verifyApkIntegrity(tmp, "0".repeat(64)))
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun wakelockDurationAndBatteryStatsParsing() {
        assertEquals(3_600_000L + 12 * 60_000L + 34_000L + 500L, WakelockMonitorManager.parseDurationMs("1h 12m 34s 500ms"))
        assertEquals("1h 12m 34s", WakelockMonitorManager.formatDuration(3_600_000L + 12 * 60_000L + 34_000L))

        val stats = """
            Wake lock com.example.chat:*alarm*: 15m 20s 100ms partial (42 times) realtime
            Kernel Wake lock PowerManagerService.WakeLocks: 1h 2m 5s realtime (18 times)
        """.trimIndent()
        val parsed = WakelockMonitorManager.parseBatteryStatsLocks(stats)
        assertEquals(2, parsed.size)
        assertTrue(parsed.first().isKernel)
        assertEquals("com.example.chat", parsed[1].owner)
        assertEquals(42, parsed[1].count)
    }

    @Test
    fun lanScannerParsesIpNeighAndProcArp() {
        assertEquals("192.168.1.42", LanScannerManager.intToIpv4(0x2A01A8C0))
        val neigh = """
            192.168.1.1 dev wlan0 lladdr 50:c7:bf:11:22:33 REACHABLE
            192.168.1.50 dev wlan0 lladdr 00:00:00:00:00:00 FAILED
        """.trimIndent()
        val map = LanScannerManager.parseIpNeigh(neigh)
        assertEquals(1, map.size)
        assertEquals("50:C7:BF:11:22:33", map["192.168.1.1"])

        val arp = """
            IP address       HW type     Flags       HW address            Mask     Device
            192.168.1.25     0x1         0x2         28:6e:d4:aa:bb:cc     *        wlan0
        """.trimIndent()
        assertEquals("28:6E:D4:AA:BB:CC", LanScannerManager.parseProcArp(arp)["192.168.1.25"])
    }

    @Test
    fun automationRulesMatchAndRoundTripJson() {
        val rules = listOf(
            AutomationRule("r1", "LowBat", true, RuleTriggerType.BATTERY_LOW, "20", RuleActionType.SET_REFRESH_RATE, "60"),
            AutomationRule("r2", "Game", true, RuleTriggerType.APP_OPENED, "com.game.fps", RuleActionType.SET_GAME_MODE, "on"),
            AutomationRule("r3", "OffRule", false, RuleTriggerType.HEADSET_CONNECTED, "", RuleActionType.SET_MEDIA_VOLUME, "80")
        )
        val restored = AutomationRuleManager.deserialize(AutomationRuleManager.serialize(rules))
        assertEquals(rules, restored)
        assertTrue(AutomationRuleManager.matchesTrigger(rules[0], RuleTriggerType.BATTERY_LOW, "18"))
        assertFalse(AutomationRuleManager.matchesTrigger(rules[0], RuleTriggerType.BATTERY_LOW, "45"))
        assertTrue(AutomationRuleManager.matchesTrigger(rules[1], RuleTriggerType.APP_OPENED, "com.game.fps"))
        assertFalse(AutomationRuleManager.matchesTrigger(rules[2], RuleTriggerType.HEADSET_CONNECTED, ""))
    }

    @Test
    fun healthScoreAndSystemSnapshotDiffAndAppBackupRoundTrip() {
        val checks = listOf(
            HealthCheckItem("a", "A", "A", "", "", true, 20, false),
            HealthCheckItem("b", "B", "B", "", "", false, 15, true),
            HealthCheckItem("c", "C", "C", "", "", false, 10, false)
        )
        assertEquals(75, SystemHealthAuditor.computeScore(checks))

        val before = SystemSnapshot(
            id = "s1", name = "Before", createdAtMs = 1L,
            globalSettings = mapOf("private_dns_mode" to "off", "adb_enabled" to "0"),
            secureSettings = mapOf("clock_seconds" to "0"),
            systemSettings = emptyMap(),
            disabledPackages = setOf("com.bloat.one")
        )
        val after = before.copy(
            id = "s2",
            globalSettings = mapOf("private_dns_mode" to "hostname", "adb_enabled" to "0"),
            disabledPackages = setOf("com.bloat.one", "com.bloat.two")
        )
        val diffs = SystemSnapshotManager.diff(before, after)
        assertEquals(2, diffs.size)
        assertTrue(diffs.any { it.scope == "global" && it.key == "private_dns_mode" && it.beforeValue == "off" && it.afterValue == "hostname" })
        assertTrue(diffs.any { it.scope == "package" && it.key == "com.bloat.two" && it.beforeValue == "enabled" && it.afterValue == "disabled" })

        val manifest = AppBackupManifest(
            createdAtMs = 123L, deviceModel = "Pixel", androidVersion = "Android 15",
            apps = listOf(BackedUpAppRecord("com.demo.app", "Demo", "1.0", "demo.apk", listOf("android.permission.CAMERA")))
        )
        val parsed = AppBackupManager.parseManifest(AppBackupManager.serializeManifest(manifest))
        assertEquals(manifest, parsed)
    }
}
