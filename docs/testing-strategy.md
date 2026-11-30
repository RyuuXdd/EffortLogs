# Testing Strategy — Effort Logs

## 1. Test Framework & Standards

- **Unit Testing Framework:** **JUnit 4** (`junit:4.13.2`), avoiding JUnit 5 or unconfigured mocking frameworks.
- **Test Doubles:** Lightweight in-memory fakes/stubs (e.g., fake `LocalChatClient`, fake `SharedPreferences`, deterministic clock lambdas) are preferred over mocking frameworks.
- **Instrumented Testing:** `androidx.test.ext:junit:1.2.1`, `espresso-core:3.6.1`, and `androidx.compose.ui:ui-test-junit4` are configured in `app/build.gradle.kts`.

---

## 2. Current Automated Test Inventory

### 2.1 JVM Unit Tests (`app/src/test/java/` — 22 Files, 96 `@Test` Methods)

| Area | Test File | `@Test` Count | Scope Covered |
|---|---|---:|---|
| **NLP & Voice Domain** | `NlpParserTest.kt` | 3 | 40 English test sentences (`>= 80%` category/duration/date/timeOfDay accuracy), empty input, past target date preservation |
| | `NlpParserVietnameseTest.kt` | 5 | Vietnamese phrases (`1 tiếng rưỡi`, `nửa tiếng`, `45p`), mixed EN/VI, unaccented Vietnamese |
| **Habits & Tasks** | `StreakCalculationTest.kt` | 6 | Empty history, today/yesterday chains, missed-day reset, best streak preservation |
| | `HabitFrequencyStreakTest.kt` | 3 | `SPECIFIC_DAYS` rest-day preservation & missed scheduled day reset |
| | `TaskProgressCalculationTest.kt` | 4 | Completion `%` math & zero-task safety |
| **AI Feature** | `BuildAiPlanPromptUseCaseTest.kt` | 8 | SSE progressive streaming, pipe-delimited/JSON/bullet parsing, LRU cache, timeout & offline fallback |
| | `AiRepositoryImplTest.kt` | 6 | Device registration, `401` token refresh, `503` retry, disabled state, history sanitization |
| | `AiCoachViewModelTest.kt` | 4 | Streaming flush, stop cancellation, retry error, opt-in context gating |
| | `LocalChatSseParserTest.kt` | 4 | SSE `data:` token, OpenAI delta, `[DONE]`, error events |
| | `MiniJsonTest.kt` | 4 | Minimal JSON parser/serializer edge cases |
| | `MarkdownTextParserTest.kt` | 5 | Headings, lists, bold/code markdown blocks |
| **Settings & Economy** | `SettingsManagerTest.kt` | 15 | Persistence, coins, anti-farming `awardCoinsOnce`, shop purchase/equip, shields, language, AI URL/token reset |
| | `CoinRewardEngineTest.kt` | 2 | Reward constants & daily key builders |
| | `MascotCatalogTest.kt` | 3 | Catalog integrity (`34` items), default free IDs, shop category filtering |
| **Wellness & Analytics** | `QuickMoveEngineTest.kt` | 5 | `24` exercises, category filtering, anti-repeat exclusion, `MM:SS` formatting |
| | `FocusSprintUtilsTest.kt` | 3 | Countdown formatting, second-to-minute rounding, 4-4-4-4 breathing phases/scale |
| | `PersonalInsightsEngineTest.kt` | 3 | Starter insights (`< 3` logs), energy/peak time, movement boost correlation |
| | `CompanionAndProgressTest.kt` | 5 | Effy XP stages, Rescue Mode trigger (`>= 19:00` & `< 30%`), progress calculation |
| **Core Utilities & UI** | `DateUtilsTest.kt` | 4 | `startOfDayHour` rollover & 12h/24h formatting |
| | `SoundEffectSynthesizerTest.kt` | 2 | WAV header & PCM synthesis integrity for all 11 effects |
| | `AppIconsTest.kt` | 1 | Centralized icon mapping validation |
| | `ExampleUnitTest.kt` | 1 | Default template sanity check |

### 2.2 Instrumented Tests (`app/src/androidTest/java/` — 1 File, 1 `@Test`)
- [`ExampleInstrumentedTest.kt`](../app/src/androidTest/java/com/nguyenbaolong/myapplication/ExampleInstrumentedTest.kt) verifies target package `com.nguyenbaolong.myapplication`.
- **Current Gap:** No Compose UI tests or Room `MigrationTestHelper` tests exist yet.

---

## 3. Running Tests

```powershell
# Run all 96 JVM unit tests
.\gradlew.bat testDebugUnitTest

# Run instrumented tests on a connected emulator or device
.\gradlew.bat connectedDebugAndroidTest
```

> **Note:** Unit test execution should always be verified directly on the developer workstation / CI before tagging a release.

---

## 4. Known Testing Gaps & Priorities

1. **Room Migration Tests:** Add instrumented migration tests verifying `1 -> 2` and `2 -> 3` (and future `3 -> 4`) data preservation.
2. **ViewModel Unit Tests:** `TaskViewModel`, `HabitViewModel`, `JournalViewModel`, `StatsViewModel`, and `ProfileViewModel` do not yet have dedicated unit test files.
3. **Compose UI Automation:** Add `createComposeRule()` tests covering Onboarding, Task/Habit toggling, Journal `ConfirmationDialog` (verifying Cancel does not write and all 5 categories are selectable), and the 2-step Wipe Data flow.
4. **Device & Speech Matrix:** Manually verify voice capture (`en-US` and `vi-VN`), `BootReceiver` alarm persistence, `EffortLogWidgetProvider` updates, and Airplane Mode operation across at least one Android 7–11 device (`API 24–30`) and one Android 12–15 device (`API 31–35`).
