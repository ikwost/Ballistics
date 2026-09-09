package com.eli.ballisticspec

import android.content.Intent
import android.net.Uri
import app.cash.turbine.test
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.ui.navigation.AppDestinations
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityViewModelTest {

    private lateinit var observeUserSettingsUseCase: ObserveUserSettingsUseCase
    private lateinit var useCases: MainActivityUseCases
    private lateinit var viewModel: MainActivityViewModel

    @Before
    fun setUp() {
        observeUserSettingsUseCase = mockk()
        every { observeUserSettingsUseCase() } returns flowOf(UserSettings())
        useCases = MainActivityUseCases(observeUserSettingsUseCase)
        viewModel = MainActivityViewModel(useCases)
    }

    @Test
    fun fromIntentOrNull_returns_null_when_intent_is_null() {
        assertNull(AppDestinations.fromIntentOrNull(null))
    }

    @Test
    fun fromIntentOrNull_returns_null_for_standard_launcher_intent() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        assertNull(AppDestinations.fromIntentOrNull(launcherIntent))
    }

    @Test
    fun fromIntentOrNull_returns_null_for_blank_or_unknown_uri() {
        val blankIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("")
        }
        assertNull(AppDestinations.fromIntentOrNull(blankIntent))

        val unknownIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("app://unknown_feature")
        }
        assertNull(AppDestinations.fromIntentOrNull(unknownIntent))
    }

    @Test
    fun fromIntentOrNull_resolves_supported_deep_links() {
        val ballisticsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://ballistics"))
        assertEquals(AppDestinations.BallisticTable, AppDestinations.fromIntentOrNull(ballisticsIntent))

        val targetIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://target"))
        assertEquals(AppDestinations.TargetAnalysis, AppDestinations.fromIntentOrNull(targetIntent))

        val timerIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://timer"))
        assertEquals(AppDestinations.ShotTimer, AppDestinations.fromIntentOrNull(timerIntent))

        val hitFactorIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://hitfactor"))
        assertEquals(AppDestinations.HitFactor(), AppDestinations.fromIntentOrNull(hitFactorIntent))

        val sniperIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://sniper"))
        assertEquals(AppDestinations.SniperMode, AppDestinations.fromIntentOrNull(sniperIntent))

        val favoritesIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://favorites"))
        assertEquals(AppDestinations.Favorites, AppDestinations.fromIntentOrNull(favoritesIntent))

        val settingsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://settings"))
        assertEquals(AppDestinations.Settings, AppDestinations.fromIntentOrNull(settingsIntent))
    }

    @Test
    fun fromIntent_falls_back_to_TargetAnalysis_for_launcher_or_null_or_unknown() {
        assertEquals(AppDestinations.TargetAnalysis, AppDestinations.fromIntent(null))

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        assertEquals(AppDestinations.TargetAnalysis, AppDestinations.fromIntent(launcherIntent))

        val unknownIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://unknown"))
        assertEquals(AppDestinations.TargetAnalysis, AppDestinations.fromIntent(unknownIntent))
    }

    @Test
    fun resolveDeepLink_returns_target_for_launcher_intent_and_resolves_deep_links() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        assertEquals(AppDestinations.TargetAnalysis, viewModel.resolveDeepLink(launcherIntent))

        val ballisticsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://ballistics"))
        assertEquals(AppDestinations.BallisticTable, viewModel.resolveDeepLink(ballisticsIntent))
    }

    @Test
    fun handleNewIntent_does_not_emit_when_resuming_from_launcher_or_another_app() = runTest {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        viewModel.deepLinkEvents.test {
            viewModel.handleNewIntent(launcherIntent)
            viewModel.handleNewIntent(null)
            viewModel.handleNewIntent(Intent(Intent.ACTION_VIEW, Uri.parse("app://unknown")))

            expectNoEvents()
        }
    }

    @Test
    fun handleNewIntent_emits_when_valid_deep_link_is_received() = runTest {
        val ballisticsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://ballistics"))
        val timerIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://timer"))

        viewModel.deepLinkEvents.test {
            viewModel.handleNewIntent(ballisticsIntent)
            assertEquals(AppDestinations.BallisticTable, awaitItem())

            viewModel.handleNewIntent(timerIntent)
            assertEquals(AppDestinations.ShotTimer, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }
}
