package com.eli.testai.core.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class StartDelayMode {
    RANDOM_1_3S,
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
        val isParExceeded: Boolean = false
    ) : TimerState

    @Serializable
    data class Interrupted(val reason: String) : TimerState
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
)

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
    val fkProfileId: String? = null,
    val profileName: String? = null,
    val fkTargetAnalysisId: String? = null,
    val isDraft: Boolean = false,
    val notes: String = "",
    val shots: List<ShotRecord> = emptyList()
)
