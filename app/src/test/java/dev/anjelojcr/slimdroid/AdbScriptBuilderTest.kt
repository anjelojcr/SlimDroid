package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.core.AdbScriptBuilder
import dev.anjelojcr.slimdroid.data.AdbCommandMode
import dev.anjelojcr.slimdroid.shell.RootEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class AdbScriptBuilderTest {

    @Test
    fun buildsExpectedAdbCommands() {
        assertEquals(
            "adb shell pm uninstall -k --user 0 com.example.bloat",
            AdbScriptBuilder.commandFor("com.example.bloat", AdbCommandMode.REMOVE)
        )
        assertEquals(
            "adb shell pm disable-user --user 0 com.example.bloat",
            AdbScriptBuilder.commandFor("com.example.bloat", AdbCommandMode.DISABLE)
        )
        assertEquals(
            "adb shell cmd package install-existing --user 0 com.example.bloat\n" +
                "adb shell pm enable --user 0 com.example.bloat",
            AdbScriptBuilder.commandFor("com.example.bloat", AdbCommandMode.RESTORE)
        )
    }

    @Test
    fun shellQuotesUnsafeArguments() {
        assertEquals("com.example.app", RootEngine.shellQuote("com.example.app"))
        assertEquals("'/sdcard/My Folder/a'\\''b.apk'", RootEngine.shellQuote("/sdcard/My Folder/a'b.apk"))
    }
}
