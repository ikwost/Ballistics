package com.eli.ballisticspec.feature.sniper.di

import com.eli.ballisticspec.data.ble.AndroidBlePeripheralDataSource
import com.eli.ballisticspec.data.sensor.AndroidDeviceSensorDataSource
import com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSource
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel
import com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val sniperFeatureModule = module {
    // Sensor, Weather, & BLE Repositories
    single<DeviceSensorRepository> {
        AndroidDeviceSensorDataSource(context = androidContext())
    }
    single<WeatherRepository> {
        OpenMeteoWeatherDataSource()
    }
    single<BlePeripheralRepository> {
        AndroidBlePeripheralDataSource(
            context = androidContext(),
            externalScope = get(named("ApplicationScope"))
        )
    }

    // Use cases
    factory { CalculateSniperSolutionUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    factoryOf(::GetReticleDefinitionsUseCase)
    factoryOf(::FetchOnlineAtmosphericDataUseCase)
    factory { SimulateWezHitProbabilityUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    factory { ValidateTrajectoryTruingUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }

    // ViewModels
    viewModelOf(::SniperViewModel)
    viewModelOf(::MatchManagementViewModel)
}
