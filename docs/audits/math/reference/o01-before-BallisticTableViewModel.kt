package com.eli.ballisticspec.ui.ballistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.UiMessageManager
import com.eli.ballisticspec.core.model.Result
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Presentation Orchestrator ViewModel for the Ballistics Trajectory Table feature.
 * Coordinates Tier 1 sub-stateholders ([BallisticTrajectoryCoordinator], [BallisticTransientStateManager],
 * and [UiMessageManager]) into a unified [uiState] stream using standard 3-flow combine.
 */
class BallisticTableViewModel(
    useCases: BallisticUseCases,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val transientStateManager = BallisticTransientStateManager(savedStateHandle)
    val messageManager = UiMessageManager()

    val trajectoryCoordinator = BallisticTrajectoryCoordinator(
        useCases = useCases,
        initialParams = transientStateManager.transientState.params,
        initialOverrides = transientStateManager.transientState.profileOverrides
    )

    val uiState: StateFlow<BallisticTableUiState> = combine(
        trajectoryCoordinator.trajectoryOutcomeFlow,
        transientStateManager.transientFlow,
        messageManager.messages
    ) { attempt, transient, messages ->
        if (attempt.result is Result.Success) {
            val trajectoryData = BallisticTrajectoryData(attempt.params, attempt.result.data)
            transientStateManager.syncParams(
                params = trajectoryData.params,
                overrides = trajectoryCoordinator.profileOverridesFlow.value
            )
            BallisticTableUiState.Success(
                params = trajectoryData.params,
                result = trajectoryData.result,
                selectedColumns = transient.selectedColumns.toImmutableSet(),
                selectedCorrectionUnit = transient.selectedCorrectionUnit,
                customDistanceInputText = transient.customDistanceInputText,
                userMessages = messages.toImmutableList()
            ) as BallisticTableUiState
        } else {
            BallisticTableUiState.Error("", attempt.params)
        }
    }
    .catch { emit(BallisticTableUiState.Error("")) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BallisticTableUiState.Loading
    )

    fun onAction(action: BallisticTableUiAction) {
        when (action) {
            is BallisticTableUiAction.SelectAmmoPreset -> {
                trajectoryCoordinator.selectAmmoPreset(action.preset)
            }
            is BallisticTableUiAction.UpdateZeroDistance -> {
                trajectoryCoordinator.updateZeroDistance(action.distance)
            }
            is BallisticTableUiAction.UpdateMuzzleVelocity -> {
                trajectoryCoordinator.updateMuzzleVelocity(action.velocityMps)
            }
            is BallisticTableUiAction.UpdateBallisticCoefficient -> {
                trajectoryCoordinator.updateBallisticCoefficient(action.bcG1)
            }
            is BallisticTableUiAction.UpdateSightHeight -> {
                trajectoryCoordinator.updateSightHeight(action.sightHeightInches)
            }
            is BallisticTableUiAction.UpdateRiserHeight -> {
                trajectoryCoordinator.updateRiserHeight(action.riserHeightInches)
            }
            is BallisticTableUiAction.ToggleUnitSystem -> {
                trajectoryCoordinator.toggleUnitSystem(action.unitSystem)
            }
            is BallisticTableUiAction.ToggleColumn -> {
                transientStateManager.toggleColumn(action.column)
            }
            is BallisticTableUiAction.SelectCorrectionUnit -> {
                transientStateManager.selectCorrectionUnit(action.unit)
            }
            is BallisticTableUiAction.UpdateCustomDistanceInput -> {
                transientStateManager.updateCustomDistanceInput(action.text)
            }
            is BallisticTableUiAction.AddCustomDistance -> {
                val inputVal = transientStateManager.transientState.customDistanceInputText.toFloatOrNull()
                if (inputVal != null && inputVal > 0f && inputVal <= 2000f) {
                    trajectoryCoordinator.addCustomDistance(inputVal)
                    transientStateManager.clearCustomDistanceInput()
                } else {
                    messageManager.showMessage(AppSnackbar.Ballistics.InvalidCustomDistance)
                }
            }
            is BallisticTableUiAction.RemoveCustomDistance -> {
                trajectoryCoordinator.removeCustomDistance(action.distance)
            }
            is BallisticTableUiAction.MessageConsumed -> {
                messageManager.onMessageConsumed(action.messageId)
            }
        }
    }
}
