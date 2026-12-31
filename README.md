# Life OS — Android Edition

> **Design Your Days. Master Your Life.**  
> **2027 Edition | Version 1.0**  
> Native Android rewrite of **Life Operating System cum Planner by Subin Khullar**

An offline-first personal **Life Operating System & Planner** built natively for Android with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Room (SQLite)**, **Coroutines/Flow**, **Navigation Compose**, and procedural PCM audio via `AudioTrack`.

---

## Overview

**Life OS** unifies daily planning, annual goals, habit consistency, health & wellness tracking, deep-work Pomodoro focus, procedural ambient audio, personal journaling, and real-time analytics inside a single offline-first Android app.

- **Offline-First & Private:** All personal data is stored locally on your device in the Room database (`SubinLifeOS.db`). No account sign-in or cloud server is required.
- **Authentic Progress Only:** Starts clean with a `0` Life Score and zero fabricated tasks, workouts, streaks, or health logs.
- **Adaptive Layout:** Uses a bottom `NavigationBar` (with a "More" sheet) on compact screens and a side `NavigationRail` on medium/expanded screens.

---

## Key Features

- **First-Launch Personalisation Wizard:** 6-step onboarding covering focus scope, top 3 goals for 2027 (with 4 milestone slots each), 3–5 daily habits, scheduled workout days, theme/atmosphere, display name, routines, and reminder/sound preferences. Can be skipped or re-run from **Settings**.
- **Dashboard (`Home`):** Glowing dynamic Life Score ring (`0–100`), Daily Briefing dialog, customisable card layout, quick actions, priorities, habits, goals, health snapshot, 7-day calendar preview, 7-day sparkline chart, quick reflection, and daily inspiration.
- **Daily Planner (`Planner`):** Date navigation, Life Area filter, Top 3 Priorities (MITs), additional tasks, priority/recurrence support, move-up reordering, and automatic daily boundary recurring task generation.
- **3D Calendar (`Calendar`):** 5 views (`3D`, `Month`, `Week`, `Day`, `Year`), touch-drag perspective tilt, Flat Mode toggle, score-intensity tile glow (`0–5`), Calendar Event CRUD, and a Date Record Inspector.
- **Goals (`Goals`):** Annual and multi-year goals with expandable milestones, progress recalculation, and next actionable step display.
- **Habits (`Habits`):** Daily/weekly/custom-day schedules, archive/restore, consecutive scheduled-day streaks, and a 2027 annual consistency heatmap.
- **Health & Wellness (`Health`):** Workout logger with editable exercise library, water glass tracker with configurable target, overnight-safe sleep tracker + 7-day bar chart, manual steps/active minutes, wellness check-in, and 7D/30D dual-line trend chart.
- **Insights (`Insights`):** `7D`, `30D`, `90D`, and `Year` analytics, 8 KPI cards, line & bar charts, Weekly & 2027 Annual review dialogs, and 7 achievement badges.
- **Journal (`Journal`):** Daily Reflections, Gratitude, and Free-Form Notes with prompts, tags, search/date filters, and debounced auto-save.
- **Focus Studio (`Focus`):** Wall-clock Pomodoro timer (`Focus`, `Short Break`, `Long Break`), distraction-free zen mode, session history, procedural ambient audio engine (*Rain*, *Ocean*, *Forest*, *Soft Piano*, *Meditation Atmosphere*, *Focus Ambience*), SFX chimes, and local audio file import.
- **Profile, Search & Settings:** Global Command Centre search modal, profile photo picker via Android Photo Picker (`PickVisualMedia`), 7 themes (including custom hex colors), 7 visual atmospheres + custom background picker, reduced motion toggle, configurable Life Score weights, life areas, in-app reminders + optional Android notification permission (`POST_NOTIFICATIONS`), SAF JSON backup/restore (Merge & Replace), paste JSON restore, 4 formula-safe CSV exports, and two-step `CLEAR` wipe.

---

## Dynamic Life Score Engine

| Component | Default Weight | Scoring Basis |
| :--- | :---: | :--- |
| **Daily Habits** | 30% | Completed vs. scheduled habits for that weekday |
| **Daily Priorities** | 25% | Completed Top 3 MITs (or daily tasks if no MITs set) |
| **Health Activities** | 20% | Hydration, sleep, activity, and workout (if scheduled/logged) |
| **Goal Progress** | 15% | Average progress across active goals |
| **Daily Reflection** | 10% | Saved daily reflection entry |

