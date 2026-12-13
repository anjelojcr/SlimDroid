package dev.anjelojcr.slimdroid.tools

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import dev.anjelojcr.slimdroid.service.BatteryAlertService
import dev.anjelojcr.slimdroid.service.DesignOverlayService
import dev.anjelojcr.slimdroid.service.ForegroundAppWatcherService
import dev.anjelojcr.slimdroid.service.FpsOverlayService
import dev.anjelojcr.slimdroid.service.LiveActivityService
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipFile
import kotlin.math.log10
import kotlin.math.sqrt

// =========================================================================
// 1. Zero-Background Guard (guarantees 0 unwanted background services)
// =========================================================================

data class BackgroundServiceStatus(
    val activeNames: List<String>
) {
    val activeCount: Int get() = activeNames.size
    val isZeroBackground: Boolean get() = activeNames.isEmpty()
}

object ZeroBackgroundGuard {
    fun inspectActiveServices(es: Boolean): BackgroundServiceStatus {
        val active = mutableListOf<String>()
        if (ForegroundAppWatcherService.isRunning) {
            active.add(if (es) "Monitor de reglas" else "Rules Watcher")
        }
        if (FpsOverlayService.isRunning) {
            active.add(if (es) "Medidor flotante HUD" else "Floating HUD Meter")
        }
        if (BatteryAlertService.isRunning) {
            active.add(if (es) "Alertas de batería" else "Battery Alerts")
        }
        if (LiveActivityService.isRunning) {
            active.add(if (es) "Actividad en vivo" else "Live Activity")
        }
        if (DesignOverlayService.isRunning) {
            active.add(if (es) "Rejilla de diseño" else "Design Grid Overlay")
        }
        return BackgroundServiceStatus(active)
    }

    fun stopAllBackgroundServices(context: Context): Int {
        val before = inspectActiveServices(false).activeCount
        runCatching { context.stopService(Intent(context, ForegroundAppWatcherService::class.java)) }
        runCatching { context.stopService(Intent(context, FpsOverlayService::class.java)) }
        runCatching { context.stopService(Intent(context, BatteryAlertService::class.java)) }
        runCatching { context.stopService(Intent(context, LiveActivityService::class.java)) }
        runCatching { DesignOverlayService.stop(context) }
        BootAutoStartPrefs.setAutoStartWatcher(context, false)
        BootAutoStartPrefs.setAutoStartOverlay(context, false)
        return before
    }
}

// =========================================================================
// 2. Favorites & Recent Tools Manager (0 background cost)
// =========================================================================

object FavoritesManager {
    private const val PREFS = "droidforge_favorites_v5"
    private const val KEY_FAVS = "pinned_routes"
    private const val KEY_RECENTS = "recent_routes"
    private const val MAX_FAVS = 8
    private const val MAX_RECENTS = 6

    fun getFavoriteNames(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_FAVS, "").orEmpty()
        return parseCsvList(raw)
    }

    fun toggleFavorite(context: Context, routeName: String): List<String> {
        val current = getFavoriteNames(context).toMutableList()
        if (current.contains(routeName)) {
            current.remove(routeName)
        } else {
            if (current.size >= MAX_FAVS) current.removeAt(current.lastIndex)
            current.add(0, routeName)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_FAVS, current.joinToString(",")).apply()
        return current
    }

    fun getRecentNames(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_RECENTS, "").orEmpty()
        return parseCsvList(raw)
    }

    fun recordRecent(context: Context, routeName: String) {
        val updated = updateRecentList(getRecentNames(context), routeName, MAX_RECENTS)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_RECENTS, updated.joinToString(",")).apply()
    }

    internal fun parseCsvList(raw: String): List<String> =
        raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    internal fun updateRecentList(existing: List<String>, added: String, limit: Int): List<String> {
        val out = existing.filterNot { it == added }.toMutableList()
        out.add(0, added)
        return out.take(limit)
    }
}

// =========================================================================
// 3. Foreground Biometric / Device PIN Lock (Zero Extra Dependencies)
// =========================================================================

enum class AppLockMode(val labelEs: String, val labelEn: String) {
    OFF("Desactivado", "Off"),
    SENSITIVE_ONLY("Solo herramientas sensibles", "Sensitive tools only"),
    FULL_APP("Toda la aplicación", "Entire app");

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

object SecurityLockManager {
    private const val PREFS = "droidforge_security_lock"
    private const val KEY_MODE = "lock_mode"

