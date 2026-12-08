package dev.anjelojcr.slimdroid.tools

import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.net.Uri
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.Display
import dev.anjelojcr.slimdroid.core.PackageArchiveHelper
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.shell.RootEngine
import dev.anjelojcr.slimdroid.shell.ShizukuEngine
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.io.FileOutputStream

enum class SettingsTable(val cliName: String, val labelEn: String, val labelEs: String) {
    SYSTEM("system", "System", "Sistema"),
    SECURE("secure", "Secure", "Seguro (Secure)"),
    GLOBAL("global", "Global", "Global");

    fun displayLabel(es: Boolean): String = if (es) labelEs else labelEn
}

data class SettingRow(val key: String, val value: String)

object SettingsDatabaseManager {
    fun parseSettingsList(output: String): List<SettingRow> {
        return output.lineSequence()
            .mapNotNull { line ->
                val eq = line.indexOf('=')
                if (eq <= 0) return@mapNotNull null
                val k = line.substring(0, eq).trim()
                val v = line.substring(eq + 1)
                if (k.isEmpty()) null else SettingRow(k, v)
            }
            .sortedBy { it.key }
            .toList()
    }

    fun list(table: SettingsTable): List<SettingRow> {
        val res = CommandExecutor.execute(arrayOf("settings", "list", table.cliName))
        if (!res.isSuccess) return emptyList()
        return parseSettingsList(res.output)
    }

    fun put(table: SettingsTable, key: String, value: String): Boolean {
        if (key.isBlank()) return false
        return CommandExecutor.execute(arrayOf("settings", "put", table.cliName, key.trim(), value)).isSuccess
    }

    fun delete(table: SettingsTable, key: String): Boolean {
        if (key.isBlank()) return false
        return CommandExecutor.execute(arrayOf("settings", "delete", table.cliName, key.trim())).isSuccess
    }
}

enum class RotationLock(val value: Int, val labelEn: String, val labelEs: String) {
    PORTRAIT(0, "Portrait (0°)", "Vertical (0°)"),
    LANDSCAPE(1, "Landscape (90°)", "Horizontal (90°)"),
    REVERSE_PORTRAIT(2, "Reverse Portrait (180°)", "Vertical invertido (180°)"),
    REVERSE_LANDSCAPE(3, "Reverse Landscape (270°)", "Horizontal invertido (270°)");

    fun displayLabel(es: Boolean): String = if (es) labelEs else labelEn
}

object RotationManager {
    fun isAutoRotate(context: Context): Boolean =
        SystemSettingsManager.readSystemInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1

    fun currentUserRotation(context: Context): Int =
        SystemSettingsManager.readSystemInt(context.contentResolver, Settings.System.USER_ROTATION, 0)

    fun lockRotation(context: Context, lock: RotationLock): Boolean {
        val a = SystemSettingsManager.writeSystemInt(context, Settings.System.ACCELEROMETER_ROTATION, 0)
        val b = SystemSettingsManager.writeSystemInt(context, Settings.System.USER_ROTATION, lock.value)
        val c = CommandExecutor.execute(arrayOf("wm", "user-rotation", "lock", lock.value.toString())).isSuccess
        return a || b || c
    }

    fun resetRotation(context: Context): Boolean {
        val a = CommandExecutor.execute(arrayOf("wm", "user-rotation", "free")).isSuccess
        val b = SystemSettingsManager.writeSystemInt(context, Settings.System.USER_ROTATION, 0)
        val c = SystemSettingsManager.writeSystemInt(context, Settings.System.ACCELEROMETER_ROTATION, 1)
        return a || b || c
    }
}

data class LiveActivitySnap(
    val packageName: String,
    val className: String,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val componentString: String get() = "$packageName/$className"
}

object LiveActivityManager {
    private val componentRegex = Regex("([a-zA-Z0-9._]+)/([a-zA-Z0-9._$]+)")
    val recentFeed = MutableStateFlow<List<LiveActivitySnap>>(emptyList())

