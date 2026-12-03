package com.eli.ballisticspec

import android.app.LocaleManager
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.di.OverrideSettingsAndroidAppGraph
import com.eli.ballisticspec.di.TestMetroApplication
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.ui.settings.SettingsUiAction
import com.eli.ballisticspec.ui.settings.SettingsUiState
import com.eli.ballisticspec.ui.settings.SettingsViewModel
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestMetroApplication::class)
class SettingsMetroWiringTest {
    @get:Rule val composeRule = createEmptyComposeRule()

    private val initial = UserSettings(
        themeMode = ThemeMode.NIGHT_VISION,
        nightVisionColor = NightVisionColor.AMBER,
        keepScreenOn = true,
        startScreen = AppStartScreen.FAVORITES
    )
    private val repository = RecordingSettingsRepository(initial)
    private val app: TestMetroApplication get() = ApplicationProvider.getApplicationContext()

    @Before
    fun startTestGraph() {
        app.customAppGraph = createGraphFactory<OverrideSettingsAndroidAppGraph.Factory>().create(
            applicationContext = app,
            userSettingsRepository = repository,
        )
    }

    @After
    fun stopTestGraph() {
        app.customAppGraph?.applicationScope?.cancel()
        app.reset()
    }

    @Test
    fun settingsRouteWritesThroughOneRepositoryAndAppliesCommittedLanguage() {
        withSettingsRoute { activity, viewModel ->
            assertSame(repository, app.appGraph.userSettingsRepository)
            assertEquals(initial, (viewModel.uiState.value as SettingsUiState.Success).userSettings)
            val localeManager = activity.getSystemService(LocaleManager::class.java)

            viewModel.onAction(SettingsUiAction.SelectLanguage(AppLanguage.ENGLISH_UK))
            settle()
            assertEquals(initial.copy(language = AppLanguage.ENGLISH_UK), repository.userSettings.value)
            assertEquals("en-GB", localeManager.applicationLocales.toLanguageTags())

            viewModel.onAction(SettingsUiAction.SelectThemeMode(ThemeMode.DARK))
            settle()
            assertEquals(initial.copy(language = AppLanguage.ENGLISH_UK, themeMode = ThemeMode.DARK), repository.userSettings.value)

            viewModel.onAction(SettingsUiAction.SelectLanguage(AppLanguage.SYSTEM))
            settle()
            assertEquals(initial.copy(themeMode = ThemeMode.DARK), repository.userSettings.value)
            assertTrue(localeManager.applicationLocales.isEmpty)
            assertEquals(3, repository.attempts)
        }
    }

    @Test
    fun failedPortableWriteQueuesOnlyTheLocalErrorAndAcknowledgesItsId() {
        withSettingsRoute { _, viewModel ->
            repository.failWrites = true
            viewModel.onAction(SettingsUiAction.SelectThemeMode(ThemeMode.LIGHT))
            settle()

            val message = (viewModel.uiState.value as SettingsUiState.Success).userMessages.single()
            assertEquals(AppSnackbar.Settings.SaveFailed, message.snackbar)
            assertEquals(SnackbarVisualType.ERROR, message.snackbar.visualType)
            assertEquals(initial, repository.userSettings.value)
            assertEquals(1, repository.attempts)
            assertTrue(app.appGraph.appSnackbarManager.messages.value.isEmpty())

            viewModel.onAction(SettingsUiAction.MessageConsumed(message.id + 1))
            settle()
            assertEquals(message, (viewModel.uiState.value as SettingsUiState.Success).userMessages.single())
            viewModel.onAction(SettingsUiAction.MessageConsumed(message.id))
            settle()
            assertTrue((viewModel.uiState.value as SettingsUiState.Success).userMessages.isEmpty())
        }
    }

    private fun withSettingsRoute(assertions: (MainActivity, SettingsViewModel) -> Unit) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("app://settings"))
        val controller = Robolectric.buildActivity(MainActivity::class.java, intent).setup()
        try {
            settle()
            val activity = controller.get()
            val titles = composeRule.onAllNodesWithText(activity.getString(R.string.settings_title))
            assertTrue(titles.fetchSemanticsNodes().indices.any { titles[it].isDisplayed() })
            composeRule.onNodeWithText(activity.getString(R.string.theme_mode_label)).assertIsDisplayed()
            val viewModel = ViewModelProvider(
                activity,
                app.appGraph.metroViewModelFactory,
            )[SettingsViewModel::class.java]
            assertions(activity, viewModel)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    private fun settle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private class RecordingSettingsRepository(private val initial: UserSettings) : UserSettingsRepository {
        override val userSettings = MutableStateFlow(initial)
        var attempts = 0
            private set
        var failWrites = false

        override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
            attempts++
            check(!failWrites) { "Settings write failed" }
            userSettings.value = transform(userSettings.value)
        }

        override suspend fun resetToDefaults() {
            userSettings.value = initial
        }
    }
}
