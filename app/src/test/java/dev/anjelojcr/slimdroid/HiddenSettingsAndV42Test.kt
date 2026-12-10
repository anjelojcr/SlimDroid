package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.tools.AudioToneEngine
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.HiddenSettingsCatalogManager
import dev.anjelojcr.slimdroid.tools.HiddenTarget
import dev.anjelojcr.slimdroid.tools.IntentExtraItem
import dev.anjelojcr.slimdroid.tools.IntentSpec
import dev.anjelojcr.slimdroid.tools.IntentTesterManager
import dev.anjelojcr.slimdroid.tools.PrivateDnsManager
import dev.anjelojcr.slimdroid.tools.PrivateDnsMode
import dev.anjelojcr.slimdroid.tools.SystemMeterMetric
import dev.anjelojcr.slimdroid.tools.SystemMeterReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class HiddenSettingsAndV42Test {

    @Test
    fun highVolumeBypassScriptUsesState2AndCsdKeys() {
        val disableScript = DeveloperOptionsManager.buildHighVolumeBypassScript(disabled = true)
        assertTrue(disableScript.contains("audio_safe_volume_state 2"))
        assertTrue(disableScript.contains("safe_media_volume_enabled 0"))
        assertTrue(disableScript.contains("unsafe_volume_music_active_ms 0"))
        assertTrue(disableScript.contains("audio_safe_csd_next_warning 999999.0"))
        assertTrue(disableScript.contains("audio.safemedia.bypass true"))

        val restoreScript = DeveloperOptionsManager.buildHighVolumeBypassScript(disabled = false)
        assertTrue(restoreScript.contains("audio_safe_volume_state 3"))
        assertTrue(restoreScript.contains("settings delete global audio_safe_csd_next_warning"))
    }

    @Test
    fun networkSpeedFormattingWorksForBytesKbAndMb() {
        assertEquals("512 B/s", SystemMeterReader.formatBytesPerSec(512L))
        assertEquals("512B", SystemMeterReader.formatBytesPerSec(512L, compact = true))
        assertEquals("42 KB/s", SystemMeterReader.formatBytesPerSec(42L * 1024L))
        assertEquals("42K", SystemMeterReader.formatBytesPerSec(42L * 1024L, compact = true))
        assertEquals("2.50 MB/s", SystemMeterReader.formatBytesPerSec((2.5 * 1024 * 1024).toLong()))
        assertEquals("2.5M", SystemMeterReader.formatBytesPerSec((2.5 * 1024 * 1024).toLong(), compact = true))
        assertEquals(9, SystemMeterMetric.entries.size)
    }

    @Test
    fun privateDnsValidationAndScriptBuilder() {
        assertTrue(PrivateDnsManager.isValidHostname("dns.adguard-dns.com"))
        assertTrue(PrivateDnsManager.isValidHostname("one.one.one.one"))
        assertTrue(PrivateDnsManager.isValidHostname("abc123.dns.nextdns.io"))
        assertFalse(PrivateDnsManager.isValidHostname(""))
        assertFalse(PrivateDnsManager.isValidHostname("https://dns.google"))
        assertFalse(PrivateDnsManager.isValidHostname("bad host name.com"))
        assertFalse(PrivateDnsManager.isValidHostname("localhost"))
        assertFalse(PrivateDnsManager.isValidHostname("dns.google;rm -rf /"))

        assertEquals(
            "settings put global private_dns_specifier dns.adguard-dns.com; settings put global private_dns_mode hostname",
            PrivateDnsManager.buildApplyScript(PrivateDnsMode.HOSTNAME, "dns.adguard-dns.com")
        )
        assertEquals(
            "settings put global private_dns_mode opportunistic",
            PrivateDnsManager.buildApplyScript(PrivateDnsMode.OPPORTUNISTIC, null)
        )
        assertNull(PrivateDnsManager.buildApplyScript(PrivateDnsMode.HOSTNAME, "invalid host"))
        assertTrue(PrivateDnsManager.presets.size >= 8)
    }

    @Test
    fun hiddenSettingsCatalogIntegrityAndHelpers() {
        val entries = HiddenSettingsCatalogManager.curatedEntries
        assertTrue("Expected at least 40 curated hidden settings", entries.size >= 40)
        assertEquals("Duplicate IDs found in hidden settings catalog", entries.size, entries.map { it.id }.toSet().size)
        assertTrue(entries.all { it.targets.isNotEmpty() })

        assertEquals("Notification Station", HiddenSettingsCatalogManager.humanizeActivityName("com.android.settings.Settings\$NotificationStationActivity"))
        assertEquals("Radio Info", HiddenSettingsCatalogManager.humanizeActivityName("com.android.settings.RadioInfo"))

        val (netCatEs, netCatEn) = HiddenSettingsCatalogManager.categorizeActivity("com.android.settings.wifi.WifiInfo", "Wi-Fi")
        assertEquals("Red y Conectividad", netCatEs)
        assertEquals("Network", netCatEn)

        val shellArgs = HiddenSettingsCatalogManager.buildShellStartArgs(
            HiddenTarget("com.android.settings", "com.android.settings.RadioInfo", "android.intent.action.MAIN")
        )
        assertNotNull(shellArgs)
        assertEquals(listOf("am", "start", "-n", "com.android.settings/com.android.settings.RadioInfo"), shellArgs!!.toList())
    }

    @Test
    fun intentTesterBuildsAccurateAmStartArgsAndCommand() {
        val spec = IntentSpec(
            action = "android.intent.action.VIEW",
            dataUri = "https://github.com/anjelojcr/SlimDroid",
            packageName = "com.android.settings",
            className = "com.android.settings.Settings\$NotificationStationActivity",
            extras = listOf(
                IntentExtraItem("debug", "true", "boolean"),
                IntentExtraItem("count", "42", "int"),
                IntentExtraItem("tag", "hello world", "string")
            )
        )
        val args = IntentTesterManager.buildAmStartArgs(spec).toList()
        assertTrue(args.contains("-a"))
        assertTrue(args.contains("-d"))
        assertTrue(args.contains("-n"))
        assertTrue(args.contains("com.android.settings/com.android.settings.Settings\$NotificationStationActivity"))
        assertTrue(args.contains("--ez"))
        assertTrue(args.contains("--ei"))
        assertTrue(args.contains("--es"))

        val formatted = IntentTesterManager.formatAdbCommand(spec)
        assertTrue(formatted.startsWith("adb shell am start"))
        assertTrue(formatted.contains("'com.android.settings/com.android.settings.Settings\$NotificationStationActivity'"))
        assertTrue(formatted.contains("'hello world'"))
    }

    @Test
    fun audioToneEngineGeneratesValidStereoSineWaveAndChannelIsolation() {
        val (leftOnlyPcm, nextPhase) = AudioToneEngine.generateStereoSinePcm(
            freqHz = 440.0,
            sampleRate = 44100,
            frameCount = 256,
            startPhase = 0.0,
            leftGain = 1f,
            rightGain = 0f
        )
        assertEquals(512, leftOnlyPcm.size)
        assertTrue(nextPhase in 0.0..(2.0 * Math.PI))
        var maxLeft = 0
        var maxRight = 0
        for (i in 0 until 256) {
            maxLeft = maxOf(maxLeft, abs(leftOnlyPcm[i * 2].toInt()))
            maxRight = maxOf(maxRight, abs(leftOnlyPcm[i * 2 + 1].toInt()))
        }
        assertTrue("Left channel should have strong sine signal", maxLeft > 20000)
        assertEquals("Right channel must be silent in Left-Only mode", 0, maxRight)
    }
}
