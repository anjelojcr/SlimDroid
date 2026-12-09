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
    private const val USER = "0"
    private const val ICON_CACHE_SIZE = 150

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

    @Volatile
    private var archiveMetaLocales: String? = null

    fun loadApps(context: Context): List<DebloatAppInfo> {
        val locales = context.resources.configuration.locales.toLanguageTags()
        if (locales != archiveMetaLocales) {
            archiveMetaCache.clear()
            archiveMetaLocales = locales
        }

        val privileged = CommandExecutor.hasPrivilegedAccess(probeRoot = true)
        return if (privileged) {
            loadAppsPrivileged(context)
        } else {
            loadAppsFallback(context)
        }
    }

    private fun loadAppsPrivileged(context: Context): List<DebloatAppInfo> {
        val packagePaths = listPackagePaths()
        val installed = listPackages(arrayOf("pm", "list", "packages", "--user", USER))
        val disabled = listPackages(arrayOf("pm", "list", "packages", "-d", "--user", USER))
        val system = listPackages(arrayOf("pm", "list", "packages", "-s", "-u", "--user", USER))

        if (packagePaths.isEmpty() || installed.isEmpty() || system.isEmpty()) {
            return loadAppsFallback(context)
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

        val allPackages = (packagePaths.keys + stored.keys)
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

    fun disable(context: Context, app: DebloatAppInfo): Boolean =
        disableDetailed(context, app).isSuccess

    fun disableDetailed(context: Context, app: DebloatAppInfo): DebloatActionResult {
        if (app.isProtected) {
            return DebloatActionResult(
                packageName = app.packageName,
                label = app.label,
                outcome = DebloatOutcome.FAILED,
                detail = "Protected package — use Force Remove at your own risk"
            )
        }
        CommandExecutor.execute(arrayOf("am", "force-stop", app.packageName))
        val res = CommandExecutor.execute(arrayOf("pm", "disable-user", "--user", USER, app.packageName))
        if (isPackageCommandSuccess(res.exitCode, res.output)) {
            DebloatStore(context).record(app.packageName, app.label, removed = false)
            dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
            return DebloatActionResult(
                packageName = app.packageName,
                label = app.label,
                outcome = DebloatOutcome.DISABLED,
                methodUsed = "pm disable-user"
            )
        }
        return DebloatActionResult(
            packageName = app.packageName,
            label = app.label,
            outcome = DebloatOutcome.FAILED,
            detail = summarizeShellError(res)
        )
    }

    fun remove(context: Context, app: DebloatAppInfo): Boolean =
        removeDetailed(context, app).isSuccess

    fun removeDetailed(context: Context, app: DebloatAppInfo): DebloatActionResult {
        if (app.isProtected) {
            return DebloatActionResult(
                packageName = app.packageName,
                label = app.label,
                outcome = DebloatOutcome.FAILED,
                detail = "Protected package — use Force Remove at your own risk"
            )
        }
        // Stop active processes first so foreground/bound services do not interfere with uninstall
        CommandExecutor.execute(arrayOf("am", "force-stop", app.packageName))

        val attempts = buildList {
            add("pm uninstall -k --user 0" to arrayOf("pm", "uninstall", "-k", "--user", USER, app.packageName))
            add("pm uninstall --user 0" to arrayOf("pm", "uninstall", "--user", USER, app.packageName))
            add("cmd package uninstall -k --user 0" to arrayOf("cmd", "package", "uninstall", "-k", "--user", USER, app.packageName))
            add("cmd package uninstall --user 0" to arrayOf("cmd", "package", "uninstall", "--user", USER, app.packageName))
            if (!app.isSystemApp) {
                add("pm uninstall" to arrayOf("pm", "uninstall", app.packageName))
            }
        }

        var lastError = ""
        for ((label, cmd) in attempts) {
            val res = CommandExecutor.execute(cmd)
            if (isPackageCommandSuccess(res.exitCode, res.output)) {
                DebloatStore(context).record(app.packageName, app.label, removed = true)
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
     * Never removes hard-core bootloop packages (android, SystemUI, Settings, SlimDroid).
     * Stage 1: Force-stop, clear data, strip updated-system-app patches, revoke background ops.
     * Stage 2: Escalated uninstall commands (`cmd package uninstall`, `pm uninstall`).
     * Stage 3: If the ROM hard-blocks `pm uninstall` (e.g. DELETE_FAILED_INTERNAL_ERROR),
     *          neutralizes the app via `disable-user` + `disable` + `hide` + `suspend`.
     */
    fun forceRemoveDetailed(context: Context, app: DebloatAppInfo): DebloatActionResult {
        if (DebloatProtection.isHardCritical(app.packageName, context.packageName)) {
            return DebloatActionResult(
                packageName = app.packageName,
                label = app.label,
                outcome = DebloatOutcome.BLOCKED_CRITICAL,
                detail = "Hard-core Android package blocked to prevent bootloop"
            )
        }

        val pkg = app.packageName

        // Stage 1: Kill processes, clear app data/caches, strip OEM/Play system updates, block background ops
        CommandExecutor.execute(arrayOf("am", "force-stop", pkg))
        CommandExecutor.execute(arrayOf("pm", "clear", "--user", USER, pkg))
        CommandExecutor.execute(arrayOf("cmd", "package", "uninstall-system-updates", pkg))
        CommandExecutor.execute(arrayOf("cmd", "appops", "set", pkg, "RUN_IN_BACKGROUND", "ignore"))
        CommandExecutor.execute(arrayOf("cmd", "appops", "set", pkg, "RUN_ANY_IN_BACKGROUND", "ignore"))

        // Stage 2: Escalated uninstall commands
        val uninstallAttempts = listOf(
            "cmd package uninstall --user 0" to arrayOf("cmd", "package", "uninstall", "--user", USER, pkg),
            "pm uninstall --user 0" to arrayOf("pm", "uninstall", "--user", USER, pkg),
            "cmd package uninstall -k --user 0" to arrayOf("cmd", "package", "uninstall", "-k", "--user", USER, pkg),
            "pm uninstall -k --user 0" to arrayOf("pm", "uninstall", "-k", "--user", USER, pkg),
            "pm uninstall" to arrayOf("pm", "uninstall", pkg)
        )

        var lastUninstallError = ""
        for ((method, cmd) in uninstallAttempts) {
            val res = CommandExecutor.execute(cmd)
            if (isPackageCommandSuccess(res.exitCode, res.output)) {
                DebloatStore(context).record(pkg, app.label, removed = true)
                dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
                return DebloatActionResult(
                    packageName = pkg,
                    label = app.label,
                    outcome = DebloatOutcome.FORCE_UNINSTALLED,
                    methodUsed = method
                )
            }
            val err = summarizeShellError(res)
            if (err.isNotBlank()) lastUninstallError = err
        }

        // Stage 3: ROM blocked uninstall -> Deep neutralize (force-stop + disable + hide + suspend)
        CommandExecutor.execute(arrayOf("am", "force-stop", pkg))
        val appliedNeutralizers = mutableListOf<String>()
        var lastNeutralizeError = ""

        val disableUserRes = CommandExecutor.execute(arrayOf("pm", "disable-user", "--user", USER, pkg))
        if (isPackageCommandSuccess(disableUserRes.exitCode, disableUserRes.output)) {
            appliedNeutralizers.add("disable-user")
        } else {
            val disableRes = CommandExecutor.execute(arrayOf("pm", "disable", "--user", USER, pkg))
            if (isPackageCommandSuccess(disableRes.exitCode, disableRes.output)) {
                appliedNeutralizers.add("disable")
            } else {
                lastNeutralizeError = summarizeShellError(disableUserRes)
            }
        }

        val hideRes = CommandExecutor.execute(arrayOf("pm", "hide", "--user", USER, pkg))
        if (isPackageCommandSuccess(hideRes.exitCode, hideRes.output)) {
            appliedNeutralizers.add("hide")
        }

        val suspendRes = CommandExecutor.execute(arrayOf("pm", "suspend", "--user", USER, pkg))
        if (isPackageCommandSuccess(suspendRes.exitCode, suspendRes.output)) {
            appliedNeutralizers.add("suspend")
        }

        if (appliedNeutralizers.isNotEmpty()) {
            val hiddenOrRemoved = "hide" in appliedNeutralizers
            DebloatStore(context).record(pkg, app.label, removed = hiddenOrRemoved)
            dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
            return DebloatActionResult(
                packageName = pkg,
                label = app.label,
                outcome = DebloatOutcome.FORCE_DISABLED_HIDDEN,
                methodUsed = appliedNeutralizers.joinToString(" + "),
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

    fun restore(context: Context, app: DebloatAppInfo): Boolean {
        val done = restorePackage(app.packageName, wasRemoved = app.state == DebloatState.REMOVED)
        if (done) {
            DebloatStore(context).forget(app.packageName)
            dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
        }
        return done
    }

    fun restoreAll(context: Context): Int {
        val store = DebloatStore(context)
        var restored = 0
        for (record in store.all()) {
            if (restorePackage(record.packageName, wasRemoved = record.removed)) {
                store.forget(record.packageName)
                restored++
            }
        }
        if (restored > 0) dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
        return restored
    }

    fun exportApk(app: DebloatAppInfo): String? {
        val paths = if (app.state == DebloatState.REMOVED) {
            listOfNotNull(app.apkPath)
        } else {
            val shellPaths = if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
                apkPaths(app.packageName)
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

    private fun restorePackage(packageName: String, wasRemoved: Boolean): Boolean {
        if (wasRemoved) {
            runPackageCommand(arrayOf("pm", "unhide", "--user", USER, packageName))
            val installed = runPackageCommand(
                arrayOf("cmd", "package", "install-existing", "--user", USER, packageName)
            )
            if (!installed) {
                // If the app was only hidden via force-neutralize, unhide + enable is enough
                val enabled = runPackageCommand(arrayOf("pm", "enable", "--user", USER, packageName))
                runPackageCommand(arrayOf("pm", "unsuspend", "--user", USER, packageName))
                return enabled
            }
        }
        runPackageCommand(arrayOf("pm", "unhide", "--user", USER, packageName))
        runPackageCommand(arrayOf("pm", "unsuspend", "--user", USER, packageName))
        return runPackageCommand(arrayOf("pm", "enable", "--user", USER, packageName))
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

    private fun listPackagePaths(): Map<String, String> {
        val result = CommandExecutor.execute(arrayOf("pm", "list", "packages", "-f", "-u", "--user", USER))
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

    private fun apkPaths(packageName: String): List<String> {
        val result = CommandExecutor.execute(arrayOf("pm", "path", "--user", USER, packageName))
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
