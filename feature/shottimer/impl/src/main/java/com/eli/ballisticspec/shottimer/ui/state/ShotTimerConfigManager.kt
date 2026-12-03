package com.eli.ballisticspec.shottimer.ui.state

import androidx.lifecycle.SavedStateHandle
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.ui.serializedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

typealias DrillTimingMode = com.eli.ballisticspec.shottimer.domain.DrillTimingMode
typealias ShotTimerConfig = com.eli.ballisticspec.shottimer.domain.ShotTimerConfig

class ShotTimerConfigManager(
    savedStateHandle: SavedStateHandle
) {
    var config: ShotTimerConfig by savedStateHandle.serializedState("shot_timer_config") {
        ShotTimerConfig()
    }
        private set

    init {
        val restored = config
        val normalized = restored.normalized()
        if (normalized != restored) config = normalized
    }

    val configFlow: StateFlow<ShotTimerConfig>
        field = MutableStateFlow(config)

    private inline fun updateConfig(crossinline block: (ShotTimerConfig) -> ShotTimerConfig) {
        configFlow.update { current ->
            val updated = block(current)
            if (updated !== current) {
                config = updated
            }
            updated
        }
    }

    fun setDelayMode(mode: StartDelayMode) = updateConfig { it.withDelayMode(mode) }

    fun setSensitivity(threshold: Float) = updateConfig { it.withSensitivity(threshold) }

    fun setLockout(lockoutMs: Int) = updateConfig { it.withLockout(lockoutMs) }

    fun setParTime(parTimeMs: Long?) = updateConfig { it.withParTime(parTimeMs) }

    fun setStageTimeLimit(limitMs: Long?) = updateConfig { it.withStageTimeLimit(limitMs) }

    fun setDrillTiming(
        mode: DrillTimingMode,
        parTimeMs: Long? = null,
        stageTimeLimitMs: Long? = null
    ) = updateConfig { it.withDrillTiming(mode, parTimeMs, stageTimeLimitMs) }

    fun setRangeEnvironment(env: RangeEnvironment) = updateConfig { it.withRangeEnvironment(env) }

    fun setOperatingMode(mode: TimerOperatingMode) = updateConfig { it.withOperatingMode(mode) }

    fun setDrillPreset(preset: DrillPreset) = updateConfig { it.withDrillPreset(preset) }

    fun setGunTypePreset(preset: GunTypePreset) = updateConfig { it.withGunTypePreset(preset) }

    fun setCustomRifle(name: String, caliber: String) =
        updateConfig { it.withCustomRifle(name, caliber) }

    fun clearRifleSelection() = updateConfig { it.withClearedRifleSelection() }
}
