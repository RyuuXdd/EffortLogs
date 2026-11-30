# AI Agent Instructions — Effort Logs

These rules govern how AI coding agents inspect, plan, edit, test, and report changes in **Effort Logs** (`RyuuXdd/EffortLogs`). Product and technical specifications live separately under [`docs/`](docs/README.md).

---

## 1. Source of Truth & Scope

- Treat the actual Gradle configuration (`gradle/libs.versions.toml`, `app/build.gradle.kts`, `AndroidManifest.xml`) and Kotlin source code as the primary source of truth.
- Before implementing or modifying a feature, consult the relevant canonical documentation:
  - [`docs/product-requirements.md`](docs/product-requirements.md) for current behavioral and privacy rules.
  - [`docs/product-backlog.md`](docs/product-backlog.md) and [`docs/development-roadmap.md`](docs/development-roadmap.md) for priority and known gaps.
  - [`docs/system-architecture.md`](docs/system-architecture.md) and [`docs/database-design.md`](docs/database-design.md) for package structure, DI, Room schema, and preference keys.
- Treat [`docs/archive/original-team-documents/`](docs/archive/original-team-documents/) as **read-only historical artifacts** from the original CS 403 group project (`vanduy311005/EffortLog-Android`). Never modify or delete them, and never treat them as overriding the current codebase.
- Check `git status --short` before editing. Preserve all pre-existing uncommitted user changes.
- Keep changes focused on the requested task; do not edit unrelated features or perform unrequested refactors.
- Always use the actual project namespace (`com.nguyenbaolong.myapplication`).

---

## 2. Planning & Approval Gates

- Present a concrete plan (affected files, steps, risks, verification) and wait for explicit user approval before implementing:
  - Room database schema changes or migrations
  - Architectural or DI changes (e.g., migrating from manual `AppContainer` DI or adding Gradle modules)
  - `AndroidManifest.xml` permission or `network_security_config.xml` changes
  - Changes that cross or alter shared feature boundaries
- Do not modify `minSdk` (`24`), `targetSdk` (`35`), `compileSdk` (`35`), AGP/Kotlin/KSP versions, JVM targets, or the Room migration strategy without explicit approval.

---

## 3. Dependency Management

- **STRICT:** Never add, update, or remove a library or plugin in `build.gradle.kts`, `settings.gradle.kts`, or `gradle/libs.versions.toml` without explicit user approval.
- Currently, the project uses manual DI (`AppContainer` + `*ViewModelFactory`) and `HttpURLConnection` (`LocalChatApiClient`)—do **not** assume Hilt, Retrofit, OkHttp, MockK, or Turbine are installed.
- If a task requires a new dependency, explain why it is needed, name the library and a no-new-dependency alternative, and wait for approval.

---

## 4. Architecture & Kotlin Conventions

- Use Kotlin and Jetpack Compose with Material Design 3 (`LocalAppStrings.current`, `LocalReduceMotion.current`, `LocalSoundEffects.current`). Do not add XML layouts except where maintaining existing launcher `RemoteViews` widgets.
- Follow Pragmatic MVVM and the single-module feature-based layout in [`docs/system-architecture.md`](docs/system-architecture.md):
  - Expose UI state via `StateFlow` in `ViewModel` and collect with `collectAsStateWithLifecycle()`.
  - Register shared dependencies in `core/di/AppContainer.kt` and pass them via `*ViewModelFactory`.
  - Keep `ViewModel` independent of `Activity` and `Context` where practical; never run database queries inside Composables.
  - Use repositories for data access; introduce a UseCase only when logic is complex, reusable, or independently testable.
- **STRICT:** Never access another feature's `data` internals (DAOs, entities, internal helpers) or `presentation` internals directly. Cross-feature communication must go through repositories, UseCases, or `SettingsManager`.

---

## 5. Testing & Verification

- Use **JUnit 4** (`junit:4.13.2`). Do not introduce JUnit 5 without approval.
- Prefer small in-memory fakes/stubs over mocking libraries.
- Add unit tests for new business logic, UseCases, parsers, preference mutations, and ViewModels where practical.
- **Never report tests or builds as passing unless you executed the actual Gradle command after your final edit and observed the output** (e.g., `.\gradlew.bat testDebugUnitTest` on Windows). If a command is blocked by environment/sandbox limits, report the exact blocker honestly.

---

## 6. Data Integrity, Privacy & Hybrid AI Rules

- **Room Migrations:** Never introduce a destructive upgrade migration that drops tables or wipes user data. Preserve all records across schema upgrades.
- **Date/Time Representation:** Store calendar dates as `LocalDate` (`toEpochDay()` `Long`) and exact instants as `Instant` (`toEpochMilli()` `Long`). Use `TimeOfDay` for period labels.
- **Speech Recognition:** Voice input intentionally prioritizes system/Google speech recognition (`RecognizerIntent` / `GoogleRecognitionService`) with fallback to on-device `SpeechRecognizer` for OEM compatibility. Never record or persist raw audio, and never log transcripts to Logcat.
- **Hybrid AI Privacy Boundary:** Core features must continue working offline. Never transmit private Effort Journal text, voice transcripts, or personal database dumps to `LocalChatApiClient`; `BuildDailyAiContextUseCase` may share only opt-in (`aiShareContextEnabled`) task/habit summaries.
- **Error Handling:** Handle permission denial, unavailable speech services, invalid inputs, and AI network/timeout errors gracefully without crashing.

---

## 7. Documentation & Communication

- Write code comments, KDoc, project documentation, and Git commit messages in English using Conventional Commits (`feat:`, `fix:`, `docs:`, `refactor:`, `test:`).
- In conversation with the user, use **Vietnamese by default** unless another language is requested.
- When code behavior changes, keep the corresponding documents in `docs/` aligned and maintain clear separation between current behavior and future roadmap items.

---

## 8. Git Operations

- Do not commit, push, rebase, cherry-pick, reset, clean, stash, stage automatically, or rewrite Git history unless explicitly requested by the user.
- Never run destructive Git commands (`git reset --hard`, `git clean -fd`, force-push) without explaining the consequences and obtaining explicit approval.

---

## 9. Completion Report

After implementing a code or documentation task, report:
1. Files and behaviors changed.
2. Important implementation choices or assumptions.
3. Exact test/build commands run and their observed results (or blockers).
4. Any unresolved issues, limitations, or items needing user confirmation.
