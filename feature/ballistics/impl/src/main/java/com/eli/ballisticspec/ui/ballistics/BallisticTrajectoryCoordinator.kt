package com.eli.ballisticspec.ui.ballistics

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.BallisticError
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.isMetric
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Data payload holding the latest calculated trajectory result paired with its resolved parameters.
 */
data class BallisticTrajectoryData(
    val params: BallisticTrajectoryParams,
    val result: BallisticTrajectoryResult
)

data class BallisticTrajectoryAttempt(
    val params: BallisticTrajectoryParams,
    val result: Result<BallisticTrajectoryResult, BallisticError>
)

/**
 * Tier 1 Sub-StateHolder / Coordinator for Ballistic Trajectory calculations.
 * Encapsulates domain stream observations (active profile, calibration, user settings),
 * manages parameter overrides, and coordinates exterior ballistics trajectory execution.
 */
class BallisticTrajectoryCoordinator(
    private val useCases: BallisticUseCases,
    initialParams: BallisticTrajectoryParams = BallisticTrajectoryParams(),
    initialOverrides: Set<ProfileOverride> = emptySet()
) {
    private var lastEffectiveUnitSystem: MeasurementUnitSystem = initialParams.unitSystem
    val manualParamsFlow: StateFlow<BallisticTrajectoryParams>
        field = MutableStateFlow(initialParams)

    val profileOverridesFlow: StateFlow<Set<ProfileOverride>>
        field = MutableStateFlow(initialOverrides)

    private val activeProfileFlow = useCases.observeActiveProfile()

    private val activeCalibrationFlow = useCases.observeActiveCalibration()

    private val userSettingsFlow = useCases.observeUserSettings()
        .distinctUntilChanged()

    val effectiveParamsFlow: Flow<BallisticTrajectoryParams> = combine(
        manualParamsFlow,
        profileOverridesFlow,
        activeProfileFlow,
        activeCalibrationFlow,
        userSettingsFlow
    ) { manualParams, overrides, activeProfile, calibration, userSettings ->
        resolveEffectiveParams(
            manualParams = manualParams,
            overrides = overrides,
            activeProfile = activeProfile,
            calibration = calibration,
            userSettings = userSettings
        )
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val trajectoryOutcomeFlow: Flow<BallisticTrajectoryAttempt> = effectiveParamsFlow
        .mapLatest { params ->
            val result = try {
                useCases.calculateBallisticTrajectory(params)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                Result.Error(BallisticError.CalculationFailed)
            }
            currentCoroutineContext().ensureActive()
            BallisticTrajectoryAttempt(params, result)
        }

    val trajectoryDataFlow: Flow<BallisticTrajectoryData?> = trajectoryOutcomeFlow.map { attempt ->
        (attempt.result as? Result.Success)?.let { BallisticTrajectoryData(attempt.params, it.data) }
    }

    fun selectAmmoPreset(preset: AmmoTrajectoryPreset) {
        profileOverridesFlow.value += setOf(
            ProfileOverride.AMMO_PRESET,
            ProfileOverride.MUZZLE_VELOCITY,
            ProfileOverride.BALLISTIC_COEFFICIENT,
            ProfileOverride.SIGHT_HEIGHT
        )
        manualParamsFlow.value = manualParamsFlow.value.copy(
            ammoPreset = preset,
            muzzleVelocityMps = preset.defaultMuzzleVelocityMps,
            ballisticCoefficientG1 = preset.defaultBCG1,
            sightHeightInches = preset.defaultSightHeightInches,
            bulletWeightGrains = preset.defaultGrain.toFloat()
        )
    }

    fun updateZeroDistance(distance: Float) {
        profileOverridesFlow.value += ProfileOverride.ZERO_DISTANCE
        manualParamsFlow.value = manualDistancesIn(lastEffectiveUnitSystem).copy(
            zeroDistance = distance.coerceAtLeast(1f)
        )
    }

    fun updateMuzzleVelocity(velocityMps: Float) {
        profileOverridesFlow.value += ProfileOverride.MUZZLE_VELOCITY
        manualParamsFlow.value = manualParamsFlow.value.copy(muzzleVelocityMps = velocityMps)
    }

    fun updateBallisticCoefficient(bcG1: Float) {
        profileOverridesFlow.value += ProfileOverride.BALLISTIC_COEFFICIENT
        manualParamsFlow.value = manualParamsFlow.value.copy(ballisticCoefficientG1 = bcG1)
    }

    fun updateSightHeight(sightHeightInches: Float) {
        profileOverridesFlow.value += ProfileOverride.SIGHT_HEIGHT
        manualParamsFlow.value = manualParamsFlow.value.copy(sightHeightInches = sightHeightInches)
    }

    fun updateRiserHeight(riserHeightInches: Float) {
        profileOverridesFlow.value += ProfileOverride.RISER_HEIGHT
        manualParamsFlow.value = manualParamsFlow.value.copy(riserHeightInches = riserHeightInches)
    }

    fun toggleUnitSystem(unitSystem: MeasurementUnitSystem) {
        if (lastEffectiveUnitSystem == unitSystem) return
        profileOverridesFlow.value += ProfileOverride.UNIT_SYSTEM
        manualParamsFlow.value = manualDistancesIn(unitSystem)
        lastEffectiveUnitSystem = unitSystem
    }

    fun addCustomDistance(distance: Float) {
        val current = manualDistancesIn(lastEffectiveUnitSystem)
        val updated = (current.customDistances + distance).distinct().sorted()
        manualParamsFlow.value = current.copy(customDistances = updated)
    }

    fun removeCustomDistance(distance: Float) {
        removeCustomDistance(distance, lastEffectiveUnitSystem)
    }

    internal fun removeCustomDistance(distance: Float, representedUnit: MeasurementUnitSystem) {
        if (representedUnit != lastEffectiveUnitSystem) return
        val current = manualDistancesIn(lastEffectiveUnitSystem)
        val updated = current.customDistances.filterNot { it.equals(distance) }
        manualParamsFlow.value = current.copy(customDistances = updated)
    }

    fun resetOverrides() {
        profileOverridesFlow.value = emptySet()
    }

    private fun manualDistancesIn(unitSystem: MeasurementUnitSystem): BallisticTrajectoryParams {
        val current = manualParamsFlow.value
        if (current.unitSystem == unitSystem) return current
        fun convertZero(value: Float): Float = if (current.unitSystem.isMetric) {
            UnitConverterUtil.convertNominalDistanceMetersToYards(value)
        } else {
            UnitConverterUtil.convertNominalDistanceYardsToMeters(value)
        }
        fun convertCustom(value: Float): Float = if (current.unitSystem.isMetric) {
            UnitConverterUtil.metersToYards(value)
        } else {
            UnitConverterUtil.yardsToMeters(value)
        }
        return current.copy(
            unitSystem = unitSystem,
            zeroDistance = convertZero(current.zeroDistance),
            customDistances = current.customDistances.map(::convertCustom)
        )
    }

    private fun resolveEffectiveParams(
        manualParams: BallisticTrajectoryParams,
        overrides: Set<ProfileOverride>,
        activeProfile: ShootingProfile?,
        calibration: TargetCalibration,
        userSettings: UserSettings
    ): BallisticTrajectoryParams {
        return useCases.resolveBallisticTrajectoryParams(
            manualParams = manualParams,
            overrides = overrides,
            activeProfile = activeProfile,
            calibration = calibration,
            userSettings = userSettings
        ).also { lastEffectiveUnitSystem = it.unitSystem }
    }
}
