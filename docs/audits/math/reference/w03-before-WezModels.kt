package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.cos

/**
 * Standard tactical target shapes and steel silhouettes for WEZ probability analysis.
 */
@Serializable
enum class TargetGeometryType {
    IPSC_A_ZONE,          // 15 cm wide x 28 cm high
    IPSC_FULL_SILHOUETTE, // 45 cm wide x 75 cm high
    CIRCULAR_GONG,        // 30 cm (12 inch) circular steel plate
    NATO_E_TYPE,          // 50 cm wide x 100 cm high torso
    WHITETAIL_DEER,       // 25.4 cm (10 inch) vital zone
    ELK,                  // 38.1 cm (15 inch) vital zone
    COYOTE                // 15.24 cm (6 inch) vital zone
}

/**
 * Tactical & hunting vital silhouette presets with display names and dimensions.
 */
@Serializable
enum class WezTargetSilhouette(
    val displayName: String,
    val widthCm: Float,
    val heightCm: Float,
    val isCircular: Boolean,
    val isHuntingVital: Boolean,
    val type: TargetGeometryType
) {
    IPSC_A_ZONE("IPSC A-Zone", 15.0f, 28.0f, false, false, TargetGeometryType.IPSC_A_ZONE),
    IPSC_FULL("IPSC Full Silhouette", 45.0f, 75.0f, false, false, TargetGeometryType.IPSC_FULL_SILHOUETTE),
    NATO_E_TYPE("NATO E-Type Torso", 50.0f, 100.0f, false, false, TargetGeometryType.NATO_E_TYPE),
    GONG_12_INCH("Steel Gong 12\"", 30.48f, 30.48f, true, false, TargetGeometryType.CIRCULAR_GONG),
    WHITETAIL_DEER_VITALS("Whitetail Deer Vitals (10\")", 25.4f, 25.4f, true, true, TargetGeometryType.WHITETAIL_DEER),
    ELK_VITALS("Elk Vitals (15\")", 38.1f, 38.1f, true, true, TargetGeometryType.ELK),
    COYOTE_VITALS("Coyote Vitals (6\")", 15.24f, 15.24f, true, true, TargetGeometryType.COYOTE)
}

/**
 * Tactical target dimension specification in centimeters with exact polygonal hit evaluation.
 */
