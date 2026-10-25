package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object AudioFeedbackHelper {

    /**
     * Synthesizes and plays a gentle water droplet sound effect using Android's native
     * AudioTrack PCM engine, paired with subtle tactile click feedback.
     */
    fun playWaterDropSound(context: Context) {
        // 1. Trigger light haptic click feedback
        triggerLightHaptic(context)

        // 2. Synthesize audio on background thread to prevent any UI stutter
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val sampleRate = 44100
                val durationMs = 150
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                val audioData = ShortArray(numSamples)

                // Synthesize a soothing upward-sweeping water drop pitch with parabolic decay
                // Frequency rises smoothly from ~650 Hz to ~1450 Hz
                for (i in 0 until numSamples) {
                    val progress = i.toDouble() / numSamples
                    val currentFreq = 650.0 + (800.0 * progress * progress)
                    val envelope = sin(progress * PI) * (1.0 - progress * 0.4) // soft rounded curve
                    val angle = 2.0 * PI * currentFreq * (i.toDouble() / sampleRate)
                    val sample = (sin(angle) * envelope * 24000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    audioData[i] = sample.toShort()
                }

                val bufferSize = numSamples * 2 // 16-bit PCM = 2 bytes per sample
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(audioData, 0, numSamples)
                audioTrack.play()

                // Release track after playback
                kotlinx.coroutines.delay(durationMs.toLong() + 50L)
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Exception) {
                // Graceful fallback if audio device is unavailable
            }
        }
    }

    /**
     * Synthesizes a gentle dual-frequency crystalline chime (1046 Hz C6 & 1318 Hz E6).
     */
    fun playChimeSound(context: Context) {
        triggerLightHaptic(context)

        CoroutineScope(Dispatchers.Default).launch {
            try {
                val sampleRate = 44100
                val durationMs = 300
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                val audioData = ShortArray(numSamples)

                val freq1 = 1046.50 // C6
                val freq2 = 1318.51 // E6

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toDouble() / numSamples
                    val decay = exp(-progress * 6.0) // exponential ringing decay
                    val wave1 = sin(2.0 * PI * freq1 * t)
                    val wave2 = sin(2.0 * PI * freq2 * t) * 0.6
                    val sample = ((wave1 + wave2) * decay * 20000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    audioData[i] = sample.toShort()
                }

                val bufferSize = numSamples * 2
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(audioData, 0, numSamples)
                audioTrack.play()

                kotlinx.coroutines.delay(durationMs.toLong() + 50L)
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Exception) {
                // Graceful fallback
            }
        }
    }

    private fun triggerLightHaptic(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(30L)
            }
        } catch (_: Exception) {}
    }
}
