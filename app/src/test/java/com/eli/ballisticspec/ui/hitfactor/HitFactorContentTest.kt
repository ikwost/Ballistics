package com.eli.ballisticspec.ui.hitfactor

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorContent
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorUiAction
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HitFactorContentTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun shareUsesCurrentlyDisplayedScoreAfterStateChanges() {
        val initial = HitFactorScore(aHits = 2, stageTimeSeconds = 5.0)
        val updated = HitFactorScore(powerFactor = ScoringPowerFactor.MAJOR, aHits = 4, stageTimeSeconds = 7.0)
        val state = mutableStateOf(HitFactorUiState.Ready(score = initial, rawTimeString = "5.00"))
        val shared = mutableListOf<HitFactorScore>()
        rule.setContent {
            BallisticPreviewEnvironment(darkTheme = false) {
                HitFactorContent(state.value, onAction = {}, onNavigateBack = {}, onShare = { shared += it })
            }
        }

        rule.runOnIdle { state.value = state.value.copy(score = updated, rawTimeString = "7.00") }
        rule.onNodeWithContentDescription(context.getString(R.string.shot_timer_hf_share_btn)).performClick()
        assertEquals(listOf(updated), shared)
    }

    @Test
    fun powerFactorAndPartialDraftUseSuppliedActionCallback() {
        val actions = mutableListOf<HitFactorUiAction>()
        rule.setContent {
            BallisticPreviewEnvironment(darkTheme = false) {
                HitFactorContent(
                    HitFactorUiState.Ready(score = HitFactorScore(stageTimeSeconds = 5.0), rawTimeString = "5.00"),
                    onAction = { actions += it }, onNavigateBack = {}, onShare = {}
                )
            }
        }

        rule.onNodeWithText(context.getString(R.string.shot_timer_hf_major_short)).performClick()
        rule.onNode(hasSetTextAction()).performTextReplacement(".")
        assertTrue(actions.contains(HitFactorUiAction.SetPowerFactor(ScoringPowerFactor.MAJOR)))
        assertTrue(actions.contains(HitFactorUiAction.SetRawTimeString(".")))
    }
}
