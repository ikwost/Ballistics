package com.eli.ballisticspec

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.core.ui.LocalKeepScreenOnEnabled
import com.eli.ballisticspec.di.OverrideSettingsAndroidAppGraph
import com.eli.ballisticspec.di.TestMetroApplication
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.ui.navigation.AppDestinations
import com.eli.ballisticspec.ui.navigation.AppScreenNavigation
import com.eli.ballisticspec.ui.navigation.navigateDrawerRoute
import com.eli.ballisticspec.ui.navigation.toNavKey
import com.eli.ballisticspec.ui.target.TargetAnalysisUiState
import com.eli.ballisticspec.ui.target.TargetAnalysisViewModel
import dev.zacsweers.metro.createGraphFactory
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper

private class FakeMainUserSettingsRepository(
    initial: UserSettings? = UserSettings()
) : UserSettingsRepository {
    private val shared = MutableSharedFlow<UserSettings>(replay = 1)
    private var current: UserSettings = initial ?: UserSettings()

    init {
        if (initial != null) {
            shared.tryEmit(initial)
        }
    }

    fun emit(settings: UserSettings) {
        current = settings
        shared.tryEmit(settings)
    }

    override val userSettings: Flow<UserSettings> = shared

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        current = transform(current)
        shared.tryEmit(current)
    }

    override suspend fun resetToDefaults() {
        current = UserSettings()
        shared.tryEmit(current)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestMetroApplication::class)
class MainActivityLaunchRoutingTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var fakeRepo: FakeMainUserSettingsRepository
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val app: TestMetroApplication get() = ApplicationProvider.getApplicationContext()

    private fun initTestGraph(repo: FakeMainUserSettingsRepository) {
        val targetVm = mockk<TargetAnalysisViewModel>(relaxed = true).also { vm ->
            every { vm.uiState } returns MutableStateFlow(TargetAnalysisUiState.Success())
            every { vm.activeProfile } returns MutableStateFlow(null)
        }
        app.customAppGraph?.applicationScope?.cancel()
        app.customAppGraph = createGraphFactory<OverrideSettingsAndroidAppGraph.Factory>().create(
            applicationContext = app,
            userSettingsRepository = repo,
        )
        app.customViewModelOverrides = mapOf(TargetAnalysisViewModel::class to { targetVm })
    }

    @Before
    fun setUp() {
        fakeRepo = FakeMainUserSettingsRepository(initial = null)
        initTestGraph(fakeRepo)
    }

    @After
    fun tearDown() {
        app.customAppGraph?.applicationScope?.cancel()
        app.reset()
    }

    private fun settle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun assertScreenDisplayed(titleRes: Int) {
        val label = context.getString(titleRes)
        val nodes = composeRule.onAllNodesWithText(label)
        val count = nodes.fetchSemanticsNodes().size
        val displayedIndex = (0 until count).firstOrNull { nodes[it].isDisplayed() }
        assertTrue("Expected a displayed node with text '$label' (found $count nodes)", displayedIndex != null)
        nodes[displayedIndex!!].assertIsDisplayed()
    }

    @Test
    fun delayedSettingsEmission_waitsWithoutFlashingTarget_andOpensConfiguredStartScreen_withoutMidSessionReset() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java, launcherIntent).setup()
        try {
            settle()
            // Before DataStore emits, TargetAnalysis must not be flashed
            assertTrue(
                composeRule.onAllNodesWithText(context.getString(R.string.app_title))
                    .fetchSemanticsNodes().isEmpty()
            )

            // Emit BallisticTable as configured launch screen
            fakeRepo.emit(UserSettings(startScreen = AppStartScreen.BALLISTIC_TABLE))
            settle()

            assertScreenDisplayed(R.string.ballistic_table_title)
            composeRule.onNodeWithContentDescription(context.getString(R.string.cd_open_side_menu)).assertIsDisplayed()

            // Changing startScreen mid-session must NOT reset the active back stack
            fakeRepo.emit(UserSettings(startScreen = AppStartScreen.FAVORITES))
            settle()

            assertScreenDisplayed(R.string.ballistic_table_title)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun normalLauncherIntent_opensEachOfTheSevenConfiguredStartScreens() {
        val expectedTitles = mapOf(
            AppStartScreen.TARGET_ANALYSIS to R.string.app_title,
            AppStartScreen.BALLISTIC_TABLE to R.string.ballistic_table_title,
            AppStartScreen.SHOT_TIMER to R.string.shot_timer_title,
            AppStartScreen.HIT_FACTOR to R.string.hit_factor_title,
            AppStartScreen.SNIPER_MODE to R.string.sniper_hud_title,
            AppStartScreen.MATCH_MANAGEMENT to R.string.match_management_title,
            AppStartScreen.FAVORITES to R.string.favorites_title
        )

        AppStartScreen.entries.forEach { screen ->
            fakeRepo = FakeMainUserSettingsRepository(UserSettings(startScreen = screen))
            initTestGraph(fakeRepo)

            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val controller = Robolectric.buildActivity(MainActivity::class.java, launcherIntent).setup()
            try {
                settle()
                assertScreenDisplayed(expectedTitles.getValue(screen))

                val menuCd = if (screen == AppStartScreen.SNIPER_MODE) {
                    context.getString(R.string.sniper_navigation_menu_cd)
                } else {
                    context.getString(R.string.cd_open_side_menu)
                }
                composeRule.onNodeWithContentDescription(menuCd).assertIsDisplayed()

                // System back at root must not empty backstack or crash
                controller.get().onBackPressedDispatcher.onBackPressed()
                settle()
                assertScreenDisplayed(expectedTitles.getValue(screen))
            } finally {
                controller.pause().stop().destroy()
            }
        }
    }

    @Test
    fun explicitDeepLinkOverridesConfiguredStartScreen_andWarmNewIntentRoutesProperly() {
        fakeRepo.emit(UserSettings(startScreen = AppStartScreen.SNIPER_MODE))
        val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("app://target"))
        val controller = Robolectric.buildActivity(MainActivity::class.java, deepLinkIntent).setup()
        try {
            settle()
            // app://target must override SNIPER_MODE
            assertScreenDisplayed(R.string.app_title)

            // Warm onNewIntent to Ballistics
            controller.newIntent(Intent(Intent.ACTION_VIEW, Uri.parse("app://ballistics")))
            settle()
            assertScreenDisplayed(R.string.ballistic_table_title)

            // Unknown warm URI must be ignored
            controller.newIntent(Intent(Intent.ACTION_VIEW, Uri.parse("app://unknown")))
            settle()
            assertScreenDisplayed(R.string.ballistic_table_title)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun coldSettingsLinkStartsWithSingleSettingsEntry() {
        fakeRepo.emit(UserSettings(startScreen = AppStartScreen.FAVORITES))
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("app://settings"))
        val controller = Robolectric.buildActivity(MainActivity::class.java, intent).setup()
        try {
            settle()
            assertSettingsReady()

            composeRule.onNodeWithContentDescription(context.getString(R.string.cd_navigate_back))
                .assertIsDisplayed()
                .performClick()
            settle()
            assertSettingsReady()
            assertFalse(controller.get().isFinishing)

            controller.get().onBackPressedDispatcher.onBackPressed()
            settle()
            assertTrue("System Back should finish Settings opened as the only entry", controller.get().isFinishing)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun unknownColdLinkUsesConfiguredRoot() {
        fakeRepo.emit(UserSettings(startScreen = AppStartScreen.FAVORITES))
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("app://unknown"))
        val controller = Robolectric.buildActivity(MainActivity::class.java, intent).setup()
        try {
            settle()
            assertScreenDisplayed(R.string.favorites_title)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun warmSettingsLinkThenBackReturnsToConfiguredRoot() {
        fakeRepo.emit(UserSettings(startScreen = AppStartScreen.FAVORITES))
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val controller = Robolectric.buildActivity(MainActivity::class.java, launcherIntent).setup()
        try {
            settle()
            assertScreenDisplayed(R.string.favorites_title)
            val initialActivity = controller.get()

            val settingsUri = Uri.parse("app://settings/")
            controller.newIntent(Intent(Intent.ACTION_VIEW, settingsUri))
            settle()
            assertSettingsReady()
            assertTrue("The warm link should reuse the activity", controller.get() === initialActivity)

            controller.newIntent(Intent(Intent.ACTION_VIEW, Uri.parse("app://unknown")))
            settle()
            assertSettingsReady()

            controller.newIntent(Intent(Intent.ACTION_VIEW, settingsUri))
            settle()
            assertSettingsReady()
            assertEquals(settingsUri, initialActivity.intent.data)

            controller.recreate()
            settle()
            assertTrue("Recreation should replace the activity", controller.get() !== initialActivity)
            assertSettingsReady()

            controller.get().onBackPressedDispatcher.onBackPressed()
            settle()
            assertScreenDisplayed(R.string.favorites_title)
            composeRule.onNodeWithContentDescription(context.getString(R.string.cd_open_side_menu))
                .assertIsDisplayed()
            assertFalse(controller.get().isFinishing)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    private fun assertSettingsReady() {
        assertScreenDisplayed(R.string.settings_title)
        assertScreenDisplayed(R.string.theme_mode_label)
    }

    @Test
    fun keepScreenOnFlag_appliesInForeground_clearsOnPause_reappliesOnResume_andSurvivesSniperModeExit() {
        fakeRepo.emit(UserSettings(keepScreenOn = false, startScreen = AppStartScreen.TARGET_ANALYSIS))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            settle()
            val window = controller.get().window
            assertFalse(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)

            // Enable keepScreenOn while in foreground
            fakeRepo.emit(UserSettings(keepScreenOn = true, startScreen = AppStartScreen.TARGET_ANALYSIS))
            settle()
            assertTrue(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)

            // Moving to background clears flag
            controller.pause()
            settle()
            assertFalse(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)

            // Returning to foreground re-applies flag
            controller.resume()
            settle()
            assertTrue(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)

            // Navigate into SniperMode and back out via back press
            controller.newIntent(Intent(Intent.ACTION_VIEW, Uri.parse("app://sniper")))
            settle()
            assertScreenDisplayed(R.string.sniper_hud_title)
            assertTrue(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)

            controller.get().onBackPressedDispatcher.onBackPressed()
            settle()
            assertScreenDisplayed(R.string.app_title)
            assertTrue(
                "FLAG_KEEP_SCREEN_ON must remain active after exiting SniperMode when global keepScreenOn is true",
                window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
            )

            // Turning keepScreenOn off clears flag
            fakeRepo.emit(UserSettings(keepScreenOn = false, startScreen = AppStartScreen.TARGET_ANALYSIS))
            settle()
            assertFalse(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun sniperModeAsRoot_withKeepScreenOnFalse_retainsWakeLockAcrossPauseAndResume() {
        fakeRepo.emit(UserSettings(keepScreenOn = false, startScreen = AppStartScreen.SNIPER_MODE))
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java, launcherIntent).setup()
        try {
            settle()
            val window = controller.get().window
            assertScreenDisplayed(R.string.sniper_hud_title)
            assertTrue(
                "FLAG_KEEP_SCREEN_ON must be set on SniperMode root even when global keepScreenOn is false",
                window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
            )

            controller.pause()
            settle()
            controller.resume()
            settle()

            assertTrue(
                "FLAG_KEEP_SCREEN_ON must remain set on SniperMode root after pause/resume when global keepScreenOn is false",
                window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
            )
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun navigateToSniperMode_withKeepScreenOnFalse_retainsWakeLockAcrossPauseResume_andClearsOnNavigateBack() {
        fakeRepo.emit(UserSettings(keepScreenOn = false, startScreen = AppStartScreen.TARGET_ANALYSIS))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            settle()
            val window = controller.get().window
            assertFalse(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)

            // Navigate to SniperMode via app://sniper
            controller.newIntent(Intent(Intent.ACTION_VIEW, Uri.parse("app://sniper")))
            settle()
            assertScreenDisplayed(R.string.sniper_hud_title)
            assertTrue(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)

            // Pause and resume while on SniperMode with global keepScreenOn = false
            controller.pause()
            settle()
            controller.resume()
            settle()
            assertTrue(
                "FLAG_KEEP_SCREEN_ON must remain set on app://sniper after pause/resume when global keepScreenOn is false",
                window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
            )

            // Navigating back to TargetAnalysis must clear SniperMode's wake lock
            controller.get().onBackPressedDispatcher.onBackPressed()
            settle()
            assertScreenDisplayed(R.string.app_title)
            assertFalse(
                "FLAG_KEEP_SCREEN_ON must be cleared after exiting SniperMode when global keepScreenOn is false",
                window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
            )
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun togglingGlobalKeepScreenOn_falseToTrueToFalse_whileInSniperMode_retainsWakeLock() {
        fakeRepo.emit(UserSettings(keepScreenOn = false, startScreen = AppStartScreen.SNIPER_MODE))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            settle()
            val window = controller.get().window
            assertScreenDisplayed(R.string.sniper_hud_title)
            assertTrue(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)

            fakeRepo.emit(UserSettings(keepScreenOn = true, startScreen = AppStartScreen.SNIPER_MODE))
            settle()
            assertTrue(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)

            fakeRepo.emit(UserSettings(keepScreenOn = false, startScreen = AppStartScreen.SNIPER_MODE))
            settle()
            assertTrue(
                "FLAG_KEEP_SCREEN_ON must remain set in SniperMode after toggling global keepScreenOn false -> true -> false",
                window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0
            )
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun hitFactorLaunchedAsRoot_hidesDoneButtonAndExposesDrawerMenu() {
        fakeRepo.emit(UserSettings(startScreen = AppStartScreen.HIT_FACTOR))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            settle()
            assertScreenDisplayed(R.string.hit_factor_title)
            composeRule.onNodeWithContentDescription(context.getString(R.string.cd_open_side_menu)).assertIsDisplayed()
            assertTrue(
                composeRule.onAllNodesWithText(context.getString(R.string.shot_timer_done))
                    .fetchSemanticsNodes().isEmpty()
            )
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun navigateDrawerRoute_anchorsToConfiguredRootDestination() {
        val backStack = mutableListOf<NavKey>(AppDestinations.BallisticTable, AppDestinations.Settings)
        navigateDrawerRoute(
            backStack = backStack,
            currentRoute = AppDestinations.Settings,
            destinationRoute = AppDestinations.ShotTimer,
            rootDestination = AppDestinations.BallisticTable
        )
        assertEquals(listOf(AppDestinations.BallisticTable, AppDestinations.ShotTimer), backStack)

        // Favorites from non-root keeps caller on stack
        navigateDrawerRoute(
            backStack = backStack,
            currentRoute = AppDestinations.ShotTimer,
            destinationRoute = AppDestinations.Favorites,
            rootDestination = AppDestinations.BallisticTable
        )
        assertEquals(
            listOf(AppDestinations.BallisticTable, AppDestinations.ShotTimer, AppDestinations.Favorites),
            backStack
        )

        // Selecting root destination clears back to rootDestination
        navigateDrawerRoute(
            backStack = backStack,
            currentRoute = AppDestinations.Favorites,
            destinationRoute = AppDestinations.BallisticTable,
            rootDestination = AppDestinations.BallisticTable
        )
        assertEquals(listOf(AppDestinations.BallisticTable), backStack)
    }
}
