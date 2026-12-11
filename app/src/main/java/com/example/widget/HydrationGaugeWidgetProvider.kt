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

class HydrationGaugeWidgetProvider : AppWidgetProvider() {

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
            val componentName = ComponentName(context, HydrationGaugeWidgetProvider::class.java)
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
            val views = RemoteViews(context.packageName, R.layout.widget_hydration_gauge)

            // Open app on gauge tap
            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                300,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_gauge_container, openAppPendingIntent)

            // Quick add 250mL button
            val quickAddIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_QUICK_SIP
                putExtra("EXTRA_AMOUNT_ML", 250)
            }
            val quickAddPendingIntent = PendingIntent.getBroadcast(
                context,
                301,
                quickAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_gauge_quick_add_btn, quickAddPendingIntent)

            // Async data query
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = AquaFlowApp.instance.repository
                    val profile = repo.getOrCreateProfile()
                    val todayLogs = AquaFlowApp.instance.database.waterLogDao().getLogsForDateSync(DateUtils.getTodayDateString())
                    val totalMl = todayLogs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
                    val targetMl = profile.dailyTargetMl
                    val percent = if (targetMl > 0) ((totalMl.toFloat() / targetMl) * 100).toInt().coerceIn(0, 100) else 0

                    views.setTextViewText(R.id.widget_gauge_percent, "$percent%")
                    views.setTextViewText(R.id.widget_gauge_ml, "$totalMl / $targetMl mL")
                    views.setProgressBar(R.id.widget_gauge_progress, 100, percent, false)

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (_: Exception) {
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }
    }
}
