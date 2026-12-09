package dev.anjelojcr.slimdroid

import android.content.pm.ApplicationInfo
import dev.anjelojcr.slimdroid.core.DebloatManager
import dev.anjelojcr.slimdroid.core.DebloatProtection
import dev.anjelojcr.slimdroid.shell.ShellResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebloatProtectionTest {

    @Test
    fun protectsBlockedPackagesSystemUidsPersistentAndCriticalSharedUids() {
        val blocked = setOf("com.android.systemui", "dev.anjelojcr.slimdroid")

        assertTrue(
            DebloatProtection.isProtected(
                DebloatProtection.Target("com.android.systemui", 10200, 0, null),
                blocked
            )
        )
        assertTrue(
            DebloatProtection.isProtected(
                DebloatProtection.Target("com.vendor.daemon", 1000, 0, null),
                blocked
            )
        )
        assertTrue(
            DebloatProtection.isProtected(
                DebloatProtection.Target("com.vendor.persistent", 10250, ApplicationInfo.FLAG_PERSISTENT, null),
                blocked
            )
        )
        assertTrue(
            DebloatProtection.isProtected(
                DebloatProtection.Target("com.vendor.telephony", 10250, 0, "android.uid.phone"),
                blocked
            )
        )
        assertFalse(
            DebloatProtection.isProtected(
                DebloatProtection.Target("com.partner.bloat", 10310, 0, null),
                blocked
            )
        )
    }

    @Test
    fun hardCriticalBlocksOnlyBootloopCoreAndSelf() {
        assertTrue(DebloatProtection.isHardCritical("android", "dev.anjelojcr.slimdroid"))
        assertTrue(DebloatProtection.isHardCritical("com.android.systemui", "dev.anjelojcr.slimdroid"))
        assertTrue(DebloatProtection.isHardCritical("com.android.settings", "dev.anjelojcr.slimdroid"))
        assertTrue(DebloatProtection.isHardCritical("dev.anjelojcr.slimdroid", "dev.anjelojcr.slimdroid"))
        assertFalse(DebloatProtection.isHardCritical("com.miui.msa.global", "dev.anjelojcr.slimdroid"))
        assertFalse(DebloatProtection.isHardCritical("com.samsung.android.bixby.agent", "dev.anjelojcr.slimdroid"))
    }

    @Test
    fun packageCommandSuccessDetectsSuccessAndRealAndroidFailures() {
        assertTrue(DebloatManager.isPackageCommandSuccess(0, "Success"))
        assertTrue(DebloatManager.isPackageCommandSuccess(1, "Package com.oem.app new state: disabled-user"))
        assertTrue(DebloatManager.isPackageCommandSuccess(0, "Package com.oem.app new hide state: true"))
        assertFalse(DebloatManager.isPackageCommandSuccess(0, "Failure [DELETE_FAILED_INTERNAL_ERROR]"))
        assertFalse(DebloatManager.isPackageCommandSuccess(1, "Failure [not installed for 0]"))
        assertFalse(DebloatManager.isPackageCommandSuccess(0, "java.lang.SecurityException: Shell cannot uninstall"))
        assertFalse(DebloatManager.isPackageCommandSuccess(255, "Error: Unknown package: com.foo.bar"))
        assertEquals(
            "Failure [DELETE_FAILED_INTERNAL_ERROR]",
            DebloatManager.summarizeShellError(ShellResult(1, "\nFailure [DELETE_FAILED_INTERNAL_ERROR]\n"))
        )
    }
}
