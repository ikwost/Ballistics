package com.eli.ballisticspec.ui.target

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.domain.usecase.CalculateShotGroupUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Consumer contract: no local success mutation when the domain synchronization fails. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class TargetUnitFailurePolicyTest {
    private val dispatcher = StandardTestDispatcher()
    private val cases = mockk<TargetUseCases>(relaxed = true)
    private lateinit var vm: TargetAnalysisViewModel
    private val store = ViewModelStore()
    private lateinit var collector: CoroutineScope
    private val profile = ShootingProfile("stored", "Stored", 100f, "308_WIN", "INCHES", "MOA_QUARTER", "Rifle", "168", "2800")
    private var initialProfiles: List<ShootingProfile> = emptyList()

    @Before fun before() {
        Dispatchers.setMain(dispatcher)
        every { cases.observeActiveProfile() } returns flowOf(null)
        every { cases.observeUserSettings() } returns flowOf(UserSettings())
        every { cases.getShootingProfiles() } answers { flowOf(initialProfiles) }
        every { cases.calculateShotGroup } returns CalculateShotGroupUseCase(dispatcher)
    }
    private fun start() {
        vm = TargetAnalysisViewModel(cases, TargetScannerManager(), SavedStateHandle(), dispatcher)
        store.put("target", vm)
        collector = CoroutineScope(SupervisorJob() + dispatcher)
        collector.launch { vm.uiState.collect() }
        dispatcher.scheduler.runCurrent()
    }
    private fun state() = vm.uiState.value as TargetAnalysisUiState.Success
    @After fun after() {
        store.clear()
        if (::collector.isInitialized) collector.cancel()
        Dispatchers.resetMain()
    }
    private fun assertFailed(action: TargetAnalysisUiAction) {
        start()
        val before = state().calibration
        vm.onAction(action)
        dispatcher.scheduler.runCurrent()
        assertEquals(before, state().calibration)
        assertEquals(listOf(AppSnackbar.Settings.SaveFailed), state().userMessages.map { it.snackbar })
    }
    @Test fun scaleFailure_preservesLocalCalibration() {
        coEvery { cases.changeTargetMeasurementUnit(any()) } returns Result.Error(UnitSynchronizationError.PROFILE_WRITE_FAILED)
        assertFailed(TargetAnalysisUiAction.SelectUnit(MeasurementUnit.CENTIMETERS))
    }
    @Test fun distanceFailure_preservesLocalCalibration() {
        coEvery { cases.changeTargetDistanceUnit(any()) } returns Result.Error(UnitSynchronizationError.SETTINGS_WRITE_FAILED)
        assertFailed(TargetAnalysisUiAction.SelectDistanceUnit(DistanceUnit.METERS))
    }
    @Test fun turretFailure_preservesLocalCalibration() {
        coEvery { cases.changeTargetTurretIncrement(any()) } returns Result.Error(UnitSynchronizationError.PROFILE_WRITE_FAILED)
        assertFailed(TargetAnalysisUiAction.SelectTurretIncrement(TurretIncrement.MIL_TENTH))
    }
    @Test fun initialSelectionFailure_reportsExistingLocalizedFailure() {
        initialProfiles = listOf(profile)
        coEvery { cases.selectActiveProfile(profile) } returns Result.Error(UnitSynchronizationError.SETTINGS_WRITE_FAILED)
        start()
        assertEquals(listOf(AppSnackbar.Favorites.FailedToLoadProfiles), state().userMessages.map { it.snackbar })
    }
    @Test fun cancelledUnitAction_doesNotPublishFailureOrSuccess() {
        coEvery { cases.changeTargetMeasurementUnit(any()) } throws CancellationException("cancelled boundary")
        start()
        val before = state().calibration
        vm.onAction(TargetAnalysisUiAction.SelectUnit(MeasurementUnit.CENTIMETERS))
        dispatcher.scheduler.runCurrent()
        assertEquals(before, state().calibration)
        assertTrue(state().userMessages.isEmpty())
    }
}
