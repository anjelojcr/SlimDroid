package dev.anjelojcr.slimdroid.core

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Environment
import dev.anjelojcr.slimdroid.data.DebloatActionResult
import dev.anjelojcr.slimdroid.data.DebloatAppInfo
import dev.anjelojcr.slimdroid.data.DebloatOutcome
import dev.anjelojcr.slimdroid.data.DebloatRisk
import dev.anjelojcr.slimdroid.data.DebloatState
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.shell.ShellResult
import java.io.File
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object DebloatManager {
    private const val DEFAULT_USER = "0"
    private const val ICON_CACHE_SIZE = 150
    private const val CACHE_TTL_MS = 45_000L

    data class AndroidUserInfo(
        val id: String,
        val name: String
    )

    internal data class BatchedPackageListing(
        val packagePaths: Map<String, String>,
        val installed: Set<String>,
        val disabled: Set<String>,
        val system: Set<String>
    )

    private data class CachedAppsEntry(
        val apps: List<DebloatAppInfo>,
        val loadedAtMs: Long,
        val privileged: Boolean
    )

    private data class ArchiveMeta(
        val label: String?,
        val flags: Int,
        val sharedUserId: String?
    )

    private data class Sources(
        val stored: Map<String, DebloatStore.Record>,
        val remote: Map<String, DebloatRemoteList.Entry>,
        val installed: Set<String>,
        val disabled: Set<String>,
        val system: Set<String>,
        val protectedPkgs: Set<String>
    )

    private val iconCache: MutableMap<String, Drawable> = Collections.synchronizedMap(
        object : LinkedHashMap<String, Drawable>(ICON_CACHE_SIZE, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Drawable>?): Boolean {
                return size > ICON_CACHE_SIZE
            }
        }
    )

    private val archiveMetaCache = ConcurrentHashMap<String, ArchiveMeta>()
    private val appsCache = ConcurrentHashMap<String, CachedAppsEntry>()

    @Volatile
    private var archiveMetaLocales: String? = null

    fun invalidateCache() {
        appsCache.clear()
    }

    fun listUsers(): List<AndroidUserInfo> {
        val fallback = listOf(AndroidUserInfo("0", "Principal"))
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return fallback
        val res = CommandExecutor.execute(arrayOf("pm", "list", "users"))
        if (!res.isSuccess || res.output.isBlank()) return fallback
        return parseUsersOutput(res.output).ifEmpty { fallback }
    }

    internal fun parseUsersOutput(raw: String): List<AndroidUserInfo> {
        val regex = Regex("""UserInfo\{(\d+):([^:}]+):""")
        val users = mutableListOf<AndroidUserInfo>()
        for (line in raw.lineSequence()) {
            val match = regex.find(line) ?: continue
            val id = match.groupValues[1].trim()
            val name = match.groupValues[2].trim().ifBlank { "User $id" }
            if (users.none { it.id == id }) {
                users.add(AndroidUserInfo(id, name))
            }
        }
        return users.sortedBy { it.id.toIntOrNull() ?: Int.MAX_VALUE }
    }

    fun loadApps(
        context: Context,
        userId: String = DEFAULT_USER,
        forceRefresh: Boolean = false
    ): List<DebloatAppInfo> {
        val locales = context.resources.configuration.locales.toLanguageTags()
        if (locales != archiveMetaLocales) {
            archiveMetaCache.clear()
            appsCache.clear()
            archiveMetaLocales = locales
        }

        val privileged = CommandExecutor.hasPrivilegedAccess(probeRoot = true)
        if (!forceRefresh) {
            val cached = appsCache[userId]
            if (cached != null &&
                cached.privileged == privileged &&
                (System.currentTimeMillis() - cached.loadedAtMs) < CACHE_TTL_MS
            ) {
                return cached.apps
            }
        }

        val loaded = if (privileged) {
            loadAppsPrivileged(context, userId)
        } else {
            loadAppsFallback(context)
        }
        appsCache[userId] = CachedAppsEntry(loaded, System.currentTimeMillis(), privileged)
        return loaded
    }

    private fun loadAppsPrivileged(context: Context, userId: String): List<DebloatAppInfo> {
        val batched = loadBatchedPackages(userId)
        val packagePaths = batched.packagePaths
        val installed = batched.installed
        val disabled = batched.disabled
        val system = batched.system

        if (packagePaths.isEmpty() || (installed.isEmpty() && userId == DEFAULT_USER)) {
            return if (userId == DEFAULT_USER) loadAppsFallback(context) else emptyList()
        }

        val protectedPkgs = DebloatProtection.protectedPackages(context)
        val visible = visibleApps(context)
        val stored = DebloatStore(context).all().associateBy { it.packageName }
        val remote = DebloatRemoteList.load(context, packagePaths.keys)

        val sources = Sources(
            stored = stored,
            remote = remote,
            installed = installed,
            disabled = disabled,
            system = system,
            protectedPkgs = protectedPkgs
        )

        val allPackages = (packagePaths.keys + if (userId == DEFAULT_USER) stored.keys else emptySet())
            .filter { it != context.packageName }

        return allPackages.map { pkg ->
            val visibleInfo = visible[pkg]
            val apkPath = packagePaths[pkg]
            if (visibleInfo != null) {
                fromInstalled(context, visibleInfo.first, visibleInfo.second, apkPath, sources)
            } else {
                fromArchive(context, pkg, apkPath, sources)
            }
        }.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    private fun loadBatchedPackages(userId: String): BatchedPackageListing {
        val u = userId.filter { it.isDigit() }.ifBlank { DEFAULT_USER }
        val batchRes = CommandExecutor.executeBatch(
            listOf(
                arrayOf("echo", "===DF_PATHS==="),
                arrayOf("pm", "list", "packages", "-f", "-u", "--user", u),
                arrayOf("echo", "===DF_INSTALLED==="),
                arrayOf("pm", "list", "packages", "--user", u),
                arrayOf("echo", "===DF_DISABLED==="),
                arrayOf("pm", "list", "packages", "-d", "--user", u),
                arrayOf("echo", "===DF_SYSTEM==="),
                arrayOf("pm", "list", "packages", "-s", "-u", "--user", u)
            )
        )
        val parsed = parseBatchedPackageListing(batchRes.output)
        if (parsed.packagePaths.isNotEmpty()) return parsed

        // Individual fallback if a custom ROM shell rejects batched output
        return BatchedPackageListing(
            packagePaths = listPackagePaths(u),
            installed = listPackages(arrayOf("pm", "list", "packages", "--user", u)),
            disabled = listPackages(arrayOf("pm", "list", "packages", "-d", "--user", u)),
            system = listPackages(arrayOf("pm", "list", "packages", "-s", "-u", "--user", u))
        )
    }

    internal fun parseBatchedPackageListing(raw: String): BatchedPackageListing {
        val paths = LinkedHashMap<String, String>()
        val installed = HashSet<String>()
        val disabled = HashSet<String>()
        val system = HashSet<String>()

        var section = ""
        for (rawLine in raw.lineSequence()) {
            val line = rawLine.trim()
            when (line) {
                "===DF_PATHS===" -> { section = "PATHS"; continue }
                "===DF_INSTALLED===" -> { section = "INSTALLED"; continue }
                "===DF_DISABLED===" -> { section = "DISABLED"; continue }
                "===DF_SYSTEM===" -> { section = "SYSTEM"; continue }
            }
            if (!line.startsWith("package:")) continue
            val body = line.removePrefix("package:")
            when (section) {
                "PATHS" -> {
                    val eq = body.lastIndexOf('=')
                    if (eq > 0 && eq < body.lastIndex) {
                        val path = body.substring(0, eq).trim()
                        val pkg = body.substring(eq + 1).trim()
                        if (pkg.isNotEmpty() && path.isNotEmpty()) paths[pkg] = path
                    }
                }
                "INSTALLED" -> body.trim().takeIf { it.isNotEmpty() }?.let { installed.add(it) }
                "DISABLED" -> body.trim().takeIf { it.isNotEmpty() }?.let { disabled.add(it) }
                "SYSTEM" -> body.trim().takeIf { it.isNotEmpty() }?.let { system.add(it) }
            }
        }
        return BatchedPackageListing(paths, installed, disabled, system)
    }

    /**
     * Read-only fallback when neither Shizuku nor Root is active (PC ADB companion mode):
     * lists apps visible via PackageManager so users can inspect UAD-ng ratings, back up readable APKs,
     * and copy exact adb shell commands.
     */
    private fun loadAppsFallback(context: Context): List<DebloatAppInfo> {
        val visible = visibleApps(context)
        if (visible.isEmpty()) return emptyList()

        val protectedPkgs = DebloatProtection.protectedPackages(context)
        val stored = DebloatStore(context).all().associateBy { it.packageName }
        val allKeys = (visible.keys + stored.keys).filter { it != context.packageName }.toSet()
        val remote = DebloatRemoteList.load(context, allKeys)

        val installed = HashSet<String>()
        val disabled = HashSet<String>()
        val system = HashSet<String>()

        for ((pkg, pair) in visible) {
            val appInfo = pair.first
            val isSys = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            if (isSys) system.add(pkg)
            if (appInfo.enabled) {
                installed.add(pkg)
            } else {
                installed.add(pkg)
                disabled.add(pkg)
            }
        }

        val sources = Sources(
            stored = stored,
            remote = remote,
            installed = installed,
            disabled = disabled,
            system = system,
            protectedPkgs = protectedPkgs
        )

        return allKeys.map { pkg ->
            val pair = visible[pkg]
            if (pair != null) {
                fromInstalled(context, pair.first, pair.second, pair.first.sourceDir, sources)
            } else {
                fromArchive(context, pkg, null, sources)
            }
        }.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    fun changedPackageCount(context: Context): Int = DebloatStore(context).all().size

    fun disable(context: Context, app: DebloatAppInfo, userId: String = DEFAULT_USER): Boolean =
        disableDetailed(context, app, userId).isSuccess

    fun disableDetailed(context: Context, app: DebloatAppInfo, userId: String = DEFAULT_USER): DebloatActionResult {
        if (app.isProtected) {
            return DebloatActionResult(
                packageName = app.packageName,
                label = app.label,
                outcome = DebloatOutcome.FAILED,
                detail = "Protected package — use Force Remove at your own risk"
            )
        }
        val u = userId.filter { it.isDigit() }.ifBlank { DEFAULT_USER }
        CommandExecutor.execute(arrayOf("am", "force-stop", "--user", u, app.packageName))
        val res = CommandExecutor.execute(arrayOf("pm", "disable-user", "--user", u, app.packageName))
        if (isPackageCommandSuccess(res.exitCode, res.output)) {
            if (u == DEFAULT_USER) DebloatStore(context).record(app.packageName, app.label, removed = false)
            invalidateCache()
            dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
            return DebloatActionResult(
                packageName = app.packageName,
                label = app.label,
                outcome = DebloatOutcome.DISABLED,
                methodUsed = "pm disable-user --user $u"
            )
        }
        return DebloatActionResult(
            packageName = app.packageName,
            label = app.label,
            outcome = DebloatOutcome.FAILED,
            detail = summarizeShellError(res)
        )
    }

    fun remove(context: Context, app: DebloatAppInfo, userId: String = DEFAULT_USER): Boolean =
        removeDetailed(context, app, userId).isSuccess

    fun removeDetailed(context: Context, app: DebloatAppInfo, userId: String = DEFAULT_USER): DebloatActionResult {
        if (app.isProtected) {
            return DebloatActionResult(
                packageName = app.packageName,
                label = app.label,
                outcome = DebloatOutcome.FAILED,
                detail = "Protected package — use Force Remove at your own risk"
            )
        }
        val u = userId.filter { it.isDigit() }.ifBlank { DEFAULT_USER }
        // Stop active processes first so foreground/bound services do not interfere with uninstall
        CommandExecutor.execute(arrayOf("am", "force-stop", "--user", u, app.packageName))

        val attempts = buildList {
            add("pm uninstall -k --user $u" to arrayOf("pm", "uninstall", "-k", "--user", u, app.packageName))
            add("pm uninstall --user $u" to arrayOf("pm", "uninstall", "--user", u, app.packageName))
            add("cmd package uninstall -k --user $u" to arrayOf("cmd", "package", "uninstall", "-k", "--user", u, app.packageName))
            add("cmd package uninstall --user $u" to arrayOf("cmd", "package", "uninstall", "--user", u, app.packageName))
            if (!app.isSystemApp && u == DEFAULT_USER) {
                add("pm uninstall" to arrayOf("pm", "uninstall", app.packageName))
            }
        }

        var lastError = ""
        for ((label, cmd) in attempts) {
            val res = CommandExecutor.execute(cmd)
            if (isPackageCommandSuccess(res.exitCode, res.output)) {
                if (u == DEFAULT_USER) DebloatStore(context).record(app.packageName, app.label, removed = true)
                invalidateCache()
                dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
                return DebloatActionResult(
                    packageName = app.packageName,
                    label = app.label,
                    outcome = DebloatOutcome.UNINSTALLED,
                    methodUsed = label
                )
            }
            val err = summarizeShellError(res)
            if (err.isNotBlank()) lastError = err
        }

        return DebloatActionResult(
            packageName = app.packageName,
            label = app.label,
            outcome = DebloatOutcome.FAILED,
            detail = lastError.ifBlank { "Package Manager rejected uninstall" }
        )
    }

    /**
     * Aggressive multi-stage removal for stubborn or OEM/protected packages (at user's own risk).
     * Never removes hard-core bootloop packages (android, SystemUI, Settings, DroidForge).
     */
    fun forceRemoveDetailed(
        context: Context,
        app: DebloatAppInfo,
        userId: String = DEFAULT_USER,
        backupApkFirst: Boolean = false
    ): DebloatActionResult {
        if (DebloatProtection.isHardCritical(app.packageName, context.packageName)) {
            return DebloatActionResult(
                packageName = app.packageName,
                label = app.label,
                outcome = DebloatOutcome.BLOCKED_CRITICAL,
                detail = "Hard-core Android package blocked to prevent bootloop"
            )
        }

        val u = userId.filter { it.isDigit() }.ifBlank { DEFAULT_USER }
        val pkg = app.packageName
        val backupPath = if (backupApkFirst) exportApk(app, u) else null
        val backupTag = if (backupPath != null) " (APK respaldado)" else ""

        // Stage 1: Kill processes, clear app data/caches, strip OEM/Play system updates, block background ops
        CommandExecutor.executeBatch(
            listOf(
                arrayOf("am", "force-stop", "--user", u, pkg),
                arrayOf("pm", "clear", "--user", u, pkg),
                arrayOf("cmd", "package", "uninstall-system-updates", pkg),
                arrayOf("cmd", "appops", "set", "--user", u, pkg, "RUN_IN_BACKGROUND", "ignore"),
                arrayOf("cmd", "appops", "set", "--user", u, pkg, "RUN_ANY_IN_BACKGROUND", "ignore")
            )
        )

        // Stage 2: Escalated uninstall commands
        val uninstallAttempts = buildList {
            add("cmd package uninstall --user $u" to arrayOf("cmd", "package", "uninstall", "--user", u, pkg))
            add("pm uninstall --user $u" to arrayOf("pm", "uninstall", "--user", u, pkg))
            add("cmd package uninstall -k --user $u" to arrayOf("cmd", "package", "uninstall", "-k", "--user", u, pkg))
            add("pm uninstall -k --user $u" to arrayOf("pm", "uninstall", "-k", "--user", u, pkg))
            if (u == DEFAULT_USER) {
                add("pm uninstall" to arrayOf("pm", "uninstall", pkg))
            }
        }

        var lastUninstallError = ""
        for ((method, cmd) in uninstallAttempts) {
            val res = CommandExecutor.execute(cmd)
            if (isPackageCommandSuccess(res.exitCode, res.output)) {
                if (u == DEFAULT_USER) DebloatStore(context).record(pkg, app.label, removed = true)
                invalidateCache()
                dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
                return DebloatActionResult(
                    packageName = pkg,
                    label = app.label,
                    outcome = DebloatOutcome.FORCE_UNINSTALLED,
                    methodUsed = "$method$backupTag"
                )
            }
            val err = summarizeShellError(res)
            if (err.isNotBlank()) lastUninstallError = err
        }

        // Stage 3: ROM blocked uninstall -> Deep neutralize (force-stop + disable + hide + suspend)
        CommandExecutor.execute(arrayOf("am", "force-stop", "--user", u, pkg))
        val appliedNeutralizers = mutableListOf<String>()
        var lastNeutralizeError = ""

        val disableUserRes = CommandExecutor.execute(arrayOf("pm", "disable-user", "--user", u, pkg))
        if (isPackageCommandSuccess(disableUserRes.exitCode, disableUserRes.output)) {
            appliedNeutralizers.add("disable-user")
        } else {
            val disableRes = CommandExecutor.execute(arrayOf("pm", "disable", "--user", u, pkg))
            if (isPackageCommandSuccess(disableRes.exitCode, disableRes.output)) {
                appliedNeutralizers.add("disable")
            } else {
                lastNeutralizeError = summarizeShellError(disableUserRes)
            }
        }

        val hideRes = CommandExecutor.execute(arrayOf("pm", "hide", "--user", u, pkg))
        if (isPackageCommandSuccess(hideRes.exitCode, hideRes.output)) {
            appliedNeutralizers.add("hide")
        }

        val suspendRes = CommandExecutor.execute(arrayOf("pm", "suspend", "--user", u, pkg))
        if (isPackageCommandSuccess(suspendRes.exitCode, suspendRes.output)) {
            appliedNeutralizers.add("suspend")
        }

        if (appliedNeutralizers.isNotEmpty()) {
            val hiddenOrRemoved = "hide" in appliedNeutralizers
            if (u == DEFAULT_USER) DebloatStore(context).record(pkg, app.label, removed = hiddenOrRemoved)
            invalidateCache()
            dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
            return DebloatActionResult(
                packageName = pkg,
                label = app.label,
                outcome = DebloatOutcome.FORCE_DISABLED_HIDDEN,
                methodUsed = appliedNeutralizers.joinToString(" + ") + backupTag,
                detail = lastUninstallError
            )
        }

        return DebloatActionResult(
            packageName = pkg,
            label = app.label,
            outcome = DebloatOutcome.FAILED,
            detail = listOf(lastUninstallError, lastNeutralizeError)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" | ")
                .ifBlank { "ROM rejected both uninstall and disable/hide" }
        )
    }

    fun restore(context: Context, app: DebloatAppInfo, userId: String = DEFAULT_USER): Boolean {
        val u = userId.filter { it.isDigit() }.ifBlank { DEFAULT_USER }
        val done = restorePackage(app.packageName, wasRemoved = app.state == DebloatState.REMOVED, userId = u)
        if (done) {
            if (u == DEFAULT_USER) DebloatStore(context).forget(app.packageName)
            invalidateCache()
            dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
        }
        return done
    }

    fun restoreAll(context: Context): Int {
        val store = DebloatStore(context)
        var restored = 0
        for (record in store.all()) {
            if (restorePackage(record.packageName, wasRemoved = record.removed, userId = DEFAULT_USER)) {
                store.forget(record.packageName)
                restored++
            }
        }
        if (restored > 0) {
            invalidateCache()
            dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
        }
        return restored
    }

    fun exportApk(app: DebloatAppInfo, userId: String = DEFAULT_USER): String? {
        val u = userId.filter { it.isDigit() }.ifBlank { DEFAULT_USER }
        val paths = if (app.state == DebloatState.REMOVED) {
            listOfNotNull(app.apkPath)
        } else {
            val shellPaths = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
                apkPaths(app.packageName, u)
            } else {
                emptyList()
            }
            shellPaths.ifEmpty { listOfNotNull(app.apkPath) }
        }
        if (paths.isEmpty()) return null

        val root = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            PackageArchiveHelper.EXPORT_DIR
        )
        val singleFile = paths.size == 1
        val destination = if (singleFile) {
            File(root, "${app.packageName}.apk")
        } else {
            File(root, app.packageName)
        }
        val targetDir = if (singleFile) root else destination

        if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
            if (!runShell(arrayOf("mkdir", "-p", targetDir.absolutePath))) {
                return null
            }
            for (src in paths) {
                val target = if (singleFile) destination.absolutePath else targetDir.absolutePath
                if (!runShell(arrayOf("cp", src, target))) {
                    return null
                }
            }
            return destination.absolutePath
        }

        return runCatching {
            if (!targetDir.exists()) targetDir.mkdirs()
            for (src in paths) {
                val srcFile = File(src)
                val outFile = if (singleFile) destination else File(targetDir, srcFile.name)
                srcFile.copyTo(outFile, overwrite = true)
            }
            destination.absolutePath
        }.getOrNull()
    }

    fun cachedIcon(packageName: String): Drawable? = iconCache[packageName]

    fun loadIcon(context: Context, app: DebloatAppInfo): Drawable? {
        iconCache[app.packageName]?.let { return it }
        val icon = installedIcon(context, app.packageName) ?: archiveIcon(context, app)
        if (icon != null) {
            iconCache[app.packageName] = icon
        }
        return icon
    }

    private fun restorePackage(packageName: String, wasRemoved: Boolean, userId: String = DEFAULT_USER): Boolean {
        val u = userId.filter { it.isDigit() }.ifBlank { DEFAULT_USER }
        if (wasRemoved) {
            runPackageCommand(arrayOf("pm", "unhide", "--user", u, packageName))
            val installed = runPackageCommand(
                arrayOf("cmd", "package", "install-existing", "--user", u, packageName)
            )
            if (!installed) {
                // If the app was only hidden via force-neutralize, unhide + enable is enough
                val enabled = runPackageCommand(arrayOf("pm", "enable", "--user", u, packageName))
                runPackageCommand(arrayOf("pm", "unsuspend", "--user", u, packageName))
                return enabled
            }
        }
        runPackageCommand(arrayOf("pm", "unhide", "--user", u, packageName))
        runPackageCommand(arrayOf("pm", "unsuspend", "--user", u, packageName))
        return runPackageCommand(arrayOf("pm", "enable", "--user", u, packageName))
    }

    internal fun isPackageCommandSuccess(exitCode: Int, output: String): Boolean {
        val text = output.trim()
        val hasFailureMarker = text.contains("Failure", ignoreCase = true) ||
            text.contains("Exception", ignoreCase = true) ||
            text.contains("Permission denied", ignoreCase = true) ||
            text.contains("Unknown package", ignoreCase = true) ||
            text.contains("not installed", ignoreCase = true) ||
            text.contains("Error:", ignoreCase = true) ||
            text.contains("Failed", ignoreCase = true)
        if (hasFailureMarker) return false
        if (exitCode == 0) return true
        return text.contains("Success", ignoreCase = true) ||
            text.contains("new state:", ignoreCase = true) ||
            text.contains("new hide state:", ignoreCase = true) ||
            text.contains("new suspended state:", ignoreCase = true)
    }

    internal fun summarizeShellError(result: ShellResult): String {
        val cleaned = result.output
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(3)
            .joinToString(" · ")
        return when {
            cleaned.isNotBlank() -> cleaned.take(220)
            result.exitCode != 0 -> "exit=${result.exitCode}"
            else -> ""
        }
    }

    private fun runPackageCommand(command: Array<String>): Boolean {
        val result = CommandExecutor.execute(command)
        return isPackageCommandSuccess(result.exitCode, result.output)
    }

    private fun runShell(command: Array<String>): Boolean {
        return CommandExecutor.execute(command).isSuccess
    }

    private fun listPackagePaths(userId: String = DEFAULT_USER): Map<String, String> {
        val result = CommandExecutor.execute(arrayOf("pm", "list", "packages", "-f", "-u", "--user", userId))
        if (!result.isSuccess) return emptyMap()
        return result.output.lineSequence()
            .map { it.trim() }
            .mapNotNull { line ->
                if (!line.startsWith("package:")) return@mapNotNull null
                val body = line.removePrefix("package:")
                val eq = body.lastIndexOf('=')
                if (eq <= 0 || eq >= body.lastIndex) return@mapNotNull null
                val path = body.substring(0, eq).trim()
                val pkg = body.substring(eq + 1).trim()
                if (pkg.isEmpty() || path.isEmpty()) null else pkg to path
            }
            .toMap()
    }

    private fun listPackages(command: Array<String>): Set<String> {
        val result = CommandExecutor.execute(command)
        if (!result.isSuccess) return emptySet()
        return result.output.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    private fun apkPaths(packageName: String, userId: String = DEFAULT_USER): List<String> {
        val result = CommandExecutor.execute(arrayOf("pm", "path", "--user", userId, packageName))
        if (!result.isSuccess) return emptyList()
        return result.output.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }

    @Suppress("DEPRECATION")
    private fun visibleApps(context: Context): Map<String, Pair<ApplicationInfo, String?>> {
        val pm = context.packageManager
        val flags = PackageManager.MATCH_UNINSTALLED_PACKAGES or PackageManager.MATCH_DISABLED_COMPONENTS
        val packages = runCatching { pm.getInstalledPackages(flags) }.getOrNull()
        if (packages != null) {
            val map = HashMap<String, Pair<ApplicationInfo, String?>>(packages.size)
            for (pkgInfo in packages) {
                val appInfo = pkgInfo.applicationInfo ?: continue
                map[pkgInfo.packageName] = appInfo to pkgInfo.sharedUserId
            }
            return map
        }
        return runCatching {
            pm.getInstalledApplications(flags).associate { it.packageName to (it to null) }
        }.getOrDefault(emptyMap())
    }

    private fun fromInstalled(
        context: Context,
        appInfo: ApplicationInfo,
        sharedUserId: String?,
        apkPath: String?,
        sources: Sources
    ): DebloatAppInfo {
        val label = loadLabel(context.packageManager, appInfo)
        val target = DebloatProtection.Target(
            packageName = appInfo.packageName,
            uid = appInfo.uid,
            flags = appInfo.flags,
            sharedUserId = sharedUserId
        )
        return buildAppInfo(
            packageName = appInfo.packageName,
            label = label,
            apkPath = apkPath ?: appInfo.sourceDir,
            target = target,
            sources = sources
        )
    }

    private fun fromArchive(
        context: Context,
        packageName: String,
        apkPath: String?,
        sources: Sources
    ): DebloatAppInfo {
        val archive = apkPath?.let { archiveMeta(context, it) }
        val label = archive?.label
            ?: sources.stored[packageName]?.label
            ?: packageName
        val target = DebloatProtection.Target(
            packageName = packageName,
            uid = -1,
            flags = archive?.flags ?: 0,
            sharedUserId = archive?.sharedUserId
        )
        return buildAppInfo(
            packageName = packageName,
            label = label,
            apkPath = apkPath,
            target = target,
            sources = sources
        )
    }

    private fun buildAppInfo(
        packageName: String,
        label: String,
        apkPath: String?,
        target: DebloatProtection.Target,
        sources: Sources
    ): DebloatAppInfo {
        val remoteEntry = sources.remote[packageName]
        val isSystem = packageName in sources.system
        val state = stateOf(packageName, sources.installed, sources.disabled)
        val risk = when {
            remoteEntry != null -> remoteEntry.risk
            isSystem -> DebloatRisk.UNSAFE
            else -> null
        }
        val group = remoteEntry?.group
        val isProtected = remoteEntry?.risk == DebloatRisk.UNSAFE ||
            DebloatProtection.isProtected(target, sources.protectedPkgs)

        return DebloatAppInfo(
            packageName = packageName,
            label = label,
            apkPath = apkPath,
            isSystemApp = isSystem,
            state = state,
            risk = risk,
            group = group,
            isProtected = isProtected,
            isRestorable = isSystem,
            isChangedByApp = packageName in sources.stored,
            description = remoteEntry?.description
        )
    }

    private fun stateOf(
        packageName: String,
        installed: Set<String>,
        disabled: Set<String>
    ): DebloatState {
        return when {
            packageName in disabled -> DebloatState.DISABLED
            packageName in installed -> DebloatState.ACTIVE
            else -> DebloatState.REMOVED
        }
    }

    private fun archiveMeta(context: Context, apkPath: String): ArchiveMeta? {
        archiveMetaCache[apkPath]?.let { return it }
        val archive = PackageArchiveHelper.archiveInfo(context, apkPath) ?: return null
        val appInfo = archive.applicationInfo
        val label = appInfo?.let { loadLabel(context.packageManager, it) }
        val meta = ArchiveMeta(
            label = label,
            flags = appInfo?.flags ?: 0,
            sharedUserId = archive.sharedUserId
        )
        archiveMetaCache[apkPath] = meta
        return meta
    }

    private fun loadLabel(pm: PackageManager, appInfo: ApplicationInfo): String {
        val label = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrNull()
        return label?.takeIf { it.isNotBlank() } ?: appInfo.packageName
    }

    private fun installedIcon(context: Context, packageName: String): Drawable? {
        return runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
    }

    private fun archiveIcon(context: Context, app: DebloatAppInfo): Drawable? {
        val path = app.apkPath ?: return null
        val appInfo = PackageArchiveHelper.archiveInfo(context, path)?.applicationInfo ?: return null
        return runCatching { appInfo.loadIcon(context.packageManager) }.getOrNull()
    }
}
