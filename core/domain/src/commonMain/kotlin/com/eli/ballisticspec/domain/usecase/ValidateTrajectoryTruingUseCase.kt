package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.PortableDecimalFormatter
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.dragModel
import com.eli.ballisticspec.core.model.twistDirection
import com.eli.ballisticspec.core.model.TwistDirection
import com.eli.ballisticspec.core.model.velocityInFps
import com.eli.ballisticspec.core.model.velocityMps
import com.eli.ballisticspec.core.model.zeroParameters
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import dev.zacsweers.metro.Inject
import com.eli.ballisticspec.domain.di.DefaultDispatcher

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
@Inject
class ValidateTrajectoryTruingUseCase(
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend operator fun invoke(input: TruingInput): TruingResult = withContext(defaultDispatcher) {
        val profile = input.profile
        val targetDistM = input.targetDistanceMeters
        require(targetDistM.isFinite() && targetDistM > 0f) { "Target distance must be finite and positive" }
        // Favorites permits a blank weight; truing has historically treated only that
        // legacy blank as 168 grains. Malformed nonblank values remain invalid.
        val bulletWeightGr = if (profile.bulletGrain.isBlank()) 168f else {
            profile.bulletGrain.toFloatOrNull()
                ?: throw IllegalArgumentException("Bullet weight must be numeric")
        }
        val origV0Mps = profile.velocityMps
            ?: throw IllegalArgumentException("Muzzle velocity must be numeric")
        val origV0Fps = profile.velocityInFps
            ?: throw IllegalArgumentException("Muzzle velocity must be numeric")
        val origBc = profile.ballisticCoefficient
        val totalSightHeight = GunTypePreset.fromValue(profile.gunTypeName).baseSightHeightInches + profile.riserHeightInches
        val zeroConditions = profile.zeroParameters.toZeroConditions()
        val powderSensitivity = profile.powderTempSensitivityFpsPerF
        val clickRatio = profile.trueClickValueRatio
        require(origV0Mps.isFinite() && origV0Mps > 0f && origV0Fps.isFinite() && origV0Fps > 0f) {
            "Muzzle velocity must be finite and positive"
        }
        require(origBc.isFinite() && origBc > 0f && bulletWeightGr.isFinite() && bulletWeightGr > 0f) {
            "BC and bullet weight must be finite and positive"
        }
        require(totalSightHeight.isFinite() && totalSightHeight > 0f &&
            zeroConditions.zeroDistanceMeters.isFinite() && zeroConditions.zeroDistanceMeters > 0f &&
            zeroConditions.temperatureCelsius.isFinite() &&
            zeroConditions.stationPressureHpa.isFinite() && zeroConditions.stationPressureHpa > 0f) {
            "Zero and sight geometry must be finite and positive where required"
        }
        require(clickRatio.isFinite() && clickRatio > 0f && powderSensitivity.isFinite() &&
            profile.barrelTwistInches.isFinite() && profile.barrelTwistInches > 0f &&
            profile.bulletLengthInches.isFinite() && profile.bulletLengthInches > 0f) {
            "Profile calibration inputs must be finite and positive where required"
        }
        require(input.atmosphere.stationPressureHpa.isFinite() && input.atmosphere.stationPressureHpa > 0f &&
            input.atmosphere.temperatureCelsius.isFinite() &&
            input.atmosphere.relativeHumidityPercent.isFinite() &&
            input.atmosphere.relativeHumidityPercent in 0f..100f &&
            input.atmosphere.speedOfSoundMps.isFinite() && input.atmosphere.speedOfSoundMps > 0f) {
            "Atmosphere must be finite and physically defined"
        }

        val targetInput = SniperTargetInput(distanceMeters = targetDistM)
        val windBracket = WindBracket(speedAverageMps = 0f, speedGustMps = 0f)

        // Convert observed elevation to target MIL
        val clickMil = input.turretIncrement.stepMOA / 3.43775f * clickRatio
        val targetElevMil = when {
            input.observedElevationMil != null -> input.observedElevationMil
            input.observedElevationMoa != null -> input.observedElevationMoa / 3.43775f
            else -> input.observedElevationClicks * clickMil
        }
        require(targetElevMil.isFinite()) { "Observed elevation must be finite" }

        val coroutineContext = currentCoroutineContext()
        val checkActive: () -> Unit = { coroutineContext.ensureActive() }
        val dragModel = profile.dragModel
        fun solveAt(velocityMps: Float, bc: Float) = SniperBallisticsSolver.solveCancellable(
            dragModel = dragModel,
            ballisticCoefficient = bc,
            bulletWeightGrains = bulletWeightGr,
            calibratedMuzzleVelocityMps = velocityMps,
            powderTempSensitivityFpsPerF = powderSensitivity,
            totalSightHeightInches = totalSightHeight,
            zeroConditions = zeroConditions,
            currentAtmosphere = input.atmosphere,
            targetInput = targetInput,
            windBracket = windBracket,
            trueClickValueRatio = clickRatio,
            barrelTwistInches = profile.barrelTwistInches,
            bulletLengthInches = profile.bulletLengthInches,
            caliberDiameterInches = CaliberPreset.fromValue(profile.caliberName).diameterInches,
            twistDirectionRight = profile.twistDirection == TwistDirection.RIGHT_HAND,
            turretIncrement = input.turretIncrement,
            checkActive = checkActive
        )
        fun elevationAt(parameter: Float): Float {
            checkActive()
            val solution = if (input.mode == TruingMode.MUZZLE_VELOCITY) {
                solveAt(parameter, origBc)
            } else {
                solveAt(origV0Mps, parameter)
            }
            check(solution.elevationMil.isFinite()) { "Forward trajectory returned nonfinite elevation" }
            return solution.elevationMil
        }

        // Verify baseline terminal Mach at target distance
        checkActive()
        val baselineSol = solveAt(origV0Mps, origBc)
        check(baselineSol.elevationMil.isFinite() && baselineSol.remainingVelocityMach.isFinite()) {
            "Forward trajectory returned nonfinite result"
        }

        if (input.mode == TruingMode.MUZZLE_VELOCITY) {
            check(baselineSol.remainingVelocityMach >= 1.20f) {
                "Muzzle Velocity Calibration must be performed at Mach >= 1.20 (currently Mach ${PortableDecimalFormatter.formatFixedUs(baselineSol.remainingVelocityMach.toDouble(), 2)} at ${PortableDecimalFormatter.formatFixedUs(targetDistM.toDouble(), 0)} m). Use Drop Scale Factor (DSF) for transonic/subsonic ranges."
            }

            val root = findRoot(300f, 1500f, targetElevMil, origV0Mps, baselineSol.elevationMil, ::elevationAt)
            val truedFps = UnitConverterUtil.mpsToFps(root.parameter)
            TruingResult(
                originalVelocityFps = origV0Fps,
                truedVelocityFps = truedFps,
                originalVelocityMps = origV0Mps,
                truedVelocityMps = root.parameter,
                originalBc = origBc,
                truedBc = origBc,
                deltaVelocityFps = truedFps - origV0Fps,
                deltaBc = 0.0f,
                simulatedElevationMil = root.elevation,
                targetElevationMil = targetElevMil,
                isConverged = root.converged
            )
        } else {
            val root = findRoot(0.05f, 1.50f, targetElevMil, origBc, baselineSol.elevationMil, ::elevationAt)
            TruingResult(
                originalVelocityFps = origV0Fps,
                truedVelocityFps = origV0Fps,
                originalVelocityMps = origV0Mps,
                truedVelocityMps = origV0Mps,
                originalBc = origBc,
                truedBc = root.parameter,
                deltaVelocityFps = 0.0f,
                deltaBc = root.parameter - origBc,
                simulatedElevationMil = root.elevation,
                targetElevationMil = targetElevMil,
                isConverged = root.converged
            )
        }
    }

    private data class RootEstimate(val parameter: Float, val elevation: Float, val converged: Boolean)

    private fun findRoot(
        lower: Float,
        upper: Float,
        observedMil: Float,
        original: Float,
        originalElevation: Float,
        elevationAt: (Float) -> Float
    ): RootEstimate {
        var low = lower
        var high = upper
        var lowElevation = elevationAt(low)
        val highElevation = elevationAt(high)
        var lowResidual = lowElevation - observedMil
        val highResidual = highElevation - observedMil
        check(lowResidual.isFinite() && highResidual.isFinite()) { "Forward residual is nonfinite" }

        // A response span below the angular acceptance resolution is conservatively
        // unsupported for calibration; endpoint agreement alone does not prove uniqueness.
        if (abs(highElevation - lowElevation) <= 0.005f) {
            return RootEstimate(original, originalElevation, false)
        }
        if (abs(lowResidual) < 0.005f) return RootEstimate(low, lowElevation, true)
        if (abs(highResidual) < 0.005f) return RootEstimate(high, highElevation, true)
        if ((lowResidual > 0f) == (highResidual > 0f)) {
            return RootEstimate(original, originalElevation, false)
        }

        var last = RootEstimate(original, originalElevation, false)
        repeat(41) {
            val mid = low + (high - low) / 2f
            if (mid == low || mid == high) return last
            val elevation = elevationAt(mid)
            val residual = elevation - observedMil
            check(residual.isFinite()) { "Forward residual is nonfinite" }
            last = RootEstimate(mid, elevation, abs(residual) < 0.005f)
            if (last.converged) return last
            if ((lowResidual > 0f) == (residual > 0f)) {
                low = mid
                lowElevation = elevation
                lowResidual = residual
            } else {
                high = mid
            }
        }
        return last
    }
}
