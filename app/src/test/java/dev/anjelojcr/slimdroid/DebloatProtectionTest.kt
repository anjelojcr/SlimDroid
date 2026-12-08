package dev.anjelojcr.slimdroid

import android.content.pm.ApplicationInfo
import dev.anjelojcr.slimdroid.core.DebloatProtection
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
}
