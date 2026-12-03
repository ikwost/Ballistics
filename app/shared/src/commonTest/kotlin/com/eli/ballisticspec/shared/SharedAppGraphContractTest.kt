package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.toAppearanceTheme
import com.eli.ballisticspec.core.preferences.domain.AppearanceMutationResult
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import com.eli.ballisticspec.data.di.NetworkBindings
import com.eli.ballisticspec.data.weather.OpenMeteoWeatherDataSource
import com.eli.ballisticspec.domain.ble.BleConnectionState
import com.eli.ballisticspec.domain.ble.BleDeviceScanResult
import com.eli.ballisticspec.domain.ble.BlePeripheralData
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.di.ApplicationScope
import com.eli.ballisticspec.domain.di.CoroutinesBindings
import com.eli.ballisticspec.domain.repository.CameraTempImage
import com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.repository.SectorRepository
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [
        CoroutinesBindings::class,
        NetworkBindings::class,
        SharedAppearanceBindings::class,
    ],
)
internal interface TestSharedAppGraph : SharedAppGraph {
    @ApplicationScope
    val applicationScope: CoroutineScope

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides targetRepository: TargetRepository,
            @Provides shotTimerRepository: ShotTimerRepository,
            @Provides sectorRepository: SectorRepository,
            @Provides userSettingsRepository: UserSettingsRepository,
            @Provides appearancePreferencesRepository: AppearancePreferencesRepository,
            @Provides blePeripheralRepository: BlePeripheralRepository,
            @Provides deviceSensorRepository: DeviceSensorRepository,
            @Provides documentScannerEngine: DocumentScannerEngine,
            @Provides imageAcquisitionRepository: ImageAcquisitionRepository,
            @Provides imageFileRepository: ImageFileRepository,
            @Provides shotTimerController: ShotTimerController,
        ): TestSharedAppGraph
    }
}

