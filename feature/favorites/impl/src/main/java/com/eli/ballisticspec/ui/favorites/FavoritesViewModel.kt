package com.eli.ballisticspec.ui.favorites

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.UiMessageManager
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModel(
    private val useCases: FavoritesUseCases,
    @Suppress("unused") private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val retryTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val messageManager = UiMessageManager()

    val uiState: StateFlow<FavoritesUiState> = retryTrigger
        .onStart { emit(Unit) }
        .flatMapLatest {
            combine(
                useCases.getFavorites(),
                isRefreshing,
                messageManager.messages
            ) { profiles, refreshing, messages ->
                val activeProfileId = profiles.firstOrNull { it.isActive }?.id
                FavoritesUiState.Loaded(
                    profiles = profiles.toImmutableList(),
                    activeProfileId = activeProfileId,
                    isRefreshing = refreshing,
                    userMessages = messages.toImmutableList()
                ) as FavoritesUiState
            }
        }
        .catch { emit(FavoritesUiState.Error(it.message ?: "Failed to load profiles")) }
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
                        useCases.selectActiveProfile(action.profile)
                        messageManager.showMessage(AppSnackbar.Favorites.ProfileApplied(action.profile.title))
                    } catch (_: Exception) {
                        messageManager.showMessage(AppSnackbar.Favorites.FailedToLoadProfiles)
                    }
                }
            }
            is FavoritesUiAction.DeleteProfile -> {
                viewModelScope.launch {
                    try {
                        val result = useCases.deleteFavoriteProfile(action.id)
                        if (result is Result.Error) {
                            messageManager.showMessage(AppSnackbar.Favorites.FailedToDeleteProfile)
                        }
                    } catch (_: Exception) {
                        messageManager.showMessage(AppSnackbar.Favorites.FailedToDeleteProfile)
                    }
                }
            }
            is FavoritesUiAction.Refresh -> {
                viewModelScope.launch {
                    isRefreshing.value = true
                    try {
                        retryTrigger.tryEmit(Unit)
                    } finally {
                        isRefreshing.value = false
                    }
                }
            }
            is FavoritesUiAction.Retry -> {
                retryTrigger.tryEmit(Unit)
            }
            is FavoritesUiAction.MessageConsumed -> {
                messageManager.onMessageConsumed(action.messageId)
            }
        }
    }
}
