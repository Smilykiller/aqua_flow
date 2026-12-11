package com.example.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AquaFlowApp
import com.example.data.model.BeverageType
import com.example.notification.WaterReminderScheduler
import com.example.widget.HydrationWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_QUICK_SIP = "com.example.action.QUICK_SIP"
        const val ACTION_SNOOZE = "com.example.action.SNOOZE"
        const val ACTION_DISMISS = "com.example.action.DISMISS"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Dismiss reminder notification and stop tone & vibrator
        notificationManager.cancel(WaterReminderScheduler.NOTIFICATION_ID_REMINDER)
        com.example.util.AlarmToneManager.stopTone(context)

        val pendingResult = goAsync()

        when (intent?.action) {
            ACTION_QUICK_SIP -> {
                val amountMl = intent.getIntExtra("EXTRA_AMOUNT_ML", 250).coerceAtLeast(50)
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        AquaFlowApp.instance.repository.logWater(amountMl, BeverageType.WATER)
                        val isGoalCompleted = AquaFlowApp.instance.repository.isTodayGoalCompleted()
                        val profile = AquaFlowApp.instance.repository.getOrCreateProfile()
                        if (isGoalCompleted) {
                            WaterReminderScheduler.cancelTodayReminders(context)
                        }
                        WaterReminderScheduler.scheduleNextReminder(
                            context,
                            wakeMinutes = profile.wakeTimeMinutes,
                            bedMinutes = profile.bedTimeMinutes,
                            intervalMinutes = profile.reminderIntervalMinutes,
                            isGoalCompleted = isGoalCompleted
                        )
                        HydrationWidgetProvider.updateAllWidgets(context)
                    } catch (_: Exception) {
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_SNOOZE -> {
                val extraMinutes = intent.getIntExtra("EXTRA_SNOOZE_MINUTES", -1)
                if (extraMinutes > 0) {
                    WaterReminderScheduler.scheduleSnooze(context, snoozeMinutes = extraMinutes)
                    pendingResult.finish()
                } else {
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val profile = AquaFlowApp.instance.repository.getOrCreateProfile()
                            WaterReminderScheduler.scheduleSnooze(context, snoozeMinutes = profile.snoozeDurationMinutes)
                        } catch (_: Exception) {
                            WaterReminderScheduler.scheduleSnooze(context, snoozeMinutes = 10)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
            else -> {
                pendingResult.finish()
            }
        }
    }
}