class SharedAppGraphContractTest {
    @Test
    fun sharedAppGraphResolvesAllRepositoriesPortsAndUseCases() = runTest {
        val targetRepository = FakeTargetRepository()
        val shotTimerRepository = FakeShotTimerRepository()
        val sectorRepository = FakeSectorRepository()
        val userSettingsRepository = FakeUserSettingsRepository()
        val appearancePreferencesRepository = FakeAppearancePreferencesRepository(userSettingsRepository)
        val blePeripheralRepository = FakeBlePeripheralRepository()
        val deviceSensorRepository = FakeDeviceSensorRepository()
        val documentScannerEngine = FakeDocumentScannerEngine()
        val imageAcquisitionRepository = FakeImageAcquisitionRepository()
        val imageFileRepository = FakeImageFileRepository()
        val shotTimerController = FakeShotTimerController()

        val graph = createGraphFactory<TestSharedAppGraph.Factory>().create(
            targetRepository = targetRepository,
            shotTimerRepository = shotTimerRepository,
            sectorRepository = sectorRepository,
            userSettingsRepository = userSettingsRepository,
            appearancePreferencesRepository = appearancePreferencesRepository,
            blePeripheralRepository = blePeripheralRepository,
            deviceSensorRepository = deviceSensorRepository,
            documentScannerEngine = documentScannerEngine,
            imageAcquisitionRepository = imageAcquisitionRepository,
            imageFileRepository = imageFileRepository,
            shotTimerController = shotTimerController,
        )

        try {
            assertSame(targetRepository, graph.targetRepository)
            assertSame(shotTimerRepository, graph.shotTimerRepository)
            assertSame(sectorRepository, graph.sectorRepository)
            assertSame(userSettingsRepository, graph.userSettingsRepository)
            assertSame(appearancePreferencesRepository, graph.appearancePreferencesRepository)
            assertIs<OpenMeteoWeatherDataSource>(graph.weatherRepository)
            assertIs<DefaultActiveSessionRepository>(graph.activeSessionRepository)
            assertSame(graph.activeSessionRepository, graph.activeSessionRepository)

            assertSame(blePeripheralRepository, graph.blePeripheralRepository)
            assertSame(deviceSensorRepository, graph.deviceSensorRepository)
            assertSame(documentScannerEngine, graph.documentScannerEngine)
            assertSame(imageAcquisitionRepository, graph.imageAcquisitionRepository)
            assertSame(imageFileRepository, graph.imageFileRepository)
            assertSame(shotTimerController, graph.shotTimerController)

            val calibration = TargetCalibration(referenceLength = 6.0f)
            graph.updateActiveCalibrationUseCase(calibration)
            assertEquals(calibration, graph.observeActiveCalibrationUseCase().first())
            graph.resetActiveCalibrationUseCase()
            assertEquals(TargetCalibration(), graph.observeActiveCalibrationUseCase().first())

            val mutationResult = graph.setAppearancePreferenceUseCase(
                AppearancePreferenceChange.SelectTheme(ThemeChoice.Dark),
            )
            assertEquals(AppearanceMutationResult.Applied, mutationResult)
            assertEquals(ThemeMode.DARK, graph.observeUserSettingsUseCase().first().themeMode)

            val hitFactorScore = graph.calculateHitFactorUseCase(
                powerFactor = ScoringPowerFactor.MINOR,
                aHits = 10,
                stageTimeSeconds = 5.0,
            )
            assertEquals(10.0, hitFactorScore.hitFactor, 0.0001)

            val allUseCases: List<Any> = listOf(
                graph.setAppearancePreferenceUseCase,
                graph.addTargetGroupUseCase,
                graph.addTargetImpactUseCase,
                graph.applyUnitSystemPresetUseCase,
                graph.calculateBallisticTrajectoryUseCase,
                graph.calculateHitFactorUseCase,
                graph.calculateRiserSightHeightUseCase,
                graph.calculateShotGroupUseCase,
                graph.calculateShotSplitsUseCase,
                graph.calculateSightScaleFactorUseCase,
                graph.calculateSniperSolutionUseCase,
                graph.calculateTacticalBreakEvenUseCase,
                graph.calculateWezDistanceCurveUseCase,
                graph.changeTargetDistanceUnitUseCase,
                graph.changeTargetGunTypeUseCase,
                graph.changeTargetMeasurementUnitUseCase,
                graph.changeTargetTurretIncrementUseCase,
                graph.changeTargetVelocityUnitUseCase,
                graph.cleanUpTempImageUseCase,
                graph.clearShotTimerDraftUseCase,
                graph.clearTargetImpactsUseCase,
                graph.cropTargetDocumentUseCase,
                graph.deleteFavoriteProfileUseCase,
                graph.deleteShotTimerSessionUseCase,
                graph.fetchOnlineAtmosphericDataUseCase,
                graph.formatShotTimerReportUseCase,
                graph.getFavoritesUseCase,
                graph.getProfileByIdUseCase,
                graph.getReticleDefinitionsUseCase,
                graph.getShootingProfilesUseCase,
                graph.getShotTimerSessionByIdUseCase,
                graph.importTargetImageUseCase,
                graph.observeActiveCalibrationUseCase,
                graph.observeActiveProfileUseCase,
                graph.observeLatestShotTimerDraftUseCase,
                graph.observeShotTimerSessionsUseCase,
                graph.observeUserSettingsUseCase,
                graph.placeCalibrationPointUseCase,
                graph.prepareProfileDraftUseCase,
                graph.resetActiveCalibrationUseCase,
                graph.resetUserSettingsUseCase,
                graph.resolveBallisticTrajectoryParamsUseCase,
                graph.rotateTargetImageUseCase,
                graph.saveFavoriteProfileUseCase,
                graph.saveShotTimerDraftUseCase,
                graph.saveShotTimerSessionUseCase,
                graph.saveTargetSessionUseCase,
                graph.selectActiveProfileUseCase,
                graph.setTargetAimPointUseCase,
                graph.simulateWezHitProbabilityUseCase,
                graph.undoTargetImpactUseCase,
                graph.updateActiveCalibrationUseCase,
                graph.updateTargetImpactUseCase,
                graph.updateUnitPreferencesUseCase,
                graph.updateUserSettingsUseCase,
                graph.validateAnalysisModeTransitionUseCase,
                graph.validateProfileInputUseCase,
                graph.validateTrajectoryTruingUseCase,
            )
            assertEquals(58, allUseCases.distinct().size)
        } finally {
            graph.applicationScope.cancel()
        }
    }

