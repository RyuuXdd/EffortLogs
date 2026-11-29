package com.nguyenbaolong.myapplication.feature.stats.domain

import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityLogEntity
import com.nguyenbaolong.myapplication.feature.settings.EnergyLevel
import com.nguyenbaolong.myapplication.feature.task.data.local.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PersonalInsightsEngineTest {

    private val baseDate = LocalDate.of(2026, 11, 29)

    @Test
    fun fewerThanThreeLogsReturnsStarterFallbackInsights() {
        val insights = PersonalInsightsEngine.generateInsights(
            tasks = emptyList(),
            habits = emptyList(),
            logs = emptyList()
        )

        assertEquals(1, insights.size)
        assertEquals(InsightKind.STARTER, insights.first().kind)
        assertTrue(insights.first().detail.contains("3 more"))
    }

    @Test
    fun detectsPeakEnergyWindowFromHighEnergyPulseTags() {
        val logs = listOf(
            ActivityLogEntity(id = 1, rawInput = "Study", detectedAction = "Study", category = ActivityCategory.STUDY, durationMinutes = 60, activityDate = baseDate, timeOfDay = TimeOfDay.MORNING),
            ActivityLogEntity(id = 2, rawInput = "Code", detectedAction = "Code", category = ActivityCategory.WORK, durationMinutes = 45, activityDate = baseDate.minusDays(1), timeOfDay = TimeOfDay.MORNING),
            ActivityLogEntity(id = 3, rawInput = "Read", detectedAction = "Read", category = ActivityCategory.STUDY, durationMinutes = 30, activityDate = baseDate.minusDays(2), timeOfDay = TimeOfDay.EVENING)
        )
        val energyMap = mapOf(
            1L to EnergyLevel.HIGH,
            2L to EnergyLevel.HIGH,
            3L to EnergyLevel.LOW
        )

        val insights = PersonalInsightsEngine.generateInsights(
            tasks = emptyList(),
            habits = emptyList(),
            logs = logs,
            energyMap = energyMap
        )

        val energyInsight = insights.firstOrNull { it.kind == InsightKind.ENERGY_PATTERN }
        assertTrue("Expected ENERGY_PATTERN insight", energyInsight != null)
        assertTrue(energyInsight!!.title.contains("Morning"))
        assertEquals("100% High", energyInsight.highlightBadge)
    }

    @Test
    fun detectsFitnessDayBoostCorrelationWithTaskCompletion() {
        val fitnessDay = baseDate
        val nonFitnessDay = baseDate.minusDays(1)

        val logs = listOf(
            ActivityLogEntity(id = 1, rawInput = "Run", detectedAction = "Run", category = ActivityCategory.FITNESS, durationMinutes = 30, activityDate = fitnessDay, timeOfDay = TimeOfDay.MORNING),
            ActivityLogEntity(id = 2, rawInput = "Study", detectedAction = "Study", category = ActivityCategory.STUDY, durationMinutes = 60, activityDate = fitnessDay, timeOfDay = TimeOfDay.AFTERNOON),
            ActivityLogEntity(id = 3, rawInput = "Work", detectedAction = "Work", category = ActivityCategory.WORK, durationMinutes = 45, activityDate = nonFitnessDay, timeOfDay = TimeOfDay.AFTERNOON)
        )
        val tasks = listOf(
            // 100% completed on fitnessDay
            TaskEntity(id = 1, title = "Task A", isCompleted = true, taskDate = fitnessDay),
            TaskEntity(id = 2, title = "Task B", isCompleted = true, taskDate = fitnessDay),
            // 50% completed on nonFitnessDay
            TaskEntity(id = 3, title = "Task C", isCompleted = true, taskDate = nonFitnessDay),
            TaskEntity(id = 4, title = "Task D", isCompleted = false, taskDate = nonFitnessDay)
        )

        val insights = PersonalInsightsEngine.generateInsights(
            tasks = tasks,
            habits = emptyList(),
            logs = logs
        )

        val boost = insights.firstOrNull { it.kind == InsightKind.FITNESS_BOOST }
        assertTrue("Expected FITNESS_BOOST insight", boost != null)
        assertEquals("+50% tasks", boost!!.highlightBadge)

        val topCat = insights.firstOrNull { it.kind == InsightKind.TOP_CATEGORY }
        assertTrue("Expected TOP_CATEGORY insight", topCat != null)
        assertTrue(topCat!!.title.contains("Study"))
    }
}
