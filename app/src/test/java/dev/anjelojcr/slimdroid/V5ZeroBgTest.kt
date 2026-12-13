package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.tools.ApkPreScanManager
import dev.anjelojcr.slimdroid.tools.ApkScanVerdict
import dev.anjelojcr.slimdroid.tools.AppLockMode
import dev.anjelojcr.slimdroid.tools.BatteryHistoryManager
import dev.anjelojcr.slimdroid.tools.FavoritesManager
import dev.anjelojcr.slimdroid.tools.HardwareBenchmarkManager
import dev.anjelojcr.slimdroid.tools.LocalWebPanelServer
import dev.anjelojcr.slimdroid.tools.PrivacyAuditorManager
import dev.anjelojcr.slimdroid.tools.PrivacySensorType
import dev.anjelojcr.slimdroid.tools.SecurityLockManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V5ZeroBgTest {

    @Test
    fun parsesAppOpsPrivacyAccessAndSortsMostRecentFirst() {
        val sample = """
          Package com.social.app:
            CAMERA: allow; time=+2h15m ago; duration=+12s
            READ_CLIPBOARD: allow; time=+3m ago
          Package com.maps.nav:
            FINE_LOCATION: foreground
              Access: [fgsvc-s] +45s ago
            RECORD_AUDIO: ignore; time=+4d ago
        """.trimIndent()

        val entries = PrivacyAuditorManager.parseAppOpsDump(sample)
        assertEquals(4, entries.size)
        assertEquals("com.maps.nav", entries[0].packageName)
        assertEquals(PrivacySensorType.LOCATION, entries[0].sensor)
        assertEquals("com.social.app", entries[1].packageName)
        assertEquals(PrivacySensorType.CLIPBOARD, entries[1].sensor)
    }

    @Test
    fun evaluatesApkCompatibilityConflictsAndTrackers() {
        val (abis, trackers) = ApkPreScanManager.detectTrackersAndAbisFromEntries(
            listOf(
                "lib/armeabi-v7a/libcore.so",
                "assets/appsflyer_config.json",
                "com/google/android/gms/ads/AdView.class"
            )
        )
        assertEquals(listOf("armeabi-v7a"), abis)
        assertTrue(trackers.contains("AppsFlyer"))
        assertTrue(trackers.contains("Google AdMob"))

        val (verdict, warnEs, _) = ApkPreScanManager.evaluateCompatibility(
            detectedAbis = abis,
            deviceAbis = listOf("arm64-v8a"),
            apkVersionCode = 10,
            installedVersionCode = 12,
            apkCertSha256 = "aaaa",
            installedCertSha256 = "bbbb",
            dangerousPerms = listOf("CAMERA", "RECORD_AUDIO", "READ_SMS", "READ_CONTACTS"),
            trackers = trackers
        )
        assertEquals(ApkScanVerdict.BLOCKED, verdict)
        assertTrue(warnEs.any { it.contains("ABI incompatible") })
        assertTrue(warnEs.any { it.contains("Conflicto de firma") })
        assertTrue(warnEs.any { it.contains("Downgrade") })
    }

    @Test
    fun parsesSystemBatteryHistoryWithoutBackgroundService() {
        val dump = """
          +1m12s000ms (2) 094 +running status=discharging temp=321 volt=4120
          +15m02s100ms (2) 090 status=discharging temp=385 volt=4050
          +42m10s200ms (2) 084 status=discharging temp=410 volt=3980
        """.trimIndent()

        val pts = BatteryHistoryManager.parseSystemBatteryHistory(dump)
        assertEquals(3, pts.size)
        assertEquals(94, pts[0].levelPct)
        assertEquals(32.1f, pts[0].tempCelsius, 0.05f)
        assertEquals(84, pts[2].levelPct)
        assertEquals(41.0f, pts[2].tempCelsius, 0.05f)
    }

    @Test
    fun enforcesSecurityLockFavoritesPinAndStorageTiers() {
        assertFalse(SecurityLockManager.requiresUnlockForRoute(AppLockMode.OFF, "WIFI_PASSWORDS", false))
        assertTrue(SecurityLockManager.requiresUnlockForRoute(AppLockMode.SENSITIVE_ONLY, "WIFI_PASSWORDS", false))
        assertFalse(SecurityLockManager.requiresUnlockForRoute(AppLockMode.SENSITIVE_ONLY, "HEALTH_SCORE", false))
        assertTrue(SecurityLockManager.requiresUnlockForRoute(AppLockMode.FULL_APP, null, false))
        assertFalse(SecurityLockManager.requiresUnlockForRoute(AppLockMode.FULL_APP, null, true))

        val recents = FavoritesManager.updateRecentList(listOf("A", "B", "C"), "B", 3)
        assertEquals(listOf("B", "A", "C"), recents)

        val pin = LocalWebPanelServer.generatePin()
        assertEquals(6, pin.length)
        assertTrue(LocalWebPanelServer.verifyPin(pin, pin))
        assertFalse(LocalWebPanelServer.verifyPin("000000", "999999"))
        assertEquals("com.demo.app", LocalWebPanelServer.parseQueryParam("pkg=com.demo.app&pin=123456", "pkg"))

        assertTrue(HardwareBenchmarkManager.classifyStorageTier(620f, 1800f).contains("UFS 3.1"))
        assertTrue(HardwareBenchmarkManager.classifyStorageTier(45f, 120f).contains("eMMC"))
    }
}
