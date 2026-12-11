package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ActivityLevel {
    SEDENTARY,
    MODERATE,
    HEAVY
}

enum class Trimester {
    FIRST,
    SECOND,
    THIRD
}

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey
    val id: Int = 1,
    val name: String = "User",
    val age: Int = 26,
    val heightCm: Int = 165,
    val weightKg: Int = 65,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val wakeTimeMinutes: Int = 7 * 60,      // 07:00 AM (420 min)
    val bedTimeMinutes: Int = 23 * 60,      // 11:00 PM (1380 min)
    val isPregnant: Boolean = false,
    val trimester: Trimester = Trimester.FIRST,
    val dailyTargetMl: Int = 2500,
    val reminderIntervalMinutes: Int = 60,  // e.g. every 60 minutes
    val vibrateOnly: Boolean = false,
    val alertTone: String = "Zen Singing Bowl", // "Zen Singing Bowl", "Crystalline Chime", "Water Droplet Ripple", "Morning Birdsong", "Ocean Wave Surge", "Marimba Pulse", etc.
    val themeMode: String = "SYSTEM",       // "SYSTEM", "LIGHT", "DARK", "HIGH_CONTRAST"
    val wearableSyncEnabled: Boolean = false,
    val wearableSteps: Int = 0,
    val isOnboardingCompleted: Boolean = false,
    val snoozeDurationMinutes: Int = 10,     // 5, 10, 15, 20, 30, custom
    val reminderFrequencyType: String = "1_HOUR", // "1_HOUR", "2_HOURS", "3_HOURS", "CUSTOM_INTERVAL", "CUSTOM_SPLIT"
    val customSplitCount: Int = 8,           // e.g. 8 checkpoints spread throughout waking hours
    val customAiToneNotesJson: String = "",  // JSON representation of AI-generated melody notes
    val remindersEnabled: Boolean = true,    // Master toggle for all hydration alarms and reminders
    val healthConnectSyncEnabled: Boolean = false // Android 14 Health Connect bi-directional sync
)


