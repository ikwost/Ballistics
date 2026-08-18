package com.eli.testai.ui.ballistics

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.eli.testai.domain.model.AngularCorrectionUnit
import com.eli.testai.domain.model.BallisticTrajectoryParams
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.domain.util.BallisticTrajectoryMath
import org.junit.Rule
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
    fun `displays success trajectory table content when state is success`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 900f,
            ballisticCoefficientG1 = 0.245f,
            unitSystem = TrajectoryUnitSystem.METRIC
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
}



