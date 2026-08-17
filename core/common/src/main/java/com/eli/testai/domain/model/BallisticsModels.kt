package com.eli.testai.domain.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import com.eli.testai.core.common.R
import kotlinx.serialization.Serializable

/**
 * Supported measurement units for scale reference length
 */
enum class MeasurementUnit(@StringRes val nameRes: Int, val symbol: String) {
    INCHES(R.string.unit_inches_label, "in"),
    CENTIMETERS(R.string.unit_cm_label, "cm");

    val label: String
        @Composable
        get() = stringResource(nameRes)
}

/**
 * Optic Turret Increment for Alteration To Zero (ATZ) calculations
 */
enum class TurretIncrement(@StringRes val nameRes: Int, val stepMOA: Float, val isMil: Boolean = false) {
    MOA_QUARTER(R.string.turret_quarter_moa, 0.25f),
    MOA_HALF(R.string.turret_half_moa, 0.5f),
    MOA_EIGHTH(R.string.turret_eighth_moa, 0.125f),
    MIL_TENTH(R.string.turret_tenth_mil, 0.343775f, isMil = true), // 0.1 MIL = ~0.3438 MOA (1 cm @ 100m)
    MIL_HALF_TENTH(R.string.turret_half_tenth_mil, 0.171887f, isMil = true);

    val displayName: String
        @Composable
        get() = stringResource(nameRes)

    val shortLabel: String
        get() = when (this) {
            MOA_QUARTER -> "1/4 MOA"
            MOA_HALF -> "1/2 MOA"
            MOA_EIGHTH -> "1/8 MOA"
            MIL_TENTH -> "0.1 MIL"
            MIL_HALF_TENTH -> "0.05 MIL"
        }

    companion object {
        fun fromString(value: String): TurretIncrement {
            return entries.find { it.name == value || it.shortLabel == value } ?: MOA_QUARTER
        }
    }
}

/**
 * SAAMI / CIP Compliant Bullet Caliber Presets with exact physical bullet diameter in inches
 */
@Serializable
enum class CaliberPreset(val displayName: String, val diameterInches: Float) {
    CAL_22LR(".22 LR", 0.223f),
    CAL_223_REM(".223 Rem / 5.56mm", 0.224f),
    CAL_300_BLK(".300 AAC Blackout", 0.308f),
    CAL_65_GRENDEL("6.5mm Grendel", 0.264f),
    CAL_65_CREEDMOOR("6.5mm Creedmoor", 0.264f),
    CAL_68_SPC("6.8mm SPC", 0.277f),
    CAL_762_39("7.62x39mm", 0.311f),
    CAL_308_WIN(".308 Win / 7.62mm NATO", 0.308f),
    CAL_300_WINMAG(".300 Win Mag", 0.308f),
    CAL_338_LAPUA(".338 Lapua Mag", 0.338f),
    CAL_9MM("9mm Luger", 0.355f),
    CAL_40_SW(".40 S&W", 0.400f),
    CAL_45ACP(".45 ACP", 0.451f),
    CAL_12GA_SLUG("12 Gauge Slug", 0.729f);

    companion object {
        fun default() = CAL_223_REM
    }
}

/**
 * Rifle / Firearm Type Preset for automatic baseline sight height & defaults
 */
enum class GunTypePreset(
    @StringRes val nameRes: Int,
    val defaultCaliber: CaliberPreset,
    val baseSightHeightInches: Float,
    val defaultTurret: TurretIncrement
) {
    AR15(R.string.gun_type_ar15, CaliberPreset.CAL_223_REM, 2.60f, TurretIncrement.MOA_HALF),
    AR10(R.string.gun_type_ar10, CaliberPreset.CAL_308_WIN, 2.65f, TurretIncrement.MOA_QUARTER),
    BOLT_ACTION(R.string.gun_type_bolt_action, CaliberPreset.CAL_308_WIN, 1.50f, TurretIncrement.MOA_QUARTER),
    AK47(R.string.gun_type_ak47, CaliberPreset.CAL_762_39, 1.90f, TurretIncrement.MOA_HALF),
    HANDGUN(R.string.gun_type_handgun, CaliberPreset.CAL_9MM, 0.80f, TurretIncrement.MOA_HALF),
    HANDGUN_RMR(R.string.gun_type_handgun_rmr, CaliberPreset.CAL_9MM, 1.10f, TurretIncrement.MOA_HALF),
    PCC(R.string.gun_type_pcc, CaliberPreset.CAL_9MM, 2.60f, TurretIncrement.MOA_HALF),
    RIMFIRE(R.string.gun_type_rimfire, CaliberPreset.CAL_22LR, 1.50f, TurretIncrement.MOA_QUARTER),
    SHOTGUN_SLUG(R.string.gun_type_shotgun_slug, CaliberPreset.CAL_12GA_SLUG, 1.40f, TurretIncrement.MOA_HALF);

    val displayName: String
        @Composable
        get() = stringResource(nameRes)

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
    val offset: Offset
)

/**
 * Single Shot Group with its own Point of Aim (POA) and impacts
 */
data class ShotGroup(
    val id: String,
    val name: String,
    val colorHex: Long,
    val aimPoint: Offset? = null,
    val impacts: List<BulletImpact> = emptyList(),
    val result: ShotGroupResult? = null
)

enum class DistanceUnit(@StringRes val nameRes: Int, val symbol: String) {
    YARDS(R.string.unit_yards_label, "yd"),
    METERS(R.string.unit_meters_label, "m");

    val displayName: String
        @Composable
        get() = stringResource(nameRes)
}

/**
 * Target scale calibration metadata
 */
data class TargetCalibration(
    val referenceP1: Offset?,
    val referenceP2: Offset?,
    val referenceLength: Float = 1.0f,
    val unit: MeasurementUnit = MeasurementUnit.INCHES,
    val distanceUnit: DistanceUnit = DistanceUnit.YARDS,
    val distanceValue: Float = 100.0f,
    val zeroDistanceValue: Float = 100.0f,
    val gunType: GunTypePreset = GunTypePreset.default(),
    val riserHeightInches: Float = 0.0f,
    val caliber: CaliberPreset = GunTypePreset.default().defaultCaliber,
    val turretIncrement: TurretIncrement = GunTypePreset.default().defaultTurret,
    val aimPoint: Offset? = null,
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