@Serializable
data class TargetDimensions(
    val type: TargetGeometryType,
    val widthCm: Float,
    val heightCm: Float,
    val isCircular: Boolean = false,
    val aspectAngleDegrees: Float = 0.0f,
    val isHuntingVital: Boolean = false
) {
    /**
     * Evaluates whether an impact at (xCm, yCm) relative to target center is a HIT.
     * Incorporates exact polygonal geometry for NATO E-Type and IPSC Full,
     * as well as aspect yaw angle foreshortening (W_eff = W * cos(theta)).
     */
    fun isHit(xCm: Float, yCm: Float): Boolean {
        val aspectRad = Math.toRadians(aspectAngleDegrees.toDouble()).toFloat()
        val cosAspect = cos(aspectRad).coerceAtLeast(0.05f)
        val effHalfW = (widthCm / 2f) * cosAspect
        val halfH = heightCm / 2f
        val absX = abs(xCm)

        return when (type) {
            TargetGeometryType.CIRCULAR_GONG,
            TargetGeometryType.WHITETAIL_DEER,
            TargetGeometryType.ELK,
            TargetGeometryType.COYOTE -> {
                // Elliptical boundary under aspect angle: (x / effHalfW)^2 + (y / halfH)^2 <= 1.0
                val normX = xCm / effHalfW
                val normY = yCm / halfH
                (normX * normX + normY * normY) <= 1.0f
            }
            TargetGeometryType.IPSC_A_ZONE -> {
                absX <= effHalfW && abs(yCm) <= halfH
            }
            TargetGeometryType.IPSC_FULL_SILHOUETTE -> {
                // IPSC Full: Total height = 75 cm (y in [-37.5, +37.5])
                // Body: y in [-37.5, +22.5], width = 45 cm
                // Head: y in [+22.5, +37.5], width = 15 cm
                val headHalfW = 7.5f * cosAspect
                when {
                    yCm in -37.5f..22.5f -> absX <= effHalfW
                    yCm in 22.5f..37.5f -> absX <= headHalfW
                    else -> false
                }
            }
            TargetGeometryType.NATO_E_TYPE -> {
                // NATO E-Type: Total height = 100 cm (y in [-50, +50])
                // Lower Torso: y in [-50, +25], width = 50 cm
                // Shoulders: y in [+25, +35], width tapers from 50 cm to 25 cm
                // Head: y in [+35, +50], width = 25 cm
                val headHalfW = 12.5f * cosAspect
                when {
                    yCm in -50.0f..25.0f -> absX <= effHalfW
                    yCm in 25.0f..35.0f -> {
                        val shoulderWidthFactor = 1.0f - ((yCm - 25.0f) / 10.0f) * 0.5f
                        absX <= (effHalfW * shoulderWidthFactor)
                    }
                    yCm in 35.0f..50.0f -> absX <= headHalfW
                    else -> false
                }
            }
        }
    }

    companion object {
        val IPSC_A = TargetDimensions(TargetGeometryType.IPSC_A_ZONE, widthCm = 15f, heightCm = 28f)
        val IPSC_FULL = TargetDimensions(TargetGeometryType.IPSC_FULL_SILHOUETTE, widthCm = 45f, heightCm = 75f)
        val GONG_12_INCH = TargetDimensions(TargetGeometryType.CIRCULAR_GONG, widthCm = 30.48f, heightCm = 30.48f, isCircular = true)
        val NATO_E = TargetDimensions(TargetGeometryType.NATO_E_TYPE, widthCm = 50f, heightCm = 100f)
        val WHITETAIL = TargetDimensions(TargetGeometryType.WHITETAIL_DEER, widthCm = 25.4f, heightCm = 25.4f, isCircular = true, isHuntingVital = true)
        val ELK = TargetDimensions(TargetGeometryType.ELK, widthCm = 38.1f, heightCm = 38.1f, isCircular = true, isHuntingVital = true)
        val COYOTE = TargetDimensions(TargetGeometryType.COYOTE, widthCm = 15.24f, heightCm = 15.24f, isCircular = true, isHuntingVital = true)

        fun forType(type: TargetGeometryType): TargetDimensions = when (type) {
            TargetGeometryType.IPSC_A_ZONE -> IPSC_A
            TargetGeometryType.IPSC_FULL_SILHOUETTE -> IPSC_FULL
            TargetGeometryType.CIRCULAR_GONG -> GONG_12_INCH
            TargetGeometryType.NATO_E_TYPE -> NATO_E
            TargetGeometryType.WHITETAIL_DEER -> WHITETAIL
            TargetGeometryType.ELK -> ELK
            TargetGeometryType.COYOTE -> COYOTE
        }

        fun forSilhouette(silhouette: WezTargetSilhouette): TargetDimensions = when (silhouette) {
            WezTargetSilhouette.IPSC_A_ZONE -> IPSC_A
            WezTargetSilhouette.IPSC_FULL -> IPSC_FULL
            WezTargetSilhouette.NATO_E_TYPE -> NATO_E
            WezTargetSilhouette.GONG_12_INCH -> GONG_12_INCH
            WezTargetSilhouette.WHITETAIL_DEER_VITALS -> WHITETAIL
            WezTargetSilhouette.ELK_VITALS -> ELK
            WezTargetSilhouette.COYOTE_VITALS -> COYOTE
        }
    }
}

/**
 * Method of precision group measurement used to derive the radial population standard deviation.
 */
@Serializable
enum class PrecisionInputBasis(val displayName: String, val divisor: Float) {
    EXTREME_SPREAD_3_SHOT("3-Shot Extreme Spread", 2.41f),
    EXTREME_SPREAD_5_SHOT("5-Shot Extreme Spread", 3.02f),
    EXTREME_SPREAD_10_SHOT("10-Shot Extreme Spread", 3.68f),
    MEAN_RADIUS("Mean Radius", 1.2533f)
}

/**
 * Optical aiming method: continuous reticle hold versus discrete turret dial clicks with truncation bias.
 */
@Serializable
enum class AimingMethod {
    RETICLE_HOLD, // Continuous alignment (zero truncation bias)
    TURRET_DIAL   // Discrete click rounding (introduces systematic offset)
}

/**
 * Real-world field uncertainty standard deviations for Monte Carlo dispersion simulation.
 * Supports up to 12 distinct physical uncertainty parameters with backward-compatible defaults.
 */
