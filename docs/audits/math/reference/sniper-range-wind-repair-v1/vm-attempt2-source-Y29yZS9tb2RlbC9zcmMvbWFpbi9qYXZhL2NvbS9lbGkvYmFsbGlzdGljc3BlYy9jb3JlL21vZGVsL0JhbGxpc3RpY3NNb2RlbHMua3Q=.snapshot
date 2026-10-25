package com.eli.ballisticspec.core.model

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

/**
 * Mode Step for Ballistic-X precision target analysis workflow.
 */
@Serializable
enum class AnalysisMode {
    CALIBRATE_SCALE,
    SET_AIM_POINT,
    MARK_IMPACTS
}

/**
 * Supported measurement units for scale reference length
 */
@Serializable
enum class MeasurementUnit(val symbol: String) {
    INCHES("in"),
    CENTIMETERS("cm");

    companion object {
        fun fromValue(value: String): MeasurementUnit {
            val normalized = value.trim().uppercase()
            return when {
                normalized == "CM" || normalized == "CENTIMETERS" || normalized.contains("CENTI") -> CENTIMETERS
                else -> INCHES
            }
        }
    }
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
            val normalized = value.trim().uppercase()
            entries.find { it.name.equals(normalized, ignoreCase = true) }?.let { return it }
            val legacyShortLabels = mapOf(
                "1/4 MOA" to MOA_QUARTER,
                "1/2 MOA" to MOA_HALF,
                "1/8 MOA" to MOA_EIGHTH,
                "0.1 MIL" to MIL_TENTH,
                "0.05 MIL" to MIL_HALF_TENTH
            )
            legacyShortLabels[value]?.let { return it }
            return when {
                normalized.contains("0.05") || normalized.contains("HALF_TENTH") -> MIL_HALF_TENTH
                normalized.contains("0.1") || normalized.contains("MIL") || normalized.contains("TENTH") -> MIL_TENTH
                normalized.contains("1/8") || normalized.contains("EIGHTH") -> MOA_EIGHTH
                normalized.contains("1/2") || normalized.contains("HALF") -> MOA_HALF
                else -> MOA_QUARTER
            }
        }
    }
}

/**
 * SAAMI / CIP Compliant Bullet Caliber Presets with exact physical bullet diameter in inches
 */
@Serializable
enum class CaliberPreset(
    val diameterInches: Float,
    val defaultTwistInches: Float,
    val defaultBulletLengthInches: Float
) {
    CAL_22LR(0.223f, defaultTwistInches = 16.0f, defaultBulletLengthInches = 0.48f),
    CAL_223_REM(0.224f, defaultTwistInches = 8.0f, defaultBulletLengthInches = 0.85f),
    CAL_300_BLK(0.308f, defaultTwistInches = 8.0f, defaultBulletLengthInches = 1.05f),
    CAL_65_GRENDEL(0.264f, defaultTwistInches = 8.0f, defaultBulletLengthInches = 1.20f),
    CAL_65_CREEDMOOR(0.264f, defaultTwistInches = 8.0f, defaultBulletLengthInches = 1.35f),
    CAL_68_SPC(0.277f, defaultTwistInches = 10.0f, defaultBulletLengthInches = 1.05f),
    CAL_762_39(0.311f, defaultTwistInches = 9.45f, defaultBulletLengthInches = 0.85f),
    CAL_308_WIN(0.308f, defaultTwistInches = 10.0f, defaultBulletLengthInches = 1.25f),
    CAL_300_WINMAG(0.308f, defaultTwistInches = 10.0f, defaultBulletLengthInches = 1.35f),
    CAL_338_LAPUA(0.338f, defaultTwistInches = 10.0f, defaultBulletLengthInches = 1.65f),
    CAL_9MM(0.355f, defaultTwistInches = 10.0f, defaultBulletLengthInches = 0.55f),
    CAL_40_SW(0.400f, defaultTwistInches = 16.0f, defaultBulletLengthInches = 0.60f),
    CAL_45ACP(0.451f, defaultTwistInches = 16.0f, defaultBulletLengthInches = 0.65f),
    CAL_12GA_SLUG(0.729f, defaultTwistInches = 28.0f, defaultBulletLengthInches = 1.00f);

    companion object {
        fun default() = CAL_223_REM

        fun fromValue(value: String): CaliberPreset {
            val normalized = value.trim().uppercase()
            entries.find { it.name.equals(normalized, ignoreCase = true) }?.let { return it }

            return when {
                normalized.contains("223") || normalized.contains("5.56") -> CAL_223_REM
                normalized.contains("308") || normalized.contains("7.62X51") || normalized.contains("7.62MM NATO") -> CAL_308_WIN
                normalized.contains("300_BLK") || normalized.contains("300 AAC") || normalized.contains("BLACKOUT") -> CAL_300_BLK
                normalized.contains("GRENDEL") -> CAL_65_GRENDEL
                normalized.contains("CREEDMOOR") || normalized.contains("6.5_CREEDMOOR") || (normalized.contains("6.5") && !normalized.contains("GRENDEL") && !normalized.contains("6.8")) -> CAL_65_CREEDMOOR
                normalized.contains("68_SPC") || normalized.contains("6.8") -> CAL_68_SPC
                normalized.contains("762_39") || normalized.contains("7.62X39") -> CAL_762_39
                normalized.contains("WINMAG") || normalized.contains("WIN MAG") -> CAL_300_WINMAG
                normalized.contains("LAPUA") -> CAL_338_LAPUA
                normalized.contains("9MM") || normalized.contains("LUGER") -> CAL_9MM
                normalized.contains("40_SW") || normalized.contains("40 S&W") -> CAL_40_SW
                normalized.contains("45ACP") || normalized.contains("45 ACP") -> CAL_45ACP
                normalized.contains("12GA") || normalized.contains("SLUG") || normalized.contains("12 GAUGE") -> CAL_12GA_SLUG
                normalized.contains("22LR") || normalized.contains(".22 LR") -> CAL_22LR
                else -> default()
            }
        }
    }
}

