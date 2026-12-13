package dev.anjelojcr.slimdroid.tools

import android.content.Context
import android.os.Build
import android.os.Environment
import android.view.InputDevice
import android.view.MotionEvent
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DoctorCategory(val labelEs: String, val labelEn: String) {
    APP_APK("Apps y APK", "Apps & APK"),
    TOUCH_UI("Táctil y Pantalla", "Touch & Display"),
    HARDWARE_KERNEL("Hardware y Kernel", "Hardware & Kernel"),
    MEMORY_POWER("RAM y Energía", "RAM & Power");

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

enum class DoctorSeverity(val labelEs: String, val labelEn: String) {
    CRITICAL("Crítico", "Critical"),
    HIGH("Alto", "High"),
    MEDIUM("Medio", "Medium"),
    INFO("Info", "Info");

    fun label(es: Boolean): String = if (es) labelEs else labelEn
}

enum class DoctorQuickAction {
    NONE,
    OPEN_APP_SETTINGS,
    FORCE_STOP_APP,
    RUN_QUICK_CLEAN,
    OPEN_TOUCH_TEST
}

data class DiagnosticIncident(
    val id: String,
    val category: DoctorCategory,
    val severity: DoctorSeverity,
    val titleEs: String,
    val titleEn: String,
    val explanationEs: String,
    val explanationEn: String,
    val solutionEs: String,
    val solutionEn: String,
    val culpritPackage: String? = null,
    val timestampText: String = "",
    val rawEvidence: String = "",
    val quickAction: DoctorQuickAction = DoctorQuickAction.NONE
) {
    fun title(es: Boolean): String = if (es) titleEs else titleEn
    fun explanation(es: Boolean): String = if (es) explanationEs else explanationEn
    fun solution(es: Boolean): String = if (es) solutionEs else solutionEn
}

data class TouchControllerInfo(
    val name: String,
    val vendorId: Int,
    val productId: Int,
    val maxX: Int,
    val maxY: Int,
    val isExternal: Boolean
)

data class SystemDoctorReport(
    val scannedAtMs: Long,
    val hasPrivilegedLogs: Boolean,
    val touchControllers: List<TouchControllerInfo>,
    val activeOverlayPackages: List<String>,
    val incidents: List<DiagnosticIncident>
) {
    val criticalCount: Int get() = incidents.count { it.severity == DoctorSeverity.CRITICAL }
    val highCount: Int get() = incidents.count { it.severity == DoctorSeverity.HIGH }
}

/**
 * Forensic Android System Doctor:
 * Reads crash logs, Dropbox history, PackageInstaller errors, InputDispatcher touch issues,
 * active overlay windows, kernel hardware errors, and live InputDevice touch controllers,
 * translating cryptic traces into plain-language causes & actionable fixes.
 */
object SystemDoctorManager {
    private val pkgRegex = Regex("\\b([a-z][a-z0-9_]*(\\.[a-z0-9_]+){2,})\\b")
    private val timePrefixRegex = Regex("^(\\d{2}-\\d{2}\\s+\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?)")
    private val dropboxLineRegex = Regex("^(\\d{4}-\\d{2}-\\d{2}\\s+\\d{2}:\\d{2}:\\d{2}):\\s+([a-zA-Z0-9_]+)\\s+\\(([^)]+)\\)")

    private val ignoredPkgPrefixes = setOf("android.os", "android.app", "android.view", "android.content", "android.widget", "java.lang", "javax.", "kotlin.", "dalvik.")

    internal fun extractPackage(text: String): String? {
        for (m in pkgRegex.findAll(text)) {
            val cand = m.groupValues[1]
            if (ignoredPkgPrefixes.none { cand.startsWith(it) }) return cand
        }
        return null
    }

    fun inspectTouchControllers(): List<TouchControllerInfo> {
        val out = mutableListOf<TouchControllerInfo>()
        runCatching {
            for (id in InputDevice.getDeviceIds()) {
                val dev = InputDevice.getDevice(id) ?: continue
                val isTouch = (dev.sources and InputDevice.SOURCE_TOUCHSCREEN) == InputDevice.SOURCE_TOUCHSCREEN
                if (!isTouch) continue
                val xr = dev.getMotionRange(MotionEvent.AXIS_X, InputDevice.SOURCE_TOUCHSCREEN)
                val yr = dev.getMotionRange(MotionEvent.AXIS_Y, InputDevice.SOURCE_TOUCHSCREEN)
                out.add(
                    TouchControllerInfo(
                        name = dev.name.orEmpty().ifBlank { "Touchscreen #$id" },
                        vendorId = dev.vendorId,
                        productId = dev.productId,
                        maxX = xr?.max?.toInt() ?: 0,
                        maxY = yr?.max?.toInt() ?: 0,
                        isExternal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) dev.isExternal else false
                    )
                )
            }
        }
        return out
    }

    internal fun diagnoseLine(rawLine: String, sourceTag: String): DiagnosticIncident? {
        val line = rawLine.trim()
        if (line.length < 10) return null
        val low = line.lowercase(Locale.ROOT)
        val ts = timePrefixRegex.find(line)?.groupValues?.get(1).orEmpty()
        val pkg = extractPackage(line)
        val pkgLabel = pkg ?: "sistema / app"

        return when {
            // ── APK Installation & Launch Failures ──
            low.contains("install_failed_no_matching_abis") || low.contains("unsatisfiedlinkerror") -> {
                val primaryAbi = Build.SUPPORTED_ABIS?.firstOrNull() ?: "arm64-v8a"
                DiagnosticIncident(
                    id = "abi_${pkg}_${line.hashCode()}",
                    category = DoctorCategory.APP_APK,
                    severity = DoctorSeverity.HIGH,
                    titleEs = "APK incompatible con la arquitectura del procesador",
                    titleEn = "APK Incompatible with CPU Architecture (ABI)",
                    explanationEs = "La app ($pkgLabel) falló al instalarse o abrirse porque no incluye librerías nativas (.so) compatibles con tu procesador ($primaryAbi).",
                    explanationEn = "App ($pkgLabel) failed to install or open because it lacks native libraries (.so) for your CPU ($primaryAbi).",
                    solutionEs = "Descarga la variante arm64-v8a (o universal) del APK. Si es un Split APK (.apks/.xapk), instálalo completo desde Instalador de APK.",
                    solutionEn = "Download the arm64-v8a (or universal) APK variant. If it is a Split APK (.apks/.xapk), install all splits via APK Installer.",
                    culpritPackage = pkg,
                    timestampText = ts,
                    rawEvidence = line,
                    quickAction = if (pkg != null) DoctorQuickAction.OPEN_APP_SETTINGS else DoctorQuickAction.NONE
                )
            }

            low.contains("install_failed_update_incompatible") || low.contains("install_parse_failed_inconsistent_certificates") -> DiagnosticIncident(
                id = "sig_${pkg}_${line.hashCode()}",
                category = DoctorCategory.APP_APK,
                severity = DoctorSeverity.HIGH,
                titleEs = "Conflicto de firma al instalar APK",
                titleEn = "APK Signature Mismatch",
                explanationEs = "El APK ($pkgLabel) está firmado con un certificado distinto al de la versión ya instalada en el teléfono.",
                explanationEn = "The APK ($pkgLabel) is signed with a different certificate than the already installed version.",
                solutionEs = "Desinstala primero la versión anterior (respalda tus datos si es necesario) y vuelve a instalar el APK.",
                solutionEn = "Uninstall the existing version first (back up data if needed), then install the new APK.",
                culpritPackage = pkg,
                timestampText = ts,
                rawEvidence = line,
                quickAction = if (pkg != null) DoctorQuickAction.OPEN_APP_SETTINGS else DoctorQuickAction.NONE
            )

            low.contains("install_failed_version_downgrade") -> DiagnosticIncident(
                id = "down_${pkg}_${line.hashCode()}",
                category = DoctorCategory.APP_APK,
                severity = DoctorSeverity.MEDIUM,
                titleEs = "APK bloqueado por ser versión anterior (Downgrade)",
                titleEn = "APK Blocked: Older Version (Downgrade)",
                explanationEs = "Intentaste instalar una versión más antigua sobre una ya instalada ($pkgLabel).",
                explanationEn = "Attempted to install an older version over a newer installed app ($pkgLabel).",
                solutionEs = "Usa la opción '-d (Permitir downgrade)' en el Instalador de APK de DroidForge o desinstala la versión actual primero.",
                solutionEn = "Enable '-d (Allow downgrade)' in DroidForge's APK Installer or uninstall the newer app first.",
                culpritPackage = pkg,
                timestampText = ts,
                rawEvidence = line
            )

            low.contains("install_failed_older_sdk") || low.contains("install_failed_deprecated_sdk_version") -> {
                val rel = Build.VERSION.RELEASE ?: "?"
                DiagnosticIncident(
                    id = "sdk_${pkg}_${line.hashCode()}",
                    category = DoctorCategory.APP_APK,
                    severity = DoctorSeverity.MEDIUM,
                    titleEs = "APK bloqueado por versión de Android (SDK)",
                    titleEn = "APK Blocked by Android SDK Version",
                    explanationEs = "Tu Android $rel rechazó el APK ($pkgLabel) porque requiere una versión distinta o demasiado antigua de targetSdk.",
                    explanationEn = "Android $rel rejected the APK ($pkgLabel) due to minSdk or legacy targetSdk restriction.",
                    solutionEs = "Si es una app antigua en Android 14+, instálala desde el Instalador de APK de DroidForge con la bandera '--bypass-low-target-sdk-block'.",
                    solutionEn = "For legacy apps on Android 14+, install via DroidForge APK Installer with '--bypass-low-target-sdk-block'.",
                    culpritPackage = pkg,
                    timestampText = ts,
                    rawEvidence = line
                )
            }

            low.contains("install_failed_insufficient_storage") || low.contains("enospc") -> DiagnosticIncident(
                id = "nospc_${line.hashCode()}",
                category = DoctorCategory.MEMORY_POWER,
                severity = DoctorSeverity.CRITICAL,
                titleEs = "Fallo por almacenamiento lleno",
                titleEn = "Failure Due to Full Storage",
                explanationEs = "Una app o instalación falló porque el teléfono no tiene espacio libre suficiente para descomprimir o escribir datos.",
                explanationEn = "An app or APK installation failed because internal storage is out of free space.",
                solutionEs = "Ejecuta Limpieza Rápida para vaciar cachés y revisa archivos >20 MB en Analizador de Almacenamiento.",
                solutionEn = "Run Quick Clean to clear app caches and inspect >20 MB files in Storage Analyzer.",
                culpritPackage = pkg,
                timestampText = ts,
                rawEvidence = line,
                quickAction = DoctorQuickAction.RUN_QUICK_CLEAN
            )

            low.contains("outofmemoryerror") || low.contains("lowmemorykiller") || low.contains("oom-killer") -> DiagnosticIncident(
                id = "oom_${pkg}_${line.hashCode()}",
                category = DoctorCategory.MEMORY_POWER,
                severity = DoctorSeverity.CRITICAL,
                titleEs = "Cierre repentino por falta de RAM (OOM / LMK)",
                titleEn = "Sudden Closure: Out of RAM (OOM / LMK)",
                explanationEs = "El sistema cerró forzosamente $pkgLabel porque la memoria RAM disponible se agotó.",
                explanationEn = "Android killed $pkgLabel because available system RAM ran out.",
                solutionEs = "Usa Limpieza Rápida, congela apps pesadas en el Congelador y revisa qué app consume más MB en Analizador de RAM.",
                solutionEn = "Run Quick Clean, freeze heavy background apps in App Freezer, and inspect top consumers in RAM Analyzer.",
                culpritPackage = pkg,
                timestampText = ts,
                rawEvidence = line,
                quickAction = DoctorQuickAction.RUN_QUICK_CLEAN
            )

            // ── Touch, Input & Overlay Issues ──
            low.contains("untrusted touch") || low.contains("obscured") && low.contains("touch") -> DiagnosticIncident(
                id = "overlay_touch_${pkg}_${line.hashCode()}",
                category = DoctorCategory.TOUCH_UI,
                severity = DoctorSeverity.HIGH,
                titleEs = "Toques bloqueados por una app superpuesta (Overlay)",
                titleEn = "Touches Blocked by Floating Overlay App",
                explanationEs = "Android bloqueó tus toques por seguridad porque una ventana flotante (burbuja, filtro de pantalla o medidor) estaba encima ($pkgLabel).",
                explanationEn = "Android blocked touch input for security because an untrusted floating overlay window was covering the screen ($pkgLabel).",
                solutionEs = "Pausa temporalmente burbujas, filtros de luz azul o superposiciones antes de tocar botones de permisos o instalación.",
                solutionEn = "Temporarily pause floating bubbles, screen dimmers or overlays before tapping permission or Install dialogs.",
                culpritPackage = pkg,
                timestampText = ts,
                rawEvidence = line,
                quickAction = DoctorQuickAction.OPEN_TOUCH_TEST
            )

            low.contains("input dispatching timed out") || low.contains("anr in ") || low.contains("am_anr") -> DiagnosticIncident(
                id = "anr_${pkg}_${line.hashCode()}",
                category = DoctorCategory.TOUCH_UI,
                severity = DoctorSeverity.HIGH,
                titleEs = "Pantalla / App congelada sin responder toques (ANR)",
                titleEn = "Frozen App / Unresponsive Touch (ANR)",
                explanationEs = "$pkgLabel bloqueó su hilo principal durante más de 5 segundos y dejó de responder a tus toques.",
                explanationEn = "$pkgLabel froze its main UI thread for >5 seconds and stopped responding to touch events.",
                solutionEs = "Fuerza la detención de la app o borra su caché. Si pasa tras actualizar, compílala en Compilador ART (speed-profile).",
                solutionEn = "Force-stop the app or clear its cache. If persistent after an update, recompile it with ART Compiler.",
                culpritPackage = pkg,
                timestampText = ts,
                rawEvidence = line,
                quickAction = if (pkg != null) DoctorQuickAction.FORCE_STOP_APP else DoctorQuickAction.OPEN_TOUCH_TEST
            )

            (low.contains("touch") || low.contains("goodix") || low.contains("focaltech") || low.contains("synaptics") || low.contains("novatek")) &&
                (low.contains("err") || low.contains("fail") || low.contains("timeout") || low.contains("reset") || low.contains("i2c")) -> DiagnosticIncident(
                id = "hw_touch_${line.hashCode()}",
                category = DoctorCategory.TOUCH_UI,
                severity = DoctorSeverity.CRITICAL,
                titleEs = "Error en el controlador físico del panel táctil",
                titleEn = "Hardware Touchscreen Controller Error",
                explanationEs = "El kernel reportó un fallo de comunicación (I2C/SPI o reset) con el chip digitalizador táctil. Esto causa toques fantasma o zonas muertas.",
                explanationEn = "The Linux kernel reported an I2C/SPI error or reset from the touchscreen digitizer chip, causing ghost touches or dead zones.",
                solutionEs = "Prueba el panel en Test Multi-Touch. Si persiste tras reiniciar o sin cargador conectado, revisa el cable flex o protector de pantalla.",
                solutionEn = "Verify touch response in Multi-Touch Tester. If it persists after reboot (unplugged), check screen protector or flex cable.",
                culpritPackage = null,
                timestampText = ts,
                rawEvidence = line,
                quickAction = DoctorQuickAction.OPEN_TOUCH_TEST
            )

            // ── Hardware & Kernel Faults ──
            (low.contains("kgsl") || low.contains("mali") || low.contains("gpu")) && (low.contains("fault") || low.contains("hang") || low.contains("reset") || low.contains("timeout")) -> DiagnosticIncident(
                id = "gpu_${line.hashCode()}",
                category = DoctorCategory.HARDWARE_KERNEL,
                severity = DoctorSeverity.CRITICAL,
                titleEs = "Fallo o reinicio del procesador gráfico (GPU)",
                titleEn = "GPU Driver Fault / Hang Detected",
                explanationEs = "El controlador de GPU (Adreno/Mali) detectó un bloqueo o fallo de página. Puede causar parpadeos, pantalla negra o cierre de juegos.",
                explanationEn = "The GPU driver (Adreno/Mali) reported a hang or page fault, which causes flickers, black screens or game crashes.",
                solutionEs = "Prueba cambiar el renderizador en Ajustes HWUI (SkiaGL/Vulkan) o restablece anulaciones de API gráfica ANGLE.",
                solutionEn = "Try switching renderer in HWUI Tweaks (SkiaGL/Vulkan) or reset per-app ANGLE overrides.",
                timestampText = ts,
                rawEvidence = line
            )

            (low.contains("ufs") || low.contains("mmc") || low.contains("ext4") || low.contains("f2fs")) && (low.contains("error") || low.contains("corrupt") || low.contains("i/o")) -> DiagnosticIncident(
                id = "io_${line.hashCode()}",
                category = DoctorCategory.HARDWARE_KERNEL,
                severity = DoctorSeverity.CRITICAL,
                titleEs = "Error de lectura/escritura en memoria interna (UFS/eMMC)",
                titleEn = "Internal Storage I/O or Filesystem Error",
                explanationEs = "El kernel detectó errores de E/S o corrupción en el almacenamiento interno. Esto puede causar lentitud extrema o apps que no abren.",
                explanationEn = "The kernel logged storage I/O or filesystem errors, which can cause severe lag or apps failing to launch.",
                solutionEs = "Haz un respaldo inmediato de tus fotos y apps importantes (Respaldo de Apps) y reinicia el equipo para forzar chequeo fsck.",
                solutionEn = "Back up important data and apps immediately, then reboot to allow filesystem verification.",
                timestampText = ts,
                rawEvidence = line
            )

            low.contains("thermal") && (low.contains("throttl") || low.contains("critical") || low.contains("shutdown") || low.contains("mitigat")) -> DiagnosticIncident(
                id = "therm_${line.hashCode()}",
                category = DoctorCategory.MEMORY_POWER,
                severity = DoctorSeverity.MEDIUM,
                titleEs = "Estrangulamiento térmico (Thermal Throttling)",
                titleEn = "Thermal Throttling Activated",
                explanationEs = "El sistema redujo la velocidad de CPU/GPU o brillo por sobrecalentamiento para proteger la batería y el SoC.",
                explanationEn = "Android throttled CPU/GPU clocks or brightness due to elevated temperature to protect hardware.",
                solutionEs = "Cierra apps pesadas en segundo plano, evita jugar mientras cargas y revisa temperaturas en el Medidor del sistema.",
                solutionEn = "Close heavy background apps, avoid gaming while charging, and monitor sensors in System Meter.",
                timestampText = ts,
                rawEvidence = line
            )

            // ── App & Native Crashes ──
            low.contains("sigsegv") || low.contains("sigabrt") || low.contains("sigbus") || low.contains("fatal signal") -> DiagnosticIncident(
                id = "native_${pkg}_${line.hashCode()}",
                category = DoctorCategory.APP_APK,
                severity = DoctorSeverity.CRITICAL,
                titleEs = "Cierre nativo fatal (C/C++ ${if (low.contains("sigsegv")) "SIGSEGV" else "SIGABRT"})",
                titleEn = "Fatal Native Crash (${if (low.contains("sigsegv")) "SIGSEGV" else "SIGABRT"})",
                explanationEs = "Una librería nativa de $pkgLabel intentó acceder a memoria inválida y el sistema la cerró de golpe.",
                explanationEn = "A native C/C++ library inside $pkgLabel crashed with a fatal memory signal.",
                solutionEs = "Actualiza la app o su WebView del sistema; si es un APK parcheado/modificado, suele ser incompatible con tu versión de Android.",
                solutionEn = "Update the app or Android System WebView; if it's a modified APK, it may be incompatible with your OS version.",
                culpritPackage = pkg,
                timestampText = ts,
                rawEvidence = line,
                quickAction = if (pkg != null) DoctorQuickAction.OPEN_APP_SETTINGS else DoctorQuickAction.NONE
            )

            low.contains("securityexception") -> DiagnosticIncident(
                id = "sec_${pkg}_${line.hashCode()}",
                category = DoctorCategory.APP_APK,
                severity = DoctorSeverity.MEDIUM,
                titleEs = "App bloqueada por permiso denegado (SecurityException)",
                titleEn = "Permission Denied Crash (SecurityException)",
                explanationEs = "$pkgLabel intentó acceder a un recurso o actividad restringida sin tener el permiso concedido.",
                explanationEn = "$pkgLabel attempted a protected operation without the required permission.",
                solutionEs = "Revisa los permisos de la app en Ajustes o en el Gestor de Permisos / AppOps de DroidForge.",
                solutionEn = "Review the app's runtime permissions in App Settings or DroidForge Permissions / AppOps.",
                culpritPackage = pkg,
                timestampText = ts,
                rawEvidence = line,
                quickAction = if (pkg != null) DoctorQuickAction.OPEN_APP_SETTINGS else DoctorQuickAction.NONE
            )

            low.contains("fatal exception") || low.contains("nullpointerexception") || low.contains("classnotfoundexception") || low.contains("activitynotfoundexception") || low.contains("sqliteexception") -> DiagnosticIncident(
                id = "java_${pkg}_${line.hashCode()}",
                category = DoctorCategory.APP_APK,
                severity = DoctorSeverity.HIGH,
                titleEs = when {
                    low.contains("sqliteexception") -> "Base de datos interna dañada (SQLite)"
                    low.contains("classnotfoundexception") -> "APK incompleto o clase faltante"
                    low.contains("activitynotfoundexception") -> "Pantalla o componente faltante al abrir"
                    else -> "Error interno de aplicación (Crash Java)"
                },
                titleEn = when {
                    low.contains("sqliteexception") -> "Corrupted App Database (SQLite)"
                    low.contains("classnotfoundexception") -> "Incomplete APK / Missing Class"
                    low.contains("activitynotfoundexception") -> "Missing Activity / Component"
                    else -> "Unhandled App Crash (Java Exception)"
                },
                explanationEs = when {
                    low.contains("sqliteexception") -> "Los datos locales de $pkgLabel están corruptos o bloqueados y la app se cierra al abrir."
                    low.contains("classnotfoundexception") -> "Faltan archivos DEX/split en $pkgLabel (muy común cuando se instala solo base.apk de un Split APK)."
                    else -> "$pkgLabel sufrió una excepción no controlada en $sourceTag y Android la cerró."
                },
                explanationEn = when {
                    low.contains("sqliteexception") -> "Local database for $pkgLabel is corrupted or locked, causing crashes on launch."
                    low.contains("classnotfoundexception") -> "Missing DEX/split archive in $pkgLabel (common when installing only base.apk of a Split APK)."
                    else -> "$pkgLabel threw an unhandled exception in $sourceTag and was terminated."
                },
                solutionEs = when {
                    low.contains("sqliteexception") -> "Borra la caché o datos de la app desde Ajustes de la App."
                    low.contains("classnotfoundexception") -> "Reinstala el paquete completo (.apks/.xapk) desde Play Store o el Instalador de APK."
                    else -> "Borra caché de la app, comprueba si hay actualización o revisa la traza técnica abajo."
                },
                solutionEn = when {
                    low.contains("sqliteexception") -> "Clear the app's cache or storage data from App Info."
                    low.contains("classnotfoundexception") -> "Reinstall the complete bundle (.apks/.xapk) instead of a single split."
                    else -> "Clear app cache, check for an app update, or inspect the raw trace below."
                },
                culpritPackage = pkg,
                timestampText = ts,
                rawEvidence = line,
                quickAction = if (pkg != null) DoctorQuickAction.OPEN_APP_SETTINGS else DoctorQuickAction.NONE
            )

            else -> null
        }
    }

    internal fun parseDropboxHistory(dropboxOutput: String): List<DiagnosticIncident> {
        val out = mutableListOf<DiagnosticIncident>()
        for (raw in dropboxOutput.lineSequence()) {
            val m = dropboxLineRegex.find(raw.trim()) ?: continue
            val ts = m.groupValues[1]
            val tag = m.groupValues[2]
            val meta = m.groupValues[3]
            val lowTag = tag.lowercase(Locale.ROOT)
            val incident = when {
                lowTag.contains("app_crash") || lowTag.contains("app_native_crash") -> DiagnosticIncident(
                    id = "db_${ts}_$tag",
                    category = DoctorCategory.APP_APK,
                    severity = if (lowTag.contains("native")) DoctorSeverity.CRITICAL else DoctorSeverity.HIGH,
                    titleEs = if (lowTag.contains("system")) "Fallo histórico de app del sistema ($tag)" else "Cierre histórico de app ($tag)",
                    titleEn = if (lowTag.contains("system")) "System App Crash Logged ($tag)" else "App Crash Logged ($tag)",
                    explanationEs = "Android registró un cierre inesperado en Dropbox ($meta).",
                    explanationEn = "Android recorded an unexpected crash in system Dropbox ($meta).",
                    solutionEs = "Si ocurre repetidamente, limpia caché de la app afectada o revisa actualizaciones.",
                    solutionEn = "If recurring, clear the affected app's cache or check for updates.",
                    timestampText = ts,
                    rawEvidence = raw.trim()
                )
                lowTag.contains("anr") -> DiagnosticIncident(
                    id = "db_${ts}_$tag",
                    category = DoctorCategory.TOUCH_UI,
                    severity = DoctorSeverity.HIGH,
                    titleEs = "Bloqueo / congelamiento histórico (ANR)",
                    titleEn = "Historical App Freeze (ANR)",
                    explanationEs = "El sistema registró que una app dejó de responder a toques ($tag · $meta).",
                    explanationEn = "Android recorded an app freezing and ignoring input ($tag · $meta).",
                    solutionEs = "Libera RAM y revisa apps en segundo plano en Mantenimiento.",
                    solutionEn = "Free RAM and review background apps in Maintenance.",
                    timestampText = ts,
                    rawEvidence = raw.trim(),
                    quickAction = DoctorQuickAction.RUN_QUICK_CLEAN
                )
                lowTag.contains("restart") || lowTag.contains("last_kmsg") || lowTag.contains("panic") || lowTag.contains("watchdog") -> DiagnosticIncident(
                    id = "db_${ts}_$tag",
                    category = DoctorCategory.HARDWARE_KERNEL,
                    severity = DoctorSeverity.CRITICAL,
                    titleEs = "Reinicio inesperado del sistema / Kernel ($tag)",
                    titleEn = "Unexpected System / Kernel Reboot ($tag)",
                    explanationEs = "Android registró un reinicio anormal del framework o kernel ($meta).",
                    explanationEn = "Android logged an unexpected framework or kernel reboot ($meta).",
                    solutionEs = "Si pasa seguido, revisa temperatura, módulos root/Magisk o apps recién instaladas.",
                    solutionEn = "If recurring, check device thermals, root modules, or recently installed apps.",
                    timestampText = ts,
                    rawEvidence = raw.trim()
                )
                else -> null
            }
            if (incident != null) out.add(incident)
        }
        return out.takeLast(18).reversed()
    }

    internal fun parseActiveOverlays(windowOutput: String): List<String> {
        val pkgs = LinkedHashSet<String>()
        val re = Regex("type=(?:APPLICATION_OVERLAY|SYSTEM_ALERT_WINDOW|PHONE|2038)[^\\n]*package=([a-zA-Z0-9._]+)|Window\\{[^}]*\\s([a-zA-Z0-9._]+)/[^}]*\\}[^\\n]*TYPE_APPLICATION_OVERLAY")
        for (line in windowOutput.lineSequence()) {
            val m = re.find(line) ?: continue
            val p = m.groupValues[1].ifBlank { m.groupValues[2] }
            if (p.contains('.')) pkgs.add(p)
        }
        return pkgs.toList()
    }

    internal fun analyzeCollectedBundle(
        crashLog: String,
        mainLog: String,
        dropboxLog: String,
        dmesgLog: String,
        overlayLog: String,
        touchControllers: List<TouchControllerInfo>,
        hasPrivilegedLogs: Boolean
    ): SystemDoctorReport {
        val incidents = mutableListOf<DiagnosticIncident>()

        // 1. Hardware touch controller sanity check
        if (touchControllers.isEmpty()) {
            incidents.add(
                DiagnosticIncident(
                    id = "no_touch_ctrl",
                    category = DoctorCategory.TOUCH_UI,
                    severity = DoctorSeverity.INFO,
                    titleEs = "No se detectó controlador táctil estándar",
                    titleEn = "No Standard Touchscreen InputDevice Detected",
                    explanationEs = "Android no expuso un dispositivo SOURCE_TOUCHSCREEN activo en este instante (puede pasar en emuladores o al usar teclado/mouse externo).",
                    explanationEn = "Android did not report an active SOURCE_TOUCHSCREEN device (normal on emulators or external input).",
                    solutionEs = "Abre el Test Multi-Touch para verificar respuesta real de la pantalla.",
                    solutionEn = "Open Multi-Touch Tester to verify physical digitizer response.",
                    quickAction = DoctorQuickAction.OPEN_TOUCH_TEST
                )
            )
        }

        // 2. Active floating overlays warning (common cause of "buttons don't respond to touch")
        val overlays = parseActiveOverlays(overlayLog)

        // 3. Parse crash buffer, filtered main log, dmesg, and dropbox history
        for (line in crashLog.lineSequence()) {
            diagnoseLine(line, "logcat-crash")?.let { incidents.add(it) }
        }
        for (line in mainLog.lineSequence()) {
            diagnoseLine(line, "logcat")?.let { incidents.add(it) }
        }
        for (line in dmesgLog.lineSequence()) {
            diagnoseLine(line, "kernel-dmesg")?.let { incidents.add(it) }
        }
        incidents.addAll(parseDropboxHistory(dropboxLog))

        // Deduplicate by (category, titleEs, culpritPackage) keeping the newest / most severe
        val deduped = incidents
            .distinctBy { "${it.category.name}|${it.titleEs}|${it.culpritPackage.orEmpty()}" }
            .sortedWith(compareBy<DiagnosticIncident> { it.severity.ordinal }.thenBy { it.category.ordinal })
            .take(45)

        return SystemDoctorReport(
            scannedAtMs = System.currentTimeMillis(),
            hasPrivilegedLogs = hasPrivilegedLogs,
            touchControllers = touchControllers,
            activeOverlayPackages = overlays,
            incidents = deduped
        )
    }

    fun runFullDiagnosis(context: Context): SystemDoctorReport {
        val touchControllers = inspectTouchControllers()
        val hasPriv = CommandExecutor.hasPrivilegedAccess(probeRoot = false)
        if (!hasPriv) {
            // Non-privileged fallback: own-process logcat + InputDevice hardware inspection
            val localLog = runCatching {
                ProcessBuilder("logcat", "-d", "-t", "120", "-v", "time").redirectErrorStream(true).start()
                    .inputStream.bufferedReader().use { it.readText() }
            }.getOrDefault("")
            return analyzeCollectedBundle(
                crashLog = "",
                mainLog = localLog,
                dropboxLog = "",
                dmesgLog = "",
                overlayLog = "",
                touchControllers = touchControllers,
                hasPrivilegedLogs = false
            )
        }

        // Single batched shell query for speed & zero UI freeze
        val script = "echo '===CRASH==='; logcat -b crash -d -t 100 -v time 2>/dev/null; " +
            "echo '===MAIN==='; logcat -d -t 300 -v time 2>/dev/null | grep -iE 'INSTALL_FAILED|INSTALL_PARSE_FAILED|UnsatisfiedLinkError|OutOfMemoryError|Input dispatching timed out|ANR in |untrusted touch|SecurityException|SQLiteException|ClassNotFoundException|ActivityNotFoundException|lowmemorykiller|thermal.*throttl|Fatal signal' | tail -n 80; " +
            "echo '===DROPBOX==='; dumpsys dropbox 2>/dev/null | grep -iE 'crash|anr|restart|tombstone|last_kmsg|watchdog|panic' | tail -n 30; " +
            "echo '===DMESG==='; dmesg 2>/dev/null | grep -iE 'touch|goodix|focaltech|synaptics|novatek|kgsl|mali|ufs.*err|mmc.*err|ext4.*err|f2fs.*err|oom-killer|thermal.*throttl' | tail -n 35; " +
            "echo '===OVERLAY==='; dumpsys window windows 2>/dev/null | grep -iE 'TYPE_APPLICATION_OVERLAY|APPLICATION_OVERLAY' | head -n 15"
        val res = CommandExecutor.execute(arrayOf("sh", "-c", script))
        val out = res.output

        val crashSec = out.substringAfter("===CRASH===", "").substringBefore("===MAIN===")
        val mainSec = out.substringAfter("===MAIN===", "").substringBefore("===DROPBOX===")
        val dropSec = out.substringAfter("===DROPBOX===", "").substringBefore("===DMESG===")
        val dmesgSec = out.substringAfter("===DMESG===", "").substringBefore("===OVERLAY===")
        val overlaySec = out.substringAfter("===OVERLAY===", "")

        return analyzeCollectedBundle(
            crashLog = crashSec,
            mainLog = mainSec,
            dropboxLog = dropSec,
            dmesgLog = dmesgSec,
            overlayLog = overlaySec,
            touchControllers = touchControllers,
            hasPrivilegedLogs = true
        )
    }

    fun formatTextReport(report: SystemDoctorReport, es: Boolean): String {
        val sb = StringBuilder()
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        sb.appendLine("=== DroidForge System Doctor Report ===")
        sb.appendLine("Date: ${df.format(Date(report.scannedAtMs))}")
        sb.appendLine("Device: ${Build.MANUFACTURER ?: ""} ${Build.MODEL ?: ""} (Android ${Build.VERSION.RELEASE ?: "?"}, API ${Build.VERSION.SDK_INT})".trim())
        sb.appendLine("Privileged Logs: ${report.hasPrivilegedLogs}")
        sb.appendLine("Touch Controllers: ${report.touchControllers.joinToString { "${it.name} (${it.maxX}x${it.maxY})" }.ifBlank { "None" }}")
        if (report.activeOverlayPackages.isNotEmpty()) {
            sb.appendLine("Active Overlays: ${report.activeOverlayPackages.joinToString()}")
        }
        sb.appendLine("Total Findings: ${report.incidents.size} (Critical=${report.criticalCount}, High=${report.highCount})")
        sb.appendLine()
        report.incidents.forEachIndexed { i, inc ->
            sb.appendLine("${i + 1}. [${inc.severity.label(es)}] [${inc.category.label(es)}] ${inc.title(es)}")
            if (!inc.culpritPackage.isNullOrBlank()) sb.appendLine("   Package: ${inc.culpritPackage}")
            if (inc.timestampText.isNotBlank()) sb.appendLine("   Time: ${inc.timestampText}")
            sb.appendLine("   Detail: ${inc.explanation(es)}")
            sb.appendLine("   Fix: ${inc.solution(es)}")
            if (inc.rawEvidence.isNotBlank()) sb.appendLine("   Raw: ${inc.rawEvidence}")
            sb.appendLine()
        }
        return sb.toString()
    }

    fun exportReportToDownloads(report: SystemDoctorReport, es: Boolean): String? = runCatching {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "DroidForge/Diagnostics"
        )
        if (!dir.exists()) dir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(report.scannedAtMs))
        val file = File(dir, "DroidForge_Doctor_$stamp.txt")
        file.writeText(formatTextReport(report, es))
        file.absolutePath
    }.getOrNull()
}
