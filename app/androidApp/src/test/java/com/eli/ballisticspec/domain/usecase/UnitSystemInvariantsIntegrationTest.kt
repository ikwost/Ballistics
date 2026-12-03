package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UnitPreferences
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.unitPreferences
import com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.ui.ballistics.BallisticTableUiAction
import com.eli.ballisticspec.ui.ballistics.BallisticTableUiState
import com.eli.ballisticspec.ui.ballistics.BallisticTableViewModel
import com.eli.ballisticspec.ui.ballistics.BallisticUseCases
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Invariant Contract Test Suite for Unit System SSOT, Granular Toggles, and Local Isolation.
 *
 * This test suite guarantees that future code modifications or refactoring cannot break:
 * 1. SSOT Triad Lockstep (UserSettingsRepository, ActiveSessionRepository, TargetRepository.activeProfile)
 * 2. Granular Orthogonality (Changing one unit dimension never mutates or resets other dimensions)
 * 3. Ballistics Table Local Isolation (Table toggles remain transient and never leak into global state)
 * 4. Profile Selection Synchronization (Activating a profile propagates its exact UnitPreferences to all 3 repos)
 * 5. Preset Atomicity (Applying IMPERIAL or METRIC presets updates all 4 dimensions in lockstep)
 */
@OptIn(ExperimentalCoroutinesApi::class)
class UnitSystemInvariantsIntegrationTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var userSettingsRepo: FakeUserSettingsRepo
    private lateinit var activeSessionRepo: ActiveSessionRepository
    private lateinit var targetRepo: FakeTargetRepo

    private lateinit var updateUnitPreferencesUseCase: UpdateUnitPreferencesUseCase
    private lateinit var applyPresetUseCase: ApplyUnitSystemPresetUseCase
    private lateinit var changeMeasurementUnitUseCase: ChangeTargetMeasurementUnitUseCase
    private lateinit var changeDistanceUnitUseCase: ChangeTargetDistanceUnitUseCase
    private lateinit var changeTurretIncrementUseCase: ChangeTargetTurretIncrementUseCase
    private lateinit var changeVelocityUnitUseCase: ChangeTargetVelocityUnitUseCase
    private lateinit var selectActiveProfileUseCase: SelectActiveProfileUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        userSettingsRepo = FakeUserSettingsRepo()
        activeSessionRepo = DefaultActiveSessionRepository()
        targetRepo = FakeTargetRepo()

        updateUnitPreferencesUseCase = UpdateUnitPreferencesUseCase(
            userSettingsRepository = userSettingsRepo,
            activeSessionRepository = activeSessionRepo,
            targetRepository = targetRepo
        )
        applyPresetUseCase = ApplyUnitSystemPresetUseCase(updateUnitPreferencesUseCase)
        changeMeasurementUnitUseCase = ChangeTargetMeasurementUnitUseCase(updateUnitPreferencesUseCase)
        changeDistanceUnitUseCase = ChangeTargetDistanceUnitUseCase(updateUnitPreferencesUseCase)
        changeTurretIncrementUseCase = ChangeTargetTurretIncrementUseCase(updateUnitPreferencesUseCase)
        changeVelocityUnitUseCase = ChangeTargetVelocityUnitUseCase(updateUnitPreferencesUseCase)
        selectActiveProfileUseCase = SelectActiveProfileUseCase(targetRepo, userSettingsRepo, activeSessionRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // =========================================================================
    // INVARIANT 1: SSOT Triad Lockstep
    // =========================================================================

    @Test
    fun `invariant_1_ssot_triad_always_in_sync_when_updating_preferences`() = runTest {
        // Given an active profile in targetRepo
        val profile = createSampleProfile(
            scaleUnit = MeasurementUnit.INCHES,
            distanceUnit = DistanceUnit.YARDS,
            turret = TurretIncrement.MOA_QUARTER,
            velocity = VelocityUnit.FEET_PER_SECOND
        )
        targetRepo.setActiveShootingProfile(profile)

        // When updating preferences to a custom mix
        val customPrefs = UnitPreferences(
            scaleUnit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            turretIncrement = TurretIncrement.MIL_TENTH,
            velocityUnit = VelocityUnit.METERS_PER_SECOND
        )
        updateUnitPreferencesUseCase { customPrefs }

        // Then: All 3 repositories must reflect the exact same UnitPreferences
        val settings = userSettingsRepo.userSettings.first()
        val calibration = activeSessionRepo.activeCalibration.value
        val activeProf = targetRepo.activeProfile.value

        assertEquals(customPrefs, settings.unitPreferences)
        assertEquals(customPrefs, calibration.unitPreferences)
        assertEquals(customPrefs, activeProf?.unitPreferences)
    }

    // =========================================================================
    // INVARIANT 2: Granular Orthogonality (Single-dimension independence)
    // =========================================================================

    @Test
    fun `invariant_2_changing_velocity_unit_never_alters_scale_distance_or_turret_units`() = runTest {
        // Given Imperial defaults across the app
        applyPresetUseCase(MeasurementUnitSystem.IMPERIAL)

        // When mutating ONLY the velocity unit to METERS_PER_SECOND
        changeVelocityUnitUseCase(VelocityUnit.METERS_PER_SECOND)

        // Then: Velocity is METERS_PER_SECOND, but scale/distance/turret remain IMPERIAL
        val settings = userSettingsRepo.userSettings.first()
        val calibration = activeSessionRepo.activeCalibration.value

        assertEquals(VelocityUnit.METERS_PER_SECOND, settings.velocityUnit)
        assertEquals(MeasurementUnit.INCHES, settings.scaleUnit)
        assertEquals(DistanceUnit.YARDS, settings.distanceUnit)
        assertEquals(TurretIncrement.MOA_QUARTER, settings.turretIncrement)

        assertEquals(VelocityUnit.METERS_PER_SECOND, calibration.velocityUnit)
        assertEquals(MeasurementUnit.INCHES, calibration.unit)
        assertEquals(DistanceUnit.YARDS, calibration.distanceUnit)
        assertEquals(TurretIncrement.MOA_QUARTER, calibration.turretIncrement)
    }

    @Test
    fun `invariant_2_changing_distance_unit_never_alters_target_scale_or_velocity_units`() = runTest {
        // Given Metric defaults across the app
        applyPresetUseCase(MeasurementUnitSystem.METRIC)

        // When mutating ONLY the distance unit to YARDS
        changeDistanceUnitUseCase(DistanceUnit.YARDS)

        // Then: Distance is YARDS, but scale is still CENTIMETERS and velocity is still METERS_PER_SECOND
        val settings = userSettingsRepo.userSettings.first()
        val calibration = activeSessionRepo.activeCalibration.value

        assertEquals(DistanceUnit.YARDS, settings.distanceUnit)
        assertEquals(MeasurementUnit.CENTIMETERS, settings.scaleUnit)
        assertEquals(TurretIncrement.MIL_TENTH, settings.turretIncrement)
        assertEquals(VelocityUnit.METERS_PER_SECOND, settings.velocityUnit)

        assertEquals(DistanceUnit.YARDS, calibration.distanceUnit)
        assertEquals(MeasurementUnit.CENTIMETERS, calibration.unit)
    }

    @Test
    fun `invariant_2_changing_scale_unit_never_alters_distance_or_turret_units`() = runTest {
        // Given Imperial defaults
        applyPresetUseCase(MeasurementUnitSystem.IMPERIAL)

        // When mutating ONLY the scale unit to CENTIMETERS
        changeMeasurementUnitUseCase(MeasurementUnit.CENTIMETERS)

        // Then: Scale is CENTIMETERS, but distance is still YARDS
        val settings = userSettingsRepo.userSettings.first()
        assertEquals(MeasurementUnit.CENTIMETERS, settings.scaleUnit)
        assertEquals(DistanceUnit.YARDS, settings.distanceUnit)
        assertEquals(TurretIncrement.MOA_QUARTER, settings.turretIncrement)
        assertEquals(VelocityUnit.FEET_PER_SECOND, settings.velocityUnit)
    }

    // =========================================================================
    // INVARIANT 3: Preset Atomicity
    // =========================================================================

    @Test
    fun `invariant_3_applying_metric_preset_sets_all_four_dimensions_to_metric`() = runTest {
        applyPresetUseCase(MeasurementUnitSystem.METRIC)

        val settings = userSettingsRepo.userSettings.first()
        val calibration = activeSessionRepo.activeCalibration.value

        assertEquals(MeasurementUnit.CENTIMETERS, settings.scaleUnit)
        assertEquals(DistanceUnit.METERS, settings.distanceUnit)
        assertEquals(TurretIncrement.MIL_TENTH, settings.turretIncrement)
        assertEquals(VelocityUnit.METERS_PER_SECOND, settings.velocityUnit)

        assertEquals(MeasurementUnit.CENTIMETERS, calibration.unit)
        assertEquals(DistanceUnit.METERS, calibration.distanceUnit)
        assertEquals(TurretIncrement.MIL_TENTH, calibration.turretIncrement)
        assertEquals(VelocityUnit.METERS_PER_SECOND, calibration.velocityUnit)
    }

    @Test
    fun `invariant_3_applying_imperial_preset_sets_all_four_dimensions_to_imperial`() = runTest {
        applyPresetUseCase(MeasurementUnitSystem.IMPERIAL)

        val settings = userSettingsRepo.userSettings.first()
        val calibration = activeSessionRepo.activeCalibration.value

        assertEquals(MeasurementUnit.INCHES, settings.scaleUnit)
        assertEquals(DistanceUnit.YARDS, settings.distanceUnit)
        assertEquals(TurretIncrement.MOA_QUARTER, settings.turretIncrement)
        assertEquals(VelocityUnit.FEET_PER_SECOND, settings.velocityUnit)

        assertEquals(MeasurementUnit.INCHES, calibration.unit)
        assertEquals(DistanceUnit.YARDS, calibration.distanceUnit)
        assertEquals(TurretIncrement.MOA_QUARTER, calibration.turretIncrement)
        assertEquals(VelocityUnit.FEET_PER_SECOND, calibration.velocityUnit)
    }

    // =========================================================================
    // INVARIANT 4: Ballistics Table Local Isolation
    // =========================================================================

    @Test
    fun `invariant_4_ballistics_table_unit_toggle_is_strictly_isolated_from_global_state`() = runTest {
        // Given global settings is IMPERIAL
        applyPresetUseCase(MeasurementUnitSystem.IMPERIAL)

        val calculateTrajectoryUseCase = CalculateBallisticTrajectoryUseCase(testDispatcher)
        val ballisticViewModel = BallisticTableViewModel(
            useCases = BallisticUseCases(
                calculateBallisticTrajectory = calculateTrajectoryUseCase,
                observeActiveProfile = ObserveActiveProfileUseCase(targetRepo),
                observeUserSettings = ObserveUserSettingsUseCase(userSettingsRepo),
                observeActiveCalibration = ObserveActiveCalibrationUseCase(activeSessionRepo)
            ),
            savedStateHandle = androidx.lifecycle.SavedStateHandle()
        )

        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            ballisticViewModel.uiState.collect {}
        }
        testDispatcher.scheduler.advanceUntilIdle()

        // When user toggles unit system in the Ballistics Table to METRIC
        ballisticViewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.METRIC))
        testDispatcher.scheduler.advanceUntilIdle()

        // Then: Ballistics Table local state is METRIC
        val tableState = ballisticViewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(MeasurementUnitSystem.METRIC, tableState.params.unitSystem)
        assertTrue(tableState.isMetric)

        // But global UserSettings and ActiveCalibration MUST REMAIN IMPERIAL (no side effects)
        val settings = userSettingsRepo.userSettings.first()
        val calibration = activeSessionRepo.activeCalibration.value

        assertEquals(MeasurementUnitSystem.IMPERIAL, settings.unitSystem)
        assertEquals(MeasurementUnit.INCHES, settings.scaleUnit)
        assertEquals(DistanceUnit.YARDS, settings.distanceUnit)
        assertEquals(VelocityUnit.FEET_PER_SECOND, settings.velocityUnit)

        assertEquals(MeasurementUnit.INCHES, calibration.unit)
        assertEquals(DistanceUnit.YARDS, calibration.distanceUnit)
        assertEquals(VelocityUnit.FEET_PER_SECOND, calibration.velocityUnit)
    }

    // =========================================================================
    // INVARIANT 5: Profile Selection Synchronization
    // =========================================================================

    @Test
    fun `invariant_5_selecting_profile_synchronizes_exact_hybrid_preferences_to_all_repos`() = runTest {
        // Given an existing hybrid profile: Metric distance/scale, but Imperial MOA turret and FPS velocity
        val hybridProfile = createSampleProfile(
            scaleUnit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            turret = TurretIncrement.MOA_QUARTER,
            velocity = VelocityUnit.FEET_PER_SECOND
        )
        targetRepo.saveShootingProfile(hybridProfile)

        // When selecting this profile as active
        selectActiveProfileUseCase(hybridProfile)

        // Then: Both UserSettings and ActiveCalibration adopt this exact hybrid configuration
        val settings = userSettingsRepo.userSettings.first()
        val calibration = activeSessionRepo.activeCalibration.value
        val activeProf = targetRepo.activeProfile.value

        assertEquals(MeasurementUnit.CENTIMETERS, settings.scaleUnit)
        assertEquals(DistanceUnit.METERS, settings.distanceUnit)
        assertEquals(TurretIncrement.MOA_QUARTER, settings.turretIncrement)
        assertEquals(VelocityUnit.FEET_PER_SECOND, settings.velocityUnit)

        assertEquals(MeasurementUnit.CENTIMETERS, calibration.unit)
        assertEquals(DistanceUnit.METERS, calibration.distanceUnit)
        assertEquals(TurretIncrement.MOA_QUARTER, calibration.turretIncrement)
        assertEquals(VelocityUnit.FEET_PER_SECOND, calibration.velocityUnit)

        assertEquals("profile-test-1", activeProf?.id)
    }

    // Helper functions & test doubles
    private fun createSampleProfile(
        scaleUnit: MeasurementUnit,
        distanceUnit: DistanceUnit,
        turret: TurretIncrement,
        velocity: VelocityUnit
    ): ShootingProfile {
        return ShootingProfile(
            id = "profile-test-1",
            title = "Custom Invariant Test Profile",
            distanceYards = 100f,
            caliberName = CaliberPreset.CAL_223_REM.name,
            unitSymbol = scaleUnit.symbol,
            turretIncrementName = turret.name,
            rifleName = "AR-15 Precision",
            bulletGrain = "77",
            velocityFps = "2750",
            gunTypeName = GunTypePreset.AR15.name,
            riserHeightInches = 1.2f,
            zeroDistanceYards = 100f,
            ballisticCoefficient = 0.372f,
            distanceUnitName = distanceUnit.name,
            velocityUnitName = velocity.name,
            notes = "Invariant test notes",
            isActive = true
        )
    }

    private class FakeUserSettingsRepo : UserSettingsRepository {
        private val _settings = MutableStateFlow(UserSettings())
        override val userSettings: Flow<UserSettings> = _settings.asStateFlow()

        override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
            _settings.value = transform(_settings.value)
        }

        override suspend fun resetToDefaults() {
            _settings.value = UserSettings()
        }
    }

    private class FakeTargetRepo : TargetRepository {
        private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
        override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile.asStateFlow()

        private val profiles = mutableListOf<ShootingProfile>()

        override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
            _activeProfile.value = profile
        }

        override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(profiles)

        override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
            profiles.removeAll { it.id == profile.id }
            profiles.add(profile)
            if (_activeProfile.value?.id == profile.id || profile.isActive) {
                _activeProfile.value = profile
            }
            return Result.Success(Unit)
        }

        override suspend fun saveTargetSession(
            calibration: TargetCalibration,
            activeResult: ShotGroupResult?,
            groups: List<ShotGroup>
        ): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)

        override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
            profiles.removeAll { it.id == id }
            if (_activeProfile.value?.id == id) {
                _activeProfile.value = null
            }
            return Result.Success(Unit)
        }
    }
}
