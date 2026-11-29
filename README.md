Effort Logs

A calm, 100% offline-first Android personal productivity, habit, and effort-journaling app built with Kotlin and Jetpack Compose (Material 3).

Privacy by Design: Zero INTERNET permission, zero cloud sync, zero analytics or telemetry. All tasks, habits, voice logs, insights, and companion progression stay strictly on your device.

Key Features
Today Dashboard & Living Companion ("Effy")
Scenic Habitat Stage: Full-bleed custom Jetpack Compose Canvas backdrops (6 unlockable habitats) with automatic Morning / Afternoon / Sunset / Night sky lighting.
Living Mascot: Pure-Canvas companion (Effy) with 4 evolution stages, dynamic moods, breathing/blinking animations, Tap-to-Cheer interactions, and layered equippable outfits.
Single Semantic Progress Ring: Combines daily tasks and core habits into one glanceable ring (<50% Red, 50–69% Amber, >=70% Green).
Anti-Guilt Rescue Mode & Streak Shields: Gentle evening nudge after 19:00 when progress is low, plus Streak Shields earned purely through real XP milestones.
Effort Coins, Shop & Wardrobe Bag
Effort Economy: Earn Effort Coins for completing tasks, habits, Quick Moves, Focus Sprints, Box Breathing, and confirmed Journal entries—protected by a same-day anti-farming guard.
Global Reward Notification: Non-blocking animated coin banner with haptic feedback and rolling balance updates.
Boutique Shop & Bag: Live Try-On stage with 34 offline Canvas-rendered cosmetics (headwear, eyewear, outfits, handheld props, feather palettes, and scenic habitats).
Quick Move, Focus Sprint & Box Breathing
Quick Move Roulette: 24 zero-equipment micro-exercises (30s–90s) across At Desk, Energize, Strength, and Stretch with anti-repeat shuffling and live countdowns.
Focus Sprint: Distraction-free deep work timer (10m, 15m, 25m, 45m) with explicit user-confirmed Journal logging on completion.
Box Breathing: 1-minute 4-4-4-4 guided breathing orb with haptic phase transitions.
Planner (Daily Schedule, Core Habits & Offline AI)
Daily Schedule: Organize one-off tasks by Morning, Afternoon, Evening, or Any Time.
Core Habits: Track recurring habits with a 7-day weekly tracker and rest-day streak protection.
Interactive AI Smart Plan: Offline rule-based routine generator allowing you to review, toggle, and batch-add tasks and habits.
Bilingual Voice & Text Effort Journal (EN / VI)
Instant Language Switching: Switch seamlessly between English, Tiếng Việt, and System without restarting the app.
Offline Voice & Rule-Based NLP: Supports both en-US and vi-VN speech recognition with a live animated waveform, extracting action, category, duration (e.g., "45 mins", "1 tiếng rưỡi"), and time of day.
Energy Pulse & Effort Echo: Optional High / Steady / Low energy tags and 7/30-day Effort Echo flashbacks.
Stats, On-Device Insights & Daily Effort Receipt
Honest Analytics: Period-over-period comparisons, category breakdowns, activity heatmap, and on-device correlation insights.
Shareable Cards & Daily Receipt: Export 1080×1350 PNG summary cards—including a serrated thermal-style Daily Effort Receipt featuring Effy in your equipped outfit—shared offline via FileProvider.
Screenshots

Add your app screenshots here (e.g., docs/screenshots/today.png, shop.png, journal.png, receipt.png).

Tech Stack & Architecture
Language: Kotlin 2.0.21 (Java 11 target)
UI: Jetpack Compose (BOM 2024.10.01), Material 3, custom Canvas vector graphics & motion primitives (LocalReduceMotion accessible)
Architecture: Pragmatic MVVM, Feature-Based Package Structure, StateFlow / SharedFlow, Coroutines 1.9.0
Local Storage: Room 2.6.1 (SQLite, Schema v3 via KSP) + SharedPreferences (SettingsManager)
Navigation: Jetpack Navigation Compose 2.8.5
Testing: JUnit 4.13.2
SDK: minSdk 24 · targetSdk 35 · compileSdk 35
Build & Run
Open the project in Android Studio (AGP 8.7.3+) or use the Gradle Wrapper from the repository root:
powershell
# Run all JVM unit tests
.\gradlew.bat testDebugUnitTest
# Build the debug APK
.\gradlew.bat assembleDebug
Install the generated debug APK onto an Android device or emulator (API 24+).
