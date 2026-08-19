package com.eli.testai.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.common.R
import com.eli.testai.core.ui.UiMessageManager
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.testai.domain.usecase.GetFavoritesUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritesViewModel(
    private val getFavoritesUseCase: GetFavoritesUseCase,
    private val selectActiveProfileUseCase: SelectActiveProfileUseCase,
    private val deleteFavoriteProfileUseCase: DeleteFavoriteProfileUseCase
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    val messageManager = UiMessageManager()

    val uiState: StateFlow<FavoritesUiState> = combine(
        getFavoritesUseCase.getProfiles(),
        getFavoritesUseCase.activeProfile,
        isRefreshing,
        messageManager.messages
    ) { profiles, activeProfile, refreshing, messages ->
        FavoritesUiState.Loaded(
            profiles = profiles.toImmutableList(),
            activeProfileId = activeProfile?.id,
            isRefreshing = refreshing,
            userMessages = messages.toImmutableList()
        ) as FavoritesUiState
    }
    .onStart { /* Handled by UseCases */ }
    .catch { messageManager.showMessage(R.string.err_failed_load_profiles) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState.Loading
    )

    fun onAction(action: FavoritesUiAction) {
        when (action) {
            is FavoritesUiAction.SelectProfile -> {
                viewModelScope.launch {
                    try {
                        selectActiveProfileUseCase(action.profile)
                    } catch (_: Exception) {
                        messageManager.showMessage(R.string.err_failed_load_profiles)
                    }
                }
            }
            is FavoritesUiAction.DeleteProfile -> {
                viewModelScope.launch {
                    try {
                        val result = deleteFavoriteProfileUseCase(action.id)
                        if (result is Result.Error) {
                            messageManager.showMessage(R.string.err_failed_delete_profile)
                        }
                    } catch (_: Exception) {
                        messageManager.showMessage(R.string.err_failed_delete_profile)
                    }
                }
            }
            is FavoritesUiAction.MessageConsumed -> {
                messageManager.onMessageConsumed(action.messageId)
            }
        }
    }
}


