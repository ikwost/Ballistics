package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.components.WezSimulationSheet
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Run publishes literal interval fixtures; this does not claim a one-hit physical simulation. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WezWilsonCalloutTest {
    @get:Rule val rule = createComposeRule()
    @Test fun zeroHitsRunShowsAsymmetricBoundsUnderGermanLocale() = runFixture(0, WilsonConfidenceInterval(0f,0f,.3826898586390522f,.1913449293195261f), "0.0%", "0.4%")
    @Test fun oneHitRunShowsAsymmetricBoundsUnderGermanLocale() = runFixture(1, WilsonConfidenceInterval(.1f,.01765418290572713f,.5642702960160471f,.27330805655515994f), "0.0%", "0.6%")
    private fun runFixture(hits: Int, interval: WilsonConfidenceInterval, lower: String, upper: String) {
        val prior = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            val state = mutableStateOf<WezSimulationResult?>(null)
            var requests = 0
            rule.setContent { MaterialTheme { WezSimulationSheet(state.value, { _, _ ->
                requests++
                state.value = WezSimulationResult(hitsCount=hits, hitProbabilityPercent=interval.pointEstimatePercent,
                    dangerSpaceMeters=0f,primaryMissFactor="",elevationSpreadCm=0f,windageSpreadCm=0f,
                    wilsonInterval=interval)
            }, {}) } }
            rule.onNodeWithText("Hit Probability:", substring=true).assertDoesNotExist()
            rule.onNodeWithText("Run 1,000-Shot Monte Carlo WEZ").performScrollTo().performClick()
            rule.waitForIdle()
            assertEquals(1, requests)
            rule.onNodeWithText("Hit Probability:", substring=true).performScrollTo()
                .assertTextContains(lower, substring=true).assertTextContains(upper, substring=true)
        } finally {
            Locale.setDefault(prior)
        }
    }
}
