package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AquaFlowApp
import com.example.notification.WaterReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val profile = AquaFlowApp.instance.repository.getOrCreateProfile()
                    WaterReminderScheduler.scheduleNextReminder(
                        context,
                        wakeMinutes = profile.wakeTimeMinutes,
                        bedMinutes = profile.bedTimeMinutes,
                        intervalMinutes = profile.reminderIntervalMinutes
                    )
                } catch (_: Exception) {
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
