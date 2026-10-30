package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.AquaFlowApp
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

data class MelodyNote(
    val freq: Double,
    val durationMs: Int
)

data class GeneratedAiTone(
    val title: String,
    val description: String,
    val notes: List<MelodyNote>,
    val notesJson: String
)

object AlarmToneManager {
    private const val TAG = "AlarmToneManager"
    private const val SAMPLE_RATE = 44100

    val AVAILABLE_TONES = listOf(
        "Zen Singing Bowl",
        "Crystalline Chime",
        "Water Droplet Ripple",
        "Morning Birdsong",
        "Ocean Wave Surge",
        "Marimba Pulse",
        "Celtic Water Harp",
        "Gemini AI Melodic Wave",
        "Serene Piano Prelude",
        "Bamboo Forest Flute",
        "Vibrant Kalimba Dream",
        "Tibetan Temple Bells",
        "Rainforest Dawn Chorus",
        "Starlight Music Box",
        "Upbeat Ukulele Strum",
        "Glacier Stream Ambient"
    )

    val VIBRATION_PATTERN = longArrayOf(0, 500, 250, 500, 250, 700)

    @Volatile
    private var isExplicitlyStopped: Boolean = false
    @Volatile
    private var isAlarmLooping: Boolean = false

    private var currentPlayJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null
    private var activeRingtone: android.media.Ringtone? = null
    private var activeVibrator: Vibrator? = null

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun stopTone(context: Context? = null) {
        isExplicitlyStopped = true
        isAlarmLooping = false

        try {
            val jobToCancel = currentPlayJob
            currentPlayJob = null
            jobToCancel?.cancel()

            activeAudioTrack?.let { track ->
                try {
                    track.pause()
                    track.flush()
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                } catch (_: Exception) {}
            }
            activeAudioTrack = null

            activeRingtone?.let { ring ->
                try {
                    if (ring.isPlaying) {
                        ring.stop()
                    }
                } catch (_: Exception) {}
            }
            activeRingtone = null

            try {
                activeVibrator?.cancel()
            } catch (_: Exception) {}
            activeVibrator = null

            val ctx = context ?: try { AquaFlowApp.instance } catch (_: Exception) { null }
            if (ctx != null) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                        vm?.defaultVibrator?.cancel()
                    } else {
                        @Suppress("DEPRECATION")
                        val vib = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                        @Suppress("DEPRECATION")
                        vib?.cancel()
                    }
                } catch (_: Exception) {}
            }
            Log.d(TAG, "stopTone: AudioTrack, Ringtone, and Vibrator stopped cleanly.")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping tone", e)
        }
    }

    fun startRepeatingVibration(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val vibrator = vibratorManager?.defaultVibrator
                activeVibrator = vibrator
                val attributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(VIBRATION_PATTERN, 0),
                    attributes
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                activeVibrator = vibrator
                val audioAttributes = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(
                        VibrationEffect.createWaveform(VIBRATION_PATTERN, 0),
                        audioAttributes
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(VIBRATION_PATTERN, 0, audioAttributes)
                }
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                activeVibrator = vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(VIBRATION_PATTERN, 0)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting repeating vibration", e)
        }
    }

    fun playFallbackSystemAlarm(context: Context, isPreview: Boolean = false) {
        if (isExplicitlyStopped) return
        try {
            activeRingtone?.let { try { if (it.isPlaying) it.stop() } catch (_: Exception) {} }
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, soundUri)
            val usage = if (isPreview) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM
            ringtone?.audioAttributes = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            activeRingtone = ringtone
            ringtone?.play()
        } catch (e: Exception) {
            Log.e(TAG, "Fallback ringtone error", e)
        }
    }

    /**
     * Starts continuous alarm ringing:
     * - Vibrate Mode: Mutes sound, continuously vibrates in repeating pattern.
     * - Silent Mode: Mutes sound, continuously vibrates in repeating pattern (per explicit user instruction).
     * - Ring Mode: Plays selected synthesized tone looping continuously AND vibrates.
     */
    fun startContinuousAlarm(
        context: Context,
        toneName: String,
        customNotesJson: String? = null,
        vibrateOnly: Boolean = false
    ): Job {
        stopTone(context)
        isExplicitlyStopped = false
        isAlarmLooping = true

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
        val ringerMode = audioManager?.ringerMode ?: android.media.AudioManager.RINGER_MODE_NORMAL

        // Tactile repeating vibration active across Normal, Vibrate, and Silent modes
        startRepeatingVibration(context)

        // Melody sound is strictly played in Normal mode when vibrateOnly is not toggled
        val shouldPlaySound = (ringerMode == android.media.AudioManager.RINGER_MODE_NORMAL) && !vibrateOnly

        val job = CoroutineScope(Dispatchers.Default).launch {
            try {
                if (!shouldPlaySound) {
                    Log.d(TAG, "startContinuousAlarm: ringerMode=$ringerMode, vibrateOnly=$vibrateOnly; muting audio melody.")
                    while (isAlarmLooping && !isExplicitlyStopped && isActive) {
                        delay(1000L)
                    }
                    return@launch
                }

                val audioData: ShortArray = if (!customNotesJson.isNullOrBlank()) {
                    val notes = parseNotesJson(customNotesJson)
                    if (notes.isNotEmpty()) synthesizeMelodyNotes(notes) else synthesizeToneByName(toneName)
                } else {
                    synthesizeToneByName(toneName)
                }

                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferSize = maxOf(minBuf * 2, 8192)

                try {
                    val maxVol = audioManager?.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM) ?: 7
                    val curVol = audioManager?.getStreamVolume(android.media.AudioManager.STREAM_ALARM) ?: 0
                    if (curVol == 0) {
                        audioManager?.setStreamVolume(android.media.AudioManager.STREAM_ALARM, (maxVol * 0.7f).toInt().coerceAtLeast(1), 0)
                    }
                } catch (_: Exception) {}

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    activeAudioTrack = track
                    track.play()
                    try { track.setVolume(1.0f) } catch (_: Exception) {}

                    val pauseSamples = (SAMPLE_RATE * 0.8).toInt()
                    val silenceBuffer = ShortArray(pauseSamples)
                    val chunkSize = 2048

                    while (isAlarmLooping && !isExplicitlyStopped && isActive) {
                        var offset = 0
                        while (offset < audioData.size && isAlarmLooping && !isExplicitlyStopped && isActive) {
                            val toWrite = minOf(chunkSize, audioData.size - offset)
                            val written = track.write(audioData, offset, toWrite)
                            if (written <= 0) break
                            offset += written
                        }

                        var sOffset = 0
                        while (sOffset < silenceBuffer.size && isAlarmLooping && !isExplicitlyStopped && isActive) {
                            val toWrite = minOf(chunkSize, silenceBuffer.size - sOffset)
                            val written = track.write(silenceBuffer, sOffset, toWrite)
                            if (written <= 0) break
                            sOffset += written
                        }
                    }

                    try {
                        track.pause()
                        track.flush()
                        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.stop()
                        }
                        track.release()
                    } catch (_: Exception) {}
                    if (activeAudioTrack == track) {
                        activeAudioTrack = null
                    }
                } else {
                    Log.w(TAG, "AudioTrack not initialized, falling back to system alarm")
                    if (!isExplicitlyStopped && isAlarmLooping && shouldPlaySound) {
                        playFallbackSystemAlarm(context, isPreview = false)
                    }
                }
            } catch (_: CancellationException) {
                // Cancelled cleanly
            } catch (e: Exception) {
                Log.e(TAG, "Error in continuous alarm loop", e)
                if (!isExplicitlyStopped && isAlarmLooping && shouldPlaySound) {
                    playFallbackSystemAlarm(context, isPreview = false)
                }
            } finally {
                activeAudioTrack?.let { track ->
                    try {
                        track.pause()
                        track.flush()
                        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.stop()
                        }
                        track.release()
                    } catch (_: Exception) {}
                }
                activeAudioTrack = null
            }
        }
        currentPlayJob = job
        return job
    }

    suspend fun playToneSuspend(
        context: Context,
        toneName: String,
        customNotesJson: String? = null,
        isPreview: Boolean = false
    ) {
        if (!isPreview) {
            startContinuousAlarm(context, toneName, customNotesJson)
        } else {
            previewTone(context, toneName, customNotesJson).join()
        }
    }

    fun playTone(
        context: Context,
        toneName: String,
        customNotesJson: String? = null,
        isPreview: Boolean = true,
        onComplete: (() -> Unit)? = null
    ): Job {
        return if (isPreview) {
            previewTone(context, toneName, customNotesJson, onComplete)
        } else {
            startContinuousAlarm(context, toneName, customNotesJson)
        }
    }

    fun previewTone(
        context: Context,
        toneName: String,
        customNotesJson: String? = null,
        onComplete: (() -> Unit)? = null
    ): Job {
        stopTone(context)
        isExplicitlyStopped = false

        val job = CoroutineScope(Dispatchers.Default).launch {
            try {
                val audioData: ShortArray = if (!customNotesJson.isNullOrBlank()) {
                    val notes = parseNotesJson(customNotesJson)
                    if (notes.isNotEmpty()) synthesizeMelodyNotes(notes) else synthesizeToneByName(toneName)
                } else {
                    synthesizeToneByName(toneName)
                }
                playRawPcm(context, audioData, isPreview = true)
                if (isActive) {
                    withContext(Dispatchers.Main) { onComplete?.invoke() }
                }
            } catch (_: CancellationException) {
            } catch (e: Exception) {
                Log.e(TAG, "Preview playback error for tone: $toneName", e)
                if (isActive) {
                    withContext(Dispatchers.Main) { onComplete?.invoke() }
                }
            }
        }
        currentPlayJob = job
        return job
    }

    fun synthesizeToneByName(toneName: String): ShortArray {
        val clean = toneName.trim()
        return when (clean) {
            "Zen Singing Bowl" -> synthesizeZenBowl()
            "Crystalline Chime" -> synthesizeCrystallineChime()
            "Water Droplet Ripple" -> synthesizeWaterRipple()
            "Morning Birdsong" -> synthesizeMorningBirdsong()
            "Ocean Wave Surge" -> synthesizeOceanSurge()
            "Marimba Pulse" -> synthesizeMarimbaPulse()
            "Celtic Water Harp" -> synthesizeCelticHarp()
            "Gemini AI Melodic Wave" -> synthesizeGeminiDefaultMelody()
            "Serene Piano Prelude" -> synthesizePianoPrelude()
            "Bamboo Forest Flute" -> synthesizeBambooFlute()
            "Vibrant Kalimba Dream" -> synthesizeKalimba()
            "Tibetan Temple Bells" -> synthesizeTibetanBells()
            "Rainforest Dawn Chorus" -> synthesizeRainforestChorus()
            "Starlight Music Box" -> synthesizeMusicBox()
            "Upbeat Ukulele Strum" -> synthesizeUkuleleStrum()
            "Glacier Stream Ambient" -> synthesizeGlacierStream()
            else -> {
                when {
                    clean.contains("Piano", ignoreCase = true) -> synthesizePianoPrelude()
                    clean.contains("Bamboo", ignoreCase = true) || clean.contains("Flute", ignoreCase = true) -> synthesizeBambooFlute()
                    clean.contains("Kalimba", ignoreCase = true) -> synthesizeKalimba()
                    clean.contains("Tibetan", ignoreCase = true) || clean.contains("Temple", ignoreCase = true) -> synthesizeTibetanBells()
                    clean.contains("Rainforest", ignoreCase = true) -> synthesizeRainforestChorus()
                    clean.contains("Music Box", ignoreCase = true) || clean.contains("Starlight", ignoreCase = true) -> synthesizeMusicBox()
                    clean.contains("Ukulele", ignoreCase = true) -> synthesizeUkuleleStrum()
                    clean.contains("Glacier", ignoreCase = true) -> synthesizeGlacierStream()
                    clean.contains("Crystalline", ignoreCase = true) -> synthesizeCrystallineChime()
                    clean.contains("Droplet", ignoreCase = true) || clean.contains("Ripple", ignoreCase = true) -> synthesizeWaterRipple()
                    clean.contains("Bird", ignoreCase = true) -> synthesizeMorningBirdsong()
                    clean.contains("Ocean", ignoreCase = true) -> synthesizeOceanSurge()
                    clean.contains("Marimba", ignoreCase = true) -> synthesizeMarimbaPulse()
                    clean.contains("Harp", ignoreCase = true) || clean.contains("Celtic", ignoreCase = true) -> synthesizeCelticHarp()
                    clean.contains("Gemini", ignoreCase = true) || clean.contains("Melodic", ignoreCase = true) -> synthesizeGeminiDefaultMelody()
                    else -> synthesizeZenBowl()
                }
            }
        }
    }

    /**
     * 1. Zen Singing Bowl: Deep warm bronze bowl fundamental (216Hz/432Hz) with gentle acoustic beating
     */
    private fun synthesizeZenBowl(): ShortArray {
        val durationMs = 3800
        val numSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt()
        val audioData = ShortArray(numSamples)
        val f1 = 216.0 // A3 deep bronze fundamental
        val f2 = 432.0 // Harmonic octave
        val f3 = 864.0 // Shimmer overtone
        val strike2Offset = (SAMPLE_RATE * 1.5).toInt()

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress1 = i.toDouble() / numSamples
            val decay1 = exp(-progress1 * 2.8)
            // Acoustic beat frequency (2Hz tremolo)
            val beat = 0.85 + 0.15 * sin(2.0 * PI * 2.2 * t)
            val w1 = (sin(2.0 * PI * f1 * t) * 0.7 + sin(2.0 * PI * f2 * t) * 0.4 + sin(2.0 * PI * f3 * t) * 0.18) * decay1 * beat

            val w2 = if (i >= strike2Offset) {
                val t2 = (i - strike2Offset).toDouble() / SAMPLE_RATE
                val progress2 = (i - strike2Offset).toDouble() / (numSamples - strike2Offset)
                val decay2 = exp(-progress2 * 3.2)
                (sin(2.0 * PI * 288.0 * t2) * 0.6 + sin(2.0 * PI * 576.0 * t2) * 0.35) * decay2
            } else 0.0

            val sample = ((w1 + w2) * 20000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            audioData[i] = sample.toShort()
        }
        return audioData
    }

    /**
     * 2. Crystalline Chime: High-frequency sparkling glass bells (C6 - E6 - G6 - C7 - G6 - E6)
     */
    private fun synthesizeCrystallineChime(): ShortArray {
        val notes = listOf(1046.50, 1318.51, 1567.98, 2093.00, 1567.98, 1318.51) // C6, E6, G6, C7, G6, E6
        val noteDurMs = 400
        val pauseMs = 80
        val totalMs = notes.size * noteDurMs + (notes.size - 1) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)

        var writeOffset = 0
        for (f in notes) {
            val noteSamples = (SAMPLE_RATE * (noteDurMs / 1000.0)).toInt()
            for (i in 0 until noteSamples) {
                if (writeOffset + i >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / noteSamples
                val decay = exp(-progress * 4.8)
                val w1 = sin(2.0 * PI * f * t)
                val w2 = sin(2.0 * PI * (f * 2.01) * t) * 0.35 // Metallic crystalline shimmer
                val sample = ((w1 + w2) * decay * 22000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += noteSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    /**
     * 3. Water Droplet Ripple: Cascading fresh liquid droplets with ascending pitch sweeps
     */
    private fun synthesizeWaterRipple(): ShortArray {
        val drops = listOf(
            Triple(600.0, 1200.0, 150),
            Triple(750.0, 1450.0, 160),
            Triple(900.0, 1700.0, 180),
            Triple(700.0, 1350.0, 150),
            Triple(850.0, 1550.0, 160),
            Triple(1100.0, 2100.0, 240)
        )
        val pauseMs = 120
        val totalMs = drops.sumOf { it.third } + (drops.size - 1) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)

        var writeOffset = 0
        for ((startF, endF, durMs) in drops) {
            val dropSamples = (SAMPLE_RATE * (durMs / 1000.0)).toInt()
            var phase = 0.0
            for (i in 0 until dropSamples) {
                if (writeOffset + i >= totalSamples) break
                val progress = i.toDouble() / dropSamples
                // Water droplet pitch glide: smooth continuous phase integration
                val currentFreq = startF + ((endF - startF) * progress * progress)
                phase += 2.0 * PI * currentFreq / SAMPLE_RATE
                val envelope = sin(progress * PI)
                val sample = (sin(phase) * envelope * 24000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += dropSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    /**
     * 4. Morning Birdsong: High-frequency bird trills with vibrato FM modulation
     */
    private fun synthesizeMorningBirdsong(): ShortArray {
        val chirps = listOf(
            Triple(2400.0, 3100.0, 140),
            Triple(2700.0, 3400.0, 150),
            Triple(2500.0, 3200.0, 220),
            Triple(2800.0, 3600.0, 140),
            Triple(3100.0, 3800.0, 160),
            Triple(2900.0, 3500.0, 260)
        )
        val pauseMs = 90
        val totalMs = chirps.sumOf { it.third } + (chirps.size - 1) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)

        var writeOffset = 0
        for ((startF, endF, durMs) in chirps) {
            val chirpSamples = (SAMPLE_RATE * (durMs / 1000.0)).toInt()
            var phase = 0.0
            for (i in 0 until chirpSamples) {
                if (writeOffset + i >= totalSamples) break
                val progress = i.toDouble() / chirpSamples
                val currentFreq = startF + (endF - startF) * progress
                phase += 2.0 * PI * currentFreq / SAMPLE_RATE
                // True phase modulation index for sweet musical trill
                val vibrato = 0.40 * sin(2.0 * PI * 28.0 * (i.toDouble() / SAMPLE_RATE))
                val envelope = sin(progress * PI)
                val sample = (sin(phase + vibrato) * envelope * 22000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += chirpSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    /**
     * 5. Ocean Wave Surge: Organic oceanic surf swell with low roar and white spray
     */
    private fun synthesizeOceanSurge(): ShortArray {
        val durationMs = 3800
        val numSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt()
        val audioData = ShortArray(numSamples)
        val rnd = Random(1234)

        for (i in 0 until numSamples) {
            val progress = i.toDouble() / numSamples
            // Swell envelope: slow build up, gentle crest, lingering wash
            val swell = sin(progress * PI)
            val roar1 = sin(2.0 * PI * 130.0 * (i.toDouble() / SAMPLE_RATE)) * 0.5
            val roar2 = sin(2.0 * PI * 220.0 * (i.toDouble() / SAMPLE_RATE)) * 0.3
            val sprayNoise = (rnd.nextDouble() * 2.0 - 1.0) * 0.45
            val sample = ((roar1 + roar2 + sprayNoise) * swell * 24000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            audioData[i] = sample.toShort()
        }
        return audioData
    }

    /**
     * 6. Marimba Pulse: Warm wooden percussive xylophone melody
     */
    private fun synthesizeMarimbaPulse(): ShortArray {
        val notes = listOf(440.0, 523.25, 659.25, 783.99, 880.0, 1046.50) // A4, C5, E5, G5, A5, C6
        val noteDurMs = 240
        val pauseMs = 60
        val totalMs = notes.size * noteDurMs + (notes.size - 1) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)

        var writeOffset = 0
        for (f in notes) {
            val noteSamples = (SAMPLE_RATE * (noteDurMs / 1000.0)).toInt()
            for (i in 0 until noteSamples) {
                if (writeOffset + i >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / noteSamples
                // Steep percussive strike with wooden 3rd harmonic
                val decay = exp(-progress * 6.5)
                val w1 = sin(2.0 * PI * f * t)
                val w2 = sin(2.0 * PI * (f * 3.0) * t) * 0.25 // Wooden harmonic
                val sample = ((w1 + w2) * decay * 27000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += noteSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    /**
     * 7. Celtic Water Harp: Plucked nylon string arpeggio
     */
    private fun synthesizeCelticHarp(): ShortArray {
        val notes = listOf(293.66, 369.99, 440.0, 587.33, 739.99, 880.0, 587.33) // D4, F#4, A4, D5, F#5, A5, D5
        val noteDurMs = 360
        val pauseMs = 50
        val totalMs = notes.size * noteDurMs + (notes.size - 1) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)

        var writeOffset = 0
        for (f in notes) {
            val noteSamples = (SAMPLE_RATE * (noteDurMs / 1000.0)).toInt()
            for (i in 0 until noteSamples) {
                if (writeOffset + i >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / noteSamples
                val decay = exp(-progress * 3.8)
                val w1 = sin(2.0 * PI * f * t)
                val w2 = sin(2.0 * PI * (f * 2.0) * t) * 0.35
                val w3 = sin(2.0 * PI * (f * 3.0) * t) * 0.15
                val sample = ((w1 + w2 + w3) * decay * 23000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += noteSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    /**
     * 8. Gemini AI Melodic Wave: Uplifting pentatonic progression
     */
    private fun synthesizeGeminiDefaultMelody(): ShortArray {
        val notes = listOf(
            MelodyNote(392.00, 260), // G4
            MelodyNote(493.88, 260), // B4
            MelodyNote(587.33, 280), // D5
            MelodyNote(783.99, 320), // G5
            MelodyNote(987.77, 440), // B5
            MelodyNote(783.99, 280), // G5
            MelodyNote(587.33, 280), // D5
            MelodyNote(493.88, 520)  // B4
        )
        return synthesizeMelodyNotes(notes)
    }

    /**
     * 9. Serene Piano Prelude: Warm grand piano arpeggio (F4 - A4 - C5 - E5 - F5 - C5)
     */
    private fun synthesizePianoPrelude(): ShortArray {
        val notes = listOf(349.23, 440.00, 523.25, 659.25, 698.46, 523.25) // F4, A4, C5, E5, F5, C5
        val noteDurMs = 450
        val pauseMs = 60
        val totalMs = notes.size * noteDurMs + (notes.size - 1) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)

        var writeOffset = 0
        for (f in notes) {
            val noteSamples = (SAMPLE_RATE * (noteDurMs / 1000.0)).toInt()
            for (i in 0 until noteSamples) {
                if (writeOffset + i >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / noteSamples
                // Piano hammer strike envelope: sharp attack followed by natural wooden string decay
                val decay = exp(-progress * 4.2)
                val strike = exp(-progress * 24.0) * 0.25 // Hammer attack transient
                val w1 = sin(2.0 * PI * f * t)
                val w2 = sin(2.0 * PI * (f * 2.0) * t) * 0.45
                val w3 = sin(2.0 * PI * (f * 3.0) * t) * 0.20
                val w4 = sin(2.0 * PI * (f * 4.0) * t) * 0.10
                val sample = ((w1 + w2 + w3 + w4 + strike) * decay * 22000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += noteSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    /**
     * 10. Bamboo Forest Flute: Japanese Insen pentatonic shakuhachi with breath turbulence & expressive vibrato
     */
    private fun synthesizeBambooFlute(): ShortArray {
        val notes = listOf(293.66, 349.23, 392.00, 440.00, 523.25, 587.33) // D4, F4, G4, A4, C5, D5
        val noteDurMs = 480
        val pauseMs = 70
        val totalMs = notes.size * noteDurMs + (notes.size - 1) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)
        val rnd = Random(42)

        var writeOffset = 0
        for (f in notes) {
            val noteSamples = (SAMPLE_RATE * (noteDurMs / 1000.0)).toInt()
            for (i in 0 until noteSamples) {
                if (writeOffset + i >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / noteSamples
                // Flute envelope: smooth swell and soft decay
                val envelope = sin(progress * PI)
                // Expressive 5.5 Hz vibrato phase modulation
                val vibrato = 0.30 * sin(2.0 * PI * 5.5 * t)
                val angle = 2.0 * PI * f * t + vibrato
                // Flute body tone with odd harmonics and gentle breath noise
                val w1 = sin(angle)
                val w2 = sin(angle * 3.0) * 0.22
                val breath = (rnd.nextDouble() * 2.0 - 1.0) * 0.06
                val sample = ((w1 + w2 + breath) * envelope * 24000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += noteSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    /**
     * 11. Vibrant Kalimba Dream: African thumb piano with distinctive inharmonic metal tine strike
     */
    private fun synthesizeKalimba(): ShortArray {
        val notes = listOf(523.25, 659.25, 783.99, 987.77, 1174.66, 1046.50) // C5, E5, G5, B5, D6, C6
        val noteDurMs = 380
        val pauseMs = 50
        val totalMs = notes.size * noteDurMs + (notes.size - 1) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)

        var writeOffset = 0
        for (f in notes) {
            val noteSamples = (SAMPLE_RATE * (noteDurMs / 1000.0)).toInt()
            for (i in 0 until noteSamples) {
                if (writeOffset + i >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / noteSamples
                // Kalimba tine acoustics: clamped beam produces characteristic inharmonic mode at ~5.42f
                val fundamentalDecay = exp(-progress * 3.6)
                val tineOvertoneDecay = exp(-progress * 10.0) // High metallic mode decays fast
                val w1 = sin(2.0 * PI * f * t) * fundamentalDecay
                val w2 = sin(2.0 * PI * (f * 5.42) * t) * 0.40 * tineOvertoneDecay
                val w3 = sin(2.0 * PI * (f * 2.76) * t) * 0.20 * tineOvertoneDecay
                val sample = ((w1 + w2 + w3) * 26000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += noteSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    /**
     * 12. Tibetan Temple Bells: Dual deep bronze ceremonial singing bells with 1.8 Hz acoustic beating
     */
    private fun synthesizeTibetanBells(): ShortArray {
        val durationMs = 4000
        val totalSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)
        val strike2Offset = (SAMPLE_RATE * 1.3).toInt()

        // Bell 1: 330.0 Hz (E4)
        val f1 = 330.0
        // Bell 2: 495.0 Hz (B4, perfect fifth)
        val f2 = 495.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress1 = i.toDouble() / totalSamples
            val decay1 = exp(-progress1 * 2.6)
            val beat1 = 0.85 + 0.15 * sin(2.0 * PI * 1.8 * t)
            val bell1 = (sin(2.0 * PI * f1 * t) * 0.65 +
                    sin(2.0 * PI * (f1 * 2.76) * t) * 0.25 +
                    sin(2.0 * PI * (f1 * 5.40) * t) * 0.12) * decay1 * beat1

            val bell2 = if (i >= strike2Offset) {
                val t2 = (i - strike2Offset).toDouble() / SAMPLE_RATE
                val progress2 = (i - strike2Offset).toDouble() / (totalSamples - strike2Offset)
                val decay2 = exp(-progress2 * 3.0)
                val beat2 = 0.85 + 0.15 * sin(2.0 * PI * 2.2 * t2)
                (sin(2.0 * PI * f2 * t2) * 0.60 +
                        sin(2.0 * PI * (f2 * 2.76) * t2) * 0.22 +
                        sin(2.0 * PI * (f2 * 5.40) * t2) * 0.10) * decay2 * beat2
            } else 0.0

            val sample = ((bell1 + bell2) * 22000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = sample.toShort()
        }
        return buffer
    }

    /**
     * 13. Rainforest Dawn Chorus: Ambient canopy rain shower layered with bird whistles and water drops
     */
    private fun synthesizeRainforestChorus(): ShortArray {
        val durationMs = 4200
        val totalSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)
        val rnd = Random(555)

        // Drop chirp moments (startSample, durationMs, startF, endF)
        val drops = listOf(
            Triple((SAMPLE_RATE * 0.4).toInt(), 140, Pair(700.0, 1400.0)),
            Triple((SAMPLE_RATE * 1.5).toInt(), 150, Pair(850.0, 1650.0)),
            Triple((SAMPLE_RATE * 2.6).toInt(), 160, Pair(1000.0, 1900.0)),
            Triple((SAMPLE_RATE * 3.4).toInt(), 130, Pair(800.0, 1500.0))
        )

        // Bird whistle moments (startSample, durationMs, freq, trillRate)
        val birds = listOf(
            Triple((SAMPLE_RATE * 0.9).toInt(), 320, Pair(3100.0, 24.0)),
            Triple((SAMPLE_RATE * 2.1).toInt(), 360, Pair(3500.0, 28.0))
        )

        // Pre-synthesize liquid drops into buffer with continuous phase integration
        for (drop in drops) {
            val start = drop.first
            val durSamples = (SAMPLE_RATE * (drop.second / 1000.0)).toInt()
            var phase = 0.0
            val (startF, endF) = drop.third
            for (di in 0 until durSamples) {
                val idx = start + di
                if (idx >= totalSamples) break
                val p = di.toDouble() / durSamples
                val curF = startF + (endF - startF) * p * p
                phase += 2.0 * PI * curF / SAMPLE_RATE
                val dropEnv = sin(p * PI)
                val dropVal = (sin(phase) * dropEnv * 12000).toInt()
                val existing = buffer[idx].toInt()
                buffer[idx] = (existing + dropVal).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        // Pre-synthesize sweet bird whistles into buffer
        for (bird in birds) {
            val start = bird.first
            val durSamples = (SAMPLE_RATE * (bird.second / 1000.0)).toInt()
            var phase = 0.0
            val baseF = bird.third.first
            val trillRate = bird.third.second
            for (bi in 0 until durSamples) {
                val idx = start + bi
                if (idx >= totalSamples) break
                val p = bi.toDouble() / durSamples
                phase += 2.0 * PI * baseF / SAMPLE_RATE
                val vibrato = 0.40 * sin(2.0 * PI * trillRate * (bi.toDouble() / SAMPLE_RATE))
                val birdEnv = sin(p * PI)
                val birdVal = (sin(phase + vibrato) * birdEnv * 10000).toInt()
                val existing = buffer[idx].toInt()
                buffer[idx] = (existing + birdVal).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        // Layer canopy rain texture
        for (i in 0 until totalSamples) {
            val progress = i.toDouble() / totalSamples
            val rainSwell = sin(progress * PI)
            val rainNoise = ((rnd.nextDouble() * 2.0 - 1.0) * 0.18 * rainSwell * 20000).toInt()
            val existing = buffer[i].toInt()
            buffer[i] = (existing + rainNoise).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    /**
     * 14. Starlight Music Box: High-bell celesta lullaby with crystal chime overtones
     */
    private fun synthesizeMusicBox(): ShortArray {
        val notes = listOf(659.25, 830.61, 987.77, 1318.51, 987.77, 830.61) // E5, G#5, B5, E6, B5, G#5
        val noteDurMs = 360
        val pauseMs = 60
        val totalMs = notes.size * noteDurMs + (notes.size - 1) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)

        var writeOffset = 0
        for (f in notes) {
            val noteSamples = (SAMPLE_RATE * (noteDurMs / 1000.0)).toInt()
            for (i in 0 until noteSamples) {
                if (writeOffset + i >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / noteSamples
                val decay = exp(-progress * 4.5)
                // Music box tine resonance: pure fundamental + 2nd octave chime
                val w1 = sin(2.0 * PI * f * t)
                val w2 = sin(2.0 * PI * (f * 2.0) * t) * 0.32
                val w3 = sin(2.0 * PI * (f * 4.0) * t) * 0.12
                val sample = ((w1 + w2 + w3) * decay * 22000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += noteSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    /**
     * 15. Upbeat Ukulele Strum: Bright nylon string ukulele chord rolls (C Major -> F Major)
     */
    private fun synthesizeUkuleleStrum(): ShortArray {
        // C Major chord (G4, C4, E4, A4) & F Major chord (A4, C4, F4, A4)
        val chord1 = listOf(392.00, 261.63, 329.63, 440.00)
        val chord2 = listOf(440.00, 261.63, 349.23, 440.00)
        val strumDurationMs = 1500
        val pauseBetweenChordsMs = 250
        val totalMs = (strumDurationMs * 2) + pauseBetweenChordsMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)

        fun renderChord(chordNotes: List<Double>, chordStartSample: Int) {
            val stringRollDelayMs = 28 // 28ms roll between string picks
            chordNotes.forEachIndexed { stringIdx, f ->
                val stringStart = chordStartSample + (SAMPLE_RATE * (stringIdx * stringRollDelayMs / 1000.0)).toInt()
                val stringSamples = (SAMPLE_RATE * (strumDurationMs / 1000.0)).toInt()
                for (i in 0 until stringSamples) {
                    val bufIdx = stringStart + i
                    if (bufIdx >= totalSamples) break
                    val t = i.toDouble() / SAMPLE_RATE
                    val progress = i.toDouble() / stringSamples
                    val decay = exp(-progress * 5.2)
                    val w1 = sin(2.0 * PI * f * t)
                    val w2 = sin(2.0 * PI * (f * 2.0) * t) * 0.30
                    val w3 = sin(2.0 * PI * (f * 3.0) * t) * 0.15
                    val sampleVal = ((w1 + w2 + w3) * decay * 11000).toInt()
                    val existing = buffer[bufIdx].toInt()
                    buffer[bufIdx] = (existing + sampleVal).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
        }

        renderChord(chord1, 0)
        val secondChordStart = (SAMPLE_RATE * ((strumDurationMs + pauseBetweenChordsMs) / 1000.0)).toInt()
        renderChord(chord2, secondChordStart)

        return buffer
    }

    /**
     * 16. Glacier Stream Ambient: Crisp alpine meltwater bubbling with sparkling water swirls
     */
    private fun synthesizeGlacierStream(): ShortArray {
        val durationMs = 3800
        val totalSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt()
        val buffer = ShortArray(totalSamples)
        val rnd = Random(789)

        // Droplet chirps in the stream
        val chirps = listOf(
            Triple((SAMPLE_RATE * 0.3).toInt(), 120, Pair(1100.0, 1800.0)),
            Triple((SAMPLE_RATE * 1.1).toInt(), 130, Pair(1300.0, 2100.0)),
            Triple((SAMPLE_RATE * 1.9).toInt(), 110, Pair(1050.0, 1750.0)),
            Triple((SAMPLE_RATE * 2.8).toInt(), 140, Pair(1250.0, 2000.0))
        )

        // Pre-render water droplet pings with continuous phase integration
        for (ch in chirps) {
            val start = ch.first
            val chSamples = (SAMPLE_RATE * (ch.second / 1000.0)).toInt()
            var phase = 0.0
            val (startF, endF) = ch.third
            for (ci in 0 until chSamples) {
                val idx = start + ci
                if (idx >= totalSamples) break
                val p = ci.toDouble() / chSamples
                val curF = startF + (endF - startF) * p * p
                phase += 2.0 * PI * curF / SAMPLE_RATE
                val chEnv = sin(p * PI)
                val dropVal = (sin(phase) * chEnv * 9000).toInt()
                val existing = buffer[idx].toInt()
                buffer[idx] = (existing + dropVal).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        for (i in 0 until totalSamples) {
            val progress = i.toDouble() / totalSamples
            val t = i.toDouble() / SAMPLE_RATE
            val envelope = sin(progress * PI)

            // True FM phase modulation for organic water bubbling
            val bubblePhase = 0.35 * sin(2.0 * PI * 6.5 * t)
            val waterRumble = sin(2.0 * PI * 195.0 * t + bubblePhase) * 0.35

            val swirlPhase = 0.30 * sin(2.0 * PI * 9.0 * t)
            val waterSwirl = sin(2.0 * PI * 380.0 * t + swirlPhase) * 0.20

            val waterRush = (rnd.nextDouble() * 2.0 - 1.0) * 0.14
            val bedSample = ((waterRumble + waterSwirl + waterRush) * envelope * 20000).toInt()

            val existing = buffer[i].toInt()
            buffer[i] = (existing + bedSample).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun synthesizeMelodyNotes(rawNotes: List<MelodyNote>): ShortArray {
        val baseMs = rawNotes.sumOf { it.durationMs }
        val notes = if (baseMs < 2000 && rawNotes.isNotEmpty()) rawNotes + rawNotes else rawNotes

        val pauseMs = 40
        val totalMs = notes.sumOf { it.durationMs } + (notes.size - 1).coerceAtLeast(0) * pauseMs
        val totalSamples = (SAMPLE_RATE * (totalMs / 1000.0)).toInt().coerceAtLeast(SAMPLE_RATE / 2)
        val buffer = ShortArray(totalSamples)

        var writeOffset = 0
        for (note in notes) {
            val noteSamples = (SAMPLE_RATE * (note.durationMs / 1000.0)).toInt()
            for (i in 0 until noteSamples) {
                if (writeOffset + i >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / noteSamples
                val decay = exp(-progress * 4.0)
                val w1 = sin(2.0 * PI * note.freq * t)
                val w2 = sin(2.0 * PI * (note.freq * 2) * t) * 0.3
                val sample = ((w1 + w2) * decay * 22000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[writeOffset + i] = sample.toShort()
            }
            writeOffset += noteSamples + (SAMPLE_RATE * (pauseMs / 1000.0)).toInt()
        }
        return buffer
    }

    private suspend fun playRawPcm(context: Context, audioData: ShortArray, isPreview: Boolean) {
        if (isExplicitlyStopped) return
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(minBuf * 2, 8192)
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager

            // In ring mode, ensure stream alarm volume is audible
            if (!isPreview) {
                try {
                    val maxVol = audioManager?.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM) ?: 7
                    val curVol = audioManager?.getStreamVolume(android.media.AudioManager.STREAM_ALARM) ?: 0
                    if (curVol == 0) {
                        audioManager?.setStreamVolume(android.media.AudioManager.STREAM_ALARM, (maxVol * 0.7f).toInt().coerceAtLeast(1), 0)
                    }
                } catch (_: Exception) {}
            }

            val usage = if (isPreview) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ALARM
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state == AudioTrack.STATE_INITIALIZED) {
                activeAudioTrack = track
                track.play()
                try {
                    track.setVolume(1.0f)
                } catch (_: Exception) {}

                var offset = 0
                val chunkSize = 2048
                while (offset < audioData.size && kotlinx.coroutines.currentCoroutineContext().isActive && !isExplicitlyStopped) {
                    val toWrite = minOf(chunkSize, audioData.size - offset)
                    val written = track.write(audioData, offset, toWrite)
                    if (written <= 0) break
                    offset += written
                }

                // Allow buffer in AudioTrack to complete audible playback before stopping
                val drainMs = (bufferSize.toDouble() / (SAMPLE_RATE * 2) * 1000.0).toLong().coerceIn(150L, 500L)
                delay(drainMs)

                try {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                } catch (_: Exception) {}
                if (activeAudioTrack == track) {
                    activeAudioTrack = null
                }
            } else {
                Log.w(TAG, "AudioTrack not initialized")
                if (!isExplicitlyStopped && !isPreview) {
                    playFallbackSystemAlarm(context, isPreview)
                }
            }
        } catch (e: CancellationException) {
            try {
                activeAudioTrack?.stop()
                activeAudioTrack?.release()
            } catch (_: Exception) {}
            activeAudioTrack = null
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack playback exception", e)
            if (!isExplicitlyStopped && !isPreview) {
                playFallbackSystemAlarm(context, isPreview)
            }
        }
    }

    private fun triggerHaptic(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 200, 100, 300), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 200, 100, 300), -1)
            }
        } catch (_: Exception) {}
    }

    suspend fun generateToneWithGemini(
        userPrompt: String,
        themeTitle: String = "AI Water Harmony"
    ): Result<GeneratedAiTone> = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (_: Exception) {
            ""
        }

        // If API key is present and configured, request Gemini AI composition
        if (apiKey.isNotBlank() && apiKey != "MY_GEMINI_API_KEY") {
            try {
                val promptText = """
                    Compose a short, calming 4-to-6 note musical alarm melody for a water hydration reminder.
                    Theme or style requested by user: "$userPrompt".
                    Respond ONLY with a valid JSON object matching this schema:
                    {
                      "title": "Short creative title",
                      "description": "Short explanation of the melody",
                      "notes": [
                        {"freq": 440.0, "durationMs": 350},
                        {"freq": 554.37, "durationMs": 350},
                        {"freq": 659.25, "durationMs": 450}
                      ]
                    }
                    Keep frequencies strictly between 220Hz and 1760Hz (musical pitches A3 to A6). Keep durations between 200ms and 700ms. Total duration should be 2 to 4 seconds. Output strictly JSON without markdown formatting.
                """.trimIndent()

                val requestJson = JSONObject().apply {
                    val contentsArr = JSONArray().apply {
                        val contentObj = JSONObject().apply {
                            val partsArr = JSONArray().apply {
                                put(JSONObject().apply { put("text", promptText) })
                            }
                            put("parts", partsArr)
                        }
                        put(contentObj)
                    }
                    put("contents", contentsArr)
                    put("generationConfig", JSONObject().apply {
                        put("responseMimeType", "application/json")
                        put("temperature", 0.7)
                    })
                }

                val request = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
                    .post(requestJson.toString().toRequestBody("application/json".toMediaType()))
                    .build()

                val response = httpClient.newCall(request).execute()
                val responseBody = response.body?.string() ?: ""

                if (response.isSuccessful && responseBody.isNotBlank()) {
                    val root = JSONObject(responseBody)
                    val candidates = root.optJSONArray("candidates")
                    val candidate = candidates?.optJSONObject(0)
                    val content = candidate?.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    val text = parts?.optJSONObject(0)?.optString("text")

                    if (!text.isNullOrBlank()) {
                        val parsedObj = JSONObject(cleanJsonMarkdown(text))
                        val title = parsedObj.optString("title", themeTitle)
                        val desc = parsedObj.optString("description", "Composed by Gemini AI")
                        val notesJsonArray = parsedObj.optJSONArray("notes")
                        val notes = mutableListOf<MelodyNote>()

                        if (notesJsonArray != null) {
                            for (i in 0 until notesJsonArray.length()) {
                                val n = notesJsonArray.optJSONObject(i)
                                if (n != null) {
                                    val f = n.optDouble("freq", 440.0).coerceIn(200.0, 2000.0)
                                    val d = n.optInt("durationMs", 300).coerceIn(150, 900)
                                    notes.add(MelodyNote(f, d))
                                }
                            }
                        }

                        if (notes.isNotEmpty()) {
                            return@withContext Result.success(
                                GeneratedAiTone(
                                    title = title,
                                    description = desc,
                                    notes = notes,
                                    notesJson = serializeNotes(notes)
                                )
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gemini online generation failed, falling back to algorithmic AI composition: ${e.message}")
            }
        }

        // Seamless fallback to procedural AI tone composition based on mood/prompt
        val fallbackTone = generateProceduralAiMelody(userPrompt, themeTitle)
        return@withContext Result.success(fallbackTone)
    }

    private fun generateProceduralAiMelody(prompt: String, defaultTitle: String): GeneratedAiTone {
        val lower = prompt.lowercase()
        return when {
            lower.contains("bamboo") || lower.contains("zen") || lower.contains("temple") || lower.contains("peace") -> {
                // Japanese Pentatonic Insen scale (D, Eb, G, A, C)
                val notes = listOf(
                    MelodyNote(293.66, 350), // D4
                    MelodyNote(311.13, 350), // Eb4
                    MelodyNote(392.00, 400), // G4
                    MelodyNote(440.00, 450), // A4
                    MelodyNote(587.33, 650)  // D5
                )
                GeneratedAiTone(
                    title = "Zen Bamboo Meditation",
                    description = "Soothing Eastern pentatonic bells for tranquil hydration",
                    notes = notes,
                    notesJson = serializeNotes(notes)
                )
            }
            lower.contains("water") || lower.contains("stream") || lower.contains("river") || lower.contains("ocean") -> {
                val notes = listOf(
                    MelodyNote(523.25, 260), // C5
                    MelodyNote(659.25, 260), // E5
                    MelodyNote(783.99, 300), // G5
                    MelodyNote(1046.50, 320), // C6
                    MelodyNote(1318.51, 550)  // E6
                )
                GeneratedAiTone(
                    title = "Cascade Spring Ripple",
                    description = "Ascending crystal stream droplets echoing fluid vitality",
                    notes = notes,
                    notesJson = serializeNotes(notes)
                )
            }
            lower.contains("energetic") || lower.contains("morning") || lower.contains("upbeat") || lower.contains("wake") -> {
                val notes = listOf(
                    MelodyNote(440.00, 220), // A4
                    MelodyNote(554.37, 220), // C#5
                    MelodyNote(659.25, 240), // E5
                    MelodyNote(880.00, 320), // A5
                    MelodyNote(1108.73, 500) // C#6
                )
                GeneratedAiTone(
                    title = "Sunrise Vitality Pulse",
                    description = "Crisp major triad arpeggio to energize your morning sip",
                    notes = notes,
                    notesJson = serializeNotes(notes)
                )
            }
            else -> {
                // Harmonic Celestial Chime
                val notes = listOf(
                    MelodyNote(392.00, 300), // G4
                    MelodyNote(493.88, 300), // B4
                    MelodyNote(587.33, 350), // D5
                    MelodyNote(783.99, 400), // G5
                    MelodyNote(987.77, 600)  // B5
                )
                GeneratedAiTone(
                    title = if (defaultTitle.isNotBlank()) defaultTitle else "Gemini Celestial Glow",
                    description = "Harmonic bell chords composed for mindful wellness",
                    notes = notes,
                    notesJson = serializeNotes(notes)
                )
            }
        }
    }

    private fun cleanJsonMarkdown(text: String): String {
        var cleaned = text.trim()
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.removePrefix("```json").trim()
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.removePrefix("```").trim()
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.removeSuffix("```").trim()
        }
        return cleaned
    }

    private fun serializeNotes(notes: List<MelodyNote>): String {
        val arr = JSONArray()
        for (n in notes) {
            val obj = JSONObject().apply {
                put("freq", n.freq)
                put("durationMs", n.durationMs)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun parseNotesJson(json: String): List<MelodyNote> {
        val list = mutableListOf<MelodyNote>()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(MelodyNote(obj.getDouble("freq"), obj.getInt("durationMs")))
            }
        } catch (_: Exception) {}
        return list
    }
}
