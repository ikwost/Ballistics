package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class AndroidAppearancePreferencesRepository(
    private val userSettingsRepository: UserSettingsRepository
) : AppearancePreferencesRepository {
    override val appearancePreferences = userSettingsRepository.userSettings.map { settings ->
        val theme = when (settings.themeMode) {
            ThemeMode.SYSTEM -> AppearanceTheme.System
            ThemeMode.LIGHT -> AppearanceTheme.Light
            ThemeMode.DARK -> AppearanceTheme.Dark
            ThemeMode.NIGHT_VISION -> AppearanceTheme.PlatformSpecific
        }
        AppearancePreferences(theme = theme, language = settings.language)
    }.distinctUntilChanged()

    override suspend fun apply(change: AppearancePreferenceChange) {
        userSettingsRepository.updateSettings { current ->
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
