package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.domain.ble.BleConnectionState
import com.eli.ballisticspec.domain.ble.BleDeviceScanResult
import com.eli.ballisticspec.domain.ble.BlePeripheralData
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.repository.CameraTempImage
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSTemporaryDirectory
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertSame

class IosAppGraphContractTest {
    @Test
    fun iosAppGraphFactoryCreatesIsolatedGraphAndResolvesAllContracts() = runTest {
        val tempRoot = NSTemporaryDirectory().trimEnd('/')
        val suffix = Random.nextInt(100_000, 999_999)
        val ble = FakeBlePeripheralRepository()
        val sensor = FakeDeviceSensorRepository()
        val scanner = FakeDocumentScannerEngine()
        val acquisition = FakeImageAcquisitionRepository()
        val fileRepo = FakeImageFileRepository()
        val timer = FakeShotTimerController()

        val graph = IosAppGraphFactory.createForPaths(
            databasePath = "$tempRoot/ios-metro-test-$suffix.db",
            userSettingsPath = "$tempRoot/ios-metro-settings-$suffix.json",
            blePeripheralRepository = ble,
            deviceSensorRepository = sensor,
            documentScannerEngine = scanner,
            imageAcquisitionRepository = acquisition,
            imageFileRepository = fileRepo,
            shotTimerController = timer,
        )

        try {
            assertIs<SharedAppGraph>(graph)
            assertSame(ble, graph.blePeripheralRepository)
            assertSame(sensor, graph.deviceSensorRepository)
            assertSame(scanner, graph.documentScannerEngine)
            assertSame(acquisition, graph.imageAcquisitionRepository)
            assertSame(fileRepo, graph.imageFileRepository)
            assertSame(timer, graph.shotTimerController)

            val calibration = TargetCalibration(referenceLength = 8.0f)
            graph.updateActiveCalibrationUseCase(calibration)
            assertEquals(calibration, graph.observeActiveCalibrationUseCase().first())
            graph.resetActiveCalibrationUseCase()

            val hitFactorScore = graph.calculateHitFactorUseCase(
                powerFactor = ScoringPowerFactor.MAJOR,
                aHits = 8,
                cHits = 2,
                stageTimeSeconds = 4.0,
            )
            assertEquals(12.0, hitFactorScore.hitFactor, 0.0001)

            val repositories: List<Any> = listOf(
                graph.targetRepository,
                graph.shotTimerRepository,
                graph.sectorRepository,
                graph.userSettingsRepository,
                graph.appearancePreferencesRepository,
                graph.weatherRepository,
                graph.activeSessionRepository,
            )
            assertEquals(7, repositories.distinct().size)

            val useCases: List<Any> = listOf(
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
            assertEquals(58, useCases.distinct().size)
        } finally {
            graph.close()
        }
    }

    @Test
    fun iosAppGraphFactoryExposesPublicCreateEntryPoint() {
        val factoryRef = IosAppGraphFactory::create
        assertNotNull(factoryRef)
    }

    @Test
    fun iosHostBootstrapAndSettingsBridgeRoundTripThemeAndReset() = runTest {
        val tempRoot = NSTemporaryDirectory().trimEnd('/')
        val suffix = Random.nextInt(100_000, 999_999)
        val graph = IosHostBootstrap.createGraphForPaths(
            databasePath = "$tempRoot/ios-bridge-test-$suffix.db",
            userSettingsPath = "$tempRoot/ios-bridge-settings-$suffix.json",
        )
        val bridge = IosSettingsBridge(graph)
        val trajectoryBridge = IosTrajectoryBridge(graph)

        try {
            bridge.updateTheme(ThemeMode.NIGHT_VISION, NightVisionColor.AMBER)
            bridge.updateStartScreen(AppStartScreen.SNIPER_MODE)
            val updated = bridge.observeUserSettings().first()
            assertEquals(ThemeMode.NIGHT_VISION, updated.themeMode)
            assertEquals(NightVisionColor.AMBER, updated.nightVisionColor)
            assertEquals(AppStartScreen.SNIPER_MODE, updated.startScreen)

            bridge.resetUserSettings()
            val reset = bridge.observeUserSettings().first()
            assertEquals(ThemeMode.SYSTEM, reset.themeMode)
            assertEquals(AppStartScreen.TARGET_ANALYSIS, reset.startScreen)

            assertEquals(
                listOf(
                    StringKey.SettingsTitle,
                    StringKey.SettingsLoadFailed,
                    StringKey.SettingsSaveFailed,
                ),
                bridge.sampleStringKeys(),
            )

            val defaultTrajectory = trajectoryBridge.summarizeDefault()
            assertNotNull(defaultTrajectory)
        } finally {
            graph.close()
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
