package com.eli.ballisticspec.ui.ballistics

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.BallisticError
import io.mockk.coEvery
import io.mockk.mockk
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import app.cash.turbine.test
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeTargetRepository : TargetRepository {
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(emptyList())

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        _activeProfile.value = profile
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> {
        return Result.Success(Unit)
    }

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        return Result.Success(Unit)
    }
}

private class FakeUserSettingsRepository : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
    private val _settings = MutableStateFlow(com.eli.ballisticspec.core.model.UserSettings())
    override val userSettings: Flow<com.eli.ballisticspec.core.model.UserSettings> = _settings
    override suspend fun updateSettings(transform: (com.eli.ballisticspec.core.model.UserSettings) -> com.eli.ballisticspec.core.model.UserSettings) {
        _settings.value = transform(_settings.value)
    }
    override suspend fun resetToDefaults() {
        _settings.value = com.eli.ballisticspec.core.model.UserSettings()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BallisticTableViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var useCase: CalculateBallisticTrajectoryUseCase
    private lateinit var repository: TargetRepository
    private lateinit var settingsRepository: com.eli.ballisticspec.domain.repository.UserSettingsRepository
    private lateinit var activeSessionRepository: com.eli.ballisticspec.domain.repository.ActiveSessionRepository
    private lateinit var viewModel: BallisticTableViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        useCase = CalculateBallisticTrajectoryUseCase(testDispatcher)
        repository = FakeTargetRepository()
        settingsRepository = FakeUserSettingsRepository()
        activeSessionRepository = com.eli.ballisticspec.data.repository.DefaultActiveSessionRepository()
        val observeActiveProfile = ObserveActiveProfileUseCase(repository)
        val observeUserSettings = ObserveUserSettingsUseCase(settingsRepository)
        val observeActiveCalibration = ObserveActiveCalibrationUseCase(activeSessionRepository)
        viewModel = BallisticTableViewModel(
            useCases = BallisticUseCases(
                calculateBallisticTrajectory = useCase,
                observeActiveProfile = observeActiveProfile,
                observeUserSettings = observeUserSettings,
                observeActiveCalibration = observeActiveCalibration
            ),
            savedStateHandle = SavedStateHandle()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Success with default params`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("Initial state should be Success", state is BallisticTableUiState.Success)

        val successState = state as BallisticTableUiState.Success
        assertEquals(100f, successState.params.zeroDistance, 0.1f)
        assertEquals(AmmoTrajectoryPreset.NATO_556_M855, successState.params.ammoPreset)
    }

    @Test
    fun `unsupported zero shows error and a later valid zero recovers`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value is BallisticTableUiState.Success)

        viewModel.onAction(BallisticTableUiAction.UpdateSightHeight(10f))
        viewModel.onAction(BallisticTableUiAction.UpdateZeroDistance(1f))
        testDispatcher.scheduler.advanceUntilIdle()
        val failure = viewModel.uiState.value
        assertTrue("An unbracketed zero must be reported", failure is BallisticTableUiState.Error)
        assertEquals(1f, (failure as BallisticTableUiState.Error).params.zeroDistance, 0.001f)
        assertEquals(10f, failure.params.sightHeightInches, 0.001f)

        viewModel.onAction(BallisticTableUiAction.UpdateZeroDistance(100f))
        testDispatcher.scheduler.advanceUntilIdle()
        val recovered = viewModel.uiState.value
        assertTrue("A later valid input must resume the stream", recovered is BallisticTableUiState.Success)
        assertEquals(100f, (recovered as BallisticTableUiState.Success).params.zeroDistance, 0.001f)
    }

    @Test
    fun `failed custom distance can be removed and the table recalculates`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.trajectoryCoordinator.addCustomDistance(100_000f)
        testDispatcher.scheduler.advanceUntilIdle()
        val failure = viewModel.uiState.value
        assertTrue(failure is BallisticTableUiState.Error)
        assertEquals(listOf(100_000f), (failure as BallisticTableUiState.Error).params.customDistances)

        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(100_000f))
        testDispatcher.scheduler.advanceUntilIdle()
        val recovered = viewModel.uiState.value
        assertTrue(recovered is BallisticTableUiState.Success)
        assertTrue((recovered as BallisticTableUiState.Success).params.customDistances.isEmpty())
    }

    @Test
    fun `SelectAmmoPreset updates ammo preset and recalculates`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.SelectAmmoPreset(AmmoTrajectoryPreset.WIN_308_M118LR))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(AmmoTrajectoryPreset.WIN_308_M118LR, state.params.ammoPreset)
        assertEquals(790f, state.params.muzzleVelocityMps, 0.1f)
    }

    @Test
    fun `ToggleUnitSystem switches between Metric and Imperial without corrupting velocity`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val initialVelocity = (viewModel.uiState.value as BallisticTableUiState.Success).params.muzzleVelocityMps

        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.METRIC))
        testDispatcher.scheduler.advanceUntilIdle()

        val metricState = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(MeasurementUnitSystem.METRIC, metricState.params.unitSystem)
        assertEquals(initialVelocity, metricState.params.muzzleVelocityMps, 0.01f)

        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.IMPERIAL))
        testDispatcher.scheduler.advanceUntilIdle()

        val imperialState = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(MeasurementUnitSystem.IMPERIAL, imperialState.params.unitSystem)
        assertEquals(initialVelocity, imperialState.params.muzzleVelocityMps, 0.01f)
        assertEquals(listOf(25f, 50f, 100f, 200f, 300f), imperialState.result.points.map { it.distance })
        assertEquals(100f, imperialState.result.farZeroDistance, 0.001f)
    }

    @Test
    fun `local unit toggle preserves zero and custom distance physically`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("175"))
        viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
        testDispatcher.scheduler.advanceUntilIdle()

        val original = (viewModel.uiState.value as BallisticTableUiState.Success).params
        assertEquals(MeasurementUnitSystem.IMPERIAL, original.unitSystem)
        assertEquals(100f, original.zeroDistance, 0.01f)
        assertTrue(original.customDistances.contains(175f))

        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.METRIC))
        testDispatcher.scheduler.advanceUntilIdle()
        val metric = (viewModel.uiState.value as BallisticTableUiState.Success).params
        assertEquals(91.44f, metric.zeroDistance, 0.01f)
        assertTrue(metric.customDistances.any { kotlin.math.abs(it - 160.02f) < 0.01f })

        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.IMPERIAL))
        testDispatcher.scheduler.advanceUntilIdle()
        val back = (viewModel.uiState.value as BallisticTableUiState.Success).params
        assertEquals(100f, back.zeroDistance, 0.01f)
        assertTrue(back.customDistances.any { kotlin.math.abs(it - 175f) < 0.01f })
    }

    @Test
    fun `upstream settings unit change converts manual zero and custom distance`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(BallisticTableUiAction.UpdateZeroDistance(100f))
        viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("175"))
        viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
        testDispatcher.scheduler.advanceUntilIdle()

        settingsRepository.updateSettings { it.copy(unitSystem = MeasurementUnitSystem.METRIC) }
        testDispatcher.scheduler.advanceUntilIdle()
        val metric = (viewModel.uiState.value as BallisticTableUiState.Success).params
        assertEquals(MeasurementUnitSystem.METRIC, metric.unitSystem)
        assertEquals(91.44f, metric.zeroDistance, 0.01f)
        assertTrue(metric.customDistances.any { kotlin.math.abs(it - 160.02f) < 0.01f })

        settingsRepository.updateSettings { it.copy(unitSystem = MeasurementUnitSystem.IMPERIAL) }
        testDispatcher.scheduler.advanceUntilIdle()
        val imperial = (viewModel.uiState.value as BallisticTableUiState.Success).params
        assertEquals(100f, imperial.zeroDistance, 0.01f)
        assertTrue(imperial.customDistances.any { kotlin.math.abs(it - 175f) < 0.01f })
    }

    @Test
    fun `RemoveCustomDistance removes distance cleanly in Imperial mode`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.IMPERIAL))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("175"))
        viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
        testDispatcher.scheduler.advanceUntilIdle()

        var state = viewModel.uiState.value as BallisticTableUiState.Success
        assertTrue(state.params.customDistances.contains(175f))
        val customPoint = state.result.points.first { it.distance == 175f }
        assertTrue(customPoint.isCustomDistance)

        // Remove custom distance using point's distance
        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(customPoint.distance))
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value as BallisticTableUiState.Success
        assertFalse(state.params.customDistances.contains(175f))
        assertFalse(state.result.points.any { it.distance == 175f })
    }

    @Test
    fun `ToggleUnitSystem operates purely locally and does not mutate UserSettings`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // Global settings is IMPERIAL
        assertEquals(MeasurementUnitSystem.IMPERIAL, settingsRepository.userSettings.first().unitSystem)

        // Toggle table locally to METRIC
        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.METRIC))
        testDispatcher.scheduler.advanceUntilIdle()

        val tableState = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(MeasurementUnitSystem.METRIC, tableState.params.unitSystem)

        // Global settings remains IMPERIAL (isolated)
        assertEquals(MeasurementUnitSystem.IMPERIAL, settingsRepository.userSettings.first().unitSystem)
    }

    @Test
    fun `AddCustomDistance inserts valid custom distance`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("175"))
        viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertTrue("Custom 175m distance should be added", state.params.customDistances.contains(175f))
    }

    @Test
    fun `AddCustomDistance with invalid input adds user message`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem() // Loading
            awaitItem() // Initial Success
            
            viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("-50"))
            awaitItem() // UpdateCustomDistanceInput Success state
            
            viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem() as BallisticTableUiState.Success
            assertTrue("User message should be added", state.userMessages.isNotEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observing active profile updates transient state and recalculates trajectory`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val newProfile = ShootingProfile(
            id = "test-profile-1",
            title = "Test Profile",
            distanceYards = 200f,
            caliberName = ".308 Win / 7.62 NATO",
            unitSymbol = "yd",
            turretIncrementName = "0.25 MOA",
            rifleName = "Remington 700",
            bulletGrain = "168",
            velocityFps = "2600",
            zeroDistanceYards = 200f
        )
        repository.setActiveShootingProfile(newProfile)
        activeSessionRepository.updateCalibration { current ->
            current.copy(
                gunType = GunTypePreset.fromValue(newProfile.gunTypeName),
                caliber = CaliberPreset.fromValue(newProfile.caliberName),
                zeroDistanceValue = newProfile.zeroDistanceYards,
                metadata = current.metadata.copy(
                    rifleName = newProfile.title,
                    bulletGrain = newProfile.bulletGrain,
                    velocityFps = newProfile.velocityFps
                )
            )
        }
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(200f, state.params.zeroDistance, 0.1f)
        assertEquals(2600f * 0.3048f, state.params.muzzleVelocityMps, 0.1f)
    }

    @Test
    fun `ActiveSessionRepository updates table parameters from active session`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val calibration = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            gunType = GunTypePreset.AR10,
            caliber = CaliberPreset.CAL_308_WIN,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            riserHeightInches = 0.49f,
            zeroDistanceValue = 50f,
            distanceValue = 150f,
            distanceUnit = DistanceUnit.METERS,
            metadata = com.eli.ballisticspec.core.model.TargetMetadata(
                velocityFps = "2650",
                ballisticCoefficient = 0.480f
            )
        )

        activeSessionRepository.updateCalibration(calibration)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(AmmoTrajectoryPreset.WIN_308_M118LR, state.params.ammoPreset)
        assertEquals(50f / 0.9144f, state.params.zeroDistance, 0.1f)
        assertEquals(0.49f, state.params.riserHeightInches, 0.01f)
        assertEquals(GunTypePreset.AR10.baseSightHeightInches, state.params.sightHeightInches, 0.01f)
        assertEquals(MeasurementUnitSystem.IMPERIAL, state.params.unitSystem)
        assertEquals(2650f * 0.3048f, state.params.muzzleVelocityMps, 0.5f)
        assertEquals(0.480f, state.params.ballisticCoefficientG1, 0.001f)
    }

    @Test
    fun `changing gun type on target screen updates ballistic table ammo preset to match gun type`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // 1. Initially default AR-15 -> NATO_556_M855
        var state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(AmmoTrajectoryPreset.NATO_556_M855, state.params.ammoPreset)

        // 2. Change gun type to AK-47 on target screen
        activeSessionRepository.updateCalibration { current ->
            current.copy(
                gunType = GunTypePreset.AK47,
                caliber = GunTypePreset.AK47.defaultCaliber
            )
        }
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(AmmoTrajectoryPreset.AK_762_39, state.params.ammoPreset)
        assertEquals(AmmoTrajectoryPreset.AK_762_39.defaultMuzzleVelocityMps, state.params.muzzleVelocityMps, 0.1f)
        assertEquals(AmmoTrajectoryPreset.AK_762_39.defaultBCG1, state.params.ballisticCoefficientG1, 0.001f)

        // 3. Change gun type to Handgun on target screen
        activeSessionRepository.updateCalibration { current ->
            current.copy(
                gunType = GunTypePreset.HANDGUN,
                caliber = GunTypePreset.HANDGUN.defaultCaliber
            )
        }
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(AmmoTrajectoryPreset.LUGER_9MM, state.params.ammoPreset)
        assertEquals(AmmoTrajectoryPreset.LUGER_9MM.defaultMuzzleVelocityMps, state.params.muzzleVelocityMps, 0.1f)
    }

    @Test
    fun `changing unit system in user settings updates ballistic table unit system immediately`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // 1. Initial state defaults to userSettingsRepository (IMPERIAL)
        var state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(MeasurementUnitSystem.IMPERIAL, state.params.unitSystem)
        assertEquals(MeasurementUnitSystem.IMPERIAL, state.unitSystem)
        assertFalse(state.isMetric)

        // 2. Change setting to METRIC in settingsRepository
        settingsRepository.updateSettings { it.copy(unitSystem = MeasurementUnitSystem.METRIC) }
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(MeasurementUnitSystem.METRIC, state.params.unitSystem)
        assertEquals(MeasurementUnitSystem.METRIC, state.unitSystem)
        assertTrue(state.isMetric)

        // 3. Change setting back to IMPERIAL in settingsRepository
        settingsRepository.updateSettings { it.copy(unitSystem = MeasurementUnitSystem.IMPERIAL) }
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(MeasurementUnitSystem.IMPERIAL, state.params.unitSystem)
        assertEquals(MeasurementUnitSystem.IMPERIAL, state.unitSystem)
        assertFalse(state.isMetric)
    }

    @Test
    fun `UpdateBallisticCoefficient preserves user BC when active profile or calibration emits`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // User edits BC to 0.420
        viewModel.onAction(BallisticTableUiAction.UpdateBallisticCoefficient(0.420f))
        testDispatcher.scheduler.advanceUntilIdle()

        var state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(0.420f, state.params.ballisticCoefficientG1, 0.001f)

        // Target calibration emits with a different BC (0.243)
        activeSessionRepository.updateCalibration { current ->
            current.copy(
                metadata = current.metadata.copy(ballisticCoefficient = 0.243f)
            )
        }
        testDispatcher.scheduler.advanceUntilIdle()

        // Overridden BC (0.420) must be preserved
        state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(0.420f, state.params.ballisticCoefficientG1, 0.001f)
    }

    @Test
    fun `UpdateRiserHeight preserves user riser height when active profile or calibration emits`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // User edits riser height to 0.72"
        viewModel.onAction(BallisticTableUiAction.UpdateRiserHeight(0.72f))
        testDispatcher.scheduler.advanceUntilIdle()

        var state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(0.72f, state.params.riserHeightInches, 0.001f)

        // Target calibration emits with riserHeight 0.20
        activeSessionRepository.updateCalibration { current ->
            current.copy(riserHeightInches = 0.20f)
        }
        testDispatcher.scheduler.advanceUntilIdle()

        // User override (0.72") must be preserved
        state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(0.72f, state.params.riserHeightInches, 0.001f)
    }

    @Test
    fun `RemoveCustomDistance successfully removes target distance without re-adding it`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // Add 150m custom distance
        viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("150"))
        viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
        testDispatcher.scheduler.advanceUntilIdle()

        var state = viewModel.uiState.value as BallisticTableUiState.Success
        assertTrue("Custom 150 should be present", state.params.customDistances.contains(150f))

        // Remove 150m
        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(150f))
        testDispatcher.scheduler.advanceUntilIdle()

        // Verify it is removed and does not reappear
        state = viewModel.uiState.value as BallisticTableUiState.Success
        assertFalse("Custom 150 should be removed", state.params.customDistances.contains(150f))
    }

    @Test
    fun `process death restoration retains profile overrides and transient state`() = runTest {
        val handle = SavedStateHandle()
        val initialTransient = BallisticTransientState(
            params = com.eli.ballisticspec.core.model.BallisticTrajectoryParams(
                zeroDistance = 250f,
                ballisticCoefficientG1 = 0.550f
            ),
            profileOverrides = setOf(ProfileOverride.ZERO_DISTANCE, ProfileOverride.BALLISTIC_COEFFICIENT),
            selectedCorrectionUnit = com.eli.ballisticspec.core.model.AngularCorrectionUnit.MIL
        )
        handle["transient_state"] = Json.encodeToString(initialTransient)

        val restoredViewModel = BallisticTableViewModel(
            useCases = BallisticUseCases(
                calculateBallisticTrajectory = useCase,
                observeActiveProfile = ObserveActiveProfileUseCase(repository),
                observeUserSettings = ObserveUserSettingsUseCase(settingsRepository),
                observeActiveCalibration = ObserveActiveCalibrationUseCase(activeSessionRepository)
            ),
            savedStateHandle = handle
        )

        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            restoredViewModel.uiState.collect {}
        }
        testDispatcher.scheduler.advanceUntilIdle()

        val state = restoredViewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(250f, state.params.zeroDistance, 0.1f)
        assertEquals(0.550f, state.params.ballisticCoefficientG1, 0.001f)
        assertEquals(com.eli.ballisticspec.core.model.AngularCorrectionUnit.MIL, state.selectedCorrectionUnit)
    }

    @Test
    fun `active profile selection synchronizes unit system in ballistic table`() = runTest {
        val selectActiveProfileUseCase = SelectActiveProfileUseCase(repository, settingsRepository, activeSessionRepository)
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        // 1. Settings is IMPERIAL
        settingsRepository.updateSettings { it.copy(unitSystem = MeasurementUnitSystem.IMPERIAL) }
        testDispatcher.scheduler.advanceUntilIdle()

        // 2. Activate a METRIC shooting profile via use case
        selectActiveProfileUseCase(
            ShootingProfile(
                id = "p-metric",
                title = "European 308",
                distanceYards = 300f,
                caliberName = CaliberPreset.CAL_308_WIN.name,
                unitSymbol = MeasurementUnit.CENTIMETERS.name,
                turretIncrementName = TurretIncrement.MIL_TENTH.name,
                rifleName = "Sako TRG",
                bulletGrain = "175",
                velocityFps = "2600",
                gunTypeName = GunTypePreset.BOLT_ACTION.name,
                zeroDistanceYards = 100f,
                distanceUnitName = DistanceUnit.METERS.name
            )
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // 3. Ballistic table should now be METRIC from the profile
        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(MeasurementUnitSystem.METRIC, state.params.unitSystem)
        assertEquals(MeasurementUnitSystem.METRIC, state.unitSystem)
        assertTrue(state.isMetric)
        assertEquals(AmmoTrajectoryPreset.WIN_308_M118LR, state.params.ammoPreset)
    }

    private fun publicationVm(calculator: CalculateBallisticTrajectoryUseCase) = BallisticTableViewModel(
        BallisticUseCases(calculator, ObserveActiveProfileUseCase(repository),
            ObserveUserSettingsUseCase(settingsRepository), ObserveActiveCalibrationUseCase(activeSessionRepository)), SavedStateHandle())

    private fun publicationResult(params: BallisticTrajectoryParams) = Result.Success(
        BallisticTrajectoryResult(params, emptyList(), emptyList(), null, params.zeroDistance, 0f, 0f))

    private suspend fun kotlinx.coroutines.test.TestScope.noncooperativePublication(outcome: String) {
        val calculator = mockk<CalculateBallisticTrajectoryUseCase>()
        var release: Continuation<Unit>? = null
        var returnedUnderCancellation = false
        val entered = CompletableDeferred<Unit>()
        val called = mutableListOf<Float>()
        coEvery { calculator(any()) } coAnswers {
            val params = firstArg<BallisticTrajectoryParams>()
            called += params.muzzleVelocityMps
            if (params.muzzleVelocityMps == 901f) {
                entered.complete(Unit)
                suspendCoroutine<Unit> { release = it } // Deliberately has no cancellation registration.
                returnedUnderCancellation = !currentCoroutineContext().isActive
                when (outcome) {
                    "error" -> Result.Error(BallisticError.CalculationFailed)
                    "throw" -> throw IllegalStateException("ordinary obsolete failure")
                    else -> publicationResult(params)
                }
            } else publicationResult(params)
        }
        val vm = publicationVm(calculator)
        val store = ViewModelStore().apply { put("publication", vm) }
        val emissions = mutableListOf<BallisticTableUiState>()
        try {
            backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect { emissions += it } }
            testDispatcher.scheduler.runCurrent()
            assertTrue(vm.uiState.value is BallisticTableUiState.Success)
            vm.onAction(BallisticTableUiAction.UpdateMuzzleVelocity(901f))
            testDispatcher.scheduler.runCurrent()
            assertTrue(entered.isCompleted)
            vm.onAction(BallisticTableUiAction.UpdateMuzzleVelocity(902f))
            testDispatcher.scheduler.runCurrent()
            assertFalse("Cancel-and-join must wait for the held noncooperative attempt", called.contains(902f))
            release!!.resume(Unit); release = null
            testDispatcher.scheduler.runCurrent()
            val obsoletePublished = emissions.any {
                when (it) {
                    is BallisticTableUiState.Success -> it.result.params.muzzleVelocityMps == 901f
                    is BallisticTableUiState.Error -> it.params.muzzleVelocityMps == 901f
                    else -> false
                }
            }
            assertFalse("Canceled B must not publish success or error", obsoletePublished)
            assertTrue("Latest C must survive an obsolete success/error/ordinary throw", vm.uiState.value is BallisticTableUiState.Success)
            assertEquals(902f, (vm.uiState.value as BallisticTableUiState.Success).result.params.muzzleVelocityMps, 0f)
            assertTrue("Fixture must actually return from B under cancellation", returnedUnderCancellation)
            vm.onAction(BallisticTableUiAction.UpdateMuzzleVelocity(903f))
            testDispatcher.scheduler.runCurrent()
            assertEquals(903f, (vm.uiState.value as BallisticTableUiState.Success).result.params.muzzleVelocityMps, 0f)
        } finally {
            release?.resume(Unit)
            store.clear()
            testDispatcher.scheduler.runCurrent()
        }
    }
    @Test fun obsoleteNoncooperativeSuccessCannotPublish() = runTest { noncooperativePublication("success") }
    @Test fun obsoleteNoncooperativeErrorCannotPublish() = runTest { noncooperativePublication("error") }
    @Test fun obsoleteNoncooperativeThrowCannotEndLatestStream() = runTest { noncooperativePublication("throw") }

    @Test fun cooperativeOldAttemptCancelsAndLatestCompletes() = runTest {
        val calculator = mockk<CalculateBallisticTrajectoryUseCase>()
        var cancelled = false
        val entered = CompletableDeferred<Unit>()
        coEvery { calculator(any()) } coAnswers {
            val params = firstArg<BallisticTrajectoryParams>()
            if (params.muzzleVelocityMps == 901f) {
                entered.complete(Unit)
                try { awaitCancellation() } finally { cancelled = true }
            } else publicationResult(params)
        }
        val vm = publicationVm(calculator)
        val store = ViewModelStore().apply { put("cooperative", vm) }
        try {
            backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
            testDispatcher.scheduler.runCurrent()
            vm.onAction(BallisticTableUiAction.UpdateMuzzleVelocity(901f)); testDispatcher.scheduler.runCurrent()
            assertTrue(entered.isCompleted)
            vm.onAction(BallisticTableUiAction.UpdateMuzzleVelocity(902f)); testDispatcher.scheduler.runCurrent()
            assertTrue("Cooperative B must receive cancellation", cancelled)
            assertEquals(902f, (vm.uiState.value as BallisticTableUiState.Success).result.params.muzzleVelocityMps, 0f)
        } finally { store.clear(); testDispatcher.scheduler.runCurrent() }
    }
    @Test fun latestOrdinaryThrowPublishesAttemptedParamsAndRecovers() = runTest {
        val calculator = mockk<CalculateBallisticTrajectoryUseCase>()
        coEvery { calculator(any()) } coAnswers {
            val params = firstArg<BallisticTrajectoryParams>()
            if (params.muzzleVelocityMps == 901f) throw IllegalStateException("latest ordinary failure")
            publicationResult(params)
        }
        val vm = publicationVm(calculator)
        val store = ViewModelStore().apply { put("latest-failure", vm) }
        try {
            backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
            testDispatcher.scheduler.runCurrent()
            vm.onAction(BallisticTableUiAction.UpdateMuzzleVelocity(901f)); testDispatcher.scheduler.runCurrent()
            assertEquals(901f, (vm.uiState.value as BallisticTableUiState.Error).params.muzzleVelocityMps, 0f)
            vm.onAction(BallisticTableUiAction.UpdateMuzzleVelocity(902f)); testDispatcher.scheduler.runCurrent()
            assertEquals(902f, (vm.uiState.value as BallisticTableUiState.Success).result.params.muzzleVelocityMps, 0f)
        } finally { store.clear(); testDispatcher.scheduler.runCurrent() }
    }
    @Test fun remove100Keeps100Point02() {
        viewModel.trajectoryCoordinator.addCustomDistance(100f)
        viewModel.trajectoryCoordinator.addCustomDistance(100.02f)
        viewModel.trajectoryCoordinator.removeCustomDistance(100f)
        assertEquals(listOf(100.02f), viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances)
    }
    @Test fun remove100Point02Keeps100() {
        viewModel.trajectoryCoordinator.addCustomDistance(100f)
        viewModel.trajectoryCoordinator.addCustomDistance(100.02f)
        viewModel.trajectoryCoordinator.removeCustomDistance(100.02f)
        assertEquals(listOf(100f), viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances)
    }
    @Test fun exactDuplicateAndAbsentRemovalRemainStable() {
        viewModel.trajectoryCoordinator.addCustomDistance(100f)
        viewModel.trajectoryCoordinator.addCustomDistance(100f)
        assertEquals(listOf(100f), viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances)
        viewModel.trajectoryCoordinator.removeCustomDistance(100.02f)
        assertEquals(listOf(100f), viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances)
    }
    @Test fun oldDisplayedMetricRemovalCannotDeleteConvertedImperialEntry() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.METRIC))
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.trajectoryCoordinator.addCustomDistance(91.44f)
        viewModel.trajectoryCoordinator.addCustomDistance(100f)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(MeasurementUnitSystem.METRIC, (viewModel.uiState.value as BallisticTableUiState.Success).result.params.unitSystem)
        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.IMPERIAL))
        val converted = viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances.toList()
        assertEquals(MeasurementUnitSystem.IMPERIAL, viewModel.trajectoryCoordinator.manualParamsFlow.value.unitSystem)
        assertEquals(MeasurementUnitSystem.METRIC, (viewModel.uiState.value as BallisticTableUiState.Success).result.params.unitSystem)
        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(100f))
        assertEquals("Old metric display must not delete a100yd converted entry", converted, viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(MeasurementUnitSystem.IMPERIAL, (viewModel.uiState.value as BallisticTableUiState.Success).result.params.unitSystem)
        val representedRow = (viewModel.uiState.value as BallisticTableUiState.Success).result.points
            .single { it.distance == converted.first() }
        assertTrue(representedRow.isCustomDistance)
        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(representedRow.distance))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(converted.last()), viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances)
    }
    @Test fun loadingRemovalIsIgnored() {
        viewModel.trajectoryCoordinator.addCustomDistance(100f)
        assertTrue(viewModel.uiState.value is BallisticTableUiState.Loading)
        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(100f))
        assertEquals(listOf(100f), viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances)
    }

    @Test fun invalidNaNErrorRowCanBeRemovedByItsExactIdentity() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.trajectoryCoordinator.addCustomDistance(Float.NaN)
        testDispatcher.scheduler.advanceUntilIdle()
        val error = viewModel.uiState.value as BallisticTableUiState.Error
        assertTrue(error.params.customDistances.single().isNaN())
        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(error.params.customDistances.single()))
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue("Removing the representedNaN Error row must recover", viewModel.uiState.value is BallisticTableUiState.Success)
        assertTrue(viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances.isEmpty())
    }
    @Test fun invalidInfinityErrorRowCanBeRemovedByItsExactIdentity() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.trajectoryCoordinator.addCustomDistance(Float.POSITIVE_INFINITY)
        testDispatcher.scheduler.advanceUntilIdle()
        val error = viewModel.uiState.value as BallisticTableUiState.Error
        assertEquals(Float.POSITIVE_INFINITY, error.params.customDistances.single(), 0f)
        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(error.params.customDistances.single()))
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value is BallisticTableUiState.Success)
        assertTrue(viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances.isEmpty())
    }
    @Test fun signedZeroErrorRowsHaveSeparateBoxedFloatIdentity() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.trajectoryCoordinator.addCustomDistance(-0f)
        viewModel.trajectoryCoordinator.addCustomDistance(0f)
        testDispatcher.scheduler.advanceUntilIdle()
        val error = viewModel.uiState.value as BallisticTableUiState.Error
        assertEquals(listOf(Int.MIN_VALUE, 0), error.params.customDistances.map { it.toRawBits() })
        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(error.params.customDistances.first()))
        testDispatcher.scheduler.advanceUntilIdle()
        val remaining = viewModel.uiState.value as BallisticTableUiState.Error
        assertEquals(listOf(0), remaining.params.customDistances.map { it.toRawBits() })
        viewModel.onAction(BallisticTableUiAction.RemoveCustomDistance(remaining.params.customDistances.single()))
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value is BallisticTableUiState.Success)
    }
    @Test fun unmatchedNaNRemovalKeepsBothValidNeighbors() {
        viewModel.trajectoryCoordinator.addCustomDistance(100f)
        viewModel.trajectoryCoordinator.addCustomDistance(100.02f)
        viewModel.trajectoryCoordinator.removeCustomDistance(Float.NaN)
        assertEquals(listOf(100f, 100.02f), viewModel.trajectoryCoordinator.manualParamsFlow.value.customDistances)
    }
}
