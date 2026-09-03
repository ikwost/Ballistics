package com.eli.testai.ui.settings.di

import com.eli.testai.ui.settings.SettingsUseCases
import com.eli.testai.ui.settings.SettingsViewModel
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
