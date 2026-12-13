package dev.anjelojcr.slimdroid

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.tools.ApkExtractorManager

class SlimDroidApp : Application() {
    private val pkgChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            ApkExtractorManager.invalidateCache()
        }
    }

    override fun onCreate() {
        super.onCreate()
        CommandExecutor.init(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        runCatching {
            ContextCompat.registerReceiver(this, pkgChangeReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        }
    }
}
