package com.eli.testai.domain.util

import com.eli.testai.core.model.BallisticTrajectoryParams
import com.eli.testai.core.model.BallisticTrajectoryResult
import com.eli.testai.core.model.DenseTrajectoryPoint
import com.eli.testai.core.model.TrajectoryPoint
import com.eli.testai.core.model.isMetric
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Domain Physics Utility for Exterior Ballistic Trajectory Calculations.
 * Uses point-mass aerodynamic drag & gravity drop integration for accurate trajectory calculation.
 */
object BallisticTrajectoryMath {

    private const val GRAVITY_MPS2 = 9.80665f // m/s^2
    private const val AIR_DENSITY_FACTOR = 0.0000412f // G1 baseline drag coefficient scaling
    private const val GRAIN_TO_KG = 0.00006479891f // 1 grain = 6.479891e-5 kg

    /**
     * Compute full trajectory result for given parameters and distance list
     * using a single-pass continuous numerical integration.
     */
    fun calculateTrajectory(params: BallisticTrajectoryParams): BallisticTrajectoryResult {
        // Clamp parameters to realistic physical bounds for safe math
        val v0Mps = params.muzzleVelocityMps.coerceIn(50f, 2000f)
        val bcG1 = params.ballisticCoefficientG1.coerceIn(0.01f, 1.5f)
        val sightHeightInches = params.totalSightHeightInches.coerceIn(0.1f, 10f)
        val sightHeightMeters = UnitConverterUtil.inchesToCm(sightHeightInches) / 100f

        val zeroDistanceMeters = params.zeroDistanceMeters.coerceAtLeast(1.0f)
        val isMetric = params.unitSystem.isMetric

        // Bullet mass in kg from exact bulletWeightGrains
        val bulletWeightGrains = if (params.bulletWeightGrains > 1f) {
            params.bulletWeightGrains
        } else {
            params.ammoPreset.defaultGrain.toFloat()
        }
        val bulletMassKg = bulletWeightGrains * GRAIN_TO_KG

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

        val maxDistM = (allDistancesMeters.maxOrNull() ?: 300f).coerceAtLeast(100f)
        val denseStepM = (maxDistM / 120f).coerceIn(0.5f, 5f)

        // 3. Single-pass Continuous Simulation
        val dt = 0.0005f // 0.5 ms step size
        var x = 0.0f
        var y = -sightHeightMeters
        var vx = v0Mps * cos(thetaBore)
        var vy = v0Mps * sin(thetaBore)
        var t = 0.0f

        val dragCoeff = AIR_DENSITY_FACTOR / bcG1.coerceAtLeast(0.01f)

        val denseCurvePoints = mutableListOf<DenseTrajectoryPoint>()
        var nextDenseDist = 0.0f

        val discretePoints = mutableListOf<TrajectoryPoint>()
        var targetDistIdx = 0

        var maxDevMeters = -999f
        var apexDistMeters = 0f
        var nearZeroMeters: Float? = null

        // Record initial origin dense point at d=0
        val originDevCm = -sightHeightMeters * 100f
        val originDevIn = UnitConverterUtil.cmToInches(originDevCm)
        denseCurvePoints.add(
            DenseTrajectoryPoint(
                distance = 0f,
                deviationCm = originDevCm,
                deviationInches = originDevIn,
                remainingVelocityMps = v0Mps,
                remainingVelocityFps = UnitConverterUtil.mpsToFps(v0Mps),
                flightTimeMs = 0f,
                elevationMOA = 0f,
                elevationMIL = 0f
            )
        )
        nextDenseDist += denseStepM

        while ((x <= maxDistM + denseStepM + 1.0f) && (t < 12.0f)) {
            val v = hypot(vx.toDouble(), vy.toDouble()).toFloat()
            val dragAcc = dragCoeff * v * v

            val ax = -dragAcc * (vx / v)
            val ay = -GRAVITY_MPS2 - dragAcc * (vy / v)

            val prevX = x
            val prevY = y
            val prevV = v
            val prevT = t

            vx += ax * dt
            vy += ay * dt

            x += vx * dt
            y += vy * dt
            t += dt

            val currV = hypot(vx.toDouble(), vy.toDouble()).toFloat()

            // Track Apex (Max Ordinate)
            if (y > maxDevMeters) {
                maxDevMeters = y
                apexDistMeters = x
            }

            // Track Near Zero crossover
            if (nearZeroMeters == null && prevY < 0f && y >= 0f && x > 0.5f && x < zeroDistanceMeters - 1.0f) {
                nearZeroMeters = x
            }

            // Interpolate and record discrete target distances
            while (targetDistIdx < allDistancesMeters.size && allDistancesMeters[targetDistIdx] <= x) {
                val targetD = allDistancesMeters[targetDistIdx]
                val alpha = if (x > prevX) ((targetD - prevX) / (x - prevX)).coerceIn(0f, 1f) else 0f
                val interpY = prevY + alpha * (y - prevY)
                val interpV = prevV + alpha * (currV - prevV)
                val interpT = prevT + alpha * (t - prevT)

                val devCm = interpY * 100f
                val devIn = UnitConverterUtil.cmToInches(devCm)

                val angleRad = if (targetD > 0.001f) atan2(-interpY.toDouble(), targetD.toDouble()).toFloat() else 0f
                val elevationMOA = Math.toDegrees(angleRad.toDouble()).toFloat() * 60f
                val elevationMIL = angleRad * 1000f

                val clicksQuarterMOA = (elevationMOA / 0.25f).roundToInt()
                val clicksTenthMIL = (elevationMIL / 0.10f).roundToInt()

                val energyJoules = 0.5f * bulletMassKg * interpV * interpV

                val displayDistance = if (isMetric) targetD else UnitConverterUtil.convertMetersToYards(targetD)
                val isZero = abs(targetD - zeroDistanceMeters) < 0.5f
                val isCustom = params.customDistances.any { customDist ->
                    val customM = if (isMetric) customDist else UnitConverterUtil.convertYardsToMeters(customDist)
                    abs(customM - targetD) < 0.5f
                }

                discretePoints.add(
                    TrajectoryPoint(
                        distance = displayDistance,
                        deviationCm = devCm,
                        deviationInches = devIn,
                        elevationMOA = elevationMOA,
                        elevationMIL = elevationMIL,
                        turretClicksQuarterMOA = clicksQuarterMOA,
                        turretClicksTenthMIL = clicksTenthMIL,
                        remainingVelocityMps = interpV,
                        remainingVelocityFps = UnitConverterUtil.mpsToFps(interpV),
                        energyJoules = energyJoules,
                        flightTimeMs = interpT * 1000f,
                        isZeroDistance = isZero,
                        isCustomDistance = isCustom
                    )
                )
                targetDistIdx++
            }

            // Interpolate and record dense curve points
            while (nextDenseDist <= x && nextDenseDist <= maxDistM + 0.1f) {
                val alpha = if (x > prevX) ((nextDenseDist - prevX) / (x - prevX)).coerceIn(0f, 1f) else 0f
                val interpY = prevY + alpha * (y - prevY)
                val interpV = prevV + alpha * (currV - prevV)
                val interpT = prevT + alpha * (t - prevT)

                val devCm = interpY * 100f
                val devIn = UnitConverterUtil.cmToInches(devCm)

                val angleRad = if (nextDenseDist > 0.001f) atan2(-interpY.toDouble(), nextDenseDist.toDouble()).toFloat() else 0f
                val moa = Math.toDegrees(angleRad.toDouble()).toFloat() * 60f
                val mil = angleRad * 1000f

                denseCurvePoints.add(
                    DenseTrajectoryPoint(
                        distance = if (isMetric) nextDenseDist else UnitConverterUtil.convertMetersToYards(nextDenseDist),
                        deviationCm = devCm,
                        deviationInches = devIn,
                        remainingVelocityMps = interpV,
                        remainingVelocityFps = UnitConverterUtil.mpsToFps(interpV),
                        flightTimeMs = interpT * 1000f,
                        elevationMOA = moa,
                        elevationMIL = mil
                    )
                )
                nextDenseDist += denseStepM
            }
        }

        // Fallback for any remaining un-evaluated discrete points
        while (targetDistIdx < allDistancesMeters.size) {
            val targetD = allDistancesMeters[targetDistIdx]
            val devCm = y * 100f
            val devIn = UnitConverterUtil.cmToInches(devCm)
            val angleRad = if (targetD > 0.001f) atan2(-y.toDouble(), targetD.toDouble()).toFloat() else 0f
            val elevationMOA = Math.toDegrees(angleRad.toDouble()).toFloat() * 60f
            val elevationMIL = angleRad * 1000f
            val currV = hypot(vx.toDouble(), vy.toDouble()).toFloat()

            discretePoints.add(
                TrajectoryPoint(
                    distance = if (isMetric) targetD else UnitConverterUtil.convertMetersToYards(targetD),
                    deviationCm = devCm,
                    deviationInches = devIn,
                    elevationMOA = elevationMOA,
                    elevationMIL = elevationMIL,
                    turretClicksQuarterMOA = (elevationMOA / 0.25f).roundToInt(),
                    turretClicksTenthMIL = (elevationMIL / 0.10f).roundToInt(),
                    remainingVelocityMps = currV,
                    remainingVelocityFps = UnitConverterUtil.mpsToFps(currV),
                    energyJoules = 0.5f * bulletMassKg * currV * currV,
                    flightTimeMs = t * 1000f,
                    isZeroDistance = abs(targetD - zeroDistanceMeters) < 0.5f,
                    isCustomDistance = params.customDistances.any { customDist ->
                        val customM = if (isMetric) customDist else UnitConverterUtil.convertYardsToMeters(customDist)
                        abs(customM - targetD) < 0.5f
                    }
                )
            )
            targetDistIdx++
        }

        val toDisplayDistance = { distM: Float ->
            if (isMetric) distM else UnitConverterUtil.convertMetersToYards(distM)
        }

        val toDisplayDeviation = { devM: Float ->
            if (isMetric) devM * 100f else UnitConverterUtil.cmToInches(devM * 100f)
        }

        return BallisticTrajectoryResult(
            params = params,
            points = discretePoints,
            denseCurvePoints = denseCurvePoints,
            nearZeroDistance = nearZeroMeters?.let { toDisplayDistance(it) },
            farZeroDistance = toDisplayDistance(zeroDistanceMeters),
            apexDistance = toDisplayDistance(apexDistMeters),
            apexHeightDeviation = toDisplayDeviation(maxDevMeters)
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
        var high = 0.20f // ~11.5 degrees max elevation for extreme distance / subsonic
        var bestAngle = 0.001f

        for (i in 0..30) {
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
     * Numerical Euler integration helper for bore angle search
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

        while (x < xTarget && t < 12.0f && y > -200f) {
            val v = hypot(vx.toDouble(), vy.toDouble()).toFloat()
            val dragAcc = dragCoeff * v * v

            val ax = -dragAcc * (vx / v)
            val ay = -GRAVITY_MPS2 - dragAcc * (vy / v)

            vx += ax * dt
            vy += ay * dt

            x += vx * dt
            y += vy * dt
            t += dt
        }

        val currentV = hypot(vx.toDouble(), vy.toDouble()).toFloat()
        return Triple(y, currentV, t)
    }
}
