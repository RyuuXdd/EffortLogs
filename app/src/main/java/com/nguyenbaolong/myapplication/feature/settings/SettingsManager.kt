package com.nguyenbaolong.myapplication.feature.settings

import android.content.Context
import android.content.SharedPreferences
import com.nguyenbaolong.myapplication.core.i18n.AppLanguage
import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import com.nguyenbaolong.myapplication.feature.ai.data.remote.LocalChatServerConfig
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEngine
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEvent
import com.nguyenbaolong.myapplication.feature.shop.domain.CosmeticItem
import com.nguyenbaolong.myapplication.feature.shop.domain.CosmeticSlot
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotCatalog
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotLoadout
import com.nguyenbaolong.myapplication.feature.shop.domain.PurchaseResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicLong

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
    val logEnergyMap: Map<Long, EnergyLevel> = emptyMap(),
    val selectedHabitatId: String = HabitatTheme.SUNNY_MEADOW.id,
    val effortCoins: Int = CoinRewardEngine.WELCOME_BONUS_COINS,
    val totalCoinsEarned: Int = 0,
    val dailyRewardedKeys: Set<String> = emptySet(),
    val dailyRewardedEpochDay: Long = 0L,
    val ownedCosmeticIds: Set<String> = MascotCatalog.defaultFreeIds,
    val equippedLoadout: MascotLoadout = MascotLoadout.Default,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val aiServerEnabled: Boolean = true,
    val aiServerBaseUrl: String = "",
    val aiDeviceToken: String = "",
    val aiTokenServerUrl: String = "",
    val aiShareContextEnabled: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val soundEffectsVolume: Float = SettingsManager.SOUND_VOLUME_BALANCED
)

