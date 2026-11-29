package com.nguyenbaolong.myapplication.feature.quickmove.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuickMoveEngineTest {

    @Test
    fun libraryContains24UniqueExercisesWithin30To120Seconds() {
        val exercises = QuickMoveEngine.allExercises

        assertEquals(24, exercises.size)
        assertEquals(24, exercises.map { it.id }.toSet().size)

        exercises.forEach { ex ->
            assertTrue("Expected duration 30..120 for ${ex.id}", ex.durationSeconds in 30..120)
            assertTrue("Expected positive XP for ${ex.id}", ex.xpReward > 0)
            assertTrue("Expected non-blank title for ${ex.id}", ex.title.isNotBlank())
            assertTrue("Expected at least 2 instructions for ${ex.id}", ex.instructions.size >= 2)
            assertFalse("Concrete exercise should not have category ALL", ex.category == QuickMoveCategory.ALL)
        }
    }

    @Test
    fun everyCategoryHasNonEmptyPoolAndFiltersAccurately() {
        assertEquals(24, QuickMoveEngine.exercisesFor(QuickMoveCategory.ALL).size)

        val concreteCategories = listOf(
            QuickMoveCategory.AT_DESK,
            QuickMoveCategory.ENERGIZE,
            QuickMoveCategory.STRENGTH,
            QuickMoveCategory.STRETCH
        )
        concreteCategories.forEach { cat ->
            val filtered = QuickMoveEngine.exercisesFor(cat)
            assertTrue("Pool should not be empty for $cat", filtered.isNotEmpty())
            assertTrue("All filtered items must belong to $cat", filtered.all { it.category == cat })
        }
    }

    @Test
    fun pickRandomExerciseAvoidsRepeatingLastThreeExcludedIds() {
        val strengthPool = QuickMoveEngine.exercisesFor(QuickMoveCategory.STRENGTH)
        val recentThree = strengthPool.take(3).map { it.id }

        repeat(40) { seed ->
            val picked = QuickMoveEngine.pickRandomExercise(
                category = QuickMoveCategory.STRENGTH,
                excludeIds = recentThree,
                random = Random(seed)
            )
            assertEquals(QuickMoveCategory.STRENGTH, picked.category)
            assertFalse(
                "Picked ${picked.id} which was in recent 3 exclusions",
                picked.id in recentThree
            )
        }
    }

    @Test
    fun pickRandomExerciseOnlyExcludesLastThreeWhenMoreThanThreeProvided() {
        val deskPool = QuickMoveEngine.exercisesFor(QuickMoveCategory.AT_DESK)
        // Exclude 5 items; only the last 3 should be strictly excluded, leaving 3 eligible items
        val excludeFive = deskPool.take(5).map { it.id }
        val lastThree = excludeFive.takeLast(3).toSet()

        repeat(30) { seed ->
            val picked = QuickMoveEngine.pickRandomExercise(
                category = QuickMoveCategory.AT_DESK,
                excludeIds = excludeFive,
                random = Random(seed)
            )
            assertFalse(picked.id in lastThree)
        }
    }

    @Test
    fun formatTimerMmSsFormatsZeroAndMultiMinuteValuesCleanly() {
        assertEquals("00:00", QuickMoveEngine.formatTimerMmSs(-5))
        assertEquals("00:00", QuickMoveEngine.formatTimerMmSs(0))
        assertEquals("00:09", QuickMoveEngine.formatTimerMmSs(9))
        assertEquals("00:45", QuickMoveEngine.formatTimerMmSs(45))
        assertEquals("01:00", QuickMoveEngine.formatTimerMmSs(60))
        assertEquals("01:15", QuickMoveEngine.formatTimerMmSs(75))
        assertEquals("02:00", QuickMoveEngine.formatTimerMmSs(120))
    }
}
