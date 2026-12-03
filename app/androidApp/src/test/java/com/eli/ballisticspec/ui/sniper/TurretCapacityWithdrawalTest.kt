package com.eli.ballisticspec.ui.sniper

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.TransonicState
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.feature.sniper.ui.components.SniperLargeTurretDialView
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.hypot

/** Frozen software contract: click increment supplies no turret revolution capacity.
 * Paint ROI is the 33..46 dp annulus around the actual CLK node's knob center.
 * At 480 dp host width the existing responsive knob is 88 dp. Pure blue means
 * primary paint; neutral nonblack rim pixels independently prevent blank passes.
 * No physical optic calibration or device rendering claim follows from this test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w720dp-h1200dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TurretCapacityWithdrawalTest {
    @get:Rule val rule = createComposeRule()
    private var density = Float.NaN
    private fun render(increment: TurretIncrement, clicks: Int, mil: Boolean) {
        val solution = SniperFiringSolution(
            elevationMil = 5f, elevationMoa = 7.5f, dialClicksElevation = clicks,
            linearDropCm = 12f, linearDropInches = 4.7f,
            windageMilAvg = 1.7f, windageMoaAvg = 2.5f, dialClicksWindageAvg = 17,
            windageMilGust = 2.3f, windageMoaGust = 3.5f, dialClicksWindageGust = 23,
            flightTimeSeconds = 1f, remainingVelocityMps = 500f, remainingVelocityFps = 1600f,
            remainingVelocityMach = 1.5f, kineticEnergyJoules = 1000f,
            kineticEnergyFtLbs = 737f, transonicState = TransonicState.SUPERSONIC,
            isMilOptic = mil, turretIncrement = increment)
        rule.setContent {
            density = LocalDensity.current.density
            MaterialTheme(colorScheme = lightColorScheme(primary = Color.Blue,
                onSurface = Color.White, onSurfaceVariant = Color.White,
                outline = Color.White, outlineVariant = Color.White,
                surfaceContainer = Color.Black, surfaceContainerHigh = Color.Black)) {
                Box(Modifier.width(480.dp)) {
                    val dialed = remember { mutableStateOf(0f to 0f) }
                    SniperLargeTurretDialView(
                        solution,
                        true,
                        dialedElevationMil = dialed.value.first,
                        dialedWindageMil = dialed.value.second,
                        onUpdateDialedTurret = { elevation, windage ->
                            dialed.value = elevation to windage
                        }
                    )
                }
            }
        }
        rule.waitForIdle()
    }
    private fun noRev(increment: TurretIncrement, clicks: Int, mil: Boolean) {
        render(increment, clicks, mil)
        rule.onAllNodes(hasText("REV", substring = true), useUnmergedTree = true).assertCountEquals(0)
        rule.onNodeWithText(clicks.toString()).assertIsDisplayed()
    }
    @Test fun eighthMoa60HasNoInventedRevolution() = noRev(TurretIncrement.MOA_EIGHTH, 60, false)
    @Test fun quarterMoa30HasNoInventedRevolution() = noRev(TurretIncrement.MOA_QUARTER, 30, false)
    @Test fun halfTenthMil100HasNoInventedRevolution() = noRev(TurretIncrement.MIL_HALF_TENTH, 100, true)
    private fun annulus(index: Int) {
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val count = rule.onAllNodesWithText(if (index == 0) "60" else "17", useUnmergedTree = true)
            .fetchSemanticsNodes().single().boundsInRoot
        // Count text is vertically centered within the fixed three-line knob column:
        // direction and CLK are unequal heights. Use their outer bounds to find center.
        val direction = rule.onNodeWithText(if (index == 0) "UP" else "R", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val clk = rule.onAllNodesWithText("CLK", useUnmergedTree = true).fetchSemanticsNodes()[index].boundsInRoot
        val cx = count.center.x - root.left
        val cy = (direction.top + clk.bottom) / 2f - root.top
        val pixels = rule.onRoot().captureToImage().toPixelMap()
        var blue = 0
        var neutral = 0
        for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
            val radius = hypot((x + .5f - cx).toDouble(), (y + .5f - cy).toDouble()) / density
            if (radius in 33.0..46.0) {
                val c = pixels[x, y]
                if (c.blue > .8f && c.red < .2f && c.green < .2f) blue++
                if (c.red > .2f && kotlin.math.abs(c.red - c.green) < .02f && kotlin.math.abs(c.red - c.blue) < .02f) neutral++
            }
        }
        println("W20_ANNULUS knob=$index density=$density center=$cx,$cy neutral=$neutral blue=$blue")
        assertTrue("actual neutral rim must render for knob $index", neutral > 0)
        assertEquals("no unsupported primary revolution arc for knob $index", 0, blue)
    }
    @Test fun elevationAnnulusRetainsRimWithoutProgress() { render(TurretIncrement.MOA_EIGHTH, 60, false); annulus(0) }
    @Test fun windageAnnulusRetainsRimWithoutProgress() { render(TurretIncrement.MOA_EIGHTH, 60, false); annulus(1) }
    @Test fun countsAnglesGustAndToggleResetRemainAvailable() {
        render(TurretIncrement.MOA_EIGHTH, 60, false)
        listOf("1/8 MOA Clicks", "60", "17", "7.5 MOA", "2.5 MOA", "GUST: R 23 clk", "Hold: 3.5 MOA", "12.0 cm drop", "Ready to Dial")
            .forEach { rule.onNodeWithText(it).assertIsDisplayed() }
        rule.onAllNodesWithText("TAP DIALED")[0].performClick()
        rule.onNodeWithText("Reset Turrets").assertIsDisplayed()
        rule.onAllNodesWithText("TAP DIALED")[0].performClick()
        rule.onNodeWithText("All Turrets Dialed").assertIsDisplayed()
        rule.onNodeWithText("Reset Turrets").performClick()
        rule.onNodeWithText("Ready to Dial").assertIsDisplayed()
        rule.onAllNodesWithText("TAP DIALED").assertCountEquals(2)
        rule.onNodeWithText("Reset Turrets").assertDoesNotExist()
    }
}
