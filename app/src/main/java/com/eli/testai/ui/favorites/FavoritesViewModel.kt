package com.eli.testai.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.testai.domain.usecase.GetFavoritesUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val getFavoritesUseCase: GetFavoritesUseCase,
    private val selectActiveProfileUseCase: SelectActiveProfileUseCase,
    private val deleteFavoriteProfileUseCase: DeleteFavoriteProfileUseCase
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val userMessages = MutableStateFlow<List<UserMessage>>(emptyList())

    private fun showMessage(msg: String) {
        userMessages.update { it + UserMessage(id = System.currentTimeMillis(), message = msg) }
    }

    val uiState: StateFlow<FavoritesUiState> = combine(
        getFavoritesUseCase.getProfiles(),
        getFavoritesUseCase.activeProfile,
        isRefreshing,
        userMessages
    ) { profiles, activeProfile, refreshing, messages ->
        FavoritesUiState.Loaded(
            profiles = profiles.toImmutableList(),
            activeProfileId = activeProfile?.id,
            isRefreshing = refreshing,
            userMessages = messages.toImmutableList()
        ) as FavoritesUiState
    }
    .onStart { /* Handled by UseCases */ }
    .catch { emit(FavoritesUiState.Error(it.message ?: "Failed to load profiles") as FavoritesUiState) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState.Loading
    )

    fun onAction(action: FavoritesUiAction) {
        when (action) {
            is FavoritesUiAction.SelectProfile -> {
                viewModelScope.launch {
                    selectActiveProfileUseCase(action.profile)
                }
            }
            is FavoritesUiAction.DeleteProfile -> {
                viewModelScope.launch {
                    deleteFavoriteProfileUseCase(action.id)
                }
            }
            is FavoritesUiAction.MessageConsumed -> {
                userMessages.update { messages ->
                    messages.filterNot { it.id == action.messageId }
                }
            }
        }
    }
}
