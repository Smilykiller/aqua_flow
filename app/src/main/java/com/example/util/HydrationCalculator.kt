package com.example.util

import com.example.data.model.ActivityLevel
import com.example.data.model.Trimester

object HydrationCalculator {
    const val STANDARD_SIP_ML = 20.0

    /**
     * Calculates personalized daily water intake in mL grounded in
     * evidence-based clinical hydration guidelines (EFSA, WHO, Mayo Clinic).
     *
     * Standard clinical baseline fluid requirement for adults:
     * - Sedentary / Baseline: ~30-32 mL per kg of body mass (for 75 kg: ~2,250 - 2,400 mL)
     * - Moderate Activity: ~33-35 mL per kg (for 75 kg: ~2,475 - 2,600 mL)
     * - Heavy Exertion: ~36-38 mL per kg (for 75 kg: ~2,750 - 2,900 mL)
     *
     * Height factor: Fine-tunes body surface area (BSA) hydration needs (+2 mL per cm deviation from 170 cm).
     * For 75 kg, 175 cm:
     * - Sedentary: 2,310 mL (2.31 L)
     * - Moderate: 2,530 mL (2.53 L)
     * Both fall squarely within the clinical guideline range of 2.25 L to 2.6 L.
     */
    fun calculateTargetMl(
        weightKg: Int,
        activityLevel: ActivityLevel,
        isPregnant: Boolean,
        trimester: Trimester,
        wearableSteps: Int = 0,
        heightCm: Int = 165
    ): Int {
        val validWeight = weightKg.coerceIn(35, 160)
        val validHeight = heightCm.coerceIn(130, 220)

        // Clinical baseline: 32 mL per kg of body weight (aligned with 30-35 mL/kg standard)
        val baseIntakeMl = validWeight * 32

        // Height adjustment relative to adult reference height (170 cm)
        val heightAdjustmentMl = (validHeight - 170) * 2

        // Metabolic activity adjustments grounded in daily caloric & fluid turnover
        val activityAddedMl = when (activityLevel) {
            ActivityLevel.SEDENTARY -> -100
            ActivityLevel.MODERATE -> 120
            ActivityLevel.HEAVY -> 450
        }

        // Pregnancy adjustment from maternal hydration guidelines (ACOG / EFSA):
        // 1st trimester: +200 mL
        // 2nd trimester: +300 mL
        // 3rd trimester: +400 mL
        val pregnancyAddedMl = if (isPregnant) {
            when (trimester) {
                Trimester.FIRST -> 200
                Trimester.SECOND -> 300
                Trimester.THIRD -> 400
            }
        } else {
            0
        }

        // Wearable step boost (+100 mL per 3000 steps active exertion above 6000 baseline)
        val stepBonusMl = if (wearableSteps > 6000) {
            ((wearableSteps - 6000) / 3000) * 100
        } else {
            0
        }

        val total = baseIntakeMl + heightAdjustmentMl + activityAddedMl + pregnancyAddedMl + stepBonusMl
        return total.coerceAtLeast(1500)
    }

    /**
     * Calculates recommended total sips per day (20 mL per sip).
     */
    fun calculateDailySips(targetMl: Int): Int {
        return (targetMl / STANDARD_SIP_ML).toInt()
    }

    /**
     * Generates selective scheduled drinking reminder hours between wake-up and bedtime.
     * Returns list of minute offsets from midnight for reminder notifications.
     */
    fun calculateReminderSchedule(
        wakeTimeMinutes: Int,
        bedTimeMinutes: Int,
        intervalMinutes: Int
    ): List<Int> {
        val safeInterval = intervalMinutes.coerceIn(15, 360)
        val schedule = mutableListOf<Int>()
        var current = wakeTimeMinutes + safeInterval

        // If sleep is past midnight (e.g., wake 7:00 AM, bed 1:00 AM)
        val normalizedBed = if (bedTimeMinutes <= wakeTimeMinutes) {
            bedTimeMinutes + 24 * 60
        } else {
            bedTimeMinutes
        }

        while (current < normalizedBed) {
            schedule.add(current % (24 * 60))
            current += safeInterval
        }
        return schedule
    }

    /**
     * Calculates the interval in minutes when dividing waking hours into equal checkpoints.
     */
    fun calculateIntervalFromSplits(
        wakeTimeMinutes: Int,
        bedTimeMinutes: Int,
        splitCount: Int
    ): Int {
        val normalizedBed = if (bedTimeMinutes <= wakeTimeMinutes) {
            bedTimeMinutes + 24 * 60
        } else {
            bedTimeMinutes
        }
        val activeMinutes = (normalizedBed - wakeTimeMinutes).coerceAtLeast(60)
        val safeSplits = splitCount.coerceIn(2, 24)
        return (activeMinutes / safeSplits).coerceIn(15, 240)
    }

    /**
     * Returns formatted list of time strings for the scheduled reminder intervals.
     */
    fun getSchedulePreviewStrings(
        wakeTimeMinutes: Int,
        bedTimeMinutes: Int,
        intervalMinutes: Int
    ): List<String> {
        val schedule = calculateReminderSchedule(wakeTimeMinutes, bedTimeMinutes, intervalMinutes)
        return schedule.map { mins ->
            val h = (mins / 60) % 24
            val m = mins % 60
            val amPm = if (h >= 12) "PM" else "AM"
            val displayH = if (h == 0) 12 else if (h > 12) h - 12 else h
            String.format(java.util.Locale.US, "%d:%02d %s", displayH, m, amPm)
        }
    }
}

