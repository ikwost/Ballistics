package com.eli.testai.ui.ballistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.model.AmmoTrajectoryPreset
import com.eli.testai.core.model.BallisticTrajectoryParams
import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.unitSystem
import com.eli.testai.core.ui.AppSnackbar
import com.eli.testai.core.ui.UiMessageManager
import com.eli.testai.core.ui.serializedState
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

private enum class ProfileOverride {
    AMMO_PRESET,
    ZERO_DISTANCE,
    MUZZLE_VELOCITY,
    SIGHT_HEIGHT,
    UNIT_SYSTEM
}

@OptIn(ExperimentalCoroutinesApi::class)
class BallisticTableViewModel(
    private val useCases: BallisticUseCases,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    var transientState: BallisticTransientState by savedStateHandle.serializedState(TRANSIENT_STATE_KEY) {
        BallisticTransientState()
    }
        private set

    val messageManager = UiMessageManager()

    private val transientStateFlow = MutableStateFlow(transientState)
    private val retryTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val profileOverrides = MutableStateFlow<Set<ProfileOverride>>(emptySet())

    private fun updateTransientState(block: (BallisticTransientState) -> BallisticTransientState) {
        transientState = block(transientState)
        transientStateFlow.value = transientState
    }

    private val activeProfileFlow = useCases.observeActiveProfile()
        .distinctUntilChanged()
        .onEach { profile ->
            profileOverrides.value = emptySet()
            if (profile != null) {
                val caliber = CaliberPreset.fromValue(profile.caliberName)
                val matchedPreset = AmmoTrajectoryPreset.entries.find {
                    it.defaultCaliber == caliber
                }
                val gunType = GunTypePreset.fromValue(profile.gunTypeName)
                val velocityFps = profile.velocityFps.toFloatOrNull()
                val velMps = if (velocityFps != null && velocityFps > 0f) {
                    velocityFps * 0.3048f
                } else {
                    matchedPreset?.defaultMuzzleVelocityMps ?: 930f
                }
                val bc = if (profile.ballisticCoefficient > 0.01f) profile.ballisticCoefficient else (matchedPreset?.defaultBCG1 ?: 0.304f)
                val profileUnit = profile.unitSystem

                updateTransientState { current ->
                    current.copy(
                        params = current.params.copy(
                            ammoPreset = matchedPreset ?: current.params.ammoPreset,
                            muzzleVelocityMps = velMps,
                            ballisticCoefficientG1 = bc,
                            sightHeightInches = gunType.baseSightHeightInches,
                            riserHeightInches = profile.riserHeightInches,
                            zeroDistance = profile.zeroDistanceYards.coerceAtLeast(10f),
                            unitSystem = profileUnit
                        )
                    )
                }
            }
        }

    private val activeCalibrationFlow = useCases.observeActiveCalibration()
        .onEach { calibration ->
            profileOverrides.value = emptySet()
            val matchedPreset = AmmoTrajectoryPreset.entries.find {
                it.defaultCaliber == calibration.caliber
            }
            if (matchedPreset != null) {
                updateTransientState { current ->
                    current.copy(
                        params = current.params.copy(
                            ammoPreset = matchedPreset,
                            muzzleVelocityMps = matchedPreset.defaultMuzzleVelocityMps,
                            ballisticCoefficientG1 = matchedPreset.defaultBCG1,
                            sightHeightInches = calibration.gunType.baseSightHeightInches,
                            riserHeightInches = calibration.riserHeightInches,
                            zeroDistance = calibration.zeroDistanceValue.coerceAtLeast(10f)
                        )
                    )
                }
            }
        }

    private val userSettingsFlow = useCases.observeUserSettings()
        .distinctUntilChanged()
        .onEach { settings ->
            val targetUnit = settings.unitSystem
            updateTransientState { current ->
                if (current.params.unitSystem != targetUnit && ProfileOverride.UNIT_SYSTEM !in profileOverrides.value) {
                    current.copy(
                        params = current.params.copy(unitSystem = targetUnit)
                    )
                } else current
            }
        }

    private val effectiveParamsFlow = combine(
        transientStateFlow.map { it.params }.distinctUntilChanged(),
        activeProfileFlow,
        activeCalibrationFlow,
        userSettingsFlow,
        profileOverrides
    ) { params, activeProfile, calibration, userSettings, overrides ->
        val effectiveUnit = if (ProfileOverride.UNIT_SYSTEM in overrides) {
            params.unitSystem
        } else if (activeProfile != null) {
            activeProfile.unitSystem
        } else {
            userSettings.unitSystem
        }
        val paramsWithSettings = params.copy(unitSystem = effectiveUnit)
        if (activeProfile != null) {
            mergeProfileIntoParams(paramsWithSettings, activeProfile, overrides)
        } else {
            mergeTargetCalibrationIntoParams(paramsWithSettings, calibration, overrides)
        }
    }.distinctUntilChanged()

    private val trajectoryFlow = effectiveParamsFlow
        .map { params ->
            val result = useCases.calculateBallisticTrajectory(params)
            (result as? Result.Success)?.data
        }

    val uiState: StateFlow<BallisticTableUiState> = retryTrigger
        .onStart { emit(Unit) }
        .flatMapLatest {
            combine(
                trajectoryFlow,
                effectiveParamsFlow,
                transientStateFlow,
                messageManager.messages
            ) { trajectoryResult, effectiveParams, transient, messages ->
                if (trajectoryResult != null) {
                    BallisticTableUiState.Success(
                        params = effectiveParams,
                        result = trajectoryResult,
                        selectedColumns = transient.selectedColumns.toImmutableSet(),
                        selectedCorrectionUnit = transient.selectedCorrectionUnit,
                        customDistanceInputText = transient.customDistanceInputText,
                        userMessages = messages.toImmutableList()
                    ) as BallisticTableUiState
                } else {
                    BallisticTableUiState.Loading
                }
            }
        }
        .catch { emit(BallisticTableUiState.Error(it.message ?: "Failed to calculate trajectory.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BallisticTableUiState.Loading
        )

    private fun mergeTargetCalibrationIntoParams(
        currentParams: BallisticTrajectoryParams,
        calibration: com.eli.testai.core.model.TargetCalibration,
        overrides: Set<ProfileOverride>
    ): BallisticTrajectoryParams {
        val matchedPreset = AmmoTrajectoryPreset.entries.find {
            it.defaultCaliber == calibration.caliber
        } ?: currentParams.ammoPreset

        val totalSightHeight = calibration.gunType.baseSightHeightInches
        val velFps = calibration.metadata.velocityFps.toFloatOrNull()
        val muzzleVelMps = if (ProfileOverride.MUZZLE_VELOCITY in overrides) {
            currentParams.muzzleVelocityMps
        } else if (velFps != null && velFps > 0f) {
            velFps * 0.3048f
        } else {
            matchedPreset.defaultMuzzleVelocityMps
        }

        val zeroDistanceDisplay = calibration.zeroDistanceValue
        val bc = if (ProfileOverride.AMMO_PRESET in overrides) {
            currentParams.ballisticCoefficientG1
        } else if (calibration.metadata.ballisticCoefficient > 0.01f && calibration.metadata.ballisticCoefficient != 0.243f) {
            calibration.metadata.ballisticCoefficient
        } else {
            matchedPreset.defaultBCG1
        }

        val targetDist = calibration.distanceValue
        val customDistances = if (targetDist > 0f && !currentParams.customDistances.contains(targetDist)) {
            (currentParams.customDistances + targetDist).sorted()
        } else {
            currentParams.customDistances
        }

        return currentParams.copy(
            ammoPreset = if (ProfileOverride.AMMO_PRESET in overrides) currentParams.ammoPreset else matchedPreset,
            zeroDistance = if (ProfileOverride.ZERO_DISTANCE in overrides) currentParams.zeroDistance else zeroDistanceDisplay.coerceAtLeast(10f),
            muzzleVelocityMps = muzzleVelMps,
            ballisticCoefficientG1 = bc,
            sightHeightInches = if (ProfileOverride.SIGHT_HEIGHT in overrides) currentParams.sightHeightInches else totalSightHeight,
            riserHeightInches = calibration.riserHeightInches,
            customDistances = customDistances
        )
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

        val velocityFps = profile.velocityFps.toFloatOrNull()
        val profileVelocityMps = if (velocityFps != null && velocityFps > 0f) {
            velocityFps * 0.3048f
        } else {
            matchedPreset.defaultMuzzleVelocityMps
        }

        val zeroDistanceDisplay = profile.zeroDistanceYards
        val bc = if (profile.ballisticCoefficient > 0.01f) profile.ballisticCoefficient else matchedPreset.defaultBCG1

        val targetDist = profile.distanceYards
        val customDistances = if (targetDist > 0f && !currentParams.customDistances.contains(targetDist)) {
            (currentParams.customDistances + targetDist).sorted()
        } else {
            currentParams.customDistances
        }

        return currentParams.copy(
            ammoPreset = if (ProfileOverride.AMMO_PRESET in overrides) currentParams.ammoPreset else matchedPreset,
            zeroDistance = if (ProfileOverride.ZERO_DISTANCE in overrides) currentParams.zeroDistance else zeroDistanceDisplay.coerceAtLeast(10f),
            muzzleVelocityMps = if (ProfileOverride.MUZZLE_VELOCITY in overrides) currentParams.muzzleVelocityMps else profileVelocityMps,
            ballisticCoefficientG1 = bc,
            sightHeightInches = if (ProfileOverride.SIGHT_HEIGHT in overrides) currentParams.sightHeightInches else totalSightHeight,
            riserHeightInches = profile.riserHeightInches,
            customDistances = customDistances
        )
    }

    fun onAction(action: BallisticTableUiAction) {
        when (action) {
            is BallisticTableUiAction.SelectAmmoPreset -> {
                profileOverrides.value += setOf(
                    ProfileOverride.AMMO_PRESET,
                    ProfileOverride.MUZZLE_VELOCITY,
                    ProfileOverride.SIGHT_HEIGHT
                )
                updateTransientState {
                    it.copy(
                        params = it.params.copy(
                            ammoPreset = action.preset,
                            muzzleVelocityMps = action.preset.defaultMuzzleVelocityMps,
                            ballisticCoefficientG1 = action.preset.defaultBCG1,
                            sightHeightInches = action.preset.defaultSightHeightInches
                        )
                    )
                }
            }
            is BallisticTableUiAction.UpdateZeroDistance -> {
                profileOverrides.value += ProfileOverride.ZERO_DISTANCE
                updateTransientState { it.copy(params = it.params.copy(zeroDistance = action.distance)) }
            }
            is BallisticTableUiAction.UpdateMuzzleVelocity -> {
                profileOverrides.value += ProfileOverride.MUZZLE_VELOCITY
                updateTransientState { it.copy(params = it.params.copy(muzzleVelocityMps = action.velocityMps)) }
            }
            is BallisticTableUiAction.UpdateBallisticCoefficient -> {
                updateTransientState { it.copy(params = it.params.copy(ballisticCoefficientG1 = action.bcG1)) }
            }
            is BallisticTableUiAction.UpdateSightHeight -> {
                profileOverrides.value += ProfileOverride.SIGHT_HEIGHT
                updateTransientState { it.copy(params = it.params.copy(sightHeightInches = action.sightHeightInches)) }
            }
            is BallisticTableUiAction.UpdateRiserHeight -> {
                updateTransientState { it.copy(params = it.params.copy(riserHeightInches = action.riserHeightInches)) }
            }
            is BallisticTableUiAction.ToggleUnitSystem -> {
                profileOverrides.value += ProfileOverride.UNIT_SYSTEM
                updateTransientState { current ->
                    current.copy(params = current.params.copy(unitSystem = action.unitSystem))
                }
            }
            is BallisticTableUiAction.ToggleColumn -> {
                updateTransientState { current ->
                    val currentCols = current.selectedColumns
                    val newCols = if (action.column.isRemovable && currentCols.contains(action.column)) {
                        currentCols - action.column
                    } else {
                        currentCols + action.column
                    }
                    current.copy(selectedColumns = newCols)
                }
            }
            is BallisticTableUiAction.SelectCorrectionUnit -> {
                updateTransientState { it.copy(selectedCorrectionUnit = action.unit) }
            }
            is BallisticTableUiAction.UpdateCustomDistanceInput -> {
                updateTransientState { it.copy(customDistanceInputText = action.text) }
            }
            is BallisticTableUiAction.AddCustomDistance -> {
                val inputVal = transientState.customDistanceInputText.toFloatOrNull()
                if (inputVal != null && inputVal > 0f && inputVal <= 2000f) {
                    updateTransientState { current ->
                        val updatedCustom = (current.params.customDistances + inputVal).distinct().sorted()
                        current.copy(
                            params = current.params.copy(customDistances = updatedCustom),
                            customDistanceInputText = ""
                        )
                    }
                } else {
                    messageManager.showMessage(AppSnackbar.Ballistics.InvalidCustomDistance)
                }
            }
            is BallisticTableUiAction.RemoveCustomDistance -> {
                updateTransientState { current ->
                    val updatedCustom = current.params.customDistances.filterNot { it == action.distance }
                    current.copy(params = current.params.copy(customDistances = updatedCustom))
                }
            }
            is BallisticTableUiAction.MessageConsumed -> {
                messageManager.onMessageConsumed(action.messageId)
            }
        }
    }

    companion object {
        private const val TRANSIENT_STATE_KEY = "transient_state"
    }
}