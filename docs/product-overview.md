# Product Overview — Effort Logs

## 1. Product Vision & Identity

**Effort Logs** (`com.nguyenbaolong.myapplication`) is an Android personal productivity, habit-building, wellness, and effort-journaling application built with Kotlin and Jetpack Compose (Material 3).

Its core goal is to make daily effort visible without anxiety or cloud lock-in: users organize daily tasks, maintain flexible habits, capture activities via bilingual voice or text, take restorative micro-breaks, and watch a living Canvas companion (**Effy**) grow alongside their consistency.

## 2. Evolution: Group Project to Independent Product

| Dimension | Historical Group Project (Archived) | Current Standalone Product |
|---|---|---|
| **Context** | CS 403 Software Engineering student group project (5 members, 6 weeks, Oct–Nov 2026) | Standalone product independently maintained and evolved |
| **Repository** | `vanduy311005/EffortLog-Android` (archived reference) | [`RyuuXdd/EffortLogs`](https://github.com/RyuuXdd/EffortLogs) |
| **Connectivity Model** | Strict zero-`INTERNET` offline-only MVP | **Hybrid Offline-First + Opt-in Local AI Server** |
| **Language Support** | Initially English-only (`requirements.md`) or Vietnamese-only (`DA_Proposal`) | **Instant Bilingual (`EN` / `VI` / `System`)** UI, STT, and rule-based NLP |
| **Product Scope** | Tasks, Habits, Journal, Basic Stats, Reminders, Widget | Expanded with **Effy Companion**, **6 Scenic Habitats**, **Effort Coins & Shop (34 items)**, **Quick Move (24 exercises)**, **Focus Sprint & Box Breathing**, **Personal Insights**, **Daily Effort Receipt (1080×1350 PNG)**, **Tactile SoundPool SFX**, and **LocalChat AI Coach** |

> Historical records from the university project remain intact in [`docs/archive/original-team-documents/`](archive/original-team-documents/).

## 3. Core Product Pillars

1. **Calm Daily Execution (`Today` & `Planner`):**
   - A single semantic progress ring combines today's tasks and core habits (`< 50%` Red, `50–69%` Amber, `>= 70%` Green).
   - Daily Schedule organizes tasks by period (`Morning`, `Afternoon`, `Evening`, `Any Time`), while Core Habits support `DAILY`, `SPECIFIC_DAYS`, and `WEEKLY_TARGET` (`X / Week`) tracking with rest-day streak protection.
   - Anti-Guilt Rescue Mode offers a gentle nudge after `19:00` when daily completion is under `30%`.
2. **Bilingual Voice & Rule-Based NLP Journaling (`Journal`):**
   - Captures effort via system/on-device speech recognition (`en-US` / `vi-VN`) or manual text input.
   - A deterministic, offline Kotlin `NlpParser` + `KeywordDictionary` extracts action, category (`STUDY`, `FITNESS`, `WORK`, `PERSONAL`, `OTHER`), duration, date, and time of day, always requiring user confirmation before saving to Room.
   - Optional **Energy Pulse** tags (`High`, `Steady`, `Low`) and **Effort Echo** flashbacks (7-day / 30-day lookbacks) add reflective context.
3. **Living Companion & Effort Economy (`Effy`, `Shop`, `Bag`):**
   - Pure Compose Canvas mascot **Effy** evolves across 4 XP stages (`Effort Sprout`, `Growing Sapling`, `Blooming Tree`, `Cosmic Guardian`), reacts dynamically to time of day and completion mood, and unlocks Streak Shields every `150 XP` (up to `3`).
   - Completing tasks, habits, quick moves, focus sprints, breathing sessions, and journal entries awards **Effort Coins** (guarded against same-day farming via `awardCoinsOnce`) to spend in the 34-item boutique **Shop**.
4. **Micro-Wellness & Deep Work (`Quick Move`, `Focus Sprint`, `Box Breathing`):**
   - **Quick Move Roulette:** 24 bilingual zero-equipment micro-exercises (30s–90s) with anti-repeat shuffling.
   - **Focus Sprint & Box Breathing:** 10/15/25/45-minute focus timers and 4-4-4-4 guided breathing cycles with haptic and acoustic feedback.
5. **Honest On-Device Analytics & Receipts (`Stats`):**
   - Period comparisons (`Today`, `This Week`, `This Month`), category breakdowns, 28-day activity heatmap, `PersonalInsightsEngine` correlation cards, and exportable `1080×1350` PNG summary cards (including a thermal-style **Daily Effort Receipt**).
6. **Hybrid Offline-First + Opt-in Local AI (`AI Coach` & `AI Smart Plan`):**
   - Core productivity, database persistence, NLP parsing, insights, and rule-based `PlannerAiEngine` run 100% locally on the device.
   - When enabled by the user, `LocalChatApiClient` connects over HTTP/SSE to a user-configured LocalChat AI server (such as a local PC LAN/tunnel endpoint) for conversational coaching and streaming routine generation—falling back automatically to offline `PlannerAiEngine` if disabled or unreachable. Sharing today's task/habit summary context is **off by default**, and private Journal text is never included in `BuildDailyAiContextUseCase`.

## 4. Target Platform & Technical Snapshot

- **Platform:** Android (`minSdk = 24` / Android 7.0, `targetSdk = 35`, `compileSdk = 35`)
- **Language & UI:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.10.01`), Material 3, Custom Compose Canvas
- **Architecture:** Single-Activity Pragmatic MVVM, feature-based packaging (`15` features), manual DI (`AppContainer`)
- **Storage:** Room `2.6.1` (SQLite `effort_log.db`, schema `v3`) + `SharedPreferences` (`effort_log_settings`)
- **Application ID:** `com.nguyenbaolong.myapplication`
