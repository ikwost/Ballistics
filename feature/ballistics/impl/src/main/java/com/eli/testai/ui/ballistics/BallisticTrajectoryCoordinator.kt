package com.eli.testai.ui.ballistics

import com.eli.testai.core.model.AmmoTrajectoryPreset
import com.eli.testai.core.model.BallisticTrajectoryParams
import com.eli.testai.core.model.BallisticTrajectoryResult
import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.MeasurementUnitSystem
import com.eli.testai.core.model.ProfileOverride
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.model.UserSettings
import com.eli.testai.core.model.unitSystem
import com.eli.testai.core.model.velocityMps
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

    val trajectoryDataFlow: Flow<BallisticTrajectoryData?> = effectiveParamsFlow
        .map { params ->
            val result = useCases.calculateBallisticTrajectory(params)
            if (result is Result.Success) {
                BallisticTrajectoryData(params = params, result = result.data)
            } else {
                null
            }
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
        manualParamsFlow.value = manualParamsFlow.value.copy(zeroDistance = distance.coerceAtLeast(1f))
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
        profileOverridesFlow.value += ProfileOverride.UNIT_SYSTEM
        manualParamsFlow.value = manualParamsFlow.value.copy(unitSystem = unitSystem)
    }

    fun addCustomDistance(distance: Float) {
        val updated = (manualParamsFlow.value.customDistances + distance).distinct().sorted()
        manualParamsFlow.value = manualParamsFlow.value.copy(customDistances = updated)
    }

    fun removeCustomDistance(distance: Float) {
        val updated = manualParamsFlow.value.customDistances.filterNot { it == distance }
        manualParamsFlow.value = manualParamsFlow.value.copy(customDistances = updated)
    }

    fun resetOverrides() {
        profileOverridesFlow.value = emptySet()
    }

    private fun resolveEffectiveParams(
        manualParams: BallisticTrajectoryParams,
        overrides: Set<ProfileOverride>,
        activeProfile: ShootingProfile?,
        calibration: TargetCalibration,
        userSettings: UserSettings
    ): BallisticTrajectoryParams {
        val effectiveUnit = if (ProfileOverride.UNIT_SYSTEM in overrides) {
            manualParams.unitSystem
        } else if (activeProfile != null) {
            activeProfile.unitSystem
        } else {
            userSettings.unitSystem
        }

        val baseParams = manualParams.copy(unitSystem = effectiveUnit)

        return if (activeProfile != null) {
            mergeProfileIntoParams(baseParams, activeProfile, overrides)
        } else {
            mergeTargetCalibrationIntoParams(baseParams, calibration, overrides)
        }
    }

    private fun mergeProfileIntoParams(
        currentParams: BallisticTrajectoryParams,
        profile: ShootingProfile,
        overrides: Set<ProfileOverride>
    ): BallisticTrajectoryParams {
        val caliber = CaliberPreset.fromValue(profile.caliberName)
        val matchedPreset = AmmoTrajectoryPreset.entries.find {
            it.defaultCaliber == caliber
        } ?: currentParams.ammoPreset

        val gunType = GunTypePreset.fromValue(profile.gunTypeName)
        val totalSightHeight = gunType.baseSightHeightInches

        val profileVelocityMps = profile.velocityMps?.takeIf { it > 0f }
            ?: matchedPreset.defaultMuzzleVelocityMps

        val zeroDistanceDisplay = profile.zeroDistanceYards
        val bc = if (profile.ballisticCoefficient > 0.01f) profile.ballisticCoefficient else matchedPreset.defaultBCG1
        val bulletGrain = profile.bulletGrain.toFloatOrNull() ?: matchedPreset.defaultGrain.toFloat()

        return currentParams.copy(
            ammoPreset = if (ProfileOverride.AMMO_PRESET in overrides) currentParams.ammoPreset else matchedPreset,
            zeroDistance = if (ProfileOverride.ZERO_DISTANCE in overrides) currentParams.zeroDistance else zeroDistanceDisplay.coerceAtLeast(10f),
            muzzleVelocityMps = if (ProfileOverride.MUZZLE_VELOCITY in overrides) currentParams.muzzleVelocityMps else profileVelocityMps,
            ballisticCoefficientG1 = if (ProfileOverride.BALLISTIC_COEFFICIENT in overrides) currentParams.ballisticCoefficientG1 else bc,
            sightHeightInches = if (ProfileOverride.SIGHT_HEIGHT in overrides) currentParams.sightHeightInches else totalSightHeight,
            riserHeightInches = if (ProfileOverride.RISER_HEIGHT in overrides) currentParams.riserHeightInches else profile.riserHeightInches,
            bulletWeightGrains = bulletGrain,
            customDistances = currentParams.customDistances
        )
    }

    private fun mergeTargetCalibrationIntoParams(
        currentParams: BallisticTrajectoryParams,
        calibration: TargetCalibration,
        overrides: Set<ProfileOverride>
    ): BallisticTrajectoryParams {
        val matchedPreset = AmmoTrajectoryPreset.entries.find {
            it.defaultCaliber == calibration.caliber
        } ?: currentParams.ammoPreset

        val totalSightHeight = calibration.gunType.baseSightHeightInches
        val velFps = calibration.metadata.velocityFps.toFloatOrNull()
        val muzzleVelMps = if (velFps != null && velFps > 0f) {
            velFps * 0.3048f
        } else {
            matchedPreset.defaultMuzzleVelocityMps
        }

        val zeroDistanceDisplay = calibration.zeroDistanceValue
        val bc = if (calibration.metadata.ballisticCoefficient > 0.01f) {
            calibration.metadata.ballisticCoefficient
        } else {
            matchedPreset.defaultBCG1
        }
        val bulletGrain = calibration.metadata.bulletGrain.toFloatOrNull() ?: matchedPreset.defaultGrain.toFloat()

        return currentParams.copy(
            ammoPreset = if (ProfileOverride.AMMO_PRESET in overrides) currentParams.ammoPreset else matchedPreset,
            zeroDistance = if (ProfileOverride.ZERO_DISTANCE in overrides) currentParams.zeroDistance else zeroDistanceDisplay.coerceAtLeast(10f),
            muzzleVelocityMps = if (ProfileOverride.MUZZLE_VELOCITY in overrides) currentParams.muzzleVelocityMps else muzzleVelMps,
            ballisticCoefficientG1 = if (ProfileOverride.BALLISTIC_COEFFICIENT in overrides) currentParams.ballisticCoefficientG1 else bc,
            sightHeightInches = if (ProfileOverride.SIGHT_HEIGHT in overrides) currentParams.sightHeightInches else totalSightHeight,
            riserHeightInches = if (ProfileOverride.RISER_HEIGHT in overrides) currentParams.riserHeightInches else calibration.riserHeightInches,
            bulletWeightGrains = bulletGrain,
            customDistances = currentParams.customDistances
        )
    }
}
