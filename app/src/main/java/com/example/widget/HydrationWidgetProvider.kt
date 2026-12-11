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

class HydrationWidgetProvider : AppWidgetProvider() {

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
            val componentName = ComponentName(context, HydrationWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            for (id in appWidgetIds) {
                updateWidget(context, appWidgetManager, id)
            }
            HydrationBarWidgetProvider.updateAllWidgets(context)
            HydrationGaugeWidgetProvider.updateAllWidgets(context)
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_hydration)

            // Open app intent
            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_container, openAppPendingIntent)

            // Quick add 250mL intent
            val quickAddIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_QUICK_SIP
            }
            val quickAddPendingIntent = PendingIntent.getBroadcast(
                context,
                101,
                quickAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_quick_add_btn, quickAddPendingIntent)

            // Query current intake in background
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = AquaFlowApp.instance.repository
                    val profile = repo.getOrCreateProfile()
                    val todayLogs = repo.getTodayLogsSync(DateUtils.getTodayDateString())
                    val totalMl = todayLogs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
                    val targetMl = profile.dailyTargetMl
                    val percent = if (targetMl > 0) ((totalMl.toFloat() / targetMl) * 100).toInt().coerceIn(0, 100) else 0

                    views.setTextViewText(R.id.widget_progress_text, "$totalMl / $targetMl mL ($percent%)")
                    views.setProgressBar(R.id.widget_progress_bar, 100, percent, false)

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (_: Exception) {
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }
    }
}

// Extension to get sync logs safely for widget
private suspend fun com.example.data.repository.HydrationRepository.getTodayLogsSync(dateString: String) =
    AquaFlowApp.instance.database.waterLogDao().getLogsForDateSync(dateString)
