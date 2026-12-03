package com.eli.ballisticspec.ui.sniper

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.model.WezSimulationResult
import com.eli.ballisticspec.feature.sniper.ui.components.WezSimulationSheet
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WezResultContextTest {
    @get:Rule val composeRule = createComposeRule()

    private fun completedResult() = WezSimulationResult(
        hitsCount = 600,
        hitProbabilityPercent = 60f,
        dangerSpaceMeters = 12f,
        primaryMissFactor = "Wind",
        elevationSpreadCm = 2f,
        windageSpreadCm = 2f,
        impactCoordinatesPacked = floatArrayOf(0f, 0f)
    )

    @Test fun changingTargetShapeHidesProbabilityFromEarlierSimulation() {
        val result = mutableStateOf<WezSimulationResult?>(null)
        composeRule.setContent {
            WezSimulationSheet(
                simulationResult = result.value,
                onRunSimulation = { _, _ -> result.value = completedResult() },
                onDismiss = {}
            )
        }
        composeRule.onNodeWithText("Run 1,000-Shot Monte Carlo WEZ").performScrollTo().performClick()
        composeRule.onNodeWithText("60.0%").assertExists()
        composeRule.onNodeWithText("IPSC A-Zone").performScrollTo().performClick()
        composeRule.onNodeWithText("60.0%").assertDoesNotExist()
    }

    @Test fun reopeningSheetDoesNotClaimStoredProbabilityForResetControls() {
        val result = mutableStateOf<WezSimulationResult?>(null)
        val open = mutableStateOf(true)
        composeRule.setContent {
            if (open.value) {
                WezSimulationSheet(
                    simulationResult = result.value,
                    onRunSimulation = { _, _ -> result.value = completedResult() },
                    onDismiss = { open.value = false }
                )
            }
        }
        composeRule.onNodeWithText("Run 1,000-Shot Monte Carlo WEZ").performScrollTo().performClick()
        composeRule.onNodeWithText("60.0%").assertExists()
        composeRule.runOnIdle { open.value = false }
        composeRule.runOnIdle { open.value = true }
        composeRule.onNodeWithText("60.0%").assertDoesNotExist()
    }
}
