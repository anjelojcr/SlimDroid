package dev.anjelojcr.slimdroid.core

import android.content.Context
import android.content.pm.ApplicationInfo
import android.provider.Telephony
import android.telecom.TelecomManager

object DebloatProtection {

    data class Target(
        val packageName: String,
        val uid: Int,
        val flags: Int,
        val sharedUserId: String?
    )

    val CRITICAL_SHARED_UIDS: Set<String> = setOf(
        "android.uid.system",
        "android.uid.systemui",
        "android.uid.phone",
        "android.uid.bluetooth",
        "android.uid.nfc",
        "android.uid.se",
        "android.uid.shell",
        "android.uid.networkstack",
        "android.uid.telephony",
        "android.media",
        "com.android.providers.telephony",
        "com.samsung.android.providers.telephony"
    )

    val HARD_CORE_PACKAGES: Set<String> = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings"
    )

    fun isHardCritical(packageName: String, selfPackageName: String = ""): Boolean {
        if (packageName in HARD_CORE_PACKAGES) return true
        if (selfPackageName.isNotBlank() && packageName == selfPackageName) return true
        return false
    }

    fun protectedPackages(context: Context): Set<String> {
        val blocked = PackageArchiveHelper.getUnsafeToKillPackages(context).toMutableSet()
        blocked.add(context.packageName)
        defaultDialer(context)?.let { blocked.add(it) }
        defaultSms(context)?.let { blocked.add(it) }
        return blocked
    }

    fun isProtected(target: Target, blocked: Set<String>): Boolean {
        if (target.packageName in blocked) {
            return true
        }
        val uid = target.uid
        if (uid in 0 until 10_000) {
            return true
        }
        if (target.sharedUserId != null && target.sharedUserId in CRITICAL_SHARED_UIDS) {
            return true
        }
        if ((target.flags and ApplicationInfo.FLAG_PERSISTENT) != 0) {
            return true
        }
        return false
    }

    private fun defaultDialer(context: Context): String? {
        return runCatching {
            context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
        }.getOrNull()
    }

    private fun defaultSms(context: Context): String? {
        return runCatching {
            Telephony.Sms.getDefaultSmsPackage(context)
        }.getOrNull()
    }
}
