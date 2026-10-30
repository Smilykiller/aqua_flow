package com.example.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.AquaFlowApp
import com.example.MainActivity
import com.example.R
import com.example.receiver.NotificationActionReceiver
import com.example.receiver.WaterReminderReceiver
import com.example.ui.screens.AlarmAlertActivity
import com.example.worker.WaterReminderWorker
import java.util.Calendar
import java.util.concurrent.TimeUnit

object WaterReminderScheduler {
    private const val TAG = "WaterReminderScheduler"
    const val CHANNEL_REMINDERS = "aqua_reminders_channel_v5"
    const val CHANNEL_MILESTONES = "aqua_milestones_channel_v5"
    const val NOTIFICATION_ID_REMINDER = 1001
    const val NOTIFICATION_ID_MILESTONE = 1002

    val VIBRATION_PATTERN = longArrayOf(0, 400, 200, 400, 200, 600)

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Clean up legacy channels so OS doesn't replay cached alert sounds
            listOf("aqua_reminders_channel_v4", "aqua_reminders_channel_v3", "aqua_reminders_channel_v2", "aqua_reminders_channel").forEach { legacyId ->
                try { notificationManager.deleteNotificationChannel(legacyId) } catch (_: Exception) {}
            }

            // Hydration reminder channel with high priority and vibration.
            // Sound is explicitly null because AlarmToneManager handles pure PCM melody playback without system collision.
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
                setSound(null, null)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                enableLights(true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setBypassDnd(true)
                }
            }

            // Milestone channel
            val milestoneChannel = NotificationChannel(
                CHANNEL_MILESTONES,
                context.getString(R.string.notification_channel_milestones_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_milestones_desc)
                enableVibration(true)
            }

            notificationManager.createNotificationChannel(reminderChannel)
            notificationManager.createNotificationChannel(milestoneChannel)
        }
    }

    /**
     * Schedules power-efficient background tasks via WorkManager.
     * WorkManager leverages the Android OS JobScheduler without battery-draining continuous polling.
     */
    fun scheduleWorkManagerPeriodic(context: Context, intervalMinutes: Int) {
        try {
            val safeInterval = intervalMinutes.coerceAtLeast(15) // WorkManager periodic minimum is 15 minutes
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(false) // Trigger reliably even if battery is getting low
                .build()

            val periodicRequest = PeriodicWorkRequestBuilder<WaterReminderWorker>(
                safeInterval.toLong(),
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WaterReminderWorker.WORK_NAME_PERIODIC,
                ExistingPeriodicWorkPolicy.UPDATE,
                periodicRequest
            )
            Log.d(TAG, "WorkManager periodic hydration task scheduled every $safeInterval minutes.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule WorkManager periodic reminder", e)
        }
    }

    /**
     * Schedules a one-time delayed WorkManager task for snooze.
     */
    fun scheduleWorkManagerSnooze(context: Context, snoozeMinutes: Int) {
        try {
            val data = androidx.work.workDataOf("IS_SNOOZE" to true)
            val snoozeRequest = OneTimeWorkRequestBuilder<WaterReminderWorker>()
                .setInputData(data)
                .setInitialDelay(snoozeMinutes.toLong(), TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WaterReminderWorker.WORK_NAME_SNOOZE,
                ExistingWorkPolicy.REPLACE,
                snoozeRequest
            )
            Log.d(TAG, "WorkManager snooze scheduled in $snoozeMinutes minutes.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule WorkManager snooze", e)
        }
    }

    /**
     * Schedules a test WorkManager task for immediate/short verification.
     */
    fun scheduleWorkManagerTest(context: Context, delaySeconds: Int = 5) {
        try {
            val data = androidx.work.workDataOf("IS_TEST" to true)
            val testRequest = OneTimeWorkRequestBuilder<WaterReminderWorker>()
                .setInputData(data)
                .setInitialDelay(delaySeconds.toLong(), TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WaterReminderWorker.WORK_NAME_TEST,
                ExistingWorkPolicy.REPLACE,
                testRequest
            )
            Log.d(TAG, "WorkManager test task scheduled in $delaySeconds seconds.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule WorkManager test", e)
        }
    }

    fun scheduleExactOrAllowWhileIdle(
        alarmManager: AlarmManager,
        triggerTimeMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTimeMillis,
                pendingIntent
            )
        }
    }

    /**
     * Completely disables all hydration reminders and alarms across AlarmManager,
     * WorkManager, active notifications, audio tracks, and vibrators.
     */
    fun cancelAllReminders(context: Context) {
        try {
            // 1. Cancel AlarmManager pending intents
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, WaterReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)

            val testIntent = Intent(context, WaterReminderReceiver::class.java).apply {
                putExtra(WaterReminderReceiver.EXTRA_TEST_ALARM, true)
            }
            val testPendingIntent = PendingIntent.getBroadcast(
                context,
                999,
                testIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(testPendingIntent)

            // 2. Cancel WorkManager background workers
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(WaterReminderWorker.WORK_NAME_PERIODIC)
            workManager.cancelUniqueWork(WaterReminderWorker.WORK_NAME_SNOOZE)
            workManager.cancelUniqueWork(WaterReminderWorker.WORK_NAME_TEST)

            // 3. Dismiss any active reminder notifications
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(NOTIFICATION_ID_REMINDER)

            // 4. Halt any running tone and vibrator immediately
            com.example.util.AlarmToneManager.stopTone(context)
            Log.d(TAG, "cancelAllReminders: All scheduled alarms, workers, notifications, and audio tracks stopped.")
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling all reminders", e)
        }
    }

    /**
     * Cancels reminders for today once the user's hydration goal is completed,
     * immediately silencing any active ringing and dismissing the notification.
     */
    fun cancelTodayReminders(context: Context) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(NOTIFICATION_ID_REMINDER)
            com.example.util.AlarmToneManager.stopTone(context)
            Log.d(TAG, "cancelTodayReminders: Active reminder alert dismissed and muted.")
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling today reminders", e)
        }
    }

    /**
     * Primary scheduling orchestrator:
     * Dual-strategy utilizing both AlarmManager for pinpoint accuracy and
     * WorkManager for OS-level background survivability when app is swiped away.
     */
    suspend fun scheduleNextReminder(
        context: Context,
        wakeMinutes: Int,
        bedMinutes: Int,
        intervalMinutes: Int,
        isGoalCompleted: Boolean? = null
    ) {
        // First verify if master reminder switch is enabled
        val profile = try {
            AquaFlowApp.instance.repository.getOrCreateProfile()
        } catch (_: Exception) {
            null
        }

        if (profile != null && !profile.remindersEnabled) {
            Log.d(TAG, "Reminders are disabled in settings. Skipping scheduling.")
            cancelAllReminders(context)
            return
        }

        val safeInterval = intervalMinutes.coerceAtLeast(15)

        val goalCompleted = isGoalCompleted ?: try {
            AquaFlowApp.instance.repository.isTodayGoalCompleted()
        } catch (_: Exception) {
            false
        }

        // If goal is already achieved, cancel any lingering active notification/tone and skip today periodic worker
        if (goalCompleted) {
            cancelTodayReminders(context)
        } else {
            // 1. Enqueue WorkManager periodic background worker during active daytime
            scheduleWorkManagerPeriodic(context, safeInterval)
        }

        // 2. Schedule next exact AlarmManager trigger
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WaterReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        val nextTriggerCal = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val normalizedBed = if (bedMinutes <= wakeMinutes) bedMinutes + 24 * 60 else bedMinutes
        val normalizedCurrent = if (bedMinutes <= wakeMinutes && currentMinutes < wakeMinutes) currentMinutes + 24 * 60 else currentMinutes

        if (goalCompleted) {
            // Daily goal reached! Rest until tomorrow wake time. No alarms for the rest of today!
            nextTriggerCal.add(Calendar.DAY_OF_YEAR, 1)
            nextTriggerCal.set(Calendar.HOUR_OF_DAY, wakeMinutes / 60)
            nextTriggerCal.set(Calendar.MINUTE, wakeMinutes % 60)
            Log.d(TAG, "Daily goal reached! All remaining alerts today suppressed. Next reminder set for tomorrow at ${wakeMinutes / 60}:${wakeMinutes % 60}.")
        } else if (currentMinutes < wakeMinutes && (bedMinutes > wakeMinutes || currentMinutes >= bedMinutes)) {
            // Before wake time today (and not within active midnight-crossing hours) -> schedule at wake-up time today
            nextTriggerCal.set(Calendar.HOUR_OF_DAY, wakeMinutes / 60)
            nextTriggerCal.set(Calendar.MINUTE, wakeMinutes % 60)
        } else {
            val potentialNextMinutes = normalizedCurrent + safeInterval
            if (potentialNextMinutes >= normalizedBed) {
                // Next interval falls during bedtime / sleep -> schedule at wake-up time morning
                if (normalizedCurrent >= 24 * 60) {
                    // Already past midnight, so today's morning wake time is the target!
                    nextTriggerCal.set(Calendar.HOUR_OF_DAY, wakeMinutes / 60)
                    nextTriggerCal.set(Calendar.MINUTE, wakeMinutes % 60)
                } else {
                    nextTriggerCal.add(Calendar.DAY_OF_YEAR, 1)
                    nextTriggerCal.set(Calendar.HOUR_OF_DAY, wakeMinutes / 60)
                    nextTriggerCal.set(Calendar.MINUTE, wakeMinutes % 60)
                }
            } else {
                // Today during active wake hours
                nextTriggerCal.add(Calendar.MINUTE, safeInterval)
            }
        }

        // Safety check to ensure time is in the future
        if (nextTriggerCal.timeInMillis <= System.currentTimeMillis()) {
            nextTriggerCal.timeInMillis = System.currentTimeMillis() + 60_000L
        }

        scheduleExactOrAllowWhileIdle(alarmManager, nextTriggerCal.timeInMillis, pendingIntent)
    }

    fun scheduleSnooze(context: Context, snoozeMinutes: Int = 10) {
        // Enqueue via WorkManager for resilience
        scheduleWorkManagerSnooze(context, snoozeMinutes)

        // Enqueue via AlarmManager for instant precision
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WaterReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTime = System.currentTimeMillis() + (snoozeMinutes * 60 * 1000L)
        scheduleExactOrAllowWhileIdle(alarmManager, triggerTime, pendingIntent)
    }

    fun scheduleTestAlarm(context: Context, delaySeconds: Int = 5) {
        // Enqueue AlarmManager test only (avoid dual-triggering with WorkManager to prevent echoing/double ringing)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WaterReminderReceiver::class.java).apply {
            putExtra(WaterReminderReceiver.EXTRA_TEST_ALARM, true)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTime = System.currentTimeMillis() + (delaySeconds * 1000L)
        scheduleExactOrAllowWhileIdle(alarmManager, triggerTime, pendingIntent)
        Log.d(TAG, "Test alarm scheduled via AlarmManager in $delaySeconds seconds.")
    }

    fun triggerHapticAlarm(context: Context) {
        com.example.util.AlarmToneManager.startRepeatingVibration(context)
    }

    fun showReminderNotification(
        context: Context,
        title: String? = null,
        body: String? = null,
        snoozeMinutes: Int = 10,
        toneName: String? = null
    ) {
        createNotificationChannels(context)
        triggerHapticAlarm(context)

        // Alarm alert activity intent for full-screen / heads-up popup
        val alertIntent = Intent(context, AlarmAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_SNOOZE_MINUTES", snoozeMinutes)
            if (toneName != null) putExtra("EXTRA_TONE_NAME", toneName)
        }
        val alertPendingIntent = PendingIntent.getActivity(
            context,
            15,
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Open app intent
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Quick sip intent
        val quickSipIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_QUICK_SIP
        }
        val quickSipPendingIntent = PendingIntent.getBroadcast(
            context,
            11,
            quickSipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Snooze intent
        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SNOOZE
            putExtra("EXTRA_SNOOZE_MINUTES", snoozeMinutes)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            12,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss intent (for both action button and notification swipe-away)
        val dismissIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_DISMISS
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            13,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title ?: context.getString(R.string.reminder_title))
            .setContentText(body ?: context.getString(R.string.reminder_body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setVibrate(VIBRATION_PATTERN)
            .setContentIntent(alertPendingIntent)
            .setFullScreenIntent(alertPendingIntent, true)
            .setDeleteIntent(dismissPendingIntent)
            .addAction(R.drawable.ic_launcher_foreground, context.getString(R.string.action_quick_sip), quickSipPendingIntent)
            .addAction(R.drawable.ic_launcher_foreground, "Snooze ${snoozeMinutes}m", snoozePendingIntent)
            .addAction(R.drawable.ic_launcher_foreground, "Dismiss", dismissPendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_REMINDER, builder.build())
        } catch (_: SecurityException) {
            // Notification permission might be pending
        }
    }

    fun showMilestoneNotification(context: Context, percent: Int) {
        createNotificationChannels(context)

        val message = if (percent >= 100) {
            context.getString(R.string.milestone_completed)
        } else {
            context.getString(R.string.milestone_halfway)
        }

        val openIntent = Intent(context, MainActivity::class.java)
        val openPendingIntent = PendingIntent.getActivity(
            context,
            20,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_MILESTONES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.milestone_title))
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_MILESTONE, builder.build())
        } catch (_: SecurityException) {
            // Notification permission pending
        }
    }
}
