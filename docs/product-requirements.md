# Product Requirements — Effort Logs

**Document Status:** Active Product Specification (aligned with actual source code as of `v1.0` / Room schema `v3`).  
**Baseline Rule:** Behaviors marked **[Implemented]** reflect verified source code. Behaviors marked **[Planned]** represent deferred or incomplete specifications tracked in [Development Roadmap](development-roadmap.md).

---

## 1. Architecture & Connectivity Model (Hybrid Offline-First + Opt-in Local AI)

- **FR-HYB-01 [Implemented]:** All core workflows—tasks, habits, journal entry, rule-based NLP, Quick Move, Focus Sprint, Box Breathing, Effy/Shop progression, statistics, insights, PNG receipt export, reminders, and widget—must operate fully offline using local Room SQLite (`effort_log.db`) and `SharedPreferences` (`effort_log_settings`).
- **FR-HYB-02 [Implemented]:** The application declares `android.permission.INTERNET` and `android:networkSecurityConfig="@xml/network_security_config"` solely to communicate with an optional, user-configurable **LocalChat AI Server** (`LocalChatApiClient`) for AI Coach chat and streaming AI Smart Plan generation.
- **FR-HYB-03 [Implemented]:** Network AI features must be gated behind user settings (`aiServerEnabled`, default `true`; `aiServerBaseUrl` defaulting to `http://10.0.2.2:8000`) and must fall back cleanly to offline `PlannerAiEngine` when disabled, timed out (`25s` stream timeout), or unreachable.
- **FR-HYB-04 [Implemented]:** Sharing daily context with AI Coach (`aiShareContextEnabled`) is **off by default** (`false`). When enabled, `BuildDailyAiContextUseCase` sends only the primary goal, task completion counts, up to 4 pending task titles, habit completion counts, and up to 4 pending habit names (capped at 500 characters). Private Effort Journal entries and transcripts are **never** included.

---

## 2. Voice Input (Speech-to-Text)

- **FR-STT-01 [Implemented — Intentional Technical Priority]:** Voice journaling uses Android's built-in `android.speech.SpeechRecognizer` and `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` with no external paid/bundled speech SDK (e.g., Vosk is not used).
- **FR-STT-02 [Implemented — System-First Routing]:** To guarantee reliable operation across OEM ROMs (including Xiaomi/MIUI/HyperOS, Samsung, and Pixel devices where third-party binding to the on-device recognizer frequently fails with `ERROR_CLIENT` or `ERROR_RECOGNIZER_BUSY`), Effort Logs **intentionally prioritizes the system/Google speech recognition service first**:
  1. `JournalScreen` invokes `systemSpeechLauncher` (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) directly when `RECORD_AUDIO` permission is granted.
  2. If the activity launcher cannot start, `VoiceInputManager.startListening()` prefers `GoogleRecognitionService` (`com.google.android.googlequicksearchbox`) when available, then `SpeechRecognizer.createOnDeviceSpeechRecognizer(context)` on Android 12+ (`API 31+`) if available, and finally `SpeechRecognizer.createSpeechRecognizer(context)`.
  3. On `ERROR_CLIENT` or `ERROR_RECOGNIZER_BUSY`, `VoiceInputManager` triggers `onAutoFallback` back to the system speech intent.
- **FR-STT-03 [Implemented]:** Supported speech locales are `en-US` and `vi-VN`, resolved dynamically from `AppLanguage` (`EN`, `VI`, or `SYSTEM`) via `toSpeechLocaleTag()`.
- **FR-STT-04 [Implemented / Partial]:** `RECORD_AUDIO` is requested at runtime when tapping the mic. `VoiceInputManager` invokes `destroy()` in `DisposableEffect` on disposal, and raw audio is never recorded or persisted by the app.
  - *Known Gap **[Planned]**:* Denying `RECORD_AUDIO` currently skips launching speech without displaying a dedicated snackbar/explanation dialog; `ConfirmationDialog` still displays a hardcoded `"94% confidence"` badge instead of dynamic recognizer confidence.

---

## 3. Bilingual Rule-Based Natural Language Processing (NLP)

