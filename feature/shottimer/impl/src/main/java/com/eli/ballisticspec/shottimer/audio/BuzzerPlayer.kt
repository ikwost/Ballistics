package com.eli.ballisticspec.shottimer.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class BuzzerPlayer(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {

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

    private val audioManager: android.media.AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
    }

    val sampleRate: Int = run {
        val nativeRateStr = audioManager?.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
        nativeRateStr?.toIntOrNull()?.takeIf { it >= 16000 } ?: 48000
    }

    private val startBuffer200ms: ShortArray by lazy {
        generateDualTone(2800.0, 3600.0, 200, 0.015, 0.025, 28000.0)
    }

    private val parBuffer150ms: ShortArray by lazy {
        generateSingleTone(2200.0, 150, 0.012, 0.020, 26000.0)
    }

    private val completionBuffer80ms: ShortArray by lazy {
        generateSingleTone(3000.0, 80, 0.008, 0.015, 28000.0)
    }

    private fun checkAlarmVolume() {
        try {
            audioManager?.let { am ->
                val current = am.getStreamVolume(android.media.AudioManager.STREAM_ALARM)
                val max = am.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM)
                if (max > 0 && current.toFloat() / max < 0.30f) {
                    android.util.Log.w("BuzzerPlayer", "Alarm stream volume is below 30% ($current/$max). Buzzer may be inaudible through hearing protection.")
                }
            }
        } catch (_: Exception) {}
    }

    private fun checkedSampleCount(durationMs: Int): Int {
        require(durationMs > 0) { "Buzzer duration must be positive" }
        val samples = durationMs.toLong() * sampleRate.toLong() / 1000L
        require(samples > 0L && samples <= Int.MAX_VALUE.toLong()) { "Buzzer sample count is unrepresentable" }
        val bytes = samples * 2L
        require(bytes > 0L && bytes <= Int.MAX_VALUE.toLong()) { "Buzzer PCM byte count is unrepresentable" }
        return samples.toInt()
    }

    private fun generateDualTone(freq1: Double, freq2: Double, durationMs: Int, attackSec: Double, decaySec: Double, amplitude: Double): ShortArray {
        val numSamples = checkedSampleCount(durationMs)
        val buffer = ShortArray(numSamples)
        val attackSamples = (attackSec * sampleRate).toInt().coerceAtLeast(1)
        val decaySamples = (decaySec * sampleRate).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val sample = 0.5 * sin(2.0 * PI * freq1 * t) + 0.5 * sin(2.0 * PI * freq2 * t)
            val envelope = when {
                i < attackSamples -> 0.5 * (1.0 - cos(PI * i / attackSamples))
                i >= numSamples - decaySamples -> 0.5 * (1.0 - cos(PI * (numSamples - i) / decaySamples))
                else -> 1.0
            }
            val value = (sample * envelope * amplitude).toInt().coerceIn(-32767, 32767)
            buffer[i] = value.toShort()
        }
        return buffer
    }

    private fun generateSingleTone(freq: Double, durationMs: Int, attackSec: Double, decaySec: Double, amplitude: Double): ShortArray {
        val numSamples = checkedSampleCount(durationMs)
        val buffer = ShortArray(numSamples)
        val attackSamples = (attackSec * sampleRate).toInt().coerceAtLeast(1)
        val decaySamples = (decaySec * sampleRate).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val sample = sin(2.0 * PI * freq * t)
            val envelope = when {
                i < attackSamples -> 0.5 * (1.0 - cos(PI * i / attackSamples))
                i >= numSamples - decaySamples -> 0.5 * (1.0 - cos(PI * (numSamples - i) / decaySamples))
                else -> 1.0
            }
            val value = (sample * envelope * amplitude).toInt().coerceIn(-32767, 32767)
            buffer[i] = value.toShort()
        }
        return buffer
    }

    suspend fun playStartBuzzer(durationMs: Int = 200) = withContext(dispatcher) {
        checkAlarmVolume()
        val buffer = if (durationMs == 200) startBuffer200ms else generateDualTone(2800.0, 3600.0, durationMs, 0.015, 0.025, 28000.0)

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
            triggerHapticBurst(120)
            delay(durationMs.toLong() + 30L)
            try {
                track.stop()
            } catch (_: Exception) {}
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            triggerHapticBurst(120)
            playToneGeneratorFallback(durationMs)
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {}
        }
    }

    suspend fun playParBuzzer(durationMs: Int = 150) = withContext(dispatcher) {
        val buffer = if (durationMs == 150) parBuffer150ms else generateSingleTone(2200.0, durationMs, 0.012, 0.020, 26000.0)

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
            triggerHapticBurst(80)
            delay(durationMs.toLong() + 30L)
            try {
                track.stop()
            } catch (_: Exception) {}
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            triggerHapticBurst(80)
            playToneGeneratorFallback(durationMs)
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {}
        }
    }

    suspend fun playCompletionBuzzer() = withContext(dispatcher) {
        val buffer = completionBuffer80ms
        for (burst in 1..2) {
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
                triggerHapticBurst(60)
                delay(80L + 20L)
                try {
                    track.stop()
                } catch (_: Exception) {}
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
            } finally {
                try {
                    track?.release()
                } catch (_: Exception) {}
            }
            if (burst == 1) delay(50L)
        }
    }

    private suspend fun playToneGeneratorFallback(durationMs: Int) {
        var tg: android.media.ToneGenerator? = null
        try {
            tg = android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 100)
            tg.startTone(android.media.ToneGenerator.TONE_CDMA_ALERT_NETWORK_LITE, durationMs)
            delay(durationMs.toLong())
        } catch (cancelled: CancellationException) {
            throw cancelled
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
