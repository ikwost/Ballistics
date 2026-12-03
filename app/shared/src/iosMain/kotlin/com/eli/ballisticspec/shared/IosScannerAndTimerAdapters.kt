package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.domain.geometry.PerspectiveQuadMath
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import com.eli.ballisticspec.shottimer.audio.ShotDetectionEvent
import com.eli.ballisticspec.shottimer.audio.ShotDetector
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import platform.Foundation.NSUUID
import kotlin.math.sqrt
import kotlin.time.TimeSource

/**
 * Push-bridged iOS [DocumentScannerEngine] backed by Swift `CoreImage` (`CIPerspectiveCorrection`)
 * + `VisionKit` (`VNDocumentCameraViewController`) in `BallisticSpecSharedBridge`.
 * Validates ordered strictly-convex quad invariants in shared KMP before invoking the Apple warp driver.
 */
class IosVisionKitDocumentScannerEngine : DocumentScannerEngine {
    var onCropImage: (
        (
            sourceImageUri: String,
            tlX: Float,
            tlY: Float,
            trX: Float,
            trY: Float,
            brX: Float,
            brY: Float,
            blX: Float,
            blY: Float,
            canvasWidth: Float,
            canvasHeight: Float,
            imageRotationDegrees: Float,
            applyMagicColor: Boolean,
        ) -> String?
    )? = null

    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float,
        applyMagicColor: Boolean,
    ): String {
        require(sourceImageUri.isNotBlank()) { "Source image URI cannot be blank" }
        require(canvasWidth.isFinite() && canvasWidth > 0f) { "Canvas width must be finite and positive" }
        require(canvasHeight.isFinite() && canvasHeight > 0f) { "Canvas height must be finite and positive" }
        PerspectiveQuadMath.requireOrderedConvexQuad(quad)

        val driver = onCropImage
            ?: throw IllegalStateException("VisionKit/CoreImage crop driver is not attached")
        val croppedUri = driver(
            sourceImageUri,
            quad.topLeft.x,
            quad.topLeft.y,
            quad.topRight.x,
            quad.topRight.y,
            quad.bottomRight.x,
            quad.bottomRight.y,
            quad.bottomLeft.x,
            quad.bottomLeft.y,
            canvasWidth,
            canvasHeight,
            imageRotationDegrees,
            applyMagicColor,
        )
        if (croppedUri.isNullOrBlank()) {
            throw IllegalStateException("CoreImage perspective warp returned empty output")
        }
        return croppedUri
    }
}

/**
 * iOS [ShotTimerController] driving the shared [ShotDetector] DSP engine (`:feature:shottimer:domain`)
 * from Apple `AVAudioEngine` / `AVAudioSession` PCM buffers in `BallisticSpecSharedBridge`.
 */
class IosAvAudioShotTimerController : ShotTimerController {
    private val monotonicOrigin = TimeSource.Monotonic.markNow()
    private val detector = ShotDetector()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _timerState = MutableStateFlow<TimerState>(TimerState.Idle)
    override val timerState: StateFlow<TimerState> = _timerState.asStateFlow()
    private val _liveRms = MutableStateFlow(0f)
    override val liveRmsFlow: Flow<Float> = _liveRms.asStateFlow()

    var onStartAudioCapture: (() -> Unit)? = null
    var onStopAudioCapture: (() -> Unit)? = null
    var onPlayBuzzer: (() -> Unit)? = null
    var nowNanosProvider: (() -> Long)? = null

    private var stageJob: Job? = null
    private var collectorJob: Job? = null
    private var activeSessionId: String = ""
    private var activeParMs: Long? = null
    private var activeLimitMs: Long? = null
    private var activeEnv: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST
    private var activeMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE
    private var activePreset: DrillPreset = DrillPreset.FREE_PRACTICE
    private var activeTargetShots: Int? = null
    private var activeSensitivity: Float = 0.80f
    private var activeLockoutMs: Int = 100
    private var beepNanoTime: Long = 0L
    private var lastShotRelNs: Long = 0L
    private val recordedShots = mutableListOf<ShotRecord>()

    private fun currentNanos(): Long =
        nowNanosProvider?.invoke() ?: monotonicOrigin.elapsedNow().inWholeNanoseconds

