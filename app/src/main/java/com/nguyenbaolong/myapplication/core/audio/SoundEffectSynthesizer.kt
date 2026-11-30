package com.nguyenbaolong.myapplication.core.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Pure-Kotlin 44.1kHz 16-bit mono acoustic WAV synthesizer.
 * Models warm natural timbres (marimba, kalimba, glass coin bell, celesta, woodblock,
 * singing bowl, and soft flute) using additive harmonics with faster upper-harmonic decay,
 * raised-cosine attack envelopes (zero clicks), and soft `tanh` peak limiting.
 */
object SoundEffectSynthesizer {

    const val SAMPLE_RATE: Int = 44_100
    const val CHANNELS: Int = 1
    const val BITS_PER_SAMPLE: Int = 16
    const val WAV_HEADER_BYTES: Int = 44
    const val MAX_NORMALIZED_PEAK: Double = 0.92

    private const val TWO_PI = 2.0 * PI

    // Equal-temperament musical note frequencies (A4 = 440 Hz)
    private const val NOTE_C3 = 130.81
    private const val NOTE_E3 = 164.81
    private const val NOTE_F4 = 349.23
    private const val NOTE_A4 = 440.00
    private const val NOTE_C5 = 523.25
    private const val NOTE_E5 = 659.25
    private const val NOTE_G5 = 783.99
    private const val NOTE_B5 = 987.77
    private const val NOTE_D6 = 1174.66
    private const val NOTE_E6 = 1318.51

    private data class Partial(
        val ratio: Double,
        val amplitude: Double,
        val decayRate: Double
    )

    private val MARIMBA_PARTIALS = listOf(
        Partial(ratio = 1.0, amplitude = 1.00, decayRate = 11.5),
        Partial(ratio = 2.0, amplitude = 0.10, decayRate = 24.0),
        Partial(ratio = 3.98, amplitude = 0.16, decayRate = 48.0) // Rosewood bar overtone
    )

    private val KALIMBA_PARTIALS = listOf(
        Partial(ratio = 1.0, amplitude = 1.00, decayRate = 9.0),
        Partial(ratio = 2.0, amplitude = 0.22, decayRate = 19.0),
        Partial(ratio = 3.0, amplitude = 0.08, decayRate = 34.0)
    )

    private val GLASS_COIN_PARTIALS = listOf(
        Partial(ratio = 1.0, amplitude = 1.00, decayRate = 12.5),
        Partial(ratio = 2.0, amplitude = 0.26, decayRate = 22.0),
        Partial(ratio = 2.76, amplitude = 0.11, decayRate = 38.0), // Bell shimmer
        Partial(ratio = 4.07, amplitude = 0.05, decayRate = 55.0)
    )

    private val CELESTA_PARTIALS = listOf(
        Partial(ratio = 1.0, amplitude = 1.00, decayRate = 6.8),
        Partial(ratio = 2.0, amplitude = 0.19, decayRate = 16.0),
        Partial(ratio = 3.01, amplitude = 0.06, decayRate = 30.0)
    )

    private val WOODBLOCK_PARTIALS = listOf(
        Partial(ratio = 1.0, amplitude = 1.00, decayRate = 46.0),
        Partial(ratio = 2.42, amplitude = 0.24, decayRate = 95.0)
    )

    private val LOW_WOOD_PARTIALS = listOf(
        Partial(ratio = 1.0, amplitude = 1.00, decayRate = 24.0),
        Partial(ratio = 2.0, amplitude = 0.18, decayRate = 45.0),
        Partial(ratio = 3.1, amplitude = 0.07, decayRate = 75.0)
    )

    private val FLUTE_PARTIALS = listOf(
        Partial(ratio = 1.0, amplitude = 1.00, decayRate = 14.0),
        Partial(ratio = 2.0, amplitude = 0.16, decayRate = 24.0),
        Partial(ratio = 3.0, amplitude = 0.04, decayRate = 36.0)
    )

    /**
     * Synthesizes a complete RIFF/WAVE 44.1kHz 16-bit mono byte array for [effect].
     */
    fun synthesizeWav(effect: SoundEffect): ByteArray {
        val samples = synthesizeSamples(effect)
        return encodeWav(samples)
    }

