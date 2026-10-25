package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.example.AquaFlowApp
import com.example.R
import com.example.notification.WaterReminderScheduler
import com.example.util.AlarmToneManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WaterReminderReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_TEST_ALARM = "EXTRA_TEST_ALARM"
        private const val TAG = "WaterReminderReceiver"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val isTest = intent?.getBooleanExtra(EXTRA_TEST_ALARM, false) == true

        // Debounce to prevent simultaneous double-firing
        val now = System.currentTimeMillis()
        synchronized(AquaFlowApp) {
            if (!isTest && (now - AquaFlowApp.lastReminderTriggerTimeMillis < 25_000L)) {
                Log.d(TAG, "Debounce: Alarm triggered within 25s window, skipping duplicate to avoid double ring.")
                return
            }
            AquaFlowApp.lastReminderTriggerTimeMillis = now
        }

        val pendingResult = goAsync()
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "AquaFlow:AlarmWakeLock"
        )?.apply {
            try {
                acquire(10_000L) // 10 seconds max lock
            } catch (_: Exception) {}
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val profile = AquaFlowApp.instance.repository.getOrCreateProfile()

                // Check if user disabled the alarm system
                if (!isTest && !profile.remindersEnabled) {
                    Log.d(TAG, "Alarms and reminders are disabled in settings. Skipping alarm trigger.")
                    WaterReminderScheduler.cancelAllReminders(context)
                    return@launch
                }

                // Check if user has already completed today's hydration target
                val isGoalCompleted = AquaFlowApp.instance.repository.isTodayGoalCompleted()
                if (!isTest && isGoalCompleted) {
                    Log.d(TAG, "Today's hydration goal is already completed. Skipping alarm and setting for tomorrow.")
                    WaterReminderScheduler.cancelTodayReminders(context)
                    WaterReminderScheduler.scheduleNextReminder(
                        context,
                        wakeMinutes = profile.wakeTimeMinutes,
                        bedMinutes = profile.bedTimeMinutes,
                        intervalMinutes = profile.reminderIntervalMinutes,
                        isGoalCompleted = true
                    )
                    return@launch
                }

                // Start continuous alarm ringing (melody looping in normal mode + continuous repeating vibration)
                AlarmToneManager.startContinuousAlarm(
                    context = context,
                    toneName = profile.alertTone,
                    customNotesJson = profile.customAiToneNotesJson,
                    vibrateOnly = profile.vibrateOnly
                )

                val title = if (isTest) "AquaFlow Test Alarm" else context.getString(R.string.reminder_title)
                val body = if (isTest) "Alarm tone '${profile.alertTone}' triggered successfully!" else context.getString(R.string.reminder_body)

                // Show high-priority notification with customized snooze minutes & tone name
                WaterReminderScheduler.showReminderNotification(
                    context = context,
                    title = title,
                    body = body,
                    snoozeMinutes = profile.snoozeDurationMinutes,
                    toneName = profile.alertTone
                )

                // Directly launch the AlarmAlertActivity full screen popup
                try {
                    val alertActivityIntent = Intent(context, com.example.ui.screens.AlarmAlertActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("EXTRA_TONE_NAME", profile.alertTone)
                        putExtra("EXTRA_SNOOZE_MINUTES", profile.snoozeDurationMinutes)
                    }
                    context.startActivity(alertActivityIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Could not start AlarmAlertActivity directly from receiver", e)
                }

                // Reschedule next interval (unless this was a one-off test alarm)
                if (!isTest) {
                    WaterReminderScheduler.scheduleNextReminder(
                        context,
                        wakeMinutes = profile.wakeTimeMinutes,
                        bedMinutes = profile.bedTimeMinutes,
                        intervalMinutes = profile.reminderIntervalMinutes
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in WaterReminderReceiver", e)
            } finally {
                try {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                } catch (_: Exception) {}
                pendingResult.finish()
            }
        }
    }
}
