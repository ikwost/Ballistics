package com.eli.ballisticspec.ui.ballistics.di

import com.eli.ballisticspec.ui.ballistics.BallisticTableViewModel
import com.eli.ballisticspec.ui.ballistics.BallisticUseCases
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val ballisticsFeatureModule = module {
    single {
        BallisticUseCases(
            calculateBallisticTrajectory = get(),
            observeActiveProfile = get(),
            observeUserSettings = get(),
            observeActiveCalibration = get(),
            resolveBallisticTrajectoryParams = get()
        )
    }

    viewModelOf(::BallisticTableViewModel)
}
