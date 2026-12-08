package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.tools.DebloatPresetManager
import dev.anjelojcr.slimdroid.tools.ProcessMonitorManager
import dev.anjelojcr.slimdroid.tools.TerminalHistoryStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProToolsManagersTest {

    @Test
    fun batchScriptQuotesAndJoinsSafely() {
        val script = CommandExecutor.buildBatchScript(
            listOf(
                arrayOf("am", "force-stop", "com.example.app"),
                arrayOf("settings", "put", "global", "key", "hello world")
            )
        )
        assertEquals(
            "am force-stop com.example.app\nsettings put global key 'hello world'",
            script
        )
    }

    @Test
    fun debloatPresetRoundTripJsonAndPlainText() {
        val json = DebloatPresetManager.buildPresetJson(
            name = "My Xiaomi Preset",
            removePkgs = listOf("com.miui.analytics", "com.facebook.services"),
            disablePkgs = listOf("com.google.android.youtube")
        )
        val parsed = DebloatPresetManager.parsePreset(json)
        assertNotNull(parsed)
        assertEquals("My Xiaomi Preset", parsed!!.name)
        assertEquals(listOf("com.facebook.services", "com.miui.analytics"), parsed.removePackages)
        assertEquals(listOf("com.google.android.youtube"), parsed.disablePackages)

        val plain = DebloatPresetManager.parsePreset(
            """
            # My text list
            com.bloat.one
            not a valid pkg
            com.bloat.two
            """.trimIndent()
        )
        assertNotNull(plain)
        assertEquals(listOf("com.bloat.one", "com.bloat.two"), plain!!.removePackages)
        assertNull(DebloatPresetManager.parsePreset("   "))
    }

    @Test
    fun processMonitorParsesAndSortsPsOutput() {
        val sample = """
            PID USER     %CPU   RSS NAME
            1024 u0_a120  2.4 102400 com.whatsapp
            2048 u0_a210 18.5 256000 com.android.chrome
            512  root     0.1   4096 kworker/u16:2
        """.trimIndent()

        val procs = ProcessMonitorManager.parsePsOutput(sample)
        assertEquals(3, procs.size)
        assertEquals("com.android.chrome", procs[0].name)
        assertTrue(procs[0].isAndroidApp)
        assertEquals(250f, procs[0].rssMb, 0.1f)
        assertFalse(procs[2].isAndroidApp)
    }

    @Test
    fun terminalHistoryDeduplicatesAndCapsAtTwenty() {
        var list = emptyList<String>()
        for (i in 1..25) {
            list = TerminalHistoryStore.pushCommand(list, "cmd $i")
        }
        assertEquals(20, list.size)
        assertEquals("cmd 25", list.first())

        list = TerminalHistoryStore.pushCommand(list, "cmd 10")
        assertEquals("cmd 10", list.first())
        assertEquals(1, list.count { it == "cmd 10" })
    }
}
