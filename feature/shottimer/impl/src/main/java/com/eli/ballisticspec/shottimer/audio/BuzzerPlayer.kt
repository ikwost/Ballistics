package com.eli.ballisticspec.shottimer.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class AlarmVolumeStatus {
    OK,
    VERY_LOW,
    MUTED,
    UNKNOWN
}

enum class SpeakerRoutingStatus {
    ROUTED_TO_SPEAKER,
    SPEAKER_NOT_FOUND,
    REJECTED_BY_OS,
    UNSUPPORTED_API
}

data class BuzzerPlayResult(
    val startBeepNanoTime: Long,
    val outputLatencyNanos: Long,
    val speakerRoutingStatus: SpeakerRoutingStatus,
    val alarmVolumeStatus: AlarmVolumeStatus,
    val usedFallback: Boolean
) {
    val speakerRoutingRejected: Boolean
        get() = speakerRoutingStatus == SpeakerRoutingStatus.REJECTED_BY_OS ||
            speakerRoutingStatus == SpeakerRoutingStatus.SPEAKER_NOT_FOUND
}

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

    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val warmLock = Any()
    private var warmedStartTrack: AudioTrack? = null
    private var warmedSpeakerStatus: SpeakerRoutingStatus = SpeakerRoutingStatus.UNSUPPORTED_API
    private var warmEpoch: Long = 0L

    private val focusLock = Any()
    private var activeFocusRequest: AudioFocusRequest? = null

    val sampleRate: Int = run {
        val nativeRateStr = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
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

    fun checkAlarmVolume(): AlarmVolumeStatus {
        return try {
            val am = audioManager ?: return AlarmVolumeStatus.UNKNOWN
            val current = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            when {
                max <= 0 -> AlarmVolumeStatus.UNKNOWN
                current <= 0 -> AlarmVolumeStatus.MUTED
                current.toFloat() / max < 0.30f -> AlarmVolumeStatus.VERY_LOW
                else -> AlarmVolumeStatus.OK
            }
        } catch (_: Exception) {
            AlarmVolumeStatus.UNKNOWN
        }
    }

    fun requestStageAudioFocus(): Boolean {
        synchronized(focusLock) {
            val am = audioManager ?: return false
            if (activeFocusRequest != null) return true
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
            return try {
                val granted = am.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
                if (granted) {
                    activeFocusRequest = request
                }
                granted
            } catch (_: Exception) {
                false
            }
        }
    }

    fun abandonStageAudioFocus() {
        val request = synchronized(focusLock) {
            activeFocusRequest.also { activeFocusRequest = null }
        } ?: return
        try {
            audioManager?.abandonAudioFocusRequest(request)
        } catch (_: Exception) {}
    }

    private fun buildStaticAlarmTrack(buffer: ShortArray): AudioTrack =
        AudioTrack.Builder()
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

    private fun routeToBuiltInSpeaker(track: AudioTrack): SpeakerRoutingStatus {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return SpeakerRoutingStatus.UNSUPPORTED_API
        }
        val speaker = try {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                ?.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        } catch (_: Exception) {
            null
        } ?: return SpeakerRoutingStatus.SPEAKER_NOT_FOUND

        return try {
            if (track.setPreferredDevice(speaker)) {
                SpeakerRoutingStatus.ROUTED_TO_SPEAKER
            } else {
                SpeakerRoutingStatus.REJECTED_BY_OS
            }
        } catch (_: Exception) {
            SpeakerRoutingStatus.REJECTED_BY_OS
        }
    }

    private fun verifyPostPlayRouting(track: AudioTrack, currentStatus: SpeakerRoutingStatus): SpeakerRoutingStatus {
        if (currentStatus != SpeakerRoutingStatus.ROUTED_TO_SPEAKER) return currentStatus
        return try {
            val routed = track.routedDevice
            if (routed != null &&
                routed.type != AudioDeviceInfo.TYPE_UNKNOWN &&
                routed.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            ) {
                SpeakerRoutingStatus.REJECTED_BY_OS
            } else {
                currentStatus
            }
        } catch (_: Exception) {
            currentStatus
        }
    }

    private fun fallbackOutputLatencyNanos(): Long {
        val nativeFrames = try {
            audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)
                ?.toIntOrNull()?.takeIf { it in 64..2048 } ?: 256
        } catch (_: Exception) {
            256
        }
        return ((nativeFrames * 2L * 1_000_000_000L) / sampleRate).coerceIn(0L, 150_000_000L)
    }

    private fun measureOutputLatencyNanos(track: AudioTrack, playCallBoottime: Long): Long {
        val ts = AudioTimestamp()
        val maxReasonableFrames = sampleRate.toLong() * 3600L
        val hasTs = try {
            track.getTimestamp(ts) && ts.nanoTime > 0L && ts.framePosition in 0L..maxReasonableFrames
        } catch (_: Exception) {
            false
        }
        if (hasTs) {
            val nowBoottime = SystemClock.elapsedRealtimeNanos()
            val nowMono = System.nanoTime()
            val frame0Mono = ts.nanoTime - ((ts.framePosition * 1_000_000_000L) / sampleRate)
            val frame0Boottime = frame0Mono + (nowBoottime - nowMono)
            val rawLatencyNanos = frame0Boottime - playCallBoottime
            if (rawLatencyNanos in 0L..150_000_000L) {
                return rawLatencyNanos
            }
        }
        return fallbackOutputLatencyNanos()
    }

    /**
     * Pre-builds and primes the start-buzzer [AudioTrack] off the main thread.
     *
     * Guarded by [warmEpoch] under [warmLock] so any concurrent or prior [release] call invalidates
     * in-flight pre-allocation while still allowing safe multi-stage reuse across the lifetime of
     * `ShotTimerService`'s `by lazy` [BuzzerPlayer].
     */
    suspend fun warmUp() {
        val startEpoch = synchronized(warmLock) { warmEpoch }
        withContext(dispatcher) {
            synchronized(warmLock) {
                if (!coroutineContext.isActive || warmEpoch != startEpoch) return@withContext
            }
            val buffer = startBuffer200ms
            parBuffer150ms
            completionBuffer80ms

            var prebuilt: AudioTrack? = null
            var status = SpeakerRoutingStatus.UNSUPPORTED_API
            try {
                prebuilt = buildStaticAlarmTrack(buffer)
                status = routeToBuiltInSpeaker(prebuilt)
                prebuilt.write(buffer, 0, buffer.size)
            } catch (cancelled: CancellationException) {
                try { prebuilt?.release() } catch (_: Exception) {}
                throw cancelled
            } catch (_: Exception) {
                try { prebuilt?.release() } catch (_: Exception) {}
                prebuilt = null
            }

            val toRelease = synchronized(warmLock) {
                if (!coroutineContext.isActive || warmEpoch != startEpoch) {
                    prebuilt
                } else {
                    val prev = warmedStartTrack
                    warmedStartTrack = prebuilt
                    warmedSpeakerStatus = status
                    prev
                }
            }
            try { toRelease?.release() } catch (_: Exception) {}
        }
    }

    /**
     * Releases any pre-warmed [AudioTrack], advances [warmEpoch] to discard in-flight [warmUp]
     * builds, and abandons stage audio focus. Safe to call between stages or on service destroy;
     * subsequent [warmUp] or playback calls remain valid for multi-stage reuse.
     */
    fun release() {
        val stale = synchronized(warmLock) {
            warmEpoch++
            warmedStartTrack.also { warmedStartTrack = null }
        }
        try { stale?.release() } catch (_: Exception) {}
        abandonStageAudioFocus()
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

    suspend fun playStartBuzzer(durationMs: Int = 200): BuzzerPlayResult = withContext(dispatcher) {
        val buffer = if (durationMs == 200) startBuffer200ms else generateDualTone(2800.0, 3600.0, durationMs, 0.015, 0.025, 28000.0)
        val alarmStatus = checkAlarmVolume()

        var track: AudioTrack? = null
        var routingStatus = SpeakerRoutingStatus.UNSUPPORTED_API
        try {
            if (durationMs == 200) {
                synchronized(warmLock) {
                    val prebuilt = warmedStartTrack
                    if (prebuilt != null) {
                        warmedStartTrack = null
                        track = prebuilt
                        routingStatus = warmedSpeakerStatus
                    }
                }
            }

            if (track == null) {
                val created = buildStaticAlarmTrack(buffer)
                track = created
                routingStatus = routeToBuiltInSpeaker(created)
                created.write(buffer, 0, buffer.size)
            }

            val activeTrack = track!!
            activeTrack.play()
            val playCallBoottime = SystemClock.elapsedRealtimeNanos()
            routingStatus = verifyPostPlayRouting(activeTrack, routingStatus)
            triggerHapticBurst(120)

            val totalWaitMs = durationMs.toLong() + 30L
            val probeDelayMs = minOf(25L, totalWaitMs)
            delay(probeDelayMs)

            val latencyNanos = measureOutputLatencyNanos(activeTrack, playCallBoottime)
            val startBeepNanoTime = playCallBoottime + latencyNanos
            val remainingMs = totalWaitMs - probeDelayMs
            if (remainingMs > 0L) {
                delay(remainingMs)
            }
            try {
                activeTrack.stop()
            } catch (_: Exception) {}

            BuzzerPlayResult(
                startBeepNanoTime = startBeepNanoTime,
                outputLatencyNanos = latencyNanos,
                speakerRoutingStatus = routingStatus,
                alarmVolumeStatus = alarmStatus,
                usedFallback = false
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            val fallbackBoottime = SystemClock.elapsedRealtimeNanos()
            val fallbackLatency = fallbackOutputLatencyNanos()
            triggerHapticBurst(120)
            playToneGeneratorFallback(durationMs)
            BuzzerPlayResult(
                startBeepNanoTime = fallbackBoottime + fallbackLatency,
                outputLatencyNanos = fallbackLatency,
                speakerRoutingStatus = routingStatus,
                alarmVolumeStatus = alarmStatus,
                usedFallback = true
            )
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {}
        }
    }

    suspend fun playParBuzzer(durationMs: Int = 150): Unit = withContext(dispatcher) {
        val buffer = if (durationMs == 150) parBuffer150ms else generateSingleTone(2200.0, durationMs, 0.012, 0.020, 26000.0)

        var track: AudioTrack? = null
        try {
            val created = buildStaticAlarmTrack(buffer)
            track = created
            routeToBuiltInSpeaker(created)
            created.write(buffer, 0, buffer.size)
            created.play()
            delay(durationMs.toLong() + 30L)
            try {
                created.stop()
            } catch (_: Exception) {}
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            playToneGeneratorFallback(durationMs)
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {}
        }
    }

    suspend fun playCompletionBuzzer(): Unit = withContext(dispatcher) {
        val buffer = completionBuffer80ms
        for (burst in 1..2) {
            var track: AudioTrack? = null
            try {
                val created = buildStaticAlarmTrack(buffer)
                track = created
                routeToBuiltInSpeaker(created)
                created.write(buffer, 0, buffer.size)
                created.play()
                triggerHapticBurst(60)
                delay(80L + 20L)
                try {
                    created.stop()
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
            tg = android.media.ToneGenerator(AudioManager.STREAM_ALARM, 100)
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

    @SuppressLint("MissingPermission")
    private fun triggerHapticBurst(durationMs: Long) {
        try {
            vibrator?.let { vib ->
                if (vib.hasVibrator()) {
                    vib.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        } catch (_: Exception) {}
    }
}
