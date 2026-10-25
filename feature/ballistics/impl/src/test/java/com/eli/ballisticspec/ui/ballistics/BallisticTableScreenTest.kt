package com.eli.ballisticspec.ui.ballistics

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.domain.util.BallisticTrajectoryMath
import org.junit.Rule
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BallisticTableScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `displays loading indicator when UI state is loading`() {
        composeTestRule.setContent {
            BallisticTableScreen(
                uiState = BallisticTableUiState.Loading,
                snackbarHostState = SnackbarHostState(),
                onNavigateBack = {},
                onAction = {},
                onShareTable = {}
            )
        }

        composeTestRule.onNodeWithText("Ballistic Trajectory Table").assertIsDisplayed()
    }

    @Test
    fun `calculation error keeps zero editor actionable`() {
        var selectedDistance: Float? = null
        composeTestRule.setContent {
            BallisticTableScreen(
                uiState = BallisticTableUiState.Error(
                    "Failed to calculate trajectory.",
                    BallisticTrajectoryParams(zeroDistance = 1f, sightHeightInches = 10f)
                ),
                snackbarHostState = SnackbarHostState(),
                onNavigateBack = {},
                onAction = { action ->
                    if (action is BallisticTableUiAction.UpdateZeroDistance) {
                        selectedDistance = action.distance
                    }
                },
                onShareTable = {}
            )
        }

        composeTestRule.onNodeWithText("Failed to calculate trajectory.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ammunition & Rifle Parameters").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Zero Distance: 1 yd").performClick()
        composeTestRule.onNodeWithText("100 yd").performClick()
        assertEquals(100f, selectedDistance)
    }

    @Test
    fun `calculation error exposes removal of the failed custom distance`() {
        var removedDistance: Float? = null
        composeTestRule.setContent {
            BallisticTableScreen(
                uiState = BallisticTableUiState.Error(
                    "",
                    BallisticTrajectoryParams(customDistances = listOf(100_000f))
                ),
                snackbarHostState = SnackbarHostState(),
                onNavigateBack = {},
                onAction = { action ->
                    if (action is BallisticTableUiAction.RemoveCustomDistance) {
                        removedDistance = action.distance
                    }
                },
                onShareTable = {}
            )
        }

        composeTestRule.onNodeWithText("Failed to calculate trajectory.").assertIsDisplayed()
        composeTestRule.onNodeWithText("100000 yd Delete").performScrollTo().performClick()
        assertEquals(100_000f, removedDistance)
    }

    @Test
    fun `displays success trajectory table content when state is success`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 900f,
            ballisticCoefficientG1 = 0.245f,
            unitSystem = com.eli.ballisticspec.core.model.MeasurementUnitSystem.METRIC
        )
        val result = BallisticTrajectoryMath.calculateTrajectory(params)

        val successState = BallisticTableUiState.Success(
            params = params,
            result = result,
            selectedCorrectionUnit = AngularCorrectionUnit.MOA
        )

        composeTestRule.setContent {
            BallisticTableScreen(
                uiState = successState,
                snackbarHostState = SnackbarHostState(),
                onNavigateBack = {},
                onAction = {},
                onShareTable = {}
            )
        }

        composeTestRule.onNodeWithText("Ballistic Trajectory Table").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ammunition & Rifle Parameters").assertIsDisplayed()
    }

    @Test
    fun `muzzle velocity textfield is not in error state on start with default parameters`() {
        val params = BallisticTrajectoryParams()
        val result = BallisticTrajectoryMath.calculateTrajectory(params)

        val successState = BallisticTableUiState.Success(
            params = params,
            result = result,
            selectedCorrectionUnit = AngularCorrectionUnit.MOA
        )

        composeTestRule.setContent {
            com.eli.ballisticspec.ui.ballistics.components.BallisticTableSetupCard(
                state = successState,
                onAction = {}
            )
        }

        // Expand Advanced Parameters
        composeTestRule.onNodeWithText("Advanced Parameters").performClick()
        composeTestRule.waitForIdle()

        // Check if there is an error node or what is displayed for Muzzle Velocity
        composeTestRule.onNodeWithText("Muzzle Velocity").assertExists()
        composeTestRule.onNodeWithContentDescription("Out of range").assertDoesNotExist()
    }

    @Test
    fun `muzzle velocity textfield is not in error state in Arabic locale`() {
        val originalLocale = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale("ar"))
            val params = BallisticTrajectoryParams()
            val result = BallisticTrajectoryMath.calculateTrajectory(params)

            val successState = BallisticTableUiState.Success(
                params = params,
                result = result,
                selectedCorrectionUnit = AngularCorrectionUnit.MOA
            )

            composeTestRule.setContent {
                com.eli.ballisticspec.ui.ballistics.components.BallisticTableSetupCard(
                    state = successState,
                    onAction = {}
                )
            }

            composeTestRule.onNodeWithText("Advanced Parameters").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithText("Muzzle Velocity").assertExists()
            composeTestRule.onNodeWithContentDescription("Out of range").assertDoesNotExist()
        } finally {
            java.util.Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun `muzzle velocity textfield is not in error state in Metric unit system`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 930f,
            unitSystem = com.eli.ballisticspec.core.model.MeasurementUnitSystem.METRIC
        )
        val result = BallisticTrajectoryMath.calculateTrajectory(params)

        val successState = BallisticTableUiState.Success(
            params = params,
            result = result,
            selectedCorrectionUnit = AngularCorrectionUnit.MOA
        )

        composeTestRule.setContent {
            com.eli.ballisticspec.ui.ballistics.components.BallisticTableSetupCard(
                state = successState,
                onAction = {}
            )
        }

        composeTestRule.onNodeWithText("Advanced Parameters").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Muzzle Velocity").assertExists()
        composeTestRule.onNodeWithContentDescription("Out of range").assertDoesNotExist()
    }

    @Test
    fun `muzzle velocity shows error when out of bounds in imperial`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 20f // ~65 fps, below 100 fps minimum
        )
        // This is an editor-only validation test; 20 m/s cannot have a valid trajectory.
        val result = BallisticTrajectoryMath.calculateTrajectory(BallisticTrajectoryParams())

        val successState = BallisticTableUiState.Success(
            params = params,
            result = result,
            selectedCorrectionUnit = AngularCorrectionUnit.MOA
        )

        composeTestRule.setContent {
            com.eli.ballisticspec.ui.ballistics.components.BallisticTableSetupCard(
                state = successState,
                onAction = {}
            )
        }

        composeTestRule.onNodeWithText("Advanced Parameters").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Out of range").assertExists()
    }

    @Test
    fun `muzzle velocity shows error when out of bounds in metric`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 20f, // below 30 m/s minimum
            unitSystem = com.eli.ballisticspec.core.model.MeasurementUnitSystem.METRIC
        )
        val result = BallisticTrajectoryMath.calculateTrajectory(BallisticTrajectoryParams())

        val successState = BallisticTableUiState.Success(
            params = params,
            result = result,
            selectedCorrectionUnit = AngularCorrectionUnit.MOA
        )

        composeTestRule.setContent {
            com.eli.ballisticspec.ui.ballistics.components.BallisticTableSetupCard(
                state = successState,
                onAction = {}
            )
        }

        composeTestRule.onNodeWithText("Advanced Parameters").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Out of range").assertExists()
    }
}
