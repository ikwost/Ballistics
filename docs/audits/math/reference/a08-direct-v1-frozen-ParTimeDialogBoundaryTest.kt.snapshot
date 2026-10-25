package com.eli.ballisticspec.ui.shottimer

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.shottimer.ui.components.ParTimeDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ParTimeDialogBoundaryTest {
    @get:Rule val compose = createComposeRule()
    private val selections = mutableListOf<Long?>()
    private var dismissals = 0
    private fun show(initial: Long? = null) {
        compose.setContent { ParTimeDialog(initial, { selections.add(it) }, { dismissals++ }) }
    }
    private fun raw() = compose.onNode(hasSetTextAction()).fetchSemanticsNode().config[SemanticsProperties.InputText].text
    private fun edit(value: String) = compose.onNode(hasSetTextAction()).performTextReplacement(value)
    private fun reject(value: String) {
        show(); edit(value)
        compose.onNodeWithText("Apply").assertIsNotEnabled()
        assertEquals(value, raw()); assertEquals(emptyList<Long?>(), selections); assertEquals(0, dismissals)
    }
    private fun accept(value: String, expected: Long) {
        show(); edit(value); compose.onNodeWithText("Apply").assertIsEnabled().performClick()
        assertEquals(listOf(expected), selections); assertEquals(1, dismissals)
    }
    @Test fun nanRejected() = reject("NaN")
    @Test fun positiveInfinityRejected() = reject("Infinity")
    @Test fun negativeInfinityRejected() = reject("-Infinity")
    @Test fun malformedRejected() = reject("1.2.3")
    @Test fun zeroRejected() = reject("0")
    @Test fun negativeRejected() = reject("-1")
    @Test fun submillisecondRejected() = reject("0.0005")
    @Test fun fractionalMillisecondTruncatesDown() = accept("0.0011", 1L)
    @Test fun ordinaryFractionTruncatesDown() = accept("1.5009", 1500L)
    @Test fun germanCommaAndTrimAccepted() {
        val previous = Locale.getDefault()
        try { Locale.setDefault(Locale.GERMANY); accept(" 1,501 ", 1501L) }
        finally { Locale.setDefault(previous) }
    }
    @Test fun maximumExactAccepted() = accept("9223372036854775.807", Long.MAX_VALUE)
    @Test fun aboveMaximumRejected() = reject("9223372036854775.808")
    @Test fun aboveMaximumBeforeTruncationRejected() = reject("9223372036854775.8071")
    @Test fun initialFractionRoundTrips() {
        show(1501L); assertEquals("1.501", raw()); compose.onNodeWithText("Apply").performClick()
        assertEquals(listOf(1501L), selections)
    }
    @Test fun initialMaximumRoundTrips() {
        show(Long.MAX_VALUE); assertEquals("9223372036854775.807", raw())
        compose.onNodeWithText("Apply").performClick(); assertEquals(listOf(Long.MAX_VALUE), selections)
    }
    @Test fun invalidEditRecovers() {
        show(); edit("0.0005"); compose.onNodeWithText("Apply").assertIsNotEnabled()
        edit("2.5"); compose.onNodeWithText("Apply").performClick(); assertEquals(listOf(2500L), selections)
    }
    @Test fun blankApplyDisables() {
        show(); edit(" "); compose.onNodeWithText("Apply").performClick()
        assertEquals(listOf<Long?>(null), selections); assertEquals(1, dismissals)
    }
    @Test fun explicitDisableWorksWithInvalidRaw() {
        show(); edit("Infinity"); compose.onNodeWithText("Disable Par").performClick()
        assertEquals(listOf<Long?>(null), selections); assertEquals(1, dismissals)
    }
    @Test fun presetCompatibility() {
        show(); compose.onNodeWithText("1.5s").performClick(); compose.onNodeWithText("Apply").performClick()
        assertEquals(listOf(1500L), selections)
    }
    @Test fun capturedEnabledHandlerRevalidatesCurrentRaw() {
        show(); edit("2.5")
        compose.onNodeWithText("Apply").assertIsEnabled()
        val oldClick = compose.onNodeWithText("Apply").fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        edit("9223372036854775.8071")
        // Invoke the old enabled wrapper independently of the new disabled-button assertion.
        compose.runOnIdle { oldClick() }
        assertEquals(emptyList<Long?>(), selections); assertEquals(0, dismissals)
        assertEquals("9223372036854775.8071", raw())
    }
}