    val sensitiveRouteNames: Set<String> = setOf(
        "WIFI_PASSWORDS",
        "DEBLOATER",
        "SETTINGS_DB",
        "LOCAL_WEB_PANEL",
        "APP_FIREWALL",
        "SYSTEM_SNAPSHOT",
        "PRIVACY_AUDITOR"
    )

    fun getMode(context: Context): AppLockMode {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MODE, AppLockMode.OFF.name)
        return runCatching { AppLockMode.valueOf(saved ?: "") }.getOrDefault(AppLockMode.OFF)
    }

    fun setMode(context: Context, mode: AppLockMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MODE, mode.name).apply()
    }

    fun isDeviceSecure(context: Context): Boolean {
        val km = context.getSystemService(KeyguardManager::class.java) ?: return false
        return km.isDeviceSecure
    }

    fun requiresUnlockForRoute(mode: AppLockMode, routeName: String?, sessionUnlocked: Boolean): Boolean {
        if (sessionUnlocked) return false
        return when (mode) {
            AppLockMode.OFF -> false
            AppLockMode.FULL_APP -> true
            AppLockMode.SENSITIVE_ONLY -> routeName != null && sensitiveRouteNames.contains(routeName)
        }
    }

    /**
     * Triggers Android platform BiometricPrompt (API 29+ with device credential fallback)
     * or returns a Keyguard confirm intent for API 24-28. Zero external library overhead.
     */
    fun authenticatePlatform(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit,
        onLegacyIntent: (Intent) -> Unit
    ) {
        if (!isDeviceSecure(context)) {
            onFailure("No device PIN, pattern or biometric lock configured")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val prompt = BiometricPrompt.Builder(context)
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                    .build()
                prompt.authenticate(
                    CancellationSignal(),
                    ContextCompat.getMainExecutor(context),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            onFailure(errString?.toString().orEmpty())
                        }
                    }
                )
            }.onFailure {
                launchKeyguardIntent(context, title, subtitle, onLegacyIntent, onFailure)
            }
        } else {
            launchKeyguardIntent(context, title, subtitle, onLegacyIntent, onFailure)
        }
    }

    @Suppress("DEPRECATION")
    private fun launchKeyguardIntent(
        context: Context,
        title: String,
        subtitle: String,
        onLegacyIntent: (Intent) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val km = context.getSystemService(KeyguardManager::class.java)
        val intent = km?.createConfirmDeviceCredentialIntent(title, subtitle)
        if (intent != null) onLegacyIntent(intent)
        else onFailure("Device authentication unavailable")
    }
}

// =========================================================================
// 4. On-Demand Privacy Auditor (Camera / Mic / GPS / Clipboard via appops)
// =========================================================================

enum class PrivacySensorType(val opKey: String, val labelEs: String, val labelEn: String) {
    CAMERA("CAMERA", "Cámara", "Camera"),
    MICROPHONE("RECORD_AUDIO", "Micrófono", "Microphone"),
    LOCATION("FINE_LOCATION", "Ubicación GPS", "GPS Location"),
    CLIPBOARD("READ_CLIPBOARD", "Portapapeles", "Clipboard"),
    CONTACTS("READ_CONTACTS", "Contactos", "Contacts"),
    SMS("READ_SMS", "Mensajes SMS", "SMS Messages");

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

data class PrivacyAccessEntry(
    val packageName: String,
    val sensor: PrivacySensorType,
    val mode: String,
    val lastAccessAgo: String,
    val accessScoreMinutes: Long
)

object PrivacyAuditorManager {
    private val pkgHeaderRe = Regex("^\\s*Package\\s+([a-zA-Z0-9._]+):")
    private val opLineRe = Regex("^\\s*([A-Z_]+):\\s*(allow|ignore|deny|default|foreground)(.*)$")
    private val timeAgoRe = Regex("(?:time|Access:\\s*\\[[^]]+])[^+\\-]*([+-]?\\d+(?:d|h|m|s|ms)(?:\\d+(?:d|h|m|s|ms))*\\s*ago)")
    private val timePartRe = Regex("(\\d+)(d|h|m|s|ms)")

