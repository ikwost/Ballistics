package com.eli.testai.shottimer.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShotTimerSession
import com.eli.testai.core.ui.AppSnackbarManager
import com.eli.testai.core.ui.UiSnackbar
import com.eli.testai.domain.usecase.DeleteShotTimerSessionUseCase
import com.eli.testai.domain.usecase.ObserveShotTimerSessionsUseCase
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ShotTimerHistoryUiState {
    data object Loading : ShotTimerHistoryUiState
    data class Success(val sessions: ImmutableList<ShotTimerSession> = persistentListOf()) : ShotTimerHistoryUiState
}

sealed interface ShotTimerHistoryUiAction {
    data class DeleteSession(val sessionId: String) : ShotTimerHistoryUiAction
}

class ShotTimerHistoryViewModel(
    observeShotTimerSessionsUseCase: ObserveShotTimerSessionsUseCase,
    private val deleteShotTimerSessionUseCase: DeleteShotTimerSessionUseCase,
    private val appSnackbarManager: AppSnackbarManager
) : ViewModel() {

    val uiState: StateFlow<ShotTimerHistoryUiState> = observeShotTimerSessionsUseCase()
        .map { sessions ->
            ShotTimerHistoryUiState.Success(sessions.toImmutableList()) as ShotTimerHistoryUiState
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ShotTimerHistoryUiState.Loading
        )

    fun onAction(action: ShotTimerHistoryUiAction) {
        when (action) {
            is ShotTimerHistoryUiAction.DeleteSession -> {
                viewModelScope.launch {
                    when (deleteShotTimerSessionUseCase(action.sessionId)) {
                        is Result.Success -> {
                            appSnackbarManager.showMessage(UiSnackbar.Success("Drill session deleted"))
                        }
                        is Result.Error -> {
                            appSnackbarManager.showMessage(UiSnackbar.Error("Failed to delete session"))
                        }
                    }
                }
            }
        }
    }
}
