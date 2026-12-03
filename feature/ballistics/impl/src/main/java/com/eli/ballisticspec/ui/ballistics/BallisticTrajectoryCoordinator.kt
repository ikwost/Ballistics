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
import com.eli.ballisticspec.domain.ballistics.BallisticTrajectoryDraft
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

    private fun currentDraft(): BallisticTrajectoryDraft = BallisticTrajectoryDraft(
        manualParams = manualParamsFlow.value,
        overrides = profileOverridesFlow.value,
        lastEffectiveUnitSystem = lastEffectiveUnitSystem
    )

    private inline fun updateDraft(transform: (BallisticTrajectoryDraft) -> BallisticTrajectoryDraft) {
        val current = currentDraft()
        val updated = transform(current)
        if (updated === current) return
        profileOverridesFlow.value = updated.overrides
        manualParamsFlow.value = updated.manualParams
        lastEffectiveUnitSystem = updated.lastEffectiveUnitSystem
    }

    fun selectAmmoPreset(preset: AmmoTrajectoryPreset) =
        updateDraft { it.withAmmoPreset(preset) }

    fun updateZeroDistance(distance: Float) =
        updateDraft { it.withZeroDistance(distance) }

    fun updateMuzzleVelocity(velocityMps: Float) =
        updateDraft { it.withMuzzleVelocity(velocityMps) }

    fun updateBallisticCoefficient(bcG1: Float) =
        updateDraft { it.withBallisticCoefficient(bcG1) }

    fun updateSightHeight(sightHeightInches: Float) =
        updateDraft { it.withSightHeight(sightHeightInches) }

    fun updateRiserHeight(riserHeightInches: Float) =
        updateDraft { it.withRiserHeight(riserHeightInches) }

    fun toggleUnitSystem(unitSystem: MeasurementUnitSystem) =
        updateDraft { it.withUnitSystem(unitSystem) }

    fun addCustomDistance(distance: Float) =
        updateDraft { it.addingCustomDistance(distance) }

    fun removeCustomDistance(distance: Float) {
        removeCustomDistance(distance, lastEffectiveUnitSystem)
    }

    internal fun removeCustomDistance(distance: Float, representedUnit: MeasurementUnitSystem) =
        updateDraft { it.removingCustomDistance(distance, representedUnit) }

    fun resetOverrides() =
        updateDraft { it.resettingOverrides() }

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
