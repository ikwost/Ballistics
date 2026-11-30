package com.eli.ballisticspec.ui.settings

import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCase
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.feature.settings.presentation.AppearanceActionHandler
import kotlinx.coroutines.flow.map

internal fun appearanceHandlerFor(settings: UserSettingsRepository): AppearanceActionHandler {
    val adapter = object : AppearancePreferencesRepository {
        override val appearancePreferences = settings.userSettings.map { current ->
            val theme = when (current.themeMode) {
                ThemeMode.SYSTEM -> AppearanceTheme.System
                ThemeMode.LIGHT -> AppearanceTheme.Light
                ThemeMode.DARK -> AppearanceTheme.Dark
                ThemeMode.NIGHT_VISION -> AppearanceTheme.PlatformSpecific
            }
            AppearancePreferences(theme, current.language)
        }

        override suspend fun apply(change: AppearancePreferenceChange) {
            settings.updateSettings { current ->
                when (change) {
                    is AppearancePreferenceChange.SelectLanguage -> current.copy(language = change.language)
                    is AppearancePreferenceChange.SelectTheme -> current.copy(themeMode = when (change.theme) {
                        ThemeChoice.System -> ThemeMode.SYSTEM
                        ThemeChoice.Light -> ThemeMode.LIGHT
                        ThemeChoice.Dark -> ThemeMode.DARK
                    })
                }
            }
        }
    }
    return AppearanceActionHandler(SetAppearancePreferenceUseCase(adapter))
}