- **FR-NLP-01 [Implemented]:** `NlpParser` processes editable transcripts or typed text 100% locally in Kotlin without ML libraries or network calls.
- **FR-NLP-02 [Implemented]:** `NlpParser` extracts:
  - **Duration (`Int?` minutes, `1..1440`):** Supports English and Vietnamese idioms (`"half an hour"`, `"nửa tiếng"`, `"1 tiếng rưỡi"` → `90`, `"1 hour 30 minutes"`, `"1h30p"`, `"1.5 hours"`, `"30 mins"`, `"45p"`, and English/Vietnamese number words such as `"thirty minutes"`).
  - **Category (`ActivityCategory`):** Fixed enum `{STUDY, FITNESS, WORK, PERSONAL, OTHER}` matched by `KeywordDictionary` using Unicode-safe boundaries across accented and unaccented Vietnamese and English terms.
  - **Date (`LocalDate`) & Time of Day (`TimeOfDay?`):** Detects `yesterday` / `hôm qua` relative to `baseDate`, and maps morning/afternoon/evening/night phrases in EN and VI to `{MORNING, AFTERNOON, EVENING}`. Defaults `activityDate` to `baseDate` when omitted.
  - **Cleaned Action (`String`):** Strips matched duration/date/time tokens and leading/trailing prepositions (`for`, `in`, `at`, `during`, `trong`, `khoảng`, `lúc`, `vào`).
- **FR-NLP-03 [Implemented / Partial]:** Voice and typed entries always open `ConfirmationDialog` before persistence; cancelling discards the entry without writing to Room.
  - *Known Gaps **[Planned]**:* `ConfirmationDialog` currently initializes null `durationMinutes` to `30` and null `timeOfDay` to `TimeOfDay.MORNING`, and its category chip row omits `ActivityCategory.PERSONAL` (4 chips instead of 5). `EditLogDialog` also renders only `categories.take(3)` (`STUDY`, `FITNESS`, `WORK`).

---

## 4. Core Productivity Entities & Persistence Rules

### 4.1 Tasks (`TaskEntity`)
- **FR-TSK-01 [Implemented]:** Create, edit, toggle completion, and delete daily tasks scoped by `taskDate` (`LocalDate`), optionally grouped by `TimeOfDay` (`MORNING`, `AFTERNOON`, `EVENING`, or `null` for Any Time).
- **FR-TSK-02 [Implemented]:** Task completion percentage computes `(completed / total) * 100`, safely returning `0` when `total == 0`.
- **FR-TSK-03 [Planned]:** Recurring tasks (`isRecurring` auto-generation across new calendar days) are not yet implemented in `TaskEntity` / `TaskViewModel`.

### 4.2 Habits (`HabitEntity` & `HabitCompletionEntity`)
- **FR-HAB-01 [Implemented]:** Create, edit, toggle daily completion, and delete habits with `name`, optional `cue`, `targetCompletionsPerWeek` (`1..7`), `frequencyType` (`DAILY`, `SPECIFIC_DAYS`, `WEEKLY_TARGET`), and `targetDays` (comma-separated ISO weekday numbers `1..7`).
- **FR-HAB-02 [Implemented]:** Enforce `UNIQUE(habitId, completedDate)` and `ON DELETE CASCADE` on `habit_completions`. Compute `currentStreak` and `bestStreak` dynamically from completion history rather than caching duplicate streak columns.
- **FR-HAB-03 [Implemented / Partial]:** `calculateStreaks()` preserves streaks across non-scheduled rest days for `SPECIFIC_DAYS`.
  - *Known Gaps **[Planned]**:* `WEEKLY_TARGET` (`X / Week`) currently reuses consecutive-day streak logic rather than weekly quota streaks, and `EVERY_N_DAYS` intervals are not yet supported. `TaskViewModel` and `HabitViewModel` currently read `LocalDate.now()` instead of `DateUtils.getEffectiveDate(startOfDayHour)`.

### 4.3 Effort Journal (`ActivityLogEntity`)
- **FR-JRN-01 [Implemented]:** Save, edit, and delete activity logs with `rawInput`, `inputType` (`TEXT` | `VOICE`), `detectedAction`, `category`, `durationMinutes?`, `activityDate`, `timeOfDay?`, `activityTimestamp?`, and `loggedAt`. View entries on a 7-day calendar strip with activity dots and Effort Echo flashbacks (7 or 30 days ago).
- **FR-JRN-02 [Planned]:** Keyword search across logs and a DatePicker/TimePicker in `EditLogDialog` to edit `activityDate` / `activityTimestamp` are deferred to future releases.

---

## 5. Companion, Wellness, Rewards, Stats & System Integration