Weights can be customised or toggled off in **Settings**; disabled or unscheduled categories redistribute proportionally. Reaching `100/100` triggers the Mastered Day celebration overlay and optional chime.

---

## Architecture & Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host activity & LifeOSTheme
├── LifeOSApplication.kt             # Application container & repository bootstrap
├── audio/
│   └── ProceduralAudioEngine.kt     # AudioTrack PCM synthesis (6 soundscapes + SFX) & local playback
├── data/
│   ├── Entities.kt                  # 18 Room entities matching SubinLifeOS schema
│   ├── LifeOSDao.kt                 # Reactive Flow + suspend CRUD queries
│   ├── LifeOSDatabase.kt            # Room singleton (SubinLifeOS.db)
│   ├── LifeOSRepository.kt          # Seeding, recurring tasks, Life Score, search, JSON/CSV backup
│   └── LifeOSUtils.kt               # Constants, date helpers, and shared models
├── notifications/
│   └── ReminderNotifier.kt          # Notification channel & Android 13+ permission check
├── ui/
│   ├── LifeOSAppShell.kt            # Adaptive NavBar/Rail, top bar, search & reminders modals, NavHost
│   ├── components/
│   │   └── CommonComponents.kt      # GlassCard, GlowingScoreRing, Canvas charts, celebration overlay
│   ├── screens/
│   │   ├── SplashAndOnboarding.kt   # Splash screen & 6-step onboarding wizard
│   │   ├── DashboardScreen.kt       # Mission Control dashboard
│   │   ├── PlannerScreen.kt         # Daily Planner & MITs
│   │   ├── CalendarScreen.kt        # 3D Calendar & Date Inspector
│   │   ├── GoalsAndHabitsScreens.kt # Annual Goals & Habit Tracker + Heatmap
│   │   ├── HealthScreen.kt          # Workouts, Water, Sleep, Activity & Wellness
│   │   ├── InsightsScreen.kt        # Analytics, Reviews & Achievements
│   │   ├── JournalAndFocusScreens.kt# Journal & Pomodoro Focus Studio
│   │   └── ProfileAndSettingsScreens.kt # Profile, Themes, Backup/Export & Settings
│   └── theme/
│       └── Theme.kt                 # 7 themes, 7 atmospheres & LocalLifeOSPalette
└── viewmodel/
    └── LifeOSViewModel.kt           # Unified MVVM state, timers, audio, file import & actions
```

### Local Room Database (`SubinLifeOS.db`)

18 entities matching the original IndexedDB stores:
`profile`, `settings`, `goals`, `milestones`, `habits`, `habitLogs`, `tasks`, `workouts`, `workoutLogs`, `hydrationLogs`, `sleepLogs`, `activityLogs`, `moodLogs`, `journalEntries`, `calendarEvents`, `dailyScores`, `focusSessions`, `audioAssets`.

---

## Differences & Limitations vs. Web PWA

- **Offline-First Native App:** The PWA service worker, web manifest, and install banners are replaced by native Android packaging.
- **Audio Synthesis:** Browser Web Audio API is replaced by native `AudioTrack` PCM synthesis and `MediaPlayer` for imported local audio files.
- **Notifications:** In-app reminders and manual Android notification channel/permission (`POST_NOTIFICATIONS`) are implemented. Background scheduled alarms (`AlarmManager` / `WorkManager`) are not yet added.
- **Backups:** JSON backup/restore via Android Storage Access Framework (SAF) covers all structured data records; binary profile photos, custom background images, and imported audio files remain local on-device and are excluded from JSON exports.
- **3D Calendar Interaction:** Desktop mouse-hover tilt is replaced by touch-drag perspective tilt (with an accessible Flat Mode toggle).

---

## Building the App

Open the project in Android Studio or build from the command line with Gradle:

```bash
./gradlew :app:assembleDebug
```

Requires Android SDK 36 (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`).

---

## About the Author & Copyright

**Subin Khullar**  
*Patent Professional · Software Engineer · Data Science Expert · Published Author · Content Creator*

**Copyright © 2026 Subin Khullar. All rights reserved.**
