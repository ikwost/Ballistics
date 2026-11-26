package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class StartDelayMode {
    RANDOM_1_3S,
    RANDOM_1_4S, // Official IPSC / USPSA Rulebook Standard (1.0 to 4.0s)
    FIXED_2S,
    FIXED_3S,
    INSTANT_0S
}

@Serializable
enum class RangeEnvironment {
    OUTDOOR_FAST,     // 80ms lockout, steep decay
    INDOOR_REVERB,    // 160ms lockout, high damping
    SUPPRESSED_22LR   // Low threshold (0.35), high gain
}

@Serializable
enum class TimerOperatingMode {
    LIVE_FIRE,
    DRY_FIRE
}

@Serializable
enum class DrillPreset(
    val displayName: String,
    val description: String,
    val targetShots: Int?,
    val defaultParMs: Long?,
    val defaultStageTimeLimitMs: Long? = null
) {
    FREE_PRACTICE("Free Practice", "Unrestricted shot recording", null, null, null),
    BILL_DRILL("Bill Drill", "6 shots rapid fire at 7 yards", 6, 3000L, null),
    EL_PRESIDENTE("El Presidente", "12 shots (6 shots, reload, 6 shots)", 12, 10000L, null),
    MOZAMBIQUE("Mozambique Drill", "3 shots (2 body, 1 head failure drill)", 3, 2500L, null),
    FAST_DRILL("FAST Drill", "6 shots (2 head, slide-lock reload, 4 body)", 6, 5000L, null),
    STEEL_CHALLENGE("Steel Challenge", "Steel plates with stop plate (30s cap)", null, 3500L, 30_000L),
    DRAW_FIRST_SHOT("Draw & 1st Shot", "1 shot from holster reaction test", 1, 1500L, null),
    CUSTOM("Custom Drill", "User-defined target drills", null, null, null)
}

@Serializable
sealed interface TimerState {
    @Serializable
    data object Idle : TimerState

    @Serializable
    data class Delay(val remainingMs: Long, val totalDelayMs: Long) : TimerState

    @Serializable
    data object Beep : TimerState

    @Serializable
    data class Recording(
        val elapsedMillis: Long,
        val shotCount: Int,
        val currentSplits: List<ShotRecord> = emptyList()
    ) : TimerState

    @Serializable
    data class Stopped(
        val totalTimeMillis: Long,
        val shotCount: Int,
        val splits: List<ShotRecord>,
        val isParExceeded: Boolean = false,
        val parTimeMillis: Long? = null,
        val stageTimeLimitMillis: Long? = null,
        val drillPreset: DrillPreset = DrillPreset.CUSTOM,
        val operatingMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE,
        val rangeEnvironment: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
        val sensitivityThreshold: Float = 0.80f,
        val echoLockoutMs: Int = 100
    ) : TimerState
}

@Serializable
data class ShotRecord(
    val id: String = UUID.randomUUID().toString(),
    val sessionId: String,
    val shotNumber: Int,
    val splitTimeMillis: Long,
    val absoluteTimeMillis: Long,
    val peakRms: Float = 1.0f,
    val isLate: Boolean = false,
    val deltaToParMillis: Long? = null
) {
    val isWithinGraceWindow: Boolean
        get() = isLate && deltaToParMillis != null && deltaToParMillis <= 300L

    val isOvertimePenalty: Boolean
        get() = isLate && deltaToParMillis != null && deltaToParMillis > 300L
}


@Serializable
data class ShotTimerSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val timestampEpochMillis: Long,
    val totalTimeMillis: Long,
    val shotCount: Int,
    val firstShotMillis: Long,
    val averageSplitMillis: Long,
    val bestSplitMillis: Long,
    val worstSplitMillis: Long,
    val parTimeMillis: Long? = null,
    val sensitivityThreshold: Float = 0.80f,
    val echoLockoutMs: Int = 100,
    val rangeEnvironment: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
    val operatingMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE,
    val drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE,
    val fkProfileId: String? = null,
    val profileName: String? = null,
    val fkTargetAnalysisId: String? = null,
    val isDraft: Boolean = false,
    val notes: String = "",
    val shots: List<ShotRecord> = emptyList(),
    val stageTimeLimitMillis: Long? = null
)