- **FR-CMP-01 [Implemented]:** Display living Canvas companion **Effy** on `TodayScreen` inside 1 of 6 selectable `HabitatTheme` backdrops (`ScenicHabitatCanvas`) with automatic `MORNING` / `AFTERNOON` / `SUNSET` / `NIGHT` lighting, 4 XP evolution stages (`0–59`, `60–159`, `160–319`, `320+`), dynamic moods, Streak Shields (`+1` per `150 XP`, max `3`), and Rescue Mode after `19:00` when progress `< 30%`.
- **FR-REW-01 [Implemented]:** Award Effort Coins (`SettingsManager.awardCoins` / `awardCoinsOnce`) with daily anti-farming keys for Tasks (`+10`), Habits (`+15`), Quick Moves (`+20`), Focus Sprints (`+25`), Box Breathing (`+10`), Journal saves (`+10`), and 100% Daily Completion Bonus (`+30`), plus a `50` coin welcome bonus. Spend coins in `ShopSheet` (`34` catalog items across `MascotCatalog`) and equip in `WardrobeBagSheet`.
- **FR-WLN-01 [Implemented]:** Provide offline **Quick Move Roulette** (`24` EN/VI exercises across `AT_DESK`, `ENERGIZE`, `STRENGTH`, `STRETCH` with anti-repeat exclusion of the last 3 IDs), **Focus Sprint** (`10`, `15`, `25`, `45` min), and **Box Breathing** (`4` cycles of `4-4-4-4` seconds) with optional user-confirmed Journal logging.
- **FR-STA-01 [Implemented / Partial]:** Display `Today` / `Week` / `All` (currently maps to month logs in `StatsScreen`) filters, Monday–Sunday weekly task/habit stats, period-over-period weekly task delta, 28-day (`4×7`) activity heatmap, `PersonalInsightsEngine` correlation cards, and `1080×1350` PNG export/share (`Daily Receipt`, `Weekly`, `Monthly`) via `MediaStore` (`Pictures/EffortLogs`) and `FileProvider`.
  - *Known Gap **[Planned]**:* Interactive tap-to-inspect popup on heatmap tiles is not implemented.
- **FR-SYS-01 [Implemented / Partial]:** Support instant `EN` / `VI` / `SYSTEM` switching, `LIGHT` / `DARK` / `SYSTEM` theme, `reduceMotion`, synthesized `SoundPool` effects (`11` effects, auto-muted when ringer is not normal), 4-step Onboarding, `AlarmManager` daily reminders + `BootReceiver`, home screen `EffortLogWidgetProvider`, JSON/CSV share export of `activity_logs`, and 2-step Wipe All Data.
  - *Known Gaps **[Planned]**:* Runtime `POST_NOTIFICATIONS` prompt on Android 13+, customizable reminder time pickers and immediate `ReminderScheduler.scheduleAll()` on toggle in `ProfileScreen`, `EffortLogWidgetProvider` showing 3 live tasks from Room, and saving full JSON/CSV backups directly to `Downloads`.

---

## 6. Non-Functional Requirements (NFRs)

| ID | Category | Requirement | Current Verification Status |
|---|---|---|---|
| **NFR-01** | Offline Core | All non-AI-server features must work in Airplane Mode without network dependency; AI server calls must degrade gracefully to offline fallback. | Implemented by design (Room + local engines + `PlannerAiEngine` fallback). |
| **NFR-02** | Platform Compatibility | Support Android `API 24+` (`minSdk = 24`, `targetSdk = 35`, `compileSdk = 35`) with edge-to-edge layout, Light/Dark themes, and `Reduce Motion` accessibility. | Configured in `app/build.gradle.kts`, `MainActivity.kt`, and `Theme.kt`. |
| **NFR-03** | Deterministic Parsing & Calculations | NLP parsing (`>= 80%` accuracy target), streak calculations, `DateUtils`, coin rewards, and prompt parsers must remain deterministic and covered by JUnit 4 unit tests. | Verified via 22 unit test files (`96` `@Test` cases); `NlpParserTest` asserts `>= 80%` across 40 EN cases. |
| **NFR-04** | Data Integrity | Room schema upgrades must use non-destructive migrations (`MIGRATION_1_2`, `MIGRATION_2_3`). Downgrade fallback applies only on version downgrade. | Implemented in `AppDatabase.kt`; automated migration tests are **[Planned]**. |
| **NFR-05** | Privacy & Logging Hygiene | Never persist raw voice audio, never log journal/voice transcripts to Logcat, and keep private Journal text excluded from opt-in AI context payloads. | Enforced in `VoiceInputManager`, `BuildDailyAiContextUseCase`, and `ProfileViewModel`. |
| **NFR-06** | Release Network Security | Production release builds must replace hardcoded development `LocalChatServerConfig.BASE_URL` / `APP_KEY` and disable cleartext HTTP traffic in `network_security_config.xml`. | **[Planned]** Release hardening requirement (see [Deployment Guide](deployment-guide.md)). |
