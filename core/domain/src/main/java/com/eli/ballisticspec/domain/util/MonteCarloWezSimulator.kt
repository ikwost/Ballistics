package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.WezSimulationResult
import com.eli.ballisticspec.core.model.WezSensitivityAttribution
import com.eli.ballisticspec.core.model.WezUncertainties
import java.util.Random
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * High-performance Monte Carlo Weapon Employment Zone (WEZ) simulation engine.
 * Computes statistical Hit Probability (%) across 1,000 passes and evaluates Danger Space.
 */
object MonteCarloWezSimulator {

    /**
     * Executes 1,000-shot Monte Carlo probabilistic dispersion simulation.
     */
    fun simulate(
        nominalSolution: SniperFiringSolution,
        targetDistanceMeters: Float,
        targetDimensions: TargetDimensions,
        uncertainties: WezUncertainties,
        nominalWindSpeedMps: Float = 4.47f,
        randomSeed: Long = 42L
    ): WezSimulationResult {
        val totalRounds = 1000
        val random = Random(randomSeed)

        val targetDistM = targetDistanceMeters.coerceAtLeast(10f)
        val targetWidthM = (targetDimensions.widthCm / 100f).coerceAtLeast(0.05f)
        val targetHeightM = (targetDimensions.heightCm / 100f).coerceAtLeast(0.05f)
        val targetRadiusM = targetWidthM / 2f

        // Compute Trajectory Danger Space
        // Danger Space = targetHeight / tan(theta_fall)
        // Bullet fall rate at target distance: drop change per meter
        val dropPerMeter = max(0.005f, (nominalSolution.elevationMil / 1000f) * 1.5f)
        val dangerSpaceM = (targetHeightM / dropPerMeter).coerceIn(1.0f, 200.0f)

        // Trajectory Sensitivities
        // Vertical drop sensitivity to Muzzle Velocity (m per fps)
        val dY_dMv = -(nominalSolution.linearDropCm / 100f) / max(2400f, nominalSolution.remainingVelocityFps)
        // Vertical drop sensitivity to Range error (m per m)
        val dY_dR = dropPerMeter
        // Horizontal windage sensitivity to wind speed (m per m/s)
        val windBaseSpeed = nominalWindSpeedMps.coerceAtLeast(0.5f)
        val dX_dW = (nominalSolution.windageMilAvg / 1000f) * targetDistM / windBaseSpeed

        // Inherent mechanical rifle precision (1 sigma radius in meters)
        // 1 MOA = 0.000290888 rad -> sigma = MOA * 0.000290888 * targetDist / 2.5
        val sigmaMechM = (uncertainties.riflePrecisionMoa * 0.000290888f * targetDistM) / 2.5f

        // Uncertainty standard deviations in SI units
        val sigmaMvFps = uncertainties.muzzleVelocitySdFps
        val sigmaRangeM = targetDistM * (uncertainties.rangeErrorSdPercent / 100f)
        val sigmaWindMps = uncertainties.windSpeedSdMps

        var hitsCount = 0
        var missByElevationCount = 0
        var missByWindageCount = 0

        var sumAbsX = 0f
        var sumAbsY = 0f

        val packedImpacts = FloatArray(totalRounds * 2)

        for (i in 0 until totalRounds) {
            // Box-Muller Gaussian Perturbations
            val dMv = (random.nextGaussian().toFloat()) * sigmaMvFps
            val dRange = (random.nextGaussian().toFloat()) * sigmaRangeM
            val dWind = (random.nextGaussian().toFloat()) * sigmaWindMps

            val mechX = (random.nextGaussian().toFloat()) * sigmaMechM
            val mechY = (random.nextGaussian().toFloat()) * sigmaMechM

            val cantShiftX = (random.nextGaussian().toFloat()) * (uncertainties.cantErrorSdDegrees * 0.01745f) * (nominalSolution.elevationMil / 1000f) * targetDistM

            // Total 2D Impact Offsets from Center of Target (in meters)
            val offsetX = (dWind * dX_dW) + cantShiftX + mechX
            val offsetY = (dMv * dY_dMv) + (dRange * dY_dR) + mechY

            // Store in centimeters
            packedImpacts[i * 2] = offsetX * 100f
            packedImpacts[i * 2 + 1] = offsetY * 100f

            sumAbsX += abs(offsetX)
            sumAbsY += abs(offsetY)

            // Evaluate Hit Boundary
            val isHit = if (targetDimensions.isCircular) {
                hypot(offsetX.toDouble(), offsetY.toDouble()) <= targetRadiusM
            } else {
                abs(offsetX) <= (targetWidthM / 2f) && abs(offsetY) <= (targetHeightM / 2f)
            }

            if (isHit) {
                hitsCount++
            } else {
                if (abs(offsetY) > (targetHeightM / 2f)) missByElevationCount++
                if (abs(offsetX) > (targetWidthM / 2f)) missByWindageCount++
            }
        }

        val hitProb = (hitsCount.toFloat() / totalRounds) * 100f
        val avgSpreadXCm = (sumAbsX / totalRounds) * 200f
        val avgSpreadYCm = (sumAbsY / totalRounds) * 200f

        val primaryMissFactor = when {
            missByWindageCount > missByElevationCount -> "Wind Speed & Direction Estimation"
            sigmaRangeM > 10f && targetDistM > 600f -> "Target Distance Uncertainty"
            uncertainties.riflePrecisionMoa > 1.2f -> "Rifle Mechanical Cone of Fire"
            else -> "Muzzle Velocity Variation (ES/SD)"
        }

        val varWind = (sigmaWindMps * dX_dW) * (sigmaWindMps * dX_dW)
        val varMv = (sigmaMvFps * dY_dMv) * (sigmaMvFps * dY_dMv)
        val varRange = (sigmaRangeM * dY_dR) * (sigmaRangeM * dY_dR)
        val varPrecision = 2f * (sigmaMechM * sigmaMechM)

        val varTotal = (varWind + varMv + varRange + varPrecision).coerceAtLeast(1e-6f)
        val windPct = (varWind / varTotal) * 100f
        val mvPct = (varMv / varTotal) * 100f
        val rangePct = (varRange / varTotal) * 100f
        val precisionPct = (varPrecision / varTotal) * 100f

        val attribution = WezSensitivityAttribution(
            windPercent = windPct,
            velocityPercent = mvPct,
            rangePercent = rangePct,
            precisionPercent = precisionPct
        )

        return WezSimulationResult(
            totalRounds = totalRounds,
            hitsCount = hitsCount,
            hitProbabilityPercent = hitProb,
            dangerSpaceMeters = dangerSpaceM,
            primaryMissFactor = primaryMissFactor,
            elevationSpreadCm = avgSpreadYCm,
            windageSpreadCm = avgSpreadXCm,
            impactCoordinatesPacked = packedImpacts,
            sensitivityAttribution = attribution
        )
    }
}