    override fun startTimerStage(
        delayMs: Long,
        sensitivity: Float,
        lockoutMs: Int,
        parTimeMs: Long?,
        rangeEnvironment: RangeEnvironment,
        operatingMode: TimerOperatingMode,
        targetShots: Int?,
        drillPreset: DrillPreset,
        stageTimeLimitMs: Long?,
    ) {
        stopInternal(emitStopped = false)

        activeSessionId = NSUUID().UUIDString
        activeSensitivity = if (sensitivity.isFinite()) sensitivity.coerceIn(0.05f, 1.0f) else 0.80f
        activeLockoutMs = lockoutMs.coerceAtLeast(0)
        activeParMs = parTimeMs?.takeIf { it > 0L }
        activeLimitMs = stageTimeLimitMs?.takeIf { it > 0L }
        activeEnv = rangeEnvironment
        activeMode = operatingMode
        activePreset = drillPreset
        activeTargetShots = targetShots?.takeIf { it > 0 }
        lastShotRelNs = 0L
        recordedShots.clear()

        detector.reset()
        detector.sensitivityThreshold = activeSensitivity
        detector.echoLockoutMs = activeLockoutMs
        detector.rangeEnvironment = activeEnv
        detector.operatingMode = activeMode

        val safeDelayMs = delayMs.coerceAtLeast(0L)
        stageJob = scope.launch {
            if (safeDelayMs > 0L) {
                var remaining = safeDelayMs
                while (remaining > 0L) {
                    _timerState.value = TimerState.Delay(remainingMs = remaining, totalDelayMs = safeDelayMs)
                    val step = minOf(50L, remaining)
                    delay(step)
                    remaining -= step
                }
            }

            _timerState.value = TimerState.Beep
            val startNs = currentNanos()
            beepNanoTime = startNs
            val blankNs = detector.recommendedStartBlankingMs(activeEnv) * 1_000_000L
            detector.armDetection(startNs + blankNs)
            onPlayBuzzer?.invoke()
            onStartAudioCapture?.invoke()

            _timerState.value = TimerState.Recording(
                elapsedMillis = 0L,
                shotCount = 0,
                currentSplits = emptyList(),
            )

            collectorJob = launch {
                detector.shotEvents.collect { event ->
                    handleShotDetected(event)
                }
            }

            while (true) {
                delay(40L)
                val elapsedMs = ((currentNanos() - beepNanoTime) / 1_000_000L).coerceAtLeast(0L)
                val limit = activeLimitMs
                if (limit != null && elapsedMs >= limit) {
                    finalizeRecording(elapsedMs)
                    break
                }
                val current = _timerState.value
                if (current is TimerState.Recording) {
                    _timerState.value = current.copy(elapsedMillis = elapsedMs)
                } else {
                    break
                }
            }
        }
    }

    override fun stopTimerStage() {
        val current = _timerState.value
        val emitStopped = current is TimerState.Recording || current is TimerState.Beep
        stopInternal(emitStopped = emitStopped)
        if (!emitStopped) {
            _timerState.value = TimerState.Idle
        }
    }

    override fun resetTimerStage() {
        stopInternal(emitStopped = false)
        recordedShots.clear()
        _liveRms.value = 0f
        _timerState.value = TimerState.Idle
    }

    override fun updateSensitivityThreshold(sensitivity: Float) {
        if (sensitivity.isFinite()) {
            activeSensitivity = sensitivity.coerceIn(0.05f, 1.0f)
            detector.sensitivityThreshold = activeSensitivity
        }
    }

    override fun startSensitivityMonitoring(sensitivity: Float) {
        updateSensitivityThreshold(sensitivity)
        detector.reset()
        detector.sensitivityThreshold = activeSensitivity
        detector.armDetection(currentNanos())
        onStartAudioCapture?.invoke()
    }

    override fun stopSensitivityMonitoring() {
        detector.reset()
        _liveRms.value = 0f
        onStopAudioCapture?.invoke()
    }

    /** Allocates a Kotlin [FloatArray] buffer for zero-boxing audio tap delivery from Swift. */
    fun allocatePcmBuffer(size: Int): FloatArray = FloatArray(size.coerceAtLeast(0))

