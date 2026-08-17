package com.eli.testai.ui.favorites

import com.eli.testai.domain.model.ShootingProfile

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

data class UserMessage(val id: Long, val message: String)

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState
    
    data class Loaded(
        val profiles: ImmutableList<ShootingProfile> = persistentListOf(),
        val activeProfileId: String? = null,
        val isRefreshing: Boolean = false,
        val userMessages: ImmutableList<UserMessage> = persistentListOf()
    ) : FavoritesUiState
    
    data class Error(val message: String) : FavoritesUiState
}

sealed interface FavoritesUiAction {
    data class SelectProfile(val profile: ShootingProfile) : FavoritesUiAction
    data class DeleteProfile(val id: String) : FavoritesUiAction
    data class MessageConsumed(val messageId: Long) : FavoritesUiAction
}

