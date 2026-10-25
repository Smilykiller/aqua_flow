# AquaFlow: Water Reminder & Pregnancy Hydration Companion

AquaFlow is a clean, personalized hydration tracker and smart reminder app built with Kotlin, Jetpack Compose, and Android Material Design 3. It calculates precise, scientifically backed hydration goals based on user body metrics, activity level, and pregnancy status, providing adaptive daily interval reminders, progress analytics, exportable reports, symptom logging, and offline-first Room persistence.

***

## User Review & Critical Decisions

> [!IMPORTANT]
> The following user preferences were clarified and incorporated into the blueprint:

- **Pregnancy Wellness Mode**: Configured during initial onboarding with a dedicated toggle in Settings and Profile. When active, it unlocks trimester-specific hydration formulas, pregnancy symptom logging, and prenatal appointment tracking.
- **Alarm & Notification Alert Style**: Utilizes Android's `NotificationManager` and `Vibrator` with custom heavy haptic pulse sequences, customizable notification tones, snooze support (10m, 15m, 30m), and prominent action buttons to log intake directly.
- **Report & Data Export**: Built-in dual exporter generating both structured CSV data logs and human-readable formatted text summaries (weekly & monthly) via Android's native share sheet.
- **Architecture & DI Strategy**: Clean MVVM architecture with Repository Pattern and reactive Room `Flow` streams. Employs a robust, type-safe `AppContainer` dependency injection structure to guarantee rapid, deterministic compilation and modular unit testing.

***

## 1. Overview & Core Concept

### What It Does
- **Onboarding & Metric Setup**: Captures age, height (cm), weight (kg), activity level (Sedentary, Moderate, Heavy), wake-up time, and bedtime. Automatically computes base hydration target (mL), activity-adjusted goal, and daily recommended sips (~20 mL standard sip size).
- **Adaptive Daily Reminder Engine**: Schedules periodic drinking reminders evenly between user wake-up and bedtime hours. Supports user-selectable frequency (e.g., every 30m, 45m, 60m, 90m, or 120m), quiet sleeping hours, and instant snooze.
- **One-Tap Quick Logging**: Circular dynamic hydration progress ring with quick-add chips (+150 mL cup, +250 mL glass, +500 mL bottle, +750 mL jug, or custom entry) plus beverage type multipliers (water, tea, coconut water, electrolyte drink, milk).
- **Pregnancy & Maternal Health Hub**: Trimester-specific intake calculation (+300 to +500 mL/day), hydration-sensitive symptom logging (nausea, headache, Braxton Hicks, fatigue, leg cramps, swelling), and prenatal care appointment scheduling.
- **Visual Analytics & Long-term Trends**: Interactive bar charts for the past 7 days and 30 days, average intake metrics, milestone achievement badges (e.g., 50%, 75%, 100% daily goal), and weekly/monthly trends.
- **Wearable Device Sync**: Health sync hub providing real-time device connection simulation (e.g., Wear OS / Fitbit / Garmin health data bridge) to update step count and dynamically scale hydration needs.
- **Accessibility & Theme Flexibility**: Support for Light, Dark, and High-Contrast OLED modes, large touch targets (>= 48 dp), full screen-reader TalkBack semantics, and custom glanceable Home Screen Widget.

### Target Audience
- Everyday individuals seeking healthy hydration habits without friction.
- Expectant mothers tracking critical prenatal hydration and symptoms.
- Active individuals adjusting fluid intake around exercise and daily routines.

***

## 2. User Experience & Visual Design

### Key User Flows
1. **First-Launch Onboarding**: 3-step carousel: Welcome & Medical Disclaimer -> User Details Form (Age, Height, Weight, Activity, Wake & Sleep hours, Optional Pregnancy Trimester toggle) -> Initial Goal Calculation Result.
2. **Dashboard / Daily Tracking**: Primary screen showing circular water fill progress, today's total intake vs. daily goal, remaining mL, scheduled next sip reminder countdown, quick logging action buttons, and pending tasks summary.
3. **Hydration Analytics & Reports**: Switch between Weekly (7 days) and Monthly (30 days) bar charts, view completion rates, and trigger "Export Report" to share CSV or formatted text summaries.
4. **Pregnancy Wellness (when enabled)**: Log symptoms with severity levels, view dehydration warning guides, and manage upcoming prenatal doctor appointments.
5. **App Settings & Preferences**: Configure reminder intervals, silent/vibrate haptic patterns, custom tone selector, dark/light/high-contrast theme toggle, wearable sync toggle, and data backup/reset.

