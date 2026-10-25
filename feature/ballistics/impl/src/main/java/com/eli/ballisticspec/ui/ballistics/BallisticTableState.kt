package com.eli.ballisticspec.ui.ballistics

import com.eli.ballisticspec.core.model.EnergyUnit
import androidx.compose.runtime.Immutable
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.model.isMetric
import com.eli.ballisticspec.core.ui.UserMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class BallisticTransientState(
    val params: BallisticTrajectoryParams = BallisticTrajectoryParams(),
    val customDistanceInputText: String = "",
    val selectedColumns: Set<BallisticColumn> = setOf(BallisticColumn.DISTANCE, BallisticColumn.ELEVATION_ANGLE, BallisticColumn.TURRET_CLICKS, BallisticColumn.FLIGHT_TIME),
    val selectedCorrectionUnit: AngularCorrectionUnit = AngularCorrectionUnit.MOA,
    val profileOverrides: Set<ProfileOverride> = emptySet()
)

/**
 * Sealed UI State for Ballistic Trajectory Table Screen
 */
@Immutable
sealed interface BallisticTableUiState {
    @Immutable
    data object Loading : BallisticTableUiState

    @Immutable
    data class Error(
        val message: String,
        val params: BallisticTrajectoryParams = BallisticTrajectoryParams()
    ) : BallisticTableUiState

    @Immutable
    data class Success(
        val params: BallisticTrajectoryParams,
        val result: BallisticTrajectoryResult,
        val energyUnit: EnergyUnit = EnergyUnit.FOOT_POUNDS,
        val selectedColumns: ImmutableSet<BallisticColumn> = persistentSetOf(BallisticColumn.DISTANCE, BallisticColumn.ELEVATION_ANGLE, BallisticColumn.TURRET_CLICKS, BallisticColumn.FLIGHT_TIME),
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
