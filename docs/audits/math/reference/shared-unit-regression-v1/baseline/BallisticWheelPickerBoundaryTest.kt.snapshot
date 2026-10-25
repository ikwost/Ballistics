package com.eli.ballisticspec.ui.picker

import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.eli.ballisticspec.core.ui.components.picker.BallisticPickerBottomSheet
import com.eli.ballisticspec.core.ui.components.picker.BallisticWheelPicker
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanation
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** Huge list is indexed lazily: never materialize or pass it into the Sheet's map. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BallisticWheelPickerBoundaryTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private class HugeOptions(private val offset: Int = 0, override val size: Int = Int.MAX_VALUE) : AbstractList<Int>(), ImmutableList<Int> {
        override fun get(index: Int): Int {
            require(index >= 0 && index < size) { "Invalid actual option index: $index" }
            return offset + index
        }
        override fun subList(fromIndex: Int, toIndex: Int): ImmutableList<Int> {
            require(fromIndex >= 0 && toIndex >= fromIndex && toIndex <= size)
            return HugeOptions(offset + fromIndex, toIndex - fromIndex)
        }
    }

    @Test fun emptyWheelDoesNotRenderOrEmit() {
        val received = mutableListOf<Int>()
        rule.setContent { MaterialTheme { BallisticWheelPicker(persistentListOf<Int>(), Modifier.testTag("wheel"), onSelectedIndexChanged = received::add) } }
        rule.onNodeWithTag("wheel").assertDoesNotExist()
        rule.runOnIdle { assertTrue(received.isEmpty()) }
    }

    @Test fun singletonWheelClampsInitialIndexAndSuppressesMountEmission() {
        val received = mutableListOf<Int>()
        rule.setContent { MaterialTheme { BallisticWheelPicker(persistentListOf(42), Modifier.testTag("wheel"), initialSelectedIndex = Int.MAX_VALUE, onSelectedIndexChanged = received::add) } }
        rule.onNodeWithText("42").assertExists()
        rule.onNodeWithTag("wheel").assertHeightIsEqualTo(androidx.compose.ui.unit.Dp(260f))
        rule.runOnIdle { assertTrue(received.isEmpty()) }
    }

    @Test fun ordinaryWheelHasDefaultFiveRowsAndExactTapIndex() {
        val tapped = mutableListOf<Int>()
        rule.setContent { MaterialTheme { BallisticWheelPicker(persistentListOf(10f, 25.5f, 50f), Modifier.testTag("wheel"), initialSelectedIndex = 1, isInfinite = false, onItemClick = tapped::add) } }
        rule.onNodeWithTag("wheel").assertHeightIsEqualTo(androidx.compose.ui.unit.Dp(260f))
        rule.onNodeWithText("25.5").performClick()
        rule.runOnIdle { assertEquals(listOf(1), tapped) }
    }

    @Test fun infiniteMaximumListRendersInitialSeven() = hugeWheel(true)
    @Test fun finiteMaximumListUsesValidModuloForActualItemLookup() = hugeWheel(false)
    private fun hugeWheel(infinite: Boolean) {
        val options = HugeOptions()
        rule.setContent { MaterialTheme { BallisticWheelPicker(options, initialSelectedIndex = 7, isInfinite = infinite, itemLabel = { "option-$it" }) } }
        rule.onNodeWithText("option-7").assertExists()
    }

    @Test fun replacingSameSizeCallbackUsesComposedListenerAfterRealScroll() {
        val items = persistentListOf(0, 1, 2, 3, 4)
        val first = mutableListOf<Int>()
        val second = mutableListOf<Int>()
        val a: (Int) -> Unit = { first.add(it) }
        val b: (Int) -> Unit = { second.add(it) }
        val listener = mutableStateOf(a)
        var composed: ((Int) -> Unit)? = null
        rule.setContent { MaterialTheme {
            val input = listener.value
            BallisticWheelPicker(items, isInfinite = false, onSelectedIndexChanged = input)
            SideEffect { composed = input }
        } }
        // Initial snapshot suppression must finish before replacing the listener.
        rule.waitForIdle()
        rule.runOnIdle { assertTrue(first.isEmpty()) }
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        rule.runOnIdle { assertTrue(first.isNotEmpty()); first.clear() }
        rule.runOnIdle { listener.value = b }
        rule.waitForIdle()
        rule.runOnIdle { assertSame(b, composed) }
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(3)
        rule.runOnIdle { assertTrue("New callback must receive actual distinct scroll", second.isNotEmpty()); assertTrue("Old callback must not receive after B composition", first.isEmpty()) }
    }

    private fun sheet(events: MutableList<String>, options: ImmutableList<Float> = persistentListOf(10f, 25.5f, 50f), custom: Boolean = false) {
        rule.setContent { MaterialTheme {
            BallisticPickerBottomSheet("Picker fixture", options, 25.5f, { it.toString() },
                { events.add("selected:${it.toRawBits()}") }, { events.add("dismiss") },
                customOptionLabel = "Custom fixture", customContent = if (custom) { { _: () -> Unit -> Text("Custom body fixture") } } else null)
        } }
        rule.waitForIdle()
    }

    @Test fun selectCommitsExactOriginalFloatBeforeDismiss() {
        val events = mutableListOf<String>(); sheet(events)
        rule.onNodeWithText("Select").performClick()
        rule.runOnIdle { assertEquals(listOf("selected:${25.5f.toRawBits()}", "dismiss"), events) }
    }

    @Test fun emptySheetSelectIsNoOp() {
        val events = mutableListOf<String>(); sheet(events, persistentListOf())
        rule.onNodeWithText("Select").performClick()
        rule.runOnIdle { assertTrue(events.isEmpty()) }
    }

    @Test fun actualModalDismissSemanticsCommitsWheelDraftBeforeDismiss() {
        val events = mutableListOf<String>(); sheet(events)
        rule.onNodeWithContentDescription("Close sheet").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) { it() }
        rule.runOnIdle { assertEquals(listOf("selected:${25.5f.toRawBits()}", "dismiss"), events) }
    }

    @Test fun actualDialogBackCommitsWheelDraftBeforeDismiss() {
        val events = mutableListOf<String>(); sheet(events)
        rule.runOnUiThread {
            val dialog = ShadowDialog.getLatestDialog()
            assertTrue(dialog is OnBackPressedDispatcherOwner)
            (dialog as OnBackPressedDispatcherOwner).onBackPressedDispatcher.onBackPressed()
        }
        rule.waitForIdle()
        rule.runOnIdle { assertEquals(listOf("selected:${25.5f.toRawBits()}", "dismiss"), events) }
    }

    @Test fun customViewModalDismissDoesNotCommitOption() {
        val events = mutableListOf<String>(); sheet(events, custom = true)
        rule.onAllNodesWithText("Custom fixture").onFirst().assertIsDisplayed().performClick()
        rule.onNodeWithText("Custom body fixture").assertExists()
        rule.onNodeWithContentDescription("Close sheet").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) { it() }
        rule.runOnIdle { assertEquals(listOf("dismiss"), events) }
    }

    @Test fun explanationViewModalDismissDoesNotCommitOption() {
        val events = mutableListOf<String>()
        rule.setContent { MaterialTheme {
            BallisticPickerBottomSheet("Picker fixture", persistentListOf(10f, 25.5f, 50f), 25.5f, { it.toString() },
                { events.add("selected:${it.toRawBits()}") }, { events.add("dismiss") },
                explanation = ParameterExplanation(UiText.DynamicString("Explanation fixture"), UiText.DynamicString("What fixture"), UiText.DynamicString("Influence fixture")))
        } }
        rule.onNodeWithContentDescription("Parameter Explanation").performClick()
        rule.onNodeWithText("What fixture").assertExists()
        rule.onNodeWithContentDescription("Close sheet").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) { it() }
        rule.runOnIdle { assertEquals(listOf("dismiss"), events) }
    }
}
