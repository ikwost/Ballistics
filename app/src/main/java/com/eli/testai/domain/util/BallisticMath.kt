package com.eli.testai.domain.util

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.model.BulletImpact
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

    const val MOA_FACTOR_AT_100_YARDS = 1.04719755f // 1 MOA in inches at 100 yards
    const val MIL_FACTOR_AT_100_YARDS = 3.6f        // 1 MIL in inches at 100 yards

    fun calculateRefPixelsPerInch(
        p1: Offset,
        p2: Offset,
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
        centerPoint: Offset,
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

    fun calculateExpectedTrajectoryOffset(
        distanceYards: Float,
        zeroDistanceYards: Float,
        sightHeightInches: Float
    ): Float {
        val dt = distanceYards
        val dz = zeroDistanceYards.coerceAtLeast(1.0f)
        return if (dt < dz) {
            -sightHeightInches * (1.0f - (dt / dz))
        } else {
            0.0f
        }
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
fun Float.yardsToMeters(): Float = this * 0.9144f
fun Float.metersToYards(): Float = this / 0.9144f
fun Float.fpsToMps(): Float = this * 0.3048f
fun Float.mpsToFps(): Float = this / 0.3048f

fun Float.roundToDecimals(decimals: Int): String {
    val pattern = "%.${decimals.coerceAtLeast(0)}f"
    return String.format(java.util.Locale.US, pattern, this)
}

