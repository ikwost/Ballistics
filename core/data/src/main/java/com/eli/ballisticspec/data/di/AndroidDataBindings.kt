package com.eli.ballisticspec.data.di

import android.content.Context
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.data.ble.AndroidBlePeripheralDataSource
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.database.getDatabase
import com.eli.ballisticspec.data.repository.AndroidAppearancePreferencesRepository
import com.eli.ballisticspec.data.repository.AndroidImageAcquisitionRepository
import com.eli.ballisticspec.data.repository.AndroidImageFileRepository
import com.eli.ballisticspec.data.repository.OfflineFirstUserSettingsRepository
import com.eli.ballisticspec.data.scanner.AndroidDocumentScannerEngine
import com.eli.ballisticspec.data.sensor.AndroidDeviceSensorDataSource
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.di.ApplicationScope
import com.eli.ballisticspec.domain.di.IoDispatcher
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope

@BindingContainer
object AndroidDataBindings {
    @SingleIn(AppScope::class)
    @Provides
    fun provideTargetDatabase(applicationContext: Context): TargetDatabase =
        TargetDatabase.getDatabase(applicationContext)

    @SingleIn(AppScope::class)
    @Provides
    fun provideDeviceSensorRepository(applicationContext: Context): DeviceSensorRepository =
        AndroidDeviceSensorDataSource(context = applicationContext)

    @SingleIn(AppScope::class)
    @Provides
    fun provideBlePeripheralRepository(
        applicationContext: Context,
        @ApplicationScope applicationScope: CoroutineScope,
    ): BlePeripheralRepository = AndroidBlePeripheralDataSource(
        context = applicationContext,
        externalScope = applicationScope,
    )

    @SingleIn(AppScope::class)
    @Provides
    fun provideUserSettingsRepository(
        applicationContext: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): UserSettingsRepository = OfflineFirstUserSettingsRepository(
        context = applicationContext,
        ioDispatcher = ioDispatcher,
    )

    @SingleIn(AppScope::class)
    @Provides
    fun provideAppearancePreferencesRepository(
        userSettingsRepository: UserSettingsRepository,
    ): AppearancePreferencesRepository = AndroidAppearancePreferencesRepository(userSettingsRepository)

    @SingleIn(AppScope::class)
    @Provides
    fun provideImageFileRepository(
        applicationContext: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ImageFileRepository = AndroidImageFileRepository(
        context = applicationContext,
        ioDispatcher = ioDispatcher,
    )

    @SingleIn(AppScope::class)
    @Provides
    fun provideDocumentScannerEngine(
        applicationContext: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DocumentScannerEngine = AndroidDocumentScannerEngine(
        context = applicationContext,
        ioDispatcher = ioDispatcher,
    )

    @Provides
    fun provideTargetImageFileHelper(
        applicationContext: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): TargetImageFileHelper = TargetImageFileHelper(
        context = applicationContext,
        ioDispatcher = ioDispatcher,
    )

    @Provides
    fun provideImageAcquisitionRepository(
        imageFileHelper: TargetImageFileHelper,
    ): ImageAcquisitionRepository = AndroidImageAcquisitionRepository(
        imageFileHelper = imageFileHelper,
    )
}
