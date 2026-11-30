# System Architecture — Effort Logs

This document describes the **verified current architecture** of **Effort Logs** (`com.nguyenbaolong.myapplication`).

---

## 1. Architectural Style & Design Principles

- **Single-Activity Pragmatic MVVM:** One `ComponentActivity` ([MainActivity.kt](../app/src/main/java/com/nguyenbaolong/myapplication/MainActivity.kt)) hosts a Jetpack Compose UI tree (`EffortLogsTheme` → `AppNavigation`).
- **Pragmatic Layering:**
  - **Presentation (`presentation/`):** Compose Screens, Modal Bottom Sheets, Dialogs, and `ViewModel` classes exposing `StateFlow<UiState>` collected via `collectAsStateWithLifecycle()`.
  - **Domain (`domain/`):** Pure Kotlin business engines and UseCases added where logic is complex or independently testable (e.g., `NlpParser`, `KeywordDictionary`, `calculateStreaks`, `QuickMoveEngine`, `FocusSprintUtils`, `CoinRewardEngine`, `MascotCatalog`, `PersonalInsightsEngine`, `PlannerAiEngine`, `BuildAiPlanPromptUseCase`, `BuildDailyAiContextUseCase`). Simple CRUD calls Repositories directly from `ViewModel`.
  - **Data (`data/`):** Feature-local Room entities/DAOs/repositories (`task`, `habit`, `journal`), plus remote HTTP/SSE client and repository for `feature/ai`, and `SettingsManager` (`SharedPreferences`) for user preferences, progression, and lightweight metadata.
- **Dependency Injection:** **Manual DI** via [AppContainer.kt](../app/src/main/java/com/nguyenbaolong/myapplication/core/di/AppContainer.kt) instantiated once in [EffortLogApplication.kt](../app/src/main/java/com/nguyenbaolong/myapplication/EffortLogApplication.kt), paired with feature `*ViewModelFactory` classes. *(Note: Dagger Hilt is NOT installed or used.)*
- **Feature Boundaries:** Features communicate cross-domain through repositories, UseCases, or `SettingsManager` injected via `AppContainer`—never by reaching into another feature's DAOs or internal UI components.

---

## 2. Tech Stack (Verified from Gradle)

Source of truth: [`gradle/libs.versions.toml`](../gradle/libs.versions.toml) and [`app/build.gradle.kts`](../app/build.gradle.kts).

| Layer | Technology / Library | Configured Version |
|---|---|---|
| Build Toolchain | AGP `8.7.3`, Gradle Wrapper `9.6.0`, KSP `2.0.21-1.0.25`, JDK `21` daemon | Java `11` bytecode + `desugar_jdk_libs:2.1.5` |
| Language & Async | Kotlin `2.0.21`, `kotlinx-coroutines-android` | `1.9.0` |
| Android SDK | `minSdk = 24`, `targetSdk = 35`, `compileSdk = 35` | Single `:app` module |
| UI Toolkit | Jetpack Compose BOM (`material3`, `ui`, `ui-graphics`, `tooling`), custom Canvas | `2024.10.01` |
| Navigation & Lifecycle | `navigation-compose` (`2.8.5`), `lifecycle-runtime-ktx`, `lifecycle-viewmodel-compose` | `2.8.7` |
| Local Persistence | `room-runtime`, `room-ktx`, `room-compiler` (KSP) + `SharedPreferences` | Room `2.6.1` |
| Testing | `junit` (`4.13.2`), `androidx.junit` (`1.2.1`), `espresso-core` (`3.6.1`), `compose-ui-test-junit4` | JUnit 4 |

---

## 3. Package Organization

All source files live in a single Gradle module (`:app`) under `app/src/main/java/com/nguyenbaolong/myapplication/` (`95` Kotlin files, `25,488` LOC):

```text
com.nguyenbaolong.myapplication/
├── EffortLogApplication.kt        # Holds singleton AppContainer
├── MainActivity.kt                # Edge-to-edge, reminder init, Theme/CompositionLocal host, Audio lifecycle
├── navigation/
│   └── AppNavigation.kt           # Onboarding gate, FloatingBottomNavDock, NavHost, global Coin banner
├── ui/theme/
│   ├── Color.kt                   # Editorial Minimalist Light/Dark tokens + semantic progress/category colors
│   ├── Theme.kt                   # EffortLogsTheme + CompositionLocals (Strings, Language, ReduceMotion, Loadout, Audio)
│   └── Type.kt                    # Material 3 typography + tabular numbers helper
├── core/
│   ├── audio/                     # SoundEffect, SoundEffectManager (SoundPool), SoundEffectSynthesizer (44.1kHz WAV)
│   ├── database/                  # AppDatabase (Room v3, migrations 1->2 & 2->3), Converters
│   ├── di/                        # AppContainer (manual singleton graph)
│   ├── i18n/                      # AppLanguage, AppStrings, EnStrings, ViStrings
│   ├── ui/                        # EffortMascot, ScenicHabitatCanvas, CoinComponents, AppIcons, MotionComponents, NavDockIcons
│   └── utils/                     # DateUtils (effective date / startOfDayHour), TimeOfDay, CategoryUtils
└── feature/
    ├── ai/                        # LocalChatApiClient (HTTP/SSE), MiniJson, AiRepositoryImpl, UseCases, AiCoachSheet/ViewModel
    ├── focus/                     # FocusSprintUtils (Focus Sprint + 4-4-4-4 Box Breathing), FocusSprintSheet
    ├── habit/                     # HabitEntity, HabitCompletionEntity, HabitDao, HabitRepository, calculateStreaks, HabitViewModel/Screen
    ├── journal/                   # ActivityLogEntity, ActivityLogDao, JournalRepository, NlpParser, KeywordDictionary, VoiceInputManager, ConfirmationDialog, JournalViewModel/Screen
    ├── onboarding/                # 4-step OnboardingScreen
    ├── planner/                   # PlannerScreen (Schedule + Habits), PlannerAiEngine (offline fallback), AiProposalSheet
    ├── profile/                   # ProfileScreen (Settings, AI Config, Storage/Export/Wipe), ProfileViewModel
    ├── quickmove/                 # QuickMoveEngine (24 EN/VI exercises), QuickMoveSheet
    ├── reminder/                  # ReminderScheduler (AlarmManager), ReminderReceiver, BootReceiver
    ├── rewards/                   # CoinRewardEngine (constants & daily anti-farming keys)
    ├── settings/                  # SettingsManager (SharedPreferences + StateFlow<AppSettings> + SharedFlow<CoinRewardEvent>)
    ├── shop/                      # MascotCatalog (34 Canvas cosmetics), ShopSheet, WardrobeBagSheet, ShopCategoryIcons
    ├── stats/                     # StatsViewModel, StatsScreen, PersonalInsightsEngine, ActivitySummaryCard (1080x1350 PNG)
    ├── task/                      # TaskEntity, TaskDao, TaskRepository, TaskViewModel/Screen, TaskUiState
    ├── today/                     # TodayScreen, GoalCompanionCard (ScenicCompanionStage, Progress Ring, Rescue Mode)
    └── widget/                    # EffortLogWidgetProvider (RemoteViews launcher widget)
```

