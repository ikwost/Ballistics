package com.eli.testai.shottimer.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.model.ShotTimerSession
import com.eli.testai.domain.usecase.DeleteShotTimerSessionUseCase
import com.eli.testai.domain.usecase.ObserveShotTimerSessionsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ShotTimerHistoryUiState {
    data object Loading : ShotTimerHistoryUiState
    data class Success(val sessions: List<ShotTimerSession>) : ShotTimerHistoryUiState
}

class ShotTimerHistoryViewModel(
    observeShotTimerSessionsUseCase: ObserveShotTimerSessionsUseCase,
    private val deleteShotTimerSessionUseCase: DeleteShotTimerSessionUseCase
) : ViewModel() {

    val uiState: StateFlow<ShotTimerHistoryUiState> = observeShotTimerSessionsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        ).let { flow ->
            kotlinx.coroutines.flow.combine(flow, kotlinx.coroutines.flow.flowOf(Unit)) { sessions, _ ->
                ShotTimerHistoryUiState.Success(sessions)
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ShotTimerHistoryUiState.Loading
            )
        }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            deleteShotTimerSessionUseCase(sessionId)
        }
    }
}
