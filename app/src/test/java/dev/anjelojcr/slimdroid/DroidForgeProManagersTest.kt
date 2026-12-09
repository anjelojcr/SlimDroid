package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.core.DebloatManager
import dev.anjelojcr.slimdroid.tools.AppDeepInspectorManager
import dev.anjelojcr.slimdroid.tools.AppFirewallManager
import dev.anjelojcr.slimdroid.tools.LayoutInspectorManager
import dev.anjelojcr.slimdroid.tools.LogcatManager
import dev.anjelojcr.slimdroid.tools.StorageAnalyzerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DroidForgeProManagersTest {

    @Test
    fun debloatParsesMultiUserAndBatchedPackageListing() {
        val usersRaw = """
            Users:
            	UserInfo{0:Propietario:c13} running
            	UserInfo{999:XSpace:1000010} running
            	UserInfo{10:Trabajo:30}
        """.trimIndent()
        val users = DebloatManager.parseUsersOutput(usersRaw)
        assertEquals(listOf("0", "10", "999"), users.map { it.id })
        assertEquals("XSpace", users.first { it.id == "999" }.name)

        val batchRaw = """
            ===DF_PATHS===
            package:/system/app/Bloat/Bloat.apk=com.oem.bloat
            package:/data/app/UserApp/base.apk=com.user.game
            ===DF_INSTALLED===
            package:com.user.game
            ===DF_DISABLED===
            package:com.oem.bloat
            ===DF_SYSTEM===
            package:com.oem.bloat
        """.trimIndent()
        val listing = DebloatManager.parseBatchedPackageListing(batchRaw)
        assertEquals(2, listing.packagePaths.size)
        assertEquals("/system/app/Bloat/Bloat.apk", listing.packagePaths["com.oem.bloat"])
        assertTrue("com.user.game" in listing.installed)
        assertTrue("com.oem.bloat" in listing.disabled)
        assertTrue("com.oem.bloat" in listing.system)
    }

    @Test
    fun storageParsersHandleDuAndLsOutput() {
        val du = StorageAnalyzerManager.parseDuOutput("0|204800\n1|1024\nbadline\n")
        assertEquals(204800L, du[0])
        assertEquals(1024L, du[1])

        val ls = """
            -rw-rw---- 1 u0_a123 media_rw 35651584 2026-12-01 10:22 /sdcard/Download/BigGame.apk
            -rw-rw---- 1 u0_a123 media_rw 1048576 2026-12-01 10:23 /sdcard/Download/Small.apk
        """.trimIndent()
        val heavy = StorageAnalyzerManager.parseLsFiles(ls, onlyHeavy = true)
        assertEquals(1, heavy.size)
        assertEquals("BigGame.apk", heavy.first().name)
        assertTrue(heavy.first().isApk)

        val allApks = StorageAnalyzerManager.parseLsFiles(ls, onlyHeavy = false)
        assertEquals(2, allApks.size)
    }

    @Test
    fun firewallParsesBlockedUidsAboveSystemRange() {
        val raw = "Restrict background blacklisted UIDs: 1000 10234 10412"
        val uids = AppFirewallManager.parseBlockedUids(raw)
        assertEquals(setOf(10234, 10412), uids)
        assertFalse(1000 in uids)
    }

    @Test
    fun logcatParserExtractsTimestampLevelTagPidAndMessage() {
        val raw = """
            --------- beginning of main
            12-09 18:10:01.123 E/ActivityManager( 1234): ANR in com.example.app
            12-09 18:10:02.456 W/PackageManager( 987): DELETE_FAILED_INTERNAL_ERROR
        """.trimIndent()
        val entries = LogcatManager.parseLogcatLines(raw)
        assertEquals(2, entries.size)
        assertEquals('E', entries[0].level)
        assertEquals("ActivityManager", entries[0].tag)
        assertEquals("1234", entries[0].pid)
        assertEquals("ANR in com.example.app", entries[0].message)
        assertEquals('W', entries[1].level)
    }

    @Test
    fun layoutInspectorParsesUiAutomatorXmlBoundsAndIds() {
        val xml = """
            <hierarchy rotation="0">
              <node index="0" text="Descargar" resource-id="dev.anjelojcr.slimdroid:id/btn_download" class="android.widget.Button" package="dev.anjelojcr.slimdroid" content-desc="" clickable="true" enabled="true" bounds="[48,200][1032,320]" />
            </hierarchy>
        """.trimIndent()
        val nodes = LayoutInspectorManager.parseUiAutomatorXml(xml)
        assertEquals(1, nodes.size)
        val n = nodes.first()
        assertEquals("Button", n.className)
        assertEquals("btn_download", n.resourceId)
        assertEquals("Descargar", n.text)
        assertEquals(984, n.widthPx)
        assertEquals(120, n.heightPx)
        assertTrue(n.clickable)
    }

    @Test
    fun appInspectorDigestHexFormatsCorrectly() {
        val sha = AppDeepInspectorManager.digestHex("DroidForge".toByteArray(), "SHA-256")
        assertEquals(32, sha.split(':').size)
    }
}
