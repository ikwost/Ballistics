package com.eli.testai.feature.sniper.di

import com.eli.testai.data.ble.AndroidBlePeripheralDataSource
import com.eli.testai.data.sensor.AndroidDeviceSensorDataSource
import com.eli.testai.data.weather.OpenMeteoWeatherDataSource
import com.eli.testai.domain.ble.BlePeripheralRepository
import com.eli.testai.domain.repository.WeatherRepository
import com.eli.testai.domain.sensor.DeviceSensorRepository
import com.eli.testai.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.testai.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.testai.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.testai.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.testai.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.testai.feature.sniper.ui.SniperViewModel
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

    // ViewModel
    viewModelOf(::SniperViewModel)
}
