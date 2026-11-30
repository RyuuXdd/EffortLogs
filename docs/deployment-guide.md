# Deployment Guide — Effort Logs

This guide covers building, hardening, and distributing **Effort Logs** (`com.nguyenbaolong.myapplication`) as an independent Android application.

---

## 1. Current Build & Manifest Baseline

Verified from [`app/build.gradle.kts`](../app/build.gradle.kts) and [`app/src/main/AndroidManifest.xml`](../app/src/main/AndroidManifest.xml):

- **Application ID / Namespace:** `com.nguyenbaolong.myapplication`
- **SDK Levels:** `minSdk = 24`, `targetSdk = 35`, `compileSdk = 35`
- **Version:** `versionCode = 1`, `versionName = "1.0"`
- **Release `buildTypes`:** Currently `isMinifyEnabled = false`
- **Declared Permissions:**
  - `RECORD_AUDIO` (runtime permission for speech capture)
  - `POST_NOTIFICATIONS` (Android 13+ notification permission)
  - `RECEIVE_BOOT_COMPLETED` (re-schedules alarms in `BootReceiver`)
  - `INTERNET` (used only by opt-in `feature/ai` LocalChat client)
- **Network Security:** `android:networkSecurityConfig="@xml/network_security_config"` currently permits cleartext HTTP (`<base-config cleartextTrafficPermitted="true" />`) for local development (`10.0.2.2`, `127.0.0.1`, LAN Uvicorn).

---

## 2. Building Distributable Artifacts

### Debug APK (Local Testing)
```powershell
.\gradlew.bat assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Release APK / App Bundle (AAB)
```powershell
.\gradlew.bat bundleRelease
# or
.\gradlew.bat assembleRelease
```

Signing keys (`*.keystore`, `*.jks`) must never be committed to Git (`.gitignore` already excludes `*.apk`, `*.aab`, `*.keystore`).

---

## 3. Mandatory Pre-Release Hardening Checklist

Before publishing a production APK/AAB to Google Play or external users, complete the following checks against the current codebase:

1. **Replace Development AI Server Config:**
   - Inspect [`LocalChatServerConfig.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/ai/data/remote/LocalChatServerConfig.kt).
   - Currently `BASE_URL = "http://10.0.2.2:8000"` and `APP_KEY = "anhemclaude"` are compiled in for local testing. Replace them with a production HTTPS endpoint/key or disable default server URL in release builds.
2. **Lock Down Cleartext Traffic:**
   - Update [`network_security_config.xml`](../app/src/main/res/xml/network_security_config.xml) (or move cleartext allowance to `src/debug/res/xml/network_security_config.xml`) so release builds enforce `cleartextTrafficPermitted="false"` and require HTTPS.
3. **Review Android Auto Backup Rules:**
   - [`backup_rules.xml`](../app/src/main/res/xml/backup_rules.xml) and [`data_extraction_rules.xml`](../app/src/main/res/xml/data_extraction_rules.xml) currently contain default template comments while `android:allowBackup="true"` is enabled in `AndroidManifest.xml`. Decide whether personal SQLite/SharedPreferences data (and `ai_device_token`) should be excluded from cloud backup (`allowBackup="false"` or explicit `<exclude>` rules).
4. **Enable R8 / ProGuard Minification (Recommended):**
   - Test `isMinifyEnabled = true` with `proguard-rules.pro` and verify Room, Coroutines, `EffortLogWidgetProvider`, `ReminderReceiver`, and `BootReceiver` behave identically in release builds.
5. **Increment Versioning & Run Full Verification:**
   - Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
   - Run `.\gradlew.bat testDebugUnitTest` and verify core flows on a physical Android device (including Airplane Mode, Voice STT, Receipt PNG share via `FileProvider`, and Upgrade migration from an older DB version if applicable).
