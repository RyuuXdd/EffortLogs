package com.nguyenbaolong.myapplication.feature.rewards.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CoinRewardEngineTest {

    @Test
    fun standardRewardValuesArePositiveAndBalanced() {
        assertEquals(50, CoinRewardEngine.WELCOME_BONUS_COINS)
        assertEquals(10, CoinRewardEngine.TASK_COMPLETE)
        assertEquals(15, CoinRewardEngine.HABIT_COMPLETE)
        assertEquals(20, CoinRewardEngine.QUICK_MOVE_COMPLETE)
        assertEquals(25, CoinRewardEngine.FOCUS_SPRINT_COMPLETE)
        assertEquals(10, CoinRewardEngine.BOX_BREATHING_COMPLETE)
        assertEquals(10, CoinRewardEngine.JOURNAL_LOG_SAVED)
        assertEquals(30, CoinRewardEngine.DAILY_ALL_DONE_BONUS)
        assertTrue(CoinRewardEngine.FOCUS_SPRINT_COMPLETE > CoinRewardEngine.TASK_COMPLETE)
    }

    @Test
    fun rewardKeysAreDeterministicAndDistinctAcrossTypes() {
        val day1 = LocalDate.of(2026, 11, 29)
        val day2 = day1.plusDays(1)

        assertEquals("task_42", CoinRewardEngine.taskRewardKey(42L))
        assertEquals("habit_42", CoinRewardEngine.habitRewardKey(42L))
        assertEquals("journal_42", CoinRewardEngine.journalRewardKey(42L))
        assertNotEquals(
            CoinRewardEngine.taskRewardKey(42L),
            CoinRewardEngine.habitRewardKey(42L)
        )
        assertNotEquals(
            CoinRewardEngine.dailyAllDoneBonusKey(day1),
            CoinRewardEngine.dailyAllDoneBonusKey(day2)
        )
    }
}
