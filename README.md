# Effort Logs

A calm, **Hybrid Offline-First** Android personal productivity, habit-building, wellness, and effort-journaling application built with Kotlin and Jetpack Compose (Material 3).

**Privacy by Design:** All tasks, habits, voice logs, insights, and companion progression stay strictly on your device in Room SQLite and `SharedPreferences`—with zero cloud accounts, analytics, or telemetry. An optional, user-configurable **LocalChat AI Server** (`INTERNET` permission) powers conversational AI Coach and streaming AI Smart Plan suggestions when enabled, falling back automatically to an offline rule-based planner when unavailable; sharing today's task/habit summary context is **off by default** and never includes private Journal entries.

---

## Key Features

### Today Dashboard & Living Companion ("Effy")
- **Scenic Habitat Stage:** Full-bleed custom Jetpack Compose Canvas backdrops (`6` unlockable habitats) with automatic Morning / Afternoon / Sunset / Night sky lighting.
- **Living Mascot:** Pure-Canvas companion (**Effy**) with `4` evolution stages, dynamic moods, breathing/blinking animations, Tap-to-Cheer interactions, and layered equippable cosmetics.
- **Single Semantic Progress Ring:** Combines daily tasks and core habits into one glanceable ring (`<50%` Red, `50–69%` Amber, `>=70%` Green).
- **Anti-Guilt Rescue Mode & Streak Shields:** Gentle evening nudge after `19:00` when progress is `<30%`, plus Streak Shields earned through real XP milestones (`+1` per `150 XP`, max `3`).

### Effort Coins, Shop & Wardrobe Bag
- **Effort Economy:** Earn Effort Coins for completing tasks, habits, Quick Moves, Focus Sprints, Box Breathing, and confirmed Journal entries—protected by a same-day anti-farming guard (`awardCoinsOnce`).
- **Global Reward Notification:** Non-blocking animated coin banner with haptic feedback, tactile acoustic chimes (`SoundEffectManager`), and rolling balance updates.
- **Boutique Shop & Bag:** Live Try-On stage with `34` offline Canvas-rendered cosmetics (headwear, eyewear, outfits, handheld props, feather palettes, and scenic habitats).

### Quick Move, Focus Sprint & Box Breathing
- **Quick Move Roulette:** `24` bilingual zero-equipment micro-exercises (`30s–90s`) across `At Desk`, `Energize`, `Strength`, and `Stretch` with anti-repeat shuffling and live countdowns.
- **Focus Sprint:** Distraction-free deep work timer (`10m`, `15m`, `25m`, `45m`) with optional user-confirmed Journal logging on completion.
- **Box Breathing:** `4`-cycle `4-4-4-4` guided breathing orb with haptic and singing-bowl audio transitions.

### Planner (Daily Schedule, Core Habits & Hybrid AI Smart Plan)
- **Daily Schedule:** Organize daily tasks by Morning, Afternoon, Evening, or Any Time.
- **Core Habits:** Track recurring habits (`Daily`, `Specific Days`, `X / Week`) with a 7-day weekly tracker and rest-day streak protection.
- **Interactive AI Smart Plan & AI Coach:** Streams personalized routine suggestions and coaching from an opt-in LocalChat server (`/health`, `/register`, `/chat`, `/chat/stream`), or generates plans offline via `PlannerAiEngine`.

### Bilingual Voice & Text Effort Journal (`EN` / `VI`)
- **Instant Language Switching:** Switch seamlessly between `Tiếng Việt`, `English`, and `System` without restarting the app.
- **System-First Voice & Bilingual Rule-Based NLP:** Prioritizes system/Google speech recognition (`en-US` and `vi-VN`) with on-device fallback for broad OEM reliability, extracting action, category (`STUDY`, `FITNESS`, `WORK`, `PERSONAL`, `OTHER`), duration (e.g., `"45 mins"`, `"1 tiếng rưỡi"`), date, and time of day with mandatory user confirmation before saving.
- **Energy Pulse & Effort Echo:** Optional `High` / `Steady` / `Low` energy tags and 7/30-day Effort Echo flashbacks.

### Stats, On-Device Insights & Daily Effort Receipt
- **Honest Analytics:** Period-over-period weekly task delta, category breakdowns, 28-day activity heatmap, and on-device correlation insights (`PersonalInsightsEngine`).
- **Shareable Cards & Daily Receipt:** Export `1080×1350` PNG summary cards—including a serrated thermal-style **Daily Effort Receipt** featuring Effy—saved to `Pictures/EffortLogs` or shared offline via `FileProvider`.

---

## Tech Stack & Architecture

- **Language:** Kotlin `2.0.21` (Java `11` bytecode via JDK `21` Gradle daemon + core library desugaring)
- **UI:** Jetpack Compose (BOM `2024.10.01`), Material 3, custom Canvas graphics & motion primitives (`LocalReduceMotion`)
- **Architecture:** Single-Activity Pragmatic MVVM, 15 feature-based packages, manual DI (`AppContainer`), `StateFlow` / `SharedFlow`, Coroutines `1.9.0`
- **Local Storage:** Room `2.6.1` (SQLite `effort_log.db`, Schema `v3` via KSP) + `SharedPreferences` (`effort_log_settings`)
- **Navigation:** Jetpack Navigation Compose `2.8.5`
- **Testing:** JUnit `4.13.2` (`22` unit test files, `96` `@Test` cases)
- **SDK:** `minSdk 24` · `targetSdk 35` · `compileSdk 35`

---

## Build & Run

Open the project in Android Studio (AGP `8.7.3+`) or use the Gradle Wrapper from the repository root:

```powershell
# Run all JVM unit tests
.\gradlew.bat testDebugUnitTest

# Build the debug APK
.\gradlew.bat assembleDebug
```

Install `app/build/outputs/apk/debug/app-debug.apk` onto an Android device or emulator (`API 24+`).

---

## Documentation

Product, architectural, database, and engineering documentation is maintained under [`docs/`](docs/README.md):

- [Documentation Index](docs/README.md)
- [Product Overview](docs/product-overview.md) · [Product Requirements](docs/product-requirements.md) · [Product Backlog](docs/product-backlog.md) · [Development Roadmap](docs/development-roadmap.md)
- [System Architecture](docs/system-architecture.md) · [Database & Data Dictionary](docs/database-design.md) · [Feature Documentation](docs/feature-documentation.md)
- [Development Guide](docs/development-guide.md) · [Testing Strategy](docs/testing-strategy.md) · [Deployment Guide](docs/deployment-guide.md)
- Historical university group-project artifacts are preserved unmodified in [`docs/archive/original-team-documents/`](docs/archive/original-team-documents/).
