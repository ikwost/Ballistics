package com.eli.ballisticspec.shottimer.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.shottimer.ui.ShotTimerUseCases
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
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

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class ShotTimerHistoryViewModel(
    private val useCases: ShotTimerUseCases,
    private val appSnackbarManager: AppSnackbarManager
) : ViewModel() {

    val uiState: StateFlow<ShotTimerHistoryUiState> = useCases.observeSessions()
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
                    when (useCases.deleteSession(action.sessionId)) {
                        is Result.Success -> {
                            appSnackbarManager.showMessage(AppSnackbar.ShotTimer.SessionDeleted)
                        }
                        is Result.Error -> {
                            appSnackbarManager.showMessage(AppSnackbar.ShotTimer.SessionDeleteFailed)
                        }
                    }
                }
            }
        }
    }
}
