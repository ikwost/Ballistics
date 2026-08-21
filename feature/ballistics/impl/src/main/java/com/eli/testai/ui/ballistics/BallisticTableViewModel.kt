package com.eli.testai.ui.ballistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.common.R
import com.eli.testai.core.model.AmmoTrajectoryPreset
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.ui.UiMessageManager
import com.eli.testai.core.ui.mapper.displayName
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import java.util.concurrent.atomic.AtomicBoolean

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
    private val isFirstLoad = AtomicBoolean(true)

    private val activeProfileFlow = useCases.observeActiveProfile()
        .onEach { profile ->
            if (profile != null) {
                applyProfileToTrajectory(profile)
            }
        }

    private fun updateTransientState(block: (BallisticTransientState) -> BallisticTransientState) {
        transientState = block(transientState)
        transientStateFlow.value = transientState
    }

    val uiState: StateFlow<BallisticTableUiState> = retryTrigger
        .onStart { emit(Unit) }
        .flatMapLatest {
            combine(
                activeProfileFlow,
                transientStateFlow,
                transientStateFlow
                    .map { it.params }
                    .distinctUntilChanged()
                    .flatMapLatest { params ->
                        flow {
                            val result = useCases.calculateBallisticTrajectory(params)
                            when (result) {
                                is Result.Success -> {
                                    isFirstLoad.set(false)
                                    emit(result.data)
                                }
                                is Result.Error -> {
                                    if (isFirstLoad.get()) {
                                        throw Exception("Failed to calculate trajectory.")
                                    } else {
                                        messageManager.showMessage(R.string.err_failed_calculate_trajectory)
                                    }
                                }
                            }
                        }
                    },
                messageManager.messages
            ) { _, transient, trajectoryResult, messages ->
                BallisticTableUiState.Success(
                    params = transient.params,
                    result = trajectoryResult,
                    selectedColumns = transient.selectedColumns.toImmutableSet(),
                    selectedCorrectionUnit = transient.selectedCorrectionUnit,
                    customDistanceInputText = transient.customDistanceInputText,
                    userMessages = messages.toImmutableList()
                ) as BallisticTableUiState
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
                updateTransientState { current ->
                    val oldUnit = current.params.unitSystem
                    if (oldUnit == action.unitSystem) return@updateTransientState current

                    val oldVelocityValue = if (oldUnit.isMetric) {
                        current.params.muzzleVelocityMps
                    } else {
                        current.params.muzzleVelocityFps
                    }

                    val newVelocityMps = if (action.unitSystem.isMetric) {
                        oldVelocityValue
                    } else {
                        oldVelocityValue * 0.3048f
                    }

                    current.copy(
                        params = current.params.copy(
                            unitSystem = action.unitSystem,
                            muzzleVelocityMps = newVelocityMps
                        )
                    )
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
                    messageManager.showMessage(R.string.err_invalid_custom_distance)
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