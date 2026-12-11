package com.example.data.repository

import com.example.AquaFlowApp
import com.example.data.local.AppointmentDao
import com.example.data.local.CustomContainerDao
import com.example.data.local.SymptomLogDao
import com.example.data.local.UserProfileDao
import com.example.data.local.WaterLogDao
import com.example.data.model.Appointment
import com.example.data.model.BeverageType
import com.example.data.model.CustomContainer
import com.example.data.model.SymptomLog
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.health.HealthConnectManager
import com.example.util.DateUtils
import com.example.util.ExportHelper
import com.example.util.HydrationCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class HydrationRepository(
    private val userProfileDao: UserProfileDao,
    private val waterLogDao: WaterLogDao,
    private val symptomLogDao: SymptomLogDao,
    private val appointmentDao: AppointmentDao,
    private val customContainerDao: CustomContainerDao
) {
    val userProfile: Flow<UserProfile?> = userProfileDao.getUserProfile()

    val allContainers: Flow<List<CustomContainer>> = customContainerDao.getAllContainers()

    fun getTodayLogs(): Flow<List<WaterLog>> {
        return waterLogDao.getLogsForDate(DateUtils.getTodayDateString())
    }

    suspend fun isTodayGoalCompleted(): Boolean {
        val profile = userProfileDao.getUserProfileSync() ?: return false
        val todayLogs = waterLogDao.getLogsForDateSync(DateUtils.getTodayDateString())
        val totalMl = todayLogs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
        return profile.dailyTargetMl > 0 && totalMl >= profile.dailyTargetMl
    }

    fun getAllRecentLogs(): Flow<List<WaterLog>> {
        return waterLogDao.getAllRecentLogs()
    }

    val allSymptoms: Flow<List<SymptomLog>> = symptomLogDao.getAllSymptoms()

    val allAppointments: Flow<List<Appointment>> = appointmentDao.getAllAppointments()

    val pendingAppointments: Flow<List<Appointment>> = appointmentDao.getPendingAppointments()

    suspend fun getOrCreateProfile(): UserProfile {
        val existing = userProfileDao.getUserProfileSync()
        if (existing != null) {
            // Recalibrate if target was set by the legacy formula (e.g. 3500 mL or inflated >3000 mL for standard weight)
            val clinicalTarget = HydrationCalculator.calculateTargetMl(
                weightKg = existing.weightKg,
                activityLevel = existing.activityLevel,
                isPregnant = existing.isPregnant,
                trimester = existing.trimester,
                wearableSteps = existing.wearableSteps,
                heightCm = existing.heightCm
            )
            val profileToUse = if (existing.dailyTargetMl == 3500 || (existing.weightKg in 60..80 && existing.dailyTargetMl >= 3000 && !existing.isPregnant)) {
                val recalibrated = existing.copy(dailyTargetMl = clinicalTarget)
                userProfileDao.insertOrUpdateProfile(recalibrated)
                recalibrated
            } else {
                existing
            }
            seedSampleHistoryIfEmpty(profileToUse.dailyTargetMl)
            seedDefaultContainersIfEmpty()
            return profileToUse
        }

        val defaultProfile = UserProfile()
        val targetMl = HydrationCalculator.calculateTargetMl(
            defaultProfile.weightKg,
            defaultProfile.activityLevel,
            defaultProfile.isPregnant,
            defaultProfile.trimester,
            defaultProfile.wearableSteps,
            defaultProfile.heightCm
        )
        val initialized = defaultProfile.copy(dailyTargetMl = targetMl)
        userProfileDao.insertOrUpdateProfile(initialized)
        seedSampleHistoryIfEmpty(targetMl)
        seedDefaultContainersIfEmpty()
        return initialized
    }

    suspend fun saveProfile(profile: UserProfile) {
        val recalculatedTarget = HydrationCalculator.calculateTargetMl(
            profile.weightKg,
            profile.activityLevel,
            profile.isPregnant,
            profile.trimester,
            profile.wearableSteps,
            profile.heightCm
        )
        val updated = profile.copy(dailyTargetMl = recalculatedTarget)
        userProfileDao.insertOrUpdateProfile(updated)
    }

    suspend fun logWater(amountMl: Int, beverageType: BeverageType = BeverageType.WATER): Long {
        val log = WaterLog(
            amountMl = amountMl,
            beverageType = beverageType,
            timestamp = System.currentTimeMillis(),
            dateString = DateUtils.getTodayDateString()
        )
        val insertedId = waterLogDao.insertLog(log)
        try {
            val profile = userProfileDao.getUserProfileSync()
            if (profile?.healthConnectSyncEnabled == true) {
                val effectiveMl = (amountMl * beverageType.hydrationFactor).toInt()
                HealthConnectManager.writeHydrationRecord(AquaFlowApp.instance, effectiveMl)
            }
        } catch (_: Exception) {}
        return insertedId
    }

    suspend fun logWaterForDate(
        dateString: String,
        amountMl: Int,
        beverageType: BeverageType = BeverageType.WATER
    ): Long {
        val log = WaterLog(
            amountMl = amountMl,
            beverageType = beverageType,
            timestamp = System.currentTimeMillis(),
            dateString = dateString
        )
        val insertedId = waterLogDao.insertLog(log)
        if (dateString == DateUtils.getTodayDateString()) {
            try {
                val profile = userProfileDao.getUserProfileSync()
                if (profile?.healthConnectSyncEnabled == true) {
                    val effectiveMl = (amountMl * beverageType.hydrationFactor).toInt()
                    HealthConnectManager.writeHydrationRecord(AquaFlowApp.instance, effectiveMl)
                }
            } catch (_: Exception) {}
        }
        return insertedId
    }

    suspend fun seedDefaultContainersIfEmpty() {
        if (customContainerDao.getCount() == 0) {
            val defaults = listOf(
                CustomContainer(name = "Glass", capacityMl = 250, iconType = "GLASS", isDefault = true),
                CustomContainer(name = "Coffee Mug", capacityMl = 350, iconType = "MUG", isDefault = true),
                CustomContainer(name = "Sports Bottle", capacityMl = 500, iconType = "BOTTLE", isDefault = true),
                CustomContainer(name = "HydroFlask", capacityMl = 710, iconType = "FLASK", isDefault = true),
                CustomContainer(name = "Stanley Cup", capacityMl = 1200, iconType = "TUMBLER", isDefault = true)
            )
            customContainerDao.insertAll(defaults)
        }
    }

    suspend fun getContainersSync(): List<CustomContainer> {
        seedDefaultContainersIfEmpty()
        return customContainerDao.getAllContainersSync()
    }

    suspend fun addCustomContainer(name: String, capacityMl: Int, iconType: String = "BOTTLE"): Long {
        return customContainerDao.insertContainer(
            CustomContainer(
                name = name.trim(),
                capacityMl = capacityMl,
                iconType = iconType,
                isDefault = false
            )
        )
    }

    suspend fun deleteCustomContainer(id: Long) {
        customContainerDao.deleteContainerById(id)
    }

    suspend fun syncHealthConnectTotal(context: android.content.Context): Int {
        val hcTotal = HealthConnectManager.readTodayHydrationTotalMl(context)
        if (hcTotal <= 0) return 0
        val localLogs = waterLogDao.getLogsForDateSync(DateUtils.getTodayDateString())
        val localTotal = localLogs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
        val diff = hcTotal - localTotal
        if (diff > 0) {
            waterLogDao.insertLog(
                WaterLog(
                    amountMl = diff,
                    beverageType = BeverageType.WATER,
                    timestamp = System.currentTimeMillis(),
                    dateString = DateUtils.getTodayDateString()
                )
            )
        }
        return hcTotal
    }

    suspend fun deleteWaterLog(id: Long) {
        waterLogDao.deleteItemById(id)
    }

    fun getLogsForDate(dateString: String): Flow<List<WaterLog>> {
        return waterLogDao.getLogsForDate(dateString)
    }

    suspend fun getLogsForDateSync(dateString: String): List<WaterLog> {
        return waterLogDao.getLogsForDateSync(dateString)
    }

    fun getLogsForMonth(yearMonth: String): Flow<List<WaterLog>> {
        return waterLogDao.getLogsForMonth(yearMonth)
    }

    suspend fun getLogsForMonthSync(yearMonth: String): List<WaterLog> {
        return waterLogDao.getLogsForMonthSync(yearMonth)
    }

    suspend fun logSymptom(name: String, severity: Int, notes: String): Long {
        val symptom = SymptomLog(
            symptomName = name,
            severity = severity,
            notes = notes,
            timestamp = System.currentTimeMillis(),
            dateString = DateUtils.getTodayDateString()
        )
        return symptomLogDao.insertSymptom(symptom)
    }

    suspend fun deleteSymptom(id: Long) {
        symptomLogDao.deleteSymptomById(id)
    }

    suspend fun addAppointment(title: String, clinic: String, date: String, time: String, notes: String): Long {
        val appt = Appointment(
            title = title,
            doctorOrClinic = clinic,
            dateString = date,
            timeString = time,
            notes = notes,
            isCompleted = false
        )
        return appointmentDao.insertAppointment(appt)
    }

    suspend fun toggleAppointmentCompleted(id: Long, completed: Boolean) {
        appointmentDao.setCompleted(id, completed)
    }

    suspend fun deleteAppointment(id: Long) {
        appointmentDao.deleteAppointmentById(id)
    }

    suspend fun getDaySummaries(daysCount: Int): List<ExportHelper.DaySummary> {
        val dates = DateUtils.getPastNDays(daysCount)
        val currentProfile = userProfile.firstOrNull() ?: UserProfile()
        val summaries = mutableListOf<ExportHelper.DaySummary>()

        for (date in dates) {
            val logs = waterLogDao.getLogsForDateSync(date)
            val effectiveTotal = logs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
            summaries.add(
                ExportHelper.DaySummary(
                    dateString = date,
                    totalMl = effectiveTotal,
                    targetMl = currentProfile.dailyTargetMl,
                    logCount = logs.size
                )
            )
        }
        return summaries
    }

    suspend fun getMonthSummaries(year: Int, monthIndex0: Int): List<ExportHelper.DaySummary> {
        val currentProfile = userProfile.firstOrNull() ?: UserProfile()
        val daysInMonth = DateUtils.getDaysInMonth(year, monthIndex0)
        val summaries = mutableListOf<ExportHelper.DaySummary>()

        for (day in 1..daysInMonth) {
            val dateStr = DateUtils.buildDateString(year, monthIndex0, day)
            val logs = waterLogDao.getLogsForDateSync(dateStr)
            val effectiveTotal = logs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
            summaries.add(
                ExportHelper.DaySummary(
                    dateString = dateStr,
                    totalMl = effectiveTotal,
                    targetMl = currentProfile.dailyTargetMl,
                    logCount = logs.size
                )
            )
        }
        return summaries
    }

    private suspend fun seedSampleHistoryIfEmpty(targetMl: Int) {
        if (waterLogDao.getCount() > 0) return
        val baseTarget = if (targetMl > 0) targetMl else 2500
        val logs = mutableListOf<WaterLog>()

        for (daysAgo in 20 downTo 1) {
            val dateCal = java.util.Calendar.getInstance().apply {
                add(java.util.Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val dateStr = DateUtils.buildDateString(
                dateCal.get(java.util.Calendar.YEAR),
                dateCal.get(java.util.Calendar.MONTH),
                dateCal.get(java.util.Calendar.DAY_OF_MONTH)
            )

            // Realistic consistency: recent 5 days met, previous days varied
            val targetRatio = when {
                daysAgo in 1..5 -> 1.05f
                daysAgo in 6..7 -> 0.75f
                daysAgo in 8..11 -> 1.02f
                daysAgo in 12..13 -> 0.45f
                daysAgo in 14..17 -> 1.0f
                else -> 0.85f
            }
            val totalMlForDay = (baseTarget * targetRatio).toInt()
            var loggedSoFar = 0
            val portions = listOf(350, 500, 300, 450, 300, 400, 350)
            var pIdx = 0
            val baseTime = dateCal.apply {
                set(java.util.Calendar.HOUR_OF_DAY, 8)
                set(java.util.Calendar.MINUTE, 30)
            }.timeInMillis

            while (loggedSoFar < totalMlForDay && pIdx < portions.size) {
                val p = portions[pIdx]
                val amt = if (loggedSoFar + p > totalMlForDay) (totalMlForDay - loggedSoFar) else p
                if (amt <= 0) break
                val bev = when (pIdx % 4) {
                    0 -> BeverageType.WATER
                    1 -> BeverageType.INFUSED_WATER
                    2 -> BeverageType.HERBAL_TEA
                    else -> BeverageType.WATER
                }
                logs.add(
                    WaterLog(
                        amountMl = amt,
                        beverageType = bev,
                        timestamp = baseTime + (pIdx * 7200000L),
                        dateString = dateStr
                    )
                )
                loggedSoFar += (amt * bev.hydrationFactor).toInt()
                pIdx++
            }
        }
        if (logs.isNotEmpty()) {
            waterLogDao.insertAll(logs)
        }
    }

    suspend fun updateWearableSync(enabled: Boolean, simulatedSteps: Int) {
        val current = userProfile.firstOrNull() ?: UserProfile()
        val updated = current.copy(
            wearableSyncEnabled = enabled,
            wearableSteps = if (enabled) simulatedSteps else 0
        )
        saveProfile(updated)
    }
}

// Extension to delete water log safely
private suspend fun WaterLogDao.deleteItemById(id: Long) {
    this.deleteLogById(id)
}
