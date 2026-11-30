package com.eli.ballisticspec.core.preferences.model

import com.eli.ballisticspec.core.model.AppLanguage

data class AppearancePreferences(
    val theme: AppearanceTheme = AppearanceTheme.System,
    val language: AppLanguage = AppLanguage.SYSTEM,
)
