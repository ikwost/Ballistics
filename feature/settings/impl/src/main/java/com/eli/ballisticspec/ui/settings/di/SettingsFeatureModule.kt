package com.eli.ballisticspec.ui.settings.di

import com.eli.ballisticspec.ui.settings.SettingsUseCases
import com.eli.ballisticspec.ui.settings.SettingsViewModel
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

    viewModelOf(::SettingsViewModel)
}
