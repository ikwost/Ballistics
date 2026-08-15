package com.eli.testai.ui.ballistics

import com.eli.testai.ui.util.UiText

/**
 * One-shot UI side-effect events emitted by [BallisticTableViewModel].
 * Handled via [kotlinx.coroutines.flow.receiveAsFlow] in the Composable layer.
 */
sealed interface BallisticTableUiEvent {
    data class ShareTableAsImage(val state: BallisticTableUiState.Success) : BallisticTableUiEvent
    data class ShowSnackbar(val message: UiText) : BallisticTableUiEvent
}
