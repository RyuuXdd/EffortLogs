package com.nguyenbaolong.myapplication.feature.ai.domain

import com.nguyenbaolong.myapplication.core.utils.DateUtils
import com.nguyenbaolong.myapplication.feature.habit.data.repository.HabitRepository
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import com.nguyenbaolong.myapplication.feature.task.data.repository.TaskRepository
import kotlinx.coroutines.flow.first

/**
 * Builds a compact, privacy-aware summary of today's Tasks and Habits (excluding journal text)
 * only when the user explicitly opts into sharing daily context with the AI Coach.
 */
class BuildDailyAiContextUseCase(
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val settingsManager: SettingsManager
) {
    suspend operator fun invoke(): String? {
        val settings = settingsManager.settings.value
        if (!settings.aiShareContextEnabled) return null

        val effectiveDate = DateUtils.getEffectiveDate(startOfDayHour = settings.startOfDayHour)
        val tasks = taskRepository.getTasksForDate(effectiveDate).first()
        val habits = habitRepository.getAllHabits().first()
        val completions = habitRepository.getAllCompletions().first()
        val completedHabitIds = completions
            .filter { it.completedDate == effectiveDate }
            .map { it.habitId }
            .toSet()

        val doneTasks = tasks.count { it.isCompleted }
        val pendingTaskNames = tasks.filter { !it.isCompleted }.take(4).joinToString(", ") { it.title }
        val doneHabits = habits.count { it.id in completedHabitIds }
        val pendingHabitNames = habits.filter { it.id !in completedHabitIds }.take(4).joinToString(", ") { it.name }

        return buildString {
            append("Goal: ").append(settings.primaryGoal)
            append(" | Tasks today: ").append(doneTasks).append('/').append(tasks.size)
            if (pendingTaskNames.isNotEmpty()) {
                append(" (Pending: ").append(pendingTaskNames).append(')')
            }
            append(" | Habits today: ").append(doneHabits).append('/').append(habits.size)
            if (pendingHabitNames.isNotEmpty()) {
                append(" (Pending: ").append(pendingHabitNames).append(')')
            }
        }.take(500)
    }
}
