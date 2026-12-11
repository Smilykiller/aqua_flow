package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.AquaFlowApp
import com.example.MainActivity
import com.example.R
import com.example.receiver.NotificationActionReceiver
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HydrationBarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, HydrationBarWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            for (id in appWidgetIds) {
                updateWidget(context, appWidgetManager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_hydration_bar)

            // Open app on body tap
            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                200,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_bar_container, openAppPendingIntent)

            // +150 mL button
            val intent150 = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_QUICK_SIP
                putExtra("EXTRA_AMOUNT_ML", 150)
            }
            val pending150 = PendingIntent.getBroadcast(
                context,
                201,
                intent150,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_bar_btn_150, pending150)

            // +250 mL button
            val intent250 = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_QUICK_SIP
                putExtra("EXTRA_AMOUNT_ML", 250)
            }
            val pending250 = PendingIntent.getBroadcast(
                context,
                202,
                intent250,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_bar_btn_250, pending250)

            // +500 mL button
            val intent500 = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_QUICK_SIP
                putExtra("EXTRA_AMOUNT_ML", 500)
            }
            val pending500 = PendingIntent.getBroadcast(
                context,
                203,
                intent500,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_bar_btn_500, pending500)

            // Async data query
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = AquaFlowApp.instance.repository
                    val profile = repo.getOrCreateProfile()
                    val todayLogs = AquaFlowApp.instance.database.waterLogDao().getLogsForDateSync(DateUtils.getTodayDateString())
                    val totalMl = todayLogs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
                    val targetMl = profile.dailyTargetMl
                    val percent = if (targetMl > 0) ((totalMl.toFloat() / targetMl) * 100).toInt().coerceIn(0, 100) else 0

                    views.setTextViewText(R.id.widget_bar_progress_text, "$totalMl / $targetMl mL ($percent%)")
                    views.setProgressBar(R.id.widget_bar_progress_bar, 100, percent, false)

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (_: Exception) {
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }
    }
}
