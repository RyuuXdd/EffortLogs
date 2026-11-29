package com.nguyenbaolong.myapplication.feature.settings

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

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
