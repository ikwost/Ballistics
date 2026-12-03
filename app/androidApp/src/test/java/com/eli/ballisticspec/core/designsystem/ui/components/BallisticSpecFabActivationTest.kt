package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.toPixelMap
import org.robolectric.annotation.GraphicsMode

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Presentation activation only; real device ripple, focus and accessibility remain runtime checks. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
class BallisticSpecFabActivationTest {
    @get:Rule val rule = createComposeRule()
    private enum class Kind { SMALL, REGULAR, LARGE, EXTENDED }
    private val kind = mutableStateOf(Kind.REGULAR)
    private val enabled = mutableStateOf(true)
    private val loading = mutableStateOf(false)
    private val performHaptics = mutableStateOf(true)
    private val expanded = mutableStateOf(true)
    private val feedback = mutableListOf<HapticFeedbackType>()
    private var clicks = 0

    private fun mount() {
        val recorder = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                feedback += hapticFeedbackType
            }
        }
        rule.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                MaterialTheme {
                    Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
                        if (kind.value == Kind.EXTENDED) {
                            BallisticSpecExtendedFab(
                                onClick = { clicks++ }, text = "Run", icon = BallisticIcons.CheckCircle,
                                modifier = Modifier.testTag("fab"), enabled = enabled.value,
                                loading = loading.value, performHaptics = performHaptics.value,
                                expanded = expanded.value
                            )
                        } else {
                            BallisticSpecFab(
                                onClick = { clicks++ }, icon = BallisticIcons.CheckCircle,
                                contentDescription = "Run", modifier = Modifier.testTag("fab"),
                                size = when (kind.value) {
                                    Kind.SMALL -> BallisticSpecFabSize.SMALL
                                    Kind.LARGE -> BallisticSpecFabSize.LARGE
                                    else -> BallisticSpecFabSize.REGULAR
                                },
                                enabled = enabled.value, loading = loading.value,
                                performHaptics = performHaptics.value
                            )
                        }
                    }
                }
            }
        }
    }

    private fun select(next: Kind) {
        rule.runOnIdle { kind.value = next; clicks = 0; feedback.clear() }
        rule.waitForIdle()
    }

    private fun assertActivation(count: Int) = rule.runOnIdle {
        assertEquals(count, clicks)
        assertEquals(List(count) { HapticFeedbackType.TextHandleMove }, feedback)
    }

    @Test fun everySizePointerAndSemanticsDispatchOnceWithOneHaptic() {
        mount()
        Kind.entries.forEach { next ->
            select(next)
            rule.onAllNodes(hasClickAction()).assertCountEquals(1)
            rule.onNodeWithTag("fab").performTouchInput { click() }
            assertActivation(1)
            rule.onNodeWithTag("fab").performClick()
            assertActivation(2)
        }
    }

    @Test fun everySizeFocusedEnterDispatchesOnceWithOneHaptic() {
        mount()
        Kind.entries.forEach { next ->
            select(next)
            rule.onNodeWithTag("fab").performSemanticsAction(SemanticsActions.RequestFocus) { it() }
            rule.onNodeWithTag("fab").assertIsFocused().performKeyInput {
                keyDown(Key.Enter)
                keyUp(Key.Enter)
            }
            assertActivation(1)
        }
    }

    @Test fun cancelledPressAndDragOutsideNeverActivateOrProducePressHaptic() {
        mount()
        Kind.entries.forEach { next ->
            select(next)
            rule.onNodeWithTag("fab").performTouchInput { down(center) }
            assertActivation(0)
            rule.onNodeWithTag("fab").performTouchInput { cancel() }
            assertActivation(0)
            rule.onNodeWithTag("fab").performTouchInput {
                down(center)
                moveTo(Offset(-80f, -80f))
                up()
            }
            assertActivation(0)
        }
    }

    @Test fun disabledAndLoadingEverySizeHaveNoActivationOrHaptics() {
        mount()
        Kind.entries.forEach { next ->
            select(next)
            rule.runOnIdle { enabled.value = false; loading.value = false }
            rule.onNodeWithTag("fab").assertIsNotEnabled().performTouchInput { click() }
            rule.onAllNodes(hasClickAction()).assertCountEquals(0)
            assertActivation(0)
            rule.runOnIdle { enabled.value = true; loading.value = true }
            rule.onNodeWithTag("fab").assertIsNotEnabled().performTouchInput { click() }
            rule.onAllNodes(hasClickAction()).assertCountEquals(0)
            assertActivation(0)
            rule.runOnIdle { loading.value = false }
        }
    }

    @Test fun callerMaySuppressHapticWithoutSuppressingActivation() {
        mount()
        rule.runOnIdle { performHaptics.value = false }
        rule.onNodeWithTag("fab").performTouchInput { click() }
        rule.runOnIdle { assertEquals(1, clicks); assertEquals(emptyList<HapticFeedbackType>(), feedback) }
    }

    @Test fun extendedCollapsedAndExpandedRetainLabelAndInactiveGeometry() {
        mount()
        select(Kind.EXTENDED)
        for (isExpanded in listOf(true, false)) {
            rule.runOnIdle { expanded.value = isExpanded; enabled.value = true; loading.value = false }
            rule.waitForIdle()
            rule.onNodeWithTag("fab").assert(androidx.compose.ui.test.hasContentDescription("Run"))
            val active = rule.onNodeWithTag("fab").fetchSemanticsNode().boundsInRoot
            rule.onNodeWithTag("fab").performClick()
            assertActivation(1)
            rule.runOnIdle { clicks = 0; feedback.clear(); enabled.value = false }
            val disabled = rule.onNodeWithTag("fab").assertIsNotEnabled().fetchSemanticsNode().boundsInRoot
            org.junit.Assert.assertEquals(active.width, disabled.width, 1f)
            org.junit.Assert.assertEquals(active.height, disabled.height, 1f)
            rule.onNodeWithTag("fab").assert(androidx.compose.ui.test.hasContentDescription("Run"))
                .performTouchInput { click() }
            assertActivation(0)
            rule.runOnIdle { enabled.value = true; loading.value = true }
            val busy = rule.onNodeWithTag("fab").assertIsNotEnabled().fetchSemanticsNode().boundsInRoot
            org.junit.Assert.assertEquals(active.width, busy.width, 1f)
            org.junit.Assert.assertEquals(active.height, busy.height, 1f)
            rule.onNodeWithTag("fab").assert(androidx.compose.ui.test.hasContentDescription("Run"))
                .performTouchInput { click() }
            assertActivation(0)
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun explicitColorsAndShapeRemainVisibleAcrossActiveDisabledAndLoading() {
        val busy = mutableStateOf(false)
        val active = mutableStateOf(true)
        rule.setContent {
            MaterialTheme {
                BallisticSpecFab(
                    onClick = { clicks++ }, icon = BallisticIcons.CheckCircle,
                    contentDescription = "Run", modifier = Modifier.testTag("custom"),
                    enabled = active.value, loading = busy.value,
                    containerColor = androidx.compose.ui.graphics.Color.Magenta,
                    contentColor = androidx.compose.ui.graphics.Color.Green,
                    shape = androidx.compose.ui.graphics.RectangleShape
                )
            }
        }
        for ((enabledState, loadingState) in listOf(true to false, false to false, true to true)) {
            rule.runOnIdle { active.value = enabledState; busy.value = loadingState }
            val pixels = rule.onNodeWithTag("custom").captureToImage().toPixelMap()
            assertEquals(androidx.compose.ui.graphics.Color.Magenta, pixels[2, 2])
            org.junit.Assert.assertTrue("Custom content must be visible, loading=$loadingState",
                (0 until pixels.width).any { x -> (0 until pixels.height).any { y ->
                    val c = pixels[x, y]
                    c.green > 0.7f && c.red < 0.3f && c.blue < 0.3f
                } })
            if (!enabledState || loadingState) {
                rule.onNodeWithTag("custom").performTouchInput { click() }
                rule.runOnIdle { assertEquals(0, clicks) }
            }
        }
    }
}
