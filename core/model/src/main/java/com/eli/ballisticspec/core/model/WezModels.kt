package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable

/**
 * Standard tactical target shapes and steel silhouettes for WEZ probability analysis.
 */
@Serializable
enum class TargetGeometryType {
    IPSC_A_ZONE,          // 15 cm wide x 28 cm high
    IPSC_FULL_SILHOUETTE, // 45 cm wide x 75 cm high
    CIRCULAR_GONG,        // 30 cm (12 inch) circular steel plate
    NATO_E_TYPE           // 50 cm wide x 100 cm high torso
}

/**
 * Tactical target dimension specification in centimeters.
 */
@Serializable
data class TargetDimensions(
    val type: TargetGeometryType,
    val widthCm: Float,
    val heightCm: Float,
    val isCircular: Boolean = false
) {
    companion object {
        val IPSC_A = TargetDimensions(TargetGeometryType.IPSC_A_ZONE, widthCm = 15f, heightCm = 28f)
        val IPSC_FULL = TargetDimensions(TargetGeometryType.IPSC_FULL_SILHOUETTE, widthCm = 45f, heightCm = 75f)
        val GONG_12_INCH = TargetDimensions(TargetGeometryType.CIRCULAR_GONG, widthCm = 30.48f, heightCm = 30.48f, isCircular = true)
        val NATO_E = TargetDimensions(TargetGeometryType.NATO_E_TYPE, widthCm = 50f, heightCm = 100f)

        fun forType(type: TargetGeometryType): TargetDimensions = when (type) {
            TargetGeometryType.IPSC_A_ZONE -> IPSC_A
            TargetGeometryType.IPSC_FULL_SILHOUETTE -> IPSC_FULL
            TargetGeometryType.CIRCULAR_GONG -> GONG_12_INCH
            TargetGeometryType.NATO_E_TYPE -> NATO_E
        }
    }
}

/**
 * Real-world field uncertainty standard deviations for Monte Carlo dispersion simulation.
 */
@Serializable
data class WezUncertainties(
    val muzzleVelocitySdFps: Float = 15.0f,     // Chrono SD / Powder variability
    val rangeErrorSdPercent: Float = 2.0f,      // LRF / range estimation error (e.g. 2% at 800m = 16m)
    val windSpeedSdMps: Float = 1.2f,           // Wind call uncertainty (approx 2.5 mph)
    val windAngleSdDegrees: Float = 15.0f,      // Wind direction reading uncertainty
    val riflePrecisionMoa: Float = 0.75f,       // Mechanical gun + ammo extreme spread
    val cantErrorSdDegrees: Float = 1.0f        // Shooter cant bubble level jitter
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
 * Output metrics from a 1,000-pass Weapon Employment Zone (WEZ) simulation.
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
    val sensitivityAttribution: WezSensitivityAttribution = WezSensitivityAttribution()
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
        return result
    }
}