    private val trackedOps = mapOf(
        "CAMERA" to PrivacySensorType.CAMERA,
        "RECORD_AUDIO" to PrivacySensorType.MICROPHONE,
        "FINE_LOCATION" to PrivacySensorType.LOCATION,
        "COARSE_LOCATION" to PrivacySensorType.LOCATION,
        "READ_CLIPBOARD" to PrivacySensorType.CLIPBOARD,
        "READ_CONTACTS" to PrivacySensorType.CONTACTS,
        "READ_SMS" to PrivacySensorType.SMS
    )

    internal fun parseAgoToMinutes(ago: String): Long {
        var totalSec = 0L
        for (m in timePartRe.findAll(ago)) {
            val v = m.groupValues[1].toLongOrNull() ?: continue
            totalSec += when (m.groupValues[2]) {
                "d" -> v * 86400L
                "h" -> v * 3600L
                "m" -> v * 60L
                "s" -> v
                else -> 0L
            }
        }
        return (totalSec / 60L).coerceAtLeast(0L)
    }

    internal fun parseAppOpsDump(dump: String): List<PrivacyAccessEntry> {
        val out = mutableListOf<PrivacyAccessEntry>()
        var currentPkg: String? = null
        var pendingOp: PrivacySensorType? = null
        var pendingMode = "allow"

        for (raw in dump.lineSequence()) {
            val pkgMatch = pkgHeaderRe.find(raw)
            if (pkgMatch != null) {
                currentPkg = pkgMatch.groupValues[1]
                pendingOp = null
                continue
            }
            val pkg = currentPkg ?: continue
            val opMatch = opLineRe.find(raw)
            if (opMatch != null) {
                val opName = opMatch.groupValues[1]
                val sensor = trackedOps[opName]
                pendingOp = sensor
                pendingMode = opMatch.groupValues[2]
                if (sensor != null) {
                    val rest = opMatch.groupValues[3]
                    val ago = timeAgoRe.find(rest)?.groupValues?.get(1)
                    if (ago != null) {
                        out.add(
                            PrivacyAccessEntry(
                                packageName = pkg,
                                sensor = sensor,
                                mode = pendingMode,
                                lastAccessAgo = ago.trim(),
                                accessScoreMinutes = parseAgoToMinutes(ago)
                            )
                        )
                        pendingOp = null
                    }
                }
                continue
            }
            if (pendingOp != null && raw.contains("ago")) {
                val ago = timeAgoRe.find(raw)?.groupValues?.get(1)
                if (ago != null) {
                    out.add(
                        PrivacyAccessEntry(
                            packageName = pkg,
                            sensor = pendingOp,
                            mode = pendingMode,
                            lastAccessAgo = ago.trim(),
                            accessScoreMinutes = parseAgoToMinutes(ago)
                        )
                    )
                    pendingOp = null
                }
            }
        }

        // Deduplicate by (package, sensor) keeping the most recent access
        return out
            .groupBy { it.packageName to it.sensor }
            .values
            .map { group -> group.minBy { it.accessScoreMinutes } }
            .sortedBy { it.accessScoreMinutes }
    }

    fun scanRecentAccess(): List<PrivacyAccessEntry> {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return emptyList()
        val script = "dumpsys appops 2>/dev/null | grep -E '^\\s*Package |CAMERA:|RECORD_AUDIO:|FINE_LOCATION:|COARSE_LOCATION:|READ_CLIPBOARD:|READ_CONTACTS:|READ_SMS:|Access:.*ago|time=.*ago'"
        val res = CommandExecutor.execute(arrayOf("sh", "-c", script))
        return parseAppOpsDump(res.output)
    }

