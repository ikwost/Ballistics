package com.eli.testai

import com.eli.testai.core.ui.AppSnackbarManager
import com.eli.testai.data.di.dataModule
import com.eli.testai.di.domainModule
import com.eli.testai.feature.hitfactor.di.hitFactorFeatureModule
import com.eli.testai.feature.sniper.di.sniperFeatureModule
import com.eli.testai.shottimer.di.shotTimerFeatureModule
import com.eli.testai.ui.ballistics.di.ballisticsFeatureModule
import com.eli.testai.ui.favorites.di.favoritesFeatureModule
import com.eli.testai.ui.settings.di.settingsFeatureModule
import com.eli.testai.ui.target.di.targetFeatureModule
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