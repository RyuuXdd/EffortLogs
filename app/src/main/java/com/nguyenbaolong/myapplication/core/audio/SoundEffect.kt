package com.nguyenbaolong.myapplication.core.audio

/**
 * Curated palette of 11 tactile, warm acoustic sound effects for Effort Logs.
 * Each entry defines its optional `res/raw` override name, balanced mix gain,
 * and minimum debounce interval to prevent distortion on rapid triggers.
 */
enum class SoundEffect(
    val rawResName: String,
    val baseGain: Float,
    val debounceMs: Long
) {
    /** Subtle warm wooden bubble pop (45ms) for tabs, chips, and switches. */
    SOFT_TAP("sfx_soft_tap", baseGain = 0.38f, debounceMs = 35L),

    /** Crisp ascending 2-note rosewood marimba chime (C5 -> G5, 240ms). */
    TASK_COMPLETE("sfx_task_complete", baseGain = 0.72f, debounceMs = 60L),

    /** Warm 3-note kalimba arpeggio (C5 -> E5 -> G5, 340ms). */
    HABIT_COMPLETE("sfx_habit_complete", baseGain = 0.78f, debounceMs = 80L),

    /** Sparkling glass/gold coin double-ting (B5 -> E6, bell overtones, 280ms). */
    COIN_EARN("sfx_coin_earn", baseGain = 0.74f, debounceMs = 60L),

    /** Uplifting major-9th celesta/harp flourish (C5 -> E5 -> G5 -> B5 -> D6, 650ms). */
    CELEBRATION("sfx_celebration", baseGain = 0.85f, debounceMs = 200L),

    /** Crisp soft wooden wheel tick (22ms) for Quick Move card shuffles. */
    ROULETTE_TICK("sfx_roulette_tick", baseGain = 0.46f, debounceMs = 60L),

    /** Gentle muted woodblock pulse (A4, 70ms) for 3-2-1 countdowns. */
    TIMER_COUNTDOWN("sfx_timer_countdown", baseGain = 0.58f, debounceMs = 80L),

    /** Ultra-soft warm singing-bowl harmonic swell (F4 + C5, 550ms) for Box Breathing. */
    BREATHE_TRANSITION("sfx_breathe_transition", baseGain = 0.55f, debounceMs = 200L),

    /** Cute playful rising flute chirp (G5 -> B5 -> D6, 190ms) when tapping Effy. */
    EFFY_CHEER("sfx_effy_cheer", baseGain = 0.68f, debounceMs = 120L),

    /** Warm 2-note crystal sparkle (E5 -> B5, 230ms) when AI finishes responding. */
    AI_READY("sfx_ai_ready", baseGain = 0.65f, debounceMs = 120L),

    /** Gentle muted low-wood double thud (E3 -> C3, 210ms) for errors / insufficient coins. */
    SOFT_ERROR("sfx_soft_error", baseGain = 0.62f, debounceMs = 120L)
}

/**
 * Lightweight playback interface provided via `LocalSoundEffects` so Composables
 * remain easy to preview and test without Android audio dependencies.
 */
interface SoundEffectsPlayer {
    fun play(effect: SoundEffect, volumeScale: Float = 1f)
}

object NoOpSoundEffectsPlayer : SoundEffectsPlayer {
    override fun play(effect: SoundEffect, volumeScale: Float) = Unit
}
