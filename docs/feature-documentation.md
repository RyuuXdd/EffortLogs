# Feature Documentation — Effort Logs

This document describes the **actual implemented behavior** of every feature shipped in the current codebase.

---

## 1. Onboarding (`feature/onboarding`)
- **4-Step Walkthrough:** [`OnboardingScreen.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/onboarding/presentation/OnboardingScreen.kt) displays 4 bilingual (`EN`/`VI`) slides featuring animated `ScenicHabitatCanvas` + `EffortMascot` previews across all 4 evolution stages (`Today & Mascot`, `Coins & Outfits`, `Quick Move & Focus`, `100% Offline Journal`).
- **Trigger & Replay:** Shown automatically when `!appSettings.hasSeenOnboarding`, and replayable anytime from Settings (`Replay`).

---

## 2. Today Dashboard & Living Companion (`feature/today`, `core/ui`)
- **Scenic Companion Stage (`GoalCompanionCard.kt`):**
  - Renders [`ScenicHabitatCanvas`](../app/src/main/java/com/nguyenbaolong/myapplication/core/ui/ScenicHabitatCanvas.kt) across **6 themes** (`sunny_meadow`, `cozy_study_loft`, `autumn_riverside`, `snowy_hollow`, `hanoi_lantern_night`, `starlight_aurora`) with time-of-day sky palettes (`MORNING` 5–10, `AFTERNOON` 11–16, `SUNSET` 17–19, `NIGHT` 20–4).
  - Renders [`EffortMascot`](../app/src/main/java/com/nguyenbaolong/myapplication/core/ui/EffortMascot.kt) (**Effy**) with 4 XP stages:
    - Stage 1 (`0–59 XP`): *Effort Sprout*
    - Stage 2 (`60–159 XP`): *Growing Sapling*
    - Stage 3 (`160–319 XP`): *Blooming Tree*
    - Stage 4 (`320+ XP`): *Cosmic Guardian*
  - Dynamic moods (`CHEERING`, `HAPPY`, `SLEEPY`, `IDLE`, `WORKOUT`) + Tap-to-Cheer speech bubble + `EFFY_CHEER` chime.
- **Unified Semantic Progress Ring:** Combines today's tasks and core habits (`<50%` Crimson Red, `50–69%` Amber, `>=70%` Emerald Green). Reaching `100%` triggers `FullScreenConfettiOverlay`, `CELEBRATION` sound, and `+30` Coins (`daily_all_done_<epochDay>`).
- **Streak Shields & Rescue Mode:**
  - `+1` Streak Shield every `150 XP` (capped at `3`).
  - Anti-Guilt Rescue Mode pill appears when `hourOfDay >= 19` and `completionPercentage < 30`, offering a quick-move CTA.
- **4-Tile Action Strip:** Direct launchers for `Quick Move`, `Focus`, `AI Plan`, and `Journal`, plus a compact `Tasks` / `Habits` preview list.

---

## 3. Planner: Daily Schedule, Core Habits & AI Smart Plan (`feature/planner`, `feature/task`, `feature/habit`)
- **Daily Schedule (`TaskScreen.kt`):**
  - Displays tasks grouped into `Morning`, `Afternoon`, `Evening`, and `Any Time` (`timeOfDay == null`).
  - `AddTaskBottomSheet` supports task title, optional `TimeOfDay`, and optional quick duration chips (`15m`, `30m`, `45m`, `60m` appended to title).
  - Completing a task awards `+10 XP` and `+10` Coins once per `task_<id>` per day.
- **Core Habits (`HabitScreen.kt`):**
  - 7-day `This week` header (`M T W T F S S`) plus individual habit cards with per-habit 7-day completion pills and flame streak counter.
  - `HabitDialog` supports `Habit Name`, `Cue / Context`, and 3 frequency modes: `DAILY`, `SPECIFIC_DAYS` (`1..7`), and `WEEKLY_TARGET` (`1..7 times`).
  - Completing a habit awards `+15 XP` and `+15` Coins once per `habit_<id>` per day.
- **AI Smart Plan (`AiProposalSheet.kt`):**
  - Accepts a goal prompt or 4 quick ideas (`5K Running`, `Study Kotlin`, `Better Sleep`, `Deep Work`).
  - Streams progressive plan items from LocalChat AI via `BuildAiPlanPromptUseCase` (pipe-delimited `T|...` / `H|...`, JSON, or bullet fallback) and falls back automatically to offline [`PlannerAiEngine`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/planner/domain/PlannerAiEngine.kt) when disabled/offline/timed out.
  - Users toggle individual tasks/habits before batch-inserting into `TaskViewModel` and `HabitViewModel`.

---

## 4. Effort Coins, Boutique Shop & Wardrobe Bag (`feature/rewards`, `feature/shop`)
- **Effort Economy (`CoinRewardEngine.kt`):**
  - Welcome bonus: `50` coins.
  - Anti-farming daily-keyed awards (`awardCoinsOnce`): Task (`+10`), Habit (`+15`), Journal save (`+10`), Daily 100% All-Done (`+30`).
  - Repeatable session awards (`awardCoins`): Quick Move (`+20`), Focus Sprint (`+25`), Box Breathing (`+10`).
  - Global top banner (`CoinRewardNotificationHost`) animates coin gains.
- **Shop & Wardrobe (`MascotCatalog.kt`, `ShopSheet.kt`, `WardrobeBagSheet.kt`):**
  - `34` Canvas-rendered items across 4 shop tabs (`Outfits`, `Props`, `Colors`, `Habitats`) and 6 slots (`HEADWEAR`, `EYEWEAR`, `NECK_OUTFIT`, `HANDHELD`, `FEATHER_COLOR`, `HABITAT`), including 6 default free items.
  - Live Try-On stage lets users preview any cosmetic on Effy before buying or equipping.

---

## 5. Quick Move, Focus Sprint & Box Breathing (`feature/quickmove`, `feature/focus`)
- **Quick Move Roulette (`QuickMoveEngine.kt`, `QuickMoveSheet.kt`):**
  - `24` zero-equipment micro-exercises (`6` each in `AT_DESK`, `ENERGIZE`, `STRENGTH`, `STRETCH`), `30s–90s`, bilingual EN/VI.
  - `pickRandomExercise()` avoids repeating the last `3` exercise IDs.
  - Completing an exercise records `quickMovesTodayCount`, awards `+15 XP` and `+20` Coins, and allows 1-tap logging to Journal as `FITNESS`.
- **Focus Sprint & Box Breathing (`FocusSprintUtils.kt`, `FocusSprintSheet.kt`):**
  - **Focus Sprint:** Preset durations `10m`, `15m`, `25m`, `45m`, quick focus suggestions, live countdown, awards `+20 XP` and `+25` Coins when elapsed `>= 10s`, and routes into `ConfirmationDialog` to optionally save a Journal entry.
  - **Box Breathing:** `4` cycles of `4-4-4-4` (`Inhale` → `Hold` → `Exhale` → `Hold`) with animated orb scaling (`0.58f..1.0f`), haptic phase cues, `BREATHE_TRANSITION` bowl swell, `+10 XP`, and `+10` Coins.

---

## 6. Bilingual Journal, Voice STT & Rule-Based NLP (`feature/journal`)
- **7-Day Calendar Strip & Effort Echo:** Navigate weeks, jump to Today, see dot indicators for dates with logs, and view a dismissible Effort Echo card from 7 or 30 days ago.
- **Voice & Text Capture:**
  - `JournalScreen` prioritizes `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` (`en-US` / `vi-VN` based on `AppLanguage`) and falls back to `VoiceInputManager` (`GoogleRecognitionService` → API 31+ on-device recognizer → default `SpeechRecognizer`).
  - Both voice transcripts and typed text run through [`NlpParser`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/journal/domain/NlpParser.kt) + [`KeywordDictionary`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/journal/domain/KeywordDictionary.kt) and open [`ConfirmationDialog`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/journal/presentation/ConfirmationDialog.kt) with animated waveform, Energy Pulse selector (`HIGH`, `STEADY`, `LOW`), and editable fields.
  - Saving awards `+10` Coins (`journal_<id>`) and optionally persists `EnergyLevel` in `SettingsManager`.

---

## 7. AI Coach (`feature/ai`)
- **Conversational Sheet (`AiCoachSheet.kt`, `AiCoachViewModel.kt`):**
  - Streaming SSE chat against LocalChat server (`/chat/stream` with `/chat` fallback) using `MarkdownTextParser` for rich formatting, `Stop` cancellation (closes HTTP socket immediately via `awaitClose`), `Retry`, and health indicator (`/health`).
  - **Turn into Plan:** Allows converting AI Coach replies into an interactive `ProposalPlan` via `BuildAiPlanPromptUseCase.parseProposalPlanFromReply`.
  - **Opt-in Context:** Toggleable `Share today's tasks & habits` (default `false`); never transmits Journal text.

---

## 8. Stats, Personal Insights & PNG Receipt Export (`feature/stats`)
- **Metrics (`StatsViewModel.kt`, `StatsScreen.kt`):**
  - Uses `DateUtils.getEffectiveDate(startOfDayHour)` for effective today, Monday–Sunday week boundaries, and month boundaries.
  - Computes task completion rates, real week-over-week task completion delta (`weekTaskDelta`), habit consistency (`%` of weekly target sum), best streak, category breakdowns, most active day, and 28-day (`4×7`) Activity Heatmap.
- **Personal Insights (`PersonalInsightsEngine.kt`):** Generates up to 3 on-device insights (`STARTER` if `< 3` logs, otherwise `ENERGY_PATTERN` / `PEAK_TIME`, `TOP_CATEGORY`, and `FITNESS_BOOST` comparing task completion on fitness days vs non-fitness days).
- **Shareable `1080×1350` PNG Cards (`ActivitySummaryCard.kt`):**
  - Three modes: `Daily Receipt` (serrated thermal paper aesthetic with Effy vector stamp, itemized completed items, totals, and barcode), `This Week`, and `This Month`.
  - Saves to `Pictures/EffortLogs` via `MediaStore` or shares offline via `FileProvider` (`cacheDir/images/effort_summary_share.png`).

---

## 9. Reminders, Home Widget, Audio, i18n & Privacy (`reminder`, `widget`, `profile`, `core/audio`, `core/i18n`)
- **Reminders:** [`ReminderScheduler`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/reminder/ReminderScheduler.kt) schedules inexact repeating daily `RTC_WAKEUP` alarms for tasks (`1001`), habits (`1002`), and journal (`1003`), re-registered on device boot by `BootReceiver`.
- **Home Widget:** [`EffortLogWidgetProvider`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/widget/EffortLogWidgetProvider.kt) displays period-aware motivational copy (`Morning Plan`, `Afternoon Focus`, `Evening Reflection`, `Night Rest`) and launches `MainActivity` into the `Journal` route (`EXTRA_START_VOICE`).
- **Audio & i18n:** `SoundEffectManager` synthesizes 11 cached WAV chimes (`Soft` `35%`, `Balanced` `70%`, `Crisp` `100%`) and respects Android Silent/Vibrate mode. `EnStrings` / `ViStrings` switch immediately via `CompositionLocal`.
- **Settings & Privacy (`ProfileScreen.kt`):** Instant Language, Start-of-Day Hour (`00:00–23:00`), Theme (`Light`/`Dark`/`System`), Reduce Motion, Sound Effects, AI Server enable/URL/test connection/context-sharing toggles, About & Privacy summary, Reminder switches, JSON/CSV share export of `activity_logs`, and 2-step Wipe All Data (clears all 4 Room tables + all `SharedPreferences`).
