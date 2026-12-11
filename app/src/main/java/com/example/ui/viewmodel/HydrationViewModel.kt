package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AquaFlowApp
import com.example.data.model.Appointment
import com.example.data.model.BeverageType
import com.example.data.model.CustomContainer
import com.example.data.model.PendingTask
import com.example.data.model.SymptomLog
import com.example.data.model.TaskCategory
import com.example.data.model.Trimester
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.repository.HydrationRepository
import com.example.health.HealthConnectManager
import com.example.notification.WaterReminderScheduler
import com.example.ui.navigation.NavTab
import com.example.ui.theme.AppThemeMode
import com.example.util.AlarmToneManager
import com.example.util.AudioFeedbackHelper
import com.example.util.DateUtils
import com.example.util.ExportHelper
import com.example.util.GeneratedAiTone
import com.example.util.HydrationCalculator
import com.example.widget.HydrationWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class HydrationUiState(
    val profile: UserProfile = UserProfile(),
    val todayLogs: List<WaterLog> = emptyList(),
    val todayTotalMl: Int = 0,
    val completionPercent: Float = 0f,
    val remainingMl: Int = 2500,
    val dailySipsCount: Int = 125,
    val sipsRemaining: Int = 125,
    val nextReminderTime: String = "In 45 mins",
    val pendingTasks: List<PendingTask> = emptyList(),
    val symptoms: List<SymptomLog> = emptyList(),
    val appointments: List<Appointment> = emptyList(),
    val weeklySummaries: List<ExportHelper.DaySummary> = emptyList(),
    val monthlySummaries: List<ExportHelper.DaySummary> = emptyList(),
    val currentTab: NavTab = NavTab.DASHBOARD,
    val celebratedMilestone: Int? = null,
    val isUserGuideVisible: Boolean = false,
    val isDisclaimerVisible: Boolean = false,
    val activeThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dailyStreak: Int = 0,
    val heatmapYear: Int = DateUtils.getCurrentYear(),
    val heatmapMonthIndex: Int = DateUtils.getCurrentMonthIndex(),
    val selectedHeatmapDate: String = DateUtils.getTodayDateString(),
    val heatmapMonthSummaries: List<ExportHelper.DaySummary> = emptyList(),
    val heatmapSelectedDayLogs: List<WaterLog> = emptyList(),
    val isGeneratingAiTone: Boolean = false,
    val generatedTonePreview: GeneratedAiTone? = null,
    val previewingTone: String? = null,
    val containers: List<CustomContainer> = emptyList(),
    val adviceTipIndex: Int = 0,
    val isHealthConnectAvailable: Boolean = false,
    val isHealthConnectConnected: Boolean = false
)

