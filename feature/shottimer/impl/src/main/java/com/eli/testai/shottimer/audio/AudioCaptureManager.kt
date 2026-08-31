package com.eli.testai.shottimer.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTimestamp
import android.media.MediaRecorder
import android.os.Build
import android.os.Process
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Low-Latency Float32 Audio Ingestion Manager.
 *
 * Implements:
 * 1. 32-bit Float PCM Ingestion (AudioFormat.ENCODING_PCM_FLOAT) for maximum dynamic headroom.
 * 2. Native hardware sample rate (e.g. 48,000 Hz) and buffer burst alignment to stay on Hardware Fast Path.
 * 3. Probing fallback cascade: UNPROCESSED -> VOICE_RECOGNITION -> MIC -> DEFAULT.
 * 4. Microsecond presentation timestamping via AudioTimestamp (TIMEBASE_BOOTTIME).
 * 5. Cardioid/Hypercardioid directional beamforming towards user (AudioRecord.MIC_DIRECTION_TOWARDS_USER).
 * 6. Dynamic audio routing change recovery (Headset / Bluetooth transition).
 */
class AudioCaptureManager(
    private val context: Context,
    private val shotDetector: ShotDetector
) {
    private var executorService: ExecutorService? = null
    private var audioDispatcher: kotlinx.coroutines.CoroutineDispatcher? = null

    private var audioRecord: AudioRecord? = null
    private var readingJob: Job? = null
    private val audioTimestamp = AudioTimestamp()

    private var activeSampleRate: Int = 48000

    val sampleRate: Int
        get() = activeSampleRate

    @SuppressLint("MissingPermission")
    fun startCapture(scope: CoroutineScope) {
        if (audioRecord != null) return

        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "ShotTimerAudioCapture").apply {
                priority = Thread.MAX_PRIORITY
            }
        }
        executorService = executor
        val dispatcher = executor.asCoroutineDispatcher()
        audioDispatcher = dispatcher

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val nativeRateStr = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
        val preferredRate = nativeRateStr?.toIntOrNull()?.takeIf { it >= 16000 } ?: 48000

        // Probe for UNPROCESSED audio support
        val supportsUnprocessed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val prop = audioManager?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)
            prop?.toBoolean() ?: true
        } else false

        val candidateSources = mutableListOf<Int>()
        if (supportsUnprocessed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            candidateSources.add(MediaRecorder.AudioSource.UNPROCESSED)
        }
        candidateSources.add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
        candidateSources.add(MediaRecorder.AudioSource.MIC)
        candidateSources.add(MediaRecorder.AudioSource.DEFAULT)

        val candidateSampleRates = listOf(preferredRate, 48000, 44100, 16000).distinct()

        var initializedRecord: AudioRecord? = null
        var chosenRate = preferredRate

        sourceLoop@ for (source in candidateSources) {
            for (rate in candidateSampleRates) {
                val minBufferSize = AudioRecord.getMinBufferSize(
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_FLOAT
                )
                if (minBufferSize <= 0) continue

                val bufferSize = maxOf(minBufferSize, 2048)

                try {
                    val record = AudioRecord(
                        source,
                        rate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_FLOAT,
                        bufferSize
                    )
                    if (record.state == AudioRecord.STATE_INITIALIZED) {
                        initializedRecord = record
                        chosenRate = rate
                        break@sourceLoop
                    } else {
                        record.release()
                    }
                } catch (_: Exception) {
                    // Try next candidate
                }
            }
        }

        val record = initializedRecord ?: return
        activeSampleRate = chosenRate

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && audioManager != null) {
                val devices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
                devices.find { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }?.let {
                    record.preferredDevice = it
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    try {
                        record.setPreferredMicrophoneDirection(AudioRecord.MIC_DIRECTION_TOWARDS_USER)
                    } catch (_: Exception) {}
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                record.addOnRoutingChangedListener(
                    { _ ->
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                record.setPreferredMicrophoneDirection(AudioRecord.MIC_DIRECTION_TOWARDS_USER)
                            }
                        } catch (_: Exception) {}
                    },
                    null
                )
            }

            record.startRecording()
            audioRecord = record

            readingJob = scope.launch(dispatcher) {
                Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
                val chunkBuffer = FloatArray(256)
                var totalFramesRead = 0L
                val anchorNanoTime = SystemClock.elapsedRealtimeNanos()

                while (isActive && audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    val readCount = record.read(chunkBuffer, 0, chunkBuffer.size, AudioRecord.READ_BLOCKING)
                    if (readCount > 0) {
                        val arrivalNanoTime = SystemClock.elapsedRealtimeNanos()
                        val continuousFrameNano = anchorNanoTime + (totalFramesRead * 1_000_000_000L / sampleRate)

                        val hardwareNanoTime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                            record.getTimestamp(audioTimestamp, AudioTimestamp.TIMEBASE_BOOTTIME) == AudioRecord.SUCCESS
                        ) {
                            val frameDelta = totalFramesRead - audioTimestamp.framePosition
                            if (frameDelta >= 0) {
                                audioTimestamp.nanoTime + (frameDelta * 1_000_000_000L / sampleRate)
                            } else {
                                continuousFrameNano
                            }
                        } else {
                            if (continuousFrameNano > 0) continuousFrameNano else arrivalNanoTime
                        }

                        shotDetector.processChunk(chunkBuffer, readCount, hardwareNanoTime, sampleRate)
                        totalFramesRead += readCount
                    } else if (readCount < 0) {
                        // Unrecoverable read error (e.g. mic hijacked, HAL error)
                        break
                    }
                }
            }
        } catch (_: Exception) {
            stopCapture()
        }
    }

    fun stopCapture() {
        readingJob?.cancel()
        readingJob = null
        try {
            val record = audioRecord
            audioRecord = null
            if (record?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                record.stop()
            }
            record?.release()
        } catch (_: Exception) {}
        shotDetector.reset()
        executorService?.shutdown()
        executorService = null
        audioDispatcher = null
    }

    fun release() {
        stopCapture()
    }
}
