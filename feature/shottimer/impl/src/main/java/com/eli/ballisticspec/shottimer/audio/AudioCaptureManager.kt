package com.eli.ballisticspec.shottimer.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioRecordingConfiguration
import android.media.AudioRouting
import android.media.AudioTimestamp
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AudioEffect
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs

/** Localized presentation is selected by the service, never from platform exception text. */
enum class AudioCaptureFailure { START_FAILED, INTERRUPTED }

/** Float32 ingestion with PCM16/source/rate fallback and owned single-thread capture lifecycle. */
class AudioCaptureManager(
    private val context: Context,
    private val shotDetector: ShotDetector
) {
    internal var minimumBufferSize: (Int, Int) -> Int = { rate, encoding ->
        AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, encoding)
    }

    @SuppressLint("MissingPermission")
    internal var recorderFactory: (Int, Int, Int, Int) -> AudioRecord = { source, rate, encoding, size ->
        val builder = AudioRecord.Builder()
            .setAudioSource(source)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(encoding)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                    .build()
            )
            .setBufferSizeInBytes(size)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setContext(context)
        }
        builder.build()
    }

    internal var dispatcherFactory: (() -> CoroutineDispatcher)? = null
    @Volatile var onError: ((AudioCaptureFailure) -> Unit)? = null

    private class Capture(
        val scope: CoroutineScope,
        var callback: ((AudioCaptureFailure) -> Unit)?
    ) {
        val pcmEpoch = PcmCaptureEpoch()
        @Volatile var record: AudioRecord? = null
        @Volatile var job: Job? = null
        @Volatile var started = false
        @Volatile var stopRequested = false
        @Volatile var silenced = false
        @Volatile var workerEntered = false
    }

    private val ownershipLock = Any()
    private var active: Capture? = null
    private var captureExecutor: ExecutorService? = null
    private var captureDispatcher: CoroutineDispatcher? = null
    @Volatile private var activeSampleRate = 48000
    val sampleRate: Int get() = activeSampleRate

    private fun owns(capture: Capture): Boolean = synchronized(ownershipLock) {
        active === capture && !capture.stopRequested
    }

    private fun ensureDispatcherLocked(): CoroutineDispatcher {
        val custom = dispatcherFactory
        if (custom != null) return custom.invoke()
        val existing = captureExecutor
        val existingDispatcher = captureDispatcher
        if (existing != null && !existing.isShutdown && existingDispatcher != null) {
            return existingDispatcher
        }
        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "ShotTimerAudioCapture").apply {
                priority = Thread.MAX_PRIORITY
                isDaemon = true
            }
        }
        val dispatcher = executor.asCoroutineDispatcher()
        captureExecutor = executor
        captureDispatcher = dispatcher
        return dispatcher
    }

    @SuppressLint("MissingPermission")
    fun startCapture(scope: CoroutineScope): Boolean {
        if (!scope.isActive) return false

        val previousToCancel: Capture?
        val capture: Capture
        val dispatcher: CoroutineDispatcher

        synchronized(ownershipLock) {
            val current = active
            val canReuse = if (current != null &&
                current.scope === scope &&
                !current.stopRequested &&
                current.job?.isActive == true
            ) {
                if (!current.started) {
                    true
                } else {
                    try {
                        current.record?.recordingState == AudioRecord.RECORDSTATE_RECORDING
                    } catch (_: Exception) {
                        false
                    }
                }
            } else {
                false
            }

            if (canReuse && current != null) {
                current.callback = onError
                return true
            }

            previousToCancel = current
            if (current != null) {
                current.stopRequested = true
                active = null
                shotDetector.reset()
            }

            dispatcher = try {
                ensureDispatcherLocked()
            } catch (_: Exception) {
                return false
            }

            capture = Capture(scope, onError)
            active = capture
            val job = scope.launch(dispatcher, start = CoroutineStart.LAZY) {
                runCaptureWorker(capture)
            }
            capture.job = job
            job.invokeOnCompletion {
                // Covers parent cancellation before the lazy worker ever enters runCaptureWorker.
                if (!capture.workerEntered) {
                    synchronized(ownershipLock) {
                        if (active === capture) {
                            active = null
                            shotDetector.reset()
                        }
                    }
                }
            }
        }

        previousToCancel?.job?.cancel()

        val started = synchronized(ownershipLock) {
            active === capture && !capture.stopRequested
        }
        if (!started) {
            capture.job?.cancel()
            return false
        }
        capture.job?.start()
        return true
    }

    @SuppressLint("MissingPermission")
    private suspend fun runCaptureWorker(capture: Capture) {
        capture.workerEntered = true
        var record: AudioRecord? = null
        var routingListener: AudioRouting.OnRoutingChangedListener? = null
        var recordingCallback: AudioManager.AudioRecordingCallback? = null
        val effects = mutableListOf<AudioEffect>()

        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            if (!currentCoroutineContextActive() || !owns(capture)) return

            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val preferredRate = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
                ?.toIntOrNull()?.takeIf { it >= 16000 } ?: 48000
            val nativeBurstFrames = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)
                ?.toIntOrNull()?.takeIf { it in 64..1024 } ?: 256
            val supportsUnprocessed = "true".equals(
                audioManager?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED),
                ignoreCase = true
            )

            val sources = buildList {
                if (supportsUnprocessed) {
                    add(MediaRecorder.AudioSource.UNPROCESSED)
                }
                add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                add(MediaRecorder.AudioSource.MIC)
                add(MediaRecorder.AudioSource.DEFAULT)
            }
            val encodings = listOf(AudioFormat.ENCODING_PCM_FLOAT, AudioFormat.ENCODING_PCM_16BIT)
            val rates = listOf(preferredRate, 48000, 44100, 16000).distinct()

            var initialized: AudioRecord? = null
            var chosenSource = MediaRecorder.AudioSource.DEFAULT
            var chosenRate = preferredRate
            var chosenEncoding = AudioFormat.ENCODING_PCM_FLOAT

            probe@ for (source in sources) {
                for (encoding in encodings) {
                    for (rate in rates) {
                        if (!owns(capture) || !currentCoroutineContextActive()) return
                        val minBufferSize = minimumBufferSize(rate, encoding)
                        if (minBufferSize <= 0) continue
                        val bytesPerFrame = if (encoding == AudioFormat.ENCODING_PCM_FLOAT) 4 else 2
                        val bufferSize = maxOf(minBufferSize * 2, nativeBurstFrames * bytesPerFrame * 4)
                        var candidate: AudioRecord? = null
                        try {
                            candidate = recorderFactory(source, rate, encoding, bufferSize)
                            if (candidate.state == AudioRecord.STATE_INITIALIZED) {
                                initialized = candidate
                                chosenSource = source
                                chosenRate = rate
                                chosenEncoding = encoding
                                break@probe
                            }
                        } catch (_: Exception) {
                            // Continue the source/encoding/rate cascade.
                        }
                        try { candidate?.release() } catch (_: Exception) {}
                    }
                }
            }

            val activeRecord = initialized ?: run {
                reportFailure(capture, AudioCaptureFailure.START_FAILED)
                return
            }
            record = activeRecord

            if (!owns(capture) || !currentCoroutineContextActive()) return

            if (chosenSource != MediaRecorder.AudioSource.UNPROCESSED) {
                suppressFallbackEffects(activeRecord.audioSessionId, effects)
            }

            applyPreferredInputRouting(activeRecord, audioManager)
            routingListener = registerRoutingListener(capture, activeRecord, audioManager)
            recordingCallback = registerSilenceMonitor(capture, activeRecord)

            try {
                activeRecord.startRecording()
                if (activeRecord.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    reportFailure(capture, AudioCaptureFailure.START_FAILED)
                    return
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                reportFailure(capture, AudioCaptureFailure.START_FAILED)
                return
            }

            val published = synchronized(ownershipLock) {
                if (active === capture && !capture.stopRequested) {
                    capture.record = activeRecord
                    capture.started = true
                    activeSampleRate = chosenRate
                    true
                } else {
                    false
                }
            }
            if (!published) return

            val floatEncoding = chosenEncoding == AudioFormat.ENCODING_PCM_FLOAT
            val rate = chosenRate
            val audioTimestamp = AudioTimestamp()
            val chunkBuffer = FloatArray(nativeBurstFrames)
            val shortBuffer = if (!floatEncoding) ShortArray(nativeBurstFrames) else null
            var totalFramesRead = 0L
            var anchorNanoTime = SystemClock.elapsedRealtimeNanos()
            var lastChunkNanoTime = Long.MIN_VALUE

            while (currentCoroutineContextActive() && owns(capture)) {
                if (capture.silenced || activeRecord.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    reportFailure(capture, AudioCaptureFailure.INTERRUPTED)
                    break
                }
                val readCount = if (floatEncoding || shortBuffer == null) {
                    activeRecord.read(chunkBuffer, 0, chunkBuffer.size, AudioRecord.READ_BLOCKING)
                } else {
                    val count = activeRecord.read(shortBuffer, 0, shortBuffer.size, AudioRecord.READ_BLOCKING)
                    if (count > 0) for (i in 0 until count) chunkBuffer[i] = shortBuffer[i] / 32768.0f
                    count
                }
                if (capture.silenced) {
                    reportFailure(capture, AudioCaptureFailure.INTERRUPTED)
                    break
                }
                if (readCount > 0) {
                    val arrivalNanoTime = SystemClock.elapsedRealtimeNanos()
                    val minAllowed = (arrivalNanoTime - 250_000_000L).coerceAtLeast(0L)
                    val maxAllowed = arrivalNanoTime + 20_000_000L

                    val rawCandidate = computeChunkNanoTime(
                        record = activeRecord,
                        audioTimestamp = audioTimestamp,
                        totalFramesRead = totalFramesRead,
                        rate = rate,
                        arrivalNanoTime = arrivalNanoTime,
                        minAllowed = minAllowed,
                        maxAllowed = maxAllowed,
                        anchorNanoTime = anchorNanoTime,
                        onReanchor = { newAnchor -> anchorNanoTime = newAnchor }
                    )

                    val chunkNanoTime = if (lastChunkNanoTime == Long.MIN_VALUE) {
                        rawCandidate
                    } else {
                        maxOf(rawCandidate, lastChunkNanoTime)
                    }
                    lastChunkNanoTime = chunkNanoTime

                    synchronized(ownershipLock) {
                        if (active === capture && !capture.stopRequested) {
                            shotDetector.processChunk(
                                chunkBuffer, readCount, chunkNanoTime, rate,
                                capture.pcmEpoch, totalFramesRead
                            )
                        }
                    }
                    totalFramesRead += readCount
                } else if (readCount < 0) {
                    reportFailure(capture, AudioCaptureFailure.INTERRUPTED)
                    break
                } else {
                    yield()
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            reportFailure(capture, AudioCaptureFailure.INTERRUPTED)
        } finally {
            synchronized(ownershipLock) {
                capture.record = null
                if (active === capture) {
                    active = null
                    shotDetector.reset()
                }
            }
            routingListener?.let { listener ->
                try { record?.removeOnRoutingChangedListener(listener) } catch (_: Exception) {}
            }
            recordingCallback?.let { cb ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    try { record?.unregisterAudioRecordingCallback(cb) } catch (_: Exception) {}
                }
            }
            effects.forEach { effect ->
                try { effect.release() } catch (_: Exception) {}
            }
            try {
                if (record?.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop()
            } catch (_: Exception) {}
            // release() runs strictly on the capture worker thread after read loop exits.
            try { record?.release() } catch (_: Exception) {}
        }
    }

    private suspend fun currentCoroutineContextActive(): Boolean = kotlin.coroutines.coroutineContext.isActive

    private fun suppressFallbackEffects(sessionId: Int, effects: MutableList<AudioEffect>) {
        try {
            if (AutomaticGainControl.isAvailable()) {
                AutomaticGainControl.create(sessionId)?.apply { enabled = false }?.let { effects.add(it) }
            }
        } catch (_: Exception) {
        } catch (_: UnsatisfiedLinkError) {}
        try {
            if (NoiseSuppressor.isAvailable()) {
                NoiseSuppressor.create(sessionId)?.apply { enabled = false }?.let { effects.add(it) }
            }
        } catch (_: Exception) {
        } catch (_: UnsatisfiedLinkError) {}
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                AcousticEchoCanceler.create(sessionId)?.apply { enabled = false }?.let { effects.add(it) }
            }
        } catch (_: Exception) {
        } catch (_: UnsatisfiedLinkError) {}
    }

    private fun selectPreferredInputDevice(audioManager: AudioManager?): AudioDeviceInfo? {
        if (audioManager == null) return null
        val inputs = try {
            audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        } catch (_: Exception) {
            return null
        }
        val externalWiredOrUsb = inputs.firstOrNull { device ->
            when (device.type) {
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_DEVICE,
                AudioDeviceInfo.TYPE_USB_ACCESSORY,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_LINE_ANALOG,
                AudioDeviceInfo.TYPE_LINE_DIGITAL,
                AudioDeviceInfo.TYPE_AUX_LINE -> true
                else -> false
            }
        }
        if (externalWiredOrUsb != null) return externalWiredOrUsb
        return inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
    }

    private fun isExcludedBluetoothInput(device: AudioDeviceInfo?): Boolean {
        if (device == null) return false
        if (device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return true
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            device.type == AudioDeviceInfo.TYPE_BLE_HEADSET
    }

    private fun applyPreferredInputRouting(record: AudioRecord, audioManager: AudioManager?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                selectPreferredInputDevice(audioManager)?.let { record.preferredDevice = it }
            } catch (_: Exception) {}
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                record.setPreferredMicrophoneDirection(AudioRecord.MIC_DIRECTION_UNSPECIFIED)
            } catch (_: Exception) {}
        }
    }

    private fun registerRoutingListener(
        capture: Capture,
        record: AudioRecord,
        audioManager: AudioManager?
    ): AudioRouting.OnRoutingChangedListener? {
        val listener = AudioRouting.OnRoutingChangedListener { routing ->
            synchronized(ownershipLock) {
                if (active !== capture || capture.stopRequested || capture.record !== record) return@OnRoutingChangedListener
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        record.setPreferredMicrophoneDirection(AudioRecord.MIC_DIRECTION_UNSPECIFIED)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isExcludedBluetoothInput(routing?.routedDevice)) {
                        selectPreferredInputDevice(audioManager)?.let { record.preferredDevice = it }
                    }
                } catch (_: Exception) {}
            }
        }
        return try {
            val handler = Looper.myLooper()?.let { Handler(it) } ?: Handler(Looper.getMainLooper())
            record.addOnRoutingChangedListener(listener, handler)
            listener
        } catch (_: Exception) {
            null
        }
    }

    private fun registerSilenceMonitor(
        capture: Capture,
        record: AudioRecord
    ): AudioManager.AudioRecordingCallback? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val sessionId = try {
            record.audioSessionId
        } catch (_: Exception) {
            return null
        }
        val callback = object : AudioManager.AudioRecordingCallback() {
            override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
                if (!owns(capture)) return
                val silenced = configs?.any {
                    it.clientAudioSessionId == sessionId && it.isClientSilenced
                } == true
                if (silenced) {
                    capture.silenced = true
                }
            }
        }
        return try {
            record.registerAudioRecordingCallback(Executor { it.run() }, callback)
            callback
        } catch (_: Exception) {
            null
        }
    }

    private inline fun computeChunkNanoTime(
        record: AudioRecord,
        audioTimestamp: AudioTimestamp,
        totalFramesRead: Long,
        rate: Int,
        arrivalNanoTime: Long,
        minAllowed: Long,
        maxAllowed: Long,
        anchorNanoTime: Long,
        onReanchor: (Long) -> Unit
    ): Long {
        if (record.getTimestamp(audioTimestamp, AudioTimestamp.TIMEBASE_BOOTTIME) == AudioRecord.SUCCESS &&
            audioTimestamp.nanoTime > 0L &&
            audioTimestamp.framePosition >= 0L
        ) {
            val frameDelta = totalFramesRead - audioTimestamp.framePosition
            if (abs(frameDelta) <= rate.toLong() * 3600L) {
                val deltaNanos = (frameDelta * 1_000_000_000L) / rate
                val rawEstimate = when {
                    deltaNanos > 0L && audioTimestamp.nanoTime > Long.MAX_VALUE - deltaNanos -> maxAllowed
                    deltaNanos < 0L && audioTimestamp.nanoTime < Long.MIN_VALUE - deltaNanos -> minAllowed
                    else -> audioTimestamp.nanoTime + deltaNanos
                }
                return rawEstimate.coerceIn(minAllowed, maxAllowed)
            }
        }

        val continuousFrameNano = anchorNanoTime + (totalFramesRead * 1_000_000_000L / rate)
        return if (continuousFrameNano < minAllowed || continuousFrameNano > maxAllowed) {
            onReanchor(arrivalNanoTime - (totalFramesRead * 1_000_000_000L / rate))
            arrivalNanoTime.coerceIn(minAllowed, maxAllowed)
        } else {
            continuousFrameNano
        }
    }

    private fun reportFailure(capture: Capture, failure: AudioCaptureFailure) {
        val callback = synchronized(ownershipLock) {
            if (active !== capture || capture.stopRequested) return
            capture.stopRequested = true
            active = null
            shotDetector.reset()
            capture.callback
        }
        callback?.invoke(failure)
    }

    fun stopCapture() {
        val capture = synchronized(ownershipLock) {
            val current = active ?: return
            current.stopRequested = true
            active = null
            shotDetector.reset()
            current
        }
        capture.job?.cancel()
    }

    fun release() {
        stopCapture()
        val executor = synchronized(ownershipLock) {
            val existing = captureExecutor
            captureExecutor = null
            captureDispatcher = null
            existing
        }
        try {
            executor?.shutdown()
        } catch (_: Exception) {}
    }
}