package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.eli.ballisticspec.core.model.StageTarget
import com.eli.ballisticspec.feature.sniper.ui.components.CompactPrsStageStrip
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** Real header text/style and callbacks at literal application-reachable countdown boundaries. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperStageCountdownHeaderCharacterizationTest {
    @get:Rule val rule = createComposeRule()

    private fun header(seconds: Int?, running: Boolean, text: String, urgent: Boolean) {
        val oldLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        try {
            rule.mainClock.autoAdvance = false
            val colors = lightColorScheme()
            var toggles = 0
            var resets = 0
            rule.setContent {
                MaterialTheme(colorScheme = colors) {
                    CompactPrsStageStrip(
                        stageTargets = listOf(StageTarget("t1", "T1", 300f)), activeStageTargetId = "t1",
                        stageTimerSecondsRemaining = seconds, isStageTimerRunning = running,
                        onSelectStageTarget = {}, onToggleStageTimer = { toggles++ },
                        onResetStageTimer = { resets++ }
                    )
                }
            }
            rule.mainClock.advanceTimeByFrame()
            val layouts = mutableListOf<TextLayoutResult>()
            rule.onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { get ->
                    check(get(layouts)) { "Actual header text did not expose its layout" }
                }
            assertEquals(1, layouts.size)
            assertEquals(text, layouts.single().layoutInput.text.text)
            assertEquals("Actual rendered countdown text urgency", if (urgent) colors.error else colors.tertiary,
                layouts.single().layoutInput.style.color)
            println("COUNTDOWN_HEADER seconds=$seconds running=$running text=$text color=${layouts.single().layoutInput.style.color}")
            val toggle = if (running) "Pause Stage Timer" else "Start Stage Timer"
            val absent = if (running) "Start Stage Timer" else "Pause Stage Timer"
            rule.onNodeWithContentDescription(absent).assertDoesNotExist()
            rule.onNodeWithContentDescription(toggle).assertIsDisplayed().performClick()
            rule.onNodeWithContentDescription("Reset Stage Timer").assertIsDisplayed().performClick()
            assertEquals(1, toggles)
            assertEquals(1, resets)
        } finally {
            Locale.setDefault(oldLocale)
        }
    }

    @Test fun nullStoppedDisplaysDefaultNinety() = header(null, false, "01:30", false)
    @Test fun zeroStoppedIsNotUrgent() = header(0, false, "00:00", false)
    @Test fun zeroRunningIsUrgent() = header(0, true, "00:00", true)
    @Test fun fifteenStoppedIsNotUrgent() = header(15, false, "00:15", false)
    @Test fun fifteenRunningIsUrgent() = header(15, true, "00:15", true)
    @Test fun sixteenRunningIsNotUrgent() = header(16, true, "00:16", false)
    @Test fun sixtyRunningDisplaysOneMinute() = header(60, true, "01:00", false)
    @Test fun ninetyRunningDisplaysOneMinuteThirty() = header(90, true, "01:30", false)

    @Test fun emptyStageTargetsHidesStrip() {
        rule.setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                CompactPrsStageStrip(
                    stageTargets = emptyList(), activeStageTargetId = null,
                    stageTimerSecondsRemaining = 90, isStageTimerRunning = false,
                    onSelectStageTarget = {}, onToggleStageTimer = {}, onResetStageTimer = {}
                )
            }
        }
        rule.onNodeWithContentDescription("Start Stage Timer").assertDoesNotExist()
        rule.onNodeWithContentDescription("Reset Stage Timer").assertDoesNotExist()
    }
}
