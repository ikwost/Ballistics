package com.eli.ballisticspec.ui.settings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.domain.repository.*
import com.eli.ballisticspec.domain.usecase.*
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.assertEquals
import org.junit.Test

/** Complements domain no-mutation checks with the user-visible rejected-action result. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsGlobalVelocityFailurePolicyTest {
    @Test fun legacyProfileOverflow_reportsSaveFailedInsteadOfSilentNoOp() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val owner=ViewModelStore()
        try {
            val profile=MutableStateFlow<ShootingProfile?>(ShootingProfile(
                "legacy", "Legacy", 100f, CaliberPreset.CAL_308_WIN.name,
                MeasurementUnit.INCHES.name, TurretIncrement.MOA_QUARTER.name,
                "Rifle", "168", Float.MAX_VALUE.toString(), velocityUnitName=VelocityUnit.METERS_PER_SECOND.name))
            val targets=mockk<TargetRepository>()
            every { targets.activeProfile } returns profile
            coEvery { targets.saveShootingProfile(any()) } coAnswers {
                profile.value=firstArg()
                Result.Success(Unit)
            }
            val settings=object : UserSettingsRepository {
                override val userSettings=MutableStateFlow(UserSettings(velocityUnit=VelocityUnit.METERS_PER_SECOND))
                override suspend fun updateSettings(transform: (UserSettings)->UserSettings) { userSettings.value=transform(userSettings.value) }
                override suspend fun resetToDefaults() { userSettings.value=UserSettings() }
            }
            val session=object : ActiveSessionRepository {
                override val activeCalibration=MutableStateFlow(TargetCalibration(velocityUnit=VelocityUnit.METERS_PER_SECOND,
                    metadata=TargetMetadata(velocityFps="800")))
                override fun updateCalibration(calibration: TargetCalibration) { activeCalibration.value=calibration }
                override fun updateCalibration(transform: (TargetCalibration)->TargetCalibration) { activeCalibration.value=transform(activeCalibration.value) }
                override fun resetCalibration() { activeCalibration.value=TargetCalibration() }
            }
            val units=UpdateUnitPreferencesUseCase(settings, session, targets)
            val vm=SettingsViewModel(SettingsUseCases(
                ObserveUserSettingsUseCase(settings), UpdateUserSettingsUseCase(settings), ResetUserSettingsUseCase(settings, units),
                ChangeTargetMeasurementUnitUseCase(units), ChangeTargetDistanceUnitUseCase(units), ChangeTargetTurretIncrementUseCase(units),
                ChangeTargetVelocityUnitUseCase(units), ApplyUnitSystemPresetUseCase(units)
            ), appearanceHandlerFor(settings), SavedStateHandle())
            owner.put("settings", vm)
            vm.onAction(SettingsUiAction.SelectVelocityUnit(VelocityUnit.FEET_PER_SECOND))
            testScheduler.runCurrent()
            assertEquals(listOf(AppSnackbar.Settings.SaveFailed), vm.messageManager.messages.value.map { it.snackbar })
        } finally {
            owner.clear()
            Dispatchers.resetMain()
        }
    }
}
