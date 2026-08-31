package com.eli.testai.shottimer.ui.state

import com.eli.testai.core.model.TimerState
import com.eli.testai.shottimer.service.ShotTimerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class ServiceBridgeState(
    val timerState: TimerState = TimerState.Idle,
    val liveRms: Float = 0.0f
)

class ShotTimerServiceCoordinator {
    var timerService: ShotTimerService? = null
        private set

    val serviceState: StateFlow<ServiceBridgeState>
        field = MutableStateFlow(ServiceBridgeState())

    private var stateCollectionJob: Job? = null
    private var rmsCollectionJob: Job? = null

    fun bindService(service: ShotTimerService, scope: CoroutineScope) {
        timerService = service
        stateCollectionJob?.cancel()
        rmsCollectionJob?.cancel()

        stateCollectionJob = scope.launch {
            service.timerState.collect { state ->
                serviceState.value = serviceState.value.copy(timerState = state)
            }
        }
        rmsCollectionJob = scope.launch {
            service.liveRmsFlow.collect { rms ->
                serviceState.value = serviceState.value.copy(liveRms = rms)
            }
        }
    }

    fun unbindService() {
        stateCollectionJob?.cancel()
        rmsCollectionJob?.cancel()
        stateCollectionJob = null
        rmsCollectionJob = null
        timerService = null
    }

    fun resetTimerState() {
        timerService?.resetTimerStage()
        serviceState.value = serviceState.value.copy(timerState = TimerState.Idle)
    }
}