    fun parseResumedActivity(output: String): Pair<String, String>? {
        val preferred = output.lineSequence()
            .firstOrNull { it.contains("topResumedActivity", ignoreCase = true) }
            ?: output.lineSequence().firstOrNull { it.contains("mResumedActivity", ignoreCase = true) }
            ?: output
        val match = componentRegex.find(preferred) ?: return null
        val pkg = match.groupValues[1]
        var cls = match.groupValues[2]
        if (cls.startsWith(".")) cls = pkg + cls
        return pkg to cls
    }

    fun queryCurrentActivity(): LiveActivitySnap? {
        val res = CommandExecutor.execute(
            arrayOf("sh", "-c", "dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity'")
        )
        if (!res.isSuccess) return null
        val (pkg, cls) = parseResumedActivity(res.output) ?: return null
        val snap = LiveActivitySnap(pkg, cls)
        val current = recentFeed.value
        if (current.firstOrNull()?.componentString != snap.componentString) {
            recentFeed.value = (listOf(snap) + current).take(30)
        }
        return snap
    }
}

object SaveToDeviceManager {
    private const val PREFS = "save_to_device"
    private const val KEY_TREE_URI = "default_tree_uri"
    private const val KEY_HISTORY = "saved_history"

    fun getDefaultFolderUri(context: Context): Uri? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TREE_URI, null)
        return raw?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
    }

    fun setDefaultFolderUri(context: Context, uri: Uri?) {
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TREE_URI, uri?.toString())
            .apply()
    }

    fun folderDisplayName(uri: Uri?): String {
        if (uri == null) return "Downloads/${PackageArchiveHelper.EXPORT_DIR}/Saved"
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        return docId?.substringAfter(':', docId) ?: uri.lastPathSegment ?: uri.toString()
    }

    fun getHistory(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_HISTORY, "").orEmpty()
        return raw.lines().filter { it.isNotBlank() }
    }

    fun clearHistory(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_HISTORY).apply()
    }

    private fun recordHistory(context: Context, entry: String) {
        val next = (listOf(entry) + getHistory(context)).take(30)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_HISTORY, next.joinToString("\n")).apply()
    }

    fun saveShared(context: Context, uris: List<Uri>, plainText: String?): Int {
        var saved = 0
        val treeUri = getDefaultFolderUri(context)

        uris.forEachIndexed { idx, srcUri ->
            val meta = queryDisplayName(context, srcUri) ?: "shared_file_${System.currentTimeMillis()}_$idx"
            val mime = context.contentResolver.getType(srcUri) ?: "application/octet-stream"
            val ok = writeBytes(context, treeUri, meta, mime) { out ->
                context.contentResolver.openInputStream(srcUri)?.use { input -> input.copyTo(out) }
            }
            if (ok) {
                saved++
                recordHistory(context, meta)
            }
        }

        if (uris.isEmpty() && !plainText.isNullOrBlank()) {
            val name = "Shared_text_${System.currentTimeMillis()}.txt"
            val ok = writeBytes(context, treeUri, name, "text/plain") { out ->
                out.write(plainText.toByteArray(Charsets.UTF_8))
            }
            if (ok) {
                saved++
                recordHistory(context, name)
            }
        }
        return saved
    }

    private fun writeBytes(
        context: Context,
        treeUri: Uri?,
        fileName: String,
        mimeType: String,
        writer: (java.io.OutputStream) -> Unit
    ): Boolean {
        if (treeUri != null) {
            val safOk = runCatching {
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                val parentDoc = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val created = DocumentsContract.createDocument(context.contentResolver, parentDoc, mimeType, fileName)
                    ?: return@runCatching false
                context.contentResolver.openOutputStream(created)?.use { out -> writer(out) } ?: return@runCatching false
                true
            }.getOrDefault(false)
            if (safOk) return true
        }

        return runCatching {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "${PackageArchiveHelper.EXPORT_DIR}/Saved"
            )
            if (!dir.exists()) dir.mkdirs()
            val safe = fileName.replace(Regex("[^a-zA-Z0-9._ -]"), "_")
            val target = File(dir, safe)
            FileOutputStream(target).use { out -> writer(out) }
            true
        }.getOrDefault(false)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }
}

