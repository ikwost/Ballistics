package com.eli.ballisticspec.domain.di

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import com.eli.ballisticspec.domain.usecase.AddTargetGroupUseCase
import com.eli.ballisticspec.domain.usecase.AddTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.ApplyUnitSystemPresetUseCase
import com.eli.ballisticspec.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.ballisticspec.domain.usecase.CalculateHitFactorUseCase
import com.eli.ballisticspec.domain.usecase.CalculateRiserSightHeightUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotGroupUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.CalculateTacticalBreakEvenUseCase
import com.eli.ballisticspec.domain.usecase.CalculateWezDistanceCurveUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetGunTypeUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetVelocityUnitUseCase
import com.eli.ballisticspec.domain.usecase.CleanUpTempImageUseCase
import com.eli.ballisticspec.domain.usecase.ClearShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.ClearTargetImpactsUseCase
import com.eli.ballisticspec.domain.usecase.CropTargetDocumentUseCase
import com.eli.ballisticspec.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.ballisticspec.domain.usecase.DeleteShotTimerSessionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.FormatShotTimerReportUseCase
import com.eli.ballisticspec.domain.usecase.GetFavoritesUseCase
import com.eli.ballisticspec.domain.usecase.GetProfileByIdUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.GetShootingProfilesUseCase
import com.eli.ballisticspec.domain.usecase.GetShotTimerSessionByIdUseCase
import com.eli.ballisticspec.domain.usecase.ImportTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveLatestShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.ObserveShotTimerSessionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.PlaceCalibrationPointUseCase
import com.eli.ballisticspec.domain.usecase.PrepareProfileDraftUseCase
import com.eli.ballisticspec.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ResetUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ResolveBallisticTrajectoryParamsUseCase
import com.eli.ballisticspec.domain.usecase.RotateTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.ballisticspec.domain.usecase.SaveTargetSessionUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.SetTargetAimPointUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.ballisticspec.domain.usecase.UndoTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.UpdateTargetImpactUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUnitPreferencesUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ValidateAnalysisModeTransitionUseCase
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.domain.usecase.calibration.CalculateSightScaleFactorUseCase
import com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

@DependencyGraph(AppScope::class)
internal interface TestDomainGraph {
    val activeSessionRepository: ActiveSessionRepository
    @ApplicationScope val applicationScope: CoroutineScope

    val addTargetGroupUseCase: AddTargetGroupUseCase
    val addTargetImpactUseCase: AddTargetImpactUseCase
    val applyUnitSystemPresetUseCase: ApplyUnitSystemPresetUseCase
    val calculateBallisticTrajectoryUseCase: CalculateBallisticTrajectoryUseCase
    val calculateHitFactorUseCase: CalculateHitFactorUseCase
    val calculateRiserSightHeightUseCase: CalculateRiserSightHeightUseCase
    val calculateShotGroupUseCase: CalculateShotGroupUseCase
    val calculateShotSplitsUseCase: CalculateShotSplitsUseCase
    val calculateSightScaleFactorUseCase: CalculateSightScaleFactorUseCase
    val calculateSniperSolutionUseCase: CalculateSniperSolutionUseCase
    val calculateTacticalBreakEvenUseCase: CalculateTacticalBreakEvenUseCase
    val calculateWezDistanceCurveUseCase: CalculateWezDistanceCurveUseCase
    val changeTargetDistanceUnitUseCase: ChangeTargetDistanceUnitUseCase
    val changeTargetGunTypeUseCase: ChangeTargetGunTypeUseCase
    val changeTargetMeasurementUnitUseCase: ChangeTargetMeasurementUnitUseCase
    val changeTargetTurretIncrementUseCase: ChangeTargetTurretIncrementUseCase
    val changeTargetVelocityUnitUseCase: ChangeTargetVelocityUnitUseCase
    val cleanUpTempImageUseCase: CleanUpTempImageUseCase
    val clearShotTimerDraftUseCase: ClearShotTimerDraftUseCase
    val clearTargetImpactsUseCase: ClearTargetImpactsUseCase
    val cropTargetDocumentUseCase: CropTargetDocumentUseCase
    val deleteFavoriteProfileUseCase: DeleteFavoriteProfileUseCase
    val deleteShotTimerSessionUseCase: DeleteShotTimerSessionUseCase
    val fetchOnlineAtmosphericDataUseCase: FetchOnlineAtmosphericDataUseCase
    val formatShotTimerReportUseCase: FormatShotTimerReportUseCase
    val getFavoritesUseCase: GetFavoritesUseCase
    val getProfileByIdUseCase: GetProfileByIdUseCase
    val getReticleDefinitionsUseCase: GetReticleDefinitionsUseCase
    val getShootingProfilesUseCase: GetShootingProfilesUseCase
    val getShotTimerSessionByIdUseCase: GetShotTimerSessionByIdUseCase
    val importTargetImageUseCase: ImportTargetImageUseCase
    val observeActiveCalibrationUseCase: ObserveActiveCalibrationUseCase
    val observeActiveProfileUseCase: ObserveActiveProfileUseCase
    val observeLatestShotTimerDraftUseCase: ObserveLatestShotTimerDraftUseCase
    val observeShotTimerSessionsUseCase: ObserveShotTimerSessionsUseCase
    val observeUserSettingsUseCase: ObserveUserSettingsUseCase
    val placeCalibrationPointUseCase: PlaceCalibrationPointUseCase
    val prepareProfileDraftUseCase: PrepareProfileDraftUseCase
    val resetActiveCalibrationUseCase: ResetActiveCalibrationUseCase
    val resetUserSettingsUseCase: ResetUserSettingsUseCase
    val resolveBallisticTrajectoryParamsUseCase: ResolveBallisticTrajectoryParamsUseCase
    val rotateTargetImageUseCase: RotateTargetImageUseCase
    val saveFavoriteProfileUseCase: SaveFavoriteProfileUseCase
    val saveShotTimerDraftUseCase: SaveShotTimerDraftUseCase
    val saveShotTimerSessionUseCase: SaveShotTimerSessionUseCase
    val saveTargetSessionUseCase: SaveTargetSessionUseCase
    val selectActiveProfileUseCase: SelectActiveProfileUseCase
    val setTargetAimPointUseCase: SetTargetAimPointUseCase
    val simulateWezHitProbabilityUseCase: SimulateWezHitProbabilityUseCase
    val undoTargetImpactUseCase: UndoTargetImpactUseCase
    val updateActiveCalibrationUseCase: UpdateActiveCalibrationUseCase
    val updateTargetImpactUseCase: UpdateTargetImpactUseCase
    val updateUnitPreferencesUseCase: UpdateUnitPreferencesUseCase
    val updateUserSettingsUseCase: UpdateUserSettingsUseCase
    val validateAnalysisModeTransitionUseCase: ValidateAnalysisModeTransitionUseCase
    val validateProfileInputUseCase: ValidateProfileInputUseCase
    val validateTrajectoryTruingUseCase: ValidateTrajectoryTruingUseCase

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides @IoDispatcher ioDispatcher: CoroutineDispatcher,
            @Provides @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
            @Provides @ApplicationScope applicationScope: CoroutineScope,
            @Provides targetRepository: TargetRepository,
            @Provides userSettingsRepository: UserSettingsRepository,
            @Provides shotTimerRepository: ShotTimerRepository,
            @Provides weatherRepository: WeatherRepository,
            @Provides imageFileRepository: ImageFileRepository,
            @Provides documentScannerEngine: DocumentScannerEngine,
        ): TestDomainGraph
    }
}

