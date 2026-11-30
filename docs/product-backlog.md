# Product Backlog — Effort Logs

This backlog consolidates the original 18 Product Backlog Items (`PBI-01`–`PBI-18`) with all post-MVP standalone product capabilities and known maintenance items, tagged strictly against verified source code.

**Status Legend:**
- `Implemented` — Fully present and functional in the current codebase.
- `Partial` — Core feature exists, but specific acceptance criteria remain unimplemented or inconsistent.
- `Deferred` — Planned in earlier documentation but not yet implemented.
- `Bugfix` — Verified defect or UI inconsistency in existing code.

---

## 1. Original Core Backlog (`PBI-01` – `PBI-18`)

| Priority | ID | Epic | Summary | Status | Code Reference & Notes |
|---|---|---|---|---|---|
| P1 | **PBI-01** | Data Storage | Local Room SQLite DB (`effort_log.db` v3) + `SharedPreferences` | **Implemented** | `AppDatabase.kt`, `SettingsManager.kt` (note: app now also supports opt-in LocalChat AI over `INTERNET`) |
| P1 | **PBI-02** | UI/UX & Navigation | Single-activity Compose M3 shell + 5-tab `FloatingBottomNavDock` | **Implemented** | `AppNavigation.kt` (`Today`, `Planner`, `Journal`, `Stats`, `Settings`) |
| P1 | **PBI-03** | Task Management | Daily checklist CRUD by `TimeOfDay` + recurring tasks | **Partial** | CRUD & periods implemented in `TaskScreen.kt`; `isRecurring` auto-generation is **Deferred** |
| P1 | **PBI-04** | Task Management | Toggle completion & automatic progress % (safe on 0 tasks) | **Implemented** | `TodayScreen.kt`, `TaskScreen.kt`, `TaskProgressCalculationTest.kt` |
| P1 | **PBI-05** | Daily Journal | Text journal CRUD, category/duration, 7-day strip, NLP confirmation | **Implemented** | `JournalScreen.kt`, `JournalViewModel.kt`, `ConfirmationDialog.kt` (keyword search is **Deferred**) |
| P1 | **PBI-06** | Time Tracking | Auto `loggedAt` timestamp & manual date/time editing | **Partial** | `loggedAt` auto-set and `activityDate` adjustable in `ConfirmationDialog`; `EditLogDialog` lacks DatePicker/TimePicker for `activityDate`/`activityTimestamp` |
| P2 | **PBI-07** | Habit Tracking | Recurring habits, `cue`, weekly tracker, dynamic streaks | **Partial** | `DAILY`, `SPECIFIC_DAYS` (rest-day safe), `WEEKLY_TARGET` UI implemented; `EVERY_N_DAYS` & weekly-quota streak math are **Deferred** |
| P2 | **PBI-08** | Voice Input | Offline-capable bilingual STT (`en-US` / `vi-VN`) | **Implemented** | `JournalScreen.kt`, `VoiceInputManager.kt` (intentionally prioritizes system Google Speech before on-device `SpeechRecognizer`; permission-denied UX message needs polish) |
| P2 | **PBI-09** | Rule-Based NLP | Local bilingual parser for action, category, duration, date, period | **Implemented** | `NlpParser.kt`, `KeywordDictionary.kt` (`>= 80%` tested in `NlpParserTest.kt` & `NlpParserVietnameseTest.kt`) |
| P2 | **PBI-10** | User Confirmation | Editable confirmation screen prior to DB persistence | **Partial** | `ConfirmationDialog.kt` prevents auto-save, but defaults `null` duration/timeOfDay (`30m`/`MORNING`), hardcodes `"94% confidence"`, and omits `PERSONAL` chip |
| P2 | **PBI-16** | Reminders | Daily notifications via `AlarmManager` + `BOOT_COMPLETED` | **Partial** | `ReminderScheduler.kt`, `ReminderReceiver.kt`, `BootReceiver.kt`; missing `POST_NOTIFICATIONS` runtime prompt, `ProfileScreen` time pickers, journal toggle, and immediate reschedule on toggle |
| P3 | **PBI-11** | Smart Statistics | Completion rates, category totals & durations across periods | **Implemented** | `StatsViewModel.kt`, `StatsScreen.kt` (note: 3rd filter label `All Time` maps to monthly aggregates) |
| P3 | **PBI-13** | Visual Progress | Daily semantic Progress Ring & Activity Heatmap | **Partial** | Progress Ring + 28-day (`4×7`) heatmap implemented; cell-tap detail popup is **Deferred** |
| P3 | **PBI-14** | Insights | Automated effort insights & honest empty/starter states | **Implemented** | `PersonalInsightsEngine.kt` (Energy Pulse, Peak Window, Top Focus, Movement Boost) |
| P3 | **PBI-18** | Progress Sharing | Offline `1080×1350` PNG summary & Daily Receipt via `MediaStore` / `FileProvider` | **Implemented** | `ActivitySummaryCard.kt`, `file_paths.xml` |
| P3 | **PBI-15** | Home Widget | Time-of-day widget + quick voice launch | **Partial** | `EffortLogWidgetProvider.kt` updates static text for 4 periods and opens `Journal`; live 3-task list & auto-triggering mic dialog are **Deferred** |
| P3 | **PBI-17** | Settings | Theme, `startOfDayHour` (00:00–23:00), instant language, sound, motion | **Partial** | Implemented in `SettingsManager.kt` & `ProfileScreen.kt`; `TaskViewModel` & `HabitViewModel` do not yet apply `startOfDayHour` |
| P3 | **PBI-12** | Privacy & Backup | Record counts, JSON/CSV export, 2-step Wipe All Data | **Partial** | 2-step Wipe All Data implemented; export shares `activity_logs` text via `ACTION_SEND` instead of full-DB files to `Downloads`; `taskCount` in `ProfileViewModel` counts only today's tasks |

