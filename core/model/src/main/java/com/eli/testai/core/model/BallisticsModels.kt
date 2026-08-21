package com.eli.testai.core.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

/**
 * Supported measurement units for scale reference length
 */
@Serializable
enum class MeasurementUnit(val symbol: String) {
    INCHES("in"),
    CENTIMETERS("cm")
}

/**
 * Optic Turret Increment for Alteration To Zero (ATZ) calculations
 */
@Serializable
enum class TurretIncrement(val stepMOA: Float, val isMil: Boolean = false) {
    MOA_QUARTER(0.25f),
    MOA_HALF(0.5f),
    MOA_EIGHTH(0.125f),
    MIL_TENTH(0.343775f, isMil = true), // 0.1 MIL = ~0.3438 MOA (1 cm @ 100m)
    MIL_HALF_TENTH(0.171887f, isMil = true);

    companion object {
        fun fromString(value: String): TurretIncrement {
            val legacyShortLabels = mapOf(
                "1/4 MOA" to MOA_QUARTER,
                "1/2 MOA" to MOA_HALF,
                "1/8 MOA" to MOA_EIGHTH,
                "0.1 MIL" to MIL_TENTH,
                "0.05 MIL" to MIL_HALF_TENTH
            )
            return entries.find { it.name == value } ?: legacyShortLabels[value] ?: MOA_QUARTER
        }
    }
}

/**
 * SAAMI / CIP Compliant Bullet Caliber Presets with exact physical bullet diameter in inches
 */
@Serializable
enum class CaliberPreset(val diameterInches: Float) {
    CAL_22LR(0.223f),
    CAL_223_REM(0.224f),
    CAL_300_BLK(0.308f),
    CAL_65_GRENDEL(0.264f),
    CAL_65_CREEDMOOR(0.264f),
    CAL_68_SPC(0.277f),
    CAL_762_39(0.311f),
    CAL_308_WIN(0.308f),
    CAL_300_WINMAG(0.308f),
    CAL_338_LAPUA(0.338f),
    CAL_9MM(0.355f),
    CAL_40_SW(0.400f),
    CAL_45ACP(0.451f),
    CAL_12GA_SLUG(0.729f);

    companion object {
        fun default() = CAL_223_REM
    }
}

/**
 * Rifle / Firearm Type Preset for automatic baseline sight height & defaults
 */
enum class GunTypePreset(
    val defaultCaliber: CaliberPreset,
    val baseSightHeightInches: Float,
    val defaultTurret: TurretIncrement
) {
    AR15(CaliberPreset.CAL_223_REM, 2.60f, TurretIncrement.MOA_HALF),
    AR10(CaliberPreset.CAL_308_WIN, 2.65f, TurretIncrement.MOA_QUARTER),
    BOLT_ACTION(CaliberPreset.CAL_308_WIN, 1.50f, TurretIncrement.MOA_QUARTER),
    AK47(CaliberPreset.CAL_762_39, 1.90f, TurretIncrement.MOA_HALF),
    HANDGUN(CaliberPreset.CAL_9MM, 0.80f, TurretIncrement.MOA_HALF),
    HANDGUN_RMR(CaliberPreset.CAL_9MM, 1.10f, TurretIncrement.MOA_HALF),
    PCC(CaliberPreset.CAL_9MM, 2.60f, TurretIncrement.MOA_HALF),
    RIMFIRE(CaliberPreset.CAL_22LR, 1.50f, TurretIncrement.MOA_QUARTER),
    SHOTGUN_SLUG(CaliberPreset.CAL_12GA_SLUG, 1.40f, TurretIncrement.MOA_HALF);

    companion object {
        fun default() = AR15
    }
}

/**
 * Metadata tags for target session documentation
 */
data class TargetMetadata(
    val rifleName: String = "",
    val bulletGrain: String = "",
    val velocityFps: String = "",
    val weatherNotes: String = "",
    val ballisticCoefficient: Float = 0.243f
)

/**
 * Individual bullet hole impact point on canvas
 */
data class BulletImpact(
    val id: String,
    val offset: PointF
)

/**
 * Single Shot Group with its own Point of Aim (POA) and impacts
 */
data class ShotGroup(
    val id: String,
    val name: String,
    val colorHex: Long,
    val aimPoint: PointF? = null,
    val impacts: ImmutableList<BulletImpact> = persistentListOf(),
    val result: ShotGroupResult? = null
)

@Serializable
enum class DistanceUnit(val symbol: String) {
    YARDS("yd"),
    METERS("m")
}

/**
 * Target scale calibration metadata
 */
data class TargetCalibration(
    val referenceP1: PointF?,
    val referenceP2: PointF?,
    val referenceLength: Float = 1.0f,
    val unit: MeasurementUnit = MeasurementUnit.INCHES,
    val distanceUnit: DistanceUnit = DistanceUnit.YARDS,
    val distanceValue: Float = 100.0f,
    val zeroDistanceValue: Float = 100.0f,
    val gunType: GunTypePreset = GunTypePreset.default(),
    val riserHeightInches: Float = 0.0f,
    val caliber: CaliberPreset = GunTypePreset.default().defaultCaliber,
    val turretIncrement: TurretIncrement = GunTypePreset.default().defaultTurret,
    val aimPoint: PointF? = null,
    val metadata: TargetMetadata = TargetMetadata()
) {
    val sightHeightInches: Float
        get() = gunType.baseSightHeightInches + riserHeightInches

    val isRiserAbsent: Boolean
        get() = riserHeightInches == 0.0f

    val distanceYards: Float
        get() = if (distanceUnit == DistanceUnit.YARDS) distanceValue else distanceValue * 1.09361f

    val zeroDistanceYards: Float
        get() = if (distanceUnit == DistanceUnit.YARDS) zeroDistanceValue else zeroDistanceValue * 1.09361f

    val referenceLengthInches: Float
        get() = if (unit == MeasurementUnit.INCHES) referenceLength else referenceLength / 2.54f
}

/**
 * Ballistics Calculation Results
 */
data class ShotGroupResult(
    val extremeSpreadInches: Float,
    val extremeSpreadMOA: Float,
    val extremeSpreadMIL: Float,
    val meanPointOfImpactXInches: Float,
    val meanPointOfImpactYInches: Float,
    val elevationOffsetMOA: Float,
    val windageOffsetMOA: Float,
    val elevationClicks: Int,
    val windageClicks: Int,
    val frontSightElevationClicks: Int? = null,
    val turretIncrement: TurretIncrement,
    val shotCount: Int,
    val furthestShotIndexA: Int,
    val furthestShotIndexB: Int,
    val expectedTrajectoryOffsetInches: Float = 0f
) {
    val extremeSpreadCm: Float
        get() = extremeSpreadInches * 2.54f

    val expectedTrajectoryOffsetCm: Float
        get() = expectedTrajectoryOffsetInches * 2.54f
}
