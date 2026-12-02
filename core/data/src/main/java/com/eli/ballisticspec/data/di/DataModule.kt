package com.eli.ballisticspec.data.di

import com.eli.ballisticspec.data.ble.AndroidBlePeripheralDataSource
import com.eli.ballisticspec.data.sensor.AndroidDeviceSensorDataSource
import com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSource
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.data.dao.SectorDao
import com.eli.ballisticspec.data.dao.ShotTimerDao
import com.eli.ballisticspec.data.dao.TargetDao
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.database.getDatabase
import com.eli.ballisticspec.data.repository.AndroidImageAcquisitionRepository
import com.eli.ballisticspec.data.repository.AndroidAppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.data.repository.AndroidImageFileRepository
import com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository
import com.eli.ballisticspec.data.repository.OfflineFirstSectorRepository
import com.eli.ballisticspec.data.repository.OfflineFirstShotTimerRepository
import com.eli.ballisticspec.data.repository.OfflineFirstTargetRepository
import com.eli.ballisticspec.data.repository.OfflineFirstUserSettingsRepository
import com.eli.ballisticspec.data.scanner.AndroidDocumentScannerEngine
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.repository.SectorRepository
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.module

val dataModule = module {
    // Dispatchers
    single<CoroutineDispatcher> { Dispatchers.IO }
    single<CoroutineDispatcher>(named("IoDispatcher")) { Dispatchers.IO }
    single<CoroutineDispatcher>(named("DefaultDispatcher")) { Dispatchers.Default }
    single<CoroutineScope>(named("ApplicationScope")) {
        CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>(named("IoDispatcher")))
    }

    // Database & DAOs
    single<TargetDatabase> { TargetDatabase.getDatabase(androidContext()) }
    single<TargetDao> { get<TargetDatabase>().targetDao() }
    single<ShotTimerDao> { get<TargetDatabase>().shotTimerDao() }
    single<SectorDao> { get<TargetDatabase>().sectorDao() }

    // Sensor, Weather, & BLE Repositories
    single<DeviceSensorRepository> {
        AndroidDeviceSensorDataSource(context = androidContext())
    }
    single<WeatherRepository> {
        OpenMeteoWeatherDataSource(
            ioDispatcher = get(named("IoDispatcher"))
        )
    }
    single<BlePeripheralRepository> {
        AndroidBlePeripheralDataSource(
            context = androidContext(),
            externalScope = get(named("ApplicationScope"))
        )
    }

    // Repositories
    single<UserSettingsRepository> {
        OfflineFirstUserSettingsRepository(
            context = androidContext(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }
    single<AppearancePreferencesRepository> { AndroidAppearancePreferencesRepository(get()) }

    single<ImageFileRepository> {
        AndroidImageFileRepository(
            context = androidContext(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }

    single<DocumentScannerEngine> {
        AndroidDocumentScannerEngine(
            context = androidContext(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }

    single<TargetRepository> {
        OfflineFirstTargetRepository(
            targetDao = get(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }

    single<ShotTimerRepository> {
        OfflineFirstShotTimerRepository(
            shotTimerDao = get(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }

    single<SectorRepository> {
        OfflineFirstSectorRepository(
            sectorDao = get(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }

    single<ActiveSessionRepository> { DefaultActiveSessionRepository() }

    factory<ImageAcquisitionRepository> { AndroidImageAcquisitionRepository(imageFileHelper = get()) }

    // Helpers
    factory { TargetImageFileHelper(context = androidContext(), ioDispatcher = get(named("IoDispatcher"))) }
}
