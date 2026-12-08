package dev.anjelojcr.slimdroid.core

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Environment
import dev.anjelojcr.slimdroid.data.DebloatAppInfo
import dev.anjelojcr.slimdroid.data.DebloatRisk
import dev.anjelojcr.slimdroid.data.DebloatState
import dev.anjelojcr.slimdroid.shell.CommandExecutor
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

    fun disable(context: Context, app: DebloatAppInfo): Boolean {
        if (app.isProtected) return false
        val done = runPackageCommand(arrayOf("pm", "disable-user", "--user", USER, app.packageName))
        if (done) {
            DebloatStore(context).record(app.packageName, app.label, removed = false)
            dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
        }
        return done
    }

    fun remove(context: Context, app: DebloatAppInfo): Boolean {
        if (app.isProtected) return false
        var done = runPackageCommand(arrayOf("pm", "uninstall", "-k", "--user", USER, app.packageName))
        if (!done) {
            done = runPackageCommand(arrayOf("pm", "uninstall", "--user", USER, app.packageName))
        }
        if (done) {
            DebloatStore(context).record(app.packageName, app.label, removed = true)
            dev.anjelojcr.slimdroid.tools.ApkExtractorManager.invalidateCache()
        }
        return done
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
            val installed = runPackageCommand(
                arrayOf("cmd", "package", "install-existing", "--user", USER, packageName)
            )
            if (!installed) return false
        }
        return runPackageCommand(arrayOf("pm", "enable", "--user", USER, packageName))
    }

    private fun runPackageCommand(command: Array<String>): Boolean {
        val result = CommandExecutor.execute(command)
        return result.isSuccess && !result.output.contains("Failure", ignoreCase = true)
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
