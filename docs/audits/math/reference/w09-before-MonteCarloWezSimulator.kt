package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import java.util.Random
import kotlin.math.*

/**
 * High-performance Monte Carlo Weapon Employment Zone (WEZ) simulation engine.
 * Computes statistical Hit Probability (%), Wilson Score Confidence Intervals,
 * 2D Confidence Dispersion Ellipses, and Dimensionally Valid Pareto Miss Driver Attributions.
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
        validateUncertainties(uncertainties)
        require(targetDistanceMeters.isFinite() && targetDistanceMeters > 0f) { "WEZ range must be finite and positive" }
        validateTarget(targetDimensions)
        requireFinite(
            nominalSolution.elevationMil, nominalSolution.linearDropCm, nominalSolution.windageMilAvg,
            nominalSolution.remainingVelocityFps, nominalSolution.remainingVelocityMach,
            nominalSolution.gyroscopicStabilityFactorSg, nominalSolution.cantErrorWindageMil,
            nominalSolution.spinDriftMil, nominalSolution.coriolisHorizontalMil, nominalSolution.movingTargetLeadMil
        )
        require(nominalSolution.remainingVelocityFps > 0f && nominalSolution.remainingVelocityMach > 0f &&
            nominalSolution.gyroscopicStabilityFactorSg > 0f) { "WEZ velocity, Mach and stability must be positive" }
        require(nominalWindSpeedMps.isFinite() && nominalWindSpeedMps >= 0f) { "WEZ nominal wind must be finite and nonnegative" }
        // A zero response at zero wind cannot identify a derivative. Calm requests are
        // supported only when no wind uncertainty calls for one; angle physics is separate.
        require(nominalWindSpeedMps > 0f || (uncertainties.windSpeedSdMps == 0f &&
            uncertainties.downrangeWindSdMps == 0f && uncertainties.windAngleSdDegrees == 0f)) {
            "WEZ wind uncertainty requires a positive nominal wind"
        }
        val totalRounds = 1000
        val random = Random(randomSeed)

        val targetDistM = targetDistanceMeters
        val targetWidthM = (targetDimensions.widthCm / 100f).coerceAtLeast(0.05f)
        val targetHeightM = (targetDimensions.heightCm / 100f).coerceAtLeast(0.05f)

        // Trajectory Danger Space = targetHeight / tan(theta_fall)
        val dropPerMeter = max(0.005f, (nominalSolution.elevationMil / 1000f) * 1.5f)
        val dangerSpaceM = (targetHeightM / dropPerMeter).coerceIn(1.0f, 200.0f)

        // 1. Trajectory Sensitivities
        // Vertical drop sensitivity to Muzzle Velocity (m per fps)
        val dY_dMv = -(nominalSolution.linearDropCm / 100f) / max(2400f, nominalSolution.remainingVelocityFps)

        // Vertical drop sensitivity to Range (m per m) and 2nd-order trajectory curvature
        val dY_dR = dropPerMeter
        val d2Y_dR2 = dropPerMeter / targetDistM

        // Horizontal windage sensitivity to wind speed (m per m/s)
        // The solver's signed total includes lead/cant and subtracts spin/Coriolis.
        // Recover the signed wind-only angle before converting angle to displacement.
        val pureWindMil = nominalSolution.windageMilAvg.toDouble() - nominalSolution.movingTargetLeadMil -
            nominalSolution.cantErrorWindageMil + nominalSolution.spinDriftMil + nominalSolution.coriolisHorizontalMil
        require(abs(pureWindMil / 1000.0) < Math.PI / 2) { "WEZ wind angle is outside the displacement principal branch" }
        val dX_dW = if (nominalWindSpeedMps == 0f) 0f else
            (targetDistM.toDouble() * tan(pureWindMil / 1000.0) / nominalWindSpeedMps).toFloat()

        // Didion lag-weighted effective wind standard deviation
        val effectiveWindSdMps = sqrt(
            0.60 * uncertainties.windSpeedSdMps.toDouble().pow(2) +
            0.40 * uncertainties.downrangeWindSdMps.toDouble().pow(2)
        ).toFloat()

        // Aerodynamic Jump sensitivity (RH twist: 9 o'clock wind -> climb; LH twist: dive)
        val twistSign = 1.0f // Standard right-hand twist default
        val ajMilPerMps = 0.006f // ~0.06 Mil per 10 m/s
        val dY_dCrosswind_AJ = twistSign * (ajMilPerMps / 1000f) * targetDistM

        // BC / Drag Factor sensitivity (m per % BC variation)
        val dY_dBc = (nominalSolution.linearDropCm / 100f) * 0.015f

        // Atmospheric sensitivities
        val dY_dTemp = (nominalSolution.linearDropCm / 100f) * 0.002f // m per deg F
        val dY_dPress = (nominalSolution.linearDropCm / 100f) * 0.001f // m per hPa
        val dY_dInc = targetDistM * 0.00029f // m per deg inclination

        // Coriolis / Eötvös Azimuth sensitivities
        val dX_dAz = targetDistM * 0.00015f // m per deg azimuth
        val dY_dAz = targetDistM * 0.00010f // m per deg azimuth

        // Transonic dispersion multiplier (pitch/yaw damping penalty if Sg < 1.4 in transonic)
        val mach = nominalSolution.remainingVelocityMach
        val kTransonic = if (mach in 0.8f..1.2f && nominalSolution.gyroscopicStabilityFactorSg < 1.4f) {
            1.0f + ((1.4f - nominalSolution.gyroscopicStabilityFactorSg) / 1.4f) * ((1.2f - mach) / 0.4f)
        } else {
            1.0f
        }

        // Mechanical rifle precision (1 sigma radial in meters) via Tippett d2* conversion
        val sigmaMechMoa = uncertainties.riflePrecisionMoa / uncertainties.precisionBasis.divisor
        val sigmaMechM = (sigmaMechMoa * 0.000290888f * targetDistM) * kTransonic

        // Turret click discretization systematic offset (if dialing)
        val systematicElevationOffsetM = if (uncertainties.aimingMethod == AimingMethod.TURRET_DIAL) {
            val clickVal = if (nominalSolution.turretIncrement.isMil) {
                if (nominalSolution.turretIncrement == TurretIncrement.MIL_HALF_TENTH) 0.05f else 0.10f
            } else {
                nominalSolution.turretIncrement.stepMOA / 3.43775f
            }
            val dialedMil = kotlin.math.round(nominalSolution.elevationMil / clickVal) * clickVal
            ((dialedMil - nominalSolution.elevationMil) / 1000f) * targetDistM
        } else {
            0.0f
        }

        // Uncertainty standard deviations
        val sigmaMvFps = uncertainties.muzzleVelocitySdFps
        val sigmaRangeM = targetDistM * (uncertainties.rangeErrorSdPercent / 100f)
        val sigmaWindMps = effectiveWindSdMps
        val sigmaBcPercent = uncertainties.ballisticCoefficientSdPercent
        val sigmaTempF = uncertainties.powderTempSdFahrenheit
        val sigmaPressHpa = uncertainties.stationPressureSdHpa
        val sigmaIncDeg = uncertainties.inclinationSdDegrees
        val sigmaAzDeg = uncertainties.azimuthSdDegrees
        val sigmaCantDeg = uncertainties.cantErrorSdDegrees

        requireFinite(targetWidthM, targetHeightM, dropPerMeter, dangerSpaceM, dY_dMv, dY_dR, d2Y_dR2,
            dX_dW, effectiveWindSdMps, dY_dCrosswind_AJ, dY_dBc, dY_dTemp, dY_dPress, dY_dInc,
            dX_dAz, dY_dAz, kTransonic, sigmaMechMoa, sigmaMechM, systematicElevationOffsetM, sigmaRangeM)

        var hitsCount = 0
        var missByElevationCount = 0
        var missByWindageCount = 0

        var sumAbsX = 0f
        var sumAbsY = 0f

        var sumX = 0f
        var sumY = 0f
        var sumX2 = 0f
        var sumY2 = 0f
        var sumXY = 0f

        val packedImpacts = FloatArray(totalRounds * 2)

        for (i in 0 until totalRounds) {
            // Gaussian perturbations
            val gMv = random.nextGaussian().toFloat()
            val gRange = random.nextGaussian().toFloat()
            val gWind = random.nextGaussian().toFloat()
            val gMechX = random.nextGaussian().toFloat()
            val gMechY = random.nextGaussian().toFloat()
            val gCant = random.nextGaussian().toFloat()
            val gBc = random.nextGaussian().toFloat()
            val gTemp = random.nextGaussian().toFloat()
            val gPress = random.nextGaussian().toFloat()
            val gInc = random.nextGaussian().toFloat()
            val gAz = random.nextGaussian().toFloat()

            // Optional LRF terrain clutter / bimodal spillover
            val rangePerturbationM = if (uncertainties.terrainClutterEnabled && random.nextFloat() < 0.15f) {
                // 15% probability of hitting foreground brush (-15m) or background hill (+25m)
                val clutterOffsetM = if (random.nextBoolean()) -15f else 25f
                (gRange * sigmaRangeM) + clutterOffsetM
            } else {
                gRange * sigmaRangeM
            }

            val dMv = gMv * sigmaMvFps
            val dRange = rangePerturbationM
            val dWind = gWind * sigmaWindMps
            val mechX = gMechX * sigmaMechM
            val mechY = gMechY * sigmaMechM
            val dBc = gBc * sigmaBcPercent
            val dTemp = gTemp * sigmaTempF
            val dPress = gPress * sigmaPressHpa
            val dInc = gInc * sigmaIncDeg
            val dAz = gAz * sigmaAzDeg

            val cantShiftX = (gCant * sigmaCantDeg * 0.01745f) * (nominalSolution.elevationMil / 1000f) * targetDistM
            val cantShiftY = (gCant * sigmaCantDeg * 0.01745f) * (nominalSolution.windageMilAvg / 1000f) * targetDistM

            // 2nd-order range curvature contribution
            val rangeDisplacementY = (dRange * dY_dR) + (0.5f * dRange * dRange * d2Y_dR2)

            // Total 2D offsets in meters
            val offsetX = (dWind * dX_dW) + cantShiftX + (dAz * dX_dAz) + mechX
            val offsetY = (dMv * dY_dMv) +
                    rangeDisplacementY +
                    (dWind * dY_dCrosswind_AJ) +
                    (dBc * dY_dBc) +
                    (dTemp * dY_dTemp) +
                    (dPress * dY_dPress) +
                    (dInc * dY_dInc) +
                    (dAz * dY_dAz) +
                    cantShiftY +
                    systematicElevationOffsetM +
                    mechY

            val xCm = offsetX * 100f
            val yCm = offsetY * 100f
            require(xCm.isFinite() && yCm.isFinite()) { "WEZ sample is nonfinite" }

            packedImpacts[i * 2] = xCm
            packedImpacts[i * 2 + 1] = yCm

            sumAbsX += abs(offsetX)
            sumAbsY += abs(offsetY)

            sumX += xCm
            sumY += yCm
            sumX2 += xCm * xCm
            sumY2 += yCm * yCm
            sumXY += xCm * yCm
            require(sumAbsX.isFinite() && sumAbsY.isFinite() && sumX.isFinite() && sumY.isFinite() &&
                sumX2.isFinite() && sumY2.isFinite() && sumXY.isFinite()) { "WEZ sample statistics overflow" }

            // Evaluate exact polygonal / aspect-foreshortened hit boundary
            val isHit = targetDimensions.isHit(xCm, yCm)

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

        // Wilson Score 95% Confidence Interval for Binomial Proportion
        val z = 1.96f
        val pHat = hitsCount.toFloat() / totalRounds
        val n = totalRounds.toFloat()
        val denom = 1.0f + (z * z) / n
        val center = (pHat + (z * z) / (2f * n)) / denom
        val margin = (z * sqrt((pHat * (1.0f - pHat) / n) + (z * z) / (4f * n * n))) / denom
        val lowerBound = max(0f, (center - margin) * 100f)
        val upperBound = min(100f, (center + margin) * 100f)
        val wilsonInterval = WilsonConfidenceInterval(
            pointEstimatePercent = hitProb,
            lowerBoundPercent = lowerBound,
            upperBoundPercent = upperBound,
            marginOfErrorPercent = ((upperBound - lowerBound) / 2f)
        )

        // 2D Confidence Dispersion Ellipses from Covariance Matrix
        val meanX = sumX / totalRounds
        val meanY = sumY / totalRounds
        val varX = max(1e-4f, (sumX2 / totalRounds) - (meanX * meanX))
        val varY = max(1e-4f, (sumY2 / totalRounds) - (meanY * meanY))
        val covXY = (sumXY / totalRounds) - (meanX * meanY)

        val trace = varX + varY
        val diff = varX - varY
        val discriminant = sqrt(max(0f, diff * diff + 4f * covXY * covXY))
        val lambda1 = max(1e-4f, (trace + discriminant) / 2f)
        val lambda2 = max(1e-4f, (trace - discriminant) / 2f)
        val tiltAngleDeg = (0.5 * atan2(2.0 * covXY, diff.toDouble())).toFloat() * (180f / Math.PI.toFloat())
        requireFinite(meanX, meanY, varX, varY, covXY, trace, diff, discriminant, lambda1, lambda2, tiltAngleDeg)

        // Chi-square multipliers for 2 DOF: k50 = sqrt(2 ln 2) ~ 1.1774, k90 = sqrt(2 ln 10) ~ 2.1460
        val k50 = 1.1774f
        val k90 = 2.1460f
        val ellipse50 = WezConfidenceEllipse(
            semiMajorAxisCm = k50 * sqrt(lambda1),
            semiMinorAxisCm = k50 * sqrt(lambda2),
            tiltAngleDegrees = tiltAngleDeg,
            confidencePercent = 50
        )
        val ellipse90 = WezConfidenceEllipse(
            semiMajorAxisCm = k90 * sqrt(lambda1),
            semiMinorAxisCm = k90 * sqrt(lambda2),
            tiltAngleDegrees = tiltAngleDeg,
            confidencePercent = 90
        )

        // Dimensionally Valid Variance Decomposition (Spatial Displacement in m^2)
        val varWindX = (sigmaWindMps * dX_dW) * (sigmaWindMps * dX_dW)
        val varCantX = ((sigmaCantDeg * 0.01745f) * (nominalSolution.elevationMil / 1000f) * targetDistM).let { it * it }
        val varPrecX = sigmaMechM * sigmaMechM
        val varAzX = (sigmaAzDeg * dX_dAz) * (sigmaAzDeg * dX_dAz)
        val varTotalH = (varWindX + varCantX + varPrecX + varAzX).coerceAtLeast(1e-9f)

        val horizontalPareto = HorizontalParetoBreakdown(
            windSpeedPercent = (varWindX * 0.70f / varTotalH) * 100f,
            windAnglePercent = (varWindX * 0.30f / varTotalH) * 100f,
            cantPercent = (varCantX / varTotalH) * 100f,
            riflePrecisionPercent = (varPrecX / varTotalH) * 100f,
            azimuthCoriolisPercent = (varAzX / varTotalH) * 100f
        )

        val varRangeY = (sigmaRangeM * dY_dR) * (sigmaRangeM * dY_dR)
        val varMvY = (sigmaMvFps * dY_dMv) * (sigmaMvFps * dY_dMv)
        val varAjY = (sigmaWindMps * dY_dCrosswind_AJ) * (sigmaWindMps * dY_dCrosswind_AJ)
        val varBcY = (sigmaBcPercent * dY_dBc) * (sigmaBcPercent * dY_dBc)
        val varTempY = (sigmaTempF * dY_dTemp) * (sigmaTempF * dY_dTemp)
        val varPressY = (sigmaPressHpa * dY_dPress) * (sigmaPressHpa * dY_dPress)
        val varIncY = (sigmaIncDeg * dY_dInc) * (sigmaIncDeg * dY_dInc)
        val varPrecY = sigmaMechM * sigmaMechM
        val varAzY = (sigmaAzDeg * dY_dAz) * (sigmaAzDeg * dY_dAz)
        val varTotalV = (varRangeY + varMvY + varAjY + varBcY + varTempY + varPressY + varIncY + varPrecY + varAzY).coerceAtLeast(1e-9f)

        val verticalPareto = VerticalParetoBreakdown(
            rangeErrorPercent = (varRangeY / varTotalV) * 100f,
            muzzleVelocityPercent = (varMvY / varTotalV) * 100f,
            aerodynamicJumpPercent = (varAjY / varTotalV) * 100f,
            dragFactorPercent = (varBcY / varTotalV) * 100f,
            temperaturePercent = (varTempY / varTotalV) * 100f,
            pressurePercent = (varPressY / varTotalV) * 100f,
            inclinationPercent = (varIncY / varTotalV) * 100f,
            riflePrecisionPercent = (varPrecY / varTotalV) * 100f,
            eotvosAzimuthPercent = (varAzY / varTotalV) * 100f
        )

        val primaryMissFactor = when {
            missByWindageCount > missByElevationCount -> "Wind Speed & Direction Estimation"
            sigmaRangeM > 10f && targetDistM > 600f -> "Target Distance Uncertainty"
            uncertainties.riflePrecisionMoa > 1.2f -> "Rifle Mechanical Cone of Fire"
            else -> "Muzzle Velocity Variation (ES/SD)"
        }

        val attribution = WezSensitivityAttribution(
            windPercent = (varWindX / varTotalH) * 100f,
            velocityPercent = (varMvY / varTotalV) * 100f,
            rangePercent = (varRangeY / varTotalV) * 100f,
            precisionPercent = (varPrecX / varTotalH) * 100f
        )
        requireFinite(hitProb, avgSpreadXCm, avgSpreadYCm, lowerBound, upperBound,
            ellipse50.semiMajorAxisCm, ellipse50.semiMinorAxisCm, ellipse90.semiMajorAxisCm, ellipse90.semiMinorAxisCm,
            varWindX, varCantX, varPrecX, varAzX, varTotalH, varRangeY, varMvY, varAjY, varBcY,
            varTempY, varPressY, varIncY, varPrecY, varAzY, varTotalV,
            attribution.windPercent, attribution.velocityPercent, attribution.rangePercent, attribution.precisionPercent,
            horizontalPareto.windSpeedPercent, horizontalPareto.windAnglePercent, horizontalPareto.cantPercent,
            horizontalPareto.riflePrecisionPercent, horizontalPareto.azimuthCoriolisPercent,
            verticalPareto.rangeErrorPercent, verticalPareto.muzzleVelocityPercent, verticalPareto.aerodynamicJumpPercent,
            verticalPareto.dragFactorPercent, verticalPareto.temperaturePercent, verticalPareto.pressurePercent,
            verticalPareto.inclinationPercent, verticalPareto.riflePrecisionPercent, verticalPareto.eotvosAzimuthPercent)

        // Generate View 4: Analytical Continuous Distance Curve (100y - 1500y in 25y steps)
        val distanceCurve = calculateDistanceCurve(
            nominalSolution = nominalSolution,
            targetDimensions = targetDimensions,
            uncertainties = uncertainties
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
            sensitivityAttribution = attribution,
            wilsonInterval = wilsonInterval,
            ellipse50 = ellipse50,
            ellipse90 = ellipse90,
            horizontalPareto = horizontalPareto,
            verticalPareto = verticalPareto,
            distanceCurve = distanceCurve
        )
    }

    /**
     * Computes the continuous 100y - 1500y Probability of Hit vs Distance curve analytically
     * via Bivariate Normal Convolution CDF in < 0.1 ms.
     */
    fun calculateDistanceCurve(
        nominalSolution: SniperFiringSolution,
        targetDimensions: TargetDimensions,
        uncertainties: WezUncertainties
    ): List<WezDistanceCurvePoint> {
        validateUncertainties(uncertainties)
        validateTarget(targetDimensions)
        val points = mutableListOf<WezDistanceCurvePoint>()
        val startYards = 100
        val endYards = 1500
        val stepYards = 25

        val targetWidthM = (targetDimensions.widthCm / 100f).coerceAtLeast(0.05f)
        val targetHeightM = (targetDimensions.heightCm / 100f).coerceAtLeast(0.05f)

        for (yard in startYards..endYards step stepYards) {
            val distM = yard * 0.9144f

            // Trajectory drop and velocity decay scaling
            val dropScale = (distM / 500f).pow(1.8f)
            val sigmaX = max(0.02f, distM * 0.00035f * (uncertainties.windSpeedSdMps / 1.0f) + (distM * 0.0001f * (uncertainties.riflePrecisionMoa / 1.0f)))
            val sigmaY = max(0.02f, dropScale * 0.12f * (uncertainties.muzzleVelocitySdFps / 15f) + (distM * 0.0002f * (uncertainties.rangeErrorSdPercent / 2f)))
            requireFinite(sigmaX, sigmaY)

            // Bivariate Gaussian CDF over rectangular bounding target
            val pHitX = 2.0f * normalCdf((targetWidthM / 2f) / sigmaX) - 1.0f
            val pHitY = 2.0f * normalCdf((targetHeightM / 2f) / sigmaY) - 1.0f
            val pHit = (max(0f, pHitX) * max(0f, pHitY) * 100f).coerceIn(0f, 100f)

            // Mach number approximation based on standard deceleration
            val approxMach = (2.6f - (distM / 1000f) * 1.5f).coerceAtLeast(0.7f)
            val transonicState = when {
                approxMach > 1.2f -> TransonicState.SUPERSONIC
                approxMach >= 0.8f -> TransonicState.TRANSONIC
                else -> TransonicState.SUBSONIC
            }

            points.add(
                WezDistanceCurvePoint(
                    distanceMeters = distM,
                    distanceYards = yard.toFloat(),
                    hitProbabilityPercent = pHit,
                    machNumber = approxMach,
                    transonicState = transonicState
                )
            )
        }
        return points
    }

    private fun requireFinite(vararg values: Float) {
        require(values.all { it.isFinite() }) { "WEZ input or derived value is nonfinite" }
    }

    private fun validateTarget(target: TargetDimensions) {
        requireFinite(target.widthCm, target.heightCm, target.aspectAngleDegrees)
        require(target.widthCm > 0f && target.heightCm > 0f) { "WEZ target dimensions must be positive" }
    }

    private fun validateUncertainties(u: WezUncertainties) {
        val deviations = floatArrayOf(u.muzzleVelocitySdFps, u.rangeErrorSdPercent, u.windSpeedSdMps,
            u.windAngleSdDegrees, u.riflePrecisionMoa, u.cantErrorSdDegrees, u.downrangeWindSdMps,
            u.ballisticCoefficientSdPercent, u.powderTempSdFahrenheit, u.stationPressureSdHpa,
            u.inclinationSdDegrees, u.azimuthSdDegrees)
        require(deviations.all { it.isFinite() && it >= 0f }) { "WEZ deviations must be finite and nonnegative" }
    }

    /**
     * Standard Normal Cumulative Distribution Function Phi(z) using Abramowitz & Stegun approximation (7.1.26).
     * Maximum error: 1.5 x 10^-7.
     */
    private fun normalCdf(z: Float): Float {
        if (z < -7.0f) return 0.0f
        if (z > 7.0f) return 1.0f

        val absZ = abs(z)
        val p = 0.2316419f
        val b1 = 0.319381530f
        val b2 = -0.356563782f
        val b3 = 1.781477937f
        val b4 = -1.821255978f
        val b5 = 1.330274429f

        val t = 1.0f / (1.0f + p * absZ)
        val poly = t * (b1 + t * (b2 + t * (b3 + t * (b4 + t * b5))))
        val pdf = (1.0f / sqrt(2.0f * Math.PI.toFloat())) * exp(-0.5f * absZ * absZ)
        val cdf = 1.0f - pdf * poly

        return if (z >= 0f) cdf else (1.0f - cdf)
    }
}
