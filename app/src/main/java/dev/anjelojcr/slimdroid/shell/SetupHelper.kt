package dev.anjelojcr.slimdroid.shell

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

enum class SetupStage {
    READY,
    NOT_INSTALLED,
    NOT_RUNNING,
    NOT_AUTHORIZED
}

object SetupHelper {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private const val PLAY_URL = "https://play.google.com/store/apps/details?id=$SHIZUKU_PACKAGE"
    private const val GITHUB_URL = "https://github.com/RikkaApps/Shizuku/releases"
    private const val GUIDE_URL = "https://shizuku.rikka.app/guide/setup/"

    fun isShizukuInstalled(context: Context): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        }.getOrDefault(false)
    }

    fun shizukuStage(context: Context): SetupStage {
        if (ShizukuEngine.isPermissionGranted()) {
            return SetupStage.READY
        }
        if (!isShizukuInstalled(context)) {
            return SetupStage.NOT_INSTALLED
        }
        return if (ShizukuEngine.isAvailable()) {
            SetupStage.NOT_AUTHORIZED
        } else {
            SetupStage.NOT_RUNNING
        }
    }

    fun supportsWirelessDebugging(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun openShizukuApp(context: Context): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openShizukuStore(context: Context) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SHIZUKU_PACKAGE"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            openUrl(context, PLAY_URL)
        }
    }

    fun openShizukuGithub(context: Context): Boolean = openUrl(context, GITHUB_URL)

    fun openShizukuGuide(context: Context): Boolean = openUrl(context, GUIDE_URL)

    fun openDeveloperOptions(context: Context): Boolean {
        return startSettings(context, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
    }

    fun openWirelessDebugging(context: Context): Boolean {
        if (supportsWirelessDebugging()) {
            val wirelessIntent = Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(wirelessIntent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return openDeveloperOptions(context)
    }

    fun openAboutPhone(context: Context): Boolean {
        return startSettings(context, Settings.ACTION_DEVICE_INFO_SETTINGS)
    }

    private fun startSettings(context: Context, action: String): Boolean {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun openUrl(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
