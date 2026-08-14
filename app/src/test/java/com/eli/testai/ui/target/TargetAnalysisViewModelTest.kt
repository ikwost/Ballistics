package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeTargetRepository : TargetRepository {
    val savedProfiles = mutableListOf<ShootingProfile>()
    private val flow = MutableStateFlow<List<ShootingProfile>>(emptyList())
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flow

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        savedProfiles.add(profile)
        flow.value = savedProfiles.toList()
        _activeProfile.value = profile
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: com.eli.testai.domain.model.TargetCalibration,
        activeResult: com.eli.testai.domain.model.ShotGroupResult?,
        groups: List<com.eli.testai.domain.model.ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> {
        val profile = ShootingProfile(
            id = java.util.UUID.randomUUID().toString(),
            title = calibration.metadata.rifleName.ifBlank { "Session Analysis" },
            distanceYards = calibration.distanceValue,
            caliberName = calibration.caliber.displayName,
            unitSymbol = calibration.unit.name,
            turretIncrementName = calibration.turretIncrement.name,
            rifleName = calibration.metadata.rifleName,
            bulletGrain = calibration.metadata.bulletGrain,
            velocityFps = calibration.metadata.velocityFps,
            timestampEpochMillis = System.currentTimeMillis()
        )
        return saveShootingProfile(profile)
    }

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        savedProfiles.removeAll { it.id == id }
        flow.value = savedProfiles.toList()
        if (_activeProfile.value?.id == id) {
            _activeProfile.value = null
        }
        return Result.Success(Unit)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class TargetAnalysisViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: TargetAnalysisViewModel
    private lateinit var fakeRepository: FakeTargetRepository
    private var collectionJob: Job? = null

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val calculateUseCase = CalculateShotGroupUseCase(testDispatcher)
        val rotateUseCase = com.eli.testai.domain.usecase.RotateTargetImageUseCase()
        fakeRepository = FakeTargetRepository()
        val scannerManager = com.eli.testai.domain.scanner.TargetScannerManager(ApplicationProvider.getApplicationContext())
        val userSettingsRepo = TestUserSettingsRepository()
        viewModel = TargetAnalysisViewModel(calculateUseCase, rotateUseCase, fakeRepository, scannerManager, userSettingsRepo)

        collectionJob = kotlinx.coroutines.GlobalScope.launch(UnconfinedTestDispatcher(testDispatcher.scheduler)) {
            viewModel.uiState.collect {}
        }
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        collectionJob?.cancel()
        Dispatchers.resetMain()
    }

    private fun getSuccessState(): TargetAnalysisUiState.Success {
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.value
        assertTrue("Expected Success state but was $state", state is TargetAnalysisUiState.Success)
        return state as TargetAnalysisUiState.Success
    }

    @Test
    fun initial_state_is_CALIBRATE_SCALE_with_empty_impacts() {
        val state = getSuccessState()
        assertEquals(AnalysisMode.CALIBRATE_SCALE, state.mode)
        assertEquals(0, state.impacts.size)
        assertNull(state.targetImageUri)
        assertNull(state.result)
    }

    @Test
    fun SetMode_updates_mode_in_state() {
        viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS))
        assertEquals(AnalysisMode.MARK_IMPACTS, getSuccessState().mode)

        viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT))
        assertEquals(AnalysisMode.SET_AIM_POINT, getSuccessState().mode)
    }

    @Test
    fun SetTargetImageUri_updates_targetImageUri_in_state() {
        val testUri = "file:///cache/target_test.jpg"
        viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri(testUri))
        assertEquals(testUri, getSuccessState().targetImageUri)

        viewModel.onAction(TargetAnalysisUiAction.ClearTargetImage)
        assertNull(getSuccessState().targetImageUri)
    }

    @Test
    fun SetReferenceP1_and_SetReferenceP2_sets_scale_calibration() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)

        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        assertEquals(p1, getSuccessState().calibration.referenceP1)

        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        assertEquals(p2, getSuccessState().calibration.referenceP2)
    }

    @Test
    fun AddImpact_adds_bullet_impact_and_calculates_ballistics_when_P1_and_P2_set() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))

        val shot1 = Offset(150f, 150f)
        val shot2 = Offset(160f, 150f)

        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot1))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot2))

        val state = getSuccessState()
        assertEquals(2, state.impacts.size)
        assertNotNull(state.result)
        assertEquals(2, state.result?.shotCount)
    }

    @Test
    fun UndoImpact_in_MARK_IMPACTS_mode_undoes_last_shot() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS))

        val shot1 = Offset(150f, 150f)
        val shot2 = Offset(160f, 150f)
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot1))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot2))

        assertEquals(2, getSuccessState().impacts.size)

        viewModel.onAction(TargetAnalysisUiAction.UndoImpact)
        assertEquals(1, getSuccessState().impacts.size)

        viewModel.onAction(TargetAnalysisUiAction.UndoImpact)
        assertEquals(0, getSuccessState().impacts.size)
    }

    @Test
    fun UndoImpact_in_SET_AIM_POINT_mode_clears_aimPoint() {
        val aim = Offset(200f, 200f)
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(aim))
        viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT))

        assertNotNull(getSuccessState().activeGroup?.aimPoint)

        viewModel.onAction(TargetAnalysisUiAction.UndoImpact)
        assertNull(getSuccessState().activeGroup?.aimPoint)
    }

    @Test
    fun SelectCaliber_updates_caliber_in_calibration() {
        viewModel.onAction(TargetAnalysisUiAction.SelectCaliber(CaliberPreset.CAL_308_WIN))
        assertEquals(CaliberPreset.CAL_308_WIN, getSuccessState().calibration.caliber)
    }

    @Test
    fun ToggleGroupRow_toggles_group_row_visibility_state() {
        assertFalse(getSuccessState().showGroupRow)
        viewModel.onAction(TargetAnalysisUiAction.ToggleGroupRow)
        assertTrue(getSuccessState().showGroupRow)
    }

    @Test
    fun AddGroup_and_SelectGroup_manages_multiple_shot_groups() {
        val initialGroups = getSuccessState().groups.size
        assertEquals(1, initialGroups)

        viewModel.onAction(TargetAnalysisUiAction.AddGroup)
        val state = getSuccessState()
        assertEquals(2, state.groups.size)
        assertEquals(1, state.activeGroupIndex)
        assertEquals("B", state.activeGroup?.name)

        viewModel.onAction(TargetAnalysisUiAction.SelectGroup(0))
        assertEquals(0, getSuccessState().activeGroupIndex)
    }

    @Test
    fun SetReferenceP1_preserves_referenceP2_when_updating_P1() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))

        val newP1 = Offset(120f, 120f)
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(newP1))

        val state = getSuccessState()
        assertEquals(newP1, state.calibration.referenceP1)
        assertEquals(p2, state.calibration.referenceP2)
    }

    @Test
    fun UpdateImpactOffset_updates_position_of_specific_bullet_impact() {
        val shot1 = Offset(100f, 100f)
        val shot2 = Offset(200f, 200f)
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot1))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot2))

        val updatedShot1 = Offset(110f, 115f)
        viewModel.onAction(TargetAnalysisUiAction.UpdateImpactOffset(0, updatedShot1))

        val state = getSuccessState()
        assertEquals(2, state.impacts.size)
        assertEquals(updatedShot1, state.impacts[0].offset)
        assertEquals(shot2, state.impacts[1].offset)
    }

    @Test
    fun SetAimPoint_updates_active_group_aim_point() {
        val aim = Offset(500f, 500f)
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(aim))

        val state = getSuccessState()
        assertEquals(aim, state.activeGroup?.aimPoint)
    }

    @Test
    fun ResetCalibration_clears_both_reference_points() {
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(Offset(100f, 100f)))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(Offset(200f, 100f)))

        viewModel.onAction(TargetAnalysisUiAction.ResetCalibration)

        val state = getSuccessState()
        assertNull(state.calibration.referenceP1)
        assertNull(state.calibration.referenceP2)
    }

    @Test
    fun UpdateDistance_updates_calibration_distanceValue() {
        assertEquals(100.0f, getSuccessState().calibration.distanceValue, 0.01f)

        viewModel.onAction(TargetAnalysisUiAction.UpdateDistance(50.0f))

        val state = getSuccessState()
        assertEquals(50.0f, state.calibration.distanceValue, 0.01f)
    }

    @Test
    fun SelectGunType_updates_gunType_caliber_turret_and_resets_riser() {
        viewModel.onAction(TargetAnalysisUiAction.SelectGunType(GunTypePreset.BOLT_ACTION))

        val state = getSuccessState()
        assertEquals(GunTypePreset.BOLT_ACTION, state.calibration.gunType)
        assertEquals(CaliberPreset.CAL_308_WIN, state.calibration.caliber)
        assertEquals(TurretIncrement.MOA_QUARTER, state.calibration.turretIncrement)
        assertEquals(0.0f, state.calibration.riserHeightInches, 0.01f)
    }

    @Test
    fun RotateTargetImage_rotates_P1_P2_aimPoint_and_impacts_clockwise() {
        val p1 = Offset(0.1f, 0.2f)
        val p2 = Offset(0.3f, 0.2f)
        val aim = Offset(0.2f, 0.4f)
        val impact = Offset(0.22f, 0.42f)

        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(aim))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(impact))

        viewModel.onAction(TargetAnalysisUiAction.RotateTargetImage(canvasWidth = 1000f, canvasHeight = 800f))

        val state = getSuccessState()
        assertEquals(90f, state.imageRotationDegrees, 0.01f)
        val p1Rot = state.calibration.referenceP1!!
        val p2Rot = state.calibration.referenceP2!!
        val aimRot = state.activeGroup?.aimPoint!!

        assertEquals(0.8f, p1Rot.x, 0.01f)
        assertEquals(0.1f, p1Rot.y, 0.01f)
        assertEquals(0.8f, p2Rot.x, 0.01f)
        assertEquals(0.3f, p2Rot.y, 0.01f)
        assertEquals(0.6f, aimRot.x, 0.01f)
        assertEquals(0.2f, aimRot.y, 0.01f)
        assertEquals(0.58f, state.impacts[0].offset.x, 0.01f)
        assertEquals(0.22f, state.impacts[0].offset.y, 0.01f)
    }

    @Test
    fun Single_shot_impact_calculates_zeroing_clicks_and_shotCount_1() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        val aim = Offset(150f, 150f)
        val impact = Offset(175f, 150f)

        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(aim))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(impact))

        val state = getSuccessState()
        assertNotNull(state.result)
        assertEquals(1, state.result?.shotCount)
        assertEquals(0.0f, state.result?.extremeSpreadInches ?: 0f, 0.01f)
        assertEquals(1, state.result?.windageClicks)
    }

    @Test
    fun ClearTargetImage_resets_calibration_aim_points_impacts_grid_and_mode() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        val aim = Offset(150f, 150f)
        val impact = Offset(175f, 150f)

        viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///test.jpg"))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(aim))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(impact))

        viewModel.onAction(TargetAnalysisUiAction.ClearTargetImage)

        val state = getSuccessState()
        assertNull(state.targetImageUri)
        assertNull(state.calibration.referenceP1)
        assertNull(state.calibration.referenceP2)
        assertNull(state.activeGroup?.aimPoint)
        assertTrue(state.impacts.isEmpty())
        assertFalse(state.showTargetGrid)
        assertEquals(AnalysisMode.CALIBRATE_SCALE, state.mode)
    }

    @Test
    fun Active_profile_sync_updates_calibration_state() = runTest {
        val profile = ShootingProfile(
            id = "profile_1",
            title = "Precision Rifle",
            distanceYards = 200f,
            caliberName = CaliberPreset.CAL_308_WIN.displayName,
            unitSymbol = "INCHES",
            turretIncrementName = TurretIncrement.MOA_QUARTER.name,
            rifleName = "Tikka T3x",
            bulletGrain = "175",
            velocityFps = "2650"
        )

        fakeRepository.setActiveShootingProfile(profile)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = getSuccessState()
        assertEquals("Precision Rifle", state.calibration.metadata.rifleName)
        assertEquals("175", state.calibration.metadata.bulletGrain)
        assertEquals("2650", state.calibration.metadata.velocityFps)
        assertEquals(200f, state.calibration.distanceValue, 0.01f)
    }
}

