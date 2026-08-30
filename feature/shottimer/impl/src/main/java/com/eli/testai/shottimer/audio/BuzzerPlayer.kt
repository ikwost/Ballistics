package com.eli.testai.shottimer.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class BuzzerPlayer(private val context: Context) {

    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun playStartBuzzer(durationMs: Int = 200) = withContext(Dispatchers.Default) {
        triggerHapticBurst(120)

        val sampleRate = 44100
        val numSamples = (durationMs * sampleRate) / 1000
        val buffer = ShortArray(numSamples)
        val freq1 = 2800.0
        val freq2 = 3600.0
        val attackSamples = (0.015 * sampleRate).toInt().coerceAtLeast(1)
        val decaySamples = (0.025 * sampleRate).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val sample = 0.5 * sin(2.0 * PI * freq1 * t) + 0.5 * sin(2.0 * PI * freq2 * t)
            val envelope = when {
                i < attackSamples -> 0.5 * (1.0 - cos(PI * i / attackSamples))
                i >= numSamples - decaySamples -> 0.5 * (1.0 - cos(PI * (numSamples - i) / decaySamples))
                else -> 1.0
            }
            val value = (sample * envelope * 28000.0).toInt().coerceIn(-32767, 32767)
            buffer[i] = value.toShort()
        }

        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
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
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            delay(durationMs.toLong())
            track.stop()
        } catch (_: Exception) {
            // Audio output fallback to ToneGenerator
            playToneGeneratorFallback(durationMs)
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {}
        }
    }

    suspend fun playParBuzzer(durationMs: Int = 150) = withContext(Dispatchers.Default) {
        triggerHapticBurst(80)

        val sampleRate = 44100
        val numSamples = (durationMs * sampleRate) / 1000
        val buffer = ShortArray(numSamples)
        val freq = 2200.0 // Distinct par stop frequency
        val attackSamples = (0.012 * sampleRate).toInt().coerceAtLeast(1)
        val decaySamples = (0.020 * sampleRate).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val sample = sin(2.0 * PI * freq * t)
            val envelope = when {
                i < attackSamples -> 0.5 * (1.0 - cos(PI * i / attackSamples))
                i >= numSamples - decaySamples -> 0.5 * (1.0 - cos(PI * (numSamples - i) / decaySamples))
                else -> 1.0
            }
            val value = (sample * envelope * 26000.0).toInt().coerceIn(-32767, 32767)
            buffer[i] = value.toShort()
        }

        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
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
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            delay(durationMs.toLong())
            track.stop()
        } catch (_: Exception) {
            // ToneGenerator fallback
            playToneGeneratorFallback(durationMs)
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {}
        }
    }

    private suspend fun playToneGeneratorFallback(durationMs: Int) {
        var tg: android.media.ToneGenerator? = null
        try {
            tg = android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 100)
            tg.startTone(android.media.ToneGenerator.TONE_CDMA_ALERT_NETWORK_LITE, durationMs)
            delay(durationMs.toLong())
        } catch (_: Exception) {
        } finally {
            try {
                tg?.release()
            } catch (_: Exception) {}
        }
    }

    private fun triggerHapticBurst(durationMs: Long) {
        try {
            vibrator?.let { vib ->
                if (vib.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(durationMs)
                    }
                }
            }
        } catch (_: Exception) {}
    }
}
