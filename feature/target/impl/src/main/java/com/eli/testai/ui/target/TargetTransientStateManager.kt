package com.eli.testai.ui.target

import androidx.lifecycle.SavedStateHandle
import com.eli.testai.core.ui.serializedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

internal class TargetTransientStateManager(private val savedStateHandle: SavedStateHandle) {

    private var transientState: TargetTransientState by savedStateHandle.serializedState(TRANSIENT_STATE_KEY) {
        TargetTransientState()
    }

    private val _uiToggles = MutableStateFlow(
        TargetUiToggles(
            mode = try { AnalysisMode.valueOf(transientState.modeName) } catch (_: Exception) { AnalysisMode.CALIBRATE_SCALE },
            activeGroupIndex = transientState.activeGroupIndex,
            showStatsCard = transientState.showStatsCard,
            showTargetGrid = transientState.showTargetGrid,
            zoomScale = transientState.zoomScale,
            showGroupRow = transientState.showGroupRow
        )
    )
    val uiToggles: StateFlow<TargetUiToggles> = _uiToggles.asStateFlow()

    val currentState: TargetTransientState
        get() = transientState

    val transientStateFlow = savedStateHandle.getStateFlow<String?>(TRANSIENT_STATE_KEY, null)
        .map { jsonStr ->
            if (jsonStr != null) {
                try {
                    Json.decodeFromString<TargetTransientState>(jsonStr)
                } catch (_: Exception) {
                    TargetTransientState()
                }
            } else {
                TargetTransientState()
            }
        }

    fun setMode(mode: AnalysisMode) {
        transientState = transientState.copy(modeName = mode.name)
        _uiToggles.update { it.copy(mode = mode) }
    }

    fun clearTargetImageUri() {
        transientState = transientState.copy(targetImageUri = null, modeName = AnalysisMode.CALIBRATE_SCALE.name)
        _uiToggles.update { it.copy(showTargetGrid = false, mode = AnalysisMode.CALIBRATE_SCALE) }
    }

    fun setTargetImageUri(uriString: String?) {
        transientState = transientState.copy(targetImageUri = uriString)
    }

    fun toggleStatsCard() {
        transientState = transientState.copy(showStatsCard = !transientState.showStatsCard)
        _uiToggles.update { it.copy(showStatsCard = transientState.showStatsCard) }
    }

    fun toggleTargetGrid() {
        transientState = transientState.copy(showTargetGrid = !transientState.showTargetGrid)
        _uiToggles.update { it.copy(showTargetGrid = transientState.showTargetGrid) }
    }

    fun toggleGroupRow() {
        transientState = transientState.copy(showGroupRow = !transientState.showGroupRow)
        _uiToggles.update { it.copy(showGroupRow = transientState.showGroupRow) }
    }

    fun setActiveGroupIndex(index: Int) {
        transientState = transientState.copy(activeGroupIndex = index)
        _uiToggles.update { it.copy(activeGroupIndex = index) }
    }

    fun setZoomScale(scale: Float) {
        transientState = transientState.copy(zoomScale = scale)
        _uiToggles.update { it.copy(zoomScale = scale) }
    }

    companion object {
        private const val TRANSIENT_STATE_KEY = "transient_state"
    }
}

