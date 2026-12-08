package dev.anjelojcr.slimdroid.service

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.tools.AppFreezerManager
import kotlin.concurrent.thread

/**
 * Transparent launch trampolinist pinned by AppFreezerManager shortcuts:
 * unfreezes the target app, launches it, and queues it for auto-refreeze on exit.
 */
class UnfreezeLaunchActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent?.getStringExtra(EXTRA_PACKAGE)
        if (pkg.isNullOrBlank()) {
            finish()
            return
        }
        thread {
            val ok = AppFreezerManager.unfreezeAndLaunch(applicationContext, pkg, refreezeOnExit = true)
            runOnUiThread {
                if (!ok) {
                    Toast.makeText(
                        this,
                        AppLocaleManager.tr(
                            this,
                            "No se pudo descongelar $pkg (requiere Shizuku/Root)",
                            "Unable to unfreeze $pkg (requires Shizuku/Root)"
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
                finish()
            }
        }
    }

    companion object {
        const val EXTRA_PACKAGE = "dev.anjelojcr.slimdroid.extra.FREEZE_PACKAGE"
    }
}
