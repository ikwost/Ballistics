package com.eli.ballisticspec.ui.ballistics

import androidx.lifecycle.SavedStateHandle
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.ui.serializedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Tier 1 Sub-StateHolder managing transient UI state, table column selections,
 * angular correction units, custom distance text drafts, and SavedStateHandle persistence.
 */
class BallisticTransientStateManager(
    savedStateHandle: SavedStateHandle
) {
    var transientState: BallisticTransientState by savedStateHandle.serializedState(TRANSIENT_STATE_KEY) {
        BallisticTransientState()
    }
        private set

    val transientFlow: StateFlow<BallisticTransientState>
        field = MutableStateFlow(transientState)

    private fun updateState(transform: (BallisticTransientState) -> BallisticTransientState) {
        transientState = transform(transientState)
        transientFlow.value = transientState
    }

    fun toggleColumn(column: BallisticColumn) {
        updateState { current ->
            val currentCols = current.selectedColumns
            val newCols = if (column.isRemovable && currentCols.contains(column)) {
                currentCols - column
            } else {
                currentCols + column
            }
            current.copy(selectedColumns = newCols)
        }
    }

    fun selectCorrectionUnit(unit: AngularCorrectionUnit) {
        updateState { it.copy(selectedCorrectionUnit = unit) }
    }

    fun updateCustomDistanceInput(text: String) {
        updateState { it.copy(customDistanceInputText = text) }
    }

    fun clearCustomDistanceInput() {
        updateState { it.copy(customDistanceInputText = "") }
    }

    fun syncParams(params: BallisticTrajectoryParams, overrides: Set<ProfileOverride>) {
        updateState { it.copy(params = params, profileOverrides = overrides) }
    }

    companion object {
        private const val TRANSIENT_STATE_KEY = "transient_state"
    }
}
