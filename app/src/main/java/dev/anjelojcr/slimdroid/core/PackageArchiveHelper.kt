package dev.anjelojcr.slimdroid.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

object PackageArchiveHelper {
    const val EXPORT_DIR = "SlimDroid"

    @Suppress("DEPRECATION")
    fun archiveInfo(context: Context, apkPath: String): PackageInfo? {
        val archive = runCatching {
            context.packageManager.getPackageArchiveInfo(apkPath, 0)
        }.getOrNull() ?: return null

        archive.applicationInfo?.let { appInfo ->
            appInfo.sourceDir = apkPath
            appInfo.publicSourceDir = apkPath
        }
        return archive
    }

    fun getUnsafeToKillPackages(context: Context): Set<String> {
        val blocked = mutableSetOf(
            context.packageName,
            "android",
            "com.android.systemui",
            "moe.shizuku.privileged.api",
            "rikka.shizuku"
        )

        runCatching {
            val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(home, 0)
            resolved?.activityInfo?.packageName?.takeIf { it.isNotBlank() }?.let { blocked.add(it) }
        }

        runCatching {
            val defaultIme = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            )
            defaultIme
                ?.substringBefore('/')
                ?.takeIf { it.isNotBlank() }
                ?.let { blocked.add(it) }
        }

        runCatching {
            val imm = context.getSystemService(InputMethodManager::class.java)
            imm?.enabledInputMethodList?.forEach { info ->
                if (info.packageName.isNotBlank()) {
                    blocked.add(info.packageName)
                }
            }
        }

        return blocked
    }
}
