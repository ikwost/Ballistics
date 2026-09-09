package com.eli.ballisticspec

import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.data.di.dataModule
import com.eli.ballisticspec.di.domainModule
import com.eli.ballisticspec.feature.hitfactor.di.hitFactorFeatureModule
import com.eli.ballisticspec.feature.sniper.di.sniperFeatureModule
import com.eli.ballisticspec.shottimer.di.shotTimerFeatureModule
import com.eli.ballisticspec.ui.ballistics.di.ballisticsFeatureModule
import com.eli.ballisticspec.ui.favorites.di.favoritesFeatureModule
import com.eli.ballisticspec.ui.settings.di.settingsFeatureModule
import com.eli.ballisticspec.ui.target.di.targetFeatureModule
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    includes(
        dataModule,
        domainModule,
        targetFeatureModule,
        ballisticsFeatureModule,
        favoritesFeatureModule,
        settingsFeatureModule,
        shotTimerFeatureModule,
        hitFactorFeatureModule,
        sniperFeatureModule
    )

    // Serialization
    single { Json { ignoreUnknownKeys = true; isLenient = true } }

    // Global App Message Manager
    singleOf(::AppSnackbarManager)

    // MainActivity
    single {
        MainActivityUseCases(
            observeUserSettings = get()
        )
    }
    viewModelOf(::MainActivityViewModel)
}