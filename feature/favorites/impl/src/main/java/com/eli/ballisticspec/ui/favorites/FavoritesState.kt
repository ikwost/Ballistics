package com.eli.ballisticspec.ui.favorites

import androidx.compose.runtime.Immutable
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.ui.UserMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState
    
    @Immutable
    data class Loaded(
        val profiles: ImmutableList<ShootingProfile> = persistentListOf(),
        val activeProfileId: String? = null,
        val isRefreshing: Boolean = false,
        val userMessages: ImmutableList<UserMessage> = persistentListOf()
    ) : FavoritesUiState
    
    @Immutable
    data class Error(val message: String) : FavoritesUiState
}

sealed interface FavoritesUiAction {
    data class SelectProfile(val profile: ShootingProfile) : FavoritesUiAction
    data class DeleteProfile(val id: String) : FavoritesUiAction
    data object Refresh : FavoritesUiAction
    data object Retry : FavoritesUiAction
    data class MessageConsumed(val messageId: Long) : FavoritesUiAction
}


