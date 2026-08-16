package com.eli.testai.ui.ballistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BallisticTableViewModel @Inject constructor(
    private val calculateBallisticTrajectoryUseCase: CalculateBallisticTrajectoryUseCase,
    private val targetRepository: TargetRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val TRANSIENT_STATE_KEY = "transient_state"
    var transientState: BallisticTransientState
        get() {
            val jsonStr = savedStateHandle.get<String>(TRANSIENT_STATE_KEY)
            return if (jsonStr != null) {
                try {
                    kotlinx.serialization.json.Json.decodeFromString(jsonStr)
                } catch (e: Exception) { BallisticTransientState() }
            } else BallisticTransientState()
        }
        private set(value) {
            savedStateHandle[TRANSIENT_STATE_KEY] = kotlinx.serialization.json.Json.encodeToString(value)
        }

    private val transientStateFlow = MutableStateFlow(transientState)
    private val userMessages = MutableStateFlow<List<UserMessage>>(emptyList())
    private val retryTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var isFirstLoad = true

    private fun showMessage(msg: String) {
        userMessages.update { it + UserMessage(id = System.currentTimeMillis(), message = msg) }
    }

    private fun updateTransientState(block: (BallisticTransientState) -> BallisticTransientState) {
        transientState = block(transientState)
        transientStateFlow.value = transientState
    }

    val uiState: StateFlow<BallisticTableUiState> = retryTrigger
        .onStart { emit(Unit) }
        .flatMapLatest {
            combine(
                transientStateFlow,
                transientStateFlow
                    .map { it.params }
                    .distinctUntilChanged()
                    .flatMapLatest { params ->
                        flow {
                            val result = calculateBallisticTrajectoryUseCase(params)
                            when (result) {
                                is Result.Success -> {
                                    isFirstLoad = false
                                    emit(result.data)
                                }
                                is Result.Error -> {
                                    if (isFirstLoad) {
                                        throw Exception("Failed to calculate trajectory.")
                                    } else {
                                        showMessage("Failed to calculate trajectory.")
                                    }
                                }
                            }
                        }
                    },
                userMessages
            ) { transient, trajectoryResult, messages ->
                BallisticTableUiState.Success(
                    params = transient.params,
                    result = trajectoryResult,
                    selectedColumns = transient.selectedColumns,
                    selectedCorrectionUnit = transient.selectedCorrectionUnit,
                    customDistanceInputText = transient.customDistanceInputText,
                    userMessages = messages.toImmutableList()
                ) as BallisticTableUiState
            }
            .onStart {
                viewModelScope.launch {
                    targetRepository.activeProfile.collect { profile ->
                        if (profile != null) {
                            applyProfileToTrajectory(profile)
                        }
                    }
                }
            }
        }
        .catch { emit(BallisticTableUiState.Error(it.message ?: "Failed to calculate trajectory.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BallisticTableUiState.Loading
        )

    private fun applyProfileToTrajectory(profile: ShootingProfile) {
        updateTransientState { currentTransient ->
            val currentParams = currentTransient.params
            val matchedPreset = AmmoTrajectoryPreset.entries.find {
                it.defaultCaliber.displayName == profile.caliberName
            } ?: currentParams.ammoPreset

            val velocityFps = profile.velocityFps.toFloatOrNull()
            val velocityMps = if (velocityFps != null && velocityFps > 0f) {
                velocityFps * 0.3048f
            } else {
                matchedPreset.defaultMuzzleVelocityMps
            }

            currentTransient.copy(
                params = currentParams.copy(
                    ammoPreset = matchedPreset,
                    zeroDistance = profile.distanceYards.coerceAtLeast(10f),
                    muzzleVelocityMps = velocityMps,
                    sightHeightInches = matchedPreset.defaultSightHeightInches
                )
            )
        }
    }

    fun onAction(action: BallisticTableUiAction) {
        when (action) {
            is BallisticTableUiAction.SelectAmmoPreset -> {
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
                updateTransientState { it.copy(params = it.params.copy(zeroDistance = action.distance)) }
            }
            is BallisticTableUiAction.UpdateMuzzleVelocity -> {
                updateTransientState { it.copy(params = it.params.copy(muzzleVelocityMps = action.velocityMps)) }
            }
            is BallisticTableUiAction.UpdateBallisticCoefficient -> {
                updateTransientState { it.copy(params = it.params.copy(ballisticCoefficientG1 = action.bcG1)) }
            }
            is BallisticTableUiAction.UpdateSightHeight -> {
                updateTransientState { it.copy(params = it.params.copy(sightHeightInches = action.sightHeightInches)) }
            }
            is BallisticTableUiAction.UpdateRiserHeight -> {
                updateTransientState { it.copy(params = it.params.copy(riserHeightInches = action.riserHeightInches)) }
            }
            is BallisticTableUiAction.ToggleUnitSystem -> {
                updateTransientState { it.copy(params = it.params.copy(unitSystem = action.unitSystem)) }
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
                    showMessage("Invalid custom distance.")
                }
            }
            is BallisticTableUiAction.RemoveCustomDistance -> {
                updateTransientState { current ->
                    val updatedCustom = current.params.customDistances.filterNot { it == action.distance }
                    current.copy(params = current.params.copy(customDistances = updatedCustom))
                }
            }
            is BallisticTableUiAction.MessageConsumed -> {
                userMessages.update { messages ->
                    messages.filterNot { it.id == action.messageId }
                }
            }
        }
    }
}