    fun revokeSensorAccess(packageName: String, sensor: PrivacySensorType): Boolean {
        return CommandExecutor.execute(arrayOf("appops", "set", packageName, sensor.opKey, "ignore")).isSuccess
    }
}

// =========================================================================
// 5. Pre-Install APK Security & Compatibility Scanner (On-Demand)
// =========================================================================

enum class ApkScanVerdict(val labelEs: String, val labelEn: String) {
    SAFE("Compatible y limpio", "Compatible & Clean"),
    CAUTION("Revisar alertas", "Review Warnings"),
    BLOCKED("Conflicto al instalar", "Install Conflict Detected");

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

data class ApkPreScanReport(
    val fileName: String,
    val fileSizeBytes: Long,
    val fileSha256: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val isSplitArchive: Boolean,
    val splitCount: Int,
    val detectedAbis: List<String>,
    val abiCompatible: Boolean,
    val installedVersionCode: Long?,
    val isDowngrade: Boolean,
    val certSha256: String?,
    val signatureConflict: Boolean,
    val dangerousPermissions: List<String>,
    val detectedTrackers: List<String>,
    val warningsEs: List<String>,
    val warningsEn: List<String>,
    val verdict: ApkScanVerdict
)

object ApkPreScanManager {
    private val dangerousPermNames = setOf(
        "android.permission.READ_SMS",
        "android.permission.SEND_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.READ_CONTACTS",
        "android.permission.CAMERA",
        "android.permission.RECORD_AUDIO",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.READ_CALL_LOG",
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.permission.BIND_DEVICE_ADMIN",
        "android.permission.QUERY_ALL_PACKAGES"
    )

    private val trackerMarkers = mapOf(
        "appsflyer" to "AppsFlyer",
        "adjust" to "Adjust",
        "facebook/ads" to "Meta Audience Network",
        "applovin" to "AppLovin",
        "unity3d/ads" to "Unity Ads",
        "ironsource" to "ironSource",
        "vungle" to "Vungle/Liftoff",
        "bytedance/sdk" to "Pangle (ByteDance)",
        "mbridge" to "Mintegral",
        "flurry" to "Flurry Analytics",
        "branch/referral" to "Branch.io",
        "crashlytics" to "Firebase Crashlytics",
        "gms/ads" to "Google AdMob"
    )

    internal fun evaluateCompatibility(
        detectedAbis: List<String>,
        deviceAbis: List<String>,
        apkVersionCode: Long,
        installedVersionCode: Long?,
        apkCertSha256: String?,
        installedCertSha256: String?,
        dangerousPerms: List<String>,
        trackers: List<String>
    ): Triple<ApkScanVerdict, List<String>, List<String>> {
        val warnEs = mutableListOf<String>()
        val warnEn = mutableListOf<String>()
        var blocked = false

        val abiOk = detectedAbis.isEmpty() || deviceAbis.isEmpty() || detectedAbis.any { it in deviceAbis }
        if (!abiOk) {
            blocked = true
            warnEs.add("ABI incompatible: el APK trae ${detectedAbis.joinToString()} pero tu CPU soporta ${deviceAbis.joinToString()}.")
            warnEn.add("Incompatible ABI: APK has ${detectedAbis.joinToString()} while CPU supports ${deviceAbis.joinToString()}.")
        }
        val sigConflict = installedCertSha256 != null && apkCertSha256 != null &&
            !installedCertSha256.equals(apkCertSha256, ignoreCase = true)
        if (sigConflict) {
            blocked = true
            warnEs.add("Conflicto de firma: certificado distinto a la versión instalada (debes desinstalar la anterior primero).")
            warnEn.add("Signature mismatch: certificate differs from installed version (uninstall existing app first).")
        }
        if (installedVersionCode != null && apkVersionCode > 0 && apkVersionCode < installedVersionCode) {
            blocked = true
            warnEs.add("Downgrade detectado: versión $apkVersionCode es menor que la instalada ($installedVersionCode). Usa bandera -d.")
            warnEn.add("Downgrade detected: version $apkVersionCode is older than installed ($installedVersionCode). Use -d flag.")
        }
        if (dangerousPerms.size >= 4) {
            warnEs.add("Solicita ${dangerousPerms.size} permisos sensibles (revisa la lista antes de instalar).")
            warnEn.add("Requests ${dangerousPerms.size} sensitive permissions (review before installing).")
        }
        if (trackers.isNotEmpty()) {
            warnEs.add("Contiene ${trackers.size} SDK(s) de anuncios/analítica: ${trackers.joinToString()}.")
            warnEn.add("Contains ${trackers.size} ad/analytics SDK(s): ${trackers.joinToString()}.")
        }

        val verdict = when {
            blocked -> ApkScanVerdict.BLOCKED
            warnEs.isNotEmpty() -> ApkScanVerdict.CAUTION
            else -> ApkScanVerdict.SAFE
        }
        return Triple(verdict, warnEs, warnEn)
    }

