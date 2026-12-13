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
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.core.SystemSettingsManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.tools.AppFreezerManager
import dev.anjelojcr.slimdroid.tools.AutoForceStopManager
import dev.anjelojcr.slimdroid.tools.AutomationRuleManager
import dev.anjelojcr.slimdroid.tools.BatteryAlertPrefs
import dev.anjelojcr.slimdroid.tools.BootAutoStartPrefs
import dev.anjelojcr.slimdroid.tools.DeveloperOptionsManager
import dev.anjelojcr.slimdroid.tools.LiveActivityManager
import dev.anjelojcr.slimdroid.tools.MaintenanceManager
import dev.anjelojcr.slimdroid.tools.PerAppWidthManager
import dev.anjelojcr.slimdroid.tools.PermissionsManager
import dev.anjelojcr.slimdroid.tools.ProfileManager
import dev.anjelojcr.slimdroid.tools.RefreshRateManager
import dev.anjelojcr.slimdroid.tools.RuleTriggerType
import dev.anjelojcr.slimdroid.tools.ScheduledMaintenanceManager
import dev.anjelojcr.slimdroid.tools.ScheduledMaintenancePrefs
import dev.anjelojcr.slimdroid.tools.SystemMeterPrefs
import dev.anjelojcr.slimdroid.tools.SystemMeterReader
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.roundToInt

private const val CHANNEL_SERVICES = "slimdroid_services"
private const val CHANNEL_ALERTS = "slimdroid_alerts"

private fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SERVICES,
                AppLocaleManager.tr(context, "Servicios en segundo plano de DroidForge", "DroidForge Background Services"),
                NotificationManager.IMPORTANCE_LOW
            )
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALERTS,
                AppLocaleManager.tr(context, "Alertas de batería de DroidForge", "DroidForge Battery Alerts"),
                NotificationManager.IMPORTANCE_HIGH
            )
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
    @Volatile
    private var screenInteractive = true
    private var lastPkg: String? = null
    private var lastScreenOffCleanMs: Long = 0L
    private var lastLowBatFired = false
    private var lastChargingState = false
    private var worker: Thread? = null

    private val eventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val pct = if (lvl >= 0) (lvl * 100) / scale else -1
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
                    if (charging && !lastChargingState) {
                        lastChargingState = true
                        thread(isDaemon = true) {
                            AutomationRuleManager.evaluateAndExecute(this@ForegroundAppWatcherService, RuleTriggerType.CHARGING_CONNECTED)
                        }
                    } else if (!charging) {
                        lastChargingState = false
                    }
                    if (!charging && pct in 1..30 && !lastLowBatFired) {
                        lastLowBatFired = true
                        thread(isDaemon = true) {
                            AutomationRuleManager.evaluateAndExecute(this@ForegroundAppWatcherService, RuleTriggerType.BATTERY_LOW, pct.toString())
                        }
                    } else if (pct > 35 || charging) {
                        lastLowBatFired = false
                    }
                }
                Intent.ACTION_HEADSET_PLUG -> {
                    if (intent.getIntExtra("state", 0) == 1) {
                        thread(isDaemon = true) {
                            AutomationRuleManager.evaluateAndExecute(this@ForegroundAppWatcherService, RuleTriggerType.HEADSET_CONNECTED)
                        }
                    }
                }
                android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    thread(isDaemon = true) {
                        AutomationRuleManager.evaluateAndExecute(this@ForegroundAppWatcherService, RuleTriggerType.HEADSET_CONNECTED)
                    }
                }
                android.net.wifi.WifiManager.NETWORK_STATE_CHANGED_ACTION -> {
                    thread(isDaemon = true) {
                        val ssid = dev.anjelojcr.slimdroid.tools.WifiAnalyzerManager.readActiveConnection(this@ForegroundAppWatcherService)?.ssid.orEmpty()
                        if (ssid.isNotBlank() && ssid != "<unknown ssid>") {
                            AutomationRuleManager.evaluateAndExecute(this@ForegroundAppWatcherService, RuleTriggerType.WIFI_SSID, ssid)
                        }
                    }
                }
            }
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    if (ScheduledMaintenancePrefs.isCleanOnScreenOff(this@ForegroundAppWatcherService)) {
                        val now = System.currentTimeMillis()
                        if (now - lastScreenOffCleanMs > 180_000L) {
                            lastScreenOffCleanMs = now
                            thread(name = "ScreenOffClean", isDaemon = true) {
                                MaintenanceManager.runQuickClean(this@ForegroundAppWatcherService, refreshMedia = false)
                                ScheduledMaintenancePrefs.recordRun(this@ForegroundAppWatcherService)
                                SlimDroidWidgetProvider.updateAll(this@ForegroundAppWatcherService)
                            }
                        }
                    }
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenInteractive = true
                    worker?.interrupt()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(
            201,
            buildServiceNotification(
                this,
                AppLocaleManager.tr(this, "DroidForge Acciones Automáticas", "DroidForge Auto-Actions"),
                AppLocaleManager.tr(this, "Supervisando reglas por app (pausa al apagar pantalla)", "Watching per-app rules (pauses on screen off)")
            )
        )
        if (!running) {
            running = true
            isRunning = true
            val pm = getSystemService(PowerManager::class.java)
            screenInteractive = pm?.isInteractive ?: true
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            registerReceiver(screenReceiver, filter)
            val evtFilter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_HEADSET_PLUG)
                addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(android.net.wifi.WifiManager.NETWORK_STATE_CHANGED_ACTION)
            }
            runCatching { registerReceiver(eventReceiver, evtFilter) }
            worker = thread(name = "SlimDroidWatcher", isDaemon = true) { watchLoop() }
        }
        return START_STICKY
    }

    private fun watchLoop() {
        val pkgRegex = Regex("([a-zA-Z0-9._]+)/")
        while (running) {
            if (!screenInteractive) {
                try {
                    Thread.sleep(15_000L)
                } catch (_: InterruptedException) {
                    // Woke up on screen ON
                }
                continue
            }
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
            try {
                Thread.sleep(2500L)
            } catch (_: InterruptedException) {
                // Re-check immediately
            }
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

        // Auto-refreeze app launched via App Freezer shortcut or marked for auto-refreeze
        if (previousPkg != null &&
            (previousPkg in AppFreezerManager.getPendingRefreeze(this) ||
                previousPkg in AppFreezerManager.getAutoRefreezeSet(this))
        ) {
            AppFreezerManager.freeze(this, previousPkg)
        }

        // Auto-revoke dangerous permissions when app goes to background
        if (previousPkg != null && previousPkg in PermissionsManager.getAutoDisablePackages(this)) {
            PermissionsManager.listRuntimePermissions(this, previousPkg)
                .filter { it.granted }
                .forEach { perm ->
                    PermissionsManager.setPermission(this, previousPkg, perm.name, grant = false)
                }
        }

        // User-defined If-X-Then-Y Automation Rules on app launch
        AutomationRuleManager.evaluateAndExecute(this, RuleTriggerType.APP_OPENED, currentPkg)
    }

    override fun onDestroy() {
        running = false
        isRunning = false
        runCatching { unregisterReceiver(screenReceiver) }
        runCatching { unregisterReceiver(eventReceiver) }
        worker?.interrupt()
        worker = null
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
    private var layoutParams: WindowManager.LayoutParams? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var scheduler: ScheduledExecutorService? = null
    private var pollTask: ScheduledFuture<*>? = null

    private var frameCount = 0
    private var windowStartNs = 0L
    @Volatile
    private var measuredFps = 60
    @Volatile
    private var measuringFrames = false
    @Volatile
    private var screenInteractive = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    stopFrameSampling()
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    screenInteractive = true
                    startFrameSampling()
                }
            }
        }
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!measuringFrames || !screenInteractive) return
            if (windowStartNs == 0L) {
                windowStartNs = frameTimeNanos
                frameCount = 0
            } else {
                frameCount++
                val elapsed = frameTimeNanos - windowStartNs
                if (elapsed >= 1_000_000_000L) {
                    measuredFps = ((frameCount * 1_000_000_000.0) / elapsed).toInt().coerceIn(1, 240)
                    windowStartNs = frameTimeNanos
                    frameCount = 0
                }
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun startFrameSampling() {
        if (measuringFrames) return
        measuringFrames = true
        windowStartNs = 0L
        mainHandler.post {
            if (measuringFrames) {
                Choreographer.getInstance().postFrameCallback(frameCallback)
            }
        }
    }

    private fun stopFrameSampling() {
        measuringFrames = false
        mainHandler.post {
            runCatching { Choreographer.getInstance().removeFrameCallback(frameCallback) }
        }
    }

    private fun applyStyleAndLayout(updatePosition: Boolean = false) {
        val tv = overlayView ?: return
        val params = layoutParams ?: return
        val opacity = SystemMeterPrefs.getOpacity(this)
        val alphaBg = (opacity * 255f).roundToInt().coerceIn(80, 255)
        val textSp = SystemMeterPrefs.getTextSizeSp(this)
        val touchThrough = SystemMeterPrefs.isTouchThrough(this)

        val bg = GradientDrawable().apply {
            setColor(Color.argb(alphaBg, 12, 18, 28))
            cornerRadius = 24f
            setStroke(2, Color.argb((opacity * 120f).roundToInt().coerceIn(40, 140), 56, 189, 248))
        }
        tv.background = bg
        tv.textSize = textSp
        tv.alpha = (opacity + 0.12f).coerceAtMost(1f)

        params.flags = if (touchThrough) {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        } else {
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (updatePosition) {
            params.x = SystemMeterPrefs.getPosX(this)
            params.y = SystemMeterPrefs.getPosY(this)
        }
        runCatching { windowManager?.updateViewLayout(tv, params) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_UPDATE_STYLE && overlayView != null) {
            applyStyleAndLayout(updatePosition = intent.getBooleanExtra(EXTRA_RESET_POSITION, false))
            return START_STICKY
        }

        startForeground(
            202,
            buildServiceNotification(
                this,
                AppLocaleManager.tr(this, "DroidForge Medidor del sistema", "DroidForge System Meter"),
                AppLocaleManager.tr(this, "Superposición en tiempo real activa", "Live overlay active")
            )
        )
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (overlayView == null) {
            isRunning = true
            val pm = getSystemService(PowerManager::class.java)
            screenInteractive = pm?.isInteractive ?: true

            val tv = TextView(this).apply {
                setTextColor(Color.WHITE)
                setPadding(22, 12, 22, 12)
                typeface = android.graphics.Typeface.MONOSPACE
                text = "DroidForge Meter"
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
                gravity = Gravity.TOP or Gravity.START
                x = SystemMeterPrefs.getPosX(this@FpsOverlayService)
                y = SystemMeterPrefs.getPosY(this@FpsOverlayService)
            }
            var initialX = 0
            var initialY = 0
            var touchX = 0f
            var touchY = 0f
            tv.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - touchX).toInt()
                        params.y = initialY + (event.rawY - touchY).toInt()
                        runCatching { windowManager?.updateViewLayout(tv, params) }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        SystemMeterPrefs.savePosition(this@FpsOverlayService, params.x, params.y)
                        true
                    }
                    else -> false
                }
            }
            windowManager = getSystemService(WindowManager::class.java)
            overlayView = tv
            layoutParams = params
            runCatching { windowManager?.addView(tv, params) }
            applyStyleAndLayout(updatePosition = false)

            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            registerReceiver(screenReceiver, filter)

            if (screenInteractive) startFrameSampling()

            val exec = Executors.newSingleThreadScheduledExecutor { r ->
                Thread(r, "SlimDroidMeterPoll").apply { isDaemon = true }
            }
            scheduler = exec
            pollTask = exec.scheduleWithFixedDelay({
                if (!isRunning || !screenInteractive) return@scheduleWithFixedDelay
                runCatching {
                    val enabled = SystemMeterPrefs.getEnabledMetrics(this@FpsOverlayService)
                    val snap = SystemMeterReader.readAll(this@FpsOverlayService, measuredFps)
                    val lines = if (enabled.isEmpty()) {
                        listOf("SlimDroid Meter")
                    } else {
                        enabled.map { SystemMeterReader.formatOverlayTag(it, snap) }
                    }
                    val text = lines.chunked(2).joinToString("\n") { it.joinToString(" · ") }
                    mainHandler.post { overlayView?.text = text }
                }
            }, 0L, 1000L, TimeUnit.MILLISECONDS)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        stopFrameSampling()
        pollTask?.cancel(true)
        scheduler?.shutdownNow()
        scheduler = null
        pollTask = null
        runCatching { unregisterReceiver(screenReceiver) }
        overlayView?.let { runCatching { windowManager?.removeView(it) } }
        overlayView = null
        layoutParams = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_UPDATE_STYLE = "dev.anjelojcr.slimdroid.action.UPDATE_METER_STYLE"
        const val EXTRA_RESET_POSITION = "reset_position"

        @Volatile
        var isRunning: Boolean = false

        fun notifyStyleChanged(context: Context, resetPosition: Boolean = false) {
            if (!isRunning) return
            val i = Intent(context, FpsOverlayService::class.java).apply {
                action = ACTION_UPDATE_STYLE
                putExtra(EXTRA_RESET_POSITION, resetPosition)
            }
            runCatching { context.startService(i) }
        }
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
                notifyAlert(
                    AppLocaleManager.tr(context, "Batería al $pct%", "Battery reached $pct%"),
                    AppLocaleManager.tr(context, "Desconecta el cargador para cuidar la salud de la batería.", "Unplug charger to protect battery health.")
                )
            } else if (!charging && pct <= low && lastAlertLevel != pct) {
                lastAlertLevel = pct
                notifyAlert(
                    AppLocaleManager.tr(context, "Batería baja ($pct%)", "Battery low ($pct%)"),
                    AppLocaleManager.tr(context, "Conecta el cargador pronto.", "Connect charger soon.")
                )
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
        startForeground(
            203,
            buildServiceNotification(
                this,
                AppLocaleManager.tr(this, "SlimDroid Alertas de Batería", "SlimDroid Battery Alert"),
                AppLocaleManager.tr(this, "Supervisando límites de carga", "Monitoring charge thresholds")
            )
        )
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
            fun startFg(cls: Class<out Service>) {
                val svc = Intent(context, cls)
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(svc)
                    } else {
                        context.startService(svc)
                    }
                }
            }

            if (BatteryAlertPrefs.isEnabled(context)) startFg(BatteryAlertService::class.java)
            if (BootAutoStartPrefs.isAutoStartWatcher(context)) startFg(ForegroundAppWatcherService::class.java)
            if (BootAutoStartPrefs.isAutoStartOverlay(context) && Settings.canDrawOverlays(context)) {
                startFg(FpsOverlayService::class.java)
            }
            ScheduledMaintenanceManager.syncAlarm(context)
            SlimDroidWidgetProvider.updateAll(context)

            val bootProfileId = BootAutoStartPrefs.getBootProfileId(context)
            val reapplyHighVol = DeveloperOptionsManager.isHighVolumeBypassPersisted(context)
            if (bootProfileId != null || reapplyHighVol) {
                val pending = goAsync()
                thread(name = "BootProfileApply", isDaemon = true) {
                    try {
                        CommandExecutor.init(context)
                        if (reapplyHighVol) {
                            DeveloperOptionsManager.setHighVolumeWarningDisabled(context, true)
                        }
                        if (bootProfileId != null) {
                            val profile = ProfileManager.getAll(context).find { it.id == bootProfileId }
                            if (profile != null) ProfileManager.apply(context, profile)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}
