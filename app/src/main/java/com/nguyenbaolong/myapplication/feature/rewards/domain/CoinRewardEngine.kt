package com.nguyenbaolong.myapplication.feature.rewards.domain

import java.time.LocalDate

/**
 * Emitted whenever the user earns Effort Coins, consumed by the global reward banner.
 */
data class CoinRewardEvent(
    val id: Long,
    val amount: Int,
    val newBalance: Int,
    val reason: String
)

/**
 * Centralized Effort Coin reward constants and deterministic daily anti-farming key builders.
 */
object CoinRewardEngine {
    const val WELCOME_BONUS_COINS = 50

    const val TASK_COMPLETE = 10
    const val HABIT_COMPLETE = 15
    const val QUICK_MOVE_COMPLETE = 20
    const val FOCUS_SPRINT_COMPLETE = 25
    const val BOX_BREATHING_COMPLETE = 10
    const val JOURNAL_LOG_SAVED = 10
    const val DAILY_ALL_DONE_BONUS = 30

    fun taskRewardKey(taskId: Long): String = "task_$taskId"

    fun habitRewardKey(habitId: Long): String = "habit_$habitId"

    fun journalRewardKey(logId: Long): String = "journal_$logId"

    fun dailyAllDoneBonusKey(date: LocalDate): String = "daily_all_done_${date.toEpochDay()}"
}