    internal fun detectTrackersAndAbisFromEntries(entryNames: Collection<String>): Pair<List<String>, List<String>> {
        val abis = mutableSetOf<String>()
        val trackers = mutableSetOf<String>()
        for (name in entryNames) {
            if (name.startsWith("lib/") && name.endsWith(".so")) {
                val parts = name.split("/")
                if (parts.size >= 3) abis.add(parts[1])
            }
            val low = name.lowercase(Locale.ROOT)
            for ((marker, label) in trackerMarkers) {
                if (low.contains(marker)) trackers.add(label)
            }
        }
        return abis.sorted() to trackers.sorted()
    }

    @Suppress("DEPRECATION")
    fun scanUri(context: Context, uri: Uri, displayName: String): ApkPreScanReport? {
        val tempDir = File(context.cacheDir, "prescan_${System.currentTimeMillis()}").apply { mkdirs() }
        val inputFile = File(tempDir, "target.bin")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(inputFile).use { output -> input.copyTo(output) }
            } ?: return null

            val fileSize = inputFile.length()
            val fileSha = sha256File(inputFile)

            var baseApk = inputFile
            var isSplit = false
            var splitCount = 1
            val allEntryNames = mutableListOf<String>()

            ZipFile(inputFile).use { zip ->
                val entries = zip.entries().toList()
                val nestedApks = entries.filter { !it.isDirectory && it.name.endsWith(".apk", true) }
                if (nestedApks.isNotEmpty()) {
                    isSplit = true
                    splitCount = nestedApks.size
                    val baseEntry = nestedApks.firstOrNull { it.name.contains("base", true) } ?: nestedApks.first()
                    baseApk = File(tempDir, "base.apk")
                    zip.getInputStream(baseEntry).use { ins ->
                        FileOutputStream(baseApk).use { out -> ins.copyTo(out) }
                    }
                    nestedApks.forEach { split ->
                        val f = File(tempDir, split.name.substringAfterLast('/'))
                        if (f != baseApk) {
                            zip.getInputStream(split).use { ins -> FileOutputStream(f).use { out -> ins.copyTo(out) } }
                        }
                        runCatching {
                            ZipFile(f).use { sz -> sz.entries().asSequence().forEach { allEntryNames.add(it.name) } }
                        }
                    }
                } else {
                    entries.forEach { allEntryNames.add(it.name) }
                }
            }

            val (abis, trackers) = detectTrackersAndAbisFromEntries(allEntryNames)
            val pm = context.packageManager
            val flags = PackageManager.GET_PERMISSIONS or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES
                else PackageManager.GET_SIGNATURES
            val archiveInfo = pm.getPackageArchiveInfo(baseApk.absolutePath, flags)
            val pkgName = archiveInfo?.packageName ?: "unknown"
            val verName = archiveInfo?.versionName ?: "?"
            val verCode = if (archiveInfo != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) archiveInfo.longVersionCode
                else archiveInfo.versionCode.toLong()
            } else 0L

            val apkCert = extractSigningSha256(archiveInfo)
            val dangerous = archiveInfo?.requestedPermissions
                ?.filter { it in dangerousPermNames }
                ?.map { it.substringAfterLast('.') }
                ?.distinct()
                ?.sorted()
                .orEmpty()

            val installedInfo = if (pkgName != "unknown") {
                runCatching { pm.getPackageInfo(pkgName, flags) }.getOrNull()
            } else null
            val installedVer = installedInfo?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else it.versionCode.toLong()
            }
            val installedCert = extractSigningSha256(installedInfo)

            val deviceAbis = Build.SUPPORTED_ABIS?.toList().orEmpty()
            val (verdict, wEs, wEn) = evaluateCompatibility(
                detectedAbis = abis,
                deviceAbis = deviceAbis,
                apkVersionCode = verCode,
                installedVersionCode = installedVer,
                apkCertSha256 = apkCert,
                installedCertSha256 = installedCert,
                dangerousPerms = dangerous,
                trackers = trackers
            )

