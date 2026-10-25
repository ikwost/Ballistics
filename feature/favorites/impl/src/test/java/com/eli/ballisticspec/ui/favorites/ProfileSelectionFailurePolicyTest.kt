package com.eli.ballisticspec.ui.favorites

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.ui.AppSnackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real route wrapper and its real VM; callback checks cover actual navigation wiring. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileSelectionFailurePolicyTest {
    @get:Rule val compose=createComposeRule()
    private lateinit var f: PartialProfileWriteFixture
    private val context get()=ApplicationProvider.getApplicationContext<Context>()
    @Before fun before() { f=PartialProfileWriteFixture() }
    @After fun after() { f.close() }
    private fun route(applied: ()->Unit = {}) {
        compose.setContent { FavoritesRoute({}, {}, {}, { applied() }, viewModel=f.favorites) }
        compose.waitForIdle()
    }

    @Test fun profileResultFailure_reportsFailureAndDoesNotPublishApplied() = runTest {
        val selected=f.profile("selected")
        f.profiles.failSave=true
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            f.favorites.onAction(FavoritesUiAction.SelectProfile(selected))
            testScheduler.runCurrent()
            assertEquals(listOf(AppSnackbar.Favorites.FailedToLoadProfiles), f.favorites.messageManager.messages.value.map { it.snackbar })
            assertNull(f.profiles.activeProfile.value)
            assertEquals(0, f.settings.updates)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun route_settingsFailure_doesNotInvokeProfileAppliedCallback() {
        val selected=f.profile("selected", metric=true)
        f.profiles.rows.value=listOf(selected)
        f.settings.failUpdate=true
        var callbacks=0
        route { callbacks++ }
        compose.onNodeWithText(selected.title).performClick()
        compose.waitForIdle()
        assertEquals(1, f.settings.updates)
        assertEquals("Failed synchronization must leave the user on Favorites", 0, callbacks)
    }

    @Test fun route_success_invokesProfileAppliedOnceAfterStoresComplete() {
        val selected=f.profile("selected", metric=true)
        f.profiles.rows.value=listOf(selected)
        val gate=CompletableDeferred<Unit>()
        f.settings.writeGate=gate
        var callbacks=0
        var writesAtCallback=-1
        route { callbacks++; writesAtCallback=f.settings.completedUpdates }
        compose.onNodeWithText(selected.title).performClick()
        compose.waitForIdle()
        try {
            assertEquals("The concrete settings sink has started", 1, f.settings.updates)
            assertEquals(0, f.settings.completedUpdates)
            assertEquals("No navigation while synchronization is suspended", 0, callbacks)
        } finally { gate.complete(Unit) }
        compose.waitForIdle()
        assertEquals(1, callbacks)
        assertEquals("Callback follows the completed settings write", 1, writesAtCallback)
        assertEquals(selected, f.profiles.activeProfile.value)
    }

    @Test fun deletedRow_settingsFailure_exposesReachableContinueRetry() {
        val deleted=f.profile("deleted", timestamp=2)
        val fallback=f.profile("fallback", metric=true)
        f.profiles.rows.value=listOf(deleted, fallback)
        f.profiles.activeProfile.value=deleted
        f.settings.failUpdate=true
        route()
        compose.onAllNodesWithContentDescription(context.getString(R.string.delete_profile_title))[0].performClick()
        compose.onNodeWithText(context.getString(R.string.delete)).performClick()
        compose.waitForIdle()
        assertEquals(listOf("fallback"), f.profiles.rows.value.map { it.id })
        compose.onNodeWithText(deleted.title).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.err_failed_delete_profile)).assertIsDisplayed()
        f.settings.failUpdate=false
        // Same localized public affordance as the existing Favorites reload pattern.
        compose.onNodeWithText(context.getString(R.string.btn_continue)).assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertEquals(listOf("deleted"), f.profiles.deletes)
        assertEquals(2, f.settings.updates)
        assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.METERS, f.settings.userSettings.value.distanceUnit)
    }
}
