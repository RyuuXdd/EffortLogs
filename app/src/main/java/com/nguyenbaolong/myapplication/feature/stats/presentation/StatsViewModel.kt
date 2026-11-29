package com.nguyenbaolong.myapplication.feature.stats.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nguyenbaolong.myapplication.core.utils.DateUtils
import com.nguyenbaolong.myapplication.feature.habit.data.repository.HabitRepository
import com.nguyenbaolong.myapplication.feature.habit.domain.calculateStreaks
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import com.nguyenbaolong.myapplication.feature.journal.data.repository.JournalRepository
import com.nguyenbaolong.myapplication.feature.settings.AppSettings
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.stats.domain.PersonalInsight
import com.nguyenbaolong.myapplication.feature.stats.domain.PersonalInsightsEngine
import com.nguyenbaolong.myapplication.feature.task.data.repository.TaskRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class CategoryStat(
    val category: ActivityCategory,
    val totalMinutes: Int,
    val count: Int
)

data class ReceiptLineItem(
    val title: String,
    val rightMeta: String
)

data class StatsUiState(
    val isLoading: Boolean = true,
    val todayCompletedTasks: Int = 0,
    val todayTotalTasks: Int = 0,
    val todayCompletionRate: Int = 0,
    val weekCompletedTasks: Int = 0,
    val weekTotalTasks: Int = 0,
    val weekCompletionRate: Int = 0,
    val weekTaskDelta: Int? = null,
    val totalHabitsCount: Int = 0,
    val habitsCompletedToday: Int = 0,
    val habitConsistencyRate: Int = 0,
    val bestStreakAcrossHabits: Int = 0,
    val categoryStatsToday: List<CategoryStat> = emptyList(),
    val categoryStats: List<CategoryStat> = emptyList(),
    val categoryStatsMonth: List<CategoryStat> = emptyList(),
    val totalMinutesToday: Int = 0,
    val totalMinutesThisWeek: Int = 0,
    val totalMinutesThisMonth: Int = 0,
    val mostActiveDay: String? = null,
    val mostActiveCategory: ActivityCategory? = null,
    val heatmapData: Map<LocalDate, Int> = emptyMap(),
    val insights: List<PersonalInsight> = emptyList(),
    val todayReceiptItems: List<ReceiptLineItem> = emptyList(),
    val todayQuickMovesCount: Int = 0,
    val companionXp: Int = 0
)

