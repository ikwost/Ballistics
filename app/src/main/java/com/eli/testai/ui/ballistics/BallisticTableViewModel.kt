package com.eli.testai.ui.ballistics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.domain.model.BallisticTrajectoryParams
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BallisticTableViewModel @Inject constructor(
    private val calculateBallisticTrajectoryUseCase: CalculateBallisticTrajectoryUseCase,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<BallisticTableUiState>(BallisticTableUiState.Loading)
    val uiState: StateFlow<BallisticTableUiState> = _uiState.asStateFlow()

    private var currentParams = BallisticTrajectoryParams()

    init {
        recalculateTrajectory(currentParams)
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
                    _uiState.update { currentState ->
                        if (currentState is BallisticTableUiState.Success) {
                            currentState.copy(userMessage = "Please enter a valid distance (1 - 2000)")
                        } else currentState
                    }
                }
            }
            is BallisticTableUiAction.RemoveCustomDistance -> {
                val updatedCustom = currentParams.customDistances.filterNot { it == action.distance }
                val newParams = currentParams.copy(customDistances = updatedCustom)
                recalculateTrajectory(newParams)
            }
            is BallisticTableUiAction.CopyTableToClipboard -> {
                copyTableToClipboard()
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

    private fun copyTableToClipboard() {
        val state = _uiState.value as? BallisticTableUiState.Success ?: return
        val res = state.result
        val unit = state.unitSystem
        val activeCols = com.eli.testai.domain.model.BallisticColumn.entries.filter { state.selectedColumns.contains(it) }

        val sb = StringBuilder()
        sb.appendLine("=== Ballistic Trajectory Table ===")
        sb.appendLine("Caliber / Preset: ${state.params.ammoPreset.displayName}")
        sb.appendLine("Zero Distance: ${state.params.zeroDistance} ${unit.distanceUnitSymbol}")
        sb.appendLine("Muzzle Velocity: ${"%.0f".format(state.params.muzzleVelocityMps)} m/s")
        sb.appendLine("Ballistic Coeff (G1): ${"%.3f".format(state.params.ballisticCoefficientG1)}")
        sb.appendLine("Sight Height: ${"%.2f".format(state.params.sightHeightInches)} in")
        sb.appendLine("----------------------------------")
        
        // Header
        val headerRow = activeCols.joinToString(" | ") { col ->
            if (col == com.eli.testai.domain.model.BallisticColumn.SCOPE_CORRECTION) {
                "Scope (${state.selectedCorrectionUnit.symbol})"
            } else {
                col.title
            }
        }
        sb.appendLine(headerRow)
        sb.appendLine("-".repeat(headerRow.length.coerceAtLeast(34)))

        // Data rows
        for (pt in res.points) {
            val rowValues = activeCols.map { col ->
                when (col) {
                    com.eli.testai.domain.model.BallisticColumn.DISTANCE -> "${pt.distance.toInt()} ${unit.distanceUnitSymbol}"
                    com.eli.testai.domain.model.BallisticColumn.ELEVATION -> pt.displayDeviation(unit)
                    com.eli.testai.domain.model.BallisticColumn.SCOPE_CORRECTION -> pt.displayCorrection(state.selectedCorrectionUnit)
                    com.eli.testai.domain.model.BallisticColumn.VELOCITY -> pt.displayVelocity(state.isMetric)
                    com.eli.testai.domain.model.BallisticColumn.ENERGY -> pt.displayEnergy(state.isMetric)
                    com.eli.testai.domain.model.BallisticColumn.FLIGHT_TIME -> "${pt.flightTimeMs.toInt()} ms"
                }
            }
            sb.appendLine(rowValues.joinToString(" | "))
        }

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard != null) {
            val clip = ClipData.newPlainText("Ballistic Trajectory Table", sb.toString())
            clipboard.setPrimaryClip(clip)
            _uiState.update { currentState ->
                if (currentState is BallisticTableUiState.Success) {
                    currentState.copy(userMessage = "Trajectory table copied to clipboard!")
                } else currentState
            }
        }
    }
}
