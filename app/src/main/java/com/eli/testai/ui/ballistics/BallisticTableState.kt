package com.eli.testai.ui.ballistics

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.AngularCorrectionUnit
import com.eli.testai.domain.model.BallisticColumn
import com.eli.testai.domain.model.BallisticTrajectoryParams
import com.eli.testai.domain.model.BallisticTrajectoryResult
import com.eli.testai.domain.model.TrajectoryUnitSystem

/**
 * Sealed UI State for Ballistic Trajectory Table Screen
 */
@Stable
sealed interface BallisticTableUiState {
    @Immutable
    data object Loading : BallisticTableUiState

    @Immutable
    data class Error(val message: String) : BallisticTableUiState

    @Immutable
    data class Success(
        val params: BallisticTrajectoryParams,
        val result: BallisticTrajectoryResult,
        val selectedColumns: Set<BallisticColumn> = setOf(BallisticColumn.DISTANCE, BallisticColumn.ELEVATION, BallisticColumn.FLIGHT_TIME),
        val selectedCorrectionUnit: AngularCorrectionUnit = AngularCorrectionUnit.MOA,
        val customDistanceInputText: String = "",
        val userMessage: String? = null
    ) : BallisticTableUiState {
        val unitSystem: TrajectoryUnitSystem
            get() = params.unitSystem

        val isMetric: Boolean
            get() = params.unitSystem.isMetric
    }
}

/**
 * UI Actions for Ballistic Trajectory Table Screen
 */
sealed interface BallisticTableUiAction {
    data class SelectAmmoPreset(val preset: AmmoTrajectoryPreset) : BallisticTableUiAction
    data class UpdateZeroDistance(val distance: Float) : BallisticTableUiAction
    data class UpdateMuzzleVelocity(val velocityMps: Float) : BallisticTableUiAction
    data class UpdateBallisticCoefficient(val bcG1: Float) : BallisticTableUiAction
    data class UpdateSightHeight(val sightHeightInches: Float) : BallisticTableUiAction
    data class UpdateRiserHeight(val riserHeightInches: Float) : BallisticTableUiAction
    data class ToggleUnitSystem(val unitSystem: TrajectoryUnitSystem) : BallisticTableUiAction
    data class ToggleColumn(val column: BallisticColumn) : BallisticTableUiAction
    data class SelectCorrectionUnit(val unit: AngularCorrectionUnit) : BallisticTableUiAction
    data class UpdateCustomDistanceInput(val text: String) : BallisticTableUiAction
    data object AddCustomDistance : BallisticTableUiAction
    data class RemoveCustomDistance(val distance: Float) : BallisticTableUiAction
    data object ShareTable : BallisticTableUiAction
    data object ClearUserMessage : BallisticTableUiAction
}