    private class FakeTargetRepository : TargetRepository {
        private val active = MutableStateFlow<ShootingProfile?>(null)
        override val activeProfile: Flow<ShootingProfile?> = active
        override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
            active.value = profile
        }
        override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flowOf(emptyList())
        override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> =
            Result.Success(Unit)
        override suspend fun saveTargetSession(
            calibration: TargetCalibration,
            activeResult: ShotGroupResult?,
            groups: List<ShotGroup>,
        ): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
        override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> =
            Result.Success(Unit)
    }

    private class FakeShotTimerRepository : ShotTimerRepository {
        override fun getSessionsStream(): Flow<List<ShotTimerSession>> = flowOf(emptyList())
        override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> = flowOf(null)
        override fun getLatestDraftStream(): Flow<ShotTimerSession?> = flowOf(null)
        override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> =
            Result.Success(Unit)
        override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> =
            Result.Success(Unit)
        override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> =
            Result.Success(Unit)
        override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    }

    private class FakeSectorRepository : SectorRepository {
        override fun getSectors(): Flow<List<Sector>> = flowOf(emptyList())
        override fun getSectorsWithStages(): Flow<List<SectorWithStages>> = flowOf(emptyList())
        override suspend fun getSector(id: String): Sector? = null
        override suspend fun saveSector(sector: Sector) = Unit
        override suspend fun deleteSector(id: String) = Unit
        override fun getStagesForSector(sectorId: String): Flow<List<Stage>> = flowOf(emptyList())
        override suspend fun getStage(id: String): Stage? = null
        override suspend fun saveStage(stage: Stage) = Unit
        override suspend fun deleteStage(id: String) = Unit
        override fun getTargetCardsForStage(stageId: String): Flow<List<TargetCard>> = flowOf(emptyList())
        override suspend fun getTargetCard(id: String): TargetCard? = null
        override suspend fun saveTargetCard(card: TargetCard) = Unit
        override suspend fun deleteTargetCard(id: String) = Unit
        override fun getTargetEntriesForCard(cardId: String): Flow<List<TargetEntry>> = flowOf(emptyList())
        override suspend fun getTargetEntries(cardId: String): List<TargetEntry> = emptyList()
        override suspend fun saveTargetEntry(entry: TargetEntry) = Unit
        override suspend fun saveTargetEntries(entries: List<TargetEntry>) = Unit
        override suspend fun deleteTargetEntry(id: String) = Unit
        override fun getCardWithEntries(cardId: String): Flow<TargetCardWithEntries?> = flowOf(null)
    }

    private class FakeUserSettingsRepository : UserSettingsRepository {
        private val settings = MutableStateFlow(UserSettings())
        override val userSettings: Flow<UserSettings> = settings
        override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
            settings.value = transform(settings.value)
        }
        override suspend fun resetToDefaults() {
            settings.value = UserSettings()
        }
    }

    private class FakeAppearancePreferencesRepository(
        private val userSettingsRepository: UserSettingsRepository,
    ) : AppearancePreferencesRepository {
        override val appearancePreferences: Flow<AppearancePreferences> = userSettingsRepository.userSettings
            .map { settings ->
                AppearancePreferences(
                    theme = settings.themeMode.toAppearanceTheme(),
                    language = settings.language,
                )
            }.distinctUntilChanged()

        override suspend fun apply(change: AppearancePreferenceChange) {
            userSettingsRepository.updateSettings { current ->
                when (change) {
                    is AppearancePreferenceChange.SelectLanguage -> current.copy(language = change.language)
                    is AppearancePreferenceChange.SelectTheme -> current.copy(
                        themeMode = when (change.theme) {
                            ThemeChoice.System -> ThemeMode.SYSTEM
                            ThemeChoice.Light -> ThemeMode.LIGHT
                            ThemeChoice.Dark -> ThemeMode.DARK
                        },
                    )
                }
            }
        }
    }

    private class FakeBlePeripheralRepository : BlePeripheralRepository {
        override val connectionState: StateFlow<BleConnectionState> =
            MutableStateFlow(BleConnectionState.DISCONNECTED)
        override val liveData: StateFlow<BlePeripheralData?> = MutableStateFlow(null)
        override fun startScan(): Flow<BleDeviceScanResult> = emptyFlow()
        override fun stopScan() = Unit
        override fun connect(deviceAddress: String) = Unit
        override fun disconnect() = Unit
    }

    private class FakeDeviceSensorRepository : DeviceSensorRepository {
        override fun observeSensors(): Flow<DeviceSensorSnapshot> = emptyFlow()
    }

    private class FakeDocumentScannerEngine : DocumentScannerEngine {
        override suspend fun applyDocumentScan(
            sourceImageUri: String,
            quad: PerspectiveQuad,
            canvasWidth: Float,
            canvasHeight: Float,
            imageRotationDegrees: Float,
            applyMagicColor: Boolean,
        ): String = sourceImageUri
    }

    private class FakeImageAcquisitionRepository : ImageAcquisitionRepository {
        override suspend fun copyUriToCache(sourceUriString: String, prefix: String): String = sourceUriString
        override fun createCameraTempImage(): CameraTempImage? = null
    }

    private class FakeImageFileRepository : ImageFileRepository {
        override suspend fun deleteTempImage(uriString: String?) = Unit
        override suspend fun copyUriToCache(
            sourceUriString: String,
            prefix: String,
        ): Result<String, DataError.LocalDatabase> = Result.Success(sourceUriString)
    }

    private class FakeShotTimerController : ShotTimerController {
        override val timerState: StateFlow<TimerState> = MutableStateFlow(TimerState.Idle)
        override val liveRmsFlow: Flow<Float> = emptyFlow()
        override fun startTimerStage(
            delayMs: Long,
            sensitivity: Float,
            lockoutMs: Int,
            parTimeMs: Long?,
            rangeEnvironment: RangeEnvironment,
            operatingMode: TimerOperatingMode,
            targetShots: Int?,
            drillPreset: DrillPreset,
            stageTimeLimitMs: Long?,
        ) = Unit
        override fun stopTimerStage() = Unit
        override fun resetTimerStage() = Unit
        override fun updateSensitivityThreshold(sensitivity: Float) = Unit
        override fun startSensitivityMonitoring(sensitivity: Float) = Unit
        override fun stopSensitivityMonitoring() = Unit
    }
}
