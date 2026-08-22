package com.eli.testai.ui.ballistics

import androidx.compose.runtime.Immutable
import com.eli.testai.core.model.AmmoTrajectoryPreset
import com.eli.testai.core.model.AngularCorrectionUnit
import com.eli.testai.core.model.BallisticColumn
import com.eli.testai.core.model.BallisticTrajectoryParams
import com.eli.testai.core.model.BallisticTrajectoryResult
import com.eli.testai.core.model.MeasurementUnitSystem
import com.eli.testai.core.model.isMetric
import com.eli.testai.core.ui.UserMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class BallisticTransientState(
    val params: BallisticTrajectoryParams = BallisticTrajectoryParams(),
    val customDistances: List<Float> = emptyList(),
    val customDistanceInputText: String = "",
    val selectedColumns: Set<BallisticColumn> = setOf(BallisticColumn.DISTANCE, BallisticColumn.ELEVATION, BallisticColumn.FLIGHT_TIME),
    val selectedCorrectionUnit: AngularCorrectionUnit = AngularCorrectionUnit.MOA
)

/**
 * Sealed UI State for Ballistic Trajectory Table Screen
 */
@Immutable
sealed interface BallisticTableUiState {
    @Immutable
    data object Loading : BallisticTableUiState

    @Immutable
    data class Error(val message: String) : BallisticTableUiState

    @Immutable
    data class Success(
        val params: BallisticTrajectoryParams,
        val result: BallisticTrajectoryResult,
        val selectedColumns: kotlinx.collections.immutable.ImmutableSet<BallisticColumn> = kotlinx.collections.immutable.persistentSetOf(BallisticColumn.DISTANCE, BallisticColumn.ELEVATION, BallisticColumn.FLIGHT_TIME),
        val selectedCorrectionUnit: AngularCorrectionUnit = AngularCorrectionUnit.MOA,
        val customDistanceInputText: String = "",
        val userMessages: ImmutableList<UserMessage> = persistentListOf()
    ) : BallisticTableUiState {
        val unitSystem: MeasurementUnitSystem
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
    data class ToggleUnitSystem(val unitSystem: MeasurementUnitSystem) : BallisticTableUiAction
    data class ToggleColumn(val column: BallisticColumn) : BallisticTableUiAction
    data class SelectCorrectionUnit(val unit: AngularCorrectionUnit) : BallisticTableUiAction
    data class UpdateCustomDistanceInput(val text: String) : BallisticTableUiAction
    data object AddCustomDistance : BallisticTableUiAction
    data class RemoveCustomDistance(val distance: Float) : BallisticTableUiAction
    data class MessageConsumed(val messageId: Long) : BallisticTableUiAction
}


