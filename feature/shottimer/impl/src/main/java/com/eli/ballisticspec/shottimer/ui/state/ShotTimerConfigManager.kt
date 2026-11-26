package com.eli.ballisticspec.shottimer.ui.state

import androidx.lifecycle.SavedStateHandle
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.ui.mapper.displayName
import com.eli.ballisticspec.core.ui.serializedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable

@Serializable
enum class DrillTimingMode {
    PRESET_DEFAULT,
    CUSTOM
}

@Serializable
data class ShotTimerConfig(
    val delayMode: StartDelayMode = StartDelayMode.RANDOM_1_3S,
    val sensitivityThreshold: Float = 0.80f,
    val echoLockoutMs: Int = 100,
    val parTimeMillis: Long? = null,
    val stageTimeLimitMillis: Long? = null,
    val timingMode: DrillTimingMode = DrillTimingMode.PRESET_DEFAULT,
    val rangeEnvironment: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
    val operatingMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE,
    val drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE,
    val customRifleName: String? = null,
    val customCaliberName: String? = null
)

class ShotTimerConfigManager(
    savedStateHandle: SavedStateHandle
) {
    var config: ShotTimerConfig by savedStateHandle.serializedState("shot_timer_config") {
        ShotTimerConfig()
    }
        private set

    init {
        val restored = config
        val defaults = ShotTimerConfig()
        val normalized = restored.copy(
            sensitivityThreshold = restored.sensitivityThreshold.takeIf { it.isFinite() }
                ?: defaults.sensitivityThreshold,
            echoLockoutMs = restored.echoLockoutMs.takeIf { it >= 0 } ?: defaults.echoLockoutMs,
            parTimeMillis = restored.parTimeMillis?.takeIf { it > 0L },
            stageTimeLimitMillis = restored.stageTimeLimitMillis?.takeIf { it > 0L }
        )
        if (normalized != restored) config = normalized
    }

    val configFlow: StateFlow<ShotTimerConfig>
        field = MutableStateFlow(config)

    private inline fun updateConfig(crossinline block: (ShotTimerConfig) -> ShotTimerConfig) {
        configFlow.update { current ->
            val updated = block(current)
            config = updated
            updated
        }
    }

    fun setDelayMode(mode: StartDelayMode) = updateConfig { it.copy(delayMode = mode) }

    fun setSensitivity(threshold: Float) {
        if (!threshold.isFinite()) return
        updateConfig { it.copy(sensitivityThreshold = threshold) }
    }

    fun setLockout(lockoutMs: Int) {
        if (lockoutMs < 0) return
        updateConfig { it.copy(echoLockoutMs = lockoutMs) }
    }

    fun setParTime(parTimeMs: Long?) {
        if (parTimeMs != null && parTimeMs < 0L) return
        updateConfig {
            it.copy(
                parTimeMillis = parTimeMs?.takeIf { ms -> ms > 0L },
                timingMode = DrillTimingMode.CUSTOM
            )
        }
    }

    fun setStageTimeLimit(limitMs: Long?) {
        if (limitMs != null && limitMs < 0L) return
        updateConfig {
            it.copy(
                stageTimeLimitMillis = limitMs?.takeIf { ms -> ms > 0L },
                timingMode = DrillTimingMode.CUSTOM
            )
        }
    }

    fun setDrillTiming(
        mode: DrillTimingMode,
        parTimeMs: Long? = null,
        stageTimeLimitMs: Long? = null
    ) {
        if (mode == DrillTimingMode.CUSTOM) {
            if ((parTimeMs != null && parTimeMs < 0L) || (stageTimeLimitMs != null && stageTimeLimitMs < 0L)) return
        }
        updateConfig { current ->
            when (mode) {
                DrillTimingMode.PRESET_DEFAULT -> current.copy(
                    timingMode = DrillTimingMode.PRESET_DEFAULT,
                    parTimeMillis = current.drillPreset.defaultParMs,
                    stageTimeLimitMillis = current.drillPreset.defaultStageTimeLimitMs
                )
                DrillTimingMode.CUSTOM -> current.copy(
                    timingMode = DrillTimingMode.CUSTOM,
                    parTimeMillis = parTimeMs?.takeIf { ms -> ms > 0L },
                    stageTimeLimitMillis = stageTimeLimitMs?.takeIf { ms -> ms > 0L }
                )
            }
        }
    }

    fun setRangeEnvironment(env: RangeEnvironment) = updateConfig { it.copy(rangeEnvironment = env) }

    fun setOperatingMode(mode: TimerOperatingMode) = updateConfig { it.copy(operatingMode = mode) }

    fun setDrillPreset(preset: DrillPreset) = updateConfig {
        if (preset == DrillPreset.CUSTOM) {
            it.copy(
                drillPreset = preset,
                timingMode = DrillTimingMode.CUSTOM
            )
        } else {
            it.copy(
                drillPreset = preset,
                parTimeMillis = preset.defaultParMs,
                stageTimeLimitMillis = preset.defaultStageTimeLimitMs,
                timingMode = DrillTimingMode.PRESET_DEFAULT
            )
        }
    }

    fun setGunTypePreset(preset: GunTypePreset) = updateConfig {
        val presetName = when (preset) {
            GunTypePreset.AR15 -> "AR-15 / M4"
            GunTypePreset.AR10 -> "AR-10 / SR-25"
            GunTypePreset.BOLT_ACTION -> "Bolt-Action Precision"
            GunTypePreset.AK47 -> "AK-47 / AKM"
            GunTypePreset.HANDGUN -> "Handgun / Pistol"
            GunTypePreset.HANDGUN_RMR -> "Handgun + RDS"
            GunTypePreset.PCC -> "Pistol Caliber Carbine"
            GunTypePreset.RIMFIRE -> "Rimfire .22 LR"
            GunTypePreset.SHOTGUN_SLUG -> "Shotgun"
        }
        it.copy(
            customRifleName = presetName,
            customCaliberName = preset.defaultCaliber.displayName
        )
    }

    fun setCustomRifle(name: String, caliber: String) = updateConfig {
        it.copy(
            customRifleName = name.trim().ifBlank { "Custom Firearm" },
            customCaliberName = caliber.trim().ifBlank { null }
        )
    }

    fun clearRifleSelection() = updateConfig {
        it.copy(customRifleName = null, customCaliberName = null)
    }
}