class HydrationViewModel(
    private val repository: HydrationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HydrationUiState())
    val uiState: StateFlow<HydrationUiState> = _uiState.asStateFlow()

    init {
        // Initialize and listen to reactive room flows
        viewModelScope.launch {
            val profile = repository.getOrCreateProfile()
            WaterReminderScheduler.scheduleNextReminder(
                context = AquaFlowApp.instance,
                wakeMinutes = profile.wakeTimeMinutes,
                bedMinutes = profile.bedTimeMinutes,
                intervalMinutes = profile.reminderIntervalMinutes
            )
            checkHealthConnectStatus(AquaFlowApp.instance)
        }

        viewModelScope.launch {
            combine(
                repository.userProfile,
                repository.getTodayLogs(),
                repository.allSymptoms,
                repository.allAppointments,
                repository.allContainers
            ) { profileOrNull, todayLogs, symptoms, appointments, containers ->
                val profile = profileOrNull ?: UserProfile()
                val todayTotal = todayLogs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
                val target = profile.dailyTargetMl.coerceAtLeast(500)
                val percent = (todayTotal.toFloat() / target).coerceAtLeast(0f)
                val remaining = (target - todayTotal).coerceAtLeast(0)
                val totalSips = HydrationCalculator.calculateDailySips(target)
                val sipsLeft = (remaining / HydrationCalculator.STANDARD_SIP_ML).toInt()

                // Calculate next reminder display (respecting goal completion)
                val isGoalMet = target > 0 && todayTotal >= target
                val nextReminderStr = computeNextReminderLabel(profile, isGoalMet)

                // Build pending tasks
                val tasks = mutableListOf<PendingTask>()
                if (todayTotal < target) {
                    tasks.add(
                        PendingTask(
                            id = "task_hydrate",
                            title = "Drink Next Glass",
                            subtitle = "${(remaining.coerceAtMost(300))} mL to stay on schedule",
                            category = TaskCategory.HYDRATION,
                            timeLabel = nextReminderStr
                        )
                    )
                }
                if (profile.isPregnant) {
                    tasks.add(
                        PendingTask(
                            id = "task_symptom",
                            title = "Daily Maternal Wellness Check",
                            subtitle = "Log any nausea, cramps, or fatigue",
                            category = TaskCategory.WELLNESS,
                            timeLabel = "Daily"
                        )
                    )
                }
                appointments.filter { !it.isCompleted }.take(2).forEach { appt ->
                    tasks.add(
                        PendingTask(
                            id = "appt_${appt.id}",
                            title = appt.title,
                            subtitle = "${appt.doctorOrClinic} • ${appt.dateString}",
                            category = TaskCategory.APPOINTMENT,
                            timeLabel = appt.timeString
                        )
                    )
                }
                if (profile.wearableSyncEnabled) {
                    tasks.add(
                        PendingTask(
                            id = "task_sync",
                            title = "Wearable Health Active",
                            subtitle = "${profile.wearableSteps} steps synced",
                            category = TaskCategory.WEARABLE_SYNC,
                            timeLabel = "Live",
                            isDone = true
                        )
                    )
                }

                val themeEnum = when (profile.themeMode) {
                    "DARK" -> AppThemeMode.DARK
                    "LIGHT" -> AppThemeMode.LIGHT
                    "HIGH_CONTRAST" -> AppThemeMode.HIGH_CONTRAST
                    else -> AppThemeMode.SYSTEM
                }

                _uiState.value.copy(
                    profile = profile,
                    todayLogs = todayLogs,
                    todayTotalMl = todayTotal,
                    completionPercent = percent,
                    remainingMl = remaining,
                    dailySipsCount = totalSips,
                    sipsRemaining = sipsLeft,
                    nextReminderTime = nextReminderStr,
                    pendingTasks = tasks,
                    symptoms = symptoms,
                    appointments = appointments,
                    activeThemeMode = themeEnum,
                    containers = containers
                )
            }.collect { updatedState ->
                _uiState.value = updatedState
                refreshSummaries()
            }
        }
    }

    private fun computeNextReminderLabel(profile: UserProfile, isGoalMet: Boolean = false): String {
        if (!profile.remindersEnabled) {
            return "Alarms Disabled"
        }
        if (isGoalMet) {
            return "Goal Met! Tomorrow at ${DateUtils.formatMinutesToTime(profile.wakeTimeMinutes)}"
        }
        val cal = Calendar.getInstance()
        val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val wake = profile.wakeTimeMinutes
        val bed = profile.bedTimeMinutes
        val normalizedBed = if (bed <= wake) bed + 24 * 60 else bed
        val normalizedCurrent = if (bed <= wake && currentMinutes < wake) currentMinutes + 24 * 60 else currentMinutes

        val interval = profile.reminderIntervalMinutes.coerceIn(15, 360)
        var nextMinute = wake + interval
        var candidate: Int? = null

        while (nextMinute < normalizedBed) {
            if (nextMinute > normalizedCurrent) {
                candidate = nextMinute % (24 * 60)
                break
            }
            nextMinute += interval
        }

        return if (candidate != null) {
            DateUtils.formatMinutesToTime(candidate)
        } else {
            "Tomorrow at ${DateUtils.formatMinutesToTime(profile.wakeTimeMinutes)}"
        }
    }

    private fun calculateStreak(summaries: List<ExportHelper.DaySummary>): Int {
        if (summaries.isEmpty()) return 0
        var streak = 0
        val reversed = summaries.reversed()
        val today = reversed.firstOrNull()
        val isTodayMet = today != null && today.targetMl > 0 && today.totalMl >= today.targetMl

        val startIndex = if (isTodayMet) 0 else 1
        for (i in startIndex until reversed.size) {
            val day = reversed[i]
            if (day.targetMl > 0 && day.totalMl >= day.targetMl) {
                streak++
            } else {
                break
            }
        }
        return streak
    }

    fun refreshSummaries() {
        viewModelScope.launch {
            val weekly = repository.getDaySummaries(7)
            val monthly = repository.getDaySummaries(30)
            val streak = calculateStreak(monthly)
            val heatmapSummaries = repository.getMonthSummaries(
                _uiState.value.heatmapYear,
                _uiState.value.heatmapMonthIndex
            )
            val selectedDateLogs = repository.getLogsForDateSync(_uiState.value.selectedHeatmapDate)

            _uiState.value = _uiState.value.copy(
                weeklySummaries = weekly,
                monthlySummaries = monthly,
                dailyStreak = streak,
                heatmapMonthSummaries = heatmapSummaries,
                heatmapSelectedDayLogs = selectedDateLogs
            )
        }
    }

    fun previousHeatmapMonth() {
        val currentYear = _uiState.value.heatmapYear
        val currentMonth = _uiState.value.heatmapMonthIndex
        val (newYear, newMonth) = if (currentMonth == 0) {
            Pair(currentYear - 1, 11)
        } else {
            Pair(currentYear, currentMonth - 1)
        }
        val newSelectedDate = DateUtils.buildDateString(newYear, newMonth, 1)
        _uiState.value = _uiState.value.copy(
            heatmapYear = newYear,
            heatmapMonthIndex = newMonth,
            selectedHeatmapDate = newSelectedDate
        )
        refreshSummaries()
    }

    fun nextHeatmapMonth() {
        val currentYear = _uiState.value.heatmapYear
        val currentMonth = _uiState.value.heatmapMonthIndex
        val (newYear, newMonth) = if (currentMonth == 11) {
            Pair(currentYear + 1, 0)
        } else {
            Pair(currentYear, currentMonth + 1)
        }
        val newSelectedDate = DateUtils.buildDateString(newYear, newMonth, 1)
        _uiState.value = _uiState.value.copy(
            heatmapYear = newYear,
            heatmapMonthIndex = newMonth,
            selectedHeatmapDate = newSelectedDate
        )
        refreshSummaries()
    }

    fun resetHeatmapToCurrentMonth() {
        val curYear = DateUtils.getCurrentYear()
        val curMonth = DateUtils.getCurrentMonthIndex()
        val today = DateUtils.getTodayDateString()
        _uiState.value = _uiState.value.copy(
            heatmapYear = curYear,
            heatmapMonthIndex = curMonth,
            selectedHeatmapDate = today
        )
        refreshSummaries()
    }

    fun selectHeatmapDate(dateString: String) {
        viewModelScope.launch {
            val logs = repository.getLogsForDateSync(dateString)
            _uiState.value = _uiState.value.copy(
                selectedHeatmapDate = dateString,
                heatmapSelectedDayLogs = logs
            )
        }
    }

    fun logWaterForDate(
        dateString: String,
        amountMl: Int,
        beverageType: BeverageType = BeverageType.WATER,
        context: Context? = null
    ) {
        viewModelScope.launch {
            if (context != null) {
                AudioFeedbackHelper.playWaterDropSound(context)
            }
            repository.logWaterForDate(dateString, amountMl, beverageType)
            refreshSummaries()
            if (context != null) {
                HydrationWidgetProvider.updateAllWidgets(context)
            }
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.value = _uiState.value.copy(currentTab = tab)
    }

    fun logWater(amountMl: Int, beverageType: BeverageType = BeverageType.WATER, context: Context? = null) {
        viewModelScope.launch {
            // Immediately stop any active ringing alarm tone and dismiss notification when user drinks
            AlarmToneManager.stopTone(context)
            if (context != null) {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                notificationManager?.cancel(WaterReminderScheduler.NOTIFICATION_ID_REMINDER)
                AudioFeedbackHelper.playWaterDropSound(context)
            }

            val previousTotal = _uiState.value.todayTotalMl
            val target = _uiState.value.profile.dailyTargetMl
            repository.logWater(amountMl, beverageType)

            val newTotal = previousTotal + (amountMl * beverageType.hydrationFactor).toInt()
            // Check milestones
            if (target > 0) {
                if (previousTotal < target * 0.5f && newTotal >= target * 0.5f) {
                    _uiState.value = _uiState.value.copy(celebratedMilestone = 50)
                    if (context != null) {
                        AudioFeedbackHelper.playChimeSound(context)
                        WaterReminderScheduler.showMilestoneNotification(context, 50)
                    }
                } else if (previousTotal < target && newTotal >= target) {
                    _uiState.value = _uiState.value.copy(celebratedMilestone = 100)
                    if (context != null) {
                        AudioFeedbackHelper.playChimeSound(context)
                        WaterReminderScheduler.showMilestoneNotification(context, 100)
                    }
                }

                // If daily target is achieved or surpassed:
                // 1. Immediately silence and dismiss any reminder notification
                // 2. Advance next reminder schedule strictly to tomorrow morning (no alarms for rest of today!)
                if (newTotal >= target) {
                    val p = _uiState.value.profile
                    val ctx = context ?: AquaFlowApp.instance
                    WaterReminderScheduler.cancelTodayReminders(ctx)
                    WaterReminderScheduler.scheduleNextReminder(
                        context = ctx,
                        wakeMinutes = p.wakeTimeMinutes,
                        bedMinutes = p.bedTimeMinutes,
                        intervalMinutes = p.reminderIntervalMinutes,
                        isGoalCompleted = true
                    )
                }
            }

            refreshSummaries()

            if (context != null) {
                HydrationWidgetProvider.updateAllWidgets(context)
            }
        }
    }

    fun setRemindersEnabled(enabled: Boolean, context: Context? = null) {
        viewModelScope.launch {
            val updated = _uiState.value.profile.copy(remindersEnabled = enabled)
            repository.saveProfile(updated)
            val ctx = context ?: AquaFlowApp.instance
            if (!enabled) {
                WaterReminderScheduler.cancelAllReminders(ctx)
            } else {
                WaterReminderScheduler.scheduleNextReminder(
                    context = ctx,
                    wakeMinutes = updated.wakeTimeMinutes,
                    bedMinutes = updated.bedTimeMinutes,
                    intervalMinutes = updated.reminderIntervalMinutes
                )
            }
            HydrationWidgetProvider.updateAllWidgets(ctx)
        }
    }

    fun deleteWaterLog(id: Long, context: Context? = null) {
        viewModelScope.launch {
            repository.deleteWaterLog(id)
            val profile = _uiState.value.profile
            val isGoalCompleted = repository.isTodayGoalCompleted()
            val ctx = context ?: AquaFlowApp.instance
            if (profile.remindersEnabled) {
                WaterReminderScheduler.scheduleNextReminder(
                    context = ctx,
                    wakeMinutes = profile.wakeTimeMinutes,
                    bedMinutes = profile.bedTimeMinutes,
                    intervalMinutes = profile.reminderIntervalMinutes,
                    isGoalCompleted = isGoalCompleted
                )
            }
            refreshSummaries()
            HydrationWidgetProvider.updateAllWidgets(ctx)
        }
    }

    fun saveProfile(profile: UserProfile, context: Context? = null) {
        viewModelScope.launch {
            repository.saveProfile(profile)
            val ctx = context ?: AquaFlowApp.instance
            if (profile.remindersEnabled) {
                WaterReminderScheduler.scheduleNextReminder(
                    ctx,
                    profile.wakeTimeMinutes,
                    profile.bedTimeMinutes,
                    profile.reminderIntervalMinutes
                )
            } else {
                WaterReminderScheduler.cancelAllReminders(ctx)
            }
            HydrationWidgetProvider.updateAllWidgets(ctx)
        }
    }

    fun completeOnboarding(profile: UserProfile, context: Context? = null) {
        if (context != null) {
            try {
                context.getSharedPreferences("aquaflow_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("has_completed_onboarding", true)
                    .apply()
            } catch (_: Exception) {}
        }
        viewModelScope.launch {
            val completedProfile = profile.copy(isOnboardingCompleted = true)
            repository.saveProfile(completedProfile)
            if (context != null) {
                if (completedProfile.remindersEnabled) {
                    WaterReminderScheduler.scheduleNextReminder(
                        context,
                        completedProfile.wakeTimeMinutes,
                        completedProfile.bedTimeMinutes,
                        completedProfile.reminderIntervalMinutes
                    )
                }
                HydrationWidgetProvider.updateAllWidgets(context)
            }
        }
    }

    fun logSymptom(name: String, severity: Int, notes: String) {
        viewModelScope.launch {
            repository.logSymptom(name, severity, notes)
        }
    }

    fun deleteSymptom(id: Long) {
        viewModelScope.launch {
            repository.deleteSymptom(id)
        }
    }

    fun addAppointment(title: String, clinic: String, date: String, time: String, notes: String) {
        viewModelScope.launch {
            repository.addAppointment(title, clinic, date, time, notes)
        }
    }

    fun toggleAppointment(id: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleAppointmentCompleted(id, completed)
        }
    }

    fun deleteAppointment(id: Long) {
        viewModelScope.launch {
            repository.deleteAppointment(id)
        }
    }

    fun setWearableSync(enabled: Boolean, simulatedSteps: Int = 8450) {
        viewModelScope.launch {
            repository.updateWearableSync(enabled, simulatedSteps)
        }
    }

    fun testAlarmNotification(context: Context) {
        val profile = _uiState.value.profile
        AlarmToneManager.startContinuousAlarm(
            context = context,
            toneName = profile.alertTone,
            customNotesJson = profile.customAiToneNotesJson,
            vibrateOnly = profile.vibrateOnly
        )
        WaterReminderScheduler.showReminderNotification(
            context,
            "AquaFlow Test Alarm",
            "Here is your test alarm! Alert tone: ${profile.alertTone}",
            snoozeMinutes = profile.snoozeDurationMinutes,
            toneName = profile.alertTone
        )
    }

    fun scheduleTestAlarm(context: Context, delaySeconds: Int = 5) {
        WaterReminderScheduler.scheduleTestAlarm(context, delaySeconds)
    }

    fun snoozeAlert(context: Context, minutes: Int? = null) {
        val snoozeTime = minutes ?: _uiState.value.profile.snoozeDurationMinutes
        WaterReminderScheduler.scheduleSnooze(context, snoozeTime)
    }

    fun previewTone(context: Context, toneName: String, customNotesJson: String? = null) {
        _uiState.value = _uiState.value.copy(previewingTone = toneName)
        AlarmToneManager.previewTone(context, toneName, customNotesJson) {
            _uiState.value = _uiState.value.copy(previewingTone = null)
        }
    }

    fun stopTonePreview() {
        AlarmToneManager.stopTone()
        _uiState.value = _uiState.value.copy(previewingTone = null)
    }

    fun generateAiTone(prompt: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isGeneratingAiTone = true)
            val result = AlarmToneManager.generateToneWithGemini(prompt)
            val tone = result.getOrNull()
            _uiState.value = _uiState.value.copy(
                isGeneratingAiTone = false,
                generatedTonePreview = tone
            )
        }
    }

    fun clearGeneratedTonePreview() {
        stopTonePreview()
        _uiState.value = _uiState.value.copy(generatedTonePreview = null)
    }

    fun setAlarmTone(toneName: String, customNotesJson: String = "", context: Context? = null) {
        val updated = _uiState.value.profile.copy(
            alertTone = toneName,
            customAiToneNotesJson = customNotesJson
        )
        saveProfile(updated, context)
    }

    fun setSnoozeDuration(minutes: Int, context: Context? = null) {
        val updated = _uiState.value.profile.copy(snoozeDurationMinutes = minutes)
        saveProfile(updated, context)
    }

    fun setPregnancyMode(isPregnant: Boolean, trimester: Trimester = _uiState.value.profile.trimester, context: Context? = null) {
        val currentProfile = _uiState.value.profile
        val updated = currentProfile.copy(
            isPregnant = isPregnant,
            trimester = trimester
        )
        saveProfile(updated, context)
    }

    fun setTrimester(trimester: Trimester, context: Context? = null) {
        val currentProfile = _uiState.value.profile
        val updated = currentProfile.copy(
            isPregnant = true,
            trimester = trimester
        )
        saveProfile(updated, context)
    }

    fun setReminderFrequency(
        frequencyType: String,
        intervalMinutes: Int,
        splitCount: Int = _uiState.value.profile.customSplitCount,
        context: Context? = null
    ) {
        val updated = _uiState.value.profile.copy(
            reminderFrequencyType = frequencyType,
            reminderIntervalMinutes = intervalMinutes,
            customSplitCount = splitCount
        )
        saveProfile(updated, context)
    }

    fun exportWeeklyReport(context: Context, isCsv: Boolean) {
        viewModelScope.launch {
            val summaries = _uiState.value.weeklySummaries
            val profile = _uiState.value.profile
            if (isCsv) {
                val dates = summaries.map { it.dateString }
                val logs = mutableListOf<WaterLog>()
                for (date in dates) {
                    logs.addAll(repository.getLogsForDateSync(date))
                }
                val csv = ExportHelper.generateCsv(
                    profile,
                    "Past 7 Days Weekly Report",
                    summaries,
                    logs
                )
                ExportHelper.shareReport(context, "AquaFlow_Weekly_Report.csv", csv, "text/csv")
            } else {
                val summary = ExportHelper.generateTextSummary(
                    profile,
                    "Past 7 Days Weekly Report",
                    summaries
                )
                ExportHelper.shareReport(context, "AquaFlow Weekly Summary", summary, "text/plain")
            }
        }
    }

    fun exportMonthlyReport(context: Context, isCsv: Boolean) {
        viewModelScope.launch {
            val summaries = _uiState.value.monthlySummaries
            val profile = _uiState.value.profile
            if (isCsv) {
                val dates = summaries.map { it.dateString }
                val logs = mutableListOf<WaterLog>()
                for (date in dates) {
                    logs.addAll(repository.getLogsForDateSync(date))
                }
                val csv = ExportHelper.generateCsv(
                    profile,
                    "Past 30 Days Monthly Report",
                    summaries,
                    logs
                )
                ExportHelper.shareReport(context, "AquaFlow_Monthly_Report.csv", csv, "text/csv")
            } else {
                val summary = ExportHelper.generateTextSummary(
                    profile,
                    "Past 30 Days Monthly Report",
                    summaries
                )
                ExportHelper.shareReport(context, "AquaFlow Monthly Summary", summary, "text/plain")
            }
        }
    }

    fun setDisclaimerVisible(visible: Boolean) {
        _uiState.value = _uiState.value.copy(isDisclaimerVisible = visible)
    }

    fun setUserGuideVisible(visible: Boolean) {
        _uiState.value = _uiState.value.copy(isUserGuideVisible = visible)
    }

    fun nextAdviceTip() {
        _uiState.value = _uiState.value.copy(adviceTipIndex = _uiState.value.adviceTipIndex + 1)
    }

    fun addCustomContainer(name: String, capacityMl: Int, iconType: String = "BOTTLE") {
        viewModelScope.launch {
            repository.addCustomContainer(name, capacityMl, iconType)
        }
    }

    fun deleteCustomContainer(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomContainer(id)
        }
    }

    fun setHealthConnectSync(enabled: Boolean, context: Context? = null) {
        viewModelScope.launch {
            val updated = _uiState.value.profile.copy(healthConnectSyncEnabled = enabled)
            repository.saveProfile(updated)
            if (context != null) {
                checkHealthConnectStatus(context)
            }
        }
    }

    fun checkHealthConnectStatus(context: Context) {
        viewModelScope.launch {
            val isAvail = HealthConnectManager.isAvailable(context)
            val hasPerm = if (isAvail) HealthConnectManager.hasPermissions(context) else false
            _uiState.value = _uiState.value.copy(
                isHealthConnectAvailable = isAvail,
                isHealthConnectConnected = hasPerm
            )
        }
    }

    fun syncFromHealthConnect(context: Context) {
        viewModelScope.launch {
            repository.syncHealthConnectTotal(context)
            refreshSummaries()
            HydrationWidgetProvider.updateAllWidgets(context)
        }
    }

    fun dismissMilestone() {
        _uiState.value = _uiState.value.copy(celebratedMilestone = null)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HydrationViewModel(AquaFlowApp.instance.repository) as T
            }
        }
    }
}