            ApkPreScanReport(
                fileName = displayName,
                fileSizeBytes = fileSize,
                fileSha256 = fileSha,
                packageName = pkgName,
                versionName = verName,
                versionCode = verCode,
                isSplitArchive = isSplit,
                splitCount = splitCount,
                detectedAbis = abis,
                abiCompatible = abis.isEmpty() || deviceAbis.isEmpty() || abis.any { it in deviceAbis },
                installedVersionCode = installedVer,
                isDowngrade = installedVer != null && verCode > 0 && verCode < installedVer,
                certSha256 = apkCert,
                signatureConflict = installedCert != null && apkCert != null && !installedCert.equals(apkCert, true),
                dangerousPermissions = dangerous,
                detectedTrackers = trackers,
                warningsEs = wEs,
                warningsEn = wEn,
                verdict = verdict
            )
        } catch (_: Throwable) {
            null
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSigningSha256(info: android.content.pm.PackageInfo?): String? {
        if (info == null) return null
        val sig = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()
                ?: info.signingInfo?.signingCertificateHistory?.firstOrNull()
        } else {
            info.signatures?.firstOrNull()
        } ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun sha256File(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16384)
        file.inputStream().use { ins ->
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}

// =========================================================================
// 6. On-Demand Hardware Benchmark (Storage MB/s + Haptics + Mic dB)
// =========================================================================

data class StorageBenchResult(
    val sizeMb: Int,
    val writeMbPerSec: Float,
    val readMbPerSec: Float,
    val tierLabel: String
)

object HardwareBenchmarkManager {
    fun runStorageBenchmark(context: Context, sizeMb: Int = 32): StorageBenchResult {
        val target = File(context.cacheDir, "df_storage_bench.tmp")
        val chunk = ByteArray(1024 * 1024) { idx -> ((idx * 31) and 0xFF).toByte() }
        return try {
            val t0 = System.nanoTime()
            FileOutputStream(target).use { out ->
                repeat(sizeMb) { out.write(chunk) }
                out.fd.sync()
            }
            val writeSec = ((System.nanoTime() - t0) / 1_000_000_000.0).coerceAtLeast(0.001)

            val t1 = System.nanoTime()
            target.inputStream().use { ins ->
                val rbuf = ByteArray(1024 * 1024)
                while (ins.read(rbuf) > 0) {
                    // sequential read
                }
            }
            val readSec = ((System.nanoTime() - t1) / 1_000_000_000.0).coerceAtLeast(0.001)

            val writeMbps = (sizeMb / writeSec).toFloat()
            val readMbps = (sizeMb / readSec).toFloat()
            val tier = classifyStorageTier(writeMbps, readMbps)
            StorageBenchResult(sizeMb, writeMbps, readMbps, tier)
        } finally {
            target.delete()
        }
    }

    internal fun classifyStorageTier(writeMbps: Float, readMbps: Float): String = when {
        writeMbps >= 500f || readMbps >= 1400f -> "UFS 3.1 / 4.0 (Flagship)"
        writeMbps >= 200f || readMbps >= 650f -> "UFS 2.2 / 3.0 (Fast)"
        writeMbps >= 80f -> "UFS 2.1 / High eMMC"
        else -> "eMMC 5.1 / Throttled"
    }

    fun triggerHapticPattern(context: Context, patternIndex: Int): Boolean = runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return false
        if (!vibrator.hasVibrator()) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = when (patternIndex) {
                0 -> VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE)
                1 -> VibrationEffect.createWaveform(longArrayOf(0, 60, 70, 60, 70, 120), -1)
                else -> VibrationEffect.createOneShot(320L, 255)
            }
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(if (patternIndex == 0) 40L else 220L)
        }
        true
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun sampleMicrophoneDbOnce(context: Context): Float? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            .coerceAtLeast(2048)
        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
        }.getOrNull() ?: return null
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return null
        }
        return try {
            val samples = ShortArray(minBuf / 2)
            recorder.startRecording()
            val read = recorder.read(samples, 0, samples.size)
            recorder.stop()
            if (read <= 0) return null
            var sumSq = 0.0
            for (i in 0 until read) {
                val v = samples[i].toDouble()
                sumSq += v * v
            }
            val rms = sqrt(sumSq / read).coerceAtLeast(1.0)
            (20.0 * log10(rms / 32767.0) + 96.0).toFloat().coerceIn(0f, 110f)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { recorder.release() }
        }
    }
}

