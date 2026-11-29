package com.nguyenbaolong.myapplication.feature.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * Lightweight optional Energy Pulse tag for Effort Journal entries.
 * Stored in local Preferences (`logId -> EnergyLevel`) to keep Room DB v3 untouched.
 */
enum class EnergyLevel(val label: String) {
    HIGH("High"),
    STEADY("Steady"),
    LOW("Low")
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val startOfDayHour: Int = 5,
    val taskReminderEnabled: Boolean = true,
    val taskReminderHour: Int = 9,
    val habitReminderEnabled: Boolean = true,
    val habitReminderHour: Int = 12,
    val journalReminderEnabled: Boolean = true,
    val journalReminderHour: Int = 20,
    val primaryGoal: String = "Master Daily Consistency",
    val companionName: String = "Effort Sprout",
    val companionXp: Int = 0,
    val hasSeenOnboarding: Boolean = false,
    val reduceMotion: Boolean = false,
    val quickMovesTodayCount: Int = 0,
    val quickMovesTodayEpochDay: Long = 0L,
    val quickMovesTotalCount: Int = 0,
    val streakShields: Int = 1,
    val logEnergyMap: Map<Long, EnergyLevel> = emptyMap()
)

class SettingsManager internal constructor(
    private val prefs: SharedPreferences
) {
    constructor(context: Context) : this(
        context.getSharedPreferences("effort_log_settings", Context.MODE_PRIVATE)
    )

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    companion object {
        const val MAX_STREAK_SHIELDS = 3
        const val XP_PER_STREAK_SHIELD = 150
    }

    private fun loadSettings(): AppSettings {
        val themeStr = prefs.getString("theme_mode", AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name
        val theme = try { AppThemeMode.valueOf(themeStr) } catch (_: Exception) { AppThemeMode.SYSTEM }
        val startHour = prefs.getInt("start_of_day_hour", 5).coerceIn(0, 23)
        val rawEnergy = prefs.getString("log_energy_map", "") ?: ""
        return AppSettings(
            themeMode = theme,
            startOfDayHour = startHour,
            taskReminderEnabled = prefs.getBoolean("task_reminder_enabled", true),
            taskReminderHour = prefs.getInt("task_reminder_hour", 9),
            habitReminderEnabled = prefs.getBoolean("habit_reminder_enabled", true),
            habitReminderHour = prefs.getInt("habit_reminder_hour", 12),
            journalReminderEnabled = prefs.getBoolean("journal_reminder_enabled", true),
            journalReminderHour = prefs.getInt("journal_reminder_hour", 20),
            primaryGoal = prefs.getString("primary_goal", "Master Daily Consistency") ?: "Master Daily Consistency",
            companionName = prefs.getString("companion_name", "Effort Sprout") ?: "Effort Sprout",
            companionXp = prefs.getInt("companion_xp", 0).coerceAtLeast(0),
            hasSeenOnboarding = prefs.getBoolean("has_seen_onboarding", false),
            reduceMotion = prefs.getBoolean("reduce_motion", false),
            quickMovesTodayCount = prefs.getInt("quick_moves_today", 0).coerceAtLeast(0),
            quickMovesTodayEpochDay = prefs.getLong("quick_moves_today_epoch_day", 0L),
            quickMovesTotalCount = prefs.getInt("quick_moves_total", 0).coerceAtLeast(0),
            streakShields = prefs.getInt("streak_shields", 1).coerceIn(0, MAX_STREAK_SHIELDS),
            logEnergyMap = parseEnergyMap(rawEnergy)
        )
    }

    private fun parseEnergyMap(raw: String): Map<Long, EnergyLevel> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<Long, EnergyLevel>()
        raw.split(";").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val id = parts[0].toLongOrNull()
                val level = try { EnergyLevel.valueOf(parts[1]) } catch (_: Exception) { null }
                if (id != null && level != null) {
                    result[id] = level
                }
            }
        }
        return result
    }

    private fun serializeEnergyMap(map: Map<Long, EnergyLevel>): String =
        map.entries.joinToString(";") { "${it.key}:${it.value.name}" }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setStartOfDayHour(hour: Int) {
        val clamped = hour.coerceIn(0, 23)
        prefs.edit().putInt("start_of_day_hour", clamped).apply()
        _settings.value = _settings.value.copy(startOfDayHour = clamped)
    }

    fun setReminderEnabled(type: String, enabled: Boolean) {
        val key = when (type) {
            "task" -> "task_reminder_enabled"
            "habit" -> "habit_reminder_enabled"
            "journal" -> "journal_reminder_enabled"
            else -> return
        }
        prefs.edit().putBoolean(key, enabled).apply()
        _settings.value = loadSettings()
    }

    fun setPrimaryGoal(goal: String) {
        val trimmed = goal.trim().ifEmpty { "Master Daily Consistency" }
        prefs.edit().putString("primary_goal", trimmed).apply()
        _settings.value = _settings.value.copy(primaryGoal = trimmed)
    }

    fun setCompanionName(name: String) {
        val trimmed = name.trim().ifEmpty { "Effort Sprout" }
        prefs.edit().putString("companion_name", trimmed).apply()
        _settings.value = _settings.value.copy(companionName = trimmed)
    }

    /**
     * Adds [xp] to the companion and awards +1 Streak Shield (capped at [MAX_STREAK_SHIELDS])
     * each time total XP crosses a [XP_PER_STREAK_SHIELD] (150 XP) milestone.
     */
    fun addCompanionXp(xp: Int) {
        val current = _settings.value
        val oldXp = current.companionXp
        val newXp = (oldXp + xp).coerceAtLeast(0)
        val shieldsEarned = if (xp > 0) {
            (newXp / XP_PER_STREAK_SHIELD) - (oldXp / XP_PER_STREAK_SHIELD)
        } else {
            0
        }
        val newShields = (current.streakShields + shieldsEarned).coerceIn(0, MAX_STREAK_SHIELDS)

        prefs.edit()
            .putInt("companion_xp", newXp)
            .putInt("streak_shields", newShields)
            .apply()
        _settings.value = current.copy(
            companionXp = newXp,
            streakShields = newShields
        )
    }

    fun resetCompanionXp() {
        prefs.edit().putInt("companion_xp", 0).apply()
        _settings.value = _settings.value.copy(companionXp = 0)
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("has_seen_onboarding", completed).apply()
        _settings.value = _settings.value.copy(hasSeenOnboarding = completed)
    }

    fun setReduceMotion(enabled: Boolean) {
        prefs.edit().putBoolean("reduce_motion", enabled).apply()
        _settings.value = _settings.value.copy(reduceMotion = enabled)
    }

    /**
     * Stores or clears the optional Energy Pulse tag for an Effort Journal entry [logId]
     * without altering the Room database schema.
     */
    fun setLogEnergy(logId: Long, energy: EnergyLevel?) {
        if (logId <= 0L) return
        val updated = _settings.value.logEnergyMap.toMutableMap()
        if (energy == null) {
            updated.remove(logId)
        } else {
            updated[logId] = energy
        }
        prefs.edit().putString("log_energy_map", serializeEnergyMap(updated)).apply()
        _settings.value = _settings.value.copy(logEnergyMap = updated.toMap())
    }

    fun getLogEnergy(logId: Long): EnergyLevel? = _settings.value.logEnergyMap[logId]

    /**
     * Records a completed Quick Move for [effectiveDate] (derived from Start of Day Hour),
     * atomically rewarding [xpReward] XP (and milestone Streak Shields) and updating counters.
     */
    fun recordQuickMoveCompleted(effectiveDate: LocalDate, xpReward: Int = 15) {
        val current = _settings.value
        val targetEpochDay = effectiveDate.toEpochDay()
        val updatedTodayCount = if (current.quickMovesTodayEpochDay == targetEpochDay) {
            current.quickMovesTodayCount + 1
        } else {
            1
        }
        val updatedTotal = current.quickMovesTotalCount + 1
        val oldXp = current.companionXp
        val updatedXp = (oldXp + xpReward).coerceAtLeast(0)
        val shieldsEarned = if (xpReward > 0) {
            (updatedXp / XP_PER_STREAK_SHIELD) - (oldXp / XP_PER_STREAK_SHIELD)
        } else {
            0
        }
        val updatedShields = (current.streakShields + shieldsEarned).coerceIn(0, MAX_STREAK_SHIELDS)

        prefs.edit()
            .putInt("companion_xp", updatedXp)
            .putInt("streak_shields", updatedShields)
            .putInt("quick_moves_today", updatedTodayCount)
            .putLong("quick_moves_today_epoch_day", targetEpochDay)
            .putInt("quick_moves_total", updatedTotal)
            .apply()

        _settings.value = current.copy(
            companionXp = updatedXp,
            streakShields = updatedShields,
            quickMovesTodayCount = updatedTodayCount,
            quickMovesTodayEpochDay = targetEpochDay,
            quickMovesTotalCount = updatedTotal
        )
    }

    /** Returns how many Quick Moves were completed on [effectiveDate] (0 on a new day). */
    fun getQuickMovesCountForDate(effectiveDate: LocalDate): Int {
        val current = _settings.value
        return if (current.quickMovesTodayEpochDay == effectiveDate.toEpochDay()) {
            current.quickMovesTodayCount
        } else {
            0
        }
    }

    fun clearAllSettings() {
        prefs.edit().clear().apply()
        _settings.value = loadSettings()
    }
}