class SettingsManager internal constructor(
    private val prefs: SharedPreferences
) {
    constructor(context: Context) : this(
        context.getSharedPreferences("effort_log_settings", Context.MODE_PRIVATE)
    )

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _coinRewards = MutableSharedFlow<CoinRewardEvent>(extraBufferCapacity = 16)
    val coinRewards: SharedFlow<CoinRewardEvent> = _coinRewards.asSharedFlow()

    private val coinEventSeq = AtomicLong(1L)

    companion object {
        const val MAX_STREAK_SHIELDS = 3
        const val XP_PER_STREAK_SHIELD = 150
        const val SOUND_VOLUME_SOFT = 0.35f
        const val SOUND_VOLUME_BALANCED = 0.70f
        const val SOUND_VOLUME_CRISP = 1.0f
        const val MIN_SOUND_VOLUME = 0.10f
        const val MAX_SOUND_VOLUME = 1.0f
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
            logEnergyMap = parseEnergyMap(rawEnergy),
            selectedHabitatId = HabitatTheme.fromId(prefs.getString("selected_habitat_id", null)).id,
            effortCoins = prefs.getInt("effort_coins", CoinRewardEngine.WELCOME_BONUS_COINS).coerceAtLeast(0),
            totalCoinsEarned = prefs.getInt("total_coins_earned", 0).coerceAtLeast(0),
            dailyRewardedKeys = parseStringSet(prefs.getString("daily_rewarded_keys", "") ?: ""),
            dailyRewardedEpochDay = prefs.getLong("daily_rewarded_epoch_day", 0L),
            ownedCosmeticIds = MascotCatalog.defaultFreeIds + parseStringSet(prefs.getString("owned_cosmetic_ids", "") ?: ""),
            equippedLoadout = MascotLoadout(
                headwearId = prefs.getString("equipped_headwear", MascotCatalog.NONE_HEADWEAR) ?: MascotCatalog.NONE_HEADWEAR,
                eyewearId = prefs.getString("equipped_eyewear", MascotCatalog.NONE_EYEWEAR) ?: MascotCatalog.NONE_EYEWEAR,
                neckOutfitId = prefs.getString("equipped_neck", MascotCatalog.NONE_NECK) ?: MascotCatalog.NONE_NECK,
                handheldId = prefs.getString("equipped_handheld", MascotCatalog.NONE_HANDHELD) ?: MascotCatalog.NONE_HANDHELD,
                featherColorId = prefs.getString("equipped_feather_color", MascotCatalog.COLOR_TANGERINE) ?: MascotCatalog.COLOR_TANGERINE
            ),
            appLanguage = AppLanguage.fromName(prefs.getString("app_language", AppLanguage.SYSTEM.name)),
            aiServerEnabled = prefs.getBoolean("ai_server_enabled", true),
            aiServerBaseUrl = prefs.getString("ai_server_base_url", "") ?: "",
            aiDeviceToken = prefs.getString("ai_device_token", "") ?: "",
            aiTokenServerUrl = prefs.getString("ai_token_server_url", "") ?: "",
            aiShareContextEnabled = prefs.getBoolean("ai_share_context_enabled", false),
            soundEffectsEnabled = prefs.getBoolean("sound_effects_enabled", true),
            soundEffectsVolume = prefs.getFloat("sound_effects_volume", SOUND_VOLUME_BALANCED)
                .coerceIn(MIN_SOUND_VOLUME, MAX_SOUND_VOLUME)
        )
    }

    private fun parseStringSet(raw: String): Set<String> =
        if (raw.isBlank()) emptySet()
        else raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    private fun serializeStringSet(values: Set<String>): String =
        values.joinToString("|")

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

    fun setSoundEffectsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_effects_enabled", enabled).apply()
        _settings.value = _settings.value.copy(soundEffectsEnabled = enabled)
    }

    fun setSoundEffectsVolume(volume: Float) {
        val clamped = volume.coerceIn(MIN_SOUND_VOLUME, MAX_SOUND_VOLUME)
        prefs.edit().putFloat("sound_effects_volume", clamped).apply()
        _settings.value = _settings.value.copy(soundEffectsVolume = clamped)
    }

    fun setAppLanguage(language: AppLanguage) {
        prefs.edit().putString("app_language", language.name).apply()
        _settings.value = _settings.value.copy(appLanguage = language)
    }

    fun setAiServerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("ai_server_enabled", enabled).apply()
        _settings.value = _settings.value.copy(aiServerEnabled = enabled)
    }

    /**
     * Persists a custom Local AI server base URL (e.g., PC LAN IP on physical phones).
     * Blank or matching [LocalChatServerConfig.BASE_URL] resets back to the default override ("").
     * Automatically clears the cached device token whenever the target server URL changes.
     */
    fun setAiServerBaseUrl(rawUrl: String) {
        val defaultNormalized = LocalChatServerConfig.BASE_URL.trim().trimEnd('/')
        val trimmed = rawUrl.trim().trimEnd('/')
        val persisted = if (trimmed.isEmpty() || trimmed == defaultNormalized) "" else trimmed
        val effectiveUrl = persisted.ifEmpty { defaultNormalized }
        val current = _settings.value
        val shouldClearToken = current.aiDeviceToken.isNotBlank() &&
            current.aiTokenServerUrl != effectiveUrl

        val editor = prefs.edit().putString("ai_server_base_url", persisted)
        if (shouldClearToken) {
            editor.remove("ai_device_token").remove("ai_token_server_url")
        }
        editor.apply()

        _settings.value = current.copy(
            aiServerBaseUrl = persisted,
            aiDeviceToken = if (shouldClearToken) "" else current.aiDeviceToken,
            aiTokenServerUrl = if (shouldClearToken) "" else current.aiTokenServerUrl
        )
    }

    fun resetAiServerBaseUrl() {
        setAiServerBaseUrl("")
    }

    fun getEffectiveAiServerUrl(): String {
        return _settings.value.aiServerBaseUrl
            .trim()
            .trimEnd('/')
            .ifEmpty { LocalChatServerConfig.BASE_URL.trim().trimEnd('/') }
    }

    fun setAiDeviceToken(token: String, serverUrl: String = "") {
        val trimmedToken = token.trim()
        val trimmedUrl = serverUrl.trim().trimEnd('/')
        prefs.edit()
            .putString("ai_device_token", trimmedToken)
            .putString("ai_token_server_url", trimmedUrl)
            .apply()
        _settings.value = _settings.value.copy(
            aiDeviceToken = trimmedToken,
            aiTokenServerUrl = trimmedUrl
        )
    }

    fun clearAiDeviceToken() {
        prefs.edit()
            .remove("ai_device_token")
            .remove("ai_token_server_url")
            .apply()
        _settings.value = _settings.value.copy(
            aiDeviceToken = "",
            aiTokenServerUrl = ""
        )
    }

    fun setAiShareContextEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("ai_share_context_enabled", enabled).apply()
        _settings.value = _settings.value.copy(aiShareContextEnabled = enabled)
    }

    /** Persists the user's selected [HabitatTheme] ID with safe fallback to Sunny Meadow. */
    fun setSelectedHabitat(habitatId: String) {
        val resolvedId = HabitatTheme.fromId(habitatId).id
        prefs.edit().putString("selected_habitat_id", resolvedId).apply()
        _settings.value = _settings.value.copy(selectedHabitatId = resolvedId)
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

    /**
     * Awards repeatable Effort Coins (e.g., Quick Move, Focus Sprint, Box Breathing)
     * and emits a [CoinRewardEvent] for the global notification host.
     */
    fun awardCoins(amount: Int, reason: String): CoinRewardEvent? {
        if (amount <= 0) return null
        val current = _settings.value
        val newBalance = (current.effortCoins + amount).coerceAtLeast(0)
        val newTotal = (current.totalCoinsEarned + amount).coerceAtLeast(0)

        prefs.edit()
            .putInt("effort_coins", newBalance)
            .putInt("total_coins_earned", newTotal)
            .apply()

        _settings.value = current.copy(
            effortCoins = newBalance,
            totalCoinsEarned = newTotal
        )

        val event = CoinRewardEvent(
            id = coinEventSeq.getAndIncrement(),
            amount = amount,
            newBalance = newBalance,
            reason = reason
        )
        _coinRewards.tryEmit(event)
        return event
    }

    /**
     * Anti-farming coin award: grants [amount] coins at most once per [rewardKey] on [effectiveDate].
     * Automatically clears claimed keys when [effectiveDate] advances to a new logical day.
     */
    fun awardCoinsOnce(
        rewardKey: String,
        amount: Int,
        reason: String,
        effectiveDate: LocalDate = LocalDate.now()
    ): CoinRewardEvent? {
        if (amount <= 0 || rewardKey.isBlank()) return null
        val current = _settings.value
        val targetEpochDay = effectiveDate.toEpochDay()
        val activeKeys = if (current.dailyRewardedEpochDay == targetEpochDay) {
            current.dailyRewardedKeys
        } else {
            emptySet()
        }

        if (rewardKey in activeKeys) {
            return null
        }

        val updatedKeys = activeKeys + rewardKey
        val newBalance = (current.effortCoins + amount).coerceAtLeast(0)
        val newTotal = (current.totalCoinsEarned + amount).coerceAtLeast(0)

        prefs.edit()
            .putInt("effort_coins", newBalance)
            .putInt("total_coins_earned", newTotal)
            .putString("daily_rewarded_keys", serializeStringSet(updatedKeys))
            .putLong("daily_rewarded_epoch_day", targetEpochDay)
            .apply()

        _settings.value = current.copy(
            effortCoins = newBalance,
            totalCoinsEarned = newTotal,
            dailyRewardedKeys = updatedKeys,
            dailyRewardedEpochDay = targetEpochDay
        )

        val event = CoinRewardEvent(
            id = coinEventSeq.getAndIncrement(),
            amount = amount,
            newBalance = newBalance,
            reason = reason
        )
        _coinRewards.tryEmit(event)
        return event
    }

    /** Returns true if [rewardKey] has already been claimed on [effectiveDate]. */
    fun hasClaimedReward(rewardKey: String, effectiveDate: LocalDate = LocalDate.now()): Boolean {
        val current = _settings.value
        return current.dailyRewardedEpochDay == effectiveDate.toEpochDay() &&
            rewardKey in current.dailyRewardedKeys
    }

    /**
     * Atomically spends [amount] Effort Coins if balance is sufficient.
     * Returns `true` on success or `false` without mutating state when funds are insufficient.
     */
    fun spendCoins(amount: Int): Boolean {
        if (amount < 0) return false
        if (amount == 0) return true
        val current = _settings.value
        if (current.effortCoins < amount) return false

        val newBalance = current.effortCoins - amount
        prefs.edit().putInt("effort_coins", newBalance).apply()
        _settings.value = current.copy(effortCoins = newBalance)
        return true
    }

    /**
     * Atomically purchases [item] using Effort Coins if not yet owned and balance is sufficient.
     */
    fun purchaseCosmetic(item: CosmeticItem): PurchaseResult {
        val current = _settings.value
        if (item.isDefaultFree || item.id in current.ownedCosmeticIds) {
            return PurchaseResult.AlreadyOwned
        }
        if (current.effortCoins < item.priceCoins) {
            return PurchaseResult.InsufficientCoins(missing = item.priceCoins - current.effortCoins)
        }

        val newBalance = current.effortCoins - item.priceCoins
        val updatedOwned = current.ownedCosmeticIds + item.id

        prefs.edit()
            .putInt("effort_coins", newBalance)
            .putString("owned_cosmetic_ids", serializeStringSet(updatedOwned))
            .apply()

        _settings.value = current.copy(
            effortCoins = newBalance,
            ownedCosmeticIds = updatedOwned
        )
        return PurchaseResult.Success
    }

    /**
     * Equips an owned [item] into its corresponding slot (or updates [selectedHabitatId] for habitats).
     * Returns `false` if the user does not own the item yet.
     */
    fun equipCosmetic(item: CosmeticItem): Boolean {
        val current = _settings.value
        if (!item.isDefaultFree && item.id !in current.ownedCosmeticIds) {
            return false
        }

        if (item.slot == CosmeticSlot.HABITAT) {
            setSelectedHabitat(item.id)
            return true
        }

        val updatedLoadout = current.equippedLoadout.withItem(item)
        val prefKey = when (item.slot) {
            CosmeticSlot.HEADWEAR -> "equipped_headwear"
            CosmeticSlot.EYEWEAR -> "equipped_eyewear"
            CosmeticSlot.NECK_OUTFIT -> "equipped_neck"
            CosmeticSlot.HANDHELD -> "equipped_handheld"
            CosmeticSlot.FEATHER_COLOR -> "equipped_feather_color"
            CosmeticSlot.HABITAT -> return true
        }

        prefs.edit().putString(prefKey, item.id).apply()
        _settings.value = current.copy(equippedLoadout = updatedLoadout)
        return true
    }

    fun clearAllSettings() {
        prefs.edit().clear().apply()
        _settings.value = loadSettings()
    }
}
