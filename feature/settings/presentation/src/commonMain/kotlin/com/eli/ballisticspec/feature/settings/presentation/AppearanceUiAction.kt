package com.eli.ballisticspec.feature.settings.presentation

import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.preferences.model.ThemeChoice

sealed interface AppearanceUiAction {
    data class SelectTheme(val theme: ThemeChoice) : AppearanceUiAction
    data class SelectLanguage(val language: AppLanguage) : AppearanceUiAction
    data object RetryRead : AppearanceUiAction
    data class AcknowledgeMessage(val id: Long) : AppearanceUiAction
}
