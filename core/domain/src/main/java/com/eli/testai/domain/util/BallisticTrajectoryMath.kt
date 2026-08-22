package com.eli.testai.domain.util

import com.eli.testai.core.model.BallisticTrajectoryParams
import com.eli.testai.core.model.BallisticTrajectoryResult
import com.eli.testai.core.model.DenseTrajectoryPoint
import com.eli.testai.core.model.TrajectoryPoint
import com.eli.testai.core.model.isMetric
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Domain Physics Utility for Exterior Ballistic Trajectory Calculations.
 * Uses point-mass aerodynamic drag & gravity drop integration for accurate trajectory calculation.
 */
object BallisticTrajectoryMath {

    private const val GRAVITY_MPS2 = 9.80665f // m/s^2
    private const val AIR_DENSITY_FACTOR = 0.0000412f // G1 baseline drag coefficient scaling

    /**
     * Compute full trajectory result for given parameters and distance list
     */
    fun calculateTrajectory(params: BallisticTrajectoryParams): BallisticTrajectoryResult {
        // Clamp parameters to realistic physical bounds for safe math
        val v0Mps = params.muzzleVelocityMps.coerceIn(50f, 2000f)
        val bcG1 = params.ballisticCoefficientG1.coerceIn(0.01f, 1.5f)
        val sightHeightInches = params.totalSightHeightInches.coerceIn(0.1f, 10f)
        val sightHeightMeters = UnitConverterUtil.inchesToCm(sightHeightInches) / 100f

        val zeroDistanceMeters = params.zeroDistanceMeters.coerceAtLeast(1.0f)
        val isMetric = params.unitSystem.isMetric

        // 1. Solve initial bore angle theta_bore so bullet hits LOS (y=0) at zeroDistanceMeters
        val thetaBore = solveBoreAngle(v0Mps, bcG1, sightHeightMeters, zeroDistanceMeters)

        // 2. Determine distance points to calculate
        val defaultDistancesMeters = if (isMetric) {
            listOf(25f, 50f, 100f, 200f, 300f)
        } else {
            listOf(25f, 50f, 100f, 200f, 300f).map { UnitConverterUtil.convertYardsToMeters(it) }
        }

        val customDistancesMeters = params.customDistances.map { dist ->
            if (isMetric) dist else UnitConverterUtil.convertYardsToMeters(dist)
        }

        val allDistancesMeters = (defaultDistancesMeters + customDistancesMeters + zeroDistanceMeters)
            .filter { it > 0f }
            .distinct()
            .sorted()

        // 3. Compute TrajectoryPoint for each distance
        val points = allDistancesMeters.map { distM ->
            computePointAtDistance(
                distM = distM,
                v0Mps = v0Mps,
                bcG1 = bcG1,
                sightHeightMeters = sightHeightMeters,
                thetaBore = thetaBore,
                params = params,
                zeroDistanceMeters = zeroDistanceMeters
            )
        }

        // 4. Compute Dense Curve Points from 0m to maxDistance for smooth chart rendering
        val maxDistM = (allDistancesMeters.maxOrNull() ?: 300f).coerceAtLeast(100f)
        val denseStepM = (maxDistM / 120f).coerceIn(1f, 5f) // ~120 fine-grained evaluation steps
        val denseCurvePoints = mutableListOf<DenseTrajectoryPoint>()
        var dM = 0f
        while (dM <= maxDistM + 0.1f) {
            val (yMeters, vMps, flightTimeSec) = integrateTrajectoryToDistance(dM, v0Mps, bcG1, sightHeightMeters, thetaBore)
            val devCm = yMeters * 100f
            val devIn = UnitConverterUtil.cmToInches(devCm)

            val evalDistM = dM.coerceAtLeast(0.1f)
            val angleRad = atan2(-yMeters.toDouble(), evalDistM.toDouble()).toFloat()
            val moa = Math.toDegrees(angleRad.toDouble()).toFloat() * 60f
            val mil = angleRad * 1000f

            denseCurvePoints.add(
                DenseTrajectoryPoint(
                    distance = if (isMetric) dM else UnitConverterUtil.convertMetersToYards(dM),
                    deviationCm = devCm,
                    deviationInches = devIn,
                    remainingVelocityMps = vMps,
                    remainingVelocityFps = UnitConverterUtil.mpsToFps(vMps),
                    flightTimeMs = flightTimeSec * 1000f,
                    elevationMOA = moa,
                    elevationMIL = mil
                )
            )
            dM += denseStepM
        }

        // 5. Find Crossover & Apex Points
        val apexPoint = findApex(v0Mps, bcG1, sightHeightMeters, thetaBore)
        val nearZeroMeters = findNearZero(v0Mps, bcG1, sightHeightMeters, thetaBore, zeroDistanceMeters)

        val toDisplayDistance = { distM: Float ->
            if (isMetric) distM else UnitConverterUtil.convertMetersToYards(distM)
        }

        val toDisplayDeviation = { devCm: Float ->
            if (isMetric) devCm else UnitConverterUtil.cmToInches(devCm)
        }

        return BallisticTrajectoryResult(
            params = params,
            points = points,
            denseCurvePoints = denseCurvePoints,
            nearZeroDistance = nearZeroMeters?.let { toDisplayDistance(it) },
            farZeroDistance = toDisplayDistance(zeroDistanceMeters),
            apexDistance = toDisplayDistance(apexPoint.first),
            apexHeightDeviation = toDisplayDeviation(apexPoint.second)
        )
    }

