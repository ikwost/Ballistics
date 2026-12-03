package com.eli.ballisticspec.data.di

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.data.ble.AndroidBlePeripheralDataSource
import com.eli.ballisticspec.data.dao.SectorDao
import com.eli.ballisticspec.data.dao.ShotTimerDao
import com.eli.ballisticspec.data.dao.TargetDao
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.repository.AndroidAppearancePreferencesRepository
import com.eli.ballisticspec.data.repository.AndroidImageAcquisitionRepository
import com.eli.ballisticspec.data.repository.AndroidImageFileRepository
import com.eli.ballisticspec.data.repository.OfflineFirstSectorRepository
import com.eli.ballisticspec.data.repository.OfflineFirstShotTimerRepository
import com.eli.ballisticspec.data.repository.OfflineFirstTargetRepository
import com.eli.ballisticspec.data.repository.OfflineFirstUserSettingsRepository
import com.eli.ballisticspec.data.scanner.AndroidDocumentScannerEngine
import com.eli.ballisticspec.data.sensor.AndroidDeviceSensorDataSource
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSource
import com.eli.ballisticspec.domain.ble.BleConnectionState
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.di.ApplicationScope
import com.eli.ballisticspec.domain.di.CoroutinesBindings
import com.eli.ballisticspec.domain.di.DefaultDispatcher
import com.eli.ballisticspec.domain.di.IoDispatcher
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.repository.SectorRepository
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.CropTargetDocumentUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetFavoritesUseCase
import com.eli.ballisticspec.domain.usecase.ImportTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import kotlin.coroutines.ContinuationInterceptor

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [
        CoroutinesBindings::class,
        DatabaseBindings::class,
        NetworkBindings::class,
        AndroidDataBindings::class,
    ],
)
internal interface TestAndroidDataGraph {
    @IoDispatcher
    val ioDispatcher: CoroutineDispatcher

    @DefaultDispatcher
    val defaultDispatcher: CoroutineDispatcher

    @ApplicationScope
    val applicationScope: CoroutineScope

    val targetDatabase: TargetDatabase
    val targetDao: TargetDao
    val shotTimerDao: ShotTimerDao
    val sectorDao: SectorDao
    val targetRepository: TargetRepository
    val shotTimerRepository: ShotTimerRepository
    val sectorRepository: SectorRepository
    val json: Json
    val weatherRepository: WeatherRepository
    val deviceSensorRepository: DeviceSensorRepository
    val blePeripheralRepository: BlePeripheralRepository
    val userSettingsRepository: UserSettingsRepository
    val appearancePreferencesRepository: AppearancePreferencesRepository
    val imageFileRepository: ImageFileRepository
    val documentScannerEngine: DocumentScannerEngine
    val activeSessionRepository: ActiveSessionRepository

    val imageAcquisitionRepository: ImageAcquisitionRepository
    val targetImageFileHelper: TargetImageFileHelper

