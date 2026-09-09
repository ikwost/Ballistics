package com.eli.ballisticspec.feature.hitfactor.di

import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorUseCases
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorViewModel
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val hitFactorFeatureModule = module {
    singleOf(::HitFactorUseCases)
    viewModelOf(::HitFactorViewModel)
}
