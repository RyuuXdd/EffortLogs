package com.nguyenbaolong.myapplication.feature.focus.domain

import java.util.Locale

enum class FocusMode(val label: String) {
    SPRINT("Focus Sprint"),
    BREATHING("Box Breathing")
}

enum class BreathingPhase(
    val label: String,
    val instruction: String,
    val durationSeconds: Int
) {
    INHALE("Inhale", "Breathe in slowly through your nose", 4),
    HOLD_IN("Hold", "Keep lungs comfortably full", 4),
    EXHALE("Exhale", "Release slowly and relax your shoulders", 4),
    HOLD_OUT("Hold", "Pause calmly before the next breath", 4)
}

/**
 * Pure Kotlin utilities for Focus Sprint countdown formatting, elapsed-seconds
 * rounding, and 4-4-4-4 Box Breathing orb pacing.
 */
object FocusSprintUtils {

    val presetDurationsMinutes: List<Int> = listOf(10, 15, 25, 45)
    val quickFocusSuggestions: List<String> = listOf("Deep Study", "Coding Session", "Reading", "Writing")

    const val BREATHING_TOTAL_CYCLES: Int = 4
    const val SPRINT_XP_REWARD: Int = 20
    const val BREATHING_XP_REWARD: Int = 10
    const val MIN_REWARD_ELAPSED_SECONDS: Int = 10

    /** Formats a non-negative duration in seconds into `MM:SS` (e.g. `900 -> "15:00"`). */
    fun formatCountdown(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    /**
     * Converts elapsed focus seconds into integer minutes for Effort Journal logging:
     * - `<= 0` seconds returns `0`.
     * - Any positive effort rounds to the nearest minute with a minimum of `1` minute.
     */
    fun elapsedSecondsToMinutes(elapsedSeconds: Int): Int {
        if (elapsedSeconds <= 0) return 0
        return ((elapsedSeconds + 30) / 60).coerceAtLeast(1)
    }

    /** Returns the next phase in the 4-4-4-4 Box Breathing cycle. */
    fun nextBreathingPhase(current: BreathingPhase): BreathingPhase = when (current) {
        BreathingPhase.INHALE -> BreathingPhase.HOLD_IN
        BreathingPhase.HOLD_IN -> BreathingPhase.EXHALE
        BreathingPhase.EXHALE -> BreathingPhase.HOLD_OUT
        BreathingPhase.HOLD_OUT -> BreathingPhase.INHALE
    }

    /**
     * Maps the current [phase] and normalized [phaseProgress] (`0f..1f`) to the
     * breathing orb scale (`0.58f..1.0f`).
     */
    fun breathingOrbScale(phase: BreathingPhase, phaseProgress: Float): Float {
        val p = phaseProgress.coerceIn(0f, 1f)
        val minScale = 0.58f
        val maxScale = 1.0f
        return when (phase) {
            BreathingPhase.INHALE -> minScale + (maxScale - minScale) * p
            BreathingPhase.HOLD_IN -> maxScale
            BreathingPhase.EXHALE -> maxScale - (maxScale - minScale) * p
            BreathingPhase.HOLD_OUT -> minScale
        }
    }

    fun localizedPhaseLabel(phase: BreathingPhase, isVietnamese: Boolean): String {
        if (!isVietnamese) return phase.label
        return when (phase) {
            BreathingPhase.INHALE -> "Hít vào"
            BreathingPhase.HOLD_IN -> "Giữ nhịp"
            BreathingPhase.EXHALE -> "Thở ra"
            BreathingPhase.HOLD_OUT -> "Giữ nhịp"
        }
    }

    fun localizedPhaseInstruction(phase: BreathingPhase, isVietnamese: Boolean): String {
        if (!isVietnamese) return phase.instruction
        return when (phase) {
            BreathingPhase.INHALE -> "Hít chậm bằng mũi trong 4 giây"
            BreathingPhase.HOLD_IN -> "Giữ hơi nhẹ nhàng, thả lỏng vai"
            BreathingPhase.EXHALE -> "Thở ra từ từ, trút bỏ căng thẳng"
            BreathingPhase.HOLD_OUT -> "Nghỉ nhịp êm ái trước hơi tiếp theo"
        }
    }

    fun suggestionsFor(isVietnamese: Boolean): List<String> =
        if (isVietnamese) listOf("Học sâu", "Lập trình", "Đọc sách", "Viết lách")
        else quickFocusSuggestions
}
