package com.nguyenbaolong.myapplication.feature.stats.domain

import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.habit.data.local.HabitEntity
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityLogEntity
import com.nguyenbaolong.myapplication.feature.settings.EnergyLevel
import com.nguyenbaolong.myapplication.feature.task.data.local.TaskEntity

enum class InsightKind {
    PEAK_TIME,
    TOP_CATEGORY,
    FITNESS_BOOST,
    ENERGY_PATTERN,
    STARTER
}

data class PersonalInsight(
    val kind: InsightKind,
    val title: String,
    val detail: String,
    val highlightBadge: String
)

/**
 * 100% On-Device Personal Insights Engine.
 * Discovers real peak-hour, top-category, energy-pulse, and movement-correlation patterns
 * purely from local tasks, habits, activity logs, and Energy Pulse tags.
 */
object PersonalInsightsEngine {

    fun generateInsights(
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        logs: List<ActivityLogEntity>,
        energyMap: Map<Long, EnergyLevel> = emptyMap()
    ): List<PersonalInsight> {
        if (logs.size < 3) {
            val needed = 3 - logs.size
            val starter = mutableListOf(
                PersonalInsight(
                    kind = InsightKind.STARTER,
                    title = "Build Your Effort Baseline",
                    detail = "Log $needed more ${if (needed == 1) "activity" else "activities"} in Journal, Quick Move, or Focus Sprint to unlock personal rhythm insights.",
                    highlightBadge = "${logs.size}/3 logs"
                )
            )
            if (tasks.isNotEmpty() || habits.isNotEmpty()) {
                val completedCount = tasks.count { it.isCompleted }
                starter.add(
                    PersonalInsight(
                        kind = InsightKind.STARTER,
                        title = "Momentum Is Starting",
                        detail = "You have $completedCount completed ${if (completedCount == 1) "task" else "tasks"} and ${habits.size} active ${if (habits.size == 1) "habit" else "habits"}. Tag Energy Pulse on logs to discover your peak hours.",
                        highlightBadge = "Getting Started"
                    )
                )
            }
            return starter
        }

        val insights = mutableListOf<PersonalInsight>()

        // 1. Peak Energy Window (if >= 2 HIGH energy tags have a timeOfDay) OR Peak Rhythm Time-of-Day
        val highEnergyWithTime = logs.filter { energyMap[it.id] == EnergyLevel.HIGH && it.timeOfDay != null }
        if (highEnergyWithTime.size >= 2) {
            val grouped = highEnergyWithTime.groupingBy { it.timeOfDay!! }.eachCount()
            val bestEntry = grouped.maxByOrNull { it.value }
            if (bestEntry != null) {
                val share = (bestEntry.value * 100) / highEnergyWithTime.size
                val label = timeOfDayLabel(bestEntry.key)
                insights.add(
                    PersonalInsight(
                        kind = InsightKind.ENERGY_PATTERN,
                        title = "Peak Energy: $label",
                        detail = "$share% of your High-energy efforts happen in the ${label.lowercase()}. Protect this window for your hardest work.",
                        highlightBadge = "$share% High"
                    )
                )
            }
        } else {
            val timedLogs = logs.filter { it.timeOfDay != null }
            if (timedLogs.isNotEmpty()) {
                val groupedByMinutes = timedLogs.groupBy { it.timeOfDay!! }
                    .mapValues { (_, list) -> list.sumOf { (it.durationMinutes ?: 15).coerceAtLeast(1) } }
                val totalWeight = groupedByMinutes.values.sum().coerceAtLeast(1)
                val best = groupedByMinutes.maxByOrNull { it.value }
                if (best != null) {
                    val share = (best.value * 100) / totalWeight
                    val label = timeOfDayLabel(best.key)
                    insights.add(
                        PersonalInsight(
                            kind = InsightKind.PEAK_TIME,
                            title = "Strongest Window: $label",
                            detail = "$share% of your logged effort takes place in the ${label.lowercase()}. Schedule priority tasks here.",
                            highlightBadge = "$share% share"
                        )
                    )
                }
            }
        }

        // 2. Top Category Focus Share
        val totalMinutesAll = logs.sumOf { it.durationMinutes ?: 0 }
        val categoryTotals = logs.groupBy { it.category }.mapValues { (_, list) ->
            if (totalMinutesAll > 0) list.sumOf { it.durationMinutes ?: 0 } else list.size
        }
        val topCategory = categoryTotals.maxByOrNull { it.value }
        if (topCategory != null) {
            val denom = if (totalMinutesAll > 0) totalMinutesAll else logs.size
            val share = ((topCategory.value * 100) / denom.coerceAtLeast(1)).coerceIn(1, 100)
            val catName = categoryLabel(topCategory.key)
            val detailText = if (totalMinutesAll > 0) {
                val h = topCategory.value / 60
                val m = topCategory.value % 60
                val timeStr = if (h > 0) "${h}h ${m}m" else "${m}m"
                "$share% of your logged effort ($timeStr) went into $catName."
            } else {
                "$share% of your logged activities (${topCategory.value} entries) focused on $catName."
            }
            insights.add(
                PersonalInsight(
                    kind = InsightKind.TOP_CATEGORY,
                    title = "Top Focus: $catName",
                    detail = detailText,
                    highlightBadge = "$share%"
                )
            )
        }

        // 3. Fitness / Quick Move Correlation with Task Completion Rate
        if (tasks.isNotEmpty()) {
            val fitnessDates = logs.filter { it.category == ActivityCategory.FITNESS }
                .map { it.activityDate }
                .toSet()

            val tasksByDate = tasks.groupBy { it.taskDate }
            val activeMoveDays = tasksByDate.filterKeys { it in fitnessDates }
            val nonMoveDays = tasksByDate.filterKeys { it !in fitnessDates }

            if (activeMoveDays.isNotEmpty() && nonMoveDays.isNotEmpty()) {
                val moveTasks = activeMoveDays.values.flatten()
                val restTasks = nonMoveDays.values.flatten()
                val moveRate = if (moveTasks.isNotEmpty()) (moveTasks.count { it.isCompleted } * 100) / moveTasks.size else 0
                val restRate = if (restTasks.isNotEmpty()) (restTasks.count { it.isCompleted } * 100) / restTasks.size else 0
                val diff = moveRate - restRate

                if (diff > 0) {
                    insights.add(
                        PersonalInsight(
                            kind = InsightKind.FITNESS_BOOST,
                            title = "Movement Boosts Focus",
                            detail = "Days with Fitness or Quick Move logs show +$diff% higher task completion ($moveRate% vs $restRate%).",
                            highlightBadge = "+$diff% tasks"
                        )
                    )
                }
            }
        }

        // Ensure at most 3 crisp insights
        return insights.take(3)
    }

    private fun timeOfDayLabel(timeOfDay: TimeOfDay): String = when (timeOfDay) {
        TimeOfDay.MORNING -> "Morning"
        TimeOfDay.AFTERNOON -> "Afternoon"
        TimeOfDay.EVENING -> "Evening"
    }

    private fun categoryLabel(category: ActivityCategory): String = when (category) {
        ActivityCategory.STUDY -> "Study"
        ActivityCategory.FITNESS -> "Fitness"
        ActivityCategory.WORK -> "Work"
        ActivityCategory.PERSONAL -> "Personal"
        ActivityCategory.OTHER -> "Other"
    }
}
