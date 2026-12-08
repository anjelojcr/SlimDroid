package dev.anjelojcr.slimdroid.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.tools.AutoForceStopManager
import dev.anjelojcr.slimdroid.tools.BatteryAlertPrefs
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.LiveActivityManager
import dev.anjelojcr.slimdroid.tools.PerAppWidthManager
import dev.anjelojcr.slimdroid.tools.PermissionsManager
import dev.anjelojcr.slimdroid.tools.RefreshRateManager
import dev.anjelojcr.slimdroid.tools.SystemMetricsReader
import kotlin.concurrent.thread

private const val CHANNEL_SERVICES = "slimdroid_services"
private const val CHANNEL_ALERTS = "slimdroid_alerts"

private fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SERVICES, "SlimDroid Background Services", NotificationManager.IMPORTANCE_LOW)
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, "SlimDroid Battery Alerts", NotificationManager.IMPORTANCE_HIGH)
        )
    }
}

private fun buildServiceNotification(context: Context, title: String, text: String): Notification {
    ensureChannels(context)
    return NotificationCompat.Builder(context, CHANNEL_SERVICES)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(text)
        .setOngoing(true)
        .build()
}

class ForegroundAppWatcherService : Service() {
    @Volatile
    private var running = false
    private var lastPkg: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(201, buildServiceNotification(this, "SlimDroid Auto-Actions", "Watching foreground app rules"))
        if (!running) {
            running = true
            isRunning = true
            thread(name = "SlimDroidWatcher") { watchLoop() }
        }
        return START_STICKY
    }

    private fun watchLoop() {
        val pkgRegex = Regex("([a-zA-Z0-9._]+)/")
        while (running) {
            runCatching {
                if (CommandExecutor.hasPrivilegedAccess(probeRoot = false)) {
                    val res = CommandExecutor.execute(
                        arrayOf("sh", "-c", "dumpsys activity activities | grep -m1 mResumedActivity")
                    )
                    val current = pkgRegex.find(res.output)?.groupValues?.get(1)
                    if (current != null && current != lastPkg) {
                        val prev = lastPkg
                        lastPkg = current
                        onAppChanged(prev, current)
                    }
                }
            }
            runCatching { Thread.sleep(2500L) }
        }
    }

    private fun onAppChanged(previousPkg: String?, currentPkg: String) {
        // Apply per-app refresh rate
        val hzRules = RefreshRateManager.getPerAppRules(this)
        val targetHz = hzRules[currentPkg]
        if (targetHz != null) {
            RefreshRateManager.applyRate(this, targetHz)
        } else if (previousPkg != null && previousPkg in hzRules) {
            RefreshRateManager.resetRates(this)
        }

        // Apply per-app display width
        val widthRules = PerAppWidthManager.getRules(this)
        val targetWidth = widthRules[currentPkg]
        if (targetWidth != null) {
            SystemSettingsManager.applySmallestWidth(this, targetWidth)
        } else if (previousPkg != null && previousPkg in widthRules) {
            SystemSettingsManager.resetDensity()
        }

        // Auto force-stop previous app if tracked
        if (previousPkg != null && previousPkg in AutoForceStopManager.getTargets(this)) {
            DeveloperOptionsManager.forceStopApp(previousPkg)
        }

        // Auto-revoke dangerous permissions when app goes to background
        if (previousPkg != null && previousPkg in PermissionsManager.getAutoDisablePackages(this)) {
            PermissionsManager.listRuntimePermissions(this, previousPkg)
                .filter { it.granted }
                .forEach { perm ->
                    PermissionsManager.setPermission(this, previousPkg, perm.name, grant = false)
                }
        }
    }

    override fun onDestroy() {
        running = false
        isRunning = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
    }
}

class FpsOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var overlayView: TextView? = null
    private val handler = Handler(Looper.getMainLooper())

    private val updater = object : Runnable {
        override fun run() {
            val snap = SystemMetricsReader.read(this@FpsOverlayService)
            val maxMhz = snap.cpuFreqsMhz.maxOrNull() ?: 0
            val hz = RefreshRateManager.getActiveRate(this@FpsOverlayService).toInt()
            val temp = snap.maxTempCelsius?.let { String.format("%.1f°C", it) } ?: "--"
            overlayView?.text = "${hz}Hz · RAM ${snap.usedRamMb}/${snap.totalRamMb}MB · CPU ${maxMhz}MHz · $temp"
            handler.postDelayed(this, 1500L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(202, buildServiceNotification(this, "SlimDroid System Meter", "Live overlay active"))
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (overlayView == null) {
            isRunning = true
            val tv = TextView(this).apply {
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.argb(180, 15, 23, 42))
                setPadding(18, 8, 18, 8)
                textSize = 11f
                text = "SlimDroid Meter"
            }
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 24
                y = 96
            }
            windowManager = getSystemService(WindowManager::class.java)
            runCatching { windowManager?.addView(tv, params) }
            overlayView = tv
            handler.post(updater)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(updater)
        overlayView?.let { runCatching { windowManager?.removeView(it) } }
        overlayView = null
        isRunning = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
    }
}

class BatteryAlertService : Service() {
    private var lastAlertLevel = -1

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val pct = if (level >= 0) (level * 100) / scale else return
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

            val high = BatteryAlertPrefs.getHighThreshold(context)
            val low = BatteryAlertPrefs.getLowThreshold(context)
            if (charging && pct >= high && lastAlertLevel != pct) {
                lastAlertLevel = pct
                notifyAlert("Battery reached $pct%", "Unplug charger to protect battery health.")
            } else if (!charging && pct <= low && lastAlertLevel != pct) {
                lastAlertLevel = pct
                notifyAlert("Battery low ($pct%)", "Connect charger soon.")
            }
        }
    }

    private fun notifyAlert(title: String, body: String) {
        ensureChannels(this)
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val n = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        nm.notify(301, n)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(203, buildServiceNotification(this, "SlimDroid Battery Alert", "Monitoring charge thresholds"))
        isRunning = true
        registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(receiver) }
        isRunning = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
    }
}

class LiveActivityService : Service() {
    private var windowManager: WindowManager? = null
    private var overlayView: TextView? = null
    private var lastComponent: String = ""
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile
    private var running = false
    private var worker: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(
            204,
            buildServiceNotification(
                this,
                AppLocaleManager.tr(this, "SlimDroid Actualizaciones en vivo", "SlimDroid Live Activity"),
                AppLocaleManager.tr(this, "Mostrando actividad activa en primer plano", "Tracking foreground package & activity")
            )
        )
        isRunning = true

        if (overlayView == null && Settings.canDrawOverlays(this)) {
            val tv = TextView(this).apply {
                setTextColor(Color.WHITE)
                setBackgroundColor(0xD90F172A.toInt())
                setPadding(20, 10, 20, 10)
                textSize = 11f
                text = "Live Activity…"
                setOnClickListener {
                    if (lastComponent.isNotBlank()) {
                        val cm = getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("Activity", lastComponent))
                        Toast.makeText(
                            this@LiveActivityService,
                            AppLocaleManager.tr(this@LiveActivityService, "Copiado: $lastComponent", "Copied: $lastComponent"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = 72
            }
            windowManager = getSystemService(WindowManager::class.java)
            runCatching { windowManager?.addView(tv, params) }
            overlayView = tv
        }

        if (!running) {
            running = true
            worker = Thread {
                while (running) {
                    val snap = LiveActivityManager.queryCurrentActivity()
                    if (snap != null) {
                        lastComponent = snap.componentString
                        val shortCls = snap.className.substringAfterLast('.')
                        mainHandler.post {
                            overlayView?.text = "${snap.packageName}\n$shortCls"
                        }
                    }
                    try {
                        Thread.sleep(1200L)
                    } catch (_: InterruptedException) {
                        break
                    }
                }
            }.apply { isDaemon = true; start() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        worker?.interrupt()
        overlayView?.let { runCatching { windowManager?.removeView(it) } }
        overlayView = null
        isRunning = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            if (BatteryAlertPrefs.isEnabled(context)) {
                val svc = Intent(context, BatteryAlertService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(svc)
                } else {
                    context.startService(svc)
                }
            }
        }
    }
}
