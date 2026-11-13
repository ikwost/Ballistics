package com.eli.ballisticspec.ui.sniper

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.ReticleType
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.model.TransonicState
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.feature.sniper.ui.SniperHudRoute
import com.eli.ballisticspec.feature.sniper.ui.SniperHudScreen
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel
import com.eli.ballisticspec.feature.sniper.ui.StageCountdownClock
import com.eli.ballisticspec.feature.sniper.ui.components.SniperHudLandscapeLayout
import com.eli.ballisticspec.feature.sniper.ui.components.SniperHudPortraitLayout
import com.eli.ballisticspec.feature.sniper.ui.components.TacticalDualInputDeck
import com.eli.ballisticspec.feature.sniper.ui.components.TacticalOpticContainer
import com.eli.ballisticspec.ui.navigation.AppDestinations
import com.eli.ballisticspec.ui.navigation.navigateDrawerRoute
import com.eli.ballisticspec.ui.navigation.navigateMatchToSniperHud
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperPhase3ContractTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun sampleDeckState(): SniperUiState = SniperUiState(
        isMetric = true,
        windSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
        windBracket = WindBracket(
            speedAverageMps = 4.5f,
            speedGustMps = 6.3f,
            directionClockHour = 3.0f
        )
    )

    @Test
    fun tacticalDualInputDeckStacksBelow560Dp() {
        rule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(400.dp)) {
                    TacticalDualInputDeck(
                        uiState = sampleDeckState(),
                        isMetric = true,
                        targetDistM = 500f,
                        targetDistDisplay = 500,
                        targetDistYards = 547,
                        unitSymbol = "m",
                        onAction = {},
                        onOpenRangeInputSheet = {},
                        onOpenWindSetupSheet = {}
                    )
                }
            }
        }
        val rangeBounds = rule.onNodeWithText("500", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val windBounds = rule.onNodeWithText("10.1", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Range ($rangeBounds) must stack above Wind ($windBounds) below 560dp",
            rangeBounds.bottom <= windBounds.top
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w700dp-h900dp")
    fun tacticalDualInputDeckUsesSideBySideAt560Dp() {
        rule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(560.dp)) {
                    TacticalDualInputDeck(
                        uiState = sampleDeckState(),
                        isMetric = true,
                        targetDistM = 500f,
                        targetDistDisplay = 500,
                        targetDistYards = 547,
                        unitSymbol = "m",
                        onAction = {},
                        onOpenRangeInputSheet = {},
                        onOpenWindSetupSheet = {}
                    )
                }
            }
        }
        val rangeBounds = rule.onNodeWithText(context.getString(R.string.sniper_target_range_tab), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val windTopBounds = rule.onNodeWithText(context.getString(R.string.sniper_wind_crosswind_right_to_left), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Range ($rangeBounds) must sit to the left of Wind ($windTopBounds) at 560dp",
            rangeBounds.right <= windTopBounds.left
        )
        assertTrue(
            "Range ($rangeBounds) and Wind ($windTopBounds) top rows must align horizontally in 50/50 Row at 560dp",
            rangeBounds.top < windTopBounds.bottom && windTopBounds.top < rangeBounds.bottom
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w700dp-h900dp")
    fun tacticalDualInputDeckStacksAt560DpUnderLargeFontScale() {
        rule.setContent {
            MaterialTheme {
                val baseDensity = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density = baseDensity.density, fontScale = 1.5f)
                ) {
                    Box(modifier = Modifier.width(560.dp)) {
                        TacticalDualInputDeck(
                            uiState = sampleDeckState(),
                            isMetric = true,
                            targetDistM = 500f,
                            targetDistDisplay = 500,
                            targetDistYards = 547,
                            unitSymbol = "m",
                            onAction = {},
                            onOpenRangeInputSheet = {},
                            onOpenWindSetupSheet = {}
                        )
                    }
                }
            }
        }
        val rangeBounds = rule.onNodeWithText("500", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val windBounds = rule.onNodeWithText("10.1", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Range ($rangeBounds) must stack above Wind ($windBounds) at fontScale 1.5x",
            rangeBounds.bottom <= windBounds.top
        )
    }

    @Test
    fun hudInlineWeatherBannersShowLoadingAndDispatchRetryAndDismiss() {
        val actions = mutableListOf<SniperUiAction>()
        val queryingText = context.getString(R.string.sniper_weather_querying)
        val retryText = context.getString(R.string.action_retry)
        val dismissText = context.getString(R.string.action_dismiss)

        val state = mutableStateOf(
            SniperUiState(
                isFetchingOnlineWeather = true,
                weatherErrorMessage = null
            )
        )

        rule.setContent {
            MaterialTheme {
                SniperHudScreen(
                    uiState = state.value,
                    onAction = actions::add,
                    onNavigateBack = {}
                )
            }
        }

        rule.onNodeWithText(queryingText).assertIsDisplayed()

        rule.runOnIdle {
            state.value = SniperUiState(
                isFetchingOnlineWeather = false,
                weatherErrorMessage = UiText.DynamicString("Weather offline")
            )
        }

        rule.onNodeWithText(queryingText).assertDoesNotExist()
        rule.onNodeWithText("Weather offline").assertIsDisplayed()
        rule.onNodeWithText(retryText).performClick()
        rule.onNodeWithText(dismissText).performClick()
        assertEquals(
            listOf(SniperUiAction.FetchOnlineWeather, SniperUiAction.DismissWeatherError),
            actions
        )
    }

    @Test
    fun sniperHudRouteConsumesPendingMatchStageTargetsOnce() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            val observeProfile = mockk<ObserveActiveProfileUseCase>()
            every { observeProfile() } returns flowOf(
                ShootingProfile(
                    id = "p1",
                    title = "Test Rifle",
                    distanceYards = 100f,
                    caliberName = "308_WIN",
                    unitSymbol = "INCHES",
                    turretIncrementName = "MIL_TENTH",
                    rifleName = "Test",
                    bulletGrain = "175",
                    velocityFps = "2600",
                    dragModelName = "G7",
                    ballisticCoefficient = 0.243f,
                    zeroDistanceYards = 100f,
                    defaultReticleId = "mil_dot"
                )
            )
            val sensorRepo = mockk<DeviceSensorRepository>()
            every { sensorRepo.observeSensors() } returns flowOf(
                DeviceSensorSnapshot(1013.25f, 0f, 0f, isBarometerAvailable = false)
            )
            val weatherRepo = mockk<WeatherRepository>(relaxed = true)
            val vm = SniperViewModel(
                observeActiveProfileUseCase = observeProfile,
                calculateSniperSolutionUseCase = CalculateSniperSolutionUseCase(dispatcher),
                getReticleDefinitionsUseCase = GetReticleDefinitionsUseCase(),
                deviceSensorRepository = sensorRepo,
                fetchOnlineAtmosphericDataUseCase = FetchOnlineAtmosphericDataUseCase(weatherRepo, dispatcher),
                defaultDispatcher = dispatcher,
                stageCountdownClock = object : StageCountdownClock {
                    override fun elapsedRealtimeMillis() = dispatcher.scheduler.currentTime
                }
            )
            val consumed = mutableListOf<Long>()
            val stageEntries = listOf(
                TargetEntry(
                    id = "e1", cardId = "c1", label = "Tgt A", distanceMeters = 350f,
                    inclinationDegrees = 0f, azimuthDegrees = 0f, windSpeedMps = 2f,
                    windDirectionClock = 3f, targetWidthCm = 30f, targetHeightCm = 30f,
                    targetShape = "CIRCLE", sortOrder = 0
                ),
                TargetEntry(
                    id = "e2", cardId = "c1", label = "Tgt B", distanceMeters = 620f,
                    inclinationDegrees = 2f, azimuthDegrees = 0f, windSpeedMps = 4f,
                    windDirectionClock = 9f, targetWidthCm = 40f, targetHeightCm = 40f,
                    targetShape = "CIRCLE", sortOrder = 1
                )
            )

            rule.setContent {
                MaterialTheme {
                    SniperHudRoute(
                        onNavigateBack = {},
                        pendingStageTargets = stageEntries,
                        pendingStageRequestId = 7L,
                        onPendingStageTargetsConsumed = { consumed.add(it) },
                        viewModel = vm
                    )
                }
            }
            dispatcher.scheduler.advanceUntilIdle()
            rule.waitForIdle()

            assertEquals(listOf(7L), consumed)
            assertEquals(listOf("Tgt A", "Tgt B"), vm.uiState.value.rangeCardTargets.map { it.name })
            assertEquals("e1", vm.uiState.value.activeTargetId)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun drawerNavigationPreservesNonHomeCallerForFavoritesAndRestoresOnPop() {
        val stack = mutableListOf<NavKey>(AppDestinations.TargetAnalysis, AppDestinations.SniperMode)
        navigateDrawerRoute(stack, AppDestinations.SniperMode, AppDestinations.Favorites)
        assertEquals(
            listOf<NavKey>(AppDestinations.TargetAnalysis, AppDestinations.SniperMode, AppDestinations.Favorites),
            stack
        )

        // Simulates onProfileApplied popping 1 entry back to SniperMode caller
        stack.removeLastOrNull()
        assertEquals(listOf<NavKey>(AppDestinations.TargetAnalysis, AppDestinations.SniperMode), stack)

        // Navigating to a non-Favorites drawer destination uses top-level navigation
        navigateDrawerRoute(stack, AppDestinations.SniperMode, AppDestinations.MatchManagement)
        assertEquals(listOf<NavKey>(AppDestinations.TargetAnalysis, AppDestinations.MatchManagement), stack)
    }

    @Test
    fun matchToSniperHudHandoffPushesOrUnwindsWithoutDuplicatingSniperDestination() {
        val freshStack = mutableListOf<NavKey>(AppDestinations.TargetAnalysis, AppDestinations.MatchManagement)
        navigateMatchToSniperHud(freshStack)
        assertEquals(
            listOf<NavKey>(AppDestinations.TargetAnalysis, AppDestinations.MatchManagement, AppDestinations.SniperMode),
            freshStack
        )

        val existingSniperStack = mutableListOf<NavKey>(
            AppDestinations.TargetAnalysis,
            AppDestinations.SniperMode,
            AppDestinations.MatchManagement
        )
        navigateMatchToSniperHud(existingSniperStack)
        assertEquals(
            listOf<NavKey>(AppDestinations.TargetAnalysis, AppDestinations.SniperMode),
            existingSniperStack
        )
    }

    @Test
    fun simulateShotButtonStaysEnabledDuringMotionStaleSolutionInPortraitAndLandscape() {
        val sampleSolution = SniperFiringSolution(
            elevationMil = 2.5f,
            elevationMoa = 8.6f,
            dialClicksElevation = 25,
            linearDropCm = 125f,
            linearDropInches = 49f,
            windageMilAvg = 0.8f,
            windageMoaAvg = 2.75f,
            dialClicksWindageAvg = 8,
            windageMilGust = 1.2f,
            windageMoaGust = 4.1f,
            dialClicksWindageGust = 12,
            flightTimeSeconds = 1.25f,
            remainingVelocityMps = 620f,
            remainingVelocityFps = 2034f,
            remainingVelocityMach = 1.82f,
            kineticEnergyJoules = 1800f,
            kineticEnergyFtLbs = 1327f,
            transonicState = TransonicState.SUPERSONIC
        )
        val baseLabel = context.getString(R.string.sniper_simulate_shot_cd)
        val tofLabel = "$baseLabel (${context.getString(R.string.sniper_flight_time_format, "1.25s")})"
        val unavailableLabel = "$baseLabel (${context.getString(R.string.sniper_solution_unavailable)})"
        val isLandscape = mutableStateOf(false)
        val uiState = mutableStateOf(SniperUiState(isMetric = true, solution = sampleSolution))
        val triggeredActions = mutableListOf<SniperUiAction>()

        rule.setContent {
            MaterialTheme {
                if (isLandscape.value) {
                    Box(modifier = Modifier.requiredSize(800.dp, 400.dp)) {
                        SniperHudLandscapeLayout(
                            uiState = uiState.value,
                            isMetric = true,
                            targetDistM = 500f,
                            targetDistDisplay = 500,
                            targetDistYards = 547,
                            unitSymbol = "m",
                            onAction = triggeredActions::add,
                            onOpenRangeInputSheet = {},
                            onOpenReticlePicker = {}
                        )
                    }
                } else {
                    Box(modifier = Modifier.requiredSize(360.dp, 800.dp)) {
                        SniperHudPortraitLayout(
                            uiState = uiState.value,
                            isMetric = true,
                            targetDistM = 500f,
                            targetDistDisplay = 500,
                            targetDistYards = 547,
                            unitSymbol = "m",
                            onAction = triggeredActions::add,
                            onOpenRangeInputSheet = {},
                            onOpenReticlePicker = {}
                        )
                    }
                }
            }
        }

        for (landscape in listOf(false, true)) {
            rule.runOnIdle {
                isLandscape.value = landscape
                uiState.value = SniperUiState(isMetric = true, solution = sampleSolution)
            }
            val steadyNode = rule.onNodeWithText(tofLabel)
            if (landscape) steadyNode.performScrollTo()
            steadyNode.assertIsDisplayed().assertIsEnabled()
            rule.onNodeWithText(unavailableLabel).assertDoesNotExist()

            // Motion recalculation moves active solution to staleSolution while keeping isCalculatingSolution = false
            rule.runOnIdle {
                uiState.value = SniperUiState(
                    isMetric = true,
                    solution = null,
                    staleSolution = sampleSolution,
                    isCalculatingSolution = false
                )
            }
            val staleMotionNode = rule.onNodeWithText(tofLabel)
            if (landscape) staleMotionNode.performScrollTo()
            staleMotionNode.assertIsDisplayed().assertIsEnabled().performClick()
            rule.onNodeWithText(unavailableLabel).assertDoesNotExist()

            // Discrete recalculation clears displaySolution and flags isCalculatingSolution = true
            rule.runOnIdle {
                uiState.value = SniperUiState(
                    isMetric = true,
                    solution = null,
                    staleSolution = null,
                    isCalculatingSolution = true
                )
            }
            val discretePendingNode = rule.onNodeWithText(unavailableLabel)
            if (landscape) discretePendingNode.performScrollTo()
            discretePendingNode.assertIsDisplayed().assertIsNotEnabled()
            rule.onNodeWithText(tofLabel).assertDoesNotExist()
        }
        assertEquals(
            listOf(SniperUiAction.TriggerShotSimulation, SniperUiAction.TriggerShotSimulation),
            triggeredActions
        )
    }

    @Test
    fun tacticalOpticHeaderAndContainerStayFixedAcrossThreeDigitCantAngles() {
        val reticle = ReticleDefinition("mil", "Mil-Dot", ReticleType.MIL_DOT, isFirstFocalPlane = true)
        val widthDp = mutableStateOf(344.dp) // 360dp screen minus 16dp outer viewer padding
        val cantDegrees = mutableStateOf(-0.2f)
        val reticleLabel = context.getString(R.string.sniper_mode_reticle)

        rule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(widthDp.value)) {
                    TacticalOpticContainer(
                        uiState = SniperUiState(
                            selectedReticle = reticle,
                            targetInput = SniperTargetInput(cantAngleDegrees = cantDegrees.value)
                        ),
                        isMetric = true,
                        onAction = {},
                        onOpenReticlePicker = {},
                        modifier = Modifier.testTag("optic_container"),
                        isBoundedHeight = false
                    )
                }
            }
        }

        rule.onNodeWithText("-180.0°").assertDoesNotExist()
        for (containerWidth in listOf(344.dp, 280.dp)) {
            rule.runOnIdle {
                widthDp.value = containerWidth
                cantDegrees.value = -0.2f
            }
            val baselineContainer = rule.onNodeWithTag("optic_container").fetchSemanticsNode().boundsInRoot
            val baselineFfp = rule.onNodeWithText("FFP").fetchSemanticsNode().boundsInRoot
            val baselineReticleTab = rule.onNodeWithText(reticleLabel, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            if (containerWidth == 344.dp) {
                assertTrue(
                    "Standard 360dp width should keep FFP ($baselineFfp) on same row as tabs ($baselineReticleTab)",
                    kotlin.math.abs(baselineFfp.center.y - baselineReticleTab.center.y) < 12f
                )
            }

            for (cant in listOf(-12.3f, -100.2f, -179.9f, 100.0f, 0.0f)) {
                rule.runOnIdle { cantDegrees.value = cant }
                val currentContainer = rule.onNodeWithTag("optic_container").fetchSemanticsNode().boundsInRoot
                val currentFfp = rule.onNodeWithText("FFP").fetchSemanticsNode().boundsInRoot
                assertEquals(
                    "Container rectangle height must not jump at cant=$cant (width=$containerWidth)",
                    baselineContainer,
                    currentContainer
                )
                assertEquals(
                    "FFP badge position must not jump at cant=$cant (width=$containerWidth)",
                    baselineFfp,
                    currentFfp
                )
            }
        }
    }
}
