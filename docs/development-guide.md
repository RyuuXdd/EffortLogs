# Development Guide — Effort Logs

## 1. Prerequisites & Toolchain

Verified build configuration ([`gradle/libs.versions.toml`](../gradle/libs.versions.toml), [`app/build.gradle.kts`](../app/build.gradle.kts)):

- **IDE:** Android Studio (supporting AGP `8.7.3+` and Kotlin `2.0.21`)
- **JDK:** **JDK 21** (configured in [`gradle/gradle-daemon-jvm.properties`](../gradle/gradle-daemon-jvm.properties) with `toolchainVersion=21`; compiles to Java `11` bytecode with `desugar_jdk_libs:2.1.5`)
- **Gradle Wrapper:** `9.6.0` (`./gradlew` / `.\gradlew.bat`)
- **Android SDK:** `compileSdk = 35`, `targetSdk = 35`, `minSdk = 24`

---

## 2. Building & Running Locally

### Windows (PowerShell)
```powershell
# Run JVM unit tests
.\gradlew.bat testDebugUnitTest

# Build debug APK
.\gradlew.bat assembleDebug

# Install debug APK to connected device/emulator
.\gradlew.bat installDebug
```

### macOS / Linux
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew installDebug
```

Generated debug APK output path: `app/build/outputs/apk/debug/app-debug.apk`.

---

## 3. Coding & Architecture Conventions

1. **Package Namespace:** All source code resides under `com.nguyenbaolong.myapplication`.
2. **UI & Theme:**
   - Write all screens and components in Jetpack Compose Material 3 (except XML launcher widget layout `res/layout/widget_effort_log.xml`).
   - Consume localized strings via `LocalAppStrings.current` and add new keys to `AppStrings.kt`, `EnStrings.kt`, and `ViStrings.kt` together.
   - Respect `LocalReduceMotion.current` in animations and trigger tactile audio via `LocalSoundEffects.current.play(...)`.
3. **Dependency Injection:**
   - Register app-wide singletons in [`AppContainer.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/core/di/AppContainer.kt) and pass dependencies into ViewModels via `*ViewModelFactory`.
   - Do not add Hilt or new Gradle dependencies without updating `gradle/libs.versions.toml` intentionally.
4. **Database & Date/Time Conventions:**
   - Store calendar dates as `LocalDate` (epoch day `Long`) and exact instants as `Instant` (epoch ms `Long`).
   - Never use destructive migrations for schema upgrades (`AppDatabase` uses explicit `Migration` objects).
5. **Privacy Rules:**
   - Never log Journal text, voice transcripts, or personal records to Logcat.
   - Never include Journal content in `BuildDailyAiContextUseCase`.

---

## 4. Configuring the Companion LocalChat AI Server (Development)

The app includes an opt-in AI client (`LocalChatApiClient`) configured by default for Android Emulator loopback:

- **Default URL:** `http://10.0.2.2:8000` (defined in [`LocalChatServerConfig.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/ai/data/remote/LocalChatServerConfig.kt))
- **Physical Device Testing:**
  1. Start your LocalChat FastAPI/Uvicorn server on the host PC (e.g., bound to `0.0.0.0:8000`).
  2. Open **Settings → AI Assistant → Local AI Server URL** inside the app and enter `http://<PC_LAN_IP>:8000` (or an HTTPS tunnel URL).
  3. Tap **Test Connection** to verify `GET /health`.
- **Required Server Endpoints:**
  - `GET /health` → `{"status": "ok", "queue": 0}`
  - `POST /register` (header `X-App-Key: <APP_KEY>`) → `{"token": "..."}`
  - `POST /chat` (header `Authorization: Bearer <token>`, JSON `{"message": "...", "history": [...]}`) → `{"reply": "..."}`
  - `POST /chat/stream` (same body, `Accept: text/event-stream`) → SSE `data: {"token": "..."}` ... `data: [DONE]`

---

## 5. Audio Overrides (Optional)

`SoundEffectManager` automatically synthesizes 11 PCM WAV files into `cacheDir/sfx_v1/` at startup. To override any chime with a custom recording, place a matching file in `app/src/main/res/raw/` named after `SoundEffect.rawResName` (e.g., `sfx_task_complete.wav`).
