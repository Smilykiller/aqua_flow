package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.repository.HydrationRepository
import com.example.notification.WaterReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AquaFlowApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var repository: HydrationRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        database = AppDatabase.getDatabase(this)
        repository = HydrationRepository(
            userProfileDao = database.userProfileDao(),
            waterLogDao = database.waterLogDao(),
            symptomLogDao = database.symptomLogDao(),
            appointmentDao = database.appointmentDao(),
            customContainerDao = database.customContainerDao()
        )

        WaterReminderScheduler.createNotificationChannels(this)

        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                val profile = repository.getOrCreateProfile()
                WaterReminderScheduler.scheduleNextReminder(
                    this@AquaFlowApp,
                    wakeMinutes = profile.wakeTimeMinutes,
                    bedMinutes = profile.bedTimeMinutes,
                    intervalMinutes = profile.reminderIntervalMinutes
                )
            } catch (_: Exception) {}
        }
    }

    companion object {
        lateinit var instance: AquaFlowApp
            private set
        var lastReminderTriggerTimeMillis: Long = 0L
    }
}
