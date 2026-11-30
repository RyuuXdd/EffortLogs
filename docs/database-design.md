# Database & Preferences Documentation — Effort Logs

Effort Logs uses a dual local persistence architecture:
1. **Room Database (`effort_log.db`, SQLite, schema `v3`)** for structured relational records (`tasks`, `habits`, `habit_completions`, `activity_logs`).
2. **SharedPreferences (`effort_log_settings`)** managed reactively by [`SettingsManager`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/settings/SettingsManager.kt) for app configuration, Effy progression, cosmetics, anti-farming rewards, AI server settings, and lightweight journal tags (`EnergyLevel`).

---

## 1. Room Database (`effort_log.db`)

Defined in [`AppDatabase.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/core/database/AppDatabase.kt) (`version = 3`, `exportSchema = false`).

### 1.1 Entity-Relationship Diagram

```mermaid
erDiagram
    tasks {
        INTEGER id PK
        TEXT title
        TEXT timeOfDay
        INTEGER isCompleted
        INTEGER taskDate
    }

    habits {
        INTEGER id PK
        TEXT name
        TEXT cue
        INTEGER targetCompletionsPerWeek
        TEXT frequencyType
        TEXT targetDays
    }

    habit_completions {
        INTEGER id PK
        INTEGER habitId FK
        INTEGER completedDate
    }

    activity_logs {
        INTEGER id PK
        TEXT rawInput
        TEXT inputType
        TEXT detectedAction
        TEXT category
        INTEGER durationMinutes
        INTEGER activityDate
        TEXT timeOfDay
        INTEGER activityTimestamp
        INTEGER loggedAt
    }

    habits ||--o{ habit_completions : "ON DELETE CASCADE"
```

### 1.2 Tables & Columns

#### `tasks` ([`TaskEntity.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/task/data/local/TaskEntity.kt))
| Column | Kotlin Type | SQLite Type | Constraints / Default | Notes |
|---|---|---|---|---|
| `id` | `Long` | `INTEGER` | `PK`, `autoGenerate = true` | Task ID |
| `title` | `String` | `TEXT` | `NOT NULL` | Task title |
| `timeOfDay` | `TimeOfDay?` | `TEXT` | Nullable (`null`) | `MORNING`, `AFTERNOON`, `EVENING`, or `null` (Any Time) |
| `isCompleted` | `Boolean` | `INTEGER` | `NOT NULL`, default `false` | Completion flag |
| `taskDate` | `LocalDate` | `INTEGER` | `NOT NULL` | Epoch day (`LocalDate.toEpochDay()`) |

#### `habits` ([`HabitEntity.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/habit/data/local/HabitEntity.kt))
| Column | Kotlin Type | SQLite Type | Constraints / Default | Notes |
|---|---|---|---|---|
| `id` | `Long` | `INTEGER` | `PK`, `autoGenerate = true` | Habit ID |
| `name` | `String` | `TEXT` | `NOT NULL` | Habit title |
| `cue` | `String?` | `TEXT` | Nullable (`null`) | Context/trigger cue |
| `targetCompletionsPerWeek` | `Int` | `INTEGER` | `NOT NULL`, default `7` | Constrained `1..7` in `HabitViewModel` |
| `frequencyType` | `String` | `TEXT` | `NOT NULL`, default `'DAILY'` | Added in v3 (`DAILY`, `SPECIFIC_DAYS`, `WEEKLY_TARGET`) |
| `targetDays` | `String` | `TEXT` | `NOT NULL`, default `''` | Added in v3; comma-separated ISO weekdays (`1..7`) |

#### `habit_completions` ([`HabitCompletionEntity.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/habit/data/local/HabitCompletionEntity.kt))
| Column | Kotlin Type | SQLite Type | Constraints / Default | Notes |
|---|---|---|---|---|
| `id` | `Long` | `INTEGER` | `PK`, `autoGenerate = true` | Completion ID |
| `habitId` | `Long` | `INTEGER` | `FK -> habits.id`, `ON DELETE CASCADE`, `INDEX` | Owning habit |
| `completedDate` | `LocalDate` | `INTEGER` | `NOT NULL`, `UNIQUE(habitId, completedDate)` | Epoch day; prevents duplicate daily check-ins |