### Visual Identity & Theme
- **Color Palette**:
  - `Primary`: Deep Ocean Blue (`#006494`) / Light Aqua (`#00A6FB`)
  - `Secondary`: Tropical Turquoise (`#0582CA`)
  - `Tertiary / Maternal Accent`: Soft Rose Coral (`#E07A5F`)
  - `Surface Light`: Crisp Ice Tint (`#F8FBFE`) / Pure White (`#FFFFFF`)
  - `Surface Dark`: Midnight Slate (`#0B132B`) / Deep Abyss (`#1C2541`)
  - `High Contrast`: High-contrast pure black (`#000000`) and vivid cyan (`#00E5FF`)
- **Typography & Layout**: Clean, legible Material 3 typography with `sp` accessibility scaling. Generous 16.dp screen gutters, 8.dp grid spacing, and card tonal elevation.

***

## 3. Key Product Decisions & Trade-Offs

- **Room SQLite Persistence with Kotlin Flow**:
  - *Chosen Approach*: Robust local Room Database with entities for `IntakeLog`, `UserProfile`, `SymptomLog`, `Appointment`, and `DailyHydrationSummary`.
  - *Why*: User authored records must persist reliably offline without network dependencies. Room's reactive `Flow` emissions allow UI composables to instantly update when records are added.
- **Alarm & Notification Management**:
  - *Chosen Approach*: Android `AlarmManager` with `NotificationChannel` high-importance alerts and `VibrationEffect` patterns.
  - *Why*: Guarantees reliable notifications even in silent/vibrate mode without requiring third-party background services.
- **Exporting Options**:
  - *Chosen Approach*: In-memory formatting of CSV and human-readable text shared directly via Android's `Intent.ACTION_SEND`.
  - *Why*: Zero storage permissions required; works seamlessly on Android 10+ and integrates with Gmail, Google Drive, WhatsApp, or local file viewers.

***

## 4. Technical Architecture & Data Strategy

```
┌──────────────────────────────────────────────────────────────┐
│                    Jetpack Compose UI                        │
│  ┌───────────────┬────────────────┬─────────────┬──────────┐ │
│  │ DashboardView │ HistoryReports │ Pregnancy   │ Settings │ │
│  │ (Ring/Logging)│ (Charts/Export)│ (Log/Appt)  │ & Alerts │ │
│  └───────▲───────┴────────▲───────┴──────▲──────┴────▲─────┘ │
└──────────┼────────────────┼──────────────┼───────────┼───────┘
           │                │              │           │
┌──────────┴────────────────┴──────────────┴───────────┴───────┐
│                       HydrationViewModel                     │
│           (StateFlow<HydrationUiState>, Flow pipelines)       │
└──────────────────────────────┬───────────────────────────────┘
                               │
┌──────────────────────────────▼───────────────────────────────┐
│                     HydrationRepository                      │
│            (Abstraction layer for offline operations)        │
└──────────────┬───────────────────────────────┬───────────────┘
               │                               │
┌──────────────▼──────────────┐ ┌──────────────▼───────────────┐
│       Room AppDatabase      │ │   Notification & AlarmMgr    │
│  - UserProfileDao           │ │  - ReminderBroadcastReceiver │
│  - IntakeRecordDao          │ │  - High-Priority Channel     │
│  - SymptomRecordDao         │ │  - Vibration & Audio Player  │
│  - AppointmentDao           │ └──────────────────────────────┘
└─────────────────────────────┘
```

### Room Schema Design
1. `user_profile`: `id (PK)`, `name`, `age`, `heightCm`, `weightKg`, `activityLevel`, `wakeTimeMinutes`, `bedTimeMinutes`, `isPregnant`, `trimester`, `dailyTargetMl`, `reminderIntervalMinutes`, `vibrateOnly`, `soundTone`, `themeMode`
2. `water_logs`: `id (PK)`, `timestamp`, `amountMl`, `beverageType`, `dateString (YYYY-MM-DD)`
3. `symptom_logs`: `id (PK)`, `timestamp`, `symptomName`, `severity (1-5)`, `notes`, `dateString`
4. `appointments`: `id (PK)`, `title`, `doctorName`, `appointmentDate`, `appointmentTime`, `notes`, `isCompleted`

### Testing & Verification Plan
- Unit and Robolectric tests for Room DAOs, Hydration goal calculation algorithms (verifying against universal and pregnancy dataset values), and report CSV formatting.
- Layout and compilation verification using `compile_applet`.
