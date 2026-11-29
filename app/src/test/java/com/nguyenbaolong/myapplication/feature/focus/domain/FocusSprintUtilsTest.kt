package com.nguyenbaolong.myapplication.feature.focus.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusSprintUtilsTest {

    @Test
    fun formatCountdownHandlesZeroNegativeAndPresetDurations() {
        assertEquals("00:00", FocusSprintUtils.formatCountdown(-10))
        assertEquals("00:00", FocusSprintUtils.formatCountdown(0))
        assertEquals("00:05", FocusSprintUtils.formatCountdown(5))
        assertEquals("00:59", FocusSprintUtils.formatCountdown(59))
        assertEquals("10:00", FocusSprintUtils.formatCountdown(10 * 60))
        assertEquals("25:00", FocusSprintUtils.formatCountdown(25 * 60))
        assertEquals("45:00", FocusSprintUtils.formatCountdown(45 * 60))
    }

    @Test
    fun elapsedSecondsToMinutesRoundsToNearestMinuteWithMinimumOneForPositiveEffort() {
        assertEquals(0, FocusSprintUtils.elapsedSecondsToMinutes(-5))
        assertEquals(0, FocusSprintUtils.elapsedSecondsToMinutes(0))
        // Any positive effort rounds up to at least 1 minute
        assertEquals(1, FocusSprintUtils.elapsedSecondsToMinutes(1))
        assertEquals(1, FocusSprintUtils.elapsedSecondsToMinutes(29))
        assertEquals(1, FocusSprintUtils.elapsedSecondsToMinutes(60))
        assertEquals(1, FocusSprintUtils.elapsedSecondsToMinutes(89))
        // Rounding boundary at 90s -> 2 minutes
        assertEquals(2, FocusSprintUtils.elapsedSecondsToMinutes(90))
        assertEquals(15, FocusSprintUtils.elapsedSecondsToMinutes(15 * 60))
        assertEquals(25, FocusSprintUtils.elapsedSecondsToMinutes(25 * 60))
    }

    @Test
    fun boxBreathingCyclesThroughAllFourPhasesAndMapsOrbScaleAccurately() {
        assertEquals(BreathingPhase.HOLD_IN, FocusSprintUtils.nextBreathingPhase(BreathingPhase.INHALE))
        assertEquals(BreathingPhase.EXHALE, FocusSprintUtils.nextBreathingPhase(BreathingPhase.HOLD_IN))
        assertEquals(BreathingPhase.HOLD_OUT, FocusSprintUtils.nextBreathingPhase(BreathingPhase.EXHALE))
        assertEquals(BreathingPhase.INHALE, FocusSprintUtils.nextBreathingPhase(BreathingPhase.HOLD_OUT))

        assertEquals(0.58f, FocusSprintUtils.breathingOrbScale(BreathingPhase.INHALE, 0f), 0.001f)
        assertEquals(1.00f, FocusSprintUtils.breathingOrbScale(BreathingPhase.INHALE, 1f), 0.001f)
        assertEquals(1.00f, FocusSprintUtils.breathingOrbScale(BreathingPhase.HOLD_IN, 0.5f), 0.001f)
        assertEquals(1.00f, FocusSprintUtils.breathingOrbScale(BreathingPhase.EXHALE, 0f), 0.001f)
        assertEquals(0.58f, FocusSprintUtils.breathingOrbScale(BreathingPhase.EXHALE, 1f), 0.001f)
        assertEquals(0.58f, FocusSprintUtils.breathingOrbScale(BreathingPhase.HOLD_OUT, 0.5f), 0.001f)
    }
}