// =========================================================================
// 7. Zero-Background Battery & Temperature History (App-Open + batterystats)
// =========================================================================

data class BatteryHistoryPoint(
    val timestampMs: Long,
    val levelPct: Int,
    val tempCelsius: Float,
    val voltageMv: Int,
    val label: String
)

object BatteryHistoryManager {
    private const val PREFS = "droidforge_bat_history_v5"
    private const val KEY_JSON = "samples_json"
    private const val MAX_SAMPLES = 180

    private val historyLineRe = Regex("\\s*([+0-9a-z]+)\\s+\\([^)]+\\)\\s+(\\d{1,3})\\s+.*?(?:temp=(\\d+))?.*?(?:volt=(\\d+))?")
    private val tempRe = Regex("temp=(\\d+)")
    private val voltRe = Regex("volt=(\\d+)")

    /**
     * Appends one lightweight sample ONLY when the user opens DroidForge or Battery History.
     * ZERO background service or scheduled alarm.
     */
    fun recordForegroundSample(context: Context) {
        val snap = BatteryHealthManager.readFastLocal(context)
        val existing = loadLocalSamples(context).toMutableList()
        val now = System.currentTimeMillis()
        val last = existing.lastOrNull()
        // Throttle to at most 1 sample every 5 minutes unless battery % or temp changed meaningfully
        if (last != null && (now - last.timestampMs) < 300_000L && last.levelPct == snap.levelPct) return

        existing.add(
            BatteryHistoryPoint(
                timestampMs = now,
                levelPct = snap.levelPct,
                tempCelsius = snap.tempCelsius,
                voltageMv = snap.voltageMv,
                label = "Local"
            )
        )
        val trimmed = existing.takeLast(MAX_SAMPLES)
        val arr = JSONArray()
        trimmed.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("t", p.timestampMs)
                    put("l", p.levelPct)
                    put("c", p.tempCelsius.toDouble())
                    put("v", p.voltageMv)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_JSON, arr.toString()).apply()
    }

    fun loadLocalSamples(context: Context): List<BatteryHistoryPoint> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        BatteryHistoryPoint(
                            timestampMs = o.optLong("t", 0L),
                            levelPct = o.optInt("l", 0).coerceIn(0, 100),
                            tempCelsius = o.optDouble("c", 0.0).toFloat(),
                            voltageMv = o.optInt("v", 0),
                            label = "Local"
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun clearLocalSamples(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_JSON).apply()
    }

    /**
     * Parses Android's built-in `dumpsys batterystats --history` on demand so the user gets
     * real multi-hour battery & temperature history with ZERO background daemon of our own.
     */
    internal fun parseSystemBatteryHistory(raw: String): List<BatteryHistoryPoint> {
        val out = mutableListOf<BatteryHistoryPoint>()
        var lastTemp = 30f
        var lastVolt = 3900
        var idx = 0L
        for (line in raw.lineSequence()) {
            val m = historyLineRe.find(line) ?: continue
            val timeTag = m.groupValues[1]
            val pct = m.groupValues[2].toIntOrNull()?.coerceIn(0, 100) ?: continue
            val tTenths = tempRe.find(line)?.groupValues?.get(1)?.toIntOrNull()
            if (tTenths != null && tTenths in 50..850) lastTemp = tTenths / 10f
            val v = voltRe.find(line)?.groupValues?.get(1)?.toIntOrNull()
            if (v != null && v in 2500..5200) lastVolt = v
            out.add(
                BatteryHistoryPoint(
                    timestampMs = idx++,
                    levelPct = pct,
                    tempCelsius = lastTemp,
                    voltageMv = lastVolt,
                    label = timeTag
                )
            )
        }
        return out.takeLast(80)
    }

    fun loadSystemHistoryOnDemand(): List<BatteryHistoryPoint> {
        if (!CommandExecutor.hasPrivilegedAccess(probeRoot = false)) return emptyList()
        val res = CommandExecutor.execute(
            arrayOf("sh", "-c", "dumpsys batterystats --history 2>/dev/null | grep -E 'volt=|temp=|status=' | tail -n 120")
        )
        return parseSystemBatteryHistory(res.output)
    }
}
