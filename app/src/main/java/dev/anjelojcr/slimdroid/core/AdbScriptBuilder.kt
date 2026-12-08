package dev.anjelojcr.slimdroid.core

import dev.anjelojcr.slimdroid.data.AdbCommandMode

object AdbScriptBuilder {
    private const val USER = "0"

    fun commandFor(packageName: String, mode: AdbCommandMode): String {
        return when (mode) {
            AdbCommandMode.REMOVE -> "adb shell pm uninstall -k --user $USER $packageName"
            AdbCommandMode.DISABLE -> "adb shell pm disable-user --user $USER $packageName"
            AdbCommandMode.RESTORE -> buildString {
                appendLine("adb shell cmd package install-existing --user $USER $packageName")
                append("adb shell pm enable --user $USER $packageName")
            }
        }
    }

    fun scriptFor(packageNames: List<String>, mode: AdbCommandMode): String {
        if (packageNames.isEmpty()) return ""
        return packageNames.distinct().joinToString("\n") { pkg ->
            commandFor(pkg, mode)
        }
    }
}