#### `activity_logs` ([`ActivityLogEntity.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/journal/data/local/ActivityLogEntity.kt))
| Column | Kotlin Type | SQLite Type | Constraints / Default | Notes |
|---|---|---|---|---|
| `id` | `Long` | `INTEGER` | `PK`, `autoGenerate = true` | Log ID |
| `rawInput` | `String` | `TEXT` | `NOT NULL` | Confirmed text/voice string |
| `inputType` | `InputType` | `TEXT` | `NOT NULL`, default `TEXT` | `TEXT` or `VOICE` |
| `detectedAction` | `String` | `TEXT` | `NOT NULL` | Normalized action title |
| `category` | `ActivityCategory` | `TEXT` | `NOT NULL`, default `OTHER` | `STUDY`, `FITNESS`, `WORK`, `PERSONAL`, `OTHER` |
| `durationMinutes` | `Int?` | `INTEGER` | Nullable (`null`) | Minutes spent |
| `activityDate` | `LocalDate` | `INTEGER` | `NOT NULL` | Epoch day |
| `timeOfDay` | `TimeOfDay?` | `TEXT` | Nullable (`null`) | `MORNING`, `AFTERNOON`, `EVENING`, or `null` |
| `activityTimestamp` | `Instant?` | `INTEGER` | Nullable (`null`) | Optional exact instant (epoch ms) |
| `loggedAt` | `Instant` | `INTEGER` | `NOT NULL`, default `Instant.now()` | Record creation instant (epoch ms) |

### 1.3 TypeConverters & Date/Time Rules

