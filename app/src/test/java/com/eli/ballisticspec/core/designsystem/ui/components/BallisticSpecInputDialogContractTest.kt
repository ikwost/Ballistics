package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import org.robolectric.annotation.GraphicsMode

import androidx.activity.ComponentDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** Framework back dispatch is bounded unit evidence; actual outside-touch and IME checks are separate. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-mdpi")
class BallisticSpecInputDialogContractTest {
    @get:Rule val rule = createComposeRule()
    private val draft = mutableStateOf("initial")
    private val secondDraft = mutableStateOf("second")
    private val confirmEnabled = mutableStateOf(true)
    private val visible = mutableStateOf(true)
    private val confirmed = mutableListOf<String>()
    private var cancellations = 0
    private var dismissals = 0
    private var disables = 0

    private fun mount(withSlots: Boolean = false) {
        rule.setContent {
            MaterialTheme {
                if (visible.value) BallisticSpecInputDialog(
                    title = "Raw draft", value = draft.value, onValueChange = { draft.value = it },
                    label = "Primary", confirmText = "Apply", confirmEnabled = confirmEnabled.value,
                    onConfirm = { confirmed += draft.value }, cancelText = "Cancel",
                    onCancel = { cancellations++; visible.value = false },
                    onDismissRequest = { dismissals++; visible.value = false },
                    secondaryAction = if (withSlots) {
                        { TextButton(onClick = { disables++ }) { Text("Disable") } }
                    } else null,
                    additionalFields = if (withSlots) {
                        {
                            BallisticSpecTextField(value = secondDraft.value,
                                onValueChange = { secondDraft.value = it }, label = "Secondary")
                        }
                    } else null
                )
            }
        }
    }

    private fun primary() = rule.onAllNodes(hasSetTextAction())[0]
    private fun raw() = primary().fetchSemanticsNode().config[SemanticsProperties.InputText].text
    private fun assertNoCommit() = rule.runOnIdle { assertEquals(emptyList<String>(), confirmed) }

    @Test fun commaInvalidAndBlankRemainExactCallerDraftsUntilExplicitConfirmation() {
        mount()
        listOf(" 1,250 ", "Infinity?", "").forEach { value ->
            primary().performTextReplacement(value)
            assertEquals(value, raw())
            rule.runOnIdle { assertEquals(value, draft.value) }
            assertNoCommit()
        }
        rule.onNodeWithText("Apply").performClick()
        rule.runOnIdle { assertEquals(listOf(""), confirmed) }
    }

    @Test fun disabledConfirmationDoesNotCommitOrRewriteInvalidDraft() {
        confirmEnabled.value = false
        mount()
        primary().performTextReplacement("NaN,unfinished")
        rule.onNodeWithText("Apply").assertIsNotEnabled().performTouchInput { click() }
        assertNoCommit()
        assertEquals("NaN,unfinished", raw())
        rule.runOnIdle { confirmEnabled.value = true }
        rule.onNodeWithText("Apply").assertIsEnabled().performClick()
        rule.runOnIdle { assertEquals(listOf("NaN,unfinished"), confirmed) }
    }

    @Test fun additionalFieldOwnsItsDraftAndSecondaryActionNeverConfirms() {
        mount(withSlots = true)
        primary().performTextReplacement("primary,raw")
        rule.onAllNodes(hasSetTextAction())[1].performTextReplacement("secondary-invalid")
        // Focusing the second editor must not blur-commit the first one.
        rule.runOnIdle {
            assertEquals("primary,raw", draft.value)
            assertEquals("secondary-invalid", secondDraft.value)
        }
        assertNoCommit()
        rule.onNodeWithText("Disable", substring = false).performClick()
        rule.runOnIdle {
            assertEquals(1, disables)
            assertEquals(0, cancellations)
            assertEquals(0, dismissals)
        }
        assertNoCommit()
    }

    @Test fun cancelIsDistinctFromPassiveDismissAndNeverConfirms() {
        mount()
        primary().performTextReplacement("unfinished,")
        rule.onNodeWithText("Cancel").performClick()
        rule.runOnIdle {
            assertEquals(1, cancellations)
            assertEquals(0, dismissals)
            assertEquals("unfinished,", draft.value)
        }
        assertNoCommit()
        rule.onNodeWithText("Raw draft").assertDoesNotExist()
    }

    @Test fun frameworkBackDismissesWithoutConfirmingOrDisablingDraft() {
        mount()
        primary().performTextReplacement("unfinished,")
        rule.runOnUiThread {
            val dialog = ShadowDialog.getLatestDialog() as ComponentDialog
            dialog.onBackPressedDispatcher.onBackPressed()
        }
        rule.runOnIdle {
            assertEquals(1, dismissals)
            assertEquals(0, cancellations)
            assertEquals(0, disables)
            assertEquals("unfinished,", draft.value)
        }
        assertNoCommit()
        rule.onNodeWithText("Raw draft").assertDoesNotExist()
    }

    @Test @Config(sdk = [34], qualifiers = "w320dp-h1000dp-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun compactDoubleScaleActionsShowCompleteLabels() {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                MaterialTheme {
                    BallisticSpecInputDialog(
                        title = "Par-Zeit-Ziel", value = "1,25", onValueChange = {}, label = "Par-Zeit",
                        confirmText = "Anwenden", confirmEnabled = true, onConfirm = {},
                        cancelText = "Abbrechen", onCancel = {}, onDismissRequest = {}
                    )
                }
            }
        }
        listOf("Abbrechen", "Anwenden").forEach { label ->
            val layouts = mutableListOf<TextLayoutResult>()
            rule.onNodeWithText(label, useUnmergedTree = true).performScrollTo()
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals(1, layouts.size)
            val layout = layouts.single()
            org.junit.Assert.assertTrue(layout.lineCount > 0)
            org.junit.Assert.assertFalse("Ellipsized $label", layout.isLineEllipsized(layout.lineCount - 1))
            assertEquals(label.length, layout.getLineEnd(layout.lineCount - 1))
        }
    }

    @Test @Config(sdk = [34], qualifiers = "w320dp-h160dp-mdpi")
    fun shortDoubleScaleDialogScrollsFromTitleAndFieldToConfirmation() {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                MaterialTheme {
                    BallisticSpecInputDialog(
                        title = "Par-Zeit-Ziel", value = draft.value, onValueChange = { draft.value = it },
                        label = "Primary", confirmText = "Anwenden", confirmEnabled = true,
                        onConfirm = { confirmed += draft.value }, cancelText = "Abbrechen",
                        onCancel = { cancellations++ }, onDismissRequest = { dismissals++ }
                    )
                }
            }
        }
        rule.onNodeWithText("Par-Zeit-Ziel").assertIsDisplayed()
        primary().performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Anwenden").performScrollTo().assertIsDisplayed().performClick()
        rule.runOnIdle { assertEquals(listOf("initial"), confirmed); assertEquals(0, cancellations); assertEquals(0, dismissals) }
    }
}
