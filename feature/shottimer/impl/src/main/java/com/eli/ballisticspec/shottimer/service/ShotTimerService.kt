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
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.ShotTimerDraftOwnership
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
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
import org.koin.core.component.KoinComponent
import java.util.UUID

class ShotTimerService : Service(), KoinComponent {

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    internal var wakeLock: PowerManager.WakeLock? = null
    private var stageJob: Job? = null

    internal val shotDetector = ShotDetector()
    private val audioCaptureManager by lazy { AudioCaptureManager(this, shotDetector) }
    private var captureOwner: Any? = null
    private var destroyed = false
    internal var snackbarManagerProvider: (() -> AppSnackbarManager)? = null
    private val snackbarManager by lazy { snackbarManagerProvider?.invoke() ?: getKoin().get<AppSnackbarManager>() }
    private val buzzerPlayer by lazy { BuzzerPlayer(this) }
    internal var shotTimerRepositoryProvider: (() -> ShotTimerRepository)? = null
    private val shotTimerRepository: ShotTimerRepository by lazy {
        shotTimerRepositoryProvider?.invoke() ?: getKoin().get()
    }
    private val draftOwnership by lazy { ShotTimerDraftOwnership.forRepository(shotTimerRepository) }
    private var currentDraftOwner: ShotTimerDraftOwnership.Owner? = null

    internal var calculateShotSplitsProvider: (() -> CalculateShotSplitsUseCase)? = null
    internal val calculateShotSplits: CalculateShotSplitsUseCase by lazy {
        calculateShotSplitsProvider?.invoke() ?: getKoin().get()
    }

    val timerState: StateFlow<TimerState>
        field = MutableStateFlow<TimerState>(TimerState.Idle)
    val liveRmsFlow = shotDetector.liveRmsFlow

    private val shotsList = java.util.concurrent.CopyOnWriteArrayList<ShotRecord>()
    @Volatile private var cachedSplitsSnapshot: List<ShotRecord> = emptyList()
    private var startBeepNanoTime = 0L
    internal var currentSessionId = UUID.randomUUID().toString()
    internal var currentParTimeMs: Long? = null
    private var currentTargetShots: Int? = null
    internal var currentDrillPreset: DrillPreset = DrillPreset.FREE_PRACTICE

    fun startSensitivityMonitoring(sensitivity: Float) {
        if (!sensitivity.isFinite()) return
        shotDetector.sensitivityThreshold = sensitivity
        if (timerState.value is TimerState.Recording || timerState.value is TimerState.Delay || timerState.value is TimerState.Beep) return
        val owner = Any().also { captureOwner = it }
        if (!startOwnedCapture(owner)) handleCaptureFailure(owner, AudioCaptureFailure.START_FAILED)
    }