@Serializable
data class WezUncertainties(
    val muzzleVelocitySdFps: Float = 15.0f,     // Chrono SD / Powder variability
    val rangeErrorSdPercent: Float = 2.0f,      // LRF / range estimation error (e.g. 2% at 800m = 16m)
    val windSpeedSdMps: Float = 1.2f,           // Wind call uncertainty (approx 2.5 mph)
    val windAngleSdDegrees: Float = 15.0f,      // Wind direction reading uncertainty
    val riflePrecisionMoa: Float = 0.75f,       // Mechanical gun + ammo extreme spread
    val cantErrorSdDegrees: Float = 1.0f,       // Shooter cant bubble level jitter
    // ELR & Frontier parameters
    val downrangeWindSdMps: Float = 1.8f,       // Downrange wind call uncertainty
    val ballisticCoefficientSdPercent: Float = 1.0f, // Lot-to-lot BC / form factor variation
    val powderTempSdFahrenheit: Float = 3.0f,   // Powder temperature / chamber soak uncertainty
    val stationPressureSdHpa: Float = 3.0f,     // Atmospheric pressure sensor uncertainty
    val inclinationSdDegrees: Float = 0.5f,     // Slant angle / incline sensor uncertainty
    val azimuthSdDegrees: Float = 2.0f,         // Compass heading uncertainty
    val precisionBasis: PrecisionInputBasis = PrecisionInputBasis.EXTREME_SPREAD_5_SHOT,
    val aimingMethod: AimingMethod = AimingMethod.TURRET_DIAL,
    val targetAspectAngleDegrees: Float = 0.0f, // Target obliquity / yaw angle
    val terrainClutterEnabled: Boolean = false  // LRF beam divergence & terrain clutter
)

/**
 * Pre-calibrated field confidence presets matching Applied Ballistics standards.
 */
@Serializable
enum class WezConfidencePreset(val displayName: String) {
    HIGH("High Confidence (Radar / LRF / Kestrel)"),
    MEDIUM("Medium Confidence (Chrono / Standard LRF)"),
    LOW("Low Confidence (Factory Ammo / Reticle Milling)"),
    CUSTOM("Custom User Overrides")
}

/**
 * Wilson score binomial confidence interval for statistical hit probability.
 */
@Serializable
data class WilsonConfidenceInterval(
    val pointEstimatePercent: Float = 0f,
    val lowerBoundPercent: Float = 0f,
    val upperBoundPercent: Float = 0f,
    val marginOfErrorPercent: Float = 0f
) {
    val displayText: String
        get() = "${"%.1f".format(pointEstimatePercent)}% (±${"%.1f".format(marginOfErrorPercent)}%)"
}

/**
 * 2D confidence dispersion ellipse parameters computed from the sample covariance matrix.
 */
@Serializable
data class WezConfidenceEllipse(
    val semiMajorAxisCm: Float = 0f,
    val semiMinorAxisCm: Float = 0f,
    val tiltAngleDegrees: Float = 0f,
    val confidencePercent: Int = 50 // 50 or 90
)

/**
 * Horizontal Pareto attribution isolating horizontal miss drivers with cumulative sum.
 */
@Serializable
data class HorizontalParetoBreakdown(
    val windSpeedPercent: Float = 0f,
    val windAnglePercent: Float = 0f,
    val cantPercent: Float = 0f,
    val riflePrecisionPercent: Float = 0f,
    val azimuthCoriolisPercent: Float = 0f
) {
    val cumulativePercents: List<Float>
        get() {
            val list = listOf(windSpeedPercent, windAnglePercent, cantPercent, riflePrecisionPercent, azimuthCoriolisPercent)
            var cum = 0f
            return list.map { cum += it; cum }
        }
}

/**
 * Vertical Pareto attribution isolating vertical miss drivers with cumulative sum.
 */
@Serializable
data class VerticalParetoBreakdown(
    val rangeErrorPercent: Float = 0f,
    val muzzleVelocityPercent: Float = 0f,
    val aerodynamicJumpPercent: Float = 0f,
    val dragFactorPercent: Float = 0f,
    val temperaturePercent: Float = 0f,
    val pressurePercent: Float = 0f,
    val inclinationPercent: Float = 0f,
    val riflePrecisionPercent: Float = 0f,
    val eotvosAzimuthPercent: Float = 0f
) {
    val cumulativePercents: List<Float>
        get() {
            val list = listOf(
                rangeErrorPercent,
                muzzleVelocityPercent,
                aerodynamicJumpPercent,
                dragFactorPercent,
                temperaturePercent,
                pressurePercent,
                inclinationPercent,
                riflePrecisionPercent,
                eotvosAzimuthPercent
            )
            var cum = 0f
            return list.map { cum += it; cum }
        }
}