---

## 2. Shipped Post-MVP Product Capabilities (`PROD-01` – `PROD-08`)

These capabilities exist in the current codebase beyond the original 18 academic PBIs:

| ID | Feature Area | Summary | Status | Code Reference |
|---|---|---|---|---|
| **PROD-01** | Living Companion | Pure-Canvas **Effy** mascot (4 XP stages, moods, Tap-to-Cheer), 6 `HabitatTheme` backdrops, Streak Shields, Rescue Mode | **Implemented** | `EffortMascot.kt`, `ScenicHabitatCanvas.kt`, `GoalCompanionCard.kt`, `TodayScreen.kt` |
| **PROD-02** | Effort Economy & Shop | `CoinRewardEngine` (same-day anti-farming), global reward toast, 34-item `MascotCatalog`, `ShopSheet`, `WardrobeBagSheet` | **Implemented** | `CoinRewardEngine.kt`, `MascotCatalog.kt`, `ShopSheet.kt`, `WardrobeBagSheet.kt` |
| **PROD-03** | Quick Move Roulette | 24 bilingual micro-exercises across 4 categories, anti-repeat shuffle, live timer, Fitness Journal logging | **Implemented** | `QuickMoveEngine.kt`, `QuickMoveSheet.kt` |
| **PROD-04** | Focus & Breathing | Focus Sprint (`10`/`15`/`25`/`45`m) and 4-4-4-4 Box Breathing orb with haptic cues and Journal confirmation | **Implemented** | `FocusSprintUtils.kt`, `FocusSprintSheet.kt` |
| **PROD-05** | Hybrid AI Coach & Plan | Opt-in `LocalChatApiClient` HTTP/SSE chat + streaming pipe-delimited plan generation with offline `PlannerAiEngine` fallback | **Implemented** | `feature/ai/*`, `PlannerAiEngine.kt`, `AiProposalSheet.kt` |
| **PROD-06** | Tactile Acoustic Audio | `SoundEffectManager` + `SoundEffectSynthesizer` synthesizing 11 cached 44.1 kHz WAV chimes via `SoundPool` | **Implemented** | `SoundEffect.kt`, `SoundEffectManager.kt`, `SoundEffectSynthesizer.kt` |
| **PROD-07** | Bilingual Instant i18n | Runtime `EN` / `VI` / `SYSTEM` switching via `LocalAppStrings` without Activity restart | **Implemented** | `AppLanguage.kt`, `AppStrings.kt`, `EnStrings.kt`, `ViStrings.kt` |
| **PROD-08** | Onboarding & Journal Extras | 4-step `OnboardingScreen`, `EnergyLevel` tags, 7/30-day Effort Echo flashbacks | **Implemented** | `OnboardingScreen.kt`, `SettingsManager.kt`, `JournalViewModel.kt` |

---

## 3. Known Defects & Technical Debt (`FIX-01` – `FIX-06`)

| ID | Severity | Description | Code Location |
|---|---|---|---|
| **FIX-01** | Medium | `EditLogDialog` defines 5 categories but renders `categories.take(3)`, hiding `PERSONAL` and `OTHER` | `JournalScreen.kt:1073` |
| **FIX-02** | Medium | `ConfirmationDialog` category row omits `ActivityCategory.PERSONAL`, forces `durationMinutes ?: 30` and `timeOfDay ?: MORNING`, and hardcodes `"94% confidence"` | `ConfirmationDialog.kt:78-79, 242, 376-381` |
| **FIX-03** | Medium | `TaskViewModel` and `HabitViewModel` use `LocalDate.now()` instead of `DateUtils.getEffectiveDate(startOfDayHour)` | `TaskViewModel.kt:14`, `HabitViewModel.kt:37` |
| **FIX-04** | Medium | `ProfileScreen` hardcodes reminder subtitles (`"08:00 AM"`, `"12:30 PM & 08:00 PM"`) instead of reading `SettingsManager` (`9`, `12`, `20`), omits journal reminder toggle, and does not reschedule alarms on toggle | `ProfileScreen.kt:735-765`, `ProfileViewModel.kt:83-85` |
| **FIX-05** | Low | `ProfileViewModel` computes `taskCount` from today's tasks only, and `ProfileScreen` estimates DB size with a fixed formula; `exportData` builds JSON strings without escaping quotes/newlines | `ProfileViewModel.kt:56, 159-163`, `ProfileScreen.kt:795-796` |
| **FIX-06** | Low | Legacy `app/src/main.zip` (2.8 MB) remains checked into the repository; `StatsScreen` 3rd filter uses `strings.filterAll` (`"All Time"`) while displaying monthly totals | `app/src/main.zip`, `StatsScreen.kt:60-69, 123` |
