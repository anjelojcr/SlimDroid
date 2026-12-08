package dev.anjelojcr.slimdroid.notify

import android.app.Notification
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.anjelojcr.slimdroid.tools.NotifyHubStore
import dev.anjelojcr.slimdroid.tools.NotifyLogEntry
import dev.anjelojcr.slimdroid.tools.NotifyRuleAction
import dev.anjelojcr.slimdroid.tools.OtpCopierManager
import dev.anjelojcr.slimdroid.tools.TorchHelper

class SlimNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val item = sbn ?: return
        val pkg = item.packageName ?: return
        if (pkg == packageName) return

        val extras = item.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val combined = listOf(title, text, bigText).filter { it.isNotBlank() }.joinToString(" ")

        // 1. OTP Auto-Copier
        if (OtpCopierManager.isEnabled(this)) {
            val otp = OtpCopierManager.extractOtp(combined)
            if (otp != null) {
                val cm = getSystemService(ClipboardManager::class.java)
                cm?.setPrimaryClip(ClipData.newPlainText("OTP", otp))
                OtpCopierManager.recordOtp(this, otp, pkg)
            }
        }

        // 2. Notification Rules
        val rules = NotifyHubStore.getRules(this)
        val matched = NotifyHubStore.matchRule(rules, pkg, combined)

        NotifyHubStore.appendLog(
            this,
            NotifyLogEntry(
                packageName = pkg,
                title = title.ifBlank { pkg },
                text = (bigText.ifBlank { text }).take(240),
                matchedRule = matched?.name,
                timestampMs = item.postTime
            )
        )

        if (matched != null) {
            when (matched.action) {
                NotifyRuleAction.AUTO_DISMISS -> {
                    runCatching { cancelNotification(item.key) }
                }
                NotifyRuleAction.WAKE_SCREEN -> wakeScreen()
                NotifyRuleAction.SCREEN_FLASH -> {
                    wakeScreen()
                    val flashIntent = Intent(this, ScreenFlashActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        putExtra(ScreenFlashActivity.EXTRA_COLOR_HEX, matched.flashColorHex)
                    }
                    runCatching { startActivity(flashIntent) }
                }
                NotifyRuleAction.TORCH_FLASH -> TorchHelper.flashBrief(this)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun wakeScreen() {
        runCatching {
            val pm = getSystemService(PowerManager::class.java) ?: return
            if (!pm.isInteractive) {
                val wl = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "SlimDroid:NotifyWake"
                )
                wl.acquire(3500L)
            }
        }
    }
}
