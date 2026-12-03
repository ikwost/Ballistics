package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.dragModel
import com.eli.ballisticspec.core.model.TwistDirection
import com.eli.ballisticspec.core.model.twistDirection
import com.eli.ballisticspec.core.model.velocityMps
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import dev.zacsweers.metro.Inject
import com.eli.ballisticspec.domain.di.DefaultDispatcher

/**
 * Executes high-precision 3DOF exterior ballistics trajectory simulation on background dispatcher.
 */
@Inject
class CalculateSniperSolutionUseCase(
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend operator fun invoke(
        profile: ShootingProfile?,
        zeroConditions: ZeroConditions,
        currentAtmosphere: AtmosphericConditions,
        targetInput: SniperTargetInput,
        windBracket: WindBracket
    ): SniperFiringSolution {
        val dragModel = profile?.dragModel ?: DragModel.G1
        val bc = profile?.ballisticCoefficient ?: 0.243f
        val bulletWeightGr = profile?.bulletGrain?.toFloatOrNull() ?: 62.0f
        val v0Mps = profile?.velocityMps ?: UnitConverterUtil.fpsToMps(profile?.velocityFps?.toFloatOrNull() ?: 3100f)
        val powderSensitivity = profile?.powderTempSensitivityFpsPerF ?: 0.0f
        val baseSightHeight = profile?.let { GunTypePreset.fromValue(it.gunTypeName).baseSightHeightInches } ?: 1.5f
        val totalSightHeight = baseSightHeight + (profile?.riserHeightInches ?: 0.0f)
        val trueClickRatio = profile?.trueClickValueRatio ?: 1.000f
        val turretIncrement = profile?.turretIncrementName?.let { TurretIncrement.fromString(it) } ?: TurretIncrement.MIL_TENTH
        val caliberDiameter = CaliberPreset.fromValue(profile?.caliberName ?: "").diameterInches

        return invoke(
            dragModel = dragModel,
            ballisticCoefficient = bc,
            bulletWeightGrains = bulletWeightGr,
            calibratedMuzzleVelocityMps = v0Mps,
            powderTempSensitivityFpsPerF = powderSensitivity,
            totalSightHeightInches = totalSightHeight,
            zeroConditions = zeroConditions,
            currentAtmosphere = currentAtmosphere,
            targetInput = targetInput,
            windBracket = windBracket,
            turretClickValueMil = 0.10f,
            trueClickValueRatio = trueClickRatio,
            barrelTwistInches = profile?.barrelTwistInches,
            bulletLengthInches = profile?.bulletLengthInches,
            caliberDiameterInches = caliberDiameter,
            twistDirectionRight = (profile?.twistDirection ?: TwistDirection.RIGHT_HAND) == TwistDirection.RIGHT_HAND,
            turretIncrement = turretIncrement
        )
    }

    suspend operator fun invoke(
        dragModel: DragModel,
        ballisticCoefficient: Float,
        bulletWeightGrains: Float,
        calibratedMuzzleVelocityMps: Float,
        powderTempSensitivityFpsPerF: Float,
        totalSightHeightInches: Float,
        zeroConditions: ZeroConditions,
        currentAtmosphere: AtmosphericConditions,
        targetInput: SniperTargetInput,
        windBracket: WindBracket,
        turretClickValueMil: Float = 0.10f,
        trueClickValueRatio: Float = 1.000f,
        barrelTwistInches: Float? = null,
        bulletLengthInches: Float? = null,
        caliberDiameterInches: Float = 0.308f,
        twistDirectionRight: Boolean = true,
        turretIncrement: TurretIncrement = TurretIncrement.MIL_TENTH
    ): SniperFiringSolution = withContext(defaultDispatcher) {
        val context = currentCoroutineContext()
        val checkActive: () -> Unit = { context.ensureActive() }
        SniperBallisticsSolver.solveCancellable(
            dragModel = dragModel,
            ballisticCoefficient = ballisticCoefficient,
            bulletWeightGrains = bulletWeightGrains,
            calibratedMuzzleVelocityMps = calibratedMuzzleVelocityMps,
            powderTempSensitivityFpsPerF = powderTempSensitivityFpsPerF,
            totalSightHeightInches = totalSightHeightInches,
            zeroConditions = zeroConditions,
            currentAtmosphere = currentAtmosphere,
            targetInput = targetInput,
            windBracket = windBracket,
            turretClickValueMil = turretClickValueMil,
            trueClickValueRatio = trueClickValueRatio,
            barrelTwistInches = barrelTwistInches,
            bulletLengthInches = bulletLengthInches,
            caliberDiameterInches = caliberDiameterInches,
            twistDirectionRight = twistDirectionRight,
            turretIncrement = turretIncrement,
            checkActive = checkActive
        )
    }
}
