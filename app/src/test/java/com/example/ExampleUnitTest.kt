package com.example

import com.example.data.model.ActivityLevel
import com.example.data.model.Trimester
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.util.ExportHelper
import com.example.util.HydrationCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testClinicalHydrationGuidelineFormulas() {
        // Clinical guideline test case for user's specific scenario: 75kg, 175cm
        // Expected clinical range: ~2.25 L to 2.6 L (30-35 mL/kg)
        val target75Moderate = HydrationCalculator.calculateTargetMl(
            weightKg = 75,
            activityLevel = ActivityLevel.MODERATE,
            isPregnant = false,
            trimester = Trimester.FIRST,
            heightCm = 175
        )
        // 75 * 32 = 2400 + (175-170)*2 (10) + 120 = 2530 mL (~2.53 L)
        assertEquals(2530, target75Moderate)
        assertTrue("Moderate 75kg/175cm must be in clinical 2.25L - 2.6L range", target75Moderate in 2250..2600)

        val target75Sedentary = HydrationCalculator.calculateTargetMl(
            weightKg = 75,
            activityLevel = ActivityLevel.SEDENTARY,
            isPregnant = false,
            trimester = Trimester.FIRST,
            heightCm = 175
        )
        // 75 * 32 = 2400 + 10 - 100 = 2310 mL (~2.31 L)
        assertEquals(2310, target75Sedentary)
        assertTrue("Sedentary 75kg/175cm must be in clinical 2.25L - 2.6L range", target75Sedentary in 2250..2600)

        // 60kg Moderate, 165cm: 60 * 32 - 10 + 120 = 2030 mL
        val target60Moderate = HydrationCalculator.calculateTargetMl(
            weightKg = 60,
            activityLevel = ActivityLevel.MODERATE,
            isPregnant = false,
            trimester = Trimester.FIRST,
            heightCm = 165
        )
        assertEquals(2030, target60Moderate)
        assertEquals(101, HydrationCalculator.calculateDailySips(target60Moderate))
    }

    @Test
    fun testPregnancyHydrationDatasetFormulas() {
        // 60kg Moderate, 165cm, 3rd Trimester: 1920 (base) - 10 (height) + 120 (activity) + 400 (3rd tri) = 2430 mL
        val maternalTarget = HydrationCalculator.calculateTargetMl(
            weightKg = 60,
            activityLevel = ActivityLevel.MODERATE,
            isPregnant = true,
            trimester = Trimester.THIRD,
            heightCm = 165
        )
        assertEquals(2430, maternalTarget)

        // 50kg Sedentary, 165cm, 1st Trimester: 1600 - 10 - 100 + 200 = 1690 mL
        val maternal1stTri = HydrationCalculator.calculateTargetMl(
            weightKg = 50,
            activityLevel = ActivityLevel.SEDENTARY,
            isPregnant = true,
            trimester = Trimester.FIRST,
            heightCm = 165
        )
        assertEquals(1690, maternal1stTri)
    }

    @Test
    fun testReminderScheduleGeneration() {
        // Wake 07:00 (420 min), Bed 23:00 (1380 min), Interval 60 min
        val schedule = HydrationCalculator.calculateReminderSchedule(
            wakeTimeMinutes = 7 * 60,
            bedTimeMinutes = 23 * 60,
            intervalMinutes = 60
        )
        assertTrue(schedule.isNotEmpty())
        assertEquals(8 * 60, schedule.first()) // 08:00 AM
        assertTrue(schedule.all { it >= 7 * 60 && it <= 23 * 60 })
    }

    @Test
    fun testReportExportGeneration() {
        val profile = UserProfile(
            name = "Sarah",
            weightKg = 62,
            dailyTargetMl = 2600,
            isPregnant = true,
            trimester = Trimester.SECOND
        )
        val summaries = listOf(
            ExportHelper.DaySummary(
                dateString = "2026-10-21",
                totalMl = 2600,
                targetMl = 2600,
                logCount = 8
            )
        )
        val logs = listOf(
            WaterLog(
                id = 1,
                amountMl = 250,
                timestamp = 1697968800000L,
                dateString = "2026-10-21"
            )
        )

        val csv = ExportHelper.generateCsv(profile, "Weekly", summaries, logs)
        assertTrue(csv.contains("AquaFlow Hydration Report"))
        assertTrue(csv.contains("Sarah"))
        assertTrue(csv.contains("2026-10-21,2600,2600,100%,8"))

        val textSummary = ExportHelper.generateTextSummary(profile, "Weekly", summaries)
        assertTrue(textSummary.contains("AQUAFLOW HYDRATION REPORT"))
        assertTrue(textSummary.contains("Goal Success Rate: 1 / 1 days"))
    }

    @Test
    fun testDailyStreakCalculation() {
        val summaries = listOf(
            ExportHelper.DaySummary("2026-10-18", 2500, 2500, 5),
            ExportHelper.DaySummary("2026-10-19", 2600, 2500, 6),
            ExportHelper.DaySummary("2026-10-20", 2700, 2500, 7),
            ExportHelper.DaySummary("2026-10-21", 2500, 2500, 6),
            ExportHelper.DaySummary("2026-10-22", 1500, 2500, 3)
        )
        var streak = 0
        val reversed = summaries.reversed()
        val today = reversed.firstOrNull()
        val isTodayMet = today != null && today.targetMl > 0 && today.totalMl >= today.targetMl
        val startIndex = if (isTodayMet) 0 else 1
        for (i in startIndex until reversed.size) {
            val day = reversed[i]
            if (day.targetMl > 0 && day.totalMl >= day.targetMl) streak++ else break
        }
        assertEquals(4, streak)
    }

    @Test
    fun testRemindersEnabledAndDistinctTones() {
        val defaultProfile = UserProfile()
        assertTrue("Reminders should be enabled by default", defaultProfile.remindersEnabled)

        val disabledProfile = defaultProfile.copy(remindersEnabled = false)
        org.junit.Assert.assertFalse(disabledProfile.remindersEnabled)

        val tones = com.example.util.AlarmToneManager.AVAILABLE_TONES
        assertEquals(16, tones.size)
        assertTrue(tones.contains("Celtic Water Harp"))
        assertTrue(tones.contains("Water Droplet Ripple"))
        assertTrue(tones.contains("Morning Birdsong"))
        assertTrue(tones.contains("Marimba Pulse"))
        assertTrue(tones.contains("Ocean Wave Surge"))
        assertTrue(tones.contains("Serene Piano Prelude"))
        assertTrue(tones.contains("Bamboo Forest Flute"))
        assertTrue(tones.contains("Vibrant Kalimba Dream"))
        assertTrue(tones.contains("Tibetan Temple Bells"))
        assertTrue(tones.contains("Rainforest Dawn Chorus"))
        assertTrue(tones.contains("Starlight Music Box"))
        assertTrue(tones.contains("Upbeat Ukulele Strum"))
        assertTrue(tones.contains("Glacier Stream Ambient"))
    }

    @Test
    fun testAll16TonesSynthesizeCleanly() {
        for (tone in com.example.util.AlarmToneManager.AVAILABLE_TONES) {
            val pcm = com.example.util.AlarmToneManager.synthesizeToneByName(tone)
            assertTrue("Tone '$tone' should generate audio data", pcm.isNotEmpty())
            assertTrue("Tone '$tone' sample count should be at least 44100 (1 second)", pcm.size >= 44100)
        }
    }

    @Test
    fun testMidnightCrossingReminderSchedule() {
        // Night owl schedule: wake 8 PM (1200 min), bed 2 AM (120 min), interval 120 min
        val schedule = HydrationCalculator.calculateReminderSchedule(
            wakeTimeMinutes = 20 * 60,
            bedTimeMinutes = 2 * 60,
            intervalMinutes = 120
        )
        // 20:00 + 120 = 22:00 (1320), + 120 = 00:00 (0)
        assertEquals(listOf(1320, 0), schedule)
    }

    @Test
    fun testDateUtilsAsciiIsoFormat() {
        val todayStr = com.example.util.DateUtils.getTodayDateString()
        // Format must strictly match YYYY-MM-DD with ASCII numerals
        assertTrue("Date must match YYYY-MM-DD pattern: $todayStr", todayStr.matches(Regex("""^\d{4}-\d{2}-\d{2}$""")) )

        val ymStr = com.example.util.DateUtils.getYearMonthString(2026, 9)
        assertEquals("2026-10", ymStr)

        val builtDate = com.example.util.DateUtils.buildDateString(2026, 9, 25)
        assertEquals("2026-10-25", builtDate)
    }

    @Test
    fun testBeverageHydrationFactorsAndNetCalculation() {
        val beverages = com.example.data.model.BeverageType.entries
        assertEquals(7, beverages.size)

        val water = com.example.data.model.BeverageType.WATER
        val juice = com.example.data.model.BeverageType.JUICE
        val electrolyte = com.example.data.model.BeverageType.ELECTROLYTE
        val milk = com.example.data.model.BeverageType.MILK
        val tea = com.example.data.model.BeverageType.HERBAL_TEA

        assertEquals(250, (250 * water.hydrationFactor).toInt())
        assertEquals(212, (250 * juice.hydrationFactor).toInt()) // 250 * 0.85
        assertEquals(262, (250 * electrolyte.hydrationFactor).toInt()) // 250 * 1.05
        assertEquals(225, (250 * milk.hydrationFactor).toInt()) // 250 * 0.90
        assertEquals(237, (250 * tea.hydrationFactor).toInt()) // 250 * 0.95
    }

    @Test
    fun testGoalCompletionRecalibrationOnLogDeletion() {
        val target = 2000
        val logs = mutableListOf(
            WaterLog(id = 1, amountMl = 1200, dateString = "2026-10-30"),
            WaterLog(id = 2, amountMl = 900, dateString = "2026-10-30")
        )
        val initialTotal = logs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
        assertTrue("Target should be met initially with 2100 mL", initialTotal >= target)

        // Simulate deleting the second log (900 mL)
        logs.removeIf { it.id == 2L }
        val updatedTotal = logs.sumOf { (it.amountMl * it.beverageType.hydrationFactor).toInt() }
        assertEquals(1200, updatedTotal)
        org.junit.Assert.assertFalse("Target should no longer be met after deleting log", updatedTotal >= target)
    }

    @Test
    fun testSmartHydrationAdvisorContextSlotsAndMaternalMode() {
        // Morning slot (6 AM - 10 AM)
        val morningAdvice = com.example.util.SmartHydrationAdvisor.getAdvice(
            currentHour = 8,
            isPregnant = false,
            completionPercent = 0.1f
        )
        assertEquals("6 AM - 10 AM", morningAdvice.timeSlotTag)
        assertTrue(morningAdvice.message.contains("500 mL upon waking"))

        // Afternoon slot (1 PM - 4 PM)
        val afternoonAdvice = com.example.util.SmartHydrationAdvisor.getAdvice(
            currentHour = 14,
            isPregnant = false,
            completionPercent = 0.35f
        )
        assertTrue(afternoonAdvice.message.contains("Combat afternoon sluggishness") || afternoonAdvice.timeSlotTag == "Pacing Alert")

        // Evening slot (7 PM - Bed)
        val eveningAdvice = com.example.util.SmartHydrationAdvisor.getAdvice(
            currentHour = 21,
            isPregnant = false,
            completionPercent = 0.8f
        )
        assertEquals("7 PM - Bed", eveningAdvice.timeSlotTag)
        assertTrue(eveningAdvice.message.contains("Taper off heavy fluid intake"))

        // Maternal Mode - 1st Trimester
        val maternal1st = com.example.util.SmartHydrationAdvisor.getAdvice(
            currentHour = 14,
            isPregnant = true,
            trimester = Trimester.FIRST,
            completionPercent = 0.5f,
            tipIndex = 0
        )
        assertEquals("Maternal Care", maternal1st.timeSlotTag)
        assertTrue(maternal1st.title.contains("1st Trimester"))

        // Maternal Mode - 2nd Trimester
        val maternal2nd = com.example.util.SmartHydrationAdvisor.getAdvice(
            currentHour = 14,
            isPregnant = true,
            trimester = Trimester.SECOND,
            completionPercent = 0.5f,
            tipIndex = 0
        )
        assertTrue(maternal2nd.title.contains("2nd Trimester"))

        // Maternal Mode - 3rd Trimester
        val maternal3rd = com.example.util.SmartHydrationAdvisor.getAdvice(
            currentHour = 14,
            isPregnant = true,
            trimester = Trimester.THIRD,
            completionPercent = 0.5f,
            tipIndex = 0
        )
        assertTrue(maternal3rd.title.contains("3rd Trimester"))

        // Goal Met advice
        val goalMetAdvice = com.example.util.SmartHydrationAdvisor.getAdvice(
            currentHour = 15,
            isPregnant = false,
            completionPercent = 1.05f,
            tipIndex = 0
        )
        assertEquals("Achievement", goalMetAdvice.timeSlotTag)
        assertTrue(goalMetAdvice.title.contains("Daily Goal Accomplished"))
    }

    @Test
    fun testCustomContainerPresets() {
        val containers = listOf(
            com.example.data.model.CustomContainer(1, "Glass", 250, "GLASS", true),
            com.example.data.model.CustomContainer(2, "Coffee Mug", 350, "MUG", true),
            com.example.data.model.CustomContainer(3, "Sports Bottle", 500, "BOTTLE", true),
            com.example.data.model.CustomContainer(4, "HydroFlask", 710, "FLASK", true),
            com.example.data.model.CustomContainer(5, "Stanley Cup", 1200, "TUMBLER", true)
        )
        assertEquals(5, containers.size)
        assertEquals(1200, containers.first { it.name == "Stanley Cup" }.capacityMl)
        assertEquals(710, containers.first { it.name == "HydroFlask" }.capacityMl)
        assertEquals(350, containers.first { it.name == "Coffee Mug" }.capacityMl)
        assertEquals("TUMBLER", containers.first { it.name == "Stanley Cup" }.iconType)
    }

    @Test
    fun testHealthConnectPermissionsSet() {
        val permissions = com.example.health.HealthConnectManager.PERMISSIONS
        assertEquals(2, permissions.size)
    }
}
