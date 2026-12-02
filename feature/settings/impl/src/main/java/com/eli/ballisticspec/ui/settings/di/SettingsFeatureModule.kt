package com.eli.ballisticspec.ui.settings.di

import com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCase
import com.eli.ballisticspec.feature.settings.presentation.AppearanceActionHandler
import com.eli.ballisticspec.ui.settings.SettingsUseCases
import com.eli.ballisticspec.ui.settings.SettingsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val settingsFeatureModule = module {
    single {
        SettingsUseCases(
            observeUserSettings = get(),
            updateUserSettings = get(),
            resetUserSettings = get(),
            changeTargetMeasurementUnit = get(),
            changeTargetDistanceUnit = get(),
            changeTargetTurretIncrement = get(),
            changeTargetVelocityUnit = get(),
            applyUnitSystemPreset = get()
        )
    }

    factoryOf(::SetAppearancePreferenceUseCase)
    factoryOf(::AppearanceActionHandler)
    viewModelOf(::SettingsViewModel)
}
