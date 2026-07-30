package com.eli.testai.domain.model

import androidx.compose.ui.geometry.Offset

/**
 * Supported measurement units for scale reference length
 */
enum class MeasurementUnit(val label: String, val symbol: String) {
    INCHES("Inches", "in"),
    CENTIMETERS("Centimeters", "cm")
}

/**
 * Optic Turret Increment for Alteration To Zero (ATZ) calculations
 */
enum class TurretIncrement(val displayName: String, val stepMOA: Float, val isMil: Boolean = false) {
    MOA_QUARTER("1/4 MOA", 0.25f),
    MOA_HALF("1/2 MOA", 0.5f),
    MOA_EIGHTH("1/8 MOA", 0.125f),
    MIL_TENTH("0.1 MIL", 0.343775f, isMil = true), // 0.1 MIL = ~0.3438 MOA (1 cm @ 100m)
    MIL_HALF_TENTH("0.05 MIL", 0.171887f, isMil = true)
}

/**
 * SAAMI / CIP Compliant Bullet Caliber Presets with exact physical bullet diameter in inches
 */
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
    val displayName: String,
    val defaultCaliber: CaliberPreset,
    val baseSightHeightInches: Float,
    val defaultTurret: TurretIncrement
) {
    AR15("AR-15 / M4 / M16", CaliberPreset.CAL_223_REM, 2.60f, TurretIncrement.MOA_HALF),
    AR10("AR-10 / SR-25 (.308 Platform)", CaliberPreset.CAL_308_WIN, 2.65f, TurretIncrement.MOA_QUARTER),
    BOLT_ACTION("Bolt Action Rifle", CaliberPreset.CAL_308_WIN, 1.50f, TurretIncrement.MOA_QUARTER),
    AK47("AK-47 / AK-74", CaliberPreset.CAL_762_39, 1.90f, TurretIncrement.MOA_HALF),
    HANDGUN("Handgun / Pistol (Iron Sights)", CaliberPreset.CAL_9MM, 0.80f, TurretIncrement.MOA_HALF),
    HANDGUN_RMR("Handgun w/ Red Dot (RMR)", CaliberPreset.CAL_9MM, 1.10f, TurretIncrement.MOA_HALF),
    PCC("PCC / Carbine 9mm", CaliberPreset.CAL_9MM, 2.60f, TurretIncrement.MOA_HALF),
    RIMFIRE("Rimfire .22 LR", CaliberPreset.CAL_22LR, 1.50f, TurretIncrement.MOA_QUARTER),
    SHOTGUN_SLUG("Shotgun (Slug)", CaliberPreset.CAL_12GA_SLUG, 1.40f, TurretIncrement.MOA_HALF);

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
    val weatherNotes: String = ""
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

enum class DistanceUnit(val displayName: String, val symbol: String) {
    YARDS("Yards", "YDS"),
    METERS("Meters", "M")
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
