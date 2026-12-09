package dev.anjelojcr.slimdroid.shell

import android.content.Context
import dev.anjelojcr.slimdroid.data.BackendStatus
import dev.anjelojcr.slimdroid.data.ExecutionBackend
import java.io.InputStream

object CommandExecutor {
    private const val PREFS_NAME = "slimdroid_prefs"
    private const val KEY_BACKEND = "execution_backend"

    @Volatile
    private var preferredBackend: ExecutionBackend = ExecutionBackend.AUTO

    fun init(context: Context) {
        ShizukuEngine.init()
        val saved = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BACKEND, ExecutionBackend.AUTO.name)
        preferredBackend = runCatching { ExecutionBackend.valueOf(saved ?: "") }
            .getOrDefault(ExecutionBackend.AUTO)
    }

    fun getBackend(): ExecutionBackend = preferredBackend

    fun setBackend(context: Context, backend: ExecutionBackend) {
        preferredBackend = backend
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BACKEND, backend.name)
            .apply()
    }

    fun resolveStatus(checkRoot: Boolean = false): BackendStatus {
        val shizukuGranted = ShizukuEngine.isPermissionGranted()
        val rootGranted = if (checkRoot) RootEngine.isAvailable(forceRecheck = false) else RootEngine.cachedStatus()

        return when (preferredBackend) {
            ExecutionBackend.SHIZUKU -> when {
                shizukuGranted && ShizukuEngine.isRunningAsRoot() -> BackendStatus.SHIZUKU_ROOT
                shizukuGranted -> BackendStatus.SHIZUKU_ADB
                else -> BackendStatus.ADB_ONLY
            }
            ExecutionBackend.ROOT -> when {
                rootGranted -> BackendStatus.DIRECT_ROOT
                else -> BackendStatus.ADB_ONLY
            }
            ExecutionBackend.AUTO -> when {
                shizukuGranted && ShizukuEngine.isRunningAsRoot() -> BackendStatus.SHIZUKU_ROOT
                shizukuGranted -> BackendStatus.SHIZUKU_ADB
                rootGranted -> BackendStatus.DIRECT_ROOT
                else -> BackendStatus.ADB_ONLY
            }
        }
    }

    fun hasPrivilegedAccess(probeRoot: Boolean = true): Boolean {
        return when (preferredBackend) {
            ExecutionBackend.SHIZUKU -> if (probeRoot) ShizukuEngine.hasPermission() else ShizukuEngine.isPermissionGranted()
            ExecutionBackend.ROOT -> if (probeRoot) RootEngine.isAvailable(forceRecheck = false) else RootEngine.cachedStatus()
            ExecutionBackend.AUTO -> {
                val shizukuOk = if (probeRoot) ShizukuEngine.hasPermission() else ShizukuEngine.isPermissionGranted()
                if (shizukuOk) {
                    true
                } else if (probeRoot) {
                    RootEngine.isAvailable(forceRecheck = false)
                } else {
                    RootEngine.cachedStatus()
                }
            }
        }
    }

    fun execute(command: Array<String>): ShellResult {
        return when (preferredBackend) {
            ExecutionBackend.SHIZUKU -> ShizukuEngine.execute(command)
            ExecutionBackend.ROOT -> RootEngine.execute(command)
            ExecutionBackend.AUTO -> {
                if (ShizukuEngine.hasPermission()) {
                    ShizukuEngine.execute(command)
                } else if (RootEngine.isAvailable(forceRecheck = false)) {
                    RootEngine.execute(command)
                } else {
                    ShellResult(-1, "Neither Shizuku nor Root access is available")
                }
            }
        }
    }

    fun executeWithInput(command: Array<String>, stdin: InputStream): ShellResult {
        return when (preferredBackend) {
            ExecutionBackend.SHIZUKU -> ShizukuEngine.executeWithInput(command, stdin)
            ExecutionBackend.ROOT -> RootEngine.executeWithInput(command, stdin)
            ExecutionBackend.AUTO -> {
                if (ShizukuEngine.hasPermission()) {
                    ShizukuEngine.executeWithInput(command, stdin)
                } else if (RootEngine.isAvailable(forceRecheck = false)) {
                    RootEngine.executeWithInput(command, stdin)
                } else {
                    ShellResult(-1, "Neither Shizuku nor Root access is available")
                }
            }
        }
    }

    internal fun buildBatchScript(commands: List<Array<String>>): String {
        return commands
            .filter { it.isNotEmpty() }
            .joinToString("\n") { cmd -> cmd.joinToString(" ") { RootEngine.shellQuote(it) } }
    }

    /**
     * Executes multiple shell commands inside a single privileged `sh -c` invocation,
     * dramatically cutting process spawn overhead and preventing repeated Magisk/KSU prompts.
     */
    fun executeBatch(commands: List<Array<String>>): ShellResult {
        val script = buildBatchScript(commands)
        if (script.isBlank()) return ShellResult(0, "")
        return execute(arrayOf("sh", "-c", script))
    }
}