class DomainMetroGraphTest {
    @Test
    fun graphResolvesAllDomainUseCasesAndContributedActiveSessionSingleton() = runTest {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val graph = createGraph(
                ioDispatcher = Dispatchers.Unconfined,
                defaultDispatcher = Dispatchers.Unconfined,
                applicationScope = scope,
            )

            assertIs<DefaultActiveSessionRepository>(graph.activeSessionRepository)
            assertSame(graph.activeSessionRepository, graph.activeSessionRepository)
            assertSame(scope, graph.applicationScope)

            val updatedCalibration = TargetCalibration(referenceLength = 4.5f)
            graph.updateActiveCalibrationUseCase(updatedCalibration)
            assertEquals(updatedCalibration, graph.observeActiveCalibrationUseCase().first())
            graph.resetActiveCalibrationUseCase()
            assertEquals(TargetCalibration(), graph.observeActiveCalibrationUseCase().first())

            val resolvedUseCases: List<Any> = listOf(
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
            assertEquals(57, resolvedUseCases.size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun qualifiedDispatchersRouteCpuAndIoUseCasesSeparately() = runTest {
        val ioRecorder = RecordingDispatcher(StandardTestDispatcher(testScheduler))
        val defaultRecorder = RecordingDispatcher(StandardTestDispatcher(testScheduler))
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val graph = createGraph(
                ioDispatcher = ioRecorder,
                defaultDispatcher = defaultRecorder,
                applicationScope = scope,
            )

            val trajectoryResult = graph.calculateBallisticTrajectoryUseCase(BallisticTrajectoryParams())
            assertTrue(trajectoryResult is Result.Success)
            assertTrue(defaultRecorder.dispatchCount > 0)
            assertEquals(0, ioRecorder.dispatchCount)

            val weatherResult = graph.fetchOnlineAtmosphericDataUseCase(latitude = 0.0, longitude = 0.0)
            assertTrue(weatherResult is Result.Success)
            val importResult = graph.importTargetImageUseCase(sourceUriString = "content://test/target.jpg")
            assertTrue(importResult is Result.Success)
            assertEquals(2, ioRecorder.dispatchCount)
        } finally {
            scope.cancel()
        }
    }

    private fun createGraph(
        ioDispatcher: CoroutineDispatcher,
        defaultDispatcher: CoroutineDispatcher,
        applicationScope: CoroutineScope,
    ): TestDomainGraph = createGraphFactory<TestDomainGraph.Factory>().create(
        ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher,
        applicationScope = applicationScope,
        targetRepository = FakeTargetRepository(),
        userSettingsRepository = FakeUserSettingsRepository(),
        shotTimerRepository = FakeShotTimerRepository(),
        weatherRepository = FakeWeatherRepository(),
        imageFileRepository = FakeImageFileRepository(),
        documentScannerEngine = FakeDocumentScannerEngine(),
    )

    private class RecordingDispatcher(
        private val delegate: CoroutineDispatcher,
    ) : CoroutineDispatcher() {
        var dispatchCount: Int = 0
            private set

        override fun isDispatchNeeded(context: CoroutineContext): Boolean = true

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            dispatchCount++
            delegate.dispatch(context, block)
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

    private class FakeWeatherRepository : WeatherRepository {
        override suspend fun fetchCurrentAtmosphericData(
            latitude: Double,
            longitude: Double,
        ): Result<AtmosphericConditions, DataError.Network> =
            Result.Success(AtmosphericConditions.standardSeaLevel())
    }

    private class FakeImageFileRepository : ImageFileRepository {
        override suspend fun deleteTempImage(uriString: String?) {}
        override suspend fun copyUriToCache(
            sourceUriString: String,
            prefix: String,
        ): Result<String, DataError.LocalDatabase> = Result.Success("cache://target.jpg")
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
}
