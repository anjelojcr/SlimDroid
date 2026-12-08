package dev.anjelojcr.slimdroid.service

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import android.widget.Toast
import dev.anjelojcr.slimdroid.MainActivity
import dev.anjelojcr.slimdroid.R
import dev.anjelojcr.slimdroid.core.AppLocaleManager
import dev.anjelojcr.slimdroid.shell.CommandExecutor
import dev.anjelojcr.slimdroid.tools.BatteryHealthManager
import dev.anjelojcr.slimdroid.tools.MaintenanceManager
import dev.anjelojcr.slimdroid.tools.SystemMetricsReader
import java.util.Locale
import kotlin.concurrent.thread

class SlimDroidWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH -> updateAll(context)
            ACTION_QUICK_CLEAN -> {
                val pending = goAsync()
                thread(name = "WidgetQuickClean", isDaemon = true) {
                    try {
                        CommandExecutor.init(context)
                        val res = MaintenanceManager.runQuickClean(context)
                        updateAll(context)
                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(
                                context,
                                AppLocaleManager.tr(
                                    context,
                                    "SlimDroid: ${res.closedAppsCount} apps cerradas · +${res.ramFreedMb} MB",
                                    "SlimDroid: ${res.closedAppsCount} apps closed · +${res.ramFreedMb} MB"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_QUICK_CLEAN = "dev.anjelojcr.slimdroid.widget.QUICK_CLEAN"
        const val ACTION_REFRESH = "dev.anjelojcr.slimdroid.widget.REFRESH"

        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(context, SlimDroidWidgetProvider::class.java))
            if (ids.isEmpty()) return
            for (id in ids) {
                updateWidget(context, mgr, id)
            }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val metrics = SystemMetricsReader.read(context)
            val bat = BatteryHealthManager.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_slimdroid)

            val ramLabel = AppLocaleManager.tr(
                context,
                "RAM ${metrics.availRamMb} MB libres / ${metrics.totalRamMb} MB",
                "RAM ${metrics.availRamMb} MB free / ${metrics.totalRamMb} MB"
            )
            views.setTextViewText(R.id.widget_ram, ramLabel)
            views.setTextViewText(
                R.id.widget_battery,
                String.format(Locale.US, "%d%% · %.0f°C", bat.levelPct, bat.tempCelsius)
            )
            views.setTextViewText(
                R.id.widget_btn_clean,
                AppLocaleManager.tr(context, "Limpieza rápida", "Quick Clean")
            )

            val openIntent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val openPi = PendingIntent.getActivity(
                context,
                widgetId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            val cleanIntent = Intent(context, SlimDroidWidgetProvider::class.java).apply { action = ACTION_QUICK_CLEAN }
            val cleanPi = PendingIntent.getBroadcast(
                context,
                1001,
                cleanIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_clean, cleanPi)

            val refreshIntent = Intent(context, SlimDroidWidgetProvider::class.java).apply { action = ACTION_REFRESH }
            val refreshPi = PendingIntent.getBroadcast(
                context,
                1002,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPi)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
