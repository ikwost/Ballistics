package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.PortableDecimalFormatter
import com.eli.ballisticspec.core.model.UnitConverterUtil
import kotlin.math.hypot
import kotlin.math.roundToInt

data class ExtremeSpreadResult(
    val extremeSpreadInches: Float,
    val extremeSpreadMOA: Float,
    val extremeSpreadMIL: Float,
    val indexA: Int,
    val indexB: Int
)

data class OffsetInches(
    val xInches: Float,
    val yInches: Float
)

/**
 * Pure domain mathematical utility for ballistic calculations.
 */
object BallisticMath {

    const val MOA_FACTOR_AT_100_YARDS = UnitConverterUtil.MOA_FACTOR_AT_100_YARDS
    const val MIL_FACTOR_AT_100_YARDS = UnitConverterUtil.MIL_FACTOR_AT_100_YARDS

    fun calculateRefPixelsPerInch(
        p1: PointF,
        p2: PointF,
        referenceLengthInches: Float
    ): Float {
        val pixelDist = hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble()).toFloat()
        if (pixelDist < 5.0f || referenceLengthInches <= 0f) return 0f
        return pixelDist / referenceLengthInches
    }

    fun inchesPerMOAAtDistance(distanceYards: Float): Float {
        val hundredYardMultiplier = (distanceYards / 100.0f).coerceAtLeast(0.001f)
        return MOA_FACTOR_AT_100_YARDS * hundredYardMultiplier
    }

    fun inchesPerMILAtDistance(distanceYards: Float): Float {
        val hundredYardMultiplier = (distanceYards / 100.0f).coerceAtLeast(0.001f)
        return MIL_FACTOR_AT_100_YARDS * hundredYardMultiplier
    }

    fun calculateExtremeSpread(
        impacts: List<BulletImpact>,
        pixelsPerInch: Float,
        distanceYards: Float
    ): ExtremeSpreadResult {
        if (impacts.isEmpty() || pixelsPerInch <= 0f) {
            return ExtremeSpreadResult(0f, 0f, 0f, 0, 0)
        }

        var maxDistancePixels = 0f
        var indexA = 0
        var indexB = 0

        for (i in impacts.indices) {
            for (j in i + 1 until impacts.size) {
                val dist = hypot(
                    (impacts[i].offset.x - impacts[j].offset.x).toDouble(),
                    (impacts[i].offset.y - impacts[j].offset.y).toDouble()
                ).toFloat()

                if (dist > maxDistancePixels) {
                    maxDistancePixels = dist
                    indexA = i
                    indexB = j
                }
            }
        }

        val extremeSpreadInches = maxDistancePixels / pixelsPerInch
        val inchesPerMOA = inchesPerMOAAtDistance(distanceYards)
        val inchesPerMIL = inchesPerMILAtDistance(distanceYards)

        return ExtremeSpreadResult(
            extremeSpreadInches = extremeSpreadInches,
            extremeSpreadMOA = extremeSpreadInches / inchesPerMOA,
            extremeSpreadMIL = extremeSpreadInches / inchesPerMIL,
            indexA = indexA,
            indexB = indexB
        )
    }

    fun calculateMeanPointOfImpact(
        impacts: List<BulletImpact>,
        centerPoint: PointF,
        pixelsPerInch: Float
    ): OffsetInches {
        if (impacts.isEmpty() || pixelsPerInch <= 0f) {
            return OffsetInches(0f, 0f)
        }

        val sumX = impacts.sumOf { it.offset.x.toDouble() }.toFloat()
        val sumY = impacts.sumOf { it.offset.y.toDouble() }.toFloat()
        val mpiXPixels = sumX / impacts.size
        val mpiYPixels = sumY / impacts.size

        val windageInches = (mpiXPixels - centerPoint.x) / pixelsPerInch
        val elevationInches = (centerPoint.y - mpiYPixels) / pixelsPerInch // Screen Y is inverted

        return OffsetInches(xInches = windageInches, yInches = elevationInches)
    }

    fun calculateMeanRadius(
        impacts: List<BulletImpact>,
        pixelsPerInch: Float
    ): Float {
        if (impacts.isEmpty() || pixelsPerInch <= 0f) return 0f
        val sumX = impacts.sumOf { it.offset.x.toDouble() }.toFloat()
        val sumY = impacts.sumOf { it.offset.y.toDouble() }.toFloat()
        val mpiX = sumX / impacts.size
        val mpiY = sumY / impacts.size

        val totalDistPixels = impacts.sumOf { imp ->
            hypot((imp.offset.x - mpiX).toDouble(), (imp.offset.y - mpiY).toDouble())
        }.toFloat()

        return (totalDistPixels / impacts.size) / pixelsPerInch
    }

    fun calculateSpreadDimensions(
        impacts: List<BulletImpact>,
        pixelsPerInch: Float
    ): Pair<Float, Float> {
        if (impacts.isEmpty() || pixelsPerInch <= 0f) return Pair(0f, 0f)
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE

        for (imp in impacts) {
            if (imp.offset.x < minX) minX = imp.offset.x
            if (imp.offset.x > maxX) maxX = imp.offset.x
            if (imp.offset.y < minY) minY = imp.offset.y
            if (imp.offset.y > maxY) maxY = imp.offset.y
        }

        val widthInches = (maxX - minX).coerceAtLeast(0f) / pixelsPerInch
        val heightInches = (maxY - minY).coerceAtLeast(0f) / pixelsPerInch
        return Pair(widthInches, heightInches)
    }

    fun calculateExpectedTrajectoryOffset(
        distanceYards: Float,
        zeroDistanceYards: Float,
        sightHeightInches: Float,
        velocityFps: Float? = null,
        ballisticCoefficient: Float? = null
    ): Float {
        if (kotlin.math.abs(distanceYards - zeroDistanceYards) < 0.5f) {
            return 0f
        }
        val effectiveVelocityFps = if (velocityFps != null && velocityFps > 100f) velocityFps else 2750f
        val effectiveMps = UnitConverterUtil.fpsToMps(effectiveVelocityFps)
        val effectiveBc = if (ballisticCoefficient != null && ballisticCoefficient > 0.01f) ballisticCoefficient else 0.243f

        val params = com.eli.ballisticspec.core.model.BallisticTrajectoryParams(
            zeroDistance = zeroDistanceYards,
            muzzleVelocityMps = effectiveMps,
            ballisticCoefficientG1 = effectiveBc,
            sightHeightInches = sightHeightInches,
            riserHeightInches = 0f,
            unitSystem = com.eli.ballisticspec.core.model.MeasurementUnitSystem.IMPERIAL,
            customDistances = listOf(distanceYards)
        )
        val trajectory = BallisticTrajectoryMath.calculateTrajectory(params)
        val matchingPoint = trajectory.points.find { it.distance == distanceYards }
        return matchingPoint?.deviationInches ?: 0f
    }

    fun calculateTurretClicks(
        moa: Float,
        stepMOA: Float
    ): Int {
        val validStep = stepMOA.coerceAtLeast(0.001f)
        return (moa / validStep).roundToInt()
    }
}

// Unit Conversion & Precision Rounding Extension Functions
fun Float.yardsToMeters(): Float = UnitConverterUtil.convertYardsToMeters(this)
fun Float.metersToYards(): Float = UnitConverterUtil.convertMetersToYards(this)
fun Float.fpsToMps(): Float = UnitConverterUtil.fpsToMps(this)
fun Float.mpsToFps(): Float = UnitConverterUtil.mpsToFps(this)

fun Float.roundToDecimals(decimals: Int): String {
    return if (isFinite()) PortableDecimalFormatter.formatFixedUs(toDouble(), decimals) else toString()
}
