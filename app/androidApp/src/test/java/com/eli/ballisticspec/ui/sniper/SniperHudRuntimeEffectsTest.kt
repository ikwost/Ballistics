package com.eli.ballisticspec.ui.sniper

import android.app.Activity
import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.feature.sniper.ui.SniperHudRoute
import com.eli.ballisticspec.feature.sniper.ui.SniperHudScreen
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import com.eli.ballisticspec.feature.sniper.ui.SniperViewModel
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class SniperHudRuntimeEffectsTest {
    @get:Rule val rule = createComposeRule()

    private fun model(state: MutableStateFlow<SniperUiState>) = mockk<SniperViewModel>(relaxed = true).also { vm ->
        every { vm.uiState } returns state
        every { vm.validateTrajectoryTruingUseCase } returns mockk(relaxed = true)
    }

    private fun probe(context: Context, events: MutableList<Int>): View = object : View(context) {
        override fun performHapticFeedback(feedbackConstant: Int): Boolean {
            events += feedbackConstant
            return true
        }
    }

    @Test fun runtimeRouteKeepsScreenAwakeAndClearsFlagOnExit() {
        val mounted = mutableStateOf(false)
        val vm = model(MutableStateFlow(SniperUiState()))
        var window: Window? = null
        rule.setContent {
            val activity = LocalContext.current as Activity
            SideEffect { window = activity.window }
            if (mounted.value) {
                BallisticPreviewEnvironment(darkTheme = false) { SniperHudRoute({}, viewModel = vm) }
            }
        }
        rule.runOnIdle { mounted.value = true }
        rule.runOnIdle {
            assertTrue(window!!.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
            mounted.value = false
        }
        rule.runOnIdle { assertFalse(window!!.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0) }
    }

    @Test fun runtimeHapticsRetainSimulationAndZeroBooleanEffectKeys() {
        val state = MutableStateFlow(SniperUiState())
        val vm = model(state)
        val events = mutableListOf<Int>()
        rule.setContent {
            val context = LocalContext.current
            val view = remember(context) { probe(context, events) }
            CompositionLocalProvider(LocalView provides view) {
                BallisticPreviewEnvironment(darkTheme = false) { SniperHudRoute({}, viewModel = vm) }
            }
        }
        rule.runOnIdle { assertTrue(events.isEmpty()); state.value = state.value.copy(isSimulatingShotTof = true) }
        rule.runOnIdle { assertEquals(1, events.size); state.value = state.value.copy(themeMode = com.eli.ballisticspec.core.model.ThemeMode.NIGHT_VISION) }
        rule.runOnIdle { assertEquals(1, events.size); state.value = state.value.copy(isSimulatingShotTof = false, stageTimerSecondsRemaining = 0) }
        rule.runOnIdle { assertEquals(2, events.size); state.value = state.value.copy(isMetric = true) }
        rule.runOnIdle { assertEquals(2, events.size); state.value = state.value.copy(stageTimerSecondsRemaining = 1) }
        rule.runOnIdle { state.value = state.value.copy(stageTimerSecondsRemaining = 0) }
        rule.runOnIdle { assertEquals(List(3) { HapticFeedbackConstants.LONG_PRESS }, events) }
    }

    @Test fun runtimeRouteStartsAndStopsSensorStreamingWithLifecycle() {
        val mounted = mutableStateOf(false)
        val vm = model(MutableStateFlow(SniperUiState()))
        rule.setContent {
            if (mounted.value) {
                BallisticPreviewEnvironment(darkTheme = false) { SniperHudRoute({}, viewModel = vm) }
            }
        }
        verify(exactly = 0) { vm.onAction(SniperUiAction.StartSensorStreaming) }

        rule.runOnIdle { mounted.value = true }
        rule.runOnIdle { verify(exactly = 1) { vm.onAction(SniperUiAction.StartSensorStreaming) } }

        rule.runOnIdle { mounted.value = false }
        rule.runOnIdle { verify(atLeast = 1) { vm.onAction(SniperUiAction.StopSensorStreaming) } }
    }

    @Test fun visualScreenDoesNotOwnWindowOrHapticEffects() {
        val shown = mutableStateOf(false)
        val events = mutableListOf<Int>()
        var window: Window? = null
        rule.setContent {
            val activity = LocalContext.current as Activity
            val view = remember(activity) { probe(activity, events) }
            SideEffect { window = activity.window }
            CompositionLocalProvider(LocalView provides view) {
                if (shown.value) {
                    BallisticPreviewEnvironment(darkTheme = false) {
                        SniperHudScreen(SniperUiState(isSimulatingShotTof = true, stageTimerSecondsRemaining = 0), {}, {})
                    }
                }
            }
        }
        var previousFlags = 0
        rule.runOnIdle { previousFlags = window!!.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON; shown.value = true }
        rule.runOnIdle {
            assertEquals(previousFlags, window!!.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            assertTrue(events.isEmpty())
        }
    }
}
