package com.eli.ballisticspec.shottimer.service

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.ShotTimerDraftOwnership
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.shottimer.audio.AlarmVolumeStatus
import com.eli.ballisticspec.shottimer.audio.AudioCaptureFailure
import com.eli.ballisticspec.shottimer.audio.AudioCaptureManager
import com.eli.ballisticspec.shottimer.audio.BuzzerPlayer
import com.eli.ballisticspec.shottimer.audio.ShotDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class ShotTimerService : Service() {

    private enum class CaptureRole { NONE, SENSITIVITY, STAGE }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    internal var wakeLock: PowerManager.WakeLock? = null
    private var stageJob: Job? = null
    private var completionBuzzerJob: Job? = null

    internal val shotDetector = ShotDetector()
    private val audioCaptureManager by lazy { AudioCaptureManager(this, shotDetector) }
    private var captureOwner: Any? = null
    private var captureRole = CaptureRole.NONE
    private var destroyed = false
    private fun appDependenciesOrNull(): ShotTimerServiceDependencies? =
        (application as? ShotTimerServiceDependenciesProvider)?.shotTimerServiceDependencies

    internal var snackbarManagerProvider: (() -> AppSnackbarManager)? = null
    private val snackbarManager by lazy {
        snackbarManagerProvider?.invoke()
            ?: appDependenciesOrNull()?.appSnackbarManager
            ?: error("ShotTimerService requires Application implementing ShotTimerServiceDependenciesProvider or test provider")
    }
    private val buzzerPlayer by lazy { BuzzerPlayer(this) }
    internal var shotTimerRepositoryProvider: (() -> ShotTimerRepository)? = null
    private val shotTimerRepository: ShotTimerRepository by lazy {
        shotTimerRepositoryProvider?.invoke()
            ?: appDependenciesOrNull()?.shotTimerRepository
            ?: error("ShotTimerService requires Application implementing ShotTimerServiceDependenciesProvider or test provider")
    }
    private val draftOwnership by lazy { ShotTimerDraftOwnership.forRepository(shotTimerRepository) }
    private var currentDraftOwner: ShotTimerDraftOwnership.Owner? = null

    internal var calculateShotSplitsProvider: (() -> CalculateShotSplitsUseCase)? = null
    internal val calculateShotSplits: CalculateShotSplitsUseCase by lazy {
        calculateShotSplitsProvider?.invoke()
            ?: appDependenciesOrNull()?.calculateShotSplitsUseCase
            ?: error("ShotTimerService requires Application implementing ShotTimerServiceDependenciesProvider or test provider")
    }

    val timerState: StateFlow<TimerState>
        field = MutableStateFlow<TimerState>(TimerState.Idle)
    val liveRmsFlow = shotDetector.liveRmsFlow

    private val shotsList = java.util.concurrent.CopyOnWriteArrayList<ShotRecord>()
    @Volatile private var cachedSplitsSnapshot: List<ShotRecord> = emptyList()
    private var startBeepNanoTime = 0L
    internal var currentSessionId = UUID.randomUUID().toString()
    internal var currentParTimeMs: Long? = null
    internal var currentStageTimeLimitMs: Long? = null
    private var currentTargetShots: Int? = null
    internal var currentDrillPreset: DrillPreset = DrillPreset.FREE_PRACTICE
    internal var lastNotificationUpdateMs: Long = 0L

    fun updateSensitivityThreshold(sensitivity: Float) {
        if (!sensitivity.isFinite() || destroyed) return
        shotDetector.sensitivityThreshold = sensitivity
    }

    fun startSensitivityMonitoring(sensitivity: Float) {
        if (!sensitivity.isFinite() || destroyed) return
        shotDetector.sensitivityThreshold = sensitivity
        if (captureRole == CaptureRole.STAGE ||
            timerState.value is TimerState.Recording ||
            timerState.value is TimerState.Delay ||
            timerState.value is TimerState.Beep
        ) return
        captureRole = CaptureRole.SENSITIVITY
        val owner = Any().also { captureOwner = it }
        if (!startOwnedCapture(owner)) handleCaptureFailure(owner, AudioCaptureFailure.START_FAILED)
    }

    fun stopSensitivityMonitoring() {
        if (captureRole == CaptureRole.SENSITIVITY &&
            timerState.value !is TimerState.Recording &&
            timerState.value !is TimerState.Delay &&
            timerState.value !is TimerState.Beep
        ) {
            captureRole = CaptureRole.NONE
            captureOwner = null
            audioCaptureManager.stopCapture()
        }
    }

    private fun startOwnedCapture(owner: Any): Boolean {
        audioCaptureManager.onError = { failure ->
            // Capture this owner now; a queued old failure must not adopt a later stage.
            serviceScope.launch { handleCaptureFailure(owner, failure) }
        }
        return audioCaptureManager.startCapture(serviceScope)
    }

    private fun handleCaptureFailure(owner: Any, failure: AudioCaptureFailure) {
        if (destroyed || captureOwner !== owner) return
        captureOwner = null
        captureRole = CaptureRole.NONE
        // Existing stop snapshot/draft rules retain valid shots and return to an actionable UI.
        stopTimerStage()
        snackbarManager.showMessage(when (failure) {
            AudioCaptureFailure.START_FAILED -> AppSnackbar.ShotTimer.RecordingStartFailed
            AudioCaptureFailure.INTERRUPTED -> AppSnackbar.ShotTimer.RecordingInterrupted
        })
    }

    inner class LocalBinder : Binder(), ShotTimerController {
        override val timerState: StateFlow<TimerState> get() = this@ShotTimerService.timerState
        override val liveRmsFlow: kotlinx.coroutines.flow.Flow<Float> get() = this@ShotTimerService.liveRmsFlow
        override fun startTimerStage(
            delayMs: Long, sensitivity: Float, lockoutMs: Int, parTimeMs: Long?,
            rangeEnvironment: RangeEnvironment, operatingMode: TimerOperatingMode,
            targetShots: Int?, drillPreset: DrillPreset, stageTimeLimitMs: Long?
        ) = this@ShotTimerService.startTimerStage(
            delayMs, sensitivity, lockoutMs, parTimeMs, rangeEnvironment, operatingMode, targetShots, drillPreset, stageTimeLimitMs
        )
        override fun stopTimerStage() = this@ShotTimerService.stopTimerStage()
        override fun resetTimerStage() = this@ShotTimerService.resetTimerStage()
        override fun updateSensitivityThreshold(sensitivity: Float) = this@ShotTimerService.updateSensitivityThreshold(sensitivity)
        override fun startSensitivityMonitoring(sensitivity: Float) = this@ShotTimerService.startSensitivityMonitoring(sensitivity)
        override fun stopSensitivityMonitoring() = this@ShotTimerService.stopSensitivityMonitoring()
        fun getService(): ShotTimerService = this@ShotTimerService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        serviceScope.launch { buzzerPlayer.warmUp() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopTimerStage()
            ACTION_START_FOREGROUND -> {
                // Acknowledge the started-service request even if its bound stage already failed.
                try {
                    startForegroundServiceNotification()
                } catch (_: Exception) {
                    captureOwner?.takeIf { stageJob?.isActive == true }?.let {
                        handleCaptureFailure(it, if (timerState.value is TimerState.Recording) {
                            AudioCaptureFailure.INTERRUPTED
                        } else AudioCaptureFailure.START_FAILED)
                    }
                }
                if (captureOwner == null || stageJob?.isActive != true) {
                    removeForegroundNotification()
                    stopSelf()
                }
            }
            ACTION_START_STAGE -> {
                handleStartStageIntent(intent)
                if (captureRole != CaptureRole.STAGE) {
                    try {
                        startForegroundServiceNotification()
                    } catch (_: Exception) {}
                    removeForegroundNotification()
                    stopSelf()
                }
            }
            else -> if (captureRole != CaptureRole.STAGE && stageJob?.isActive != true) {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val state = timerState.value
        if (captureRole != CaptureRole.STAGE &&
            state !is TimerState.Delay &&
            state !is TimerState.Beep &&
            state !is TimerState.Recording
        ) {
            stopSensitivityMonitoring()
            removeForegroundNotification()
            stopSelf()
        }
    }

    fun startTimerStage(
        delayMs: Long, sensitivity: Float, lockoutMs: Int, parTimeMs: Long?,
        rangeEnvironment: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
        operatingMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE,
        targetShots: Int? = null, drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE,
        stageTimeLimitMs: Long? = null
    ) {
        if (!sensitivity.isFinite() || lockoutMs < 0 ||
            (parTimeMs != null && parTimeMs < 0L) ||
            (stageTimeLimitMs != null && stageTimeLimitMs < 0L)
        ) return
        if (destroyed) return
        val normalizedParTimeMs = parTimeMs?.takeIf { it > 0L }
        val normalizedStageTimeLimitMs = stageTimeLimitMs?.takeIf { it > 0L }

        completionBuzzerJob?.cancel()
        completionBuzzerJob = null
        stageJob?.cancel()
        captureRole = CaptureRole.STAGE
        val owner = Any().also { captureOwner = it }
        currentDraftOwner = draftOwnership.invalidate()
        shotsList.clear()
        cachedSplitsSnapshot = emptyList()
        startBeepNanoTime = 0L
        lastNotificationUpdateMs = 0L
        currentSessionId = UUID.randomUUID().toString()
        currentParTimeMs = normalizedParTimeMs
        currentStageTimeLimitMs = normalizedStageTimeLimitMs
        currentTargetShots = targetShots
        currentDrillPreset = drillPreset
        // Synchronously move out of Idle/Stopped before capture setup so stopSensitivityMonitoring() cannot race.
        timerState.update { if (delayMs > 0L) TimerState.Delay(delayMs, delayMs) else TimerState.Beep }
        try {
            buzzerPlayer.requestStageAudioFocus()
            acquireWakeLock()
            startForegroundServiceNotification()
            shotDetector.sensitivityThreshold = sensitivity
            shotDetector.echoLockoutMs = lockoutMs
            shotDetector.rangeEnvironment = rangeEnvironment
            shotDetector.operatingMode = operatingMode
            if (!startOwnedCapture(owner)) {
                buzzerPlayer.abandonStageAudioFocus()
                handleCaptureFailure(owner, AudioCaptureFailure.START_FAILED)
                return
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            buzzerPlayer.abandonStageAudioFocus()
            handleCaptureFailure(owner, AudioCaptureFailure.START_FAILED)
            return
        }
        if (destroyed || captureOwner !== owner) {
            buzzerPlayer.abandonStageAudioFocus()
            return
        }

        stageJob = serviceScope.launch {
            // Standby Delay
            executeStandbyDelay(delayMs) { state -> timerState.update { state } }

            // Buzzer Sound & Start Timestamp Baseline
            timerState.update { TimerState.Beep }
            val buzzerDurationMs = 200
            val startBlankingMs = shotDetector.recommendedStartBlankingMs(rangeEnvironment)

            shotDetector.reset()
            shotDetector.freezeAmbientFloor(true)
            val preBeepNano = SystemClock.elapsedRealtimeNanos()
            val preBlankEndNano = preBeepNano + (startBlankingMs * 1_000_000L)
            shotDetector.minShotNanoTime = preBlankEndNano
            shotDetector.pauseDetectionUntil(preBlankEndNano)

            val playResult = buzzerPlayer.playStartBuzzer(buzzerDurationMs)
            startBeepNanoTime = playResult.startBeepNanoTime.takeIf { it > 0L }
                ?: SystemClock.elapsedRealtimeNanos()

            if (playResult.alarmVolumeStatus == AlarmVolumeStatus.MUTED ||
                playResult.alarmVolumeStatus == AlarmVolumeStatus.VERY_LOW
            ) {
                snackbarManager.showMessage(AppSnackbar.ShotTimer.AlarmVolumeWarning)
            }
            if (playResult.speakerRoutingRejected) {
                snackbarManager.showMessage(AppSnackbar.ShotTimer.SpeakerRoutingFallback)
            }

            val blankEndNano = startBeepNanoTime + (startBlankingMs * 1_000_000L)
            shotDetector.minShotNanoTime = blankEndNano
            shotDetector.pauseDetectionUntil(blankEndNano)

            // Inactivity Watchdog tracking last recorded activity with monotonic time
            var lastActivityTime = SystemClock.elapsedRealtime()

            // Subscribe shot collector BEFORE arming so no early post-arm shot can be missed.
            val shotCollectorJob = launch(start = CoroutineStart.UNDISPATCHED) {
                shotDetector.shotEvents.collect { event ->
                    val rawAbsoluteMs = (event.timestampNanos - startBeepNanoTime) / 1_000_000L
                    if (rawAbsoluteMs < startBlankingMs) {
                        return@collect
                    }
                    val lastMs = shotsList.lastOrNull()?.absoluteTimeMillis
                    val absoluteTimeMs = if (lastMs != null) maxOf(rawAbsoluteMs, lastMs) else rawAbsoluteMs
                    val record = createShotRecord(
                        peakRms = event.peakRms,
                        absoluteTimeMs = absoluteTimeMs,
                        lastAbsoluteTimeMs = lastMs,
                        shotNumber = shotsList.size + 1
                    )
                    shotsList.add(record)
                    cachedSplitsSnapshot = shotsList.toList()
                    lastActivityTime = SystemClock.elapsedRealtime()
                    val currentElapsed = maxOf(0L, (SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L)
                    timerState.update { TimerState.Recording(currentElapsed, shotsList.size, cachedSplitsSnapshot) }
                    updateNotification(shotsList.size, absoluteTimeMs, force = false)

                    // Target Shots Auto-Stop for Fixed-Round Drills (e.g., Bill Drill = 6 shots)
                    val targetShots = currentTargetShots
                    if (targetShots != null && shotsList.size >= targetShots) {
                        stopTimerStageAndPlayBuzzer { buzzerPlayer.playCompletionBuzzer() }
                    }
                }
            }

            val initialElapsedMs = maxOf(0L, (SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L)
            timerState.update { TimerState.Recording(initialElapsedMs, 0, emptyList()) }
            updateNotification(0, initialElapsedMs, force = true)

            val armJob = launch(start = CoroutineStart.UNDISPATCHED) {
                val elapsedAfterBeepMs = (SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L
                val remainingBlanking = maxOf(0L, startBlankingMs - elapsedAfterBeepMs)
                if (remainingBlanking > 0L) {
                    delay(remainingBlanking)
                }
                shotDetector.freezeAmbientFloor(false)
                shotDetector.armDetection(blankEndNano)
                if (shotsList.isEmpty()) {
                    lastActivityTime = SystemClock.elapsedRealtime()
                }
            }

            // Schedule Audible Par Beep (Stop Tone)
            val parJob = if (normalizedParTimeMs != null) {
                launch {
                    val delayToPar = normalizedParTimeMs - ((SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L)
                    if (delayToPar > 0) {
                        delay(delayToPar)
                    }
                    if (timerState.value is TimerState.Recording) {
                        // USPSA 9.2.4 & IPSC 10.2.1: Do NOT engage temporal mic muting gate.
                        buzzerPlayer.playParBuzzer(150)
                    }
                }
            } else null

            // Live Time Ticker & Optional Drill Time Cap Watchdog
            val tickerJob = launch {
                while (true) {
                    delay(40)
                    if (timerState.value !is TimerState.Recording) break
                    val currentElapsed = maxOf(0L, (SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L)
                    timerState.update {
                        TimerState.Recording(
                            elapsedMillis = currentElapsed,
                            shotCount = shotsList.size,
                            currentSplits = cachedSplitsSnapshot
                        )
                    }

                    if (normalizedStageTimeLimitMs != null && currentElapsed >= normalizedStageTimeLimitMs) {
                        stopTimerStageAndPlayBuzzer { buzzerPlayer.playParBuzzer(150) }
                        break
                    }
                }
            }

            // Wait until acoustic arming finishes before starting the 180s inactivity window.
            armJob.join()
            while (timerState.value is TimerState.Recording) {
                delay(1000)
                if (SystemClock.elapsedRealtime() - lastActivityTime > 180_000L) {
                    stopTimerStage()
                    break
                }
            }
            armJob.cancel()
            parJob?.cancel()
            tickerJob.cancel()
            shotCollectorJob.cancel()
        }
    }

    private fun stopTimerStageAndPlayBuzzer(play: suspend () -> Unit) {
        stopTimerStage(persistDraft = true, stopServiceImmediately = false)
        if (destroyed) return
        completionBuzzerJob?.cancel()
        completionBuzzerJob = serviceScope.launch {
            try {
                play()
            } finally {
                if (captureRole == CaptureRole.NONE && !destroyed) {
                    stopSelf()
                }
            }
        }
    }

    fun stopTimerStage() = stopTimerStage(persistDraft = true, stopServiceImmediately = true)

    private fun stopTimerStage(persistDraft: Boolean, stopServiceImmediately: Boolean = true) {
        captureRole = CaptureRole.NONE
        captureOwner = null
        val currentState = timerState.value
        stageJob?.cancel()
        shotDetector.freezeAmbientFloor(false)
        buzzerPlayer.abandonStageAudioFocus()
        if (persistDraft && currentState is TimerState.Stopped) {
            audioCaptureManager.stopCapture()
            releaseWakeLock()
            removeForegroundNotification()
            if (stopServiceImmediately) stopSelf()
            return
        }
        audioCaptureManager.stopCapture()
        releaseWakeLock()

        if (currentState is TimerState.Delay || currentState is TimerState.Beep || (shotsList.isEmpty() && startBeepNanoTime == 0L)) {
            // Aborted before the start buzzer sounded: drill never began, return to Idle (0.00)
            shotsList.clear()
            cachedSplitsSnapshot = emptyList()
            startBeepNanoTime = 0L
            timerState.update { TimerState.Idle }
        } else {
            val stoppedShots = shotsList.toList()
            cachedSplitsSnapshot = stoppedShots
            val lastShotTime = stoppedShots.lastOrNull()?.absoluteTimeMillis
            val elapsedFallback = if (startBeepNanoTime > 0) {
                (SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L
            } else 0L
            val totalTime = lastShotTime ?: maxOf(0L, elapsedFallback)
            val parLimitMs = currentParTimeMs
            val isParExceeded = parLimitMs != null && totalTime > parLimitMs
            timerState.update {
                TimerState.Stopped(
                    totalTimeMillis = totalTime,
                    shotCount = stoppedShots.size,
                    splits = stoppedShots,
                    isParExceeded = isParExceeded,
                    parTimeMillis = parLimitMs,
                    stageTimeLimitMillis = currentStageTimeLimitMs,
                    drillPreset = currentDrillPreset,
                    operatingMode = shotDetector.operatingMode,
                    rangeEnvironment = shotDetector.rangeEnvironment,
                    sensitivityThreshold = shotDetector.sensitivityThreshold,
                    echoLockoutMs = shotDetector.echoLockoutMs
                )
            }

            // Auto-persist draft to Room DB so splits are never lost on process termination or background kill
            if (persistDraft && stoppedShots.isNotEmpty()) {
                val owner = currentDraftOwner ?: draftOwnership.currentOwner()
                val draftSession = buildDraftSession(stoppedShots, totalTime)
                serviceScope.launch(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) {
                    SaveShotTimerDraftUseCase(shotTimerRepository).saveOwned(owner, draftSession)
                }
            }
        }

        removeForegroundNotification()
        if (stopServiceImmediately) stopSelf()
    }

    fun resetTimerStage() {
        completionBuzzerJob?.cancel()
        completionBuzzerJob = null
        currentDraftOwner = draftOwnership.invalidate()
        stopTimerStage(persistDraft = false, stopServiceImmediately = true)
        startBeepNanoTime = 0L
        shotsList.clear()
        cachedSplitsSnapshot = emptyList()
        timerState.update { TimerState.Idle }
    }

    override fun onDestroy() {
        destroyed = true
        captureRole = CaptureRole.NONE
        captureOwner = null
        completionBuzzerJob?.cancel()
        completionBuzzerJob = null
        super.onDestroy()
        serviceScope.cancel()
        buzzerPlayer.release()
        audioCaptureManager.release()
        releaseWakeLock()
        removeForegroundNotification()
    }

    companion object {
        const val CHANNEL_ID = "shot_timer_service_channel"
        const val NOTIFICATION_ID = 2001
        const val ACTION_STOP = "com.eli.ballisticspec.ACTION_STOP_SHOT_TIMER"
        const val ACTION_START_FOREGROUND = "com.eli.ballisticspec.ACTION_START_SHOT_TIMER_FOREGROUND"
        const val ACTION_START_STAGE = "com.eli.ballisticspec.ACTION_START_SHOT_TIMER_STAGE"

        const val EXTRA_DELAY_MS = "extra_delay_ms"
        const val EXTRA_SENSITIVITY = "extra_sensitivity"
        const val EXTRA_LOCKOUT_MS = "extra_lockout_ms"
        const val EXTRA_PAR_TIME_MS = "extra_par_time_ms"
        const val EXTRA_RANGE_ENV = "extra_range_env"
        const val EXTRA_OPERATING_MODE = "extra_operating_mode"
        const val EXTRA_TARGET_SHOTS = "extra_target_shots"
        const val EXTRA_DRILL_PRESET = "extra_drill_preset"
        const val EXTRA_STAGE_TIME_LIMIT_MS = "extra_stage_time_limit_ms"
    }
}