data class DeviceCheckReport(
    val model: String,
    val manufacturer: String,
    val deviceCode: String,
    val socHardware: String,
    val abis: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val kernelVersion: String,
    val selinux: String,
    val verifiedBoot: String,
    val trebleEnabled: Boolean,
    val abSeamless: Boolean,
    val rootGranted: Boolean,
    val shizukuGranted: Boolean,
    val resolutionPx: String,
    val densityDpi: Int,
    val refreshRateHz: Int,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val storageUsedGb: Float,
    val storageTotalGb: Float,
    val hasNfc: Boolean,
    val hasBluetooth: Boolean,
    val hasFingerprint: Boolean,
    val sensorNames: List<String>
)

object DeviceCheckManager {
    fun collect(context: Context): DeviceCheckReport {
        val dm = context.resources.displayMetrics
        val displayMgr = context.getSystemService(DisplayManager::class.java)
        val display = displayMgr?.getDisplay(Display.DEFAULT_DISPLAY)
        val hz = (display?.refreshRate ?: 60f).toInt()

        val am = context.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val totalRam = mi.totalMem / (1024 * 1024)
        val availRam = mi.availMem / (1024 * 1024)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalStorage = (stat.totalBytes / (1024f * 1024f * 1024f))
        val freeStorage = (stat.availableBytes / (1024f * 1024f * 1024f))

        val kernel = runCatching { System.getProperty("os.version").orEmpty() }.getOrDefault("")
        val selinux = CommandExecutor.execute(arrayOf("getenforce")).output.trim().ifBlank { "Restricted" }
        val vboot = SystemSettingsManager.getProp("ro.boot.verifiedbootstate").ifBlank { "unknown" }
        val treble = SystemSettingsManager.getProp("ro.treble.enabled").equals("true", ignoreCase = true)
        val ab = SystemSettingsManager.getProp("ro.build.ab_update").equals("true", ignoreCase = true)
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.ifBlank { Build.HARDWARE }
        } else {
            Build.HARDWARE
        }

        val pm = context.packageManager
        val hasNfc = NfcAdapter.getDefaultAdapter(context) != null
        val hasBt = context.getSystemService(BluetoothManager::class.java)?.adapter != null
        val hasFp = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        val sm = context.getSystemService(SensorManager::class.java)
        val sensors = sm?.getSensorList(Sensor.TYPE_ALL)?.map { it.name }?.distinct().orEmpty()

        return DeviceCheckReport(
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER,
            deviceCode = Build.DEVICE,
            socHardware = soc,
            abis = Build.SUPPORTED_ABIS.joinToString(", "),
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            kernelVersion = kernel,
            selinux = selinux,
            verifiedBoot = vboot,
            trebleEnabled = treble,
            abSeamless = ab,
            rootGranted = RootEngine.cachedStatus(),
            shizukuGranted = ShizukuEngine.isPermissionGranted(),
            resolutionPx = "${dm.widthPixels} × ${dm.heightPixels}",
            densityDpi = dm.densityDpi,
            refreshRateHz = hz,
            ramUsedMb = (totalRam - availRam).coerceAtLeast(0L),
            ramTotalMb = totalRam,
            storageUsedGb = (totalStorage - freeStorage).coerceAtLeast(0f),
            storageTotalGb = totalStorage,
            hasNfc = hasNfc,
            hasBluetooth = hasBt,
            hasFingerprint = hasFp,
            sensorNames = sensors
        )
    }

    @Suppress("DEPRECATION")
    fun testVibration(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                context.getSystemService(Vibrator::class.java)
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(220L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator.vibrate(220L)
            }
        }
    }
}
