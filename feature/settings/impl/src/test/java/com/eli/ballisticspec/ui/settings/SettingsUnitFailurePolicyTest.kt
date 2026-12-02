package com.eli.ballisticspec.ui.settings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.domain.repository.*
import com.eli.ballisticspec.domain.usecase.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/** Public actions, real orchestration, and faulting store boundaries; no future Result API. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsUnitFailurePolicyTest {
    private val dispatcher = StandardTestDispatcher()
    private val stores = mutableListOf<ViewModelStore>()
    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() {
        stores.forEach(ViewModelStore::clear)
        stores.clear()
        Dispatchers.resetMain()
    }

    private fun fixture() = Fixture().also { fixture ->
        stores += ViewModelStore().apply { put("settings", fixture.vm) }
    }

    @Test fun scale_profileFailure_reportsSaveFailed() = profileFailure(
        SettingsUiAction.SelectScaleUnit(MeasurementUnit.CENTIMETERS))
    @Test fun distance_profileFailure_reportsSaveFailed() = profileFailure(
        SettingsUiAction.SelectDistanceUnit(DistanceUnit.METERS))
    @Test fun turret_profileFailure_reportsSaveFailed() = profileFailure(
        SettingsUiAction.SelectTurretIncrement(TurretIncrement.MIL_TENTH))
    @Test fun velocity_profileFailure_reportsSaveFailed() = profileFailure(
        SettingsUiAction.SelectVelocityUnit(VelocityUnit.METERS_PER_SECOND))
    @Test fun preset_profileFailure_reportsSaveFailed() = profileFailure(
        SettingsUiAction.SelectUnitSystem(MeasurementUnitSystem.METRIC))

    private fun profileFailure(action: SettingsUiAction) = runTest(dispatcher) {
        val f = fixture()
        f.targets.failSave = true
        f.vm.onAction(action)
        testScheduler.advanceUntilIdle()
        // Existing cross-store order is observed, without assuming rollback.
        assertEquals(listOf("calibration", "profile"), f.events)
        assertEquals(0, f.settings.updates)
        assertEquals("1000", f.targets.activeProfile.value!!.velocityFps)
        assertFailed(f.vm)
    }

    @Test fun reset_profileFailure_reportsFailure() = runTest(dispatcher) {
        val f = fixture()
        f.targets.failSave = true
        f.vm.onAction(SettingsUiAction.ShowResetConfirmation)
        f.vm.onAction(SettingsUiAction.ConfirmResetToDefaults)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("reset", "calibration", "profile"), f.events)
        assertEquals(1, f.settings.resets)
        assertEquals(0, f.settings.updates)
        assertFailed(f.vm)
    }

    @Test fun reset_profileFailure_keepsConfirmationForRetry() = runTest(dispatcher) {
        val f = fixture()
        f.targets.failSave = true
        f.vm.onAction(SettingsUiAction.ShowResetConfirmation)
        f.vm.onAction(SettingsUiAction.ConfirmResetToDefaults)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("reset", "calibration", "profile"), f.events)
        assertEquals(SettingsDialogState.ResetConfirmation, f.vm.dialogState)
    }

    @Test fun reset_storeFailure_stopsBeforeCalibrationAndProfile() = runTest(dispatcher) {
        val f = fixture()
        f.settings.failReset = true
        val calibration = f.session.activeCalibration.value
        val profile = f.targets.activeProfile.value
        f.vm.onAction(SettingsUiAction.ShowResetConfirmation)
        f.vm.onAction(SettingsUiAction.ConfirmResetToDefaults)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("reset"), f.events)
        assertEquals(calibration, f.session.activeCalibration.value)
        assertEquals(profile, f.targets.activeProfile.value)
        assertEquals(SettingsDialogState.ResetConfirmation, f.vm.dialogState)
        assertFailed(f.vm)
    }

    @Test fun settingsFailure_afterProfileSave_reportsFailure_andRetryDoesNotDoubleConvert() = runTest(dispatcher) {
        val f = fixture()
        f.settings.failUpdate = true
        val action = SettingsUiAction.SelectUnitSystem(MeasurementUnitSystem.METRIC)
        f.vm.onAction(action)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("calibration", "profile", "settings"), f.events)
        assertFailed(f.vm)
        assertEquals(DistanceUnit.YARDS, f.settings.userSettings.value.distanceUnit)
        val persisted = f.targets.activeProfile.value!!
        val calibration = f.session.activeCalibration.value
        assertEquals(DistanceUnit.METERS.name, persisted.distanceUnitName)
        assertEquals(VelocityUnit.METERS_PER_SECOND.name, persisted.velocityUnitName)
        assertEquals(100f, persisted.distanceYards, .0001f)
        assertEquals(304.8f, persisted.velocityFps.toFloat(), .0001f)
        f.vm.messageManager.messages.value.toList().forEach {
            f.vm.onAction(SettingsUiAction.MessageConsumed(it.id))
        }
        f.settings.failUpdate = false
        f.vm.onAction(action)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("calibration", "profile", "settings", "calibration", "profile", "settings"), f.events)
        assertEquals(persisted, f.targets.activeProfile.value)
        assertEquals(calibration, f.session.activeCalibration.value)
        assertEquals(DistanceUnit.METERS, f.settings.userSettings.value.distanceUnit)
        assertEquals(VelocityUnit.METERS_PER_SECOND, f.settings.userSettings.value.velocityUnit)
        assertTrue(f.vm.messageManager.messages.value.isEmpty())
        assertEquals(2, f.targets.saves)
        assertEquals(2, f.settings.updates)
    }

    private fun assertFailed(vm: SettingsViewModel) {
        assertEquals(listOf(AppSnackbar.Settings.SaveFailed), vm.messageManager.messages.value.map { it.snackbar })
    }

    private class Fixture {
        val events = mutableListOf<String>()
        val settings = SettingsStore(events)
        val session = SessionStore(events)
        val targets = ProfileStore(events)
        private val units = UpdateUnitPreferencesUseCase(settings, session, targets)
        val vm = SettingsViewModel(SettingsUseCases(
            observeUserSettings = ObserveUserSettingsUseCase(settings),
            updateUserSettings = UpdateUserSettingsUseCase(settings),
            resetUserSettings = ResetUserSettingsUseCase(settings, units),
            changeTargetMeasurementUnit = ChangeTargetMeasurementUnitUseCase(units),
            changeTargetDistanceUnit = ChangeTargetDistanceUnitUseCase(units),
            changeTargetTurretIncrement = ChangeTargetTurretIncrementUseCase(units),
            changeTargetVelocityUnit = ChangeTargetVelocityUnitUseCase(units),
            applyUnitSystemPreset = ApplyUnitSystemPresetUseCase(units)
        ), appearanceHandlerFor(settings), SavedStateHandle())
    }

    private class SettingsStore(private val events: MutableList<String>) : UserSettingsRepository {
        override val userSettings = MutableStateFlow(UserSettings())
        var failUpdate = false
        var failReset = false
        var updates = 0
        var resets = 0
        override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
            events += "settings"
            updates++
            if (failUpdate) throw java.io.IOException("settings write failed")
            userSettings.value = transform(userSettings.value)
        }
        override suspend fun resetToDefaults() {
            events += "reset"
            resets++
            if (failReset) throw java.io.IOException("reset write failed")
            userSettings.value = UserSettings()
        }
    }

    private class SessionStore(private val events: MutableList<String>) : ActiveSessionRepository {
        override val activeCalibration = MutableStateFlow(TargetCalibration(referenceP1 = null, referenceP2 = null))
        override fun updateCalibration(calibration: TargetCalibration) {
            events += "calibration"
            activeCalibration.value = calibration
        }
        override fun updateCalibration(transform: (TargetCalibration) -> TargetCalibration) {
            updateCalibration(transform(activeCalibration.value))
        }
        override fun resetCalibration() { updateCalibration(TargetCalibration(referenceP1 = null, referenceP2 = null)) }
    }

    private class ProfileStore(private val events: MutableList<String>) : TargetRepository {
        override val activeProfile = MutableStateFlow<ShootingProfile?>(ShootingProfile(
            id = "existing", title = "Existing", distanceYards = 100f, caliberName = ".308",
            unitSymbol = MeasurementUnit.INCHES.symbol, turretIncrementName = TurretIncrement.MOA_QUARTER.name,
            rifleName = "Rifle", bulletGrain = "168", velocityFps = "1000"))
        var failSave = false
        var saves = 0
        override suspend fun setActiveShootingProfile(profile: ShootingProfile?) { activeProfile.value = profile }
        override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(listOfNotNull(activeProfile.value))
        override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
            events += "profile"
            saves++
            if (failSave) return Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            activeProfile.value = profile
            return Result.Success(Unit)
        }
        override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
        override suspend fun saveTargetSession(calibration: TargetCalibration, activeResult: ShotGroupResult?, groups: List<ShotGroup>): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    }
}
