package com.eli.ballisticspec.ui.ballistics

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.components.chart.BallisticTrajectoryChart
import java.util.Locale
import org.junit.Assert.*
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BallisticTrajectoryChartEpochTest {
    @get:Rule val rule = createComposeRule()
    private val previousLocale = Locale.getDefault()
    @After fun restoreLocale() { Locale.setDefault(previousLocale) }
    private fun result(b: Boolean = false, unit: MeasurementUnitSystem = MeasurementUnitSystem.METRIC): BallisticTrajectoryResult {
        val point = DenseTrajectoryPoint(100f, if (b) -27.5f else -12.5f, if (b) -10.8f else -4.9f,
            if (b) 444f else 555f, if (b) 1457f else 1821f, if (b) 765f else 432f,
            if (b) 8.4f else 4.2f, if (b) 2.4f else 1.2f)
        return BallisticTrajectoryResult(BallisticTrajectoryParams(unitSystem = unit), emptyList(),
            listOf(point.copy(distance = 0f), point, point.copy(distance = 200f)), null, 100f, 50f, 0f)
    }
    private var composedResult: BallisticTrajectoryResult? = null
    private val current = mutableStateOf(result())
    private val angular = mutableStateOf(AngularCorrectionUnit.MOA)
    private fun setup() {
        Locale.setDefault(Locale.US)
        rule.setContent {
            val rendered = current.value
            SideEffect { composedResult = rendered }
            MaterialTheme { BallisticTrajectoryChart(rendered, Modifier.width(400.dp), angular.value) }
        }
    }
    private fun tapMiddle() {
        val node = rule.onNodeWithTag("trajectory_plot")
        // Measure actual Canvas bounds; midpoint of the plot's 30dp/8dp inset maps to100.
        val bounds = node.fetchSemanticsNode().boundsInRoot
        val density = rule.density.density
        val x = 30f * density + (bounds.width - 38f * density) / 2f
        node.performTouchInput { click(Offset(x, height / 2f)) }
        rule.waitForIdle()
    }
    private fun assertA() { rule.onNodeWithText("4.2 MOA").assertExists(); rule.onNodeWithText("-12.5 cm").assertExists() }
    @Test fun replacingDifferentValuesAtSameRangesClearsThenReopensNewPoint() {
        setup(); tapMiddle(); assertA()
        rule.runOnIdle { current.value = result(true) }
        rule.onNodeWithText("4.2 MOA").assertDoesNotExist()
        tapMiddle()
        rule.onNodeWithText("8.4 MOA").assertExists(); rule.onNodeWithText("-27.5 cm").assertExists()
        rule.onNodeWithText("444 m/s", substring = true).assertExists()
        rule.onNodeWithText("765ms", substring = true).assertExists()
    }
    @Test fun unitOnlyResultReplacementClearsInspection() {
        setup(); tapMiddle(); assertA()
        rule.runOnIdle { current.value = current.value.copy(params = current.value.params.copy(unitSystem = MeasurementUnitSystem.IMPERIAL)) }
        rule.onNodeWithText("4.2 MOA").assertDoesNotExist()
    }
    @Test fun sameResultAngularSelectionRetainsInspection() {
        setup(); tapMiddle(); assertA()
        rule.runOnIdle { angular.value = AngularCorrectionUnit.MIL }
        rule.onNodeWithText("1.2 MIL").assertExists(); rule.onNodeWithText("-12.5 cm").assertExists()
    }
    @Test fun retainedExitTooltipCannotCarryOldResult() {
        setup(); tapMiddle(); assertA()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithContentDescription("Clear Inspection").performClick()
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithText("4.2 MOA").assertExists()
        val replacement = result(true)
        rule.runOnIdle { current.value = replacement }
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        assertSame("Replacement epoch must actually compose before checking tooltip", replacement, composedResult)
        rule.onNodeWithText("4.2 MOA").assertDoesNotExist()
    }
    @Test fun heldOldGestureCannotPublishIntoReplacement() {
        setup()
        val node = rule.onNodeWithTag("trajectory_plot")
        node.performTouchInput { down(center); moveBy(Offset(30f, 0f)); moveBy(Offset(30f, 0f)) }
        rule.waitForIdle()
        rule.onNodeWithText("4.2 MOA").assertExists()
        rule.runOnIdle { current.value = result(true) }
        node.performTouchInput { moveBy(Offset(-30f,0f)); up() }
        rule.onNodeWithText("4.2 MOA").assertDoesNotExist()
        rule.onNodeWithText("8.4 MOA").assertDoesNotExist()
    }
}
