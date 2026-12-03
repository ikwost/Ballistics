package com.eli.ballisticspec.feature.sniper.di

import androidx.lifecycle.ViewModel
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.di.DefaultDispatcher
import com.eli.ballisticspec.domain.di.IoDispatcher
import com.eli.ballisticspec.domain.repository.SectorRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.feature.sniper.ui.AndroidStageCountdownClock
import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel
import com.eli.ballisticspec.feature.sniper.ui.StageCountdownClock
import com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoMap
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineDispatcher

@ContributesTo(AppScope::class)
interface SniperFeatureBindings {
    @SingleIn(AppScope::class)
    @Provides
    fun provideStageCountdownClock(): StageCountdownClock = AndroidStageCountdownClock

    @Provides
    @IntoMap
    @ViewModelKey(SniperViewModel::class)
    fun provideSniperViewModel(
        observeActiveProfileUseCase: ObserveActiveProfileUseCase,
        calculateSniperSolutionUseCase: CalculateSniperSolutionUseCase,
        getReticleDefinitionsUseCase: GetReticleDefinitionsUseCase,
        deviceSensorRepository: DeviceSensorRepository,
        fetchOnlineAtmosphericDataUseCase: FetchOnlineAtmosphericDataUseCase,
        @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
        simulateWezHitProbabilityUseCase: SimulateWezHitProbabilityUseCase,
        validateTrajectoryTruingUseCase: ValidateTrajectoryTruingUseCase,
        userSettingsRepository: UserSettingsRepository,
        targetRepository: TargetRepository,
        blePeripheralRepository: BlePeripheralRepository,
        stageCountdownClock: StageCountdownClock,
        appSnackbarManager: AppSnackbarManager,
    ): ViewModel = SniperViewModel(
        observeActiveProfileUseCase = observeActiveProfileUseCase,
        calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
        getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
        deviceSensorRepository = deviceSensorRepository,
        fetchOnlineAtmosphericDataUseCase = fetchOnlineAtmosphericDataUseCase,
        defaultDispatcher = defaultDispatcher,
        simulateWezHitProbabilityUseCase = simulateWezHitProbabilityUseCase,
        validateTrajectoryTruingUseCase = validateTrajectoryTruingUseCase,
        userSettingsRepository = userSettingsRepository,
        targetRepository = targetRepository,
        blePeripheralRepository = blePeripheralRepository,
        stageCountdownClock = stageCountdownClock,
        appSnackbarManager = appSnackbarManager,
    )

    @Provides
    @IntoMap
    @ViewModelKey(MatchManagementViewModel::class)
    fun provideMatchManagementViewModel(
        sectorRepository: SectorRepository,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ViewModel = MatchManagementViewModel(
        sectorRepository = sectorRepository,
        ioDispatcher = ioDispatcher,
    )
}
