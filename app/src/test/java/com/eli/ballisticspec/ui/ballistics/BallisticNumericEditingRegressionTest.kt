package com.eli.ballisticspec.ui.ballistics

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticUnitTextField
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import java.util.Locale
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Real screen/field with controlled publications: no solver, VM, or device claim. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BallisticNumericEditingRegressionTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var priorLocale: Locale
    @Before fun setup() { priorLocale = Locale.getDefault(); Locale.setDefault(Locale.US) }
    @After fun restore() { Locale.setDefault(priorLocale) }
    private var params = BallisticTrajectoryParams(muzzleVelocityMps = 800f, unitSystem = MeasurementUnitSystem.IMPERIAL)
    private val state = mutableStateOf<BallisticTableUiState>(BallisticTableUiState.Loading)
    private val emitted = mutableListOf<Float>()
    private fun success() = BallisticTableUiState.Success(params, BallisticTrajectoryResult(
        params, emptyList(), nearZeroDistance = null, farZeroDistance = 100f,
        apexDistance = 50f, apexHeightDeviation = 0f))
    private fun publication(error: Boolean): BallisticTableUiState =
        if (error) BallisticTableUiState.Error("Controlled calculation failure", params) else success()
    private fun field() = rule.onNode(hasSetTextAction() and hasText("Muzzle Velocity", substring = true))
    private fun raw(expected: String) = field().assert(SemanticsMatcher.expectValue(
        SemanticsProperties.InputText, AnnotatedString(expected)))
    private fun mountScreen(initialError: Boolean, velocityError: (Float) -> Boolean) {
        state.value = publication(initialError)
        rule.setContent { MaterialTheme {
            BallisticTableScreen(state.value, SnackbarHostState(), {}, { action ->
                when (action) {
                    is BallisticTableUiAction.UpdateMuzzleVelocity -> {
                        emitted.add(action.velocityMps)
                        params = params.copy(muzzleVelocityMps = action.velocityMps)
                        state.value = publication(velocityError(action.velocityMps))
                    }
                    is BallisticTableUiAction.ToggleUnitSystem -> {
                        params = params.copy(unitSystem = action.unitSystem)
                        state.value = publication(false)
                    }
                    else -> Unit
                }
            }, {})
        } }
        rule.onNodeWithText("Advanced Parameters").performScrollTo().performClick()
        field().performScrollTo().performClick().assertIsFocused()
    }
    private fun continueTyping() {
        field().performTextReplacement("2")
        // A calculation publication must retain the mounted advanced editor and focus.
        field().assertExists().assertIsFocused(); raw("2")
        for (suffix in listOf("8", "0", "0", ".")) field().performTextInput(suffix)
        raw("2800.")
        rule.runOnIdle { assertEquals(853.44f, params.muzzleVelocityMps, 0.0001f) }
    }
    @Test fun successToErrorAfterFirstDigitRetainsEditorAndContinuation() {
        mountScreen(false) { it < 10f }; continueTyping()
    }
    @Test fun errorToSuccessAfterFirstDigitRetainsEditorAndContinuation() {
        mountScreen(true) { false }; continueTyping()
    }
    @Test fun sameSuccessBranchRetainsTrailingDecimalAndUnitConversion() {
        mountScreen(false) { false }; continueTyping()
        rule.onNodeWithText("Metric (m, cm, m/s)").performScrollTo().performClick()
        raw("853")
        rule.runOnIdle { assertEquals(853.44f, params.muzzleVelocityMps, 0.0001f) }
        rule.onNodeWithText("Imperial (yd, in, fps)").performScrollTo().performClick()
        raw("2800")
        rule.runOnIdle { assertEquals(5, emitted.size); assertEquals(853.44f, params.muzzleVelocityMps, 0.0001f) }
    }

    private val canonical = mutableStateOf(10f)
    private val revision = mutableStateOf(0)
    private fun mountField(synchronous: Boolean) {
        rule.setContent { MaterialTheme {
            // A parent recomposition with unchanged old props is distinct from a new echo.
            revision.value
            BallisticUnitTextField(canonical.value, {
                emitted.add(it)
                if (synchronous) canonical.value = it
            }, true, "M", "I", { it }, { it }, { it.toString() }, { _, _, _ -> null },
                label = "Muzzle Velocity")
        } }
    }
    @Test fun synchronousCanonicalEchoRetainsTrailingDecimal() {
        mountField(true); field().performTextReplacement("2800."); raw("2800.")
        rule.runOnIdle { assertEquals(listOf(2800f), emitted) }
    }
    @Test fun unchangedOldCanonicalDuringPendingPublicationRetainsRaw() {
        mountField(false); field().performTextReplacement("2800.")
        rule.runOnIdle { revision.value++ }
        raw("2800.")
    }
    @Test fun delayedLatestCanonicalEchoRetainsTrailingDecimal() {
        mountField(false); field().performTextReplacement("2800.")
        rule.runOnIdle { canonical.value = emitted.last() }
        raw("2800.")
    }
    @Test fun externalReplacementAfterAcknowledgedEditsRemainsAuthoritative() {
        mountField(true); field().performTextReplacement("28")
        field().performTextReplacement("2800.")
        rule.runOnIdle { canonical.value = 28f }
        raw("28.0")
    }
}
