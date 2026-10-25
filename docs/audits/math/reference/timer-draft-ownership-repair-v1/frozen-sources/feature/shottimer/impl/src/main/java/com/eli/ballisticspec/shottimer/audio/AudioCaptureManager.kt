package com.eli.ballisticspec.shottimer.audio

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

    var onError: ((String) -> Unit)? = null

    private var activeSampleRate: Int = 48000
    private var isFloatEncoding: Boolean = true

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

        val framesPerBufferStr = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)
        val nativeBurstFrames = framesPerBufferStr?.toIntOrNull()?.takeIf { it in 64..1024 } ?: 256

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
        val candidateEncodings = listOf(AudioFormat.ENCODING_PCM_FLOAT, AudioFormat.ENCODING_PCM_16BIT)

        var initializedRecord: AudioRecord? = null
        var chosenRate = preferredRate
        var chosenEncoding = AudioFormat.ENCODING_PCM_FLOAT

        sourceLoop@ for (encoding in candidateEncodings) {
            for (source in candidateSources) {
                for (rate in candidateSampleRates) {
                    val minBufferSize = AudioRecord.getMinBufferSize(
                        rate,
                        AudioFormat.CHANNEL_IN_MONO,
                        encoding
                    )
                    if (minBufferSize <= 0) continue

                    val bufferSize = maxOf(minBufferSize, nativeBurstFrames * if (encoding == AudioFormat.ENCODING_PCM_FLOAT) 4 else 2 * 2)

                    try {
                        val record = AudioRecord(
                            source,
                            rate,
                            AudioFormat.CHANNEL_IN_MONO,
                            encoding,
                            bufferSize
                        )
                        if (record.state == AudioRecord.STATE_INITIALIZED) {
                            initializedRecord = record
                            chosenRate = rate
                            chosenEncoding = encoding
                            break@sourceLoop
                        } else {
                            record.release()
                        }
                    } catch (_: Exception) {
                        // Try next candidate
                    }
                }
            }
        }

        val record = initializedRecord ?: run {
            onError?.invoke("Failed to initialize audio recording device")
            stopCapture()
            return
        }
        activeSampleRate = chosenRate
        isFloatEncoding = chosenEncoding == AudioFormat.ENCODING_PCM_FLOAT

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
                val chunkBuffer = FloatArray(nativeBurstFrames)
                val shortBuffer = if (!isFloatEncoding) ShortArray(nativeBurstFrames) else null
                var totalFramesRead = 0L
                val anchorNanoTime = SystemClock.elapsedRealtimeNanos()

                while (isActive && audioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    val readCount = if (isFloatEncoding) {
                        record.read(chunkBuffer, 0, chunkBuffer.size, AudioRecord.READ_BLOCKING)
                    } else {
                        val shortsRead = record.read(shortBuffer!!, 0, shortBuffer.size, AudioRecord.READ_BLOCKING)
                        if (shortsRead > 0) {
                            for (i in 0 until shortsRead) {
                                chunkBuffer[i] = shortBuffer[i] / 32768.0f
                            }
                        }
                        shortsRead
                    }

                    if (readCount > 0) {
                        val arrivalNanoTime = SystemClock.elapsedRealtimeNanos()
                        val continuousFrameNano = anchorNanoTime + (totalFramesRead * 1_000_000_000L / sampleRate)

                        val hardwareNanoTime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                            record.getTimestamp(audioTimestamp, AudioTimestamp.TIMEBASE_BOOTTIME) == AudioRecord.SUCCESS
                        ) {
                            val frameDelta = totalFramesRead - audioTimestamp.framePosition
                            audioTimestamp.nanoTime + (frameDelta * 1_000_000_000L / sampleRate)
                        } else {
                            if (continuousFrameNano > 0) continuousFrameNano else arrivalNanoTime
                        }

                        shotDetector.processChunk(chunkBuffer, readCount, hardwareNanoTime, sampleRate)
                        totalFramesRead += readCount
                    } else if (readCount < 0) {
                        // Unrecoverable read error (e.g. mic hijacked, HAL error)
                        onError?.invoke("Audio capture error: code $readCount")
                        break
                    }
                }
            }
        } catch (e: Exception) {
            onError?.invoke("Audio recording failure: ${e.message}")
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