/**
 * Rifle / Firearm Type Preset for automatic baseline sight height & defaults
 */
@Serializable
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

        fun fromValue(value: String): GunTypePreset {
            val normalized = value.trim().uppercase()
            entries.find { it.name.equals(normalized, ignoreCase = true) }?.let { return it }
            return when {
                normalized.contains("AR10") || normalized.contains("AR-10") -> AR10
                normalized.contains("BOLT") || normalized.contains("RIFLE") -> BOLT_ACTION
                normalized.contains("AK47") || normalized.contains("AK-47") || normalized.contains("AK") -> AK47
                normalized.contains("RMR") -> HANDGUN_RMR
                normalized.contains("HANDGUN") || normalized.contains("PISTOL") -> HANDGUN
                normalized.contains("PCC") -> PCC
                normalized.contains("RIMFIRE") -> RIMFIRE
                normalized.contains("SHOTGUN") -> SHOTGUN_SLUG
                normalized.contains("AR15") || normalized.contains("AR-15") -> AR15
                else -> default()
            }
        }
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
    val ballisticCoefficient: Float = 0f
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
    METERS("m");

    companion object {
        fun fromValue(value: String): DistanceUnit {
            val normalized = value.trim().uppercase()
            return when {
                normalized == "M" || normalized == "METERS" || normalized.contains("METER") -> METERS
                else -> YARDS
            }
        }
    }
}

/**
 * Target scale calibration metadata
 */
data class TargetCalibration(
    val referenceP1: PointF? = null,
    val referenceP2: PointF? = null,
    val referenceLength: Float = 1.0f,
    val unit: MeasurementUnit = MeasurementUnit.INCHES,
    val distanceUnit: DistanceUnit = DistanceUnit.YARDS,
    val distanceValue: Float = 100.0f,
    val zeroDistanceValue: Float = 100.0f,
    val gunType: GunTypePreset = GunTypePreset.default(),
    val riserHeightInches: Float = 0.0f,
    val caliber: CaliberPreset = GunTypePreset.default().defaultCaliber,
    val turretIncrement: TurretIncrement = GunTypePreset.default().defaultTurret,
    val velocityUnit: VelocityUnit = VelocityUnit.FEET_PER_SECOND,
    val aimPoint: PointF? = null,
    val metadata: TargetMetadata = TargetMetadata()
) {
    val unitPreferences: UnitPreferences
        get() = UnitPreferences(
            scaleUnit = unit,
            distanceUnit = distanceUnit,
            turretIncrement = turretIncrement,
            velocityUnit = velocityUnit
        )

    val sightHeightInches: Float
        get() = gunType.baseSightHeightInches + riserHeightInches

    val isRiserAbsent: Boolean
        get() = riserHeightInches == 0.0f

    val distanceYards: Float
        get() = if (distanceUnit == DistanceUnit.METERS) {
            UnitConverterUtil.metersToYards(distanceValue)
        } else {
            distanceValue
        }

    val zeroDistanceYards: Float
        get() = if (distanceUnit == DistanceUnit.METERS) {
            UnitConverterUtil.metersToYards(zeroDistanceValue)
        } else {
            zeroDistanceValue
        }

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
    val expectedTrajectoryOffsetInches: Float = 0f,
    val meanRadiusInches: Float = 0f,
    val horizontalSpreadInches: Float = 0f,
    val verticalSpreadInches: Float = 0f
) {
    val extremeSpreadCm: Float
        get() = extremeSpreadInches * 2.54f

    val expectedTrajectoryOffsetCm: Float
        get() = expectedTrajectoryOffsetInches * 2.54f

    val meanRadiusCm: Float
        get() = meanRadiusInches * 2.54f

    val horizontalSpreadCm: Float
        get() = horizontalSpreadInches * 2.54f

    val verticalSpreadCm: Float
        get() = verticalSpreadInches * 2.54f
}
