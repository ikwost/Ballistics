package com.eli.testai.domain.model

/**
 * Supported trajectory table display units
 */
enum class TrajectoryUnitSystem(
    val displayName: String,
    val distanceUnitSymbol: String,
    val deviationUnitSymbol: String,
    val isMetric: Boolean
) {
    METRIC("Metric (m / cm)", "m", "cm", true),
    IMPERIAL("Imperial (yd / in)", "yd", "in", false)
}

/**
 * Angular correction units
 */
enum class AngularCorrectionUnit(val displayName: String, val symbol: String) {
    MOA("MOA", "MOA"),
    MIL("MIL (MRAD)", "MIL"),
    CLICKS_MOA("1/4 MOA Clicks", "clk"),
    CLICKS_MIL("0.1 MIL Clicks", "clk")
}

/**
 * Displayable columns in Ballistic Trajectory Table
 */
enum class BallisticColumn(
    val title: String,
    val isRemovable: Boolean = true
) {
    DISTANCE("Distance", isRemovable = false),
    ELEVATION("Elevation", isRemovable = true),
    SCOPE_CORRECTION("Scope", isRemovable = true),
    VELOCITY("Velocity", isRemovable = true),
    ENERGY("Energy", isRemovable = true),
    FLIGHT_TIME("Time", isRemovable = true)
}

/**
 * Caliber / Ammo trajectory preset configuration
 */
enum class AmmoTrajectoryPreset(
    val displayName: String,
    val defaultCaliber: CaliberPreset,
    val defaultMuzzleVelocityMps: Float, // m/s
    val defaultBCG1: Float,             // G1 Ballistic Coefficient
    val defaultSightHeightInches: Float
) {
    NATO_556_M855("5.56 NATO (62gr M855)", CaliberPreset.CAL_223_REM, 930f, 0.304f, 2.60f),
    NATO_556_M193("5.56 NATO (55gr M193)", CaliberPreset.CAL_223_REM, 975f, 0.243f, 2.60f),
    WIN_308_M118LR(".308 Win (175gr M118LR)", CaliberPreset.CAL_308_WIN, 790f, 0.496f, 1.50f),
    AK_762_39("7.62x39mm (123gr FMJ)", CaliberPreset.CAL_762_39, 710f, 0.294f, 1.90f),
    BLK_300_SUPER(".300 BLK Supersonic (125gr)", CaliberPreset.CAL_300_BLK, 675f, 0.320f, 2.60f),
    BLK_300_SUB(".300 BLK Subsonic (220gr)", CaliberPreset.CAL_300_BLK, 315f, 0.450f, 2.60f),
    CREEDMOOR_65("6.5 Creedmoor (140gr ELD)", CaliberPreset.CAL_65_CREEDMOOR, 825f, 0.625f, 1.50f),
    LUGER_9MM("9mm Luger (115gr FMJ)", CaliberPreset.CAL_9MM, 360f, 0.145f, 1.10f),
    RIMFIRE_22LR(".22 LR (40gr LRN)", CaliberPreset.CAL_22LR, 330f, 0.125f, 1.50f);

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
    val label: String
) {
    companion object {
        val PRESETS = listOf(
            RiserPreset(0.00f, "Riser: Absent (0.0\")"),
            RiserPreset(0.20f, "Absolute Cowitness (+0.20\")"),
            RiserPreset(0.36f, "Lower 1/3 Cowitness (+0.36\")"),
            RiserPreset(0.49f, "1.70\" Badger C1 (+0.49\")"),
            RiserPreset(0.72f, "1.93\" Tall Mount (+0.72\")"),
            RiserPreset(1.05f, "2.26\" Unity FAST (+1.05\")")
        )
    }
}

/**
 * Ballistic Trajectory Calculation Parameters
 */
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

