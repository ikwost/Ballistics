package com.eli.ballisticspec.core.preferences.domain

import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.preferences.model.ThemeChoice

sealed interface AppearancePreferenceChange {
    data class SelectTheme(val theme: ThemeChoice) : AppearancePreferenceChange

    data class SelectLanguage(val language: AppLanguage) : AppearancePreferenceChange
}
