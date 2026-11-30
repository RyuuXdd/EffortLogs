package com.nguyenbaolong.myapplication.core.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Hardware-accelerated low-latency (<5ms) SoundPool manager for Effort Logs.
 *
 * - Synthesizes and caches studio 44.1kHz WAVs once in `cacheDir/sfx_v1/` on [Dispatchers.Default].
 * - Automatically prefers optional drop-in `res/raw/sfx_<name>` assets when present.
 * - Respects user toggle/volume in [SettingsManager] and Android Silent / Vibrate ringer modes.
 * - Applies per-effect debounce and guards all Audio/SoundPool calls so missing hardware never crashes.
 */
class SoundEffectManager(
    context: Context,
    private val settingsManager: SettingsManager
) : SoundEffectsPlayer {

    private val appContext: Context = context.applicationContext
    private val audioManager: AudioManager? = runCatching {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val poolLock = Any()

    @Volatile
    private var soundPool: SoundPool? = null

    @Volatile
    private var prewarmJob: Job? = null

    private val soundIds = ConcurrentHashMap<SoundEffect, Int>()
    private val loadedSampleIds = ConcurrentHashMap<Int, Boolean>()
    private val lastPlayedAtMs = ConcurrentHashMap<SoundEffect, Long>()

    companion object {
        private const val CACHE_DIR_NAME = "sfx_v1"
        private const val MAX_STREAMS = 6
    }

    /**
     * Initializes [SoundPool] and preloads all sound effects on a background thread.
     * Safe to call multiple times (e.g., from `Activity.onStart`).
     */
    fun prewarm() {
        val existing = synchronized(poolLock) { soundPool }
        if (existing != null) {
            runCatching { existing.autoResume() }
            return
        }

        val currentJob = prewarmJob
        if (currentJob != null && currentJob.isActive) return

        prewarmJob = scope.launch {
            runCatching {
                val pool = createSoundPool()
                synchronized(poolLock) {
                    if (soundPool != null) {
                        runCatching { pool.release() }
                        return@launch
                    }
                    soundPool = pool
                }

                val cacheDir = File(appContext.cacheDir, CACHE_DIR_NAME).apply {
                    if (!exists()) mkdirs()
                }

                SoundEffect.entries.forEach { effect ->
                    val sampleId = loadEffectSample(pool, cacheDir, effect)
                    if (sampleId != 0) {
                        soundIds[effect] = sampleId
                    }
                }
            }
        }
    }

    override fun play(effect: SoundEffect, volumeScale: Float) {
        val settings = settingsManager.settings.value
        if (!settings.soundEffectsEnabled) return
        if (!isRingerAudible()) return

        val nowMs = SystemClock.elapsedRealtime()
        val prevMs = lastPlayedAtMs[effect] ?: 0L
        if (nowMs - prevMs < effect.debounceMs) return

        val pool = soundPool
        if (pool == null) {
            prewarm()
            return
        }

        val sampleId = soundIds[effect] ?: return
        if (loadedSampleIds[sampleId] != true) return

        val finalGain = (settings.soundEffectsVolume * effect.baseGain * volumeScale)
            .coerceIn(0f, 1f)
        if (finalGain <= 0.001f) return

        lastPlayedAtMs[effect] = nowMs
        runCatching {
            pool.play(sampleId, finalGain, finalGain, 1, 0, 1.0f)
        }
    }

    /** Pauses active streams when the app enters the background. */
    fun pauseAll() {
        runCatching { soundPool?.autoPause() }
    }

    /** Releases native [SoundPool] resources cleanly; subsequent [prewarm] re-initializes from disk cache. */
    fun release() {
        prewarmJob?.cancel()
        prewarmJob = null
        val poolToRelease = synchronized(poolLock) {
            val current = soundPool
            soundPool = null
            current
        }
        soundIds.clear()
        loadedSampleIds.clear()
        lastPlayedAtMs.clear()
        runCatching { poolToRelease?.release() }
    }

    private fun isRingerAudible(): Boolean {
        val am = audioManager ?: return true
        return runCatching {
            am.ringerMode == AudioManager.RINGER_MODE_NORMAL
        }.getOrDefault(true)
    }

    private fun createSoundPool(): SoundPool {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        return SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(attrs)
            .build()
            .apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        loadedSampleIds[sampleId] = true
                    }
                }
            }
    }

    @SuppressLint("DiscouragedApi")
    private fun loadEffectSample(
        pool: SoundPool,
        cacheDir: File,
        effect: SoundEffect
    ): Int {
        // 1. Prefer optional drop-in raw resource `res/raw/sfx_<name>` when provided
        val rawResId = runCatching {
            appContext.resources.getIdentifier(effect.rawResName, "raw", appContext.packageName)
        }.getOrDefault(0)

        if (rawResId != 0) {
            val id = runCatching { pool.load(appContext, rawResId, 1) }.getOrDefault(0)
            if (id != 0) return id
        }

        // 2. Otherwise synthesize studio WAV once and load from disk cache
        val wavFile = File(cacheDir, "${effect.rawResName}.wav")
        if (!wavFile.exists() || wavFile.length() <= SoundEffectSynthesizer.WAV_HEADER_BYTES) {
            val wavBytes = SoundEffectSynthesizer.synthesizeWav(effect)
            runCatching {
                val tmpFile = File(cacheDir, "${effect.rawResName}.wav.tmp")
                tmpFile.writeBytes(wavBytes)
                if (!tmpFile.renameTo(wavFile)) {
                    wavFile.writeBytes(wavBytes)
                    tmpFile.delete()
                }
            }
        }

        return if (wavFile.exists() && wavFile.length() > SoundEffectSynthesizer.WAV_HEADER_BYTES) {
            runCatching { pool.load(wavFile.absolutePath, 1) }.getOrDefault(0)
        } else {
            0
        }
    }
}