    /**
     * Compute single TrajectoryPoint at exact distance x (in meters)
     */
    private fun computePointAtDistance(
        distM: Float,
        v0Mps: Float,
        bcG1: Float,
        sightHeightMeters: Float,
        thetaBore: Float,
        params: BallisticTrajectoryParams,
        zeroDistanceMeters: Float
    ): TrajectoryPoint {
        val (yMeters, vMps, flightTimeSec) = integrateTrajectoryToDistance(distM, v0Mps, bcG1, sightHeightMeters, thetaBore)

        val deviationCm = yMeters * 100f
        val deviationInches = UnitConverterUtil.cmToInches(deviationCm)

        // Angular correction in MOA and MIL to compensate for deviation
        // Angle in radians = atan2(-y, distance)
        val angleRad = atan2(-yMeters.toDouble(), distM.toDouble()).toFloat()
        val elevationMOA = Math.toDegrees(angleRad.toDouble()).toFloat() * 60f
        val elevationMIL = angleRad * 1000f

        val clicksQuarterMOA = (elevationMOA / 0.25f).roundToInt()
        val clicksTenthMIL = (elevationMIL / 0.10f).roundToInt()

        // Kinetic Energy: E = 0.5 * m * v^2 (bullet mass estimated by caliber default or ~4.0g)
        val bulletMassKg = 0.0040f // ~62 grain baseline
        val energyJoules = 0.5f * bulletMassKg * vMps * vMps

        val isMetric = params.unitSystem.isMetric
        val displayDistance = if (isMetric) distM else UnitConverterUtil.convertMetersToYards(distM)

        val isZero = kotlin.math.abs(distM - zeroDistanceMeters) < 0.5f
        val isCustom = params.customDistances.any { customDist ->
            val customM = if (isMetric) customDist else UnitConverterUtil.convertYardsToMeters(customDist)
            kotlin.math.abs(customM - distM) < 0.5f
        }

        return TrajectoryPoint(
            distance = displayDistance,
            deviationCm = deviationCm,
            deviationInches = deviationInches,
            elevationMOA = elevationMOA,
            elevationMIL = elevationMIL,
            turretClicksQuarterMOA = clicksQuarterMOA,
            turretClicksTenthMIL = clicksTenthMIL,
            remainingVelocityMps = vMps,
            remainingVelocityFps = UnitConverterUtil.mpsToFps(vMps),
            energyJoules = energyJoules,
            flightTimeMs = flightTimeSec * 1000f,
            isZeroDistance = isZero,
            isCustomDistance = isCustom
        )
    }

    /**
     * Solves initial elevation angle (thetaBore) so bullet passes y=0 at zeroDistanceMeters
     */
    private fun solveBoreAngle(
        v0Mps: Float,
        bcG1: Float,
        sightHeightMeters: Float,
        zeroDistanceMeters: Float
    ): Float {
        var low = 0.0f
        var high = 0.05f // ~2.8 degrees max elevation
        var bestAngle = 0.001f

        for (i in 0..25) {
            val mid = (low + high) / 2f
            val (yAtZero, _, _) = integrateTrajectoryToDistance(zeroDistanceMeters, v0Mps, bcG1, sightHeightMeters, mid)

            if (yAtZero < 0f) {
                low = mid
            } else {
                high = mid
            }
            bestAngle = mid
        }
        return bestAngle
    }

    /**
     * Numerical Euler integration for point-mass projectile flight to distance xTarget
     */
    private fun integrateTrajectoryToDistance(
        xTarget: Float,
        v0Mps: Float,
        bcG1: Float,
        sightHeightMeters: Float,
        thetaBore: Float
    ): Triple<Float, Float, Float> {
        val dt = 0.0005f // 0.5 ms step size
        var x = 0.0f
        var y = -sightHeightMeters
        var vx = v0Mps * cos(thetaBore)
        var vy = v0Mps * sin(thetaBore)
        var t = 0.0f

        val dragCoeff = AIR_DENSITY_FACTOR / bcG1.coerceAtLeast(0.01f)

        while (x < xTarget && t < 3.0f) {
            val v = kotlin.math.hypot(vx.toDouble(), vy.toDouble()).toFloat()
            val dragAcc = dragCoeff * v * v

            val ax = -dragAcc * (vx / v)
            val ay = -GRAVITY_MPS2 - dragAcc * (vy / v)

            vx += ax * dt
            vy += ay * dt

            x += vx * dt
            y += vy * dt
            t += dt
        }

        val currentV = kotlin.math.hypot(vx.toDouble(), vy.toDouble()).toFloat()
        return Triple(y, currentV, t)
    }

    /**
     * Finds apex (Max Ordinate) highest trajectory point relative to LOS
     */
    private fun findApex(
        v0Mps: Float,
        bcG1: Float,
        sightHeightMeters: Float,
        thetaBore: Float
    ): Pair<Float, Float> {
        var maxDevCm = -999f
        var maxDistM = 50f

        var d = 5f
        while (d <= 500f) {
            val (yMeters, _, _) = integrateTrajectoryToDistance(d, v0Mps, bcG1, sightHeightMeters, thetaBore)
            val devCm = yMeters * 100f
            if (devCm > maxDevCm) {
                maxDevCm = devCm
                maxDistM = d
            }
            d += 5f
        }
        return Pair(maxDistM, maxDevCm)
    }

    /**
     * Finds Near Zero crossover range (where bullet first crosses y=0 as it rises)
     */
    private fun findNearZero(
        v0Mps: Float,
        bcG1: Float,
        sightHeightMeters: Float,
        thetaBore: Float,
        zeroDistanceMeters: Float
    ): Float? {
        if (zeroDistanceMeters <= 30f) return null // No near zero for very short zero range

        var d = 5f
        while (d < zeroDistanceMeters - 10f) {
            val (yMeters, _, _) = integrateTrajectoryToDistance(d, v0Mps, bcG1, sightHeightMeters, thetaBore)
            if (yMeters >= 0f) {
                return d
            }
            d += 2.5f
        }
        return null
    }
}
