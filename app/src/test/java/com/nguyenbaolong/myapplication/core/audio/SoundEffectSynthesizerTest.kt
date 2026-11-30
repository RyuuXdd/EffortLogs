package com.nguyenbaolong.myapplication.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class SoundEffectSynthesizerTest {

    @Test
    fun allSoundEffectsSynthesizeValid44100Hz16BitMonoWavHeaders() {
        assertEquals(11, SoundEffect.entries.size)

        SoundEffect.entries.forEach { effect ->
            val wav = SoundEffectSynthesizer.synthesizeWav(effect)
            assertTrue("${effect.name} WAV too small", wav.size > SoundEffectSynthesizer.WAV_HEADER_BYTES)

            // Verify canonical RIFF/WAVE header fields
            assertEquals("RIFF", readAscii(wav, 0, 4))
            assertEquals("WAVE", readAscii(wav, 8, 4))
            assertEquals("fmt ", readAscii(wav, 12, 4))
            assertEquals("data", readAscii(wav, 36, 4))

            val riffSize = readIntLE(wav, 4)
            val fmtSize = readIntLE(wav, 16)
            val audioFormat = readShortLE(wav, 20)
            val channels = readShortLE(wav, 22)
            val sampleRate = readIntLE(wav, 24)
            val byteRate = readIntLE(wav, 28)
            val blockAlign = readShortLE(wav, 32)
            val bitsPerSample = readShortLE(wav, 34)
            val dataSize = readIntLE(wav, 40)

            assertEquals(wav.size - 8, riffSize)
            assertEquals(16, fmtSize)
            assertEquals(1, audioFormat) // PCM
            assertEquals(1, channels) // Mono
            assertEquals(44_100, sampleRate)
            assertEquals(88_200, byteRate)
            assertEquals(2, blockAlign)
            assertEquals(16, bitsPerSample)
            assertEquals(wav.size - SoundEffectSynthesizer.WAV_HEADER_BYTES, dataSize)
            assertEquals(0, dataSize % 2)
        }
    }

    @Test
    fun allSoundEffectsAreNonSilentClickFreeAndClipSafe() {
        SoundEffect.entries.forEach { effect ->
            val samples = SoundEffectSynthesizer.synthesizeSamples(effect)
            assertTrue("${effect.name} should have samples", samples.size >= 800)

            // Zero-crossing start and end guarantee click-free playback
            assertEquals("${effect.name} start sample must be zero", 0.0, samples.first(), 1e-9)
            assertEquals("${effect.name} end sample must be zero", 0.0, samples.last(), 1e-9)

            var maxAbs = 0.0
            var sumSq = 0.0
            for (s in samples) {
                assertTrue("${effect.name} sample NaN/Infinite", s.isFinite())
                val a = abs(s)
                if (a > maxAbs) maxAbs = a
                sumSq += s * s
            }
            val rms = sqrt(sumSq / samples.size)

            assertTrue("${effect.name} peak should be audible ($maxAbs)", maxAbs > 0.15)
            assertTrue(
                "${effect.name} peak exceeded soft limiter headroom ($maxAbs)",
                maxAbs <= SoundEffectSynthesizer.MAX_NORMALIZED_PEAK + 1e-6
            )
            assertTrue("${effect.name} RMS should be non-silent ($rms)", rms > 0.02)

            // Verify encoded PCM bytes decode cleanly inside [-32767, 32767]
            val wav = SoundEffectSynthesizer.encodeWav(samples)
            var pcmPeak = 0
            var idx = SoundEffectSynthesizer.WAV_HEADER_BYTES
            while (idx + 1 < wav.size) {
                val lo = wav[idx].toInt() and 0xFF
                val hi = wav[idx + 1].toInt()
                val pcm = (hi shl 8) or lo
                assertTrue("${effect.name} PCM out of range: $pcm", pcm in -32767..32767)
                if (abs(pcm) > pcmPeak) pcmPeak = abs(pcm)
                idx += 2
            }
            assertTrue("${effect.name} PCM peak should be audible ($pcmPeak)", pcmPeak > 4000)
        }
    }

    private fun readAscii(bytes: ByteArray, offset: Int, len: Int): String =
        String(bytes, offset, len, Charsets.US_ASCII)

    private fun readShortLE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)

    private fun readIntLE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
}
