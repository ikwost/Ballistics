package com.eli.ballisticspec.ui.settings.di

import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCase
import com.eli.ballisticspec.feature.settings.presentation.AppearanceActionHandler
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides

@ContributesTo(AppScope::class)
interface SettingsFeatureBindings {
    @Provides
    fun provideSetAppearancePreferenceUseCase(
        repository: AppearancePreferencesRepository,
    ): SetAppearancePreferenceUseCase = SetAppearancePreferenceUseCase(repository)

    @Provides
    fun provideAppearanceActionHandler(
        setAppearancePreference: SetAppearancePreferenceUseCase,
    ): AppearanceActionHandler = AppearanceActionHandler(setAppearancePreference)
}
