package com.nguyenbaolong.myapplication.feature.settings

import android.content.SharedPreferences
import com.nguyenbaolong.myapplication.core.i18n.AppLanguage
import com.nguyenbaolong.myapplication.core.i18n.resolveEffectiveLanguage
import com.nguyenbaolong.myapplication.core.i18n.toSpeechLocaleTag
import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import com.nguyenbaolong.myapplication.feature.ai.data.remote.LocalChatServerConfig
import com.nguyenbaolong.myapplication.feature.rewards.domain.CoinRewardEngine
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotCatalog
import com.nguyenbaolong.myapplication.feature.shop.domain.MascotLoadout
import com.nguyenbaolong.myapplication.feature.shop.domain.PurchaseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class SettingsManagerTest {

    @Test
    fun reduceMotionDefaultsToFalse() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        assertFalse(manager.settings.value.reduceMotion)
    }

    @Test
    fun setReduceMotionUpdatesStateAndPersistsAcrossReload() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        manager.setReduceMotion(true)
        assertTrue(manager.settings.value.reduceMotion)

        // Simulate app restart reading from the same SharedPreferences
        val reloaded = SettingsManager(prefs)
        assertTrue(reloaded.settings.value.reduceMotion)

        reloaded.setReduceMotion(false)
        assertFalse(reloaded.settings.value.reduceMotion)
        assertFalse(SettingsManager(prefs).settings.value.reduceMotion)
    }

    @Test
    fun companionXpAccumulatesAndNeverGoesNegative() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        manager.addCompanionXp(15)
        manager.addCompanionXp(10)
        assertEquals(25, manager.settings.value.companionXp)

        manager.addCompanionXp(-100)
        assertEquals(0, manager.settings.value.companionXp)
    }

    @Test
    fun clearAllSettingsResetsReduceMotionAndPreferences() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        manager.setReduceMotion(true)
        manager.setOnboardingCompleted(true)
        manager.addCompanionXp(80)
        manager.setPrimaryGoal("Run a 10K")

        manager.clearAllSettings()

        val state = manager.settings.value
        assertFalse(state.reduceMotion)
        assertFalse(state.hasSeenOnboarding)
        assertEquals(0, state.companionXp)
        assertEquals(0, state.quickMovesTodayCount)
        assertEquals(0, state.quickMovesTotalCount)
        assertEquals("Master Daily Consistency", state.primaryGoal)
    }

    @Test
    fun recordQuickMoveCompletedTracksXpDailyAndResetsOnNextDay() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)
        val day1 = LocalDate.of(2026, 11, 29)
        val day2 = day1.plusDays(1)

        manager.recordQuickMoveCompleted(effectiveDate = day1, xpReward = 15)
        manager.recordQuickMoveCompleted(effectiveDate = day1, xpReward = 15)

        assertEquals(30, manager.settings.value.companionXp)
        assertEquals(2, manager.getQuickMovesCountForDate(day1))
        assertEquals(0, manager.getQuickMovesCountForDate(day2))
        assertEquals(2, manager.settings.value.quickMovesTotalCount)

        // Advance to next logical day
        manager.recordQuickMoveCompleted(effectiveDate = day2, xpReward = 15)
        assertEquals(45, manager.settings.value.companionXp)
        assertEquals(1, manager.getQuickMovesCountForDate(day2))
        assertEquals(3, manager.settings.value.quickMovesTotalCount)

        // Verify persistence across reload
        val reloaded = SettingsManager(prefs)
        assertEquals(1, reloaded.getQuickMovesCountForDate(day2))
        assertEquals(3, reloaded.settings.value.quickMovesTotalCount)
    }

    @Test
    fun streakShieldsEarnEvery150XpAndCapAtThree() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        assertEquals(1, manager.settings.value.streakShields)

        manager.addCompanionXp(140)
        assertEquals(1, manager.settings.value.streakShields)

        manager.addCompanionXp(15) // crosses 150 -> +1 shield (total 2)
        assertEquals(2, manager.settings.value.streakShields)

        manager.addCompanionXp(500) // crosses multiple milestones -> capped at 3
        assertEquals(SettingsManager.MAX_STREAK_SHIELDS, manager.settings.value.streakShields)
    }

    @Test
    fun energyPulseMapPersistsAndClearsCleanly() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        manager.setLogEnergy(10L, EnergyLevel.HIGH)
        manager.setLogEnergy(20L, EnergyLevel.LOW)

        val reloaded = SettingsManager(prefs)
        assertEquals(EnergyLevel.HIGH, reloaded.getLogEnergy(10L))
        assertEquals(EnergyLevel.LOW, reloaded.getLogEnergy(20L))

        reloaded.setLogEnergy(10L, null)
        assertEquals(null, reloaded.getLogEnergy(10L))
        assertEquals(EnergyLevel.LOW, SettingsManager(prefs).getLogEnergy(20L))
    }

    @Test
    fun selectedHabitatDefaultsPersistsFallsBackAndResets() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        assertEquals(HabitatTheme.SUNNY_MEADOW.id, manager.settings.value.selectedHabitatId)

        manager.setSelectedHabitat(HabitatTheme.HANOI_LANTERN_NIGHT.id)
        assertEquals(HabitatTheme.HANOI_LANTERN_NIGHT.id, manager.settings.value.selectedHabitatId)

        // Persists across reload
        val reloaded = SettingsManager(prefs)
        assertEquals(HabitatTheme.HANOI_LANTERN_NIGHT.id, reloaded.settings.value.selectedHabitatId)

        // Invalid ID falls back safely to Sunny Meadow
        reloaded.setSelectedHabitat("non_existent_habitat")
        assertEquals(HabitatTheme.SUNNY_MEADOW.id, reloaded.settings.value.selectedHabitatId)

        // Persisted valid choice resets cleanly on clearAllSettings
        reloaded.setSelectedHabitat(HabitatTheme.STARLIGHT_AURORA.id)
        reloaded.clearAllSettings()
        assertEquals(HabitatTheme.SUNNY_MEADOW.id, reloaded.settings.value.selectedHabitatId)
    }

    @Test
    fun effortCoinsStartWithWelcomeBonusAwardAndSpendSafely() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        assertEquals(CoinRewardEngine.WELCOME_BONUS_COINS, manager.settings.value.effortCoins)
        assertEquals(0, manager.settings.value.totalCoinsEarned)

        val event = manager.awardCoins(20, "Quick Move")
        assertNotNull(event)
        assertEquals(20, event?.amount)
        assertEquals(70, event?.newBalance)
        assertEquals(70, manager.settings.value.effortCoins)
        assertEquals(20, manager.settings.value.totalCoinsEarned)

        // Spending within balance succeeds
        assertTrue(manager.spendCoins(30))
        assertEquals(40, manager.settings.value.effortCoins)

        // Spending beyond balance fails without mutating balance
        assertFalse(manager.spendCoins(100))
        assertEquals(40, manager.settings.value.effortCoins)

        // Persists across reload
        val reloaded = SettingsManager(prefs)
        assertEquals(40, reloaded.settings.value.effortCoins)
        assertEquals(20, reloaded.settings.value.totalCoinsEarned)
    }

    @Test
    fun awardCoinsOncePreventsSameDayFarmingAndResetsNextDay() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)
        val day1 = LocalDate.of(2026, 11, 29)
        val day2 = day1.plusDays(1)
        val taskKey = CoinRewardEngine.taskRewardKey(7L)

        // First claim on day1 succeeds
        val first = manager.awardCoinsOnce(taskKey, 10, "Task done", day1)
        assertNotNull(first)
        assertEquals(60, manager.settings.value.effortCoins)
        assertTrue(manager.hasClaimedReward(taskKey, day1))

        // Duplicate claim on same day is rejected (anti-farming)
        val duplicate = manager.awardCoinsOnce(taskKey, 10, "Task done", day1)
        assertNull(duplicate)
        assertEquals(60, manager.settings.value.effortCoins)

        // Even after app reload on same day, anti-farming guard still holds
        val reloaded = SettingsManager(prefs)
        assertTrue(reloaded.hasClaimedReward(taskKey, day1))
        assertNull(reloaded.awardCoinsOnce(taskKey, 10, "Task done", day1))

        // On day2, daily keys reset and the same task/habit key can earn again
        assertFalse(reloaded.hasClaimedReward(taskKey, day2))
        val nextDay = reloaded.awardCoinsOnce(taskKey, 10, "Task done", day2)
        assertNotNull(nextDay)
        assertEquals(70, reloaded.settings.value.effortCoins)
    }

    @Test
    fun cosmeticPurchaseAndEquipPersistSafelyAndRejectInsufficientCoins() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        val shades = MascotCatalog.findById(MascotCatalog.EYE_COOL_SHADES)!! // 55 coins
        val crown = MascotCatalog.findById(MascotCatalog.HEAD_CROWN)!! // 200 coins
        val lanternHabitat = MascotCatalog.findById(HabitatTheme.HANOI_LANTERN_NIGHT.id)!! // 160 coins

        // Free defaults owned on init
        assertTrue(manager.settings.value.ownedCosmeticIds.containsAll(MascotCatalog.defaultFreeIds))

        // Starts with 50 welcome coins -> Cool Shades (55) should fail with missing = 5
        val tooExpensive = manager.purchaseCosmetic(shades)
        assertEquals(PurchaseResult.InsufficientCoins(5), tooExpensive)
        assertEquals(50, manager.settings.value.effortCoins)
        assertFalse(manager.equipCosmetic(shades)) // cannot equip unowned item

        // Earn 200 coins (balance 250) -> buy Cool Shades (55) & Lantern Habitat (160)
        manager.awardCoins(200, "Bonus")
        assertEquals(PurchaseResult.Success, manager.purchaseCosmetic(shades))
        assertEquals(195, manager.settings.value.effortCoins)
        assertTrue(shades.id in manager.settings.value.ownedCosmeticIds)

        // Duplicate purchase guard
        assertEquals(PurchaseResult.AlreadyOwned, manager.purchaseCosmetic(shades))
        assertEquals(195, manager.settings.value.effortCoins)

        // Buy & equip habitat
        assertEquals(PurchaseResult.Success, manager.purchaseCosmetic(lanternHabitat))
        assertEquals(35, manager.settings.value.effortCoins)
        assertTrue(manager.equipCosmetic(shades))
        assertTrue(manager.equipCosmetic(lanternHabitat))

        // Crown (200) still unaffordable with 35 coins
        assertEquals(PurchaseResult.InsufficientCoins(165), manager.purchaseCosmetic(crown))

        // Reload and verify ownership & loadout persistence
        val reloaded = SettingsManager(prefs)
        assertEquals(MascotCatalog.EYE_COOL_SHADES, reloaded.settings.value.equippedLoadout.eyewearId)
        assertEquals(HabitatTheme.HANOI_LANTERN_NIGHT.id, reloaded.settings.value.selectedHabitatId)
        assertTrue(shades.id in reloaded.settings.value.ownedCosmeticIds)

        // Reset restores free defaults cleanly
        reloaded.clearAllSettings()
        assertEquals(MascotLoadout.Default, reloaded.settings.value.equippedLoadout)
        assertEquals(MascotCatalog.defaultFreeIds, reloaded.settings.value.ownedCosmeticIds)
    }

    @Test
    fun appLanguagePersistsResolvesLocaleAndMapsSpeechTags() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        assertEquals(AppLanguage.SYSTEM, manager.settings.value.appLanguage)

        manager.setAppLanguage(AppLanguage.VI)
        assertEquals(AppLanguage.VI, manager.settings.value.appLanguage)
        assertEquals(AppLanguage.VI, SettingsManager(prefs).settings.value.appLanguage)

        assertEquals(AppLanguage.VI, resolveEffectiveLanguage(AppLanguage.VI, Locale.US))
        assertEquals(AppLanguage.EN, resolveEffectiveLanguage(AppLanguage.EN, Locale("vi", "VN")))
        assertEquals(AppLanguage.VI, resolveEffectiveLanguage(AppLanguage.SYSTEM, Locale("vi", "VN")))
        assertEquals(AppLanguage.EN, resolveEffectiveLanguage(AppLanguage.SYSTEM, Locale.US))

        assertEquals("vi-VN", toSpeechLocaleTag(AppLanguage.VI, Locale.US))
        assertEquals("en-US", toSpeechLocaleTag(AppLanguage.EN, Locale("vi", "VN")))

        manager.clearAllSettings()
        assertEquals(AppLanguage.SYSTEM, manager.settings.value.appLanguage)
    }

    @Test
    fun aiAssistantSettingsAndInternalTokenPersistAndWipeCleanly() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        assertTrue(manager.settings.value.aiServerEnabled)
        assertFalse(manager.settings.value.aiShareContextEnabled)
        assertEquals("", manager.settings.value.aiDeviceToken)

        manager.setAiDeviceToken("tok.abc", "https://api.example.com/")
        manager.setAiShareContextEnabled(true)
        manager.setAiServerEnabled(false)

        val reloaded = SettingsManager(prefs)
        assertFalse(reloaded.settings.value.aiServerEnabled)
        assertEquals("tok.abc", reloaded.settings.value.aiDeviceToken)
        assertEquals("https://api.example.com", reloaded.settings.value.aiTokenServerUrl)
        assertTrue(reloaded.settings.value.aiShareContextEnabled)

        reloaded.clearAiDeviceToken()
        assertEquals("", reloaded.settings.value.aiDeviceToken)
        assertEquals("", reloaded.settings.value.aiTokenServerUrl)

        reloaded.setAiDeviceToken("tok.final", "https://api.example.com")
        reloaded.clearAllSettings()
        val wiped = reloaded.settings.value
        assertTrue(wiped.aiServerEnabled)
        assertEquals("", wiped.aiDeviceToken)
        assertEquals("", wiped.aiTokenServerUrl)
        assertEquals("", wiped.aiServerBaseUrl)
        assertFalse(wiped.aiShareContextEnabled)
    }

    @Test
    fun customAiServerBaseUrlPersistsInvalidatesTokenAndResetsToDefault() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)
        val defaultUrl = LocalChatServerConfig.BASE_URL.trim().trimEnd('/')

        assertEquals("", manager.settings.value.aiServerBaseUrl)
        assertEquals(defaultUrl, manager.getEffectiveAiServerUrl())

        // Token bound to default server
        manager.setAiDeviceToken("tok.emu", defaultUrl)
        assertEquals("tok.emu", manager.settings.value.aiDeviceToken)

        // Switching to a custom LAN IP normalizes trailing slash and invalidates old token
        manager.setAiServerBaseUrl("  http://192.168.1.42:8000/  ")
        assertEquals("http://192.168.1.42:8000", manager.settings.value.aiServerBaseUrl)
        assertEquals("http://192.168.1.42:8000", manager.getEffectiveAiServerUrl())
        assertEquals("", manager.settings.value.aiDeviceToken)
        assertEquals("", manager.settings.value.aiTokenServerUrl)

        // Persists across reload
        val reloaded = SettingsManager(prefs)
        assertEquals("http://192.168.1.42:8000", reloaded.settings.value.aiServerBaseUrl)
        assertEquals("http://192.168.1.42:8000", reloaded.getEffectiveAiServerUrl())

        // Bind token to LAN server, then reset to default -> clears override & invalidates token
        reloaded.setAiDeviceToken("tok.lan", "http://192.168.1.42:8000")
        reloaded.resetAiServerBaseUrl()
        assertEquals("", reloaded.settings.value.aiServerBaseUrl)
        assertEquals(defaultUrl, reloaded.getEffectiveAiServerUrl())
        assertEquals("", reloaded.settings.value.aiDeviceToken)
        assertEquals("", SettingsManager(prefs).settings.value.aiServerBaseUrl)
    }

    @Test
    fun soundEffectsSettingsPersistClampAndResetCleanly() {
        val prefs = InMemorySharedPreferences()
        val manager = SettingsManager(prefs)

        assertTrue(manager.settings.value.soundEffectsEnabled)
        assertEquals(SettingsManager.SOUND_VOLUME_BALANCED, manager.settings.value.soundEffectsVolume, 0.001f)

        manager.setSoundEffectsEnabled(false)
        manager.setSoundEffectsVolume(SettingsManager.SOUND_VOLUME_SOFT)
        assertFalse(manager.settings.value.soundEffectsEnabled)
        assertEquals(SettingsManager.SOUND_VOLUME_SOFT, manager.settings.value.soundEffectsVolume, 0.001f)

        // Persists across reload
        val reloaded = SettingsManager(prefs)
        assertFalse(reloaded.settings.value.soundEffectsEnabled)
        assertEquals(SettingsManager.SOUND_VOLUME_SOFT, reloaded.settings.value.soundEffectsVolume, 0.001f)

        // Clamps out-of-range volume inputs safely
        reloaded.setSoundEffectsVolume(5.0f)
        assertEquals(SettingsManager.MAX_SOUND_VOLUME, reloaded.settings.value.soundEffectsVolume, 0.001f)
        reloaded.setSoundEffectsVolume(-2.0f)
        assertEquals(SettingsManager.MIN_SOUND_VOLUME, reloaded.settings.value.soundEffectsVolume, 0.001f)

        // Reset restores defaults cleanly
        reloaded.clearAllSettings()
        assertTrue(reloaded.settings.value.soundEffectsEnabled)
        assertEquals(SettingsManager.SOUND_VOLUME_BALANCED, reloaded.settings.value.soundEffectsVolume, 0.001f)
    }

    /** Small in-memory fake of [SharedPreferences] for deterministic JVM unit tests. */
    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?
        ) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?
        ) = Unit

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var clearRequested = false
            private val removals = mutableSetOf<String>()

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = values
            }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) removals.add(key)
            }
            override fun clear(): SharedPreferences.Editor = apply {
                clearRequested = true
            }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearRequested) data.clear()
                removals.forEach { data.remove(it) }
                data.putAll(pending)
            }
        }
    }
}
