package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.tools.DoctorCategory
import dev.anjelojcr.slimdroid.tools.DoctorQuickAction
import dev.anjelojcr.slimdroid.tools.DoctorSeverity
import dev.anjelojcr.slimdroid.tools.SystemDoctorManager
import dev.anjelojcr.slimdroid.tools.TouchControllerInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemDoctorTest {

    @Test
    fun diagnosesApkInstallFailuresInPlainLanguage() {
        val abi = SystemDoctorManager.diagnoseLine(
            "12-13 15:10:02.111 E PackageInstaller: Failure [INSTALL_FAILED_NO_MATCHING_ABIS: Failed to extract native libraries for com.demo.game]",
            "logcat"
        )
        assertNotNull(abi)
        assertEquals(DoctorCategory.APP_APK, abi!!.category)
        assertEquals("com.demo.game", abi.culpritPackage)
        assertTrue(abi.titleEs.contains("arquitectura", ignoreCase = true))

        val sig = SystemDoctorManager.diagnoseLine(
            "12-13 15:11:00.000 W PackageManager: INSTALL_FAILED_UPDATE_INCOMPATIBLE: Package com.whatsapp signatures do not match",
            "logcat"
        )
        assertNotNull(sig)
        assertEquals(DoctorSeverity.HIGH, sig!!.severity)
        assertTrue(sig.solutionEs.contains("Desinstala", ignoreCase = true))

        val down = SystemDoctorManager.diagnoseLine(
            "12-13 15:12:00.000 E PackageInstaller: INSTALL_FAILED_VERSION_DOWNGRADE for com.example.app",
            "logcat"
        )
        assertNotNull(down)
        assertTrue(down!!.solutionEs.contains("-d"))
    }

    @Test
    fun diagnosesTouchFreezeOverlayAndHardwareTouchFaults() {
        val overlay = SystemDoctorManager.diagnoseLine(
            "12-13 16:00:01.000 W InputDispatcher: Untrusted touch due to occlusion by com.overlay.bubble",
            "logcat"
        )
        assertNotNull(overlay)
        assertEquals(DoctorCategory.TOUCH_UI, overlay!!.category)
        assertEquals(DoctorQuickAction.OPEN_TOUCH_TEST, overlay.quickAction)
        assertEquals("com.overlay.bubble", overlay.culpritPackage)

        val anr = SystemDoctorManager.diagnoseLine(
            "12-13 16:01:05.000 E ActivityManager: ANR in com.heavy.social: Input dispatching timed out",
            "logcat"
        )
        assertNotNull(anr)
        assertEquals(DoctorCategory.TOUCH_UI, anr!!.category)
        assertEquals(DoctorQuickAction.FORCE_STOP_APP, anr.quickAction)

        val hwTouch = SystemDoctorManager.diagnoseLine(
            "[ 412.55] goodix-ts i2c-3: i2c transfer error -110, touch controller reset",
            "kernel-dmesg"
        )
        assertNotNull(hwTouch)
        assertEquals(DoctorSeverity.CRITICAL, hwTouch!!.severity)
        assertEquals(DoctorCategory.TOUCH_UI, hwTouch.category)
    }

    @Test
    fun analyzesFullBundleDropboxOverlaysAndFormatsReport() {
        val dropbox = """
            2026-12-13 14:22:10: data_app_crash (text, 4123 bytes)
            2026-12-13 14:30:00: SYSTEM_RESTART (text, 1024 bytes)
        """.trimIndent()
        val overlays = "Window{abc u0 com.chat.heads/Main} type=APPLICATION_OVERLAY package=com.chat.heads"
        val crash = "12-13 16:05:00.000 F libc: Fatal signal 11 (SIGSEGV) in com.broken.mod"
        val dmesg = "[ 999.10] kgsl-3d0: GPU fault detected, resetting hardware"

        val report = SystemDoctorManager.analyzeCollectedBundle(
            crashLog = crash,
            mainLog = "12-13 16:06:00.000 E AndroidRuntime: java.lang.OutOfMemoryError in com.ram.hog",
            dropboxLog = dropbox,
            dmesgLog = dmesg,
            overlayLog = overlays,
            touchControllers = listOf(TouchControllerInfo("goodix_ts", 1, 2, 1080, 2400, false)),
            hasPrivilegedLogs = true
        )

        assertEquals(listOf("com.chat.heads"), report.activeOverlayPackages)
        assertTrue(report.criticalCount >= 3)
        assertTrue(report.incidents.any { it.category == DoctorCategory.HARDWARE_KERNEL })
        assertTrue(report.incidents.any { it.category == DoctorCategory.MEMORY_POWER })

        val exported = SystemDoctorManager.formatTextReport(report, es = true)
        assertTrue(exported.contains("DroidForge System Doctor Report"))
        assertTrue(exported.contains("goodix_ts"))
        assertTrue(exported.contains("com.broken.mod"))
    }
}
