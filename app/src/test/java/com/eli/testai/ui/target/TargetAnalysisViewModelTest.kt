package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.data.repository.UserSettingsRepository
import com.eli.testai.domain.model.AimDotStyle
import com.eli.testai.domain.model.AppLanguage
import com.eli.testai.domain.model.CalibrationDotStyle
import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.DotColorPreset
import com.eli.testai.domain.model.ImpactMarkerColor
import com.eli.testai.domain.model.ImpactMarkerStyle
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.MeasurementUnitSystem
import com.eli.testai.domain.model.MoaDotStyle
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.ShotDotStyle
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.ThemeMode
import com.eli.testai.domain.model.TopBarAction
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.UserSettings
import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeDocumentScannerEngine : com.eli.testai.domain.scanner.DocumentScannerEngine {
    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: com.eli.testai.domain.util.PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        applyMagicColor: Boolean
    ): String = "file:///scanned/test.jpg"
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class TargetAnalysisViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeUserSettings = MutableStateFlow(UserSettings())
    private val fakeActiveProfile = MutableStateFlow<ShootingProfile?>(null)

    private val fakeCalculateShotGroupUseCase = CalculateShotGroupUseCase(testDispatcher)
    private val rotateTargetImageUseCase = RotateTargetImageUseCase()

    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var fakeRepository: FakeTargetRepository
    private lateinit var scannerManager: TargetScannerManager
    private lateinit var fakeUserSettingsRepository: FakeUserSettingsRepository
    private lateinit var viewModel: TargetAnalysisViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        savedStateHandle = SavedStateHandle()
        fakeRepository = FakeTargetRepository(fakeActiveProfile)
        scannerManager = TargetScannerManager(FakeDocumentScannerEngine())
        fakeUserSettingsRepository = FakeUserSettingsRepository(fakeUserSettings)

        viewModel = TargetAnalysisViewModel(
            savedStateHandle = savedStateHandle,
            calculateShotGroupUseCase = fakeCalculateShotGroupUseCase,
            rotateTargetImageUseCase = rotateTargetImageUseCase,
            repository = fakeRepository,
            scannerManager = scannerManager,
            userSettingsRepository = fakeUserSettingsRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state starts as Loading then transitions to Success`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val success = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(AnalysisMode.CALIBRATE_SCALE, success.mode)
            assertEquals(1.0f, success.zoomScale)
            assertTrue(success.showStatsCard)
        }
    }

    @Test
    fun `SetZoomScale updates zoomScale without resetting calibration`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(1.0f, initial.zoomScale)

            viewModel.onAction(TargetAnalysisUiAction.SetZoomScale(2.5f))
            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(2.5f, updated.zoomScale)
        }
    }

    @Test
    fun `ToggleStatsCard toggles showStatsCard state`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertTrue(initial.showStatsCard)

            viewModel.onAction(TargetAnalysisUiAction.ToggleStatsCard)
            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(false, updated.showStatsCard)
        }
    }

    @Test
    fun `SetReferenceP1 and SetReferenceP2 update calibration points`() = runTest {
        val p1 = Offset(0.2f, 0.3f)
        val p2 = Offset(0.8f, 0.3f)

        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem() // initial Success

            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
            val stateP1 = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(p1, stateP1.calibration.referenceP1)

            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
            val stateP2 = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(p2, stateP2.calibration.referenceP2)
        }
    }

    @Test
    fun `SetMode to MARK_IMPACTS emits ShowSnackbar if not calibrated`() = runTest {
        viewModel.uiState.test {
            awaitItem() // Loading
            awaitItem() // Initial Success

            viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS))
            
            val updatedState = awaitItem() as TargetAnalysisUiState.Success
            assertTrue(updatedState.userMessages.isNotEmpty())
            assertEquals(com.eli.testai.core.common.R.string.msg_calibrate_scale_first, updatedState.userMessages[0].messageResId)
        }
    }
}

private class FakeTargetRepository(
    override val activeProfile: StateFlow<ShootingProfile?>
) : TargetRepository {
    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {}
    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flowOf(emptyList())
    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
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

private class FakeUserSettingsRepository(
    override val userSettings: StateFlow<UserSettings>
) : UserSettingsRepository {
    override suspend fun updateThemeMode(themeMode: ThemeMode) {}
    override suspend fun updateLanguage(language: AppLanguage) {}
    override suspend fun updateUnitSystem(unitSystem: MeasurementUnitSystem) {}
    override suspend fun updateScaleUnit(scaleUnit: MeasurementUnit) {}
    override suspend fun updateDistanceUnit(distanceUnit: DistanceUnit) {}
    override suspend fun updateTurretIncrement(turretIncrement: TurretIncrement) {}
    override suspend fun updateHideInlineMetricButtons(hide: Boolean) {}
    override suspend fun updateVisibleTopBarActions(actions: List<TopBarAction>) {}
    override suspend fun updateCalibrationDotStyle(style: CalibrationDotStyle) {}
    override suspend fun updateCalibrationDotColor(color: DotColorPreset) {}
    override suspend fun updateAimDotStyle(style: AimDotStyle) {}
    override suspend fun updateAimDotColor(color: DotColorPreset) {}
    override suspend fun updateShotDotStyle(style: ShotDotStyle) {}
    override suspend fun updateShotDotColor(color: DotColorPreset) {}
    override suspend fun updateMoaDotStyle(style: MoaDotStyle) {}
    override suspend fun updateMoaDotColor(color: DotColorPreset) {}
    override suspend fun updateImpactMarkerStyle(style: ImpactMarkerStyle) {}
    override suspend fun updateImpactMarkerColor(color: ImpactMarkerColor) {}
    override suspend fun updateShowImpactNumbers(show: Boolean) {}
    override suspend fun updateHapticFeedback(enabled: Boolean) {}
    override suspend fun updateAutoMagnifier(enabled: Boolean) {}
    override suspend fun resetToDefaults() {}
}


