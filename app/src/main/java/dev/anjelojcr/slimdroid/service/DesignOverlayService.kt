package dev.anjelojcr.slimdroid.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.tools.ColorFormatHelper
import dev.anjelojcr.slimdroid.tools.DesignOverlayPrefs
import kotlin.math.roundToInt

/**
 * Floating touch-through Grid Guides & Screen DP/PX Ruler overlay inspired by Dev Tools Pro.
 */
class DesignOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var gridView: DesignGridOverlayView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_UPDATE && gridView != null) {
            gridView?.reloadPrefs()
            return START_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(209, buildNotification())

        if (gridView == null) {
            val wm = getSystemService(WindowManager::class.java)
            windowManager = wm
            val v = DesignGridOverlayView(this)
            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
            }
            runCatching {
                wm?.addView(v, params)
                gridView = v
                isRunning = true
            }.onFailure {
                stopSelf()
            }
        } else {
            gridView?.reloadPrefs()
        }
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val chId = "droidforge_design_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(
                NotificationChannel(
                    chId,
                    AppLocaleManager.tr(this, "Guías de diseño y regla", "Design Grid & Ruler"),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        return NotificationCompat.Builder(this, chId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(AppLocaleManager.tr(this, "DroidForge · Guías de diseño", "DroidForge · Grid Guides"))
            .setContentText(
                AppLocaleManager.tr(
                    this,
                    "Cuadrícula ${DesignOverlayPrefs.getGridStepDp(this)}dp activa en pantalla",
                    "${DesignOverlayPrefs.getGridStepDp(this)}dp screen grid active"
                )
            )
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        isRunning = false
        gridView?.let { v -> runCatching { windowManager?.removeView(v) } }
        gridView = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_UPDATE = "dev.anjelojcr.slimdroid.DESIGN_OVERLAY_UPDATE"
        const val ACTION_STOP = "dev.anjelojcr.slimdroid.DESIGN_OVERLAY_STOP"

        @Volatile
        var isRunning: Boolean = false

        fun start(context: Context) {
            val intent = Intent(context, DesignOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun updateStyle(context: Context) {
            if (!isRunning) return
            val intent = Intent(context, DesignOverlayService::class.java).setAction(ACTION_UPDATE)
            context.startService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DesignOverlayService::class.java))
            isRunning = false
        }
    }
}

private class DesignGridOverlayView(context: Context) : View(context) {

    private var gridStepDp = 16
    private var showRulers = true
    private var showCrosshair = false
    private var baseColor = Color.parseColor("#38BDF8")
    private var opacity = 0.55f

    private val minorPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val majorPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rulerBgPaint = Paint()
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        reloadPrefs()
    }

    fun reloadPrefs() {
        gridStepDp = DesignOverlayPrefs.getGridStepDp(context)
        showRulers = DesignOverlayPrefs.isShowRulers(context)
        showCrosshair = DesignOverlayPrefs.isShowCrosshair(context)
        baseColor = ColorFormatHelper.parseHexColor(DesignOverlayPrefs.getColorHex(context))
            ?: Color.parseColor("#38BDF8")
        opacity = DesignOverlayPrefs.getOpacity(context)

        val d = resources.displayMetrics.density
        val r = Color.red(baseColor)
        val g = Color.green(baseColor)
        val b = Color.blue(baseColor)

        minorPaint.color = Color.argb((opacity * 115f).roundToInt().coerceIn(25, 220), r, g, b)
        minorPaint.strokeWidth = 1f * d

        majorPaint.color = Color.argb((opacity * 215f).roundToInt().coerceIn(60, 255), r, g, b)
        majorPaint.strokeWidth = 1.6f * d

        rulerBgPaint.color = Color.argb(150, 10, 15, 26)
        badgeBgPaint.color = Color.argb(190, 10, 15, 26)

        labelPaint.color = Color.WHITE
        labelPaint.textSize = 9.5f * d
        labelPaint.isFakeBoldText = true

        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val dm = resources.displayMetrics
        val d = dm.density
        val stepPx = (gridStepDp * d).coerceAtLeast(8f)
        val w = width.toFloat()
        val h = height.toFloat()

        // Vertical grid lines
        var i = 0
        var x = 0f
        while (x <= w) {
            val isMajor = (i % 4 == 0)
            canvas.drawLine(x, 0f, x, h, if (isMajor) majorPaint else minorPaint)
            x += stepPx
            i++
        }

        // Horizontal grid lines
        var j = 0
        var y = 0f
        while (y <= h) {
            val isMajor = (j % 4 == 0)
            canvas.drawLine(0f, y, w, y, if (isMajor) majorPaint else minorPaint)
            y += stepPx
            j++
        }

        // Optional center crosshair
        if (showCrosshair) {
            val cx = w * 0.5f
            val cy = h * 0.5f
            canvas.drawLine(cx, 0f, cx, h, majorPaint)
            canvas.drawLine(0f, cy, w, cy, majorPaint)
            canvas.drawCircle(cx, cy, 18f * d, majorPaint.apply { style = Paint.Style.STROKE })
            majorPaint.style = Paint.Style.FILL_AND_STROKE
        }

        // Top & left DP rulers
        if (showRulers) {
            val topY = 34f * d
            val rulerThick = 18f * d
            canvas.drawRect(0f, topY, w, topY + rulerThick, rulerBgPaint)
            canvas.drawRect(0f, topY, rulerThick + 12f * d, h, rulerBgPaint)

            var dpMark = 0
            var mx = 0f
            val labelEvery = if (gridStepDp < 16) 4 else 2
            var idx = 0
            while (mx < w) {
                val major = idx % labelEvery == 0
                val tickH = if (major) 9f * d else 4f * d
                canvas.drawLine(mx, topY + rulerThick - tickH, mx, topY + rulerThick, majorPaint)
                if (major && dpMark > 0) {
                    canvas.drawText("${dpMark}", mx + 2f * d, topY + 11f * d, labelPaint)
                }
                mx += stepPx
                dpMark += gridStepDp
                idx++
            }

            dpMark = 0
            var my = topY
            idx = 0
            while (my < h) {
                val major = idx % labelEvery == 0
                val tickW = if (major) 9f * d else 4f * d
                canvas.drawLine(rulerThick + 12f * d - tickW, my, rulerThick + 12f * d, my, majorPaint)
                if (major && dpMark > 0) {
                    canvas.drawText("${dpMark}", 2f * d, my + 10f * d, labelPaint)
                }
                my += stepPx
                dpMark += gridStepDp
                idx++
            }

            // Bottom-right dimension badge
            val badge = "${(w / d).roundToInt()}×${(h / d).roundToInt()}dp · ${width}×${height}px · ${gridStepDp}dp"
            val tw = labelPaint.measureText(badge)
            val bx = w - tw - 22f * d
            val by = h - 54f * d
            canvas.drawRoundRect(bx - 8f * d, by - 14f * d, bx + tw + 8f * d, by + 6f * d, 8f * d, 8f * d, badgeBgPaint)
            canvas.drawText(badge, bx, by, labelPaint)
        }
    }
}