    val observeUserSettingsUseCase: ObserveUserSettingsUseCase
    val getFavoritesUseCase: GetFavoritesUseCase
    val fetchOnlineAtmosphericDataUseCase: FetchOnlineAtmosphericDataUseCase
    val cropTargetDocumentUseCase: CropTargetDocumentUseCase
    val importTargetImageUseCase: ImportTargetImageUseCase
    val calculateSniperSolutionUseCase: CalculateSniperSolutionUseCase

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides applicationContext: Context): TestAndroidDataGraph
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class AndroidDataMetroGraphTest {
    @Test
    fun androidDataMetroGraphResolvesLifetimesQualifiersAndUseCases() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val graph = createGraphFactory<TestAndroidDataGraph.Factory>().create(context)
        try {
            assertSame(Dispatchers.IO, graph.ioDispatcher)
            assertSame(Dispatchers.Default, graph.defaultDispatcher)

            val scope = graph.applicationScope
            assertSame(scope, graph.applicationScope)
            val job = scope.coroutineContext[Job]
            assertNotNull(job)
            assertTrue("ApplicationScope Job must be active", job!!.isActive)
            assertSame(Dispatchers.IO, scope.coroutineContext[ContinuationInterceptor])

            assertSame(graph.targetDatabase, graph.targetDatabase)
            assertSame(graph.targetDao, graph.targetDao)
            assertSame(graph.shotTimerDao, graph.shotTimerDao)
            assertSame(graph.sectorDao, graph.sectorDao)

            assertSame(graph.targetRepository, graph.targetRepository)
            assertTrue(graph.targetRepository is OfflineFirstTargetRepository)
            assertSame(graph.shotTimerRepository, graph.shotTimerRepository)
            assertTrue(graph.shotTimerRepository is OfflineFirstShotTimerRepository)
            assertSame(graph.sectorRepository, graph.sectorRepository)
            assertTrue(graph.sectorRepository is OfflineFirstSectorRepository)

            assertSame(graph.json, graph.json)
            assertSame(graph.weatherRepository, graph.weatherRepository)
            assertTrue(graph.weatherRepository is OpenMeteoWeatherDataSource)

            assertSame(graph.deviceSensorRepository, graph.deviceSensorRepository)
            assertTrue(graph.deviceSensorRepository is AndroidDeviceSensorDataSource)

            assertSame(graph.blePeripheralRepository, graph.blePeripheralRepository)
            assertTrue(graph.blePeripheralRepository is AndroidBlePeripheralDataSource)
            assertEquals(BleConnectionState.DISCONNECTED, graph.blePeripheralRepository.connectionState.value)
            assertNull(graph.blePeripheralRepository.liveData.value)
            val externalScopeField = graph.blePeripheralRepository.javaClass
                .getDeclaredField("externalScope")
                .apply { isAccessible = true }
            assertSame(scope, externalScopeField.get(graph.blePeripheralRepository))

            assertSame(graph.userSettingsRepository, graph.userSettingsRepository)
            assertTrue(graph.userSettingsRepository is OfflineFirstUserSettingsRepository)

            assertSame(graph.appearancePreferencesRepository, graph.appearancePreferencesRepository)
            assertTrue(graph.appearancePreferencesRepository is AndroidAppearancePreferencesRepository)

            assertSame(graph.imageFileRepository, graph.imageFileRepository)
            assertTrue(graph.imageFileRepository is AndroidImageFileRepository)

            assertSame(graph.documentScannerEngine, graph.documentScannerEngine)
            assertTrue(graph.documentScannerEngine is AndroidDocumentScannerEngine)

            assertSame(graph.activeSessionRepository, graph.activeSessionRepository)
            assertTrue(graph.activeSessionRepository is DefaultActiveSessionRepository)

            val firstHelper = graph.targetImageFileHelper
            val secondHelper = graph.targetImageFileHelper
            assertNotSame(firstHelper, secondHelper)
            val helperDispatcherField = firstHelper.javaClass
                .getDeclaredField("ioDispatcher")
                .apply { isAccessible = true }
            assertSame(Dispatchers.IO, helperDispatcherField.get(firstHelper))
            assertSame(Dispatchers.IO, helperDispatcherField.get(secondHelper))

            val firstAcquisition = graph.imageAcquisitionRepository
            val secondAcquisition = graph.imageAcquisitionRepository
            assertTrue(firstAcquisition is AndroidImageAcquisitionRepository)
            assertNotSame(firstAcquisition, secondAcquisition)
            val imageFileHelperField = firstAcquisition.javaClass
                .getDeclaredField("imageFileHelper")
                .apply { isAccessible = true }
            assertNotSame(
                imageFileHelperField.get(firstAcquisition),
                imageFileHelperField.get(secondAcquisition),
            )

            assertNotNull(graph.observeUserSettingsUseCase)
            assertNotNull(graph.getFavoritesUseCase)
            assertNotNull(graph.fetchOnlineAtmosphericDataUseCase)
            assertNotNull(graph.cropTargetDocumentUseCase)
            assertNotNull(graph.importTargetImageUseCase)
            assertNotNull(graph.calculateSniperSolutionUseCase)
        } finally {
            graph.applicationScope.cancel()
        }
    }
}
