package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.AquaFlowApp
import com.example.notification.WaterReminderScheduler
import com.example.util.AlarmToneManager
import java.util.Calendar

/**
 * Energy-efficient background worker using Android Jetpack WorkManager.
 * Schedules periodic hydration reminders that trigger reliably even when
 * the application is swiped away, stopped, or the device is in low-power Doze.
 *
 * Designed for ultra-low battery consumption:
 * - No network usage
 * - No continuous polling or wakelocks
 * - Wakes up for less than 1 second to dispatch notification and sound
 * - Respects sleep intervals (sleep hours do not trigger notifications or vibration)
 */
class WaterReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val now = System.currentTimeMillis()
            synchronized(AquaFlowApp) {
                if (now - AquaFlowApp.lastReminderTriggerTimeMillis < 25_000L) {
                    Log.d(TAG, "Debounce: Alarm already triggered within 25s window. Skipping duplicate in worker.")
                    return Result.success()
                }
                AquaFlowApp.lastReminderTriggerTimeMillis = now
            }

            val profile = AquaFlowApp.instance.repository.getOrCreateProfile()

            // If reminders are turned off in settings, skip
            if (!profile.remindersEnabled) {
                Log.d(TAG, "Reminders are turned off in settings. Worker skipping reminder.")
                return Result.success()
            }

            // Check if goal is already completed
            val isGoalCompleted = AquaFlowApp.instance.repository.isTodayGoalCompleted()
            if (isGoalCompleted) {
                Log.d(TAG, "Today's hydration goal is already completed. Worker skipping reminder.")
                return Result.success()
            }

            val isSnooze = inputData.getBoolean("IS_SNOOZE", false)
            val isTest = inputData.getBoolean("IS_TEST", false)

            // Periodic work serves as a reliable Doze watchdog to ensure AlarmManager hasn't been dropped
            if (!isSnooze && !isTest) {
                Log.d(TAG, "Periodic watchdog: validating AlarmManager exact schedule.")
                WaterReminderScheduler.scheduleNextReminder(
                    context = applicationContext,
                    wakeMinutes = profile.wakeTimeMinutes,
                    bedMinutes = profile.bedTimeMinutes,
                    intervalMinutes = profile.reminderIntervalMinutes
                )
                return Result.success()
            }

            val cal = Calendar.getInstance()
            val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

            // Sleep Protection & Battery Conservation:
            // Do not disturb during user's designated sleep window
            val isAwake = if (profile.wakeTimeMinutes <= profile.bedTimeMinutes) {
                currentMinutes in profile.wakeTimeMinutes until profile.bedTimeMinutes
            } else {
                // Crosses midnight (e.g., wake at 07:00, bed at 01:00)
                currentMinutes >= profile.wakeTimeMinutes || currentMinutes < profile.bedTimeMinutes
            }

            if (!isAwake) {
                Log.d(TAG, "Current time $currentMinutes is within sleep window; skipping alert to save battery.")
                return Result.success()
            }

            // Start continuous alarm ringing (looping melody + continuous repeating vibration)
            AlarmToneManager.startContinuousAlarm(
                context = applicationContext,
                toneName = profile.alertTone,
                customNotesJson = profile.customAiToneNotesJson,
                vibrateOnly = profile.vibrateOnly
            )

            // Deliver notification with snooze, quick sip, and dismiss actions
            WaterReminderScheduler.showReminderNotification(
                context = applicationContext,
                title = "AquaFlow Hydration Alert",
                body = "Time to drink a fresh glass of water to stay hydrated!",
                snoozeMinutes = profile.snoozeDurationMinutes,
                toneName = profile.alertTone
            )

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Error executing background hydration work", e)
            Result.success() // Do not aggressively retry to prevent battery drain
        }
    }

    companion object {
        const val TAG = "WaterReminderWorker"
        const val WORK_NAME_PERIODIC = "aquaflow_periodic_water_reminders"
        const val WORK_NAME_SNOOZE = "aquaflow_snooze_water_reminder"
        const val WORK_NAME_TEST = "aquaflow_test_water_reminder"
    }
}