private class TestUserSettingsRepository : com.eli.testai.data.repository.UserSettingsRepository {
    private val _settings = kotlinx.coroutines.flow.MutableStateFlow(com.eli.testai.domain.model.UserSettings())
    override val userSettings: kotlinx.coroutines.flow.StateFlow<com.eli.testai.domain.model.UserSettings> = _settings

    override suspend fun updateThemeMode(themeMode: com.eli.testai.domain.model.ThemeMode) {}
    override suspend fun updateLanguage(language: com.eli.testai.domain.model.AppLanguage) {}
    override suspend fun updateUnitSystem(unitSystem: com.eli.testai.domain.model.MeasurementUnitSystem) {}
    override suspend fun updateScaleUnit(scaleUnit: com.eli.testai.domain.model.MeasurementUnit) {}
    override suspend fun updateDistanceUnit(distanceUnit: com.eli.testai.domain.model.DistanceUnit) {}
    override suspend fun updateTurretIncrement(turretIncrement: com.eli.testai.domain.model.TurretIncrement) {}
    override suspend fun updateHideInlineMetricButtons(hide: Boolean) {}
    override suspend fun updateVisibleTopBarActions(actions: List<com.eli.testai.domain.model.TopBarAction>) {}
    override suspend fun updateCalibrationDotStyle(style: com.eli.testai.domain.model.CalibrationDotStyle) {}
    override suspend fun updateCalibrationDotColor(color: com.eli.testai.domain.model.DotColorPreset) {}
    override suspend fun updateAimDotStyle(style: com.eli.testai.domain.model.AimDotStyle) {}
    override suspend fun updateAimDotColor(color: com.eli.testai.domain.model.DotColorPreset) {}
    override suspend fun updateShotDotStyle(style: com.eli.testai.domain.model.ShotDotStyle) {}
    override suspend fun updateShotDotColor(color: com.eli.testai.domain.model.DotColorPreset) {}
    override suspend fun updateMoaDotStyle(style: com.eli.testai.domain.model.MoaDotStyle) {}
    override suspend fun updateMoaDotColor(color: com.eli.testai.domain.model.DotColorPreset) {}
    override suspend fun updateImpactMarkerStyle(style: com.eli.testai.domain.model.ImpactMarkerStyle) {}
    override suspend fun updateImpactMarkerColor(color: com.eli.testai.domain.model.ImpactMarkerColor) {}
    override suspend fun updateShowImpactNumbers(show: Boolean) {}
    override suspend fun updateHapticFeedback(enabled: Boolean) {}
    override suspend fun updateAutoMagnifier(enabled: Boolean) {}
    override suspend fun resetToDefaults() {}
}
