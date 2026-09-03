package com.eli.testai.shottimer.service

import com.eli.testai.core.model.DrillPreset
import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.TimerOperatingMode
import com.eli.testai.core.model.TimerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Pure Kotlin controller interface representing the capabilities of the acoustic Shot Timer engine.
 * Decouples Android [android.app.Service] framework lifecycle from ViewModels and StateHolders.
 */
interface ShotTimerController {
    val timerState: StateFlow<TimerState>
    val liveRmsFlow: Flow<Float>

    fun startTimerStage(
        delayMs: Long,
        sensitivity: Float,
        lockoutMs: Int,
        parTimeMs: Long?,
        rangeEnvironment: RangeEnvironment,
        operatingMode: TimerOperatingMode,
        targetShots: Int? = null,
        drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE
    )

    fun stopTimerStage()
    fun resetTimerStage()
    fun startSensitivityMonitoring(sensitivity: Float)
    fun stopSensitivityMonitoring()
}
