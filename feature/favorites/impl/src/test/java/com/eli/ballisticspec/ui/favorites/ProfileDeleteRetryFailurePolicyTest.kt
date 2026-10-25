package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.AppSnackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileDeleteRetryFailurePolicyTest {
    private val dispatcher=StandardTestDispatcher()
    private lateinit var f: PartialProfileWriteFixture
    @Before fun before() { Dispatchers.setMain(dispatcher); f=PartialProfileWriteFixture() }
    @After fun after() { f.close(); Dispatchers.resetMain() }
    private fun failedDelete() {
        val deleted=f.profile("deleted", timestamp=2)
        val fallback=f.profile("fallback", metric=true)
        f.profiles.rows.value=listOf(deleted, fallback)
        f.profiles.activeProfile.value=deleted
        f.settings.failUpdate=true
        f.favorites.onAction(FavoritesUiAction.DeleteProfile(deleted.id))
        dispatcher.scheduler.runCurrent()
        assertEquals(listOf("fallback"), f.profiles.rows.value.map { it.id })
        assertEquals(listOf(AppSnackbar.Favorites.FailedToDeleteProfile), f.favorites.messageManager.messages.value.map { it.snackbar })
        f.settings.failUpdate=false
        f.favorites.messageManager.messages.value.toList().forEach { f.favorites.onAction(FavoritesUiAction.MessageConsumed(it.id)) }
    }
    @Test fun completedDelete_retrySkipsDeletionAndSynchronizesLatestFallback() = runTest(dispatcher) {
        failedDelete()
        val latest=f.profile("fallback").copy(velocityFps="3100", distanceYards=300f)
        f.profiles.rows.value=listOf(latest)
        f.favorites.onAction(FavoritesUiAction.DeleteProfile("deleted"))
        testScheduler.runCurrent()
        assertEquals("Already completed deletion must not repeat", listOf("deleted"), f.profiles.deletes)
        assertEquals(latest, f.profiles.activeProfile.value)
        assertEquals("3100", f.session.activeCalibration.value.metadata.velocityFps)
        assertEquals(DistanceUnit.YARDS, f.settings.userSettings.value.distanceUnit)
        assertEquals(VelocityUnit.FEET_PER_SECOND, f.settings.userSettings.value.velocityUnit)
        assertEquals(2, f.settings.updates)
        assertTrue(f.favorites.messageManager.messages.value.isEmpty())
    }
    @Test fun completedDelete_retryCannotReplaceInterveningSuccessfulSelection() = runTest(dispatcher) {
        failedDelete()
        val chosen=f.profile("chosen", timestamp=3)
        f.profiles.rows.value=f.profiles.rows.value+chosen
        f.favorites.onAction(FavoritesUiAction.SelectProfile(chosen))
        testScheduler.runCurrent()
        f.favorites.onAction(FavoritesUiAction.DeleteProfile("deleted"))
        testScheduler.runCurrent()
        assertEquals(chosen, f.profiles.activeProfile.value)
        assertEquals(listOf("deleted"), f.profiles.deletes)
        assertEquals("Profile chosen", f.session.activeCalibration.value.metadata.rifleName)
    }
}
