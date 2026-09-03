package com.eli.testai.core.model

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
    val defaultParMs: Long?
) {
    FREE_PRACTICE("Free Practice", "Unrestricted shot recording", null, null),
    BILL_DRILL("Bill Drill", "6 shots rapid fire at 7 yards", 6, 3000L),
    EL_PRESIDENTE("El Presidente", "12 shots (6 shots, reload, 6 shots)", 12, 10000L),
    MOZAMBIQUE("Mozambique Drill", "3 shots (2 body, 1 head failure drill)", 3, 2500L),
    FAST_DRILL("FAST Drill", "6 shots (2 head, slide-lock reload, 4 body)", 6, 5000L),
    STEEL_CHALLENGE("Steel Challenge", "5 shots string on steel plates (30s cap)", 5, 3500L),
    DRAW_FIRST_SHOT("Draw & 1st Shot", "1 shot from holster reaction test", 1, 1500L),
    CUSTOM("Custom Drill", "User-defined target drills", null, null)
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
) {
    val isWithinGraceWindow: Boolean
        get() = isLate && deltaToParMillis != null && deltaToParMillis <= 300L

    val isOvertimePenalty: Boolean
        get() = isLate && deltaToParMillis != null && deltaToParMillis > 300L
}

@Serializable
enum class ScoringPowerFactor {
    MAJOR,
    MINOR
}

@Serializable
data class HitFactorScore(
    val powerFactor: ScoringPowerFactor = ScoringPowerFactor.MINOR,
    val aHits: Int = 0,
    val cHits: Int = 0,
    val dHits: Int = 0,
    val misses: Int = 0,
    val noShoots: Int = 0,
    val procedurals: Int = 0,
    val stageTimeSeconds: Double = 0.0
) {
    val totalHits: Int
        get() = aHits + cHits + dHits

    val totalShots: Int
        get() = aHits + cHits + dHits + misses

    val grossPoints: Int
        get() {
            val aPoints = aHits * 5
            val cPoints = cHits * (if (powerFactor == ScoringPowerFactor.MAJOR) 4 else 3)
            val dPoints = dHits * (if (powerFactor == ScoringPowerFactor.MAJOR) 2 else 1)
            return aPoints + cPoints + dPoints
        }

    val totalPenalties: Int
        get() = (misses * 10) + (noShoots * 10) + (procedurals * 10)

    val rawPoints: Int
        get() = maxOf(0, grossPoints - totalPenalties)

    val maxPossiblePoints: Int
        get() = totalShots * 5

    val hitFactor: Double
        get() = if (stageTimeSeconds > 0.0) rawPoints / stageTimeSeconds else 0.0

    val accuracyPercentage: Double
        get() = if (totalShots > 0) (totalHits.toDouble() / totalShots) * 100.0 else 0.0

    val pointsPercentage: Double
        get() = if (maxPossiblePoints > 0) (rawPoints.toDouble() / maxPossiblePoints) * 100.0 else 0.0

    val cToABreakEvenTimeSeconds: Double
        get() {
            val currentHf = hitFactor
            if (currentHf <= 0.0) return 0.0
            val pointDelta = if (powerFactor == ScoringPowerFactor.MAJOR) 1.0 else 2.0
            return pointDelta / currentHf
        }

    val missMakeupBreakEvenTimeSeconds: Double
        get() {
            val currentHf = hitFactor
            if (currentHf <= 0.0) return 0.0
            return 15.0 / currentHf
        }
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
    val shots: List<ShotRecord> = emptyList()
)
