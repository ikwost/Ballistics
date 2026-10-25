package com.eli.ballisticspec.shottimer.di

import com.eli.ballisticspec.shottimer.ui.ShotTimerUseCases
import com.eli.ballisticspec.shottimer.ui.ShotTimerViewModel
import com.eli.ballisticspec.shottimer.ui.history.ShotTimerHistoryViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val shotTimerFeatureModule = module {
    single {
        ShotTimerUseCases(
            saveSession = get(),
            saveDraft = get(),
            clearDraft = get(),
            observeLatestDraft = get(),
            calculateShotSplits = get(),
            selectActiveProfile = get(),
            getShootingProfiles = get(),
            observeActiveProfile = get(),
            observeUserSettings = get(),
            observeSessions = get(),
            deleteSession = get(),
            formatShotTimerReport = get()
        )
    }

    viewModelOf(::ShotTimerViewModel)
    viewModelOf(::ShotTimerHistoryViewModel)
}
