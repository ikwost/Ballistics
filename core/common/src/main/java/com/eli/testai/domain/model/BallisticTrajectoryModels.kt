package com.eli.testai.domain.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eli.testai.core.common.R
import kotlinx.serialization.Serializable

/**
 * Supported trajectory table display units
 */
@Serializable
enum class TrajectoryUnitSystem(
    @StringRes val nameRes: Int,
    val distanceUnitSymbol: String,
    val deviationUnitSymbol: String,
    val isMetric: Boolean
) {
    METRIC(R.string.unit_system_metric, "m", "cm", true),
    IMPERIAL(R.string.unit_system_imperial, "yd", "in", false);

    val displayName: String
        @Composable
        get() = stringResource(nameRes)
}

/**
 * Angular correction units
 */
@Serializable
enum class AngularCorrectionUnit(@StringRes val nameRes: Int, val symbol: String) {
    MOA(R.string.unit_moa, "MOA"),
    MIL(R.string.unit_mil, "MIL"),
    CLICKS_MOA(R.string.unit_clicks_moa, "clk"),
    CLICKS_MIL(R.string.unit_clicks_mil, "clk");

    val displayName: String
        @Composable
        get() = stringResource(nameRes)
}

/**
 * Displayable columns in Ballistic Trajectory Table
 */
@Serializable
enum class BallisticColumn(
    @StringRes val titleRes: Int,
    val isRemovable: Boolean = true
) {
    DISTANCE(R.string.col_distance, isRemovable = false),
    ELEVATION(R.string.col_elevation, isRemovable = true),
    SCOPE_CORRECTION(R.string.col_scope, isRemovable = true),
    VELOCITY(R.string.col_velocity, isRemovable = true),
    ENERGY(R.string.col_energy, isRemovable = true),
    FLIGHT_TIME(R.string.col_flight_time, isRemovable = true);

    val title: String
        @Composable
        get() = stringResource(titleRes)
}

/**
 * Caliber / Ammo trajectory preset configuration
 */
@Serializable
enum class AmmoTrajectoryPreset(
    @StringRes val nameRes: Int,
    val defaultCaliber: CaliberPreset,
    val defaultMuzzleVelocityMps: Float, // m/s
    val defaultBCG1: Float,             // G1 Ballistic Coefficient
    val defaultSightHeightInches: Float,
    val defaultGrain: Int
) {
    NATO_556_M855(R.string.ammo_preset_nato_556_m855, CaliberPreset.CAL_223_REM, 930f, 0.304f, 2.60f, 62),
    NATO_556_M193(R.string.ammo_preset_nato_556_m193, CaliberPreset.CAL_223_REM, 975f, 0.243f, 2.60f, 55),
    WIN_308_M118LR(R.string.ammo_preset_win_308_m118lr, CaliberPreset.CAL_308_WIN, 790f, 0.496f, 1.50f, 175),
    AK_762_39(R.string.ammo_preset_ak_762_39, CaliberPreset.CAL_762_39, 710f, 0.294f, 1.90f, 123),
    BLK_300_SUPER(R.string.ammo_preset_blk_300_super, CaliberPreset.CAL_300_BLK, 675f, 0.320f, 2.60f, 125),
    BLK_300_SUB(R.string.ammo_preset_blk_300_sub, CaliberPreset.CAL_300_BLK, 315f, 0.450f, 2.60f, 220),
    CREEDMOOR_65(R.string.ammo_preset_creedmoor_65, CaliberPreset.CAL_65_CREEDMOOR, 825f, 0.625f, 1.50f, 140),
    LUGER_9MM(R.string.ammo_preset_luger_9mm, CaliberPreset.CAL_9MM, 360f, 0.145f, 1.10f, 115),
    RIMFIRE_22LR(R.string.ammo_preset_rimfire_22lr, CaliberPreset.CAL_22LR, 330f, 0.125f, 1.50f, 40);

    val displayName: String
        @Composable
        get() = stringResource(nameRes)

    val defaultMuzzleVelocityFps: Float
        get() = defaultMuzzleVelocityMps * 3.28084f

    companion object {
        fun default() = NATO_556_M855
    }
}

/**
 * Riser Mount Height Presets matching target calibration
 */
data class RiserPreset(
    val heightInches: Float,
    @StringRes val labelRes: Int
) {
    val label: String
        @Composable
        get() = stringResource(labelRes)

    companion object {
        val PRESETS = listOf(
            RiserPreset(0.00f, R.string.riser_preset_absent),
            RiserPreset(0.20f, R.string.riser_preset_absolute_cowitness),
            RiserPreset(0.36f, R.string.riser_preset_lower_third),
            RiserPreset(0.49f, R.string.riser_preset_badger_c1),
            RiserPreset(0.72f, R.string.riser_preset_tall_193),
            RiserPreset(1.05f, R.string.riser_preset_unity_fast)
        )
    }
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
    val unitSystem: TrajectoryUnitSystem = TrajectoryUnitSystem.METRIC,
    val customDistances: List<Float> = emptyList() // extra distances added by user
) {
    val totalSightHeightInches: Float
        get() = sightHeightInches + riserHeightInches

    val muzzleVelocityFps: Float
        get() = muzzleVelocityMps * 3.28084f

    val zeroDistanceMeters: Float
        get() = if (unitSystem.isMetric) zeroDistance else zeroDistance / 1.09361f

    val sightHeightCm: Float
        get() = totalSightHeightInches * 2.54f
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
    val isCustomDistance: Boolean = false
) {
    fun displayDeviation(unitSystem: TrajectoryUnitSystem): String {
        val value = if (unitSystem.isMetric) deviationCm else deviationInches
        val symbol = unitSystem.deviationUnitSymbol
        return when {
            kotlin.math.abs(value) < 0.05f -> "0.0 $symbol"
            value > 0f -> "+${"%.1f".format(value)} $symbol"
            else -> "${"%.1f".format(value)} $symbol"
        }
    }

    fun displayCorrection(unit: AngularCorrectionUnit): String = when (unit) {
        AngularCorrectionUnit.MOA -> "${"%.1f".format(elevationMOA)} MOA"
        AngularCorrectionUnit.MIL -> "${"%.1f".format(elevationMIL)} MIL"
        AngularCorrectionUnit.CLICKS_MOA -> "${if (turretClicksQuarterMOA > 0) "+$turretClicksQuarterMOA" else "$turretClicksQuarterMOA"} clk"
        AngularCorrectionUnit.CLICKS_MIL -> "${if (turretClicksTenthMIL > 0) "+$turretClicksTenthMIL" else "$turretClicksTenthMIL"} clk"
    }

    fun displayVelocity(isMetric: Boolean): String {
        return if (isMetric) {
            "${remainingVelocityMps.toInt()} m/s"
        } else {
            "${remainingVelocityFps.toInt()} fps"
        }
    }

    fun displayEnergy(isMetric: Boolean): String {
        return if (isMetric) {
            "${energyJoules.toInt()} J"
        } else {
            val ftLbs = energyJoules * 0.737562f
            "${ftLbs.toInt()} ft-lbs"
        }
    }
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

