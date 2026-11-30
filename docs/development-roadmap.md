# Development Roadmap — Effort Logs

This roadmap outlines the planned evolution of **Effort Logs** (`RyuuXdd/EffortLogs`) as an independent product. All items below represent **future work**, separated cleanly from the currently verified codebase.

---

## Phase 1 — Correctness, Consistency & UX Fixes (Short-Term)

Target: Resolve known discrepancies between UI, settings, and domain logic without changing the Room v3 schema.

1. **Category Completeness in Journal Dialogs (`FIX-01`, `FIX-02`):**
   - Display all 5 `ActivityCategory` options (`STUDY`, `FITNESS`, `WORK`, `PERSONAL`, `OTHER`) in both `ConfirmationDialog` and `EditLogDialog`.
   - Preserve `null` `durationMinutes` and `null` `timeOfDay` in `ConfirmationDialog` when NLP does not detect them (or clearly label user defaults), and remove/replace the hardcoded `"94% confidence"` badge.
2. **`startOfDayHour` Consistency Across ViewModels (`FIX-03`):**
   - Inject `SettingsManager` (or `startOfDayHour` flow) into `TaskViewModel` and `HabitViewModel` so checklist dates, habit completion checks, and streak calculations honor the user's configured day boundary consistently with `StatsViewModel`.
3. **Reminders & Android 13+ Permissions (`FIX-04`, `PBI-16`):**
   - Dynamically display actual configured reminder hours in `ProfileScreen`, expose the `journalReminderEnabled` toggle and hour pickers, call `ReminderScheduler.scheduleAll()` immediately on setting changes, and request `POST_NOTIFICATIONS` at runtime on API 33+.
4. **Voice Permission Denial Feedback & Stats Label Alignment (`PBI-08`, `FIX-06`):**
   - Show an explicit non-blocking snackbar/prompt when `RECORD_AUDIO` is denied, explaining how to use manual text input or enable mic access.
   - Align `StatsScreen`'s 3rd period tab label (`This Month` vs `All Time`) with the underlying monthly query.
5. **Backup & Storage Accuracy (`FIX-05`):**
   - Compute real `effort_log.db` file size in `ProfileViewModel`, count all tasks in storage metrics, and escape JSON/CSV fields properly.

---

## Phase 2 — Deferred Core Backlog Completion (Mid-Term)

Target: Complete valuable features from the original product backlog that were deferred during initial sprints.

1. **Recurring Tasks (`PBI-03`):**
   - Add Room migration `3 -> 4` (preserving all user data and exporting Room schemas via `ksp { arg("room.schemaLocation", ...) }`) to support recurring task templates or recurrence metadata and automatic daily instantiation.
2. **Flexible Habit Frequencies & Streak Modes (`PBI-07`):**
   - Implement true weekly-quota streak evaluation for `WEEKLY_TARGET` (`X / Week`) and interval-based habits (`EVERY_N_DAYS`).
3. **Full Journal Time Editing & Search (`PBI-05`, `PBI-06`):**
   - Add DatePicker/TimePicker to `EditLogDialog` for editing `activityDate` and `activityTimestamp`, plus local keyword filtering on `JournalScreen`.
4. **Interactive Heatmap & Live Home Widget (`PBI-13`, `PBI-15`):**
   - Enable tapping cells in `StatsScreen`'s heatmap to inspect that day's logs/tasks, expand heatmap range if desired, and upgrade `EffortLogWidgetProvider` to display up to 3 pending tasks for the current period, refresh on task updates, and open Voice Input directly when tapped via mic.
5. **Full Personal Data Export to `Downloads` (`PBI-12`):**
   - Export tasks, habits, habit completions, and activity logs together into timestamped JSON/CSV files saved cleanly via `MediaStore.Downloads` / SAF, with optional Share Sheet handoff.

---

## Phase 3 — Quality, Security Hardening & Standalone Growth (Long-Term)

1. **Automated Testing Expansion:**
   - Enable `exportSchema = true` in `AppDatabase` and add Room `MigrationTestHelper` verification tests.
   - Add Jetpack Compose UI tests in `app/src/androidTest/` covering onboarding, task/habit toggling, journal NLP confirmation, and 2-step data wipe.
   - Add ViewModel unit tests for `TaskViewModel`, `HabitViewModel`, `JournalViewModel`, `StatsViewModel`, and `ProfileViewModel`.
2. **Release & Security Hardening:**
   - Move `LocalChatServerConfig.BASE_URL` and `APP_KEY` out of hardcoded defaults into `BuildConfig` / flavor or user-only runtime config.
   - Restrict `network_security_config.xml` to HTTPS in release builds (keeping cleartext allowed only in `debug` builds for `10.0.2.2` / LAN testing).
   - Enable R8 (`isMinifyEnabled = true`) with verified ProGuard/keep rules and configure explicit `backup_rules.xml` / `data_extraction_rules.xml`.
3. **Repository Hygiene & Product Polish:**
   - Remove the legacy `app/src/main.zip` archive after verifying no build scripts depend on it.
   - Add an `in-app` or documentation-linked guide for self-hosting the companion LocalChat AI server.
