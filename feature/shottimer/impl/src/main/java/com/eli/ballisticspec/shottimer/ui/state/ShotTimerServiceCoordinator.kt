package com.eli.ballisticspec.shottimer.ui.state

import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServiceBridgeState(
    val timerState: TimerState = TimerState.Idle
)

/**
 * Tier 1 Sub-StateHolder acting as a pure bridge between the [ShotTimerController]
 * IPC interface and the presentation layer ViewModel.
 */
class ShotTimerServiceCoordinator {
    var timerController: ShotTimerController? = null
        private set

    val serviceState: StateFlow<ServiceBridgeState>
        field = MutableStateFlow(ServiceBridgeState())

    val liveRmsFlow: StateFlow<Float>
        field = MutableStateFlow(0.0f)

    private var stateCollectionJob: Job? = null
    private var rmsCollectionJob: Job? = null
    private var hasRestoredDraft = false
    private var controllerObservedNonIdle = false

    /**
     * Dedicated reactive stream for shot splits, isolated from high-frequency (25Hz) elapsed-time ticks.
     */
    val splitsFlow: Flow<List<ShotRecord>> = serviceState
        .map { bridge ->
            when (val state = bridge.timerState) {
                is TimerState.Recording -> state.currentSplits
                is TimerState.Stopped -> state.splits
                else -> emptyList()
            }
        }
        .distinctUntilChanged()

    fun bindController(controller: ShotTimerController, scope: CoroutineScope) {
        timerController = controller
        stateCollectionJob?.cancel()
        rmsCollectionJob?.cancel()
        controllerObservedNonIdle = false

        stateCollectionJob = scope.launch {
            controller.timerState.collect { state ->
                if (state is TimerState.Idle &&
                    hasRestoredDraft &&
                    !controllerObservedNonIdle &&
                    serviceState.value.timerState is TimerState.Stopped
                ) {
                    return@collect
                }
                if (state !is TimerState.Idle) {
                    controllerObservedNonIdle = true
                    hasRestoredDraft = false
                }
                serviceState.update { it.copy(timerState = state) }
            }
        }
        rmsCollectionJob = scope.launch {
            controller.liveRmsFlow.collect { rms ->
                liveRmsFlow.update { rms }
            }
        }
    }

    fun restoreTimerState(restoredState: TimerState) {
        hasRestoredDraft = restoredState is TimerState.Stopped
        serviceState.update { it.copy(timerState = restoredState) }
    }

    fun unbindController() {
        stateCollectionJob?.cancel()
        rmsCollectionJob?.cancel()
        stateCollectionJob = null
        rmsCollectionJob = null
        timerController = null
        liveRmsFlow.update { 0.0f }
    }

    fun startTimerStage(
        delayMs: Long,
        sensitivity: Float,
        lockoutMs: Int,
        parTimeMs: Long?,
        rangeEnvironment: RangeEnvironment,
        operatingMode: TimerOperatingMode,
        targetShots: Int? = null,
        drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE,
        stageTimeLimitMs: Long? = null
    ) {
        hasRestoredDraft = false
        timerController?.startTimerStage(
            delayMs = delayMs,
            sensitivity = sensitivity,
            lockoutMs = lockoutMs,
            parTimeMs = parTimeMs,
            rangeEnvironment = rangeEnvironment,
            operatingMode = operatingMode,
            targetShots = targetShots,
            drillPreset = drillPreset,
            stageTimeLimitMs = stageTimeLimitMs
        )
    }

    fun stopTimerStage() {
        timerController?.stopTimerStage()
        timerController?.let { controller -> serviceState.update { it.copy(timerState = controller.timerState.value) } }
    }

    fun resetTimerState() {
        hasRestoredDraft = false
        timerController?.resetTimerStage()
        serviceState.update { it.copy(timerState = TimerState.Idle) }
    }

    fun updateSensitivityThreshold(sensitivity: Float) {
        timerController?.updateSensitivityThreshold(sensitivity)
    }

    fun startSensitivityMonitoring(sensitivity: Float) {
        timerController?.startSensitivityMonitoring(sensitivity)
    }

    fun stopSensitivityMonitoring() {
        timerController?.stopSensitivityMonitoring()
    }
}
