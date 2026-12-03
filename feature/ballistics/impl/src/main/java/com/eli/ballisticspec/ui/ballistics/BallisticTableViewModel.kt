package com.eli.ballisticspec.ui.ballistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.UiMessageManager
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.ballistics.BallisticTrajectoryDraft
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn

/**
 * Presentation Orchestrator ViewModel for the Ballistics Trajectory Table feature.
 * Coordinates Tier 1 sub-stateholders ([BallisticTrajectoryCoordinator], [BallisticTransientStateManager],
 * and [UiMessageManager]) into a unified [uiState] stream with the independent energy display preference.
 */
@AssistedInject
class BallisticTableViewModel(
    useCases: BallisticUseCases,
    @Assisted savedStateHandle: SavedStateHandle
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(BallisticTableViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): BallisticTableViewModel =
            create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): BallisticTableViewModel
    }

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
        messageManager.messages,
        useCases.observeUserSettings().map { it.unitPreferences.energyUnit }.distinctUntilChanged()
    ) { attempt, transient, messages, energyUnit ->
        if (attempt.result is Result.Success) {
            val trajectoryData = BallisticTrajectoryData(attempt.params, attempt.result.data)
            transientStateManager.syncParams(
                params = trajectoryData.params,
                overrides = trajectoryCoordinator.profileOverridesFlow.value
            )
            BallisticTableUiState.Success(
                params = trajectoryData.params,
                result = trajectoryData.result,
                energyUnit = energyUnit,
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
                val inputVal = BallisticTrajectoryDraft.parseValidCustomDistance(
                    transientStateManager.transientState.customDistanceInputText
                )
                if (inputVal != null) {
                    trajectoryCoordinator.addCustomDistance(inputVal)
                    transientStateManager.clearCustomDistanceInput()
                } else {
                    messageManager.showMessage(AppSnackbar.Ballistics.InvalidCustomDistance)
                }
            }
            is BallisticTableUiAction.RemoveCustomDistance -> {
                val representedUnit = when (val current = uiState.value) {
                    is BallisticTableUiState.Success -> current.result.params.unitSystem
                    is BallisticTableUiState.Error -> current.params.unitSystem
                    BallisticTableUiState.Loading -> return
                }
                trajectoryCoordinator.removeCustomDistance(action.distance, representedUnit)
            }
            is BallisticTableUiAction.MessageConsumed -> {
                messageManager.onMessageConsumed(action.messageId)
            }
        }
    }
}