/**
 * Individual point along the continuous 100y-1500y probability of hit vs distance curve.
 */
@Serializable
data class WezDistanceCurvePoint(
    val distanceMeters: Float,
    val distanceYards: Float,
    val hitProbabilityPercent: Float,
    val machNumber: Float,
    val transonicState: TransonicState = TransonicState.SUPERSONIC
)

/**
 * Sensitivity percentage attribution breakdown identifying which uncertainty driver causes the most misses.
 */
@Serializable
data class WezSensitivityAttribution(
    val windPercent: Float = 0.0f,
    val velocityPercent: Float = 0.0f,
    val rangePercent: Float = 0.0f,
    val precisionPercent: Float = 0.0f
)

/**
 * Output metrics from a Weapon Employment Zone (WEZ) simulation.
 */
@Serializable
data class WezSimulationResult(
    val totalRounds: Int = 1000,
    val hitsCount: Int,
    val hitProbabilityPercent: Float,
    val dangerSpaceMeters: Float,
    val primaryMissFactor: String,
    val elevationSpreadCm: Float,
    val windageSpreadCm: Float,
    val hitRatioText: String = "$hitsCount / $totalRounds hits (${"%.1f".format(hitProbabilityPercent)}%)",
    val impactCoordinatesPacked: FloatArray = FloatArray(0),
    val sensitivityAttribution: WezSensitivityAttribution = WezSensitivityAttribution(),
    val wilsonInterval: WilsonConfidenceInterval = WilsonConfidenceInterval(hitProbabilityPercent, hitProbabilityPercent, hitProbabilityPercent, 0f),
    val ellipse50: WezConfidenceEllipse = WezConfidenceEllipse(),
    val ellipse90: WezConfidenceEllipse = WezConfidenceEllipse(),
    val horizontalPareto: HorizontalParetoBreakdown = HorizontalParetoBreakdown(),
    val verticalPareto: VerticalParetoBreakdown = VerticalParetoBreakdown(),
    val distanceCurve: List<WezDistanceCurvePoint> = emptyList()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as WezSimulationResult
        if (totalRounds != other.totalRounds) return false
        if (hitsCount != other.hitsCount) return false
        if (hitProbabilityPercent != other.hitProbabilityPercent) return false
        if (dangerSpaceMeters != other.dangerSpaceMeters) return false
        if (primaryMissFactor != other.primaryMissFactor) return false
        if (elevationSpreadCm != other.elevationSpreadCm) return false
        if (windageSpreadCm != other.windageSpreadCm) return false
        if (!impactCoordinatesPacked.contentEquals(other.impactCoordinatesPacked)) return false
        if (sensitivityAttribution != other.sensitivityAttribution) return false
        if (wilsonInterval != other.wilsonInterval) return false
        if (ellipse50 != other.ellipse50) return false
        if (ellipse90 != other.ellipse90) return false
        if (horizontalPareto != other.horizontalPareto) return false
        if (verticalPareto != other.verticalPareto) return false
        if (distanceCurve != other.distanceCurve) return false
        return true
    }

    override fun hashCode(): Int {
        var result = totalRounds
        result = 31 * result + hitsCount
        result = 31 * result + hitProbabilityPercent.hashCode()
        result = 31 * result + dangerSpaceMeters.hashCode()
        result = 31 * result + primaryMissFactor.hashCode()
        result = 31 * result + elevationSpreadCm.hashCode()
        result = 31 * result + windageSpreadCm.hashCode()
        result = 31 * result + impactCoordinatesPacked.contentHashCode()
        result = 31 * result + sensitivityAttribution.hashCode()
        result = 31 * result + wilsonInterval.hashCode()
        result = 31 * result + ellipse50.hashCode()
        result = 31 * result + ellipse90.hashCode()
        result = 31 * result + horizontalPareto.hashCode()
        result = 31 * result + verticalPareto.hashCode()
        result = 31 * result + distanceCurve.hashCode()
        return result
    }
}