    /** Entry point for Apple `AVAudioEngine` input tap (and synthetic tests) into shared [ShotDetector]. */
    fun feedPcmChunk(
        samples: FloatArray,
        frameCount: Int,
        sampleRate: Int,
        timestampNanos: Long = currentNanos(),
    ) {
        if (frameCount <= 0 || sampleRate <= 0) return
        val boundedCount = minOf(frameCount, samples.size)
        _liveRms.value = computeRms(samples, boundedCount)
        detector.processChunk(samples, boundedCount, timestampNanos, sampleRate)
    }

    /** Swift-friendly list entry point for hermetic tests feeding synthetic acoustic waveforms. */
    fun feedPcmSamples(
        samples: List<Float>,
        sampleRate: Int,
        timestampNanos: Long = currentNanos(),
    ) {
        if (samples.isEmpty() || sampleRate <= 0) return
        val array = FloatArray(samples.size) { index -> samples[index] }
        _liveRms.value = computeRms(array, array.size)
        detector.processChunk(array, array.size, timestampNanos, sampleRate)
    }

    private fun computeRms(samples: FloatArray, count: Int): Float {
        if (count <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until count) {
            val s = samples[i].toDouble()
            if (s.isFinite()) sumSq += s * s
        }
        return sqrt(sumSq / count.toDouble()).toFloat()
    }

    fun close() {
        stopInternal(emitStopped = false)
        scope.cancel()
    }

    private fun handleShotDetected(event: ShotDetectionEvent) {
        if (_timerState.value !is TimerState.Recording) return
        val relNs = (event.timestampNanos - beepNanoTime).coerceAtLeast(0L)
        val absMs = relNs / 1_000_000L
        val splitNs = if (recordedShots.isEmpty()) relNs else (relNs - lastShotRelNs).coerceAtLeast(0L)
        val splitMs = splitNs / 1_000_000L
        lastShotRelNs = relNs

        val par = activeParMs
        val deltaPar = par?.let { absMs - it }
        val isLate = deltaPar != null && deltaPar > 300L
        val shot = ShotRecord(
            id = NSUUID().UUIDString,
            sessionId = activeSessionId,
            shotNumber = recordedShots.size + 1,
            splitTimeMillis = splitMs,
            absoluteTimeMillis = absMs,
            peakRms = event.peakRms,
            isLate = isLate,
            deltaToParMillis = deltaPar,
        )
        recordedShots.add(shot)
        val snapshotSplits = recordedShots.toList()
        val elapsedMs = maxOf(absMs, ((currentNanos() - beepNanoTime) / 1_000_000L).coerceAtLeast(0L))

        val targetShots = activeTargetShots
        if (targetShots != null && snapshotSplits.size >= targetShots) {
            finalizeRecording(elapsedMs)
        } else {
            _timerState.value = TimerState.Recording(
                elapsedMillis = elapsedMs,
                shotCount = snapshotSplits.size,
                currentSplits = snapshotSplits,
            )
        }
    }

    private fun finalizeRecording(elapsedMs: Long) {
        collectorJob?.cancel()
        collectorJob = null
        stageJob?.cancel()
        stageJob = null
        detector.reset()
        _liveRms.value = 0f
        onStopAudioCapture?.invoke()

        val finalSplits = recordedShots.toList()
        val finalElapsed = maxOf(elapsedMs, finalSplits.lastOrNull()?.absoluteTimeMillis ?: 0L)
        val parExceeded = activeParMs?.let { par -> finalElapsed > par + 300L } ?: false
        _timerState.value = TimerState.Stopped(
            totalTimeMillis = finalElapsed,
            shotCount = finalSplits.size,
            splits = finalSplits,
            isParExceeded = parExceeded,
            parTimeMillis = activeParMs,
            stageTimeLimitMillis = activeLimitMs,
            drillPreset = activePreset,
            operatingMode = activeMode,
            rangeEnvironment = activeEnv,
            sensitivityThreshold = activeSensitivity,
            echoLockoutMs = activeLockoutMs,
        )
    }

    private fun stopInternal(emitStopped: Boolean) {
        val elapsedMs = if (beepNanoTime > 0L) {
            ((currentNanos() - beepNanoTime) / 1_000_000L).coerceAtLeast(0L)
        } else {
            0L
        }
        if (emitStopped) {
            finalizeRecording(elapsedMs)
            return
        }
        collectorJob?.cancel()
        collectorJob = null
        stageJob?.cancel()
        stageJob = null
        detector.reset()
        _liveRms.value = 0f
        onStopAudioCapture?.invoke()
    }
}
