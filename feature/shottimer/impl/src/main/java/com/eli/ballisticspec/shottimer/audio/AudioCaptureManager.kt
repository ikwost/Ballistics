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
import kotlinx.coroutines.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** Localized presentation is selected by the service, never from platform exception text. */
enum class AudioCaptureFailure { START_FAILED, INTERRUPTED }

/** Float32 ingestion with PCM16/source/rate fallback and owned capture cleanup. */
class AudioCaptureManager(
    private val context: Context,
    private val shotDetector: ShotDetector
) {
    internal var minimumBufferSize: (Int, Int) -> Int = { rate, encoding ->
        AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, encoding)
    }
    internal var recorderFactory: (Int, Int, Int, Int) -> AudioRecord = { source, rate, encoding, size ->
        AudioRecord(source, rate, AudioFormat.CHANNEL_IN_MONO, encoding, size)
    }
    internal var dispatcherFactory: (() -> CoroutineDispatcher)? = null
    @Volatile var onError: ((AudioCaptureFailure) -> Unit)? = null

    private class Capture(var callback: ((AudioCaptureFailure) -> Unit)?) {
        val pcmEpoch = PcmCaptureEpoch()
        var record: AudioRecord? = null
        var executor: ExecutorService? = null
        var job: Job? = null
        var started = false
    }
    private val ownershipLock = Any()
    private var active: Capture? = null
    @Volatile private var activeSampleRate = 48000
    val sampleRate: Int get() = activeSampleRate

    private fun owns(capture: Capture): Boolean = synchronized(ownershipLock) { active === capture }

    @SuppressLint("MissingPermission")
    fun startCapture(scope: CoroutineScope): Boolean {
        if (!scope.isActive) return false
        val reused = try {
            synchronized(ownershipLock) {
                active?.takeIf { it.started && it.record?.recordingState == AudioRecord.RECORDSTATE_RECORDING }
                    ?.also { it.callback = onError }
            }
        } catch (_: Exception) { null }
        if (reused != null) return true
        stopCapture()
        val capture = Capture(onError)
        synchronized(ownershipLock) { active = capture }
        try {
            val dispatcher = dispatcherFactory?.invoke() ?: run {
                val executor = Executors.newSingleThreadExecutor { runnable ->
                    Thread(runnable, "ShotTimerAudioCapture").apply { priority = Thread.MAX_PRIORITY }
                }
                val retained = synchronized(ownershipLock) {
                    if (active === capture) { capture.executor = executor; true } else false
                }
                if (!retained) { executor.shutdown(); return false }
                executor.asCoroutineDispatcher()
            }
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val preferredRate = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
                ?.toIntOrNull()?.takeIf { it >= 16000 } ?: 48000
            val nativeBurstFrames = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)
                ?.toIntOrNull()?.takeIf { it in 64..1024 } ?: 256
            val supportsUnprocessed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                audioManager?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)?.toBoolean() ?: true
            } else false
            val sources = mutableListOf<Int>()
            if (supportsUnprocessed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) sources.add(MediaRecorder.AudioSource.UNPROCESSED)
            sources.add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            sources.add(MediaRecorder.AudioSource.MIC)
            sources.add(MediaRecorder.AudioSource.DEFAULT)
            val rates = listOf(preferredRate, 48000, 44100, 16000).distinct()
            val encodings = listOf(AudioFormat.ENCODING_PCM_FLOAT, AudioFormat.ENCODING_PCM_16BIT)
            var initialized: AudioRecord? = null
            var chosenRate = preferredRate
            var chosenEncoding = AudioFormat.ENCODING_PCM_FLOAT
            probe@ for (encoding in encodings) {
                for (source in sources) {
                    for (rate in rates) {
                        if (!owns(capture)) return false
                        val minBufferSize = minimumBufferSize(rate, encoding)
                        if (minBufferSize <= 0) continue
                        val bufferSize = maxOf(minBufferSize, nativeBurstFrames * if (encoding == AudioFormat.ENCODING_PCM_FLOAT) 4 else 2 * 2)
                        var candidate: AudioRecord? = null
                        try {
                            candidate = recorderFactory(source, rate, encoding, bufferSize)
                            if (candidate.state == AudioRecord.STATE_INITIALIZED) {
                                initialized = candidate
                                chosenRate = rate
                                chosenEncoding = encoding
                                break@probe
                            }
                        } catch (_: Exception) {
                            // Continue the existing format/source/rate cascade.
                        }
                        try { candidate?.release() } catch (_: Exception) {}
                    }
                }
            }
            val record = initialized ?: run { finish(capture, AudioCaptureFailure.START_FAILED); return false }
            synchronized(ownershipLock) {
                if (active !== capture) {
                    try { record.release() } catch (_: Exception) {}
                    return false
                }
                // Own the initialized recorder before any routing/start call can fail.
                capture.record = record
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && audioManager != null) {
                    audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
                        .find { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }?.let { record.preferredDevice = it }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        try { record.setPreferredMicrophoneDirection(AudioRecord.MIC_DIRECTION_TOWARDS_USER) } catch (_: Exception) {}
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    record.addOnRoutingChangedListener({ _ ->
                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) record.setPreferredMicrophoneDirection(AudioRecord.MIC_DIRECTION_TOWARDS_USER)
                        } catch (_: Exception) {}
                    }, null)
                }
                record.startRecording()
                check(record.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "Recorder did not start" }
                capture.started = true
                activeSampleRate = chosenRate
            }
            val floatEncoding = chosenEncoding == AudioFormat.ENCODING_PCM_FLOAT
            val rate = chosenRate
            val job = scope.launch(dispatcher, start = CoroutineStart.LAZY) {
                try {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
                    val audioTimestamp = AudioTimestamp()
                    val chunkBuffer = FloatArray(nativeBurstFrames)
                    val shortBuffer = if (!floatEncoding) ShortArray(nativeBurstFrames) else null
                    var totalFramesRead = 0L
                    val anchorNanoTime = SystemClock.elapsedRealtimeNanos()
                    while (isActive && owns(capture)) {
                        if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                            finish(capture, AudioCaptureFailure.INTERRUPTED)
                            break
                        }
                        val readCount = if (floatEncoding || shortBuffer == null) {
                            record.read(chunkBuffer, 0, chunkBuffer.size, AudioRecord.READ_BLOCKING)
                        } else {
                            val count = record.read(shortBuffer, 0, shortBuffer.size, AudioRecord.READ_BLOCKING)
                            if (count > 0) for (i in 0 until count) chunkBuffer[i] = shortBuffer[i] / 32768.0f
                            count
                        }
                        if (readCount > 0) {
                            val arrivalNanoTime = SystemClock.elapsedRealtimeNanos()
                            val continuousFrameNano = anchorNanoTime + (totalFramesRead * 1_000_000_000L / rate)
                            val hardwareNanoTime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                                record.getTimestamp(audioTimestamp, AudioTimestamp.TIMEBASE_BOOTTIME) == AudioRecord.SUCCESS) {
                                val frameDelta = totalFramesRead - audioTimestamp.framePosition
                                audioTimestamp.nanoTime + (frameDelta * 1_000_000_000L / rate)
                            } else {
                                if (continuousFrameNano > 0) continuousFrameNano else arrivalNanoTime
                            }
                            synchronized(ownershipLock) {
                                if (active === capture) shotDetector.processChunk(chunkBuffer, readCount, hardwareNanoTime, rate, capture.pcmEpoch, totalFramesRead)
                            }
                            totalFramesRead += readCount
                        } else if (readCount < 0) {
                            finish(capture, AudioCaptureFailure.INTERRUPTED)
                            break
                        } else yield()
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    finish(capture, AudioCaptureFailure.INTERRUPTED)
                } finally {
                    finish(capture, null)
                }
            }
            synchronized(ownershipLock) {
                if (active !== capture) { job.cancel(); return false }
                capture.job = job
            }
            // Also covers parent cancellation before the lazy worker ever begins.
            job.invokeOnCompletion { finish(capture, null) }
            job.start()
            return true
        } catch (cancelled: CancellationException) {
            finish(capture, null)
            throw cancelled
        } catch (_: Exception) {
            finish(capture, AudioCaptureFailure.START_FAILED)
            return false
        }
    }

    private fun finish(capture: Capture, failure: AudioCaptureFailure?) {
        val callback = synchronized(ownershipLock) {
            if (active !== capture) return
            active = null
            shotDetector.reset()
            capture.callback
        }
        cleanup(capture)
        if (failure != null) callback?.invoke(failure)
    }

    private fun cleanup(capture: Capture) {
        capture.job?.cancel()
        val record = capture.record
        capture.record = null
        try {
            if (record?.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop()
        } catch (_: Exception) {}
        // release must still run when stop or recordingState throws.
        try { record?.release() } catch (_: Exception) {}
        try { capture.executor?.shutdown() } catch (_: Exception) {}
        capture.executor = null
    }

    fun stopCapture() {
        val capture = synchronized(ownershipLock) {
            val current = active ?: return
            active = null
            shotDetector.reset()
            current
        }
        cleanup(capture)
    }
    fun release() = stopCapture()
}