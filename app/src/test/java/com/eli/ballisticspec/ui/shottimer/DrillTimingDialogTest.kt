package com.eli.ballisticspec.ui.shottimer

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.shottimer.ui.components.DrillTimingDialog
import com.eli.ballisticspec.shottimer.ui.state.DrillTimingMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DrillTimingDialogTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()

    private data class Selection(
        val mode: DrillTimingMode,
        val parMs: Long?,
        val limitMs: Long?
    )

    private val selections = mutableListOf<Selection>()
    private var dismissals = 0

    private fun mount(
        preset: DrillPreset = DrillPreset.BILL_DRILL,
        mode: DrillTimingMode = DrillTimingMode.PRESET_DEFAULT,
        parMs: Long? = preset.defaultParMs,
        limitMs: Long? = preset.defaultStageTimeLimitMs
    ) {
        compose.setContent {
            MaterialTheme {
                DrillTimingDialog(
                    drillPreset = preset,
                    currentTimingMode = mode,
                    currentParTimeMillis = parMs,
                    currentStageTimeLimitMillis = limitMs,
                    onSelectTiming = { m, p, l -> selections += Selection(m, p, l) },
                    onDismiss = { dismissals++ }
                )
            }
        }
    }

    @Test
    fun builtInModeShowsSteelChallengeDefaultsAndAppliesThem() {
        mount(preset = DrillPreset.STEEL_CHALLENGE)
        compose.onNodeWithText(context.getString(R.string.drill_steel_challenge_name)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.shot_timer_apply)).performClick()
        assertEquals(listOf(Selection(DrillTimingMode.PRESET_DEFAULT, 3500L, 30_000L)), selections)
        assertEquals(1, dismissals)
    }

    @Test
    fun customModeSupportsManualTimeCapOnEveryDrillAndRejectsZero() {
        mount(preset = DrillPreset.FREE_PRACTICE)
        compose.onNodeWithText(context.getString(R.string.shot_timer_timing_mode_custom)).performClick()

        val limitInput = compose.onAllNodes(hasSetTextAction())[1]
        limitInput.performTextReplacement("0")
        compose.onNodeWithText(context.getString(R.string.err_invalid_number)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.shot_timer_apply)).assertIsNotEnabled()

        limitInput.performTextReplacement("12.5")
        compose.onNodeWithText(context.getString(R.string.shot_timer_apply)).assertIsEnabled().performClick()
        assertEquals(listOf(Selection(DrillTimingMode.CUSTOM, null, 12_500L)), selections)
    }

    @Test
    fun parAndTimeLimitWithin300msShowsConflictWarningAndOneTapFix() {
        mount(
            preset = DrillPreset.BILL_DRILL,
            mode = DrillTimingMode.CUSTOM,
            parMs = 3000L,
            limitMs = 3200L
        )
        compose.onNodeWithText(context.getString(R.string.shot_timer_timing_conflict_warning)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.shot_timer_timing_conflict_fix)).performClick()
        compose.onNodeWithText(context.getString(R.string.shot_timer_timing_conflict_warning)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.shot_timer_apply)).performClick()
        assertEquals(listOf(Selection(DrillTimingMode.CUSTOM, 3000L, 4000L)), selections)
    }
}
