package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.DistanceUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileDeletePendingFailurePolicyTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var f: PartialProfileWriteFixture
    @Before fun before() { Dispatchers.setMain(dispatcher); f = PartialProfileWriteFixture() }
    @After fun after() { f.close(); Dispatchers.resetMain() }
    @Test fun unrelatedDelete_cannotDiscardFailedFallback_retryStillSynchronizes() = runTest(dispatcher) {
        val deleted = f.profile("deleted", timestamp = 3)
        val fallback = f.profile("fallback", metric = true, timestamp = 2)
        val other = f.profile("other")
        f.profiles.rows.value = listOf(deleted, fallback, other)
        f.profiles.activeProfile.value = deleted
        f.settings.failUpdate = true
        f.favorites.onAction(FavoritesUiAction.DeleteProfile(deleted.id))
        testScheduler.runCurrent()
        assertEquals(listOf(deleted.id), f.profiles.deletes)
        assertEquals(DistanceUnit.YARDS, f.settings.userSettings.value.distanceUnit)
        f.settings.failUpdate = false
        f.favorites.onAction(FavoritesUiAction.DeleteProfile(other.id))
        testScheduler.runCurrent()
        assertEquals("Different deletion is serialized behind unfinished synchronization", listOf(deleted.id), f.profiles.deletes)
        assertTrue(f.profiles.rows.value.any { it.id == other.id })
        f.favorites.onAction(FavoritesUiAction.RetryDelete)
        testScheduler.runCurrent()
        assertEquals(2, f.settings.updates)
        assertEquals(DistanceUnit.METERS, f.settings.userSettings.value.distanceUnit)
        assertEquals(listOf(deleted.id), f.profiles.deletes)
        f.favorites.onAction(FavoritesUiAction.DeleteProfile(other.id))
        testScheduler.runCurrent()
        assertEquals(listOf(deleted.id, other.id), f.profiles.deletes)
    }
}
