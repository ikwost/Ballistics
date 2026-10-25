package com.eli.ballisticspec.ui.sniper

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.ReticleType
import com.eli.ballisticspec.core.model.StageTarget
import com.eli.ballisticspec.feature.sniper.ui.components.ReticleCanvasView
import com.eli.ballisticspec.feature.sniper.ui.components.SniperElevationWindCard
import com.eli.ballisticspec.feature.sniper.ui.components.SniperLargeTurretDialView
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SniperUnavailablePresentationTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun noSolutionCardShowsUnavailableStateInsteadOfZeroDialInstructions() {
        composeRule.setContent { SniperElevationWindCard(solution = null, isMetric = true) }
        composeRule.onNodeWithText("Solution unavailable").assertExists()
        composeRule.onNodeWithText("Failed to calculate trajectory.").assertDoesNotExist()
        composeRule.onNodeWithText("DIAL: UP 0 clk").assertDoesNotExist()
        composeRule.onNodeWithText("DIAL: R 0 clk").assertDoesNotExist()
    }

    @Test fun noSolutionLargeDialShowsUnavailableStateInsteadOfZeroTurrets() {
        composeRule.setContent { SniperLargeTurretDialView(solution = null, isMetric = true) }
        composeRule.onNodeWithText("Solution unavailable").assertExists()
        composeRule.onNodeWithText("Failed to calculate trajectory.").assertDoesNotExist()
        composeRule.onNodeWithText("REV 0 (0 clk)").assertDoesNotExist()
    }

    @Test fun noSolutionReticleDoesNotPlaceStageTargetsAtZeroDrop() {
        val stageTargets = mutableStateOf(emptyList<StageTarget>())
        val reticle = ReticleDefinition("test", "Test", ReticleType.MIL_DOT)
        composeRule.setContent {
            ReticleCanvasView(
                reticle = reticle,
                solution = null,
                modifier = Modifier.size(300.dp).testTag("reticle"),
                stageTargets = stageTargets.value
            )
        }
        val without = composeRule.onNodeWithTag("reticle").captureToImage().asAndroidBitmap()
        composeRule.runOnIdle {
            stageTargets.value = listOf(StageTarget("stage", "STAGE", 600f))
        }
        val withTargets = composeRule.onNodeWithTag("reticle").captureToImage().asAndroidBitmap()
        assertTrue("No solution must not fabricate stage-target positions", without.sameAs(withTargets))
    }
}