    /**
     * Generates normalized mono floating-point audio samples for [effect].
     */
    internal fun synthesizeSamples(effect: SoundEffect): DoubleArray {
        val raw = when (effect) {
            SoundEffect.SOFT_TAP -> synthesizeWoodenBubblePop(
                durationMs = 45,
                startHz = 560.0,
                endHz = 310.0,
                gain = 0.72
            )

            SoundEffect.TASK_COMPLETE -> buildBuffer(240).also { buf ->
                addAcousticNote(buf, startMs = 0, durationMs = 155, freqHz = NOTE_C5, gain = 0.62, attackMs = 3.5, partials = MARIMBA_PARTIALS)
                addAcousticNote(buf, startMs = 72, durationMs = 168, freqHz = NOTE_G5, gain = 0.76, attackMs = 3.5, partials = MARIMBA_PARTIALS)
            }

            SoundEffect.HABIT_COMPLETE -> buildBuffer(340).also { buf ->
                addAcousticNote(buf, startMs = 0, durationMs = 190, freqHz = NOTE_C5, gain = 0.56, attackMs = 4.0, partials = KALIMBA_PARTIALS)
                addAcousticNote(buf, startMs = 74, durationMs = 200, freqHz = NOTE_E5, gain = 0.62, attackMs = 4.0, partials = KALIMBA_PARTIALS)
                addAcousticNote(buf, startMs = 148, durationMs = 192, freqHz = NOTE_G5, gain = 0.74, attackMs = 4.0, partials = KALIMBA_PARTIALS)
            }

            SoundEffect.COIN_EARN -> buildBuffer(280).also { buf ->
                addAcousticNote(buf, startMs = 0, durationMs = 145, freqHz = NOTE_B5, gain = 0.56, attackMs = 2.0, partials = GLASS_COIN_PARTIALS)
                addAcousticNote(buf, startMs = 68, durationMs = 212, freqHz = NOTE_E6, gain = 0.72, attackMs = 2.0, partials = GLASS_COIN_PARTIALS)
            }

            SoundEffect.CELEBRATION -> buildBuffer(650).also { buf ->
                val notes = doubleArrayOf(NOTE_C5, NOTE_E5, NOTE_G5, NOTE_B5, NOTE_D6)
                val gains = doubleArrayOf(0.46, 0.50, 0.54, 0.58, 0.68)
                notes.forEachIndexed { idx, freq ->
                    val startMs = idx * 66
                    addAcousticNote(
                        buffer = buf,
                        startMs = startMs,
                        durationMs = 650 - startMs,
                        freqHz = freq,
                        gain = gains[idx],
                        attackMs = 5.0,
                        partials = CELESTA_PARTIALS
                    )
                }
            }

            SoundEffect.ROULETTE_TICK -> synthesizeWoodenBubblePop(
                durationMs = 22,
                startHz = 920.0,
                endHz = 430.0,
                gain = 0.70
            )

            SoundEffect.TIMER_COUNTDOWN -> buildBuffer(70).also { buf ->
                addAcousticNote(buf, startMs = 0, durationMs = 70, freqHz = NOTE_A4, gain = 0.75, attackMs = 2.0, partials = WOODBLOCK_PARTIALS)
            }

            SoundEffect.BREATHE_TRANSITION -> synthesizeSingingBowl(durationMs = 550)

            SoundEffect.EFFY_CHEER -> buildBuffer(190).also { buf ->
                addAcousticNote(buf, startMs = 0, durationMs = 90, freqHz = NOTE_G5, gain = 0.54, attackMs = 5.0, partials = FLUTE_PARTIALS)
                addAcousticNote(buf, startMs = 48, durationMs = 100, freqHz = NOTE_B5, gain = 0.60, attackMs = 5.0, partials = FLUTE_PARTIALS)
                addAcousticNote(buf, startMs = 96, durationMs = 94, freqHz = NOTE_D6, gain = 0.70, attackMs = 5.0, partials = FLUTE_PARTIALS)
            }

            SoundEffect.AI_READY -> buildBuffer(230).also { buf ->
                addAcousticNote(buf, startMs = 0, durationMs = 135, freqHz = NOTE_E5, gain = 0.54, attackMs = 3.5, partials = GLASS_COIN_PARTIALS)
                addAcousticNote(buf, startMs = 62, durationMs = 168, freqHz = NOTE_B5, gain = 0.68, attackMs = 3.5, partials = GLASS_COIN_PARTIALS)
            }

            SoundEffect.SOFT_ERROR -> buildBuffer(210).also { buf ->
                addAcousticNote(buf, startMs = 0, durationMs = 110, freqHz = NOTE_E3, gain = 0.72, attackMs = 4.0, partials = LOW_WOOD_PARTIALS)
                addAcousticNote(buf, startMs = 82, durationMs = 128, freqHz = NOTE_C3, gain = 0.78, attackMs = 4.0, partials = LOW_WOOD_PARTIALS)
            }
        }

        applyEndFadeAndSoftLimiter(raw)
        return raw
    }

