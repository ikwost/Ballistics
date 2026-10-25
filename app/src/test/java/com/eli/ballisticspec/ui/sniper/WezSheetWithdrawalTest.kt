package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.components.WezSimulationSheet
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WezSheetWithdrawalTest {
    @get:Rule val rule = createComposeRule()
    private val legacy = WezSimulationResult(hitsCount = 500, hitProbabilityPercent = 50f,
        dangerSpaceMeters = 10f, primaryMissFactor = "Wind", elevationSpreadCm = 10f,
        windageSpreadCm = 10f, impactCoordinatesPacked = floatArrayOf(0f, 0f, 1f, -1f),
        distanceCurve = listOf(WezDistanceCurvePoint(100f, 109.36f, 99f, 2f)))

    @Test fun legacyCurveCannotExposeRangeViewAndRemainingTabsWork() {
        rule.setContent { MaterialTheme { WezSimulationSheet(legacy, { _, _ -> }, {}) } }
        rule.onNodeWithText("Run 1,000-Shot Monte Carlo WEZ").performScrollTo().performClick()
        rule.onNodeWithText("Range", substring = false).assertDoesNotExist()
        rule.onNodeWithText("Probability of Hit vs Distance (100y - 1500y)").assertDoesNotExist()
        for ((tab, heading) in listOf(
            "Scatter" to "2D Dispersion & 50%/90% Confidence Ellipses",
            "H-Pareto" to "Horizontal Miss Budget (Pareto Attribution)",
            "V-Pareto" to "Vertical Miss Budget (Pareto Attribution)")) {
            rule.onNodeWithText(tab).performScrollTo().performClick()
            rule.onNodeWithText(heading).assertExists()
        }
        rule.onNodeWithText("Range Error SD").assertExists()
    }

    @Test fun noResultAlsoHidesRangeViewWhilePreservingRangeUncertaintyInput() {
        rule.setContent { MaterialTheme { WezSimulationSheet(null, { _, _ -> }, {}) } }
        rule.onNodeWithText("Range", substring = false).assertDoesNotExist()
        rule.onNodeWithText("Range Error SD").assertExists()
    }
}