---

## 4. Runtime Component & Data Flows

### 4.1 High-Level Component Diagram

```mermaid
flowchart LR
    UI["Compose UI & Sheets<br/>(5 Tabs + Modals)"] -->|Events| VM["ViewModels<br/>(StateFlow)"]
    VM -->|Read/Write| REPO["Repositories & SettingsManager"]
    REPO -->|SQL / Flow| ROOM["Room SQLite<br/>(effort_log.db v3)"]
    REPO -->|Key-Value / Flow| PREFS["SharedPreferences<br/>(effort_log_settings)"]
    VM -->|Pure Domain| DOM["Domain Engines<br/>(NlpParser, Streaks, Insights, QuickMove, Focus, PlannerAi)"]
    UI -->|Mic Intent| STT["Android SpeechRecognizer<br/>(System-first -> On-device)"]
    STT -->|Transcript| VM
    REPO -->|Opt-in HTTP/SSE| AI["LocalChat AI Server<br/>(User-configured LAN/Tunnel)"]
    SYS["AlarmManager / BootReceiver / Widget"] --> UI
    UI -->|PNG Export| SHARE["MediaStore & FileProvider<br/>(Offline Share Sheet)"]
```

### 4.2 Navigation & State Hosting
- [AppNavigation.kt](../app/src/main/java/com/nguyenbaolong/myapplication/navigation/AppNavigation.kt) instantiates `TaskViewModel`, `HabitViewModel`, `JournalViewModel`, `StatsViewModel`, `ProfileViewModel`, and `AiCoachViewModel` at the navigation root so state persists across tab switches (`saveState = true`, `restoreState = true`).
- `FloatingBottomNavDock` switches across `today`, `planner` (also supporting `planner/{tab}`), `journal`, `progress`, and `profile`.
- `MainActivity` observes `EXTRA_START_VOICE` from `EffortLogWidgetProvider` to set `startDestination` to `journal`.

### 4.3 Hybrid AI Integration Architecture (`feature/ai`)
Effort Logs operates offline by default for all core data, while offering opt-in remote/LAN AI assistance via `LocalChatApiClient` (pure `HttpURLConnection`, zero third-party networking libraries):
- **Endpoints:** `GET /health`, `POST /register` (header `X-App-Key`, returns device Bearer token), `POST /chat`, and `POST /chat/stream` (Server-Sent Events).
- **Resilience (`AiRepositoryImpl` & `BuildAiPlanPromptUseCase`):**
  - Thread-safe token registration/refresh protected by `Mutex`.
  - Automatic `401` token refresh once, up to `3` retries on `503 SERVER_BUSY`, and `25s` stream timeout.
  - Progressive pipe-delimited SSE plan parsing (`T|MORNING|STUDY|Title` / `H|DAILY|FITNESS|Title`) with JSON and bullet-list fallback tiers, LRU in-memory cache (`16` entries, `15m` TTL), and automatic fallback to offline `PlannerAiEngine`.
- **Context Privacy (`BuildDailyAiContextUseCase`):** Controlled by `aiShareContextEnabled` (default `false`). Never reads `JournalRepository`.

### 4.4 Speech Recognition & Audio Architecture
- **Speech Recognition:** `JournalScreen` launches `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` first for OEM compatibility, falling back to `VoiceInputManager` (`GoogleRecognitionService` → Android 12+ `createOnDeviceSpeechRecognizer` → default `SpeechRecognizer`). Recognized text always routes through `NlpParser` → `ConfirmationDialog`.
- **Tactile Sound Effects (`core/audio`):** `MainActivity.onStart()` prewarms `SoundEffectManager`; `SoundEffectSynthesizer` generates 11 short PCM WAV files once into `cacheDir/sfx_v1/` (unless overridden in `res/raw/sfx_<name>`) and plays them via `SoundPool` only when `soundEffectsEnabled` is true and `AudioManager.ringerMode == RINGER_MODE_NORMAL`.