Implemented in [`Converters.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/core/database/Converters.kt):
- **`LocalDate` ↔ `Long`:** `toEpochDay()` / `LocalDate.ofEpochDay()`. Represents a calendar date (count of days), never epoch milliseconds.
- **`Instant` ↔ `Long`:** `toEpochMilli()` / `Instant.ofEpochMilli()`.
- **`TimeOfDay` ↔ `String`:** `.name`; unknown strings safely fall back to `null`.
- **`ActivityCategory` ↔ `String`:** `.name`; unknown strings safely fall back to `ActivityCategory.OTHER`.
- **`InputType` ↔ `String`:** `.name`; unknown strings safely fall back to `InputType.TEXT`.

### 1.4 Schema Migrations

| Version | Migration | SQL / Behavior |
|---|---|---|
| `1 -> 2` | `MIGRATION_1_2` | `CREATE TABLE IF NOT EXISTS activity_logs (...)` |
| `2 -> 3` | `MIGRATION_2_3` | `ALTER TABLE habits ADD COLUMN frequencyType TEXT NOT NULL DEFAULT 'DAILY'` and `targetDays TEXT NOT NULL DEFAULT ''` |
| Downgrade | `fallbackToDestructiveMigrationOnDowngrade()` | Applied only on schema downgrade; upgrades always preserve user data |

---

## 2. SharedPreferences Data Dictionary (`effort_log_settings`)

Managed in [`SettingsManager.kt`](../app/src/main/java/com/nguyenbaolong/myapplication/feature/settings/SettingsManager.kt) (`Context.MODE_PRIVATE`).

| Preference Key | Type | Default (`loadSettings`) | Description |
|---|---|---|---|
| `theme_mode` | `String` | `SYSTEM` *(note: `AppSettings()` default is `LIGHT`)* | `LIGHT`, `DARK`, or `SYSTEM` |
| `start_of_day_hour` | `Int` | `5` | Logical day rollover hour (`0..23`) |
| `task_reminder_enabled` | `Boolean` | `true` | Enable daily task notification |
| `task_reminder_hour` | `Int` | `9` | Hour for task alarm |
| `habit_reminder_enabled` | `Boolean` | `true` | Enable daily habit notification |
| `habit_reminder_hour` | `Int` | `12` | Hour for habit alarm |
| `journal_reminder_enabled` | `Boolean` | `true` | Enable daily journal notification |
| `journal_reminder_hour` | `Int` | `20` | Hour for journal alarm |
| `primary_goal` | `String` | `"Master Daily Consistency"` | User's headline goal on `Today` |
| `companion_name` | `String` | `"Effort Sprout"` | Custom Effy companion name |
| `companion_xp` | `Int` | `0` | Accumulated XP (`>= 0`) |
| `has_seen_onboarding` | `Boolean` | `false` | Onboarding completion flag |
| `reduce_motion` | `Boolean` | `false` | Accessibility reduced-animation flag |
| `quick_moves_today` | `Int` | `0` | Quick Moves completed on `quick_moves_today_epoch_day` |
| `quick_moves_today_epoch_day` | `Long` | `0L` | Effective epoch day of `quick_moves_today` |
| `quick_moves_total` | `Int` | `0` | Lifetime Quick Moves completed |
| `streak_shields` | `Int` | `1` | Available Streak Shields (`0..3`), +1 per `150 XP` |
| `log_energy_map` | `String` | `""` | Serialized `logId:HIGH\|STEADY\|LOW;...` (avoids Room schema change) |
| `selected_habitat_id` | `String` | `"sunny_meadow"` | Active `HabitatTheme.id` |
| `effort_coins` | `Int` | `50` | Current spendable Effort Coin balance |
| `total_coins_earned` | `Int` | `0` | Lifetime Effort Coins earned |
| `daily_rewarded_keys` | `String` | `""` | Pipe-delimited (`\|`) anti-farming keys claimed on `daily_rewarded_epoch_day` |
| `daily_rewarded_epoch_day` | `Long` | `0L` | Effective epoch day for `daily_rewarded_keys` |
| `owned_cosmetic_ids` | `String` | `MascotCatalog.defaultFreeIds` | Pipe-delimited owned cosmetic & habitat IDs |
| `equipped_headwear` | `String` | `"head_none"` | Equipped `HEADWEAR` cosmetic ID |
| `equipped_eyewear` | `String` | `"eye_none"` | Equipped `EYEWEAR` cosmetic ID |
| `equipped_neck` | `String` | `"neck_none"` | Equipped `NECK_OUTFIT` cosmetic ID |
| `equipped_handheld` | `String` | `"hand_none"` | Equipped `HANDHELD` cosmetic ID |
| `equipped_feather_color` | `String` | `"color_tangerine"` | Equipped `FEATHER_COLOR` cosmetic ID |
| `app_language` | `String` | `"SYSTEM"` | `SYSTEM`, `VI`, or `EN` |
| `ai_server_enabled` | `Boolean` | `true` | Master toggle for LocalChat AI Server |
| `ai_server_base_url` | `String` | `""` | Custom server URL override (empty falls back to `LocalChatServerConfig.BASE_URL`) |
| `ai_device_token` | `String` | `""` | Bearer token received from `POST /register` |
| `ai_token_server_url` | `String` | `""` | Server URL bound to `ai_device_token` (auto-clears token on URL change) |
| `ai_share_context_enabled` | `Boolean` | `false` | Opt-in toggle for sending task/habit summary to AI Coach |
| `sound_effects_enabled` | `Boolean` | `true` | Enable tactile `SoundPool` effects |
| `sound_effects_volume` | `Float` | `0.70f` | Master SFX gain (`0.10f..1.0f`; presets `0.35f`, `0.70f`, `1.0f`) |

> **Wipe Data behavior:** Calling `SettingsManager.clearAllSettings()` runs `prefs.edit().clear().apply()` and reloads defaults (restoring initial `effort_coins = 50`, `streak_shields = 1`, and `has_seen_onboarding = false`).
