package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.usecase.CleanUpTempImageUseCase
import com.eli.ballisticspec.domain.usecase.GetProfileByIdUseCase
import com.eli.ballisticspec.domain.usecase.SaveFavoriteProfileUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeTargetRepository : TargetRepository {
    var saveWrites = 0; var activationWrites = 0
    val items = mutableListOf<ShootingProfile>(); fun addSync(p: ShootingProfile) { items.add(p); flow.value = items.toList() }
    private val flow = MutableStateFlow<List<ShootingProfile>>(emptyList())
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: Flow<ShootingProfile?> = _activeProfile

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        activationWrites++
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flow

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        saveWrites++
        items.removeAll { it.id == profile.id }
        items.add(profile)
        flow.value = items.toList()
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
        items.removeAll { it.id == id }
        flow.value = items.toList()
        if (_activeProfile.value?.id == id) {
            _activeProfile.value = null
        }
        return Result.Success(Unit)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class AddEditProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeTargetRepository
    private lateinit var activeSessionRepository: com.eli.ballisticspec.domain.repository.ActiveSessionRepository
    private lateinit var saveFavoriteProfileUseCase: SaveFavoriteProfileUseCase
    private lateinit var viewModel: AddEditProfileViewModel
    private lateinit var profileUseCases: AddEditProfileUseCases
    private lateinit var savedHandle: androidx.lifecycle.SavedStateHandle

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeTargetRepository()
        activeSessionRepository = com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository()
        val fakeUserSettingsRepo = object : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
            private val flow = MutableStateFlow(com.eli.ballisticspec.core.model.UserSettings())
            override val userSettings: Flow<com.eli.ballisticspec.core.model.UserSettings> = flow
            override suspend fun updateSettings(transform: (com.eli.ballisticspec.core.model.UserSettings) -> com.eli.ballisticspec.core.model.UserSettings) {
                flow.value = transform(flow.value)
            }
            override suspend fun resetToDefaults() {
                flow.value = com.eli.ballisticspec.core.model.UserSettings()
            }
        }
        val selectActiveProfileUseCase = com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase(repository, fakeUserSettingsRepo, activeSessionRepository)
        val validateUseCase = com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase()
        saveFavoriteProfileUseCase = SaveFavoriteProfileUseCase(repository, selectActiveProfileUseCase, validateUseCase)
        val observeActiveCalibration = com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase(activeSessionRepository)
        val observeUserSettings = com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase(fakeUserSettingsRepo)
        profileUseCases = AddEditProfileUseCases(
                saveFavoriteProfile = saveFavoriteProfileUseCase,
                validateProfileInput = validateUseCase,
                getProfileById = GetProfileByIdUseCase(repository),
                cleanUpTempImage = CleanUpTempImageUseCase(com.eli.ballisticspec.data.repository.AndroidImageFileRepository(androidx.test.core.app.ApplicationProvider.getApplicationContext(), testDispatcher)),
                observeActiveCalibration = observeActiveCalibration,
                observeUserSettings = observeUserSettings
        )
        savedHandle = androidx.lifecycle.SavedStateHandle()
        viewModel = AddEditProfileViewModel(profileUseCases, savedHandle)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initWithProfile populates state correctly from editing profile`() {
        val sampleProfile = ShootingProfile(
            id = "profile_123",
            title = "Custom AR-15",
            distanceYards = 200f,
            caliberName = ".223 Remington",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Custom AR-15",
            bulletGrain = "55",
            velocityFps = "3250",
            gunTypeName = "AR15_FLAT_TOP",
            riserHeightInches = 0.36f,
            zeroDistanceYards = 100f,
            ballisticCoefficient = 0.243f,
            notes = "Test notes",
            imageUri = "file:///test/image.jpg",
            isActive = true,
            timestampEpochMillis = 1000L
        )

        repository.items.add(sampleProfile)
        repository.addSync(sampleProfile)
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(sampleProfile.id))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("profile_123", state.id)
        assertTrue(state.isEditing)
        assertEquals("Custom AR-15", state.profileTitle)
        assertEquals("55", state.bulletGrain)
        assertEquals("3250", state.velocityValue)
        assertEquals("Test notes", state.notes)
        assertFalse(state.isModified)
    }

    @Test
    fun `onTitleChanged updates title and sets isModified to true`() {
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Range Rifle"))
        val state = viewModel.uiState.value

        assertEquals("Range Rifle", state.profileTitle)
        assertTrue(state.isModified)
        assertNull(state.nameErrorResId)
    }

    @Test
    fun `onVelocityUnitToggled converts velocity value between fps and mps`() {
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged("3000"))
        viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(true))

        val mpsState = viewModel.uiState.value
        assertTrue(mpsState.isVelocityMps)
        // 3000 fps â‰ˆ 914 m/s
        assertEquals("914", mpsState.velocityValue)
        assertNull(mpsState.velocityErrorResId)

        viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(false))
        val fpsState = viewModel.uiState.value
        assertFalse(fpsState.isVelocityMps)
        // 914 m/s â‰ˆ 3000 fps (rounded to nearest 10)
        assertEquals("3000", fpsState.velocityValue)
        assertNull(fpsState.velocityErrorResId)
    }

    @Test
    fun `onAmmoPresetSelected auto fills caliber velocity BC and grain`() {
        val preset = AmmoTrajectoryPreset.NATO_556_M193
        viewModel.onAction(AddEditProfileUiAction.AmmoPresetSelected(preset))

        val state = viewModel.uiState.value
        assertEquals(CaliberPreset.CAL_223_REM, state.selectedCaliber)
        assertEquals(kotlin.math.round(preset.defaultMuzzleVelocityFps).toInt().toString(), state.velocityValue)
        assertEquals("0.243", state.ballisticCoefficient)
        assertEquals("55", state.bulletGrain)
        assertTrue(state.isModified)
    }

    @Test
    fun `editing velocity resets selectedAmmoPreset to custom load spec`() {
        val preset = AmmoTrajectoryPreset.NATO_556_M193
        viewModel.onAction(AddEditProfileUiAction.AmmoPresetSelected(preset))
        assertEquals(preset, viewModel.uiState.value.selectedAmmoPreset)

        viewModel.onAction(AddEditProfileUiAction.VelocityChanged("3100"))
        assertNull(viewModel.uiState.value.selectedAmmoPreset)
    }

    @Test
    fun `onDistanceUnitChanged changes distance unit while preserving nominal distance value`() {
        viewModel.onAction(AddEditProfileUiAction.DistanceChanged("100"))
        viewModel.onAction(AddEditProfileUiAction.DistanceUnitChanged(DistanceUnit.METERS))

        val metersState = viewModel.uiState.value
        assertEquals(DistanceUnit.METERS, metersState.selectedDistanceUnit)
        assertEquals("100", metersState.distanceValue)

        viewModel.onAction(AddEditProfileUiAction.DistanceUnitChanged(DistanceUnit.YARDS))
        val yardsState = viewModel.uiState.value
        assertEquals(DistanceUnit.YARDS, yardsState.selectedDistanceUnit)
        assertEquals("100", yardsState.distanceValue)
    }

    @Test
    fun `live textfield validation sets error res id immediately`() {
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("My Rifle"))
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged("99999")) // Out of range

        val state = viewModel.uiState.value
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_velocity, state.velocityErrorResId)
        assertFalse(state.isSaveEnabled)
    }

    @Test
    fun `saveProfile with invalid grain sets grainErrorResId`() = runTest {
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Test Rifle"))
        viewModel.onAction(AddEditProfileUiAction.GrainChanged("5000")) // Out of 1..1000 range

        val state = viewModel.uiState.value
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_grain, state.grainErrorResId)
        assertFalse(state.isSaveEnabled)
    }

    @Test
    fun `saveProfile when successful sets saveSuccess state and saves entity`() = runTest {
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("My Rifle"))
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, repository.items.size)
        assertEquals("My Rifle", repository.items[0].title)
        assertFalse(viewModel.uiState.value.isModified)
        assertTrue(viewModel.uiState.value.saveSuccess)

        viewModel.onAction(AddEditProfileUiAction.SaveSuccessConsumed)
        assertFalse(viewModel.uiState.value.saveSuccess)
    }

    @Test
    fun `onNotesChanged truncates notes to 300 characters max`() {
        val longNotes = "A".repeat(350)
        viewModel.onAction(AddEditProfileUiAction.NotesChanged(longNotes))

        val state = viewModel.uiState.value
        assertEquals(300, state.notes.length)
        assertEquals("A".repeat(300), state.notes)
        assertNull(state.notesErrorResId)
    }

    @Test
    fun `initWithProfile with notes exceeding 300 characters sets notesErrorResId and disables save`() {
        val sampleProfile = ShootingProfile(
            id = "profile_long_notes",
            title = "Long Notes Rifle",
            distanceYards = 100f,
            caliberName = ".223 Remington",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Long Notes Rifle",
            bulletGrain = "55",
            velocityFps = "3000",
            gunTypeName = "AR15_FLAT_TOP",
            riserHeightInches = 0f,
            zeroDistanceYards = 100f,
            ballisticCoefficient = 0.243f,
            notes = "B".repeat(350),
            imageUri = null,
            isActive = false,
            timestampEpochMillis = 1000L
        )

        repository.items.add(sampleProfile)
        repository.addSync(sampleProfile)
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(sampleProfile.id))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(350, state.notes.length)
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_notes_too_long, state.notesErrorResId)
        assertFalse(state.isSaveEnabled)
    }

    @Test
    fun `showSectionInfo and dismissSectionInfo update activeSectionInfo state`() {
        assertNull(viewModel.uiState.value.activeSectionInfo)

        viewModel.onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.OPTICS_MOUNTING))
        assertEquals(ProfileSectionInfo.OPTICS_MOUNTING, viewModel.uiState.value.activeSectionInfo)

        viewModel.onAction(AddEditProfileUiAction.DismissSectionInfo)
        assertNull(viewModel.uiState.value.activeSectionInfo)
    }

    @Test
    fun `initWithProfile pre-fills velocity and ammo preset when adding new profile from target calibration with empty metadata`() {
        val calibration = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            gunType = com.eli.ballisticspec.core.model.GunTypePreset.AR15,
            caliber = CaliberPreset.CAL_223_REM,
            metadata = com.eli.ballisticspec.core.model.TargetMetadata(
                rifleName = "",
                bulletGrain = "",
                velocityFps = ""
            )
        )
        activeSessionRepository.updateCalibration(calibration)

        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isEditing)
        assertEquals(AmmoTrajectoryPreset.NATO_556_M855, state.selectedAmmoPreset)
        assertEquals("62", state.bulletGrain)
        assertEquals("0.304", state.ballisticCoefficient)
        assertEquals(kotlin.math.round(AmmoTrajectoryPreset.NATO_556_M855.defaultMuzzleVelocityFps).toInt().toString(), state.velocityValue)
        assertNull(state.velocityErrorResId)
    }

    @Test
    fun `initWithProfile pre-fills AR10 gun type when changed on target screen`() {
        val calibrationAR10 = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            gunType = com.eli.ballisticspec.core.model.GunTypePreset.AR10,
            caliber = CaliberPreset.CAL_308_WIN,
            turretIncrement = com.eli.ballisticspec.core.model.TurretIncrement.MOA_QUARTER,
            metadata = com.eli.ballisticspec.core.model.TargetMetadata()
        )
        activeSessionRepository.updateCalibration(calibrationAR10)

        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(com.eli.ballisticspec.core.model.GunTypePreset.AR10, state.selectedGunType)
        assertEquals(CaliberPreset.CAL_308_WIN, state.selectedCaliber)
        assertEquals(com.eli.ballisticspec.core.model.TurretIncrement.MOA_QUARTER, state.selectedTurret)
        assertEquals(AmmoTrajectoryPreset.WIN_308_M118LR, state.selectedAmmoPreset)
        assertEquals("175", state.bulletGrain)
        assertEquals("0.496", state.ballisticCoefficient)
    }

    @Test
    fun `onCaliberSelected updates ammo preset velocity BC and grain to match selected caliber`() {
        viewModel.onAction(AddEditProfileUiAction.CaliberSelected(CaliberPreset.CAL_308_WIN))
        val state = viewModel.uiState.value

        assertEquals(CaliberPreset.CAL_308_WIN, state.selectedCaliber)
        assertEquals(AmmoTrajectoryPreset.WIN_308_M118LR, state.selectedAmmoPreset)
        assertEquals("175", state.bulletGrain)
        assertEquals("0.496", state.ballisticCoefficient)
        assertEquals(kotlin.math.round(AmmoTrajectoryPreset.WIN_308_M118LR.defaultMuzzleVelocityFps).toInt().toString(), state.velocityValue)
        assertNull(state.velocityErrorResId)
    }

    @Test
    fun `toggleMetricSystem toggles system and converts velocity value`() {
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged("1000"))
        viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem)

        val metricState = viewModel.uiState.value
        assertTrue(metricState.isMetric)
        assertTrue(metricState.isVelocityMps)
        // 1000 fps â‰ˆ 305 m/s
        assertEquals("305", metricState.velocityValue)
        assertNull(metricState.velocityErrorResId)

        viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem)
        val imperialState = viewModel.uiState.value
        assertFalse(imperialState.isMetric)
        assertFalse(imperialState.isVelocityMps)
        // 305 m/s â‰ˆ 1000 fps (rounded to nearest 10)
        assertEquals("1000", imperialState.velocityValue)
        assertNull(imperialState.velocityErrorResId)
    }

    @Test
    fun `switching from editing profile to adding profile opens fresh empty form`() {
        val sampleProfile = ShootingProfile(
            id = "profile_existing",
            title = "Existing Hunting Rifle",
            distanceYards = 300f,
            caliberName = ".308 Winchester",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Existing Hunting Rifle",
            bulletGrain = "175",
            velocityFps = "2600",
            gunTypeName = "BOLT_ACTION",
            riserHeightInches = 0.0f,
            zeroDistanceYards = 200f,
            ballisticCoefficient = 0.496f,
            notes = "Hunting load",
            imageUri = null,
            isActive = true,
            timestampEpochMillis = 1000L
        )
        repository.items.add(sampleProfile)
        repository.addSync(sampleProfile)

        // 1. First open in Edit mode
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile("profile_existing"))
        testDispatcher.scheduler.advanceUntilIdle()

        var state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertEquals("profile_existing", state.id)
        assertEquals("Existing Hunting Rifle", state.profileTitle)

        // 2. Now open in Add mode (profileId = null)
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testDispatcher.scheduler.advanceUntilIdle()

        state = viewModel.uiState.value
        assertFalse(state.isEditing)
        assertNull(state.id)
        assertEquals("", state.profileTitle)
        assertEquals(AmmoTrajectoryPreset.NATO_556_M855, state.selectedAmmoPreset)
        assertEquals("62", state.bulletGrain)
        assertEquals("0.304", state.ballisticCoefficient)
        assertFalse(state.isModified)
    }

    @Test
    fun `initWithProfile with null profileId pre-fills form from ActiveSessionRepository`() {
        val customCalibration = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            gunType = com.eli.ballisticspec.core.model.GunTypePreset.AR10,
            caliber = com.eli.ballisticspec.core.model.CaliberPreset.CAL_308_WIN,
            turretIncrement = com.eli.ballisticspec.core.model.TurretIncrement.MOA_QUARTER,
            riserHeightInches = 0.5f,
            distanceValue = 250f,
            zeroDistanceValue = 200f,
            distanceUnit = DistanceUnit.YARDS,
            metadata = com.eli.ballisticspec.core.model.TargetMetadata(
                rifleName = "Range AR-10",
                bulletGrain = "175",
                velocityFps = "2600",
                ballisticCoefficient = 0.496f,
                weatherNotes = "Sunny range session"
            )
        )
        activeSessionRepository.updateCalibration(customCalibration)

        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isEditing)
        assertNull(state.id)
        assertEquals(com.eli.ballisticspec.core.model.GunTypePreset.AR10, state.selectedGunType)
        assertEquals(com.eli.ballisticspec.core.model.CaliberPreset.CAL_308_WIN, state.selectedCaliber)
        assertEquals(com.eli.ballisticspec.core.model.TurretIncrement.MOA_QUARTER, state.selectedTurret)
        assertEquals(0.5f, state.selectedRiser.heightInches, 0.01f)
        assertEquals("250", state.distanceValue)
        assertEquals("200", state.zeroDistanceValue)
        assertEquals("175", state.bulletGrain)
        assertEquals("2600", state.velocityValue)
        assertEquals("0.496", state.ballisticCoefficient)
        assertEquals("Sunny range session", state.notes)
    }

    @Test
    fun `ResetForm resets all state to default empty form`() {
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Dirty Title"))
        assertTrue(viewModel.uiState.value.isModified)

        viewModel.onAction(AddEditProfileUiAction.ResetForm)
        val state = viewModel.uiState.value

        assertEquals("", state.profileTitle)
        assertFalse(state.isModified)
        assertFalse(state.isEditing)
        assertNull(state.id)
    }

    @Test
    fun `process death restoration reconstructs form draft accurately`() {
        val handle = androidx.lifecycle.SavedStateHandle()
        val draft = ProfileFormDraft(
            profileId = "profile_123",
            profileTitle = "Restored Precision",
            gunTypeName = com.eli.ballisticspec.core.model.GunTypePreset.AR15.name,
            caliberName = CaliberPreset.CAL_223_REM.name,
            bulletGrain = "77",
            velocityValue = "2750",
            ballisticCoefficient = "0.372",
            isModified = true
        )
        handle["profile_form_draft"] = com.eli.ballisticspec.core.ui.savedStateJson.encodeToString(draft)

        val validateUseCase = com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase()
        val fakeUserSettingsRepo = object : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
            private val flow = MutableStateFlow(com.eli.ballisticspec.core.model.UserSettings())
            override val userSettings: Flow<com.eli.ballisticspec.core.model.UserSettings> = flow
            override suspend fun updateSettings(transform: (com.eli.ballisticspec.core.model.UserSettings) -> com.eli.ballisticspec.core.model.UserSettings) {
                flow.value = transform(flow.value)
            }
            override suspend fun resetToDefaults() {
                flow.value = com.eli.ballisticspec.core.model.UserSettings()
            }
        }
        val restoredVm = AddEditProfileViewModel(
            useCases = AddEditProfileUseCases(
                saveFavoriteProfile = saveFavoriteProfileUseCase,
                validateProfileInput = validateUseCase,
                getProfileById = GetProfileByIdUseCase(repository),
                cleanUpTempImage = CleanUpTempImageUseCase(com.eli.ballisticspec.data.repository.AndroidImageFileRepository(androidx.test.core.app.ApplicationProvider.getApplicationContext(), testDispatcher)),
                observeActiveCalibration = com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase(activeSessionRepository),
                observeUserSettings = com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase(fakeUserSettingsRepo)
            ),
            savedStateHandle = handle
        )

        restoredVm.onAction(AddEditProfileUiAction.InitWithProfile("profile_123"))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = restoredVm.uiState.value
        assertEquals("Restored Precision", state.profileTitle)
        assertEquals("77", state.bulletGrain)
        assertEquals("2750", state.velocityValue)
        assertEquals("0.372", state.ballisticCoefficient)
        assertTrue(state.isModified)
    }

    @Test
    fun `DiscardDraft clears modified state and resets form`() {
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Unsaved Work"))
        assertTrue(viewModel.uiState.value.isModified)

        viewModel.onAction(AddEditProfileUiAction.DiscardDraft)
        val state = viewModel.uiState.value

        assertEquals("", state.profileTitle)
        assertFalse(state.isModified)
    }

    @Test
    fun `zeroing parameters validation updates error state and controls isSaveEnabled`() {
        // Form with valid basic fields
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Valid Profile"))
        viewModel.onAction(AddEditProfileUiAction.GrainChanged("168"))
        viewModel.onAction(AddEditProfileUiAction.BcChanged("0.450"))
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged("2650"))
        viewModel.onAction(AddEditProfileUiAction.DistanceChanged("100"))
        viewModel.onAction(AddEditProfileUiAction.ZeroDistanceChanged("100"))

        assertTrue(viewModel.uiState.value.isSaveEnabled)

        // Set invalid temperature (< -50)
        viewModel.onAction(AddEditProfileUiAction.ZeroTempChanged("-60"))
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_zero_temperature, viewModel.uiState.value.zeroTemperatureErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)

        // Fix temperature
        viewModel.onAction(AddEditProfileUiAction.ZeroTempChanged("20"))
        assertNull(viewModel.uiState.value.zeroTemperatureErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)

        // Set invalid pressure (< 300)
        viewModel.onAction(AddEditProfileUiAction.ZeroPressureChanged("200"))
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_zero_pressure, viewModel.uiState.value.zeroPressureErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)

        // Fix pressure
        viewModel.onAction(AddEditProfileUiAction.ZeroPressureChanged("1013.25"))
        assertNull(viewModel.uiState.value.zeroPressureErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)

        // Set invalid humidity (> 100)
        viewModel.onAction(AddEditProfileUiAction.ZeroHumidityChanged("150"))
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_zero_humidity, viewModel.uiState.value.zeroHumidityErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)

        // Fix humidity
        viewModel.onAction(AddEditProfileUiAction.ZeroHumidityChanged("50"))
        assertNull(viewModel.uiState.value.zeroHumidityErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)
    }

    @Test
    fun `initWithProfile on new profile initializes with optimal gyroscopic stability`() = runTest {
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CaliberPreset.CAL_223_REM, state.selectedCaliber)
        assertEquals("8.0", state.barrelTwistInches)
        assertEquals("0.85", state.bulletLengthInches)
        assertEquals(com.eli.ballisticspec.core.model.StabilityClassification.OPTIMAL, state.stabilityClassification)
        assertTrue("Sg should be >= 1.50 for optimal stability, got ${state.stabilityFactor}", (state.stabilityFactor ?: 0f) >= 1.50f)
    }

    @Test
    fun `selecting caliber updates twist length and recalculates stability`() = runTest {
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(AddEditProfileUiAction.CaliberSelected(CaliberPreset.CAL_308_WIN))
        val state = viewModel.uiState.value

        assertEquals(CaliberPreset.CAL_308_WIN, state.selectedCaliber)
        assertEquals(CaliberPreset.CAL_308_WIN.defaultTwistInches.toString(), state.barrelTwistInches)
        assertEquals(CaliberPreset.CAL_308_WIN.defaultBulletLengthInches.toString(), state.bulletLengthInches)
        assertEquals(com.eli.ballisticspec.core.model.StabilityClassification.OPTIMAL, state.stabilityClassification)
    }

    @Test
    fun `selecting ammo preset updates twist length and recalculates stability`() = runTest {
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(AddEditProfileUiAction.AmmoPresetSelected(AmmoTrajectoryPreset.WIN_308_M118LR))
        val state = viewModel.uiState.value

        assertEquals(CaliberPreset.CAL_308_WIN, state.selectedCaliber)
        assertEquals(CaliberPreset.CAL_308_WIN.defaultTwistInches.toString(), state.barrelTwistInches)
        assertEquals(CaliberPreset.CAL_308_WIN.defaultBulletLengthInches.toString(), state.bulletLengthInches)
        assertEquals(com.eli.ballisticspec.core.model.StabilityClassification.OPTIMAL, state.stabilityClassification)
    }

    @Test
    fun `changing grain or velocity updates stability factor`() = runTest {
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testDispatcher.scheduler.advanceUntilIdle()

        val initialSg = viewModel.uiState.value.stabilityFactor

        viewModel.onAction(AddEditProfileUiAction.GrainChanged("77.0"))
        val updatedSg = viewModel.uiState.value.stabilityFactor

        assertTrue(updatedSg != null && initialSg != null && updatedSg != initialSg)

        viewModel.onAction(AddEditProfileUiAction.VelocityChanged("3400"))
        val higherVelocitySg = viewModel.uiState.value.stabilityFactor
        assertTrue(higherVelocitySg != null && higherVelocitySg != updatedSg)
    }

    @Test
    fun `sniper precision and zeroing validation updates error states and controls isSaveEnabled`() {
        // Form with valid basic fields
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Valid Profile"))
        viewModel.onAction(AddEditProfileUiAction.GrainChanged("168"))
        viewModel.onAction(AddEditProfileUiAction.BcChanged("0.450"))
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged("2650"))
        viewModel.onAction(AddEditProfileUiAction.DistanceChanged("100"))
        viewModel.onAction(AddEditProfileUiAction.ZeroDistanceChanged("100"))

        assertTrue(viewModel.uiState.value.isSaveEnabled)

        // Invalid barrel twist (< 5.0)
        viewModel.onAction(AddEditProfileUiAction.BarrelTwistChanged("3.0"))
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_barrel_twist, viewModel.uiState.value.barrelTwistErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)

        // Fix barrel twist
        viewModel.onAction(AddEditProfileUiAction.BarrelTwistChanged("8.0"))
        assertNull(viewModel.uiState.value.barrelTwistErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)

        // Invalid bullet length (< 0.20)
        viewModel.onAction(AddEditProfileUiAction.BulletLengthChanged("0.10"))
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_bullet_length, viewModel.uiState.value.bulletLengthErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)

        // Fix bullet length
        viewModel.onAction(AddEditProfileUiAction.BulletLengthChanged("0.85"))
        assertNull(viewModel.uiState.value.bulletLengthErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)

        // Invalid SSF elevation (< 0.5000)
        viewModel.onAction(AddEditProfileUiAction.SsfElevationChanged("0.2000"))
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_ssf_elevation, viewModel.uiState.value.ssfElevationErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)

        // Fix SSF elevation
        viewModel.onAction(AddEditProfileUiAction.SsfElevationChanged("1.0000"))
        assertNull(viewModel.uiState.value.ssfElevationErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)

        // Invalid SSF windage (> 1.5000)
        viewModel.onAction(AddEditProfileUiAction.SsfWindageChanged("1.8000"))
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_ssf_windage, viewModel.uiState.value.ssfWindageErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)

        // Fix SSF windage
        viewModel.onAction(AddEditProfileUiAction.SsfWindageChanged("1.0000"))
        assertNull(viewModel.uiState.value.ssfWindageErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)

        // Invalid zero height (> 100.0)
        viewModel.onAction(AddEditProfileUiAction.ZeroHeightChanged("120.0"))
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_zero_height, viewModel.uiState.value.zeroHeightErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)

        // Fix zero height
        viewModel.onAction(AddEditProfileUiAction.ZeroHeightChanged("0.0"))
        assertNull(viewModel.uiState.value.zeroHeightErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)

        // Invalid zero offset (> 100.0)
        viewModel.onAction(AddEditProfileUiAction.ZeroOffsetChanged("120.0"))
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_zero_offset, viewModel.uiState.value.zeroOffsetErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)

        // Fix zero offset
        viewModel.onAction(AddEditProfileUiAction.ZeroOffsetChanged("0.0"))
        assertNull(viewModel.uiState.value.zeroOffsetErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)
    }

    private fun latitudeProfile() = ShootingProfile("latitude", "Latitude Rifle", 100f,
        "CAL_308_WIN", "INCHES", "MOA_QUARTER", "Latitude Rifle", "168", "2800",
        zeroLatitudeDegrees = 42.5f)
    @Test fun metricVelocitySaveRetainsRawValueUnitAndCanonicalCalibration() = runTest {
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Metric Rifle"))
        viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(true))
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged("800"))
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        val saved = repository.items.single()
        assertEquals("800", saved.velocityFps)
        assertEquals(com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND.name, saved.velocityUnitName)
        assertEquals("800", activeSessionRepository.activeCalibration.value.metadata.velocityFps)
        assertEquals(com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND,
            activeSessionRepository.activeCalibration.value.velocityUnit)
    }
    @Test fun editingUneditableZeroLatitudeSurvivesSave() = runTest {
        val p = latitudeProfile(); repository.addSync(p)
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(p.id))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("42.5", viewModel.uiState.value.zeroLatitudeDegrees)
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Edited Latitude"))
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(42.5f, repository.items.single().zeroLatitudeDegrees, 0f)
    }
    @Test fun restoredDraftReloadsUneditableLatitudeFromExistingProfile() = runTest {
        val p = latitudeProfile(); repository.addSync(p)
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(p.id))
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Unsaved draft title"))
        assertTrue(savedHandle.contains("profile_form_draft"))
        val restored = AddEditProfileViewModel(profileUseCases, savedHandle)
        restored.onAction(AddEditProfileUiAction.InitWithProfile(p.id))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Unsaved draft title", restored.uiState.value.profileTitle)
        assertEquals("42.5", restored.uiState.value.zeroLatitudeDegrees)
        restored.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(42.5f, repository.items.single().zeroLatitudeDegrees, 0f)
    }

    private fun complexZeroProfile() = latitudeProfile().copy(id = "complex-zero", title = "Complex Zero Rifle",
        zeroingLevelName = "COMPLEX", zeroTemperatureCelsius = 30f, zeroPressureHpa = 850f,
        zeroRelativeHumidityPercent = 75f, zeroPowderTempCelsius = 25f,
        zeroLookAngleDegrees = -12.5f, zeroAzimuthDegrees = 123.4f,
        zeroCrosswindMps = -4.5f, zeroOffsetElevationMeters = .1234f, zeroOffsetWindageMeters = -.2345f)
    private fun initComplex(p: ShootingProfile = complexZeroProfile()): ShootingProfile {
        repository.addSync(p)
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(p.id))
        testDispatcher.scheduler.advanceUntilIdle()
        return p
    }
    private fun assertComplexState(state: AddEditProfileUiState) {
        assertEquals(com.eli.ballisticspec.core.model.ZeroingLevel.COMPLEX, state.zeroingLevel)
        assertEquals("30.0", state.zeroTemperatureCelsius)
        assertEquals("850.0", state.zeroPressureHpa)
        assertEquals("75.0", state.zeroRelativeHumidityPercent)
        assertEquals("25.0", state.zeroPowderTempCelsius)
        assertEquals("-12.5", state.zeroLookAngleDegrees)
        assertEquals("123.4", state.zeroAzimuthDegrees)
        assertEquals("-4.5", state.zeroCrosswindMps)
        assertEquals(12.34f, state.zeroOffsetElevationCm.toFloat(), .0001f)
        assertEquals(-23.45f, state.zeroOffsetWindageCm.toFloat(), .0001f)
        assertEquals("42.5", state.zeroLatitudeDegrees)
    }
    private fun assertComplexStored(p: ShootingProfile) {
        assertEquals("COMPLEX", p.zeroingLevelName)
        assertEquals(30f, p.zeroTemperatureCelsius, 0f)
        assertEquals(850f, p.zeroPressureHpa, 0f)
        assertEquals(75f, p.zeroRelativeHumidityPercent, 0f)
        assertEquals(25f, p.zeroPowderTempCelsius, 0f)
        assertEquals(-12.5f, p.zeroLookAngleDegrees, 0f)
        assertEquals(123.4f, p.zeroAzimuthDegrees, 0f)
        assertEquals(-4.5f, p.zeroCrosswindMps, 0f)
        assertEquals(.1234f, p.zeroOffsetElevationMeters, .000001f)
        assertEquals(-.2345f, p.zeroOffsetWindageMeters, .000001f)
        assertEquals(42.5f, p.zeroLatitudeDegrees, 0f)
    }
    @Test fun editInitializesStoredZeroLevel() { initComplex(); assertEquals(com.eli.ballisticspec.core.model.ZeroingLevel.COMPLEX, viewModel.uiState.value.zeroingLevel) }
    @Test fun zeroLevelDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroingLevelChanged(com.eli.ballisticspec.core.model.ZeroingLevel.SIMPLE))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroingLevelChanged(com.eli.ballisticspec.core.model.ZeroingLevel.COMPLEX))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun editInitializesStoredZeroTemperature() { initComplex(); assertEquals("30.0", viewModel.uiState.value.zeroTemperatureCelsius) }
    @Test fun zeroTemperatureDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroTempChanged("31.0"))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroTempChanged(original.zeroTemperatureCelsius))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun editInitializesStoredZeroPressure() { initComplex(); assertEquals("850.0", viewModel.uiState.value.zeroPressureHpa) }
    @Test fun zeroPressureDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroPressureChanged("851.0"))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroPressureChanged(original.zeroPressureHpa))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun editInitializesStoredZeroHumidity() { initComplex(); assertEquals("75.0", viewModel.uiState.value.zeroRelativeHumidityPercent) }
    @Test fun zeroHumidityDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroHumidityChanged("76.0"))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroHumidityChanged(original.zeroRelativeHumidityPercent))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun editInitializesStoredZeroPowderTemperature() { initComplex(); assertEquals("25.0", viewModel.uiState.value.zeroPowderTempCelsius) }
    @Test fun zeroPowderTemperatureDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroPowderTempChanged("26.0"))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroPowderTempChanged(original.zeroPowderTempCelsius))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun editInitializesStoredZeroLookAngle() { initComplex(); assertEquals("-12.5", viewModel.uiState.value.zeroLookAngleDegrees) }
    @Test fun zeroLookAngleDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroLookAngleChanged("-11.5"))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroLookAngleChanged(original.zeroLookAngleDegrees))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun editInitializesStoredZeroAzimuth() { initComplex(); assertEquals("123.4", viewModel.uiState.value.zeroAzimuthDegrees) }
    @Test fun zeroAzimuthDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroAzimuthChanged("124.4"))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroAzimuthChanged(original.zeroAzimuthDegrees))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun editInitializesStoredZeroCrosswind() { initComplex(); assertEquals("-4.5", viewModel.uiState.value.zeroCrosswindMps) }
    @Test fun zeroCrosswindDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroCrosswindChanged("-3.5"))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroCrosswindChanged(original.zeroCrosswindMps))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun editInitializesStoredZeroElevationOffset() { initComplex(); assertEquals(12.34f, viewModel.uiState.value.zeroOffsetElevationCm.toFloat(), .0001f) }
    @Test fun zeroElevationOffsetDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroOffsetElevationChanged("13.34"))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroOffsetElevationChanged(original.zeroOffsetElevationCm))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun editInitializesStoredZeroWindageOffset() { initComplex(); assertEquals(-23.45f, viewModel.uiState.value.zeroOffsetWindageCm.toFloat(), .0001f) }
    @Test fun zeroWindageOffsetDirtyStateCanReverseToStoredBaseline() {
        initComplex(); val original = viewModel.uiState.value
        assertFalse(original.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroOffsetWindageChanged("-22.45"))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroOffsetWindageChanged(original.zeroOffsetWindageCm))
        assertFalse(viewModel.uiState.value.isModified)
    }

    @Test fun titleOnlySaveAndRecreatedEditRetainAllStoredComplexZeroFields() = runTest {
        val p = initComplex()
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Title-only edit"))
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(repository.saveWrites > 0)
        assertComplexStored(repository.items.single())
        val recreated = AddEditProfileViewModel(profileUseCases, androidx.lifecycle.SavedStateHandle())
        recreated.onAction(AddEditProfileUiAction.InitWithProfile(p.id))
        testDispatcher.scheduler.advanceUntilIdle()
        assertComplexState(recreated.uiState.value)
        assertFalse(recreated.uiState.value.isModified)
    }
    @Test fun savedTitleDraftRestoresPersistedComplexZeroBaseline() = runTest {
        val p = initComplex()
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Draft title"))
        val recreated = AddEditProfileViewModel(profileUseCases, savedHandle)
        recreated.onAction(AddEditProfileUiAction.InitWithProfile(p.id))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Draft title", recreated.uiState.value.profileTitle)
        assertComplexState(recreated.uiState.value)
        recreated.onAction(AddEditProfileUiAction.TitleChanged(p.title))
        assertFalse(recreated.uiState.value.isModified)
    }
    @Test fun titleReversalDoesNotClearOutstandingZeroEdit() {
        val p = initComplex()
        viewModel.onAction(AddEditProfileUiAction.ZeroTempChanged("31.0"))
        viewModel.onAction(AddEditProfileUiAction.TitleChanged("Temporary title"))
        viewModel.onAction(AddEditProfileUiAction.TitleChanged(p.title))
        assertTrue(viewModel.uiState.value.isModified)
        viewModel.onAction(AddEditProfileUiAction.ZeroTempChanged("30.0"))
        assertFalse(viewModel.uiState.value.isModified)
    }
    @Test fun newProfileZeroDefaultsRemainUnchanged() {
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(com.eli.ballisticspec.core.model.ZeroingLevel.SIMPLE, state.zeroingLevel)
        assertEquals("15.0", state.zeroTemperatureCelsius)
        assertEquals("1013.25", state.zeroPressureHpa)
        assertEquals("50", state.zeroRelativeHumidityPercent)
        assertEquals("15.0", state.zeroPowderTempCelsius)
        assertEquals("0.0", state.zeroOffsetElevationCm)
        assertFalse(state.isModified)
    }
    @Test fun storedInvalidZeroTemperatureIsVisibleBlocksSaveAndRecovers() = runTest {
        initComplex(complexZeroProfile().copy(zeroTemperatureCelsius = 70f))
        assertEquals("70.0", viewModel.uiState.value.zeroTemperatureCelsius)
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_zero_temperature, viewModel.uiState.value.zeroTemperatureErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, repository.saveWrites)
        assertEquals(0, repository.activationWrites)
        viewModel.onAction(AddEditProfileUiAction.ZeroTempChanged("30.0"))
        assertNull(viewModel.uiState.value.zeroTemperatureErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(repository.saveWrites > 0)
        assertComplexStored(repository.items.single())
    }
    @Test fun storedInvalidZeroPressureIsVisibleBlocksSaveAndRecovers() = runTest {
        initComplex(complexZeroProfile().copy(zeroPressureHpa = Float.NaN))
        assertEquals("NaN", viewModel.uiState.value.zeroPressureHpa)
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_zero_pressure, viewModel.uiState.value.zeroPressureErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, repository.saveWrites)
        assertEquals(0, repository.activationWrites)
        viewModel.onAction(AddEditProfileUiAction.ZeroPressureChanged("850.0"))
        assertNull(viewModel.uiState.value.zeroPressureErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(repository.saveWrites > 0)
        assertComplexStored(repository.items.single())
    }
    @Test fun storedInvalidZeroElevationOffsetIsVisibleBlocksSaveAndRecovers() = runTest {
        initComplex(complexZeroProfile().copy(zeroOffsetElevationMeters = 1.0001f))
        assertEquals(100.01f, viewModel.uiState.value.zeroOffsetElevationCm.toFloat(), .0001f)
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_zero_offset_elevation, viewModel.uiState.value.zeroOffsetElevationErrorResId)
        assertFalse(viewModel.uiState.value.isSaveEnabled)
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, repository.saveWrites)
        assertEquals(0, repository.activationWrites)
        viewModel.onAction(AddEditProfileUiAction.ZeroOffsetElevationChanged("12.34"))
        assertNull(viewModel.uiState.value.zeroOffsetElevationErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(repository.saveWrites > 0)
        assertComplexStored(repository.items.single())
    }

    private fun initVelocityBoundary(raw: String, mps: Boolean) {
        val p = latitudeProfile().copy(velocityFps = raw,
            unitSymbol = if (mps) "CENTIMETERS" else "INCHES",
            distanceUnitName = if (mps) com.eli.ballisticspec.core.model.DistanceUnit.METERS.name else com.eli.ballisticspec.core.model.DistanceUnit.YARDS.name,
            velocityUnitName = if (mps) com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND.name else com.eli.ballisticspec.core.model.VelocityUnit.FEET_PER_SECOND.name)
        repository.addSync(p)
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(p.id))
        testDispatcher.scheduler.advanceUntilIdle()
    }
    private fun invalidVelocityUnitRetention(raw: String, system: Boolean, mps: Boolean = false) {
        initVelocityBoundary(raw, mps)
        val original = viewModel.uiState.value
        assertEquals(mps, original.isVelocityMps)
        assertEquals(if (mps) com.eli.ballisticspec.core.common.R.string.err_invalid_velocity_mps else com.eli.ballisticspec.core.common.R.string.err_invalid_velocity, original.velocityErrorResId)
        if (system) viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem)
        else viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(!mps))
        val rejected = viewModel.uiState.value
        assertEquals(raw, rejected.velocityValue)
        assertEquals(mps, rejected.isVelocityMps)
        assertEquals(original.velocityErrorResId, rejected.velocityErrorResId)
        if (system) {
            assertTrue(rejected.isMetric != original.isMetric)
            assertEquals(if (mps) com.eli.ballisticspec.core.model.DistanceUnit.YARDS else com.eli.ballisticspec.core.model.DistanceUnit.METERS, rejected.selectedDistanceUnit)
        }
        assertFalse(rejected.isSaveEnabled)
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, repository.saveWrites)
        assertEquals(0, repository.activationWrites)
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged(if (mps) "800" else "3000"))
        viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(!mps))
        assertEquals(if (mps) "2625" else "914", viewModel.uiState.value.velocityValue)
        assertEquals(!mps, viewModel.uiState.value.isVelocityMps)
        assertNull(viewModel.uiState.value.velocityErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)
    }
    @Test fun u04ManualNaNRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("NaN", false, false) }
    @Test fun u04ManualPositiveInfinityRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("Infinity", false, false) }
    @Test fun u04ManualNegativeInfinityRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("-Infinity", false, false) }
    @Test fun u04ManualFiniteOverflowRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("1e30", false, false) }
    @Test fun u04FormSystemNaNRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("NaN", true, false) }
    @Test fun u04FormSystemPositiveInfinityRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("Infinity", true, false) }
    @Test fun u04FormSystemNegativeInfinityRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("-Infinity", true, false) }
    @Test fun u04FormSystemFiniteOverflowRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("1e30", true, false) }
    @Test fun u04ManualMpsNaNRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("NaN", false, true) }
    @Test fun u04ManualMpsPositiveInfinityRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("Infinity", false, true) }
    @Test fun u04ManualMpsNegativeInfinityRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("-Infinity", false, true) }
    @Test fun u04ManualMpsFiniteOverflowRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("1e30", false, true) }
    @Test fun u04FormSystemMpsNaNRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("NaN", true, true) }
    @Test fun u04FormSystemMpsPositiveInfinityRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("Infinity", true, true) }
    @Test fun u04FormSystemMpsNegativeInfinityRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("-Infinity", true, true) }
    @Test fun u04FormSystemMpsFiniteOverflowRetainsInvalidVelocityAndRecovers() { invalidVelocityUnitRetention("1e30", true, true) }

    @Test fun u04ManualMalformedKeepsExistingEmptyNewTag() {
        initVelocityBoundary("bad", false)
        viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(true))
        assertEquals("", viewModel.uiState.value.velocityValue)
        assertTrue(viewModel.uiState.value.isVelocityMps)
        assertFalse(viewModel.uiState.value.isSaveEnabled)
    }
    @Test fun u04FormSystemMalformedKeepsExistingEmptyNewTag() {
        initVelocityBoundary("bad", false)
        viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem)
        assertEquals("", viewModel.uiState.value.velocityValue)
        assertTrue(viewModel.uiState.value.isVelocityMps)
        assertTrue(viewModel.uiState.value.isMetric)
    }
    @Test fun u04ManualBlankTakesRequestedTagWithoutInventedValue() {
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged(""))
        viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(true))
        assertEquals("", viewModel.uiState.value.velocityValue)
        assertTrue(viewModel.uiState.value.isVelocityMps)
        assertFalse(viewModel.uiState.value.isSaveEnabled)
    }
    @Test fun u04FormSystemBlankTakesRequestedTagAndOtherUnits() {
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged(""))
        viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem)
        assertEquals("", viewModel.uiState.value.velocityValue)
        assertTrue(viewModel.uiState.value.isVelocityMps)
        assertTrue(viewModel.uiState.value.isMetric)
        assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.METERS, viewModel.uiState.value.selectedDistanceUnit)
    }

    @Test fun b13InvalidAddPreservesListModificationAndSerializedDraftThenRecovers() {
        initComplex()
        val before = viewModel.uiState.value
        val priorDraft = savedHandle.get<String>("profile_form_draft")
        val n = com.eli.ballisticspec.core.model.MvTempNode(15f,2800f)
        val invalid = listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY).flatMap { v ->
            listOf(n.copy(temperatureCelsius=v),n.copy(velocityFps=v))
        } + listOf(n.copy(velocityFps=0f),n.copy(velocityFps=-1f))
        for(node in invalid) {
            viewModel.onAction(AddEditProfileUiAction.AddMvTempNode(node))
            assertEquals(before.mvTempTable,viewModel.uiState.value.mvTempTable)
            assertEquals(before.isModified,viewModel.uiState.value.isModified)
            assertEquals(priorDraft,savedHandle.get<String>("profile_form_draft"))
        }
        viewModel.onAction(AddEditProfileUiAction.AddMvTempNode(n))
        val validDraft = savedHandle.get<String>("profile_form_draft")
        viewModel.onAction(AddEditProfileUiAction.AddMvTempNode(n.copy(velocityFps=2900f)))
        assertEquals(listOf(n),viewModel.uiState.value.mvTempTable)
        assertEquals(validDraft,savedHandle.get<String>("profile_form_draft"))
    }
    @Test fun b13InvalidLegacyTableStaysVisiblePreservesDraftBlocksSaveAndRemovalRecovers() = runTest {
        val n = com.eli.ballisticspec.core.model.MvTempNode(15f,2800f)
        val stored = initComplex(complexZeroProfile().copy(mvTempTable=listOf(n,n),isMvTempTableEnabled=false))
        val priorDraft = savedHandle.get<String>("profile_form_draft")
        viewModel.onTitleChanged("Temperature corrected")
        assertEquals(stored.mvTempTable,viewModel.uiState.value.mvTempTable)
        assertEquals(priorDraft,savedHandle.get<String>("profile_form_draft"))
        viewModel.saveProfile(); testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isSaving)
        assertFalse(viewModel.uiState.value.saveSuccess)
        assertEquals(0,repository.saveWrites); assertEquals(0,repository.activationWrites)
        viewModel.onAction(AddEditProfileUiAction.RemoveMvTempNode(1))
        assertTrue(savedHandle.get<String>("profile_form_draft") != null)
        viewModel.saveProfile(); testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(2,repository.saveWrites)
        assertEquals(listOf(n),repository.items.single().mvTempTable)
    }
    @Test fun b13NonfiniteLegacyTablesStayVisibleWithoutJsonEncodingAndRecover() = runTest {
        val n = com.eli.ballisticspec.core.model.MvTempNode(15f,2800f)
        for(enabled in listOf(false,true)) for(v in listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY)) {
            for(bad in listOf(n.copy(temperatureCelsius=v),n.copy(velocityFps=v))) {
                val stored = complexZeroProfile().copy(id="legacy-$enabled-$v-$bad",mvTempTable=listOf(n,bad),isMvTempTableEnabled=enabled)
                repository.addSync(stored)
                val handle = androidx.lifecycle.SavedStateHandle()
                val vm = AddEditProfileViewModel(profileUseCases,handle)
                vm.initWithProfile(stored.id); testDispatcher.scheduler.advanceUntilIdle()
                assertEquals(stored.mvTempTable,vm.uiState.value.mvTempTable)
                vm.onTitleChanged("Recovered ${repository.items.size}")
                assertNull(handle.get<String>("profile_form_draft"))
                val writes = repository.saveWrites; val activations = repository.activationWrites
                vm.saveProfile(); testDispatcher.scheduler.advanceUntilIdle()
                assertEquals(writes,repository.saveWrites); assertEquals(activations,repository.activationWrites)
                vm.onAction(AddEditProfileUiAction.RemoveMvTempNode(1))
                assertTrue(handle.get<String>("profile_form_draft") != null)
                vm.saveProfile(); testDispatcher.scheduler.advanceUntilIdle()
                assertEquals(writes+2,repository.saveWrites)
            }
        }
    }
    @Test fun b13InactiveUnsortedRawNodesRoundTripThroughDraftAndSave() = runTest {
        val raw = listOf(com.eli.ballisticspec.core.model.MvTempNode(35f,2800.125f),
            com.eli.ballisticspec.core.model.MvTempNode(-10f,2700.25f))
        val stored = initComplex(complexZeroProfile().copy(mvTempTable=raw,isMvTempTableEnabled=false))
        viewModel.onTitleChanged("Raw node draft")
        val recreated = AddEditProfileViewModel(profileUseCases,savedHandle)
        recreated.initWithProfile(stored.id); testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(raw,recreated.uiState.value.mvTempTable)
        assertFalse(recreated.uiState.value.isMvTempTableEnabled)
        recreated.saveProfile(); testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(raw,repository.items.single().mvTempTable)
        assertFalse(repository.items.single().isMvTempTableEnabled)
    }

}
