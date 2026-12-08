package dev.anjelojcr.slimdroid.shell

import android.util.Log
import java.io.File
import java.io.InputStream

object RootEngine {
    private const val TAG = "RootEngine"

    @Volatile
    private var cachedRootAvailable: Boolean? = null

    private val suPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/magisk/.core/bin/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su"
    )

    fun hasSuBinary(): Boolean {
        if (suPaths.any { path -> runCatching { File(path).exists() }.getOrDefault(false) }) {
            return true
        }
        val pathEnv = System.getenv("PATH").orEmpty()
        return pathEnv.split(":").any { dir ->
            dir.isNotBlank() && runCatching { File(dir, "su").exists() }.getOrDefault(false)
        }
    }

    fun isAvailable(forceRecheck: Boolean = false): Boolean {
        if (!forceRecheck) {
            cachedRootAvailable?.let { return it }
        }
        if (!hasSuBinary()) {
            cachedRootAvailable = false
            return false
        }
        val probe = execute(arrayOf("id"))
        val granted = probe.isSuccess && probe.output.contains("uid=0")
        cachedRootAvailable = granted
        return granted
    }

    fun cachedStatus(): Boolean = cachedRootAvailable == true

    fun execute(command: Array<String>): ShellResult {
        if (command.isEmpty()) {
            return ShellResult(-1, "Empty command")
        }
        val shellCommand = command.joinToString(" ") { shellQuote(it) }
        return try {
            val process = ProcessBuilder("su", "-c", shellCommand)
                .redirectErrorStream(false)
                .start()
            val result = ProcessStreamDrainer.runAndCollect(process)
            Log.d(TAG, "Root exit=${result.exitCode} cmd=${command.joinToString(" ")}")
            result
        } catch (t: Throwable) {
            Log.e(TAG, "Root execution error: ${command.joinToString(" ")}", t)
            ShellResult(-1, t.message ?: t.javaClass.simpleName)
        }
    }

    fun executeWithInput(command: Array<String>, stdin: InputStream): ShellResult {
        if (command.isEmpty()) {
            return ShellResult(-1, "Empty command")
        }
        val shellCommand = command.joinToString(" ") { shellQuote(it) }
        return try {
            val process = ProcessBuilder("su", "-c", shellCommand)
                .redirectErrorStream(false)
                .start()
            val result = ProcessStreamDrainer.runWithInput(process, stdin)
            Log.d(TAG, "Root(stdin) exit=${result.exitCode} cmd=${command.joinToString(" ")}")
            result
        } catch (t: Throwable) {
            Log.e(TAG, "Root(stdin) execution error: ${command.joinToString(" ")}", t)
            ShellResult(-1, t.message ?: t.javaClass.simpleName)
        }
    }

    internal fun shellQuote(arg: String): String {
        if (arg.isEmpty()) return "''"
        val safe = arg.all { ch ->
            ch.isLetterOrDigit() || ch in setOf('.', '_', '-', '/', ':', '@', '+', '=', ',')
        }
        if (safe) return arg
        return "'" + arg.replace("'", "'\\''") + "'"
    }
}
