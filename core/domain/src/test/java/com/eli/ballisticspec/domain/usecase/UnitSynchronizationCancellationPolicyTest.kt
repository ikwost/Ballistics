package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.repository.*
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.Assert.*

class UnitSynchronizationCancellationPolicyTest {
    private val repository = mockk<TargetRepository>(relaxed = true)
    private val settings = mockk<UserSettingsRepository>(relaxed = true)
    private val session = mockk<ActiveSessionRepository>(relaxed = true)
    private val profile = ShootingProfile("stored", "Stored", 100f, "308_WIN", "INCHES", "MOA_QUARTER", "Rifle", "168", "2800")
    private val cancelled = CancellationException("explicit store cancellation")
    private fun prepare() {
        every { settings.userSettings } returns MutableStateFlow(UserSettings())
        every { repository.activeProfile } returns MutableStateFlow(profile)
        every { session.activeCalibration } returns MutableStateFlow(TargetCalibration())
        coEvery { repository.saveShootingProfile(any()) } returns Result.Success(Unit)
    }
    private suspend fun assertCancellation(operation: suspend () -> Any?) {
        try { operation(); fail("Cancellation must propagate") }
        catch (actual: CancellationException) { assertEquals(cancelled.message, actual.message) }
    }
    @Test fun unitUpdate_doesNotTurnSettingsCancellationIntoError() = runTest {
        prepare()
        coEvery { settings.updateSettings(any()) } throws cancelled
        val update = UpdateUnitPreferencesUseCase(settings, session, repository)
        assertCancellation { update { it } }
    }
    @Test fun profileSelection_doesNotTurnProfileCancellationIntoError() = runTest {
        prepare()
        coEvery { repository.saveShootingProfile(any()) } throws cancelled
        assertCancellation { SelectActiveProfileUseCase(repository, settings, session)(profile) }
    }
    @Test fun settingsReset_doesNotTurnResetCancellationIntoError() = runTest {
        prepare()
        coEvery { settings.resetToDefaults() } throws cancelled
        assertCancellation { ResetUserSettingsUseCase(settings, UpdateUnitPreferencesUseCase(settings, session, repository))() }
    }
    @Test fun profileDelete_doesNotTurnDeleteCancellationIntoRetryFailure() = runTest {
        prepare()
        coEvery { repository.deleteShootingProfile(any()) } throws cancelled
        assertCancellation { DeleteFavoriteProfileUseCase(repository, SelectActiveProfileUseCase(repository, settings, session))(profile.id) }
    }
}
