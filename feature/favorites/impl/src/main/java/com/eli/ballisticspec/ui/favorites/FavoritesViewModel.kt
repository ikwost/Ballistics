package com.eli.ballisticspec.ui.favorites

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.UiMessageManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import com.eli.ballisticspec.core.model.ShootingProfile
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
@AssistedInject
class FavoritesViewModel(
    private val useCases: FavoritesUseCases,
    @Assisted @Suppress("unused") private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(FavoritesViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): FavoritesViewModel =
            create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): FavoritesViewModel
    }

    private val isRefreshing = MutableStateFlow(false)
    private val retryTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val appliedProfile = MutableStateFlow<ShootingProfile?>(null)
    private val deleteRetryOwnership = ProfileDeleteRetryOwnership()
    val messageManager = UiMessageManager()

    val uiState: StateFlow<FavoritesUiState> = retryTrigger
        .onStart { emit(Unit) }
        .flatMapLatest {
            combine(
                useCases.getFavorites(),
                isRefreshing,
                messageManager.messages,
                appliedProfile,
                deleteRetryOwnership.retryId
            ) { profiles, refreshing, messages, applied, deleteRetryId ->
                val activeProfileId = profiles.firstOrNull { it.isActive }?.id
                FavoritesUiState.Loaded(
                    profiles = profiles.toImmutableList(),
                    activeProfileId = activeProfileId,
                    isRefreshing = refreshing,
                    appliedProfile = applied,
                    deleteRetryProfileId = deleteRetryId,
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
                appliedProfile.value = null
                viewModelScope.launch {
                    try {
                        when (useCases.selectActiveProfile(action.profile)) {
                            is Result.Success -> {
                                deleteRetryOwnership.selectionSucceeded()
                                appliedProfile.value = action.profile
                                messageManager.showMessage(AppSnackbar.Favorites.ProfileApplied(action.profile.title))
                            }
                            is Result.Error -> messageManager.showMessage(AppSnackbar.Favorites.FailedToLoadProfiles)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        messageManager.showMessage(AppSnackbar.Favorites.FailedToLoadProfiles)
                    }
                }
            }
            is FavoritesUiAction.DeleteProfile -> {
                deleteProfile(action.id)
            }
            FavoritesUiAction.RetryDelete -> deleteRetryOwnership.retryId.value?.let(::deleteProfile)
            is FavoritesUiAction.ProfileAppliedConsumed -> {
                if (appliedProfile.value?.id == action.profileId) appliedProfile.value = null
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

    private fun deleteProfile(id: String) {
        appliedProfile.value = null
        viewModelScope.launch {
            try {
                if (deleteRetryOwnership.delete(id, useCases.deleteFavoriteProfile) is Result.Error) {
                    messageManager.showMessage(AppSnackbar.Favorites.FailedToDeleteProfile)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messageManager.showMessage(AppSnackbar.Favorites.FailedToDeleteProfile)
            }
        }
    }
}
