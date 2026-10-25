package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("AquaFlow", appName)
  }

  @Test
  fun `verify calendar calculations for month days and string format`() {
    // October has 31 days
    val daysInOct = com.example.util.DateUtils.getDaysInMonth(2026, 9)
    assertEquals(31, daysInOct)

    // February 2024 (leap year) has 29 days
    val daysInFebLeap = com.example.util.DateUtils.getDaysInMonth(2024, 1)
    assertEquals(29, daysInFebLeap)

    // Build date string
    val dateStr = com.example.util.DateUtils.buildDateString(2026, 9, 22)
    assertEquals("2026-10-22", dateStr)
    assertEquals(22, com.example.util.DateUtils.parseDayOfMonth(dateStr))

    // Year-month format
    val ymStr = com.example.util.DateUtils.getYearMonthString(2026, 9)
    assertEquals("2026-10", ymStr)
  }

  @Test
  fun `verify reminder frequency schedule and custom splits`() {
    // 1 hour intervals between 8:00 AM (480 min) and 12:00 PM (720 min)
    val schedule1h = com.example.util.HydrationCalculator.calculateReminderSchedule(
      wakeTimeMinutes = 480,
      bedTimeMinutes = 720,
      intervalMinutes = 60
    )
    // Alerts at 9:00 AM (540), 10:00 AM (600), 11:00 AM (660)
    assertEquals(listOf(540, 600, 660), schedule1h)

    // Equal day splits: 16 active hours (7:00 AM to 11:00 PM = 960 min) with 8 splits
    val splitInterval = com.example.util.HydrationCalculator.calculateIntervalFromSplits(
      wakeTimeMinutes = 7 * 60,
      bedTimeMinutes = 23 * 60,
      splitCount = 8
    )
    assertEquals(120, splitInterval) // 960 / 8 = 120 mins (every 2 hours)

    // Schedule preview strings
    val previewStrings = com.example.util.HydrationCalculator.getSchedulePreviewStrings(
      wakeTimeMinutes = 7 * 60,
      bedTimeMinutes = 11 * 60,
      intervalMinutes = 60
    )
    assertEquals(listOf("8:00 AM", "9:00 AM", "10:00 AM"), previewStrings)
  }

  @Test
  fun `verify AlarmToneManager tone list and note serialization`() {
    val tones = com.example.util.AlarmToneManager.AVAILABLE_TONES
    org.junit.Assert.assertTrue(tones.contains("Zen Singing Bowl"))
    org.junit.Assert.assertTrue(tones.contains("Crystalline Chime"))
    org.junit.Assert.assertTrue(tones.contains("Gemini AI Melodic Wave"))

    // Test note JSON parsing
    val testJson = """[{"freq": 440.0, "durationMs": 350}, {"freq": 880.0, "durationMs": 500}]"""
    val parsed = com.example.util.AlarmToneManager.parseNotesJson(testJson)
    assertEquals(2, parsed.size)
    assertEquals(440.0, parsed[0].freq, 0.01)
    assertEquals(350, parsed[0].durationMs)
    assertEquals(880.0, parsed[1].freq, 0.01)
    assertEquals(500, parsed[1].durationMs)
  }

  @Test
  fun `verify onboarding status persistence in SharedPreferences`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences("aquaflow_prefs", Context.MODE_PRIVATE)

    // Initially false
    org.junit.Assert.assertFalse(prefs.getBoolean("has_completed_onboarding", false))

    // Set completed
    prefs.edit().putBoolean("has_completed_onboarding", true).commit()

    // Subsequent app launch reads true, preventing onboarding from ever showing again
    org.junit.Assert.assertTrue(prefs.getBoolean("has_completed_onboarding", false))
  }

  @Test
  fun `verify cancelAllReminders and cancelTodayReminders execute safely`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.notification.WaterReminderScheduler.cancelAllReminders(context)
    com.example.notification.WaterReminderScheduler.cancelTodayReminders(context)
    com.example.util.AlarmToneManager.stopTone(context)
  }
}

