package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.DenseTrajectoryPoint
import com.eli.ballisticspec.core.model.TrajectoryPoint
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.isMetric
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
        val defaultDistances = listOf(25f, 50f, 100f, 200f, 300f)
        val allUserDistances = (defaultDistances + params.customDistances + params.zeroDistance)
            .filter { it > 0f }
            .distinct()
            .sorted()

        data class TargetSpec(
            val distanceMeters: Float,
            val displayDistance: Float,
            val isZeroDistance: Boolean,
            val isCustomDistance: Boolean
        )

        val targetSpecs = allUserDistances.map { userDist ->
            val distM = if (isMetric) userDist else UnitConverterUtil.convertYardsToMeters(userDist)
            TargetSpec(
                distanceMeters = distM,
                displayDistance = userDist,
                isZeroDistance = abs(userDist - params.zeroDistance) < 0.05f,
                isCustomDistance = params.customDistances.any { abs(it - userDist) < 0.05f }
            )
        }

        val maxDistM = (targetSpecs.maxOfOrNull { it.distanceMeters } ?: 300f).coerceAtLeast(100f)
        val denseStepM = (maxDistM / 120f).coerceIn(0.5f, 5f)

        // 3. Single-pass Continuous Simulation
        val dt = 0.0005f // 0.5 ms step size
        var x = 0.0f
        var y = -sightHeightMeters
        var vx = v0Mps * cos(thetaBore)
        var vy = v0Mps * sin(thetaBore)
        var t = 0.0f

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
            val mach = v / 340.29f
            val cd = VectorBallisticsEngine.getDragCoefficient(mach, DragModel.G1)
            val kDrag = 0.0000412f * (cd / 0.4124f)
            val dragAcc = (kDrag / bcG1.coerceAtLeast(0.01f)) * (v * v)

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
            while (targetDistIdx < targetSpecs.size && targetSpecs[targetDistIdx].distanceMeters <= x) {
                val spec = targetSpecs[targetDistIdx]
                val targetM = spec.distanceMeters
                val alpha = if (x > prevX) ((targetM - prevX) / (x - prevX)).coerceIn(0f, 1f) else 0f
                val interpY = prevY + alpha * (y - prevY)
                val interpV = prevV + alpha * (currV - prevV)
                val interpT = prevT + alpha * (t - prevT)

                val devCm = interpY * 100f
                val devIn = UnitConverterUtil.cmToInches(devCm)

                val angleRad = if (targetM > 0.001f) atan2(-interpY.toDouble(), targetM.toDouble()).toFloat() else 0f
                val elevationMOA = Math.toDegrees(angleRad.toDouble()).toFloat() * 60f
                val elevationMIL = angleRad * 1000f

                val clicksQuarterMOA = (elevationMOA / 0.25f).roundToInt()
                val clicksTenthMIL = (elevationMIL / 0.10f).roundToInt()

                val energyJoules = 0.5f * bulletMassKg * interpV * interpV
                val machNumber = interpV / 340.29f

                // Crosswind deflection (10 mph = 4.4704 m/s standard crosswind, Didion formula)
                val deltaT = (interpT - (targetM / v0Mps)).coerceAtLeast(0f)
                val windDeflectionM = 4.4704f * deltaT
                val windageAngleRad = if (targetM > 0.001f) atan2(windDeflectionM.toDouble(), targetM.toDouble()).toFloat() else 0f
                val windageMOA = Math.toDegrees(windageAngleRad.toDouble()).toFloat() * 60f
                val windageMIL = windageAngleRad * 1000f
                val windageGustMOA = windageMOA * 1.5f
                val windageGustMIL = windageMIL * 1.5f

                // Moving target lead (3 mph = 1.34112 m/s perpendicular walker)
                val leadDeflectionM = 1.34112f * interpT
                val leadAngleRad = if (targetM > 0.001f) atan2(leadDeflectionM.toDouble(), targetM.toDouble()).toFloat() else 0f
                val leadMOA = Math.toDegrees(leadAngleRad.toDouble()).toFloat() * 60f
                val leadMIL = leadAngleRad * 1000f

                // Danger space on 10-inch (0.254 m) target
                val angleOfFallRad = atan2(abs(vy).toDouble(), abs(vx).toDouble()).toFloat()
                val dangerSpaceM = if (angleOfFallRad > 0.001f) (0.254f / kotlin.math.tan(angleOfFallRad.toDouble()).toFloat()).coerceAtLeast(0f) else 0f
                val dangerSpaceYds = UnitConverterUtil.convertMetersToYards(dangerSpaceM)

                // Max ordinate
                val maxOrdM = if (targetM >= apexDistMeters) maxDevMeters.coerceAtLeast(0f) else interpY.coerceAtLeast(0f)
                val maxOrdCm = maxOrdM * 100f
                val maxOrdIn = UnitConverterUtil.cmToInches(maxOrdCm)

                // Hit probability on 10-inch diameter circle (assuming 1 MOA standard shooter dispersion)
                val sigmaM = ((1f / 60f) * (Math.PI.toFloat() / 180f) * targetM).coerceAtLeast(0.01f)
                val hitProbPercent = ((1.0f - kotlin.math.exp(-0.5f * (0.127f * 0.127f) / (sigmaM * sigmaM))) * 100f).coerceIn(0f, 100f)

                discretePoints.add(
                    TrajectoryPoint(
                        distance = spec.displayDistance,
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
                        isZeroDistance = spec.isZeroDistance,
                        isCustomDistance = spec.isCustomDistance,
                        windageMOA = windageMOA,
                        windageMIL = windageMIL,
                        windageGustMOA = windageGustMOA,
                        windageGustMIL = windageGustMIL,
                        leadMOA = leadMOA,
                        leadMIL = leadMIL,
                        dropInches = devIn,
                        dropCm = devCm,
                        machNumber = machNumber,
                        hitProbabilityPercent = hitProbPercent,
                        dangerSpaceYards = dangerSpaceYds,
                        dangerSpaceMeters = dangerSpaceM,
                        maxOrdinateInches = maxOrdIn,
                        maxOrdinateCm = maxOrdCm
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
        while (targetDistIdx < targetSpecs.size) {
            val spec = targetSpecs[targetDistIdx]
            val targetM = spec.distanceMeters
            val devCm = y * 100f
            val devIn = UnitConverterUtil.cmToInches(devCm)
            val angleRad = if (targetM > 0.001f) atan2(-y.toDouble(), targetM.toDouble()).toFloat() else 0f
            val elevationMOA = Math.toDegrees(angleRad.toDouble()).toFloat() * 60f
            val elevationMIL = angleRad * 1000f
            val currV = hypot(vx.toDouble(), vy.toDouble()).toFloat()

            discretePoints.add(
                TrajectoryPoint(
                    distance = spec.displayDistance,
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
                    isZeroDistance = spec.isZeroDistance,
                    isCustomDistance = spec.isCustomDistance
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
            farZeroDistance = params.zeroDistance,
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
        val zeroParams = com.eli.ballisticspec.core.model.ZeroParameters(
            zeroDistanceMeters = zeroDistanceMeters,
            sightHeightMeters = sightHeightMeters,
            level = com.eli.ballisticspec.core.model.ZeroingLevel.SIMPLE
        )
        return VectorBallisticsEngine.solveBoreVector(
            zeroParams = zeroParams,
            v0Mps = v0Mps,
            dragModel = DragModel.G1,
            bc = bcG1
        ).elevationRad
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
