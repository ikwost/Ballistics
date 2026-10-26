package com.eli.ballisticspec.feature.sniper.di

import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel
import com.eli.ballisticspec.feature.sniper.ui.StageCountdownClock
import com.eli.ballisticspec.feature.sniper.ui.AndroidStageCountdownClock
import com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

val sniperFeatureModule = module {
    single<StageCountdownClock> { AndroidStageCountdownClock }
    // Use cases
    factory { CalculateSniperSolutionUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    factoryOf(::GetReticleDefinitionsUseCase)
    factoryOf(::FetchOnlineAtmosphericDataUseCase)
    factory { SimulateWezHitProbabilityUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    factory { ValidateTrajectoryTruingUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }

    // ViewModels
    viewModel {
        SniperViewModel(
            observeActiveProfileUseCase = get(),
            calculateSniperSolutionUseCase = get(),
            getReticleDefinitionsUseCase = get(),
            deviceSensorRepository = get(),
            fetchOnlineAtmosphericDataUseCase = get(),
            defaultDispatcher = get(named("DefaultDispatcher")),
            simulateWezHitProbabilityUseCase = get(),
            validateTrajectoryTruingUseCase = get(),
            userSettingsRepository = get(),
            targetRepository = get(),
            blePeripheralRepository = get(),
            stageCountdownClock = get(),
            appSnackbarManager = get()
        )
    }
    viewModel {
        MatchManagementViewModel(
            sectorRepository = get(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }
}