    fun stopSensitivityMonitoring() {
        if (timerState.value !is TimerState.Recording &&
            timerState.value !is TimerState.Delay &&
            timerState.value !is TimerState.Beep
        ) {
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
            targetShots: Int?, drillPreset: DrillPreset
        ) = this@ShotTimerService.startTimerStage(
            delayMs, sensitivity, lockoutMs, parTimeMs, rangeEnvironment, operatingMode, targetShots, drillPreset
        )
        override fun stopTimerStage() = this@ShotTimerService.stopTimerStage()
        override fun resetTimerStage() = this@ShotTimerService.resetTimerStage()
        override fun startSensitivityMonitoring(sensitivity: Float) = this@ShotTimerService.startSensitivityMonitoring(sensitivity)
        override fun stopSensitivityMonitoring() = this@ShotTimerService.stopSensitivityMonitoring()
        fun getService(): ShotTimerService = this@ShotTimerService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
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
                if (captureOwner == null || stageJob?.isActive != true) removeForegroundNotification()
            }
            ACTION_START_STAGE -> intent?.let { handleStartStageIntent(it) }
        }
        return START_STICKY
    }

    fun startTimerStage(
        delayMs: Long, sensitivity: Float, lockoutMs: Int, parTimeMs: Long?,
        rangeEnvironment: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
        operatingMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE,
        targetShots: Int? = null, drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE
    ) {
        if (!sensitivity.isFinite() || lockoutMs < 0 || (parTimeMs != null && parTimeMs < 0L)) return
        if (destroyed) return
        val owner = Any().also { captureOwner = it }
        currentDraftOwner = draftOwnership.invalidate()
        stageJob?.cancel()
        shotsList.clear()
        cachedSplitsSnapshot = emptyList()
        startBeepNanoTime = 0L
        currentSessionId = UUID.randomUUID().toString()
        currentParTimeMs = parTimeMs
        currentTargetShots = targetShots
        currentDrillPreset = drillPreset
        try {
            acquireWakeLock()
            startForegroundServiceNotification()
            shotDetector.sensitivityThreshold = sensitivity
            shotDetector.echoLockoutMs = lockoutMs
            shotDetector.rangeEnvironment = rangeEnvironment
            shotDetector.operatingMode = operatingMode
            if (!startOwnedCapture(owner)) {
                handleCaptureFailure(owner, AudioCaptureFailure.START_FAILED)
                return
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            handleCaptureFailure(owner, AudioCaptureFailure.START_FAILED)
            return
        }
        if (destroyed || captureOwner !== owner) return

        stageJob = serviceScope.launch {
            // Standby Delay
            executeStandbyDelay(delayMs) { state -> timerState.update { state } }

            // Buzzer Sound & Start Timestamp Baseline
            timerState.update { TimerState.Beep }
            val buzzerDurationMs = 200
            val startBlankingMs = 400L

            startBeepNanoTime = SystemClock.elapsedRealtimeNanos()
            shotDetector.reset()
            shotDetector.minShotNanoTime = startBeepNanoTime + (startBlankingMs * 1_000_000L)
            shotDetector.pauseDetectionUntil(shotDetector.minShotNanoTime)

            buzzerPlayer.playStartBuzzer(buzzerDurationMs)

            val elapsedAfterBeepMs = (SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L
            val remainingBlanking = maxOf(0L, startBlankingMs - elapsedAfterBeepMs)
            if (remainingBlanking > 0) {
                delay(remainingBlanking)
            }

            shotDetector.armDetection(startBeepNanoTime + (startBlankingMs * 1_000_000L))
            timerState.update { TimerState.Recording(0L, 0, emptyList()) }
            updateNotification(0, 0L)

            // Schedule Audible Par Beep (Stop Tone)
            val parJob = if (parTimeMs != null && parTimeMs > 0) {
                launch {
                    val delayToPar = parTimeMs - ((SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L)
                    if (delayToPar > 0) {
                        delay(delayToPar)
                    }
                    if (timerState.value is TimerState.Recording) {
                        // USPSA 9.2.4 & IPSC 10.2.1: Do NOT engage temporal mic muting gate.
                        // Gunshot Friedlander gradient (Delta > 0.70) discriminates from 2.2 kHz buzzer,
                        // capturing shots during par buzzer and within the 0.30s grace window.
                        buzzerPlayer.playParBuzzer(150)
                    }
                }
            } else null

            // Live Time Ticker Coroutine
            val tickerJob = launch {
                while (true) {
                    delay(40)
                    if (timerState.value !is TimerState.Recording) break
                    val currentElapsed = (SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L
                    timerState.update {
                        TimerState.Recording(
                            elapsedMillis = currentElapsed,
                            shotCount = shotsList.size,
                            currentSplits = cachedSplitsSnapshot
                        )
                    }

                    // Steel Challenge SCSA Rule 9.4: Strict 30.00s Stage Cap
                    if (currentDrillPreset == DrillPreset.STEEL_CHALLENGE && currentElapsed >= 30_000L) {
                        launch {
                            buzzerPlayer.playParBuzzer(150)
                        }
                        stopTimerStage()
                        break
                    }
                }
            }

            // Inactivity Watchdog tracking last recorded activity with monotonic time
            var lastActivityTime = SystemClock.elapsedRealtime()

            // Collect Shot Events
            val shotCollectorJob = launch {
                shotDetector.shotEvents.collect { event ->
                    val absoluteTimeMs = (event.timestampNanos - startBeepNanoTime) / 1_000_000L
                    if (absoluteTimeMs < startBlankingMs) {
                        return@collect
                    }
                    val record = createShotRecord(
                        peakRms = event.peakRms,
                        absoluteTimeMs = absoluteTimeMs,
                        lastAbsoluteTimeMs = shotsList.lastOrNull()?.absoluteTimeMillis,
                        shotNumber = shotsList.size + 1
                    )
                    shotsList.add(record)
                    cachedSplitsSnapshot = shotsList.toList()
                    lastActivityTime = SystemClock.elapsedRealtime()
                    val currentElapsed = (SystemClock.elapsedRealtimeNanos() - startBeepNanoTime) / 1_000_000L
                    timerState.update { TimerState.Recording(currentElapsed, shotsList.size, cachedSplitsSnapshot) }
                    updateNotification(shotsList.size, absoluteTimeMs)

                    // Target Shots Auto-Stop for Fixed-Round Drills (e.g., Bill Drill = 6 shots)
                    val targetShots = currentTargetShots
                    if (targetShots != null && shotsList.size >= targetShots) {
                        launch {
                            buzzerPlayer.playCompletionBuzzer()
                        }
                        stopTimerStage()
                    }
                }
            }

            // Inactivity Watchdog (auto-stops after 3 minutes without shots)
            while (timerState.value is TimerState.Recording) {
                delay(1000)
                if (SystemClock.elapsedRealtime() - lastActivityTime > 180_000L) {
                    stopTimerStage()
                    break
                }
            }
            parJob?.cancel()
            tickerJob.cancel()
            shotCollectorJob.cancel()
        }
    }

    fun stopTimerStage() = stopTimerStage(persistDraft = true)

    private fun stopTimerStage(persistDraft: Boolean) {
        captureOwner = null
        val currentState = timerState.value
        stageJob?.cancel()
        if (persistDraft && currentState is TimerState.Stopped) {
            audioCaptureManager.stopCapture()
            releaseWakeLock()
            removeForegroundNotification()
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
                TimerState.Stopped(totalTime, stoppedShots.size, stoppedShots, isParExceeded)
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
    }

    fun resetTimerStage() {
        currentDraftOwner = draftOwnership.invalidate()
        stopTimerStage(persistDraft = false)
        startBeepNanoTime = 0L
        shotsList.clear()
        cachedSplitsSnapshot = emptyList()
        timerState.update { TimerState.Idle }
    }

    override fun onDestroy() {
        destroyed = true
        captureOwner = null
        super.onDestroy()
        serviceScope.cancel()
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
    }
}
