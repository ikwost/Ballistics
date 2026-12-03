package com.eli.ballisticspec.shottimer.domain

import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlinx.serialization.Serializable

/**
 * Controls whether the shot timer stage uses the selected drill preset's built-in par/limit values
 * or user-customized timing bounds.
 */
@Serializable
enum class DrillTimingMode {
    PRESET_DEFAULT,
    CUSTOM
}

/**
 * Immutable, serializable shot timer stage configuration and pure state-transition contract
 * shared across Android coordinators and iOS TCA `@Reducer` features.
 */
@Serializable
data class ShotTimerConfig(
    val delayMode: StartDelayMode = StartDelayMode.RANDOM_1_3S,
    val sensitivityThreshold: Float = DEFAULT_SENSITIVITY_THRESHOLD,
    val echoLockoutMs: Int = DEFAULT_ECHO_LOCKOUT_MS,
    val parTimeMillis: Long? = null,
    val stageTimeLimitMillis: Long? = null,
    val timingMode: DrillTimingMode = DrillTimingMode.PRESET_DEFAULT,
    val rangeEnvironment: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
    val operatingMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE,
    val drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE,
    val customRifleName: String? = null,
    val customCaliberName: String? = null
) {
    val hasTimingConflict: Boolean
        get() = timingMode == DrillTimingMode.CUSTOM &&
            hasDrillTimingConflict(parTimeMillis, stageTimeLimitMillis)

    /**
     * Normalizes restored config values after process-death or JSON deserialization:
     * non-finite sensitivity falls back to [DEFAULT_SENSITIVITY_THRESHOLD], negative lockout
     * falls back to [DEFAULT_ECHO_LOCKOUT_MS], and non-positive par/limit values coerce to `null`.
     */
    fun normalized(): ShotTimerConfig {
        val normalizedSensitivity = sensitivityThreshold.takeIf { it.isFinite() }
            ?: DEFAULT_SENSITIVITY_THRESHOLD
        val normalizedLockout = echoLockoutMs.takeIf { it >= 0 } ?: DEFAULT_ECHO_LOCKOUT_MS
        val normalizedPar = parTimeMillis?.takeIf { it > 0L }
        val normalizedLimit = stageTimeLimitMillis?.takeIf { it > 0L }
        if (sensitivityThreshold.isFinite() &&
            normalizedLockout == echoLockoutMs &&
            normalizedPar == parTimeMillis &&
            normalizedLimit == stageTimeLimitMillis
        ) {
            return this
        }
        return copy(
            sensitivityThreshold = normalizedSensitivity,
            echoLockoutMs = normalizedLockout,
            parTimeMillis = normalizedPar,
            stageTimeLimitMillis = normalizedLimit
        )
    }

    fun withDelayMode(mode: StartDelayMode): ShotTimerConfig =
        copy(delayMode = mode)

    fun withSensitivity(threshold: Float): ShotTimerConfig =
        if (!threshold.isFinite()) this else copy(sensitivityThreshold = threshold)

    fun withLockout(lockoutMs: Int): ShotTimerConfig =
        if (lockoutMs < 0) this else copy(echoLockoutMs = lockoutMs)

    fun withParTime(parTimeMs: Long?): ShotTimerConfig {
        if (parTimeMs != null && parTimeMs < 0L) return this
        return copy(
            parTimeMillis = parTimeMs?.takeIf { it > 0L },
            timingMode = DrillTimingMode.CUSTOM
        )
    }

    fun withStageTimeLimit(limitMs: Long?): ShotTimerConfig {
        if (limitMs != null && limitMs < 0L) return this
        return copy(
            stageTimeLimitMillis = limitMs?.takeIf { it > 0L },
            timingMode = DrillTimingMode.CUSTOM
        )
    }

    fun withPresetDefaultDrillTiming(): ShotTimerConfig =
        copy(
            timingMode = DrillTimingMode.PRESET_DEFAULT,
            parTimeMillis = drillPreset.defaultParMs,
            stageTimeLimitMillis = drillPreset.defaultStageTimeLimitMs
        )

    fun withDrillTiming(
        mode: DrillTimingMode,
        parTimeMs: Long? = null,
        stageTimeLimitMs: Long? = null
    ): ShotTimerConfig {
        if (mode == DrillTimingMode.CUSTOM &&
            ((parTimeMs != null && parTimeMs < 0L) || (stageTimeLimitMs != null && stageTimeLimitMs < 0L))
        ) {
            return this
        }
        return when (mode) {
            DrillTimingMode.PRESET_DEFAULT -> withPresetDefaultDrillTiming()
            DrillTimingMode.CUSTOM -> copy(
                timingMode = DrillTimingMode.CUSTOM,
                parTimeMillis = parTimeMs?.takeIf { it > 0L },
                stageTimeLimitMillis = stageTimeLimitMs?.takeIf { it > 0L }
            )
        }
    }

    fun withRangeEnvironment(env: RangeEnvironment): ShotTimerConfig =
        copy(rangeEnvironment = env)

    fun withOperatingMode(mode: TimerOperatingMode): ShotTimerConfig =
        copy(operatingMode = mode)

    fun withDrillPreset(preset: DrillPreset): ShotTimerConfig =
        if (preset == DrillPreset.CUSTOM) {
            copy(
                drillPreset = preset,
                timingMode = DrillTimingMode.CUSTOM
            )
        } else {
            copy(
                drillPreset = preset,
                parTimeMillis = preset.defaultParMs,
                stageTimeLimitMillis = preset.defaultStageTimeLimitMs,
                timingMode = DrillTimingMode.PRESET_DEFAULT
            )
        }

    fun withGunTypePreset(preset: GunTypePreset): ShotTimerConfig =
        copy(
            customRifleName = gunTypePresetName(preset),
            customCaliberName = preset.defaultCaliber.canonicalDisplayName
        )

    fun withCustomRifle(name: String, caliber: String): ShotTimerConfig =
        copy(
            customRifleName = name.trim().ifBlank { DEFAULT_CUSTOM_RIFLE_NAME },
            customCaliberName = caliber.trim().ifBlank { null }
        )

    fun withClearedRifleSelection(): ShotTimerConfig =
        copy(customRifleName = null, customCaliberName = null)

    companion object {
        const val DEFAULT_SENSITIVITY_THRESHOLD = 0.80f
        const val DEFAULT_ECHO_LOCKOUT_MS = 100
        const val PAR_GRACE_PERIOD_MS = 300L
        const val SUGGESTED_LIMIT_BUFFER_MS = 1_000L
        const val DEFAULT_CUSTOM_RIFLE_NAME = "Custom Firearm"

        fun gunTypePresetName(preset: GunTypePreset): String = when (preset) {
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

        fun hasDrillTimingConflict(
            parTimeMillis: Long?,
            stageTimeLimitMillis: Long?
        ): Boolean =
            parTimeMillis != null &&
                stageTimeLimitMillis != null &&
                (stageTimeLimitMillis <= parTimeMillis ||
                    (stageTimeLimitMillis - parTimeMillis) <= PAR_GRACE_PERIOD_MS)

        fun suggestedStageTimeLimitMillis(parTimeMillis: Long): Long =
            if (parTimeMillis <= Long.MAX_VALUE - SUGGESTED_LIMIT_BUFFER_MS) {
                parTimeMillis + SUGGESTED_LIMIT_BUFFER_MS
            } else {
                Long.MAX_VALUE
            }
    }
}