    private fun buildBuffer(durationMs: Int): DoubleArray {
        val sampleCount = ((durationMs / 1000.0) * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        return DoubleArray(sampleCount)
    }

    private fun addAcousticNote(
        buffer: DoubleArray,
        startMs: Int,
        durationMs: Int,
        freqHz: Double,
        gain: Double,
        attackMs: Double,
        partials: List<Partial>
    ) {
        val startIndex = ((startMs / 1000.0) * SAMPLE_RATE).roundToInt().coerceAtLeast(0)
        val noteSamples = ((durationMs / 1000.0) * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val endIndex = minOf(buffer.size, startIndex + noteSamples)
        val attackSec = (attackMs / 1000.0).coerceAtLeast(0.001)
        val releaseSec = 0.012
        val noteDurationSec = noteSamples.toDouble() / SAMPLE_RATE

        for (i in startIndex until endIndex) {
            val t = (i - startIndex).toDouble() / SAMPLE_RATE

            // Smooth raised-cosine attack prevents any start transient click
            val attackEnv = if (t < attackSec) {
                0.5 * (1.0 - cos(PI * t / attackSec))
            } else {
                1.0
            }

            // Smooth cosine release at end of note window
            val remaining = noteDurationSec - t
            val releaseEnv = if (remaining < releaseSec) {
                0.5 * (1.0 - cos(PI * (remaining / releaseSec).coerceIn(0.0, 1.0)))
            } else {
                1.0
            }

            var value = 0.0
            for (p in partials) {
                val partialFreq = freqHz * p.ratio
                if (partialFreq < SAMPLE_RATE * 0.45) {
                    val decay = exp(-p.decayRate * t)
                    value += p.amplitude * decay * sin(TWO_PI * partialFreq * t)
                }
            }

            buffer[i] += value * gain * attackEnv * releaseEnv
        }
    }

    private fun synthesizeWoodenBubblePop(
        durationMs: Int,
        startHz: Double,
        endHz: Double,
        gain: Double
    ): DoubleArray {
        val buf = buildBuffer(durationMs)
        val totalSec = buf.size.toDouble() / SAMPLE_RATE
        var phase = 0.0
        var overtonePhase = 0.0

        for (i in buf.indices) {
            val progress = i.toDouble() / buf.size
            // Fast exponential pitch drop feels like a warm wooden water droplet / pop
            val instantFreq = endHz + (startHz - endHz) * exp(-5.5 * progress)
            phase += TWO_PI * instantFreq / SAMPLE_RATE
            overtonePhase += TWO_PI * (instantFreq * 2.15) / SAMPLE_RATE

            val attackEnv = if (progress < 0.14) {
                0.5 * (1.0 - cos(PI * progress / 0.14))
            } else {
                1.0
            }
            val decayEnv = exp(-6.2 * progress) * (1.0 - progress * progress)
            val sample = (sin(phase) + 0.14 * exp(-14.0 * progress) * sin(overtonePhase))
            buf[i] = sample * gain * attackEnv * decayEnv
        }
        // Subtle safety normalization for short pulses
        if (totalSec > 0.0) {
            buf[0] = 0.0
        }
        return buf
    }

    private fun synthesizeSingingBowl(durationMs: Int): DoubleArray {
        val buf = buildBuffer(durationMs)
        val totalSec = buf.size.toDouble() / SAMPLE_RATE
        val attackSec = 0.090 // Slow 90ms cosine swell
        val releaseSec = 0.080

        for (i in buf.indices) {
            val t = i.toDouble() / SAMPLE_RATE
            val attackEnv = if (t < attackSec) {
                0.5 * (1.0 - cos(PI * t / attackSec))
            } else {
                1.0
            }
            val remaining = totalSec - t
            val releaseEnv = if (remaining < releaseSec) {
                0.5 * (1.0 - cos(PI * (remaining / releaseSec).coerceIn(0.0, 1.0)))
            } else {
                1.0
            }
            val slowDecay = exp(-2.9 * (t - attackSec).coerceAtLeast(0.0))

            // Warm F4 + C5 fifth with subtle 1.6Hz singing-bowl beating shimmer
            val fundamentalF4 = 0.50 * sin(TWO_PI * NOTE_F4 * t) + 0.20 * sin(TWO_PI * (NOTE_F4 + 1.6) * t)
            val fifthC5 = 0.34 * sin(TWO_PI * NOTE_C5 * t)
            val softOvertone = 0.10 * exp(-7.5 * t) * sin(TWO_PI * (NOTE_F4 * 2.0) * t)

            buf[i] = (fundamentalF4 + fifthC5 + softOvertone) * 0.65 * attackEnv * slowDecay * releaseEnv
        }
        return buf
    }

    /**
     * Guarantees zero start/end click and applies warm `tanh` soft-clipping peak limiter
     * capped at [MAX_NORMALIZED_PEAK] (0.92).
     */
    private fun applyEndFadeAndSoftLimiter(samples: DoubleArray) {
        if (samples.isEmpty()) return
        val fadeSamples = minOf(samples.size, ((2.5 / 1000.0) * SAMPLE_RATE).roundToInt().coerceAtLeast(1))
        for (k in 0 until fadeSamples) {
            val idx = samples.size - 1 - k
            val factor = 0.5 * (1.0 - cos(PI * k.toDouble() / fadeSamples))
            samples[idx] *= factor
        }
        samples[0] = 0.0
        samples[samples.lastIndex] = 0.0

        for (i in samples.indices) {
            val softLimited = tanh(samples[i] * 1.15) * 0.90
            samples[i] = softLimited.coerceIn(-MAX_NORMALIZED_PEAK, MAX_NORMALIZED_PEAK)
        }
    }

    /**
     * Encodes normalized [-1.0, 1.0] samples into a canonical 44-byte RIFF/WAVE
     * 44.1kHz 16-bit signed little-endian PCM byte array.
     */
    internal fun encodeWav(samples: DoubleArray): ByteArray {
        val dataBytes = samples.size * 2
        val totalBytes = WAV_HEADER_BYTES + dataBytes
        val out = ByteArray(totalBytes)
        val byteRate = SAMPLE_RATE * CHANNELS * (BITS_PER_SAMPLE / 8)
        val blockAlign = CHANNELS * (BITS_PER_SAMPLE / 8)

        // RIFF chunk descriptor
        writeAscii(out, 0, "RIFF")
        writeIntLE(out, 4, 36 + dataBytes)
        writeAscii(out, 8, "WAVE")

        // fmt sub-chunk
        writeAscii(out, 12, "fmt ")
        writeIntLE(out, 16, 16) // PCM subchunk size
        writeShortLE(out, 20, 1) // AudioFormat = 1 (PCM)
        writeShortLE(out, 22, CHANNELS)
        writeIntLE(out, 24, SAMPLE_RATE)
        writeIntLE(out, 28, byteRate)
        writeShortLE(out, 32, blockAlign)
        writeShortLE(out, 34, BITS_PER_SAMPLE)

        // data sub-chunk
        writeAscii(out, 36, "data")
        writeIntLE(out, 40, dataBytes)

        var offset = WAV_HEADER_BYTES
        for (sample in samples) {
            val pcm = (sample * 32767.0).roundToInt().coerceIn(-32767, 32767)
            out[offset++] = (pcm and 0xFF).toByte()
            out[offset++] = ((pcm ushr 8) and 0xFF).toByte()
        }
        return out
    }

    private fun writeAscii(dest: ByteArray, offset: Int, text: String) {
        for (i in text.indices) {
            dest[offset + i] = text[i].code.toByte()
        }
    }

    private fun writeShortLE(dest: ByteArray, offset: Int, value: Int) {
        dest[offset] = (value and 0xFF).toByte()
        dest[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    private fun writeIntLE(dest: ByteArray, offset: Int, value: Int) {
        dest[offset] = (value and 0xFF).toByte()
        dest[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        dest[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        dest[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
}
