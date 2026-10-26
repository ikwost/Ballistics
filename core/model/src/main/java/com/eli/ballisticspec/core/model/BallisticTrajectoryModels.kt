package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable

@Deprecated(
    message = "Use MeasurementUnitSystem instead",
    replaceWith = ReplaceWith("MeasurementUnitSystem")
)
typealias TrajectoryUnitSystem = MeasurementUnitSystem

/**
 * Angular correction units
 */
@Serializable
enum class AngularCorrectionUnit(val symbol: String) {
    MOA("MOA"),
    MIL("MIL"),
    CLICKS_MOA("clk"),
    CLICKS_MIL("clk")
}

val AngularCorrectionUnit.isMilFamily: Boolean
    get() = this == AngularCorrectionUnit.MIL || this == AngularCorrectionUnit.CLICKS_MIL

val AngularCorrectionUnit.isMoaFamily: Boolean
    get() = this == AngularCorrectionUnit.MOA || this == AngularCorrectionUnit.CLICKS_MOA

val AngularCorrectionUnit.stadiametricFactorCmToMeters: Double
    get() = if (isMilFamily) 10.0 else 34.377468

/**
 * Displayable columns in Ballistic Trajectory Table
 */
@Serializable
enum class BallisticColumn(
    val defaultVisible: Boolean = true,
    val isRemovable: Boolean = true
) {
    DISTANCE(defaultVisible = true, isRemovable = false),
    ELEVATION_ANGLE(defaultVisible = true, isRemovable = true),
    TURRET_CLICKS(defaultVisible = true, isRemovable = true),
    WINDAGE_AVG(defaultVisible = true, isRemovable = true),
    WINDAGE_GUST(defaultVisible = false, isRemovable = true),
    MOVING_LEAD(defaultVisible = false, isRemovable = true),
    DROP_OFFSET(defaultVisible = true, isRemovable = true),
    REMAINING_VELOCITY(defaultVisible = true, isRemovable = true),
    MACH_NUMBER(defaultVisible = true, isRemovable = true),
    FLIGHT_TIME(defaultVisible = true, isRemovable = true),
    ENERGY(defaultVisible = false, isRemovable = true),
    HIT_PROBABILITY(defaultVisible = false, isRemovable = true),
    DANGER_SPACE(defaultVisible = false, isRemovable = true),
    MAX_ORDINATE(defaultVisible = false, isRemovable = true)
}

/**
 * Caliber / Ammo trajectory preset configuration
 */
@Serializable
enum class AmmoTrajectoryPreset(
    val defaultCaliber: CaliberPreset,
    val defaultMuzzleVelocityMps: Float, // m/s
    val defaultBCG1: Float,             // G1 Ballistic Coefficient
    val defaultSightHeightInches: Float,
    val defaultGrain: Int
) {
    NATO_556_M855(CaliberPreset.CAL_223_REM, 930f, 0.304f, 2.60f, 62),
    NATO_556_M193(CaliberPreset.CAL_223_REM, 975f, 0.243f, 2.60f, 55),
    WIN_308_M118LR(CaliberPreset.CAL_308_WIN, 790f, 0.496f, 1.50f, 175),
    AK_762_39(CaliberPreset.CAL_762_39, 710f, 0.294f, 1.90f, 123),
    BLK_300_SUPER(CaliberPreset.CAL_300_BLK, 675f, 0.320f, 2.60f, 125),
    BLK_300_SUB(CaliberPreset.CAL_300_BLK, 315f, 0.450f, 2.60f, 220),
    CREEDMOOR_65(CaliberPreset.CAL_65_CREEDMOOR, 825f, 0.625f, 1.50f, 140),
    LUGER_9MM(CaliberPreset.CAL_9MM, 360f, 0.145f, 1.10f, 115),
    RIMFIRE_22LR(CaliberPreset.CAL_22LR, 330f, 0.125f, 1.50f, 40);

    val defaultMuzzleVelocityFps: Float
        get() = UnitConverterUtil.mpsToFps(defaultMuzzleVelocityMps)

    companion object {
        fun default() = NATO_556_M855
    }
}

/**
 * Riser Mount Height Presets matching target calibration
 */
data class RiserPreset(
    val heightInches: Float
) {
    companion object {
        val PRESETS = listOf(
            RiserPreset(0.00f),
            RiserPreset(0.20f),
            RiserPreset(0.36f),
            RiserPreset(0.49f),
            RiserPreset(0.72f),
            RiserPreset(1.05f)
        )
    }
}

/**
 * Parameter overrides applied by user in ballistic table
 */
@Serializable
enum class ProfileOverride {
    AMMO_PRESET,
    ZERO_DISTANCE,
    MUZZLE_VELOCITY,
    BALLISTIC_COEFFICIENT,
    SIGHT_HEIGHT,
    RISER_HEIGHT,
    UNIT_SYSTEM
}

