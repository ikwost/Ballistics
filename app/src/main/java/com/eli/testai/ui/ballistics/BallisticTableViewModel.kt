package com.eli.testai.ui.ballistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.BallisticTrajectoryParams
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BallisticTableViewModel @Inject constructor(
    private val calculateBallisticTrajectoryUseCase: CalculateBallisticTrajectoryUseCase,
    private val targetRepository: TargetRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<BallisticTableUiState>(BallisticTableUiState.Loading)
    val uiState: StateFlow<BallisticTableUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<BallisticTableUiEvent>(Channel.BUFFERED)
    val uiEvent: Flow<BallisticTableUiEvent> = _uiEvent.receiveAsFlow()

    private var currentParams = BallisticTrajectoryParams()

    init {
        recalculateTrajectory(currentParams)

        viewModelScope.launch {
            targetRepository.activeProfile.collect { profile ->
                if (profile != null) {
                    applyProfileToTrajectory(profile)
                }
            }
        }
    }

    private fun applyProfileToTrajectory(profile: ShootingProfile) {
        val matchedPreset = AmmoTrajectoryPreset.entries.find {
            it.defaultCaliber.displayName == profile.caliberName
        } ?: currentParams.ammoPreset

        val velocityFps = profile.velocityFps.toFloatOrNull()
        val velocityMps = if (velocityFps != null && velocityFps > 0f) {
            velocityFps * 0.3048f
        } else {
            matchedPreset.defaultMuzzleVelocityMps
        }

        val updatedParams = currentParams.copy(
            ammoPreset = matchedPreset,
            zeroDistance = profile.distanceYards.coerceAtLeast(10f),
            muzzleVelocityMps = velocityMps,
            sightHeightInches = matchedPreset.defaultSightHeightInches
        )
        currentParams = updatedParams
        recalculateTrajectory(updatedParams)
    }

    fun onAction(action: BallisticTableUiAction) {
        when (action) {
            is BallisticTableUiAction.SelectAmmoPreset -> {
                val newParams = currentParams.copy(
                    ammoPreset = action.preset,
                    muzzleVelocityMps = action.preset.defaultMuzzleVelocityMps,
                    ballisticCoefficientG1 = action.preset.defaultBCG1,
                    sightHeightInches = action.preset.defaultSightHeightInches
                )
                recalculateTrajectory(newParams)
            }
            is BallisticTableUiAction.UpdateZeroDistance -> {
                val newParams = currentParams.copy(zeroDistance = action.distance)
                recalculateTrajectory(newParams)
            }
            is BallisticTableUiAction.UpdateMuzzleVelocity -> {
                val newParams = currentParams.copy(muzzleVelocityMps = action.velocityMps)
                recalculateTrajectory(newParams)
            }
            is BallisticTableUiAction.UpdateBallisticCoefficient -> {
                val newParams = currentParams.copy(ballisticCoefficientG1 = action.bcG1)
                recalculateTrajectory(newParams)
            }
            is BallisticTableUiAction.UpdateSightHeight -> {
                val newParams = currentParams.copy(sightHeightInches = action.sightHeightInches)
                recalculateTrajectory(newParams)
            }
            is BallisticTableUiAction.UpdateRiserHeight -> {
                val newParams = currentParams.copy(riserHeightInches = action.riserHeightInches)
                recalculateTrajectory(newParams)
            }
            is BallisticTableUiAction.ToggleUnitSystem -> {
                val newParams = currentParams.copy(unitSystem = action.unitSystem)
                recalculateTrajectory(newParams)
            }
            is BallisticTableUiAction.ToggleColumn -> {
                _uiState.update { currentState ->
                    if (currentState is BallisticTableUiState.Success) {
                        val currentCols = currentState.selectedColumns
                        val newCols = if (action.column.isRemovable && currentCols.contains(action.column)) {
                            currentCols - action.column
                        } else {
                            currentCols + action.column
                        }
                        currentState.copy(selectedColumns = newCols)
                    } else currentState
                }
            }
            is BallisticTableUiAction.SelectCorrectionUnit -> {
                _uiState.update { currentState ->
                    if (currentState is BallisticTableUiState.Success) {
                        currentState.copy(selectedCorrectionUnit = action.unit)
                    } else currentState
                }
            }
            is BallisticTableUiAction.UpdateCustomDistanceInput -> {
                _uiState.update { currentState ->
                    if (currentState is BallisticTableUiState.Success) {
                        currentState.copy(customDistanceInputText = action.text)
                    } else currentState
                }
            }
            is BallisticTableUiAction.AddCustomDistance -> {
                val state = _uiState.value as? BallisticTableUiState.Success ?: return
                val inputVal = state.customDistanceInputText.toFloatOrNull()
                if (inputVal != null && inputVal > 0f && inputVal <= 2000f) {
                    val updatedCustom = (currentParams.customDistances + inputVal).distinct().sorted()
                    val newParams = currentParams.copy(customDistances = updatedCustom)
                    recalculateTrajectory(newParams, customInputText = "")
                } else {
                    viewModelScope.launch {
                        _uiEvent.send(BallisticTableUiEvent.ShowSnackbar(com.eli.testai.ui.util.UiText.StringResource(com.eli.testai.R.string.invalid_distance_error)))
                    }
                }
            }
            is BallisticTableUiAction.RemoveCustomDistance -> {
                val updatedCustom = currentParams.customDistances.filterNot { it == action.distance }
                val newParams = currentParams.copy(customDistances = updatedCustom)
                recalculateTrajectory(newParams)
            }
            is BallisticTableUiAction.ShareTable -> {
                shareTable()
            }
            is BallisticTableUiAction.ClearUserMessage -> {
                _uiState.update { currentState ->
                    if (currentState is BallisticTableUiState.Success) {
                        currentState.copy(userMessage = null)
                    } else currentState
                }
            }
        }
    }

    private fun recalculateTrajectory(
        params: BallisticTrajectoryParams,
        customInputText: String? = null
    ) {
        currentParams = params
        viewModelScope.launch {
            when (val result = calculateBallisticTrajectoryUseCase(params)) {
                is Result.Success -> {
                    _uiState.update { currentState ->
                        val text = customInputText ?: (currentState as? BallisticTableUiState.Success)?.customDistanceInputText ?: ""
                        val prevCols = (currentState as? BallisticTableUiState.Success)?.selectedColumns ?: setOf(com.eli.testai.domain.model.BallisticColumn.DISTANCE, com.eli.testai.domain.model.BallisticColumn.ELEVATION, com.eli.testai.domain.model.BallisticColumn.FLIGHT_TIME)
                        val prevUnit = (currentState as? BallisticTableUiState.Success)?.selectedCorrectionUnit ?: com.eli.testai.domain.model.AngularCorrectionUnit.MOA
                        BallisticTableUiState.Success(
                            params = params,
                            result = result.data,
                            selectedColumns = prevCols,
                            selectedCorrectionUnit = prevUnit,
                            customDistanceInputText = text
                        )
                    }
                }
                is Result.Error -> {
                    _uiState.value = BallisticTableUiState.Error("Failed to calculate trajectory.")
                }
            }
        }
    }

    private fun shareTable() {
        val state = _uiState.value as? BallisticTableUiState.Success ?: return
        viewModelScope.launch {
            _uiEvent.send(BallisticTableUiEvent.ShareTableAsImage(state))
        }
    }
}

