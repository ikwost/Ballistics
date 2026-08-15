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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BallisticTableViewModel @Inject constructor(
    private val calculateBallisticTrajectoryUseCase: CalculateBallisticTrajectoryUseCase,
    private val targetRepository: TargetRepository
) : ViewModel() {

    private val _trajectoryParams = MutableStateFlow(BallisticTrajectoryParams())
    val trajectoryParams: StateFlow<BallisticTrajectoryParams> = _trajectoryParams.asStateFlow()

    private val _uiState = MutableStateFlow<BallisticTableUiState>(BallisticTableUiState.Loading)
    val uiState: StateFlow<BallisticTableUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<BallisticTableUiEvent>(Channel.BUFFERED)
    val uiEvent: Flow<BallisticTableUiEvent> = _uiEvent.receiveAsFlow()

    init {
        // Reactive pipeline: recalculate trajectory on Dispatchers.Default whenever params change.
        // flatMapLatest automatically cancels stale in-flight trajectory calculations.
        _trajectoryParams
            .flatMapLatest { params ->
                flow {
                    emit(calculateBallisticTrajectoryUseCase(params))
                }
            }
            .onEach { result ->
                when (result) {
                    is Result.Success -> {
                        _uiState.update { currentState ->
                            val prevCols = (currentState as? BallisticTableUiState.Success)?.selectedColumns
                                ?: setOf(
                                    com.eli.testai.domain.model.BallisticColumn.DISTANCE,
                                    com.eli.testai.domain.model.BallisticColumn.ELEVATION,
                                    com.eli.testai.domain.model.BallisticColumn.FLIGHT_TIME
                                )
                            val prevUnit = (currentState as? BallisticTableUiState.Success)?.selectedCorrectionUnit
                                ?: com.eli.testai.domain.model.AngularCorrectionUnit.MOA
                            val prevText = (currentState as? BallisticTableUiState.Success)?.customDistanceInputText ?: ""

                            BallisticTableUiState.Success(
                                params = _trajectoryParams.value,
                                result = result.data,
                                selectedColumns = prevCols,
                                selectedCorrectionUnit = prevUnit,
                                customDistanceInputText = prevText
                            )
                        }
                    }
                    is Result.Error -> {
                        _uiState.value = BallisticTableUiState.Error("Failed to calculate trajectory.")
                    }
                }
            }
            .launchIn(viewModelScope)

        // Observe active shooting profile with onStart initialization
        targetRepository.activeProfile
            .onStart { /* Declarative flow initialization hook */ }
            .onEach { profile ->
                if (profile != null) {
                    applyProfileToTrajectory(profile)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun applyProfileToTrajectory(profile: ShootingProfile) {
        _trajectoryParams.update { current ->
            val matchedPreset = AmmoTrajectoryPreset.entries.find {
                it.defaultCaliber.displayName == profile.caliberName
            } ?: current.ammoPreset

            val velocityFps = profile.velocityFps.toFloatOrNull()
            val velocityMps = if (velocityFps != null && velocityFps > 0f) {
                velocityFps * 0.3048f
            } else {
                matchedPreset.defaultMuzzleVelocityMps
            }

            current.copy(
                ammoPreset = matchedPreset,
                zeroDistance = profile.distanceYards.coerceAtLeast(10f),
                muzzleVelocityMps = velocityMps,
                sightHeightInches = matchedPreset.defaultSightHeightInches
            )
        }
    }

    fun onAction(action: BallisticTableUiAction) {
        when (action) {
            is BallisticTableUiAction.SelectAmmoPreset -> {
                _trajectoryParams.update { current ->
                    current.copy(
                        ammoPreset = action.preset,
                        muzzleVelocityMps = action.preset.defaultMuzzleVelocityMps,
                        ballisticCoefficientG1 = action.preset.defaultBCG1,
                        sightHeightInches = action.preset.defaultSightHeightInches
                    )
                }
            }
            is BallisticTableUiAction.UpdateZeroDistance -> {
                _trajectoryParams.update { it.copy(zeroDistance = action.distance) }
            }
            is BallisticTableUiAction.UpdateMuzzleVelocity -> {
                _trajectoryParams.update { it.copy(muzzleVelocityMps = action.velocityMps) }
            }
            is BallisticTableUiAction.UpdateBallisticCoefficient -> {
                _trajectoryParams.update { it.copy(ballisticCoefficientG1 = action.bcG1) }
            }
            is BallisticTableUiAction.UpdateSightHeight -> {
                _trajectoryParams.update { it.copy(sightHeightInches = action.sightHeightInches) }
            }
            is BallisticTableUiAction.UpdateRiserHeight -> {
                _trajectoryParams.update { it.copy(riserHeightInches = action.riserHeightInches) }
            }
            is BallisticTableUiAction.ToggleUnitSystem -> {
                _trajectoryParams.update { it.copy(unitSystem = action.unitSystem) }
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
                    _trajectoryParams.update { current ->
                        val updatedCustom = (current.customDistances + inputVal).distinct().sorted()
                        current.copy(customDistances = updatedCustom)
                    }
                    _uiState.update { currentState ->
                        if (currentState is BallisticTableUiState.Success) {
                            currentState.copy(customDistanceInputText = "")
                        } else currentState
                    }
                } else {
                    viewModelScope.launch {
                        _uiEvent.send(BallisticTableUiEvent.ShowSnackbar(com.eli.testai.ui.util.UiText.StringResource(com.eli.testai.R.string.invalid_distance_error)))
                    }
                }
            }
            is BallisticTableUiAction.RemoveCustomDistance -> {
                _trajectoryParams.update { current ->
                    val updatedCustom = current.customDistances.filterNot { it == action.distance }
                    current.copy(customDistances = updatedCustom)
                }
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

    private fun shareTable() {
        val state = _uiState.value as? BallisticTableUiState.Success ?: return
        viewModelScope.launch {
            _uiEvent.send(BallisticTableUiEvent.ShareTableAsImage(state))
        }
    }
}
