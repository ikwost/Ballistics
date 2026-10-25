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
    ): WezSimulationResult = simulateCancellable(
        nominalSolution, targetDistanceMeters, targetDimensions, uncertainties,
        nominalWindSpeedMps, randomSeed, checkActive = {}
    )

    internal fun simulateCancellable(
        nominalSolution: SniperFiringSolution,
        targetDistanceMeters: Float,
        targetDimensions: TargetDimensions,
        uncertainties: WezUncertainties,
        nominalWindSpeedMps: Float = 4.47f,
        randomSeed: Long = 42L,
        checkActive: () -> Unit
    ): WezSimulationResult {
        checkActive()
        validateUncertainties(uncertainties)
        require(targetDistanceMeters.isFinite() && targetDistanceMeters > 0f) { "WEZ range must be finite and positive" }
        validateTarget(targetDimensions)
        checkActive()
        val targetContour = checkNotNull(TargetContour.prepare(targetDimensions))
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

        val sampleMoments = WezSampleMoments()

        val packedImpacts = FloatArray(totalRounds * 2)

        for (i in 0 until totalRounds) {
            checkActive()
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
            sampleMoments.add(xCm, yCm)

            sumAbsX += abs(offsetX)
            sumAbsY += abs(offsetY)

            require(sumAbsX.isFinite() && sumAbsY.isFinite() && sampleMoments.hasFiniteMoments()) { "WEZ sample statistics overflow" }

            // Evaluate exact polygonal / aspect-foreshortened hit boundary
            val isHit = targetContour.contains(xCm, yCm)

            if (isHit) {
                hitsCount++
            } else {
                if (abs(offsetY) > (targetHeightM / 2f)) missByElevationCount++
                if (abs(offsetX) > (targetWidthM / 2f)) missByWindageCount++
            }
        }

        checkActive()
        val hitProb = (hitsCount.toFloat() / totalRounds) * 100f
        val avgSpreadXCm = (sumAbsX / totalRounds) * 200f
        val avgSpreadYCm = (sumAbsY / totalRounds) * 200f

        val wilsonInterval = calculateWezWilsonInterval(hitsCount, totalRounds, hitProb)
        val lowerBound = wilsonInterval.lowerBoundPercent
        val upperBound = wilsonInterval.upperBoundPercent

        val momentsResult = sampleMoments.finish(totalRounds)
        val ellipse50 = momentsResult.ellipse50
        val ellipse90 = momentsResult.ellipse90

        // Analytical variance of represented gains, before Float sample quantization.
        val varWindX = squaredWezEffect(sigmaWindMps, dX_dW)
        val cantX = (sigmaCantDeg * 0.01745f) * (nominalSolution.elevationMil / 1000f) * targetDistM
        val cantY = (sigmaCantDeg * 0.01745f) * (nominalSolution.windageMilAvg / 1000f) * targetDistM
        val varCantX = finiteWezVariance(cantX.toDouble() * cantX.toDouble())
        val varCantY = finiteWezVariance(cantY.toDouble() * cantY.toDouble())
        val varPrecX = squaredWezEffect(sigmaMechM, 1f)
        val varAzX = squaredWezEffect(sigmaAzDeg, dX_dAz)
        val varTotalH = wezVarianceTotal(varWindX, varCantX, varPrecX, varAzX)

        val horizontalPareto = HorizontalParetoBreakdown(
            windSpeedPercent = wezVariancePercent(varWindX, varTotalH),
            windAnglePercent = 0f,
            cantPercent = wezVariancePercent(varCantX, varTotalH),
            riflePrecisionPercent = wezVariancePercent(varPrecX, varTotalH),
            azimuthCoriolisPercent = wezVariancePercent(varAzX, varTotalH)
        )

        val varRangeY = rangeDisplacementVariance(dY_dR.toDouble(), (0.5f * d2Y_dR2).toDouble(),
            sigmaRangeM.toDouble(), uncertainties.terrainClutterEnabled)
        val varMvY = squaredWezEffect(sigmaMvFps, dY_dMv)
        val varAjY = squaredWezEffect(sigmaWindMps, dY_dCrosswind_AJ)
        val varBcY = squaredWezEffect(sigmaBcPercent, dY_dBc)
        val varTempY = squaredWezEffect(sigmaTempF, dY_dTemp)
        val varPressY = squaredWezEffect(sigmaPressHpa, dY_dPress)
        val varIncY = squaredWezEffect(sigmaIncDeg, dY_dInc)
        val varPrecY = varPrecX
        val varAzY = squaredWezEffect(sigmaAzDeg, dY_dAz)
        val varTotalV = wezVarianceTotal(varRangeY, varMvY, varAjY, varBcY, varTempY,
            varPressY, varIncY, varPrecY, varAzY, varCantY)

        val verticalPareto = VerticalParetoBreakdown(
            rangeErrorPercent = wezVariancePercent(varRangeY, varTotalV),
            muzzleVelocityPercent = wezVariancePercent(varMvY, varTotalV),
            aerodynamicJumpPercent = wezVariancePercent(varAjY, varTotalV),
            dragFactorPercent = wezVariancePercent(varBcY, varTotalV),
            temperaturePercent = wezVariancePercent(varTempY, varTotalV),
            pressurePercent = wezVariancePercent(varPressY, varTotalV),
            inclinationPercent = wezVariancePercent(varIncY, varTotalV),
            riflePrecisionPercent = wezVariancePercent(varPrecY, varTotalV),
            eotvosAzimuthPercent = wezVariancePercent(varAzY, varTotalV)
        )

        val primaryMissFactor = selectWezVarianceDriver(doubleArrayOf(
            varWindX + varAjY, varCantX + varCantY, varPrecX + varPrecY, varAzX + varAzY,
            varRangeY, varMvY, varBcY, varTempY, varPressY, varIncY
        )).token
        val attribution = WezSensitivityAttribution(
            windPercent = wezVariancePercent(varWindX, varTotalH),
            velocityPercent = wezVariancePercent(varMvY, varTotalV),
            rangePercent = wezVariancePercent(varRangeY, varTotalV),
            precisionPercent = wezVariancePercent(varPrecX, varTotalH)
        )
        requireFinite(hitProb, avgSpreadXCm, avgSpreadYCm, lowerBound, upperBound,
            ellipse50.semiMajorAxisCm, ellipse50.semiMinorAxisCm, ellipse90.semiMajorAxisCm, ellipse90.semiMinorAxisCm,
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

        checkActive()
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
     * Distance-dependent predictions are unavailable until a supported trajectory model exists.
     * The public entry point is retained for compatibility; no synthetic curve is published.
     */
    fun calculateDistanceCurve(
        nominalSolution: SniperFiringSolution,
        targetDimensions: TargetDimensions,
        uncertainties: WezUncertainties
    ): List<WezDistanceCurvePoint> {
        validateUncertainties(uncertainties)
        validateTarget(targetDimensions)
        return emptyList()
    }

    private fun requireFinite(vararg values: Float) {
        require(values.all { it.isFinite() }) { "WEZ input or derived value is nonfinite" }
    }

    private fun validateTarget(target: TargetDimensions) {
        requireFinite(target.widthCm, target.heightCm, target.aspectAngleDegrees)
        require(target.widthCm > 0f && target.heightCm > 0f) { "WEZ target dimensions must be positive" }
        require(abs(target.aspectAngleDegrees) < 90f) { "WEZ target aspect must be within (-90, 90) degrees" }
    }

    private fun validateUncertainties(u: WezUncertainties) {
        val deviations = floatArrayOf(u.muzzleVelocitySdFps, u.rangeErrorSdPercent, u.windSpeedSdMps,
            u.windAngleSdDegrees, u.riflePrecisionMoa, u.cantErrorSdDegrees, u.downrangeWindSdMps,
            u.ballisticCoefficientSdPercent, u.powderTempSdFahrenheit, u.stationPressureSdHpa,
            u.inclinationSdDegrees, u.azimuthSdDegrees)
        require(deviations.all { it.isFinite() && it >= 0f }) { "WEZ deviations must be finite and nonnegative" }
    }

}