/**
 * Ballistic Trajectory Calculation Parameters
 */
@Serializable
data class BallisticTrajectoryParams(
    val ammoPreset: AmmoTrajectoryPreset = AmmoTrajectoryPreset.default(),
    val zeroDistance: Float = 100f, // in selected unit system (m or yd)
    val muzzleVelocityMps: Float = AmmoTrajectoryPreset.default().defaultMuzzleVelocityMps,
    val ballisticCoefficientG1: Float = AmmoTrajectoryPreset.default().defaultBCG1,
    val sightHeightInches: Float = AmmoTrajectoryPreset.default().defaultSightHeightInches,
    val riserHeightInches: Float = 0.0f,
    val bulletWeightGrains: Float = AmmoTrajectoryPreset.default().defaultGrain.toFloat(),
    val unitSystem: MeasurementUnitSystem = MeasurementUnitSystem.IMPERIAL,
    val customDistances: List<Float> = emptyList() // extra distances added by user
) {
    val totalSightHeightInches: Float
        get() = sightHeightInches + riserHeightInches

    val muzzleVelocityFps: Float
        get() = UnitConverterUtil.mpsToFps(muzzleVelocityMps)

    val zeroDistanceMeters: Float
        get() = if (unitSystem.isMetric) zeroDistance else UnitConverterUtil.convertYardsToMeters(zeroDistance)

    val sightHeightCm: Float
        get() = UnitConverterUtil.inchesToCm(totalSightHeightInches)
}

/**
 * Individual row point in trajectory table
 */
data class TrajectoryPoint(
    val distance: Float,             // in selected unit system (m or yd)
    val deviationCm: Float,          // pure height deviation relative to line of sight (cm)
    val deviationInches: Float,      // pure height deviation relative to line of sight (inches)
    val elevationMOA: Float,         // elevation adjustment in MOA
    val elevationMIL: Float,         // elevation adjustment in MIL
    val turretClicksQuarterMOA: Int, // clicks for 1/4 MOA scope
    val turretClicksTenthMIL: Int,   // clicks for 0.1 MIL scope
    val remainingVelocityMps: Float, // m/s
    val remainingVelocityFps: Float, // fps
    val energyJoules: Float,         // Joules
    val flightTimeMs: Float,         // milliseconds
    val isZeroDistance: Boolean = false,
    val isCustomDistance: Boolean = false,
    val windageMOA: Float = 0f,
    val windageMIL: Float = 0f,
    val windageGustMOA: Float = 0f,
    val windageGustMIL: Float = 0f,
    val leadMOA: Float = 0f,
    val leadMIL: Float = 0f,
    val dropInches: Float = deviationInches,
    val dropCm: Float = deviationCm,
    val machNumber: Float = remainingVelocityMps / 340.29f,
    val hitProbabilityPercent: Float = 0f,
    val dangerSpaceYards: Float = 0f,
    val dangerSpaceMeters: Float = 0f,
    val maxOrdinateInches: Float = 0f,
    val maxOrdinateCm: Float = 0f
) {
    fun drop(system: MeasurementUnitSystem): Float = if (system.isMetric) dropCm else dropInches
    fun dangerSpace(system: MeasurementUnitSystem): Float = if (system.isMetric) dangerSpaceMeters else dangerSpaceYards
    fun maxOrdinate(system: MeasurementUnitSystem): Float = if (system.isMetric) maxOrdinateCm else maxOrdinateInches
    fun remainingVelocity(system: MeasurementUnitSystem): Float = if (system.isMetric) remainingVelocityMps else remainingVelocityFps
}

/**
 * High-resolution point for continuous visual trajectory curve rendering
 */
data class DenseTrajectoryPoint(
    val distance: Float,             // in selected unit system (m or yd)
    val deviationCm: Float,          // pure height deviation relative to line of sight (cm)
    val deviationInches: Float,      // pure height deviation relative to line of sight (inches)
    val remainingVelocityMps: Float, // m/s
    val remainingVelocityFps: Float, // fps
    val flightTimeMs: Float,         // ms
    val elevationMOA: Float,         // MOA
    val elevationMIL: Float          // MIL
)

/**
 * Consolidated Ballistic Trajectory Calculation Result
 */
data class BallisticTrajectoryResult(
    val params: BallisticTrajectoryParams,
    val points: List<TrajectoryPoint>,
    val denseCurvePoints: List<DenseTrajectoryPoint> = emptyList(),
    val nearZeroDistance: Float?,   // near crossover distance in unit system
    val farZeroDistance: Float,     // far crossover distance in unit system
    val apexDistance: Float,        // max ordinate apex distance in unit system
    val apexHeightDeviation: Float  // max height above line of sight in unit system
)
