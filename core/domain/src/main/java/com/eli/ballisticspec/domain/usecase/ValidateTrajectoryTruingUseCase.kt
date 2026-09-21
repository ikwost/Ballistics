package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import com.eli.ballisticspec.core.model.dragModel
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Truing mode selecting whether to calibrate muzzle velocity or aerodynamic drag coefficient.
 */
enum class TruingMode {
    MUZZLE_VELOCITY,
    BALLISTIC_COEFFICIENT
}

/**
 * Observed field drop input for trajectory validation.
 */
data class TruingInput(
    val profile: ShootingProfile,
    val targetDistanceMeters: Float,
    val observedElevationClicks: Int = 0,
    val observedElevationMil: Float? = null,
    val observedElevationMoa: Float? = null,
    val turretIncrement: TurretIncrement = TurretIncrement.MIL_TENTH,
    val atmosphere: AtmosphericConditions = AtmosphericConditions.standardSeaLevel(),
    val mode: TruingMode = TruingMode.MUZZLE_VELOCITY
)

/**
 * Result output showing calibrated vs baseline ballistic parameters.
 */
data class TruingResult(
    val originalVelocityFps: Float,
    val truedVelocityFps: Float,
    val originalVelocityMps: Float,
    val truedVelocityMps: Float,
    val originalBc: Float,
    val truedBc: Float,
    val deltaVelocityFps: Float,
    val deltaBc: Float,
    val simulatedElevationMil: Float,
    val targetElevationMil: Float,
    val isConverged: Boolean
)

/**
 * Domain use case solving for calibrated true muzzle velocity or true BC
 * using numerical bisection root-finding against field target drops.
 */
class ValidateTrajectoryTruingUseCase(
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend operator fun invoke(input: TruingInput): TruingResult = withContext(defaultDispatcher) {
        val targetDistM = input.targetDistanceMeters.coerceAtLeast(10f)
        val profile = input.profile
        val dragModel = profile.dragModel ?: DragModel.G1
        val bulletWeightGr = profile.bulletGrain.toFloatOrNull() ?: 168f
        val origV0Fps = profile.velocityFps.toFloatOrNull() ?: 2600f
        val origV0Mps = UnitConverterUtil.fpsToMps(origV0Fps)
        val origBc = profile.ballisticCoefficient
        val totalSightHeight = 1.5f + profile.riserHeightInches
        val zeroConditions = ZeroConditions(
            zeroDistanceMeters = UnitConverterUtil.yardsToMeters(profile.zeroDistanceYards),
            temperatureCelsius = profile.zeroTemperatureCelsius,
            stationPressureHpa = profile.zeroPressureHpa
        )

        val targetInput = SniperTargetInput(distanceMeters = targetDistM)
        val windBracket = WindBracket(speedAverageMps = 0f, speedGustMps = 0f)

        // Convert observed elevation to target MIL
        val clickMil = input.turretIncrement.stepMOA / 3.43775f
        val targetElevMil = when {
            input.observedElevationMil != null -> input.observedElevationMil
            input.observedElevationMoa != null -> input.observedElevationMoa / 3.43775f
            else -> input.observedElevationClicks * clickMil
        }

        // Verify baseline terminal Mach at target distance
        val baselineSol = SniperBallisticsSolver.solve(
            dragModel = dragModel,
            ballisticCoefficient = origBc,
            bulletWeightGrains = bulletWeightGr,
            calibratedMuzzleVelocityMps = origV0Mps,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = totalSightHeight,
            zeroConditions = zeroConditions,
            currentAtmosphere = input.atmosphere,
            targetInput = targetInput,
            windBracket = windBracket,
            turretIncrement = input.turretIncrement
        )

        if (input.mode == TruingMode.MUZZLE_VELOCITY) {
            check(baselineSol.remainingVelocityMach >= 1.20f) {
                "Muzzle Velocity Calibration must be performed at Mach >= 1.20 (currently Mach %.2f at %.0f m). Use Drop Scale Factor (DSF) for transonic/subsonic ranges.".format(
                    java.util.Locale.US,
                    baselineSol.remainingVelocityMach,
                    targetDistM
                )
            }

            // Higher velocity -> less drop / smaller elevation angle required
            var lowV = 300.0f
            var highV = 1500.0f
            var bestV = origV0Mps
            var bestElev = 0f
            var converged = false

            for (iter in 0..40) {
                val midV = (lowV + highV) / 2.0f
                val sol = SniperBallisticsSolver.solve(
                    dragModel = dragModel,
                    ballisticCoefficient = origBc,
                    bulletWeightGrains = bulletWeightGr,
                    calibratedMuzzleVelocityMps = midV,
                    powderTempSensitivityFpsPerF = 0f,
                    totalSightHeightInches = totalSightHeight,
                    zeroConditions = zeroConditions,
                    currentAtmosphere = input.atmosphere,
                    targetInput = targetInput,
                    windBracket = windBracket,
                    turretIncrement = input.turretIncrement
                )
                bestV = midV
                bestElev = sol.elevationMil
                val diff = sol.elevationMil - targetElevMil

                if (abs(diff) < 0.005f) {
                    converged = true
                    break
                }

                if (diff > 0f) {
                    lowV = midV
                } else {
                    highV = midV
                }
            }

            val truedFps = UnitConverterUtil.mpsToFps(bestV)
            TruingResult(
                originalVelocityFps = origV0Fps,
                truedVelocityFps = truedFps,
                originalVelocityMps = origV0Mps,
                truedVelocityMps = bestV,
                originalBc = origBc,
                truedBc = origBc,
                deltaVelocityFps = truedFps - origV0Fps,
                deltaBc = 0.0f,
                simulatedElevationMil = bestElev,
                targetElevationMil = targetElevMil,
                isConverged = converged
            )
        } else {
            // Ballistic Coefficient Truing
            var lowBc = 0.05f
            var highBc = 1.50f
            var bestBc = origBc
            var bestElev = 0f
            var converged = false

            for (iter in 0..40) {
                val midBc = (lowBc + highBc) / 2.0f
                val sol = SniperBallisticsSolver.solve(
                    dragModel = dragModel,
                    ballisticCoefficient = midBc,
                    bulletWeightGrains = bulletWeightGr,
                    calibratedMuzzleVelocityMps = origV0Mps,
                    powderTempSensitivityFpsPerF = 0f,
                    totalSightHeightInches = totalSightHeight,
                    zeroConditions = zeroConditions,
                    currentAtmosphere = input.atmosphere,
                    targetInput = targetInput,
                    windBracket = windBracket,
                    turretIncrement = input.turretIncrement
                )
                bestBc = midBc
                bestElev = sol.elevationMil
                val diff = sol.elevationMil - targetElevMil

                if (abs(diff) < 0.005f) {
                    converged = true
                    break
                }

                if (diff > 0f) {
                    lowBc = midBc
                } else {
                    highBc = midBc
                }
            }

            TruingResult(
                originalVelocityFps = origV0Fps,
                truedVelocityFps = origV0Fps,
                originalVelocityMps = origV0Mps,
                truedVelocityMps = origV0Mps,
                originalBc = origBc,
                truedBc = bestBc,
                deltaVelocityFps = 0.0f,
                deltaBc = bestBc - origBc,
                simulatedElevationMil = bestElev,
                targetElevationMil = targetElevMil,
                isConverged = converged
            )
        }
    }
}