class StatsViewModel(
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val journalRepository: JournalRepository,
    private val settingsManager: SettingsManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatsUiState())
    val uiState: StateFlow<StatsUiState> = _uiState.asStateFlow()

    init {
        loadStatistics()
    }

    fun loadStatistics() {
        val settingsFlow = settingsManager?.settings ?: flowOf(AppSettings())

        viewModelScope.launch {
            combine(
                taskRepository.getAllTasks(),
                habitRepository.getAllHabits(),
                habitRepository.getAllCompletions(),
                journalRepository.getAllLogs(),
                settingsFlow
            ) { allTasks, habits, allCompletions, allLogs, settings ->
                val today = DateUtils.getEffectiveDate(startOfDayHour = settings.startOfDayHour)
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val sunday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                val prevMonday = monday.minusWeeks(1)
                val prevSunday = sunday.minusWeeks(1)
                val monthStart = today.withDayOfMonth(1)

                // Today Tasks
                val todayTasks = allTasks.filter { it.taskDate == today }
                val todayTotal = todayTasks.size
                val todayCompleted = todayTasks.count { it.isCompleted }
                val todayRate = if (todayTotal > 0) (todayCompleted * 100) / todayTotal else 0

                // This Week Tasks (Mon..Sun)
                val weekTasks = allTasks.filter { !it.taskDate.isBefore(monday) && !it.taskDate.isAfter(sunday) }
                val weekTotal = weekTasks.size
                val weekCompleted = weekTasks.count { it.isCompleted }
                val weekRate = if (weekTotal > 0) (weekCompleted * 100) / weekTotal else 0

                // Previous Week Tasks (Mon..Sun) for real period-over-period delta
                val prevWeekTasks = allTasks.filter { !it.taskDate.isBefore(prevMonday) && !it.taskDate.isAfter(prevSunday) }
                val prevWeekRate: Int? = if (prevWeekTasks.isNotEmpty()) {
                    (prevWeekTasks.count { it.isCompleted } * 100) / prevWeekTasks.size
                } else {
                    null
                }
                val realWeekDelta: Int? = if (weekTotal > 0 && prevWeekRate != null) {
                    weekRate - prevWeekRate
                } else {
                    null
                }

                // Real Habit Consistency & Best Streak
                val completionsByHabit = allCompletions.groupBy { it.habitId }
                var bestStreak = 0
                var habitsDoneToday = 0
                var weekHabitCompletions = 0
                var weekHabitTargetSum = 0

                habits.forEach { habit ->
                    val dates = completionsByHabit[habit.id].orEmpty().map { it.completedDate }
                    if (dates.contains(today)) habitsDoneToday++
                    val (_, best) = calculateStreaks(dates = dates, today = today, habit = habit)
                    if (best > bestStreak) bestStreak = best
                    weekHabitCompletions += dates.count { !it.isBefore(monday) && !it.isAfter(sunday) }
                    weekHabitTargetSum += habit.targetCompletionsPerWeek.coerceIn(1, 7)
                }

                val habitConsistency = if (weekHabitTargetSum > 0) {
                    ((weekHabitCompletions * 100) / weekHabitTargetSum).coerceIn(0, 100)
                } else {
                    0
                }

                // Effort Logs by Period
                val todayLogs = allLogs.filter { it.activityDate == today }
                val weekLogs = allLogs.filter { !it.activityDate.isBefore(monday) && !it.activityDate.isAfter(sunday) }
                val monthLogs = allLogs.filter { !it.activityDate.isBefore(monthStart) && !it.activityDate.isAfter(today) }

                val totalMinutesToday = todayLogs.sumOf { it.durationMinutes ?: 0 }
                val totalMinutesWeek = weekLogs.sumOf { it.durationMinutes ?: 0 }
                val totalMinutesMonth = monthLogs.sumOf { it.durationMinutes ?: 0 }

                fun groupCategories(logs: List<com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityLogEntity>): List<CategoryStat> =
                    ActivityCategory.entries.map { cat ->
                        val items = logs.filter { it.category == cat }
                        CategoryStat(
                            category = cat,
                            totalMinutes = items.sumOf { it.durationMinutes ?: 0 },
                            count = items.size
                        )
                    }.filter { it.count > 0 }.sortedByDescending { it.totalMinutes }

                val catStatsToday = groupCategories(todayLogs)
                val catStatsWeek = groupCategories(weekLogs)
                val catStatsMonth = groupCategories(monthLogs)

                val mostActiveCat = catStatsWeek.firstOrNull()?.category

                // Most active day in week (ONLY when real logs exist!)
                val mostActiveDayOfWeek = if (weekLogs.isNotEmpty()) {
                    weekLogs.groupBy { it.activityDate.dayOfWeek }
                        .maxByOrNull { (_, list) -> list.sumOf { (it.durationMinutes ?: 1).coerceAtLeast(1) } }
                        ?.key?.name?.lowercase()?.replaceFirstChar { it.uppercase() }
                } else {
                    null
                }

                // Activity Heatmap (last 28 days: logs + completed tasks + completed habits)
                val heatmap = mutableMapOf<LocalDate, Int>()
                for (i in 0..27) {
                    val d = today.minusDays(i.toLong())
                    val count = allLogs.count { it.activityDate == d } +
                        allTasks.count { it.taskDate == d && it.isCompleted } +
                        allCompletions.count { it.completedDate == d }
                    heatmap[d] = count
                }

                // Smart On-Device Correlation Insights
                val insights = PersonalInsightsEngine.generateInsights(
                    tasks = allTasks,
                    habits = habits,
                    logs = allLogs,
                    energyMap = settings.logEnergyMap
                )

                // Daily Effort Receipt itemized list
                val receiptItems = mutableListOf<ReceiptLineItem>()
                todayTasks.filter { it.isCompleted }.forEach { t ->
                    receiptItems.add(ReceiptLineItem(title = t.title, rightMeta = "TASK"))
                }
                habits.filter { h -> completionsByHabit[h.id].orEmpty().any { it.completedDate == today } }
                    .forEach { h ->
                        receiptItems.add(ReceiptLineItem(title = h.name, rightMeta = "HABIT"))
                    }
                todayLogs.forEach { log ->
                    val dur = log.durationMinutes?.let { "${it}m" } ?: "LOG"
                    receiptItems.add(ReceiptLineItem(title = log.detectedAction, rightMeta = dur))
                }

                val todayQuickMoves = if (settings.quickMovesTodayEpochDay == today.toEpochDay()) {
                    settings.quickMovesTodayCount
                } else {
                    0
                }

                StatsUiState(
                    isLoading = false,
                    todayCompletedTasks = todayCompleted,
                    todayTotalTasks = todayTotal,
                    todayCompletionRate = todayRate,
                    weekCompletedTasks = weekCompleted,
                    weekTotalTasks = weekTotal,
                    weekCompletionRate = weekRate,
                    weekTaskDelta = realWeekDelta,
                    totalHabitsCount = habits.size,
                    habitsCompletedToday = habitsDoneToday,
                    habitConsistencyRate = habitConsistency,
                    bestStreakAcrossHabits = bestStreak,
                    categoryStatsToday = catStatsToday,
                    categoryStats = catStatsWeek,
                    categoryStatsMonth = catStatsMonth,
                    totalMinutesToday = totalMinutesToday,
                    totalMinutesThisWeek = totalMinutesWeek,
                    totalMinutesThisMonth = totalMinutesMonth,
                    mostActiveDay = mostActiveDayOfWeek,
                    mostActiveCategory = mostActiveCat,
                    heatmapData = heatmap,
                    insights = insights,
                    todayReceiptItems = receiptItems,
                    todayQuickMovesCount = todayQuickMoves,
                    companionXp = settings.companionXp
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }
}
