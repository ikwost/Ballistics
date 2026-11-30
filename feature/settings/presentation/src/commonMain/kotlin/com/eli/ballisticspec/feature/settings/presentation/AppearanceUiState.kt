package com.eli.ballisticspec.feature.settings.presentation

import com.eli.ballisticspec.core.preferences.model.AppearancePreferences

data class AppearanceUiState(
    val content: Content = Content.Loading,
    val pendingMessages: List<AppearanceUiMessage> = emptyList()
) {
    sealed interface Content {
        data object Loading : Content
        data class Ready(val preferences: AppearancePreferences) : Content
        data object ReadError : Content
    }
}
