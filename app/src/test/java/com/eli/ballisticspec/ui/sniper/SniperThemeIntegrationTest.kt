package com.eli.ballisticspec.ui.sniper

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalNightVisionActive
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.ui.mapper.toDesignSystemPalette
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.feature.sniper.ui.SniperHudRoute
import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel
import com.eli.ballisticspec.feature.sniper.ui.StageCountdownClock
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-mdpi")
class SniperThemeIntegrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private val settingsFlow = MutableStateFlow(UserSettings())

    private val fakeSettingsRepository = object : UserSettingsRepository {
        override val userSettings = settingsFlow
        override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
            settingsFlow.value = transform(settingsFlow.value)
        }
        override suspend fun resetToDefaults() {
            settingsFlow.value = UserSettings()
        }
    }

    private fun createViewModel(): SniperViewModel {
        val observeActiveProfileUseCase = mockk<ObserveActiveProfileUseCase>()
        every { observeActiveProfileUseCase() } returns flowOf(
            ShootingProfile(
                id = "prof-sniper",
                title = "308 Match",
                distanceYards = 100f,
                caliberName = "308_WIN",
                unitSymbol = "INCHES",
                turretIncrementName = "MIL_TENTH",
                rifleName = "R700",
                bulletGrain = "175",
                velocityFps = "2600",
                dragModelName = "G7",
                ballisticCoefficient = 0.243f,
                zeroDistanceYards = 100f,
                defaultReticleId = "mil_dot"
            )
        )
        val sensorRepo = mockk<DeviceSensorRepository>()
        every { sensorRepo.observeSensors() } returns flowOf(DeviceSensorSnapshot(isBarometerAvailable = true))
        val weatherRepo = mockk<WeatherRepository>(relaxed = true)

        return SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = CalculateSniperSolutionUseCase(testDispatcher),
            getReticleDefinitionsUseCase = GetReticleDefinitionsUseCase(),
            deviceSensorRepository = sensorRepo,
            fetchOnlineAtmosphericDataUseCase = FetchOnlineAtmosphericDataUseCase(weatherRepo),
            defaultDispatcher = testDispatcher,
            userSettingsRepository = fakeSettingsRepository,
            stageCountdownClock = object : StageCountdownClock {
                override fun elapsedRealtimeMillis() = 0L
            }
        )
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun sniperHudHasNoNightVisionToggleAndFollowsAppWideThemeAndColors() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val viewModel = createViewModel()
        var observedScheme: ColorScheme? = null
        var observedNvActive = false

        composeRule.setContent {
            val settings by settingsFlow.collectAsState()
            val isNightVision = settings.themeMode == ThemeMode.NIGHT_VISION
            val isDark = settings.themeMode == ThemeMode.DARK || isNightVision

            BallisticSpecTheme(
                darkTheme = isDark,
                nightVision = isNightVision,
                nightVisionPalette = settings.nightVisionColor.toDesignSystemPalette()
            ) {
                observedScheme = MaterialTheme.colorScheme
                observedNvActive = LocalNightVisionActive.current
                SniperHudRoute(
                    onNavigateBack = {},
                    viewModel = viewModel
                )
            }
        }

        composeRule.waitForIdle()

        // 1. No separate Night Vision toggle exists in Sniper Mode HUD top bar
        composeRule.onNodeWithContentDescription("Toggle Night Vision Mode").assertDoesNotExist()
        composeRule.onNodeWithContentDescription(context.getString(R.string.sniper_sensors_weather_cd)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.sniper_mission_tools_cd)).assertIsDisplayed()

        // 2. Light mode baseline
        composeRule.runOnIdle {
            settingsFlow.value = UserSettings(themeMode = ThemeMode.LIGHT)
        }
        composeRule.waitForIdle()
        assertFalse(observedNvActive)
        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.themeMode)
        val lightPixel = composeRule.onRoot().captureToImage().toPixelMap()[10, 10]

        // 3. Dark mode baseline
        composeRule.runOnIdle {
            settingsFlow.value = UserSettings(themeMode = ThemeMode.DARK)
        }
        composeRule.waitForIdle()
        assertFalse(observedNvActive)
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)
        val darkPixel = composeRule.onRoot().captureToImage().toPixelMap()[10, 10]
        assertNotEquals("Sniper HUD rendered surface must change between Light and Dark", lightPixel, darkPixel)

        // 4. Night Vision mode across every NightVisionColor updates ViewModel, ColorScheme, and rendered HUD
        val nvSurfacePixels = mutableMapOf<NightVisionColor, Color>()
        for (color in NightVisionColor.entries) {
            composeRule.runOnIdle {
                settingsFlow.value = UserSettings(
                    themeMode = ThemeMode.NIGHT_VISION,
                    nightVisionColor = color
                )
            }
            composeRule.waitForIdle()

            assertTrue(observedNvActive)
            assertEquals(ThemeMode.NIGHT_VISION, viewModel.uiState.value.themeMode)
            assertEquals(color, viewModel.uiState.value.nightVisionColor)
            assertEquals(Color(color.hex), observedScheme?.primary)
            assertEquals(Color.Black, observedScheme?.background)

            // Sample top-bar surface pixel inside SniperHudScreen (ensures no local theme override!)
            val topBarPixel = composeRule.onRoot().captureToImage().toPixelMap()[200, 10]
            assertEquals(observedScheme?.surface, topBarPixel)
            nvSurfacePixels[color] = topBarPixel
        }

        assertEquals(
            "Each Night Vision color option must change Sniper HUD rendered surface tint",
            NightVisionColor.entries.size,
            nvSurfacePixels.values.toSet().size
        )
    }
}
