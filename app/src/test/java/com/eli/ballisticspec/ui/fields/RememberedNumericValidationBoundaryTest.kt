package com.eli.ballisticspec.ui.fields

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticUnitTextField
import com.eli.ballisticspec.core.ui.components.picker.CustomValueInputContent
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RememberedNumericValidationBoundaryTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var prior: Locale
    @Before fun locale() { prior = Locale.getDefault(); Locale.setDefault(Locale.US) }
    @After fun restore() { Locale.setDefault(prior) }
    private fun input() = rule.onNode(hasSetTextAction())
    private fun raw() = input().fetchSemanticsNode().config[SemanticsProperties.InputText].text
    private fun errors() = rule.onAllNodesWithText("Policy rejects 25").fetchSemanticsNodes().size
    private fun enabled() = !rule.onNodeWithText("Apply").fetchSemanticsNode().config.contains(SemanticsProperties.Disabled)

    @Test fun customReplacementValidToInvalid() = customTransition(false, true)
    @Test fun customReplacementInvalidToValid() = customTransition(false, false)
    @Test fun customStableClosureValidToInvalid() = customTransition(true, true)
    @Test fun customStableClosureInvalidToValid() = customTransition(true, false)
    private fun customTransition(stable: Boolean, initiallyValid: Boolean) {
        val allowed = mutableStateOf(initiallyValid)
        val revision = mutableStateOf(0)
        val stableValidator: (Float) -> String? = { if (allowed.value) null else "Policy rejects 25" }
        val first: (Float) -> String? = { if (initiallyValid) null else "Policy rejects 25" }
        val second: (Float) -> String? = { if (!initiallyValid) null else "Policy rejects 25" }
        val validator = mutableStateOf(first)
        val applied = mutableListOf<Float>()
        var dismissals = 0
        var composed: ((Float) -> String?)? = null
        var composedRevision = -1
        rule.setContent { MaterialTheme {
            val observed = revision.value
            val current = if (stable) stableValidator else validator.value
            CustomValueInputContent("Distance fixture", "25", { dismissals++ }, applied::add, current)
            SideEffect { composed = current; composedRevision = observed }
        } }
        rule.waitForIdle()
        assertEquals("25", raw())
        assertEquals(initiallyValid, enabled())
        rule.runOnIdle { allowed.value = !initiallyValid; validator.value = second; revision.value++ }
        rule.waitForIdle()
        assertSame(if (stable) stableValidator else second, composed)
        assertEquals(1, composedRevision)
        // Capture the actual erroneous acceptance, if any, before assertions can stop this method.
        val actualRaw = raw()
        val actualErrors = errors()
        val actualEnabled = enabled()
        rule.onNodeWithText("Apply").performClick()
        rule.waitForIdle()
        val actualApplied = applied.toList()
        val actualDismissals = dismissals
        // A real subsequent edit must recover and run the current policy.
        input().performTextReplacement("26")
        val recoveryEnabled = enabled()
        if (recoveryEnabled) rule.onNodeWithText("Apply").performClick()
        val expectedValid = !initiallyValid
        val violations = mutableListOf<String>()
        if (actualRaw != "25") violations += "Draft changed: $actualRaw"
        if (actualEnabled != expectedValid) violations += "Apply enabled=$actualEnabled expected=$expectedValid"
        if ((actualErrors > 0) == expectedValid) violations += "Error count=$actualErrors expected valid=$expectedValid"
        if (actualApplied != if (expectedValid) listOf(25f) else emptyList<Float>()) violations += "Actual Apply callbacks=$actualApplied"
        if (actualDismissals != if (expectedValid) 1 else 0) violations += "Actual dismissals=$actualDismissals"
        if (recoveryEnabled != expectedValid) violations += "Recovery Apply enabled=$recoveryEnabled"
        assertTrue(violations.joinToString("; "), violations.isEmpty())
    }

    @Test fun unitReplacementValidToInvalid() = unitTransition(false, true)
    @Test fun unitReplacementInvalidToValid() = unitTransition(false, false)
    @Test fun unitStableClosureValidToInvalid() = unitTransition(true, true)
    @Test fun unitStableClosureInvalidToValid() = unitTransition(true, false)
    private fun unitTransition(stable: Boolean, initiallyValid: Boolean) {
        val allowed = mutableStateOf(initiallyValid)
        val revision = mutableStateOf(0)
        val stableValidator: (String, Float?, Boolean) -> String? = { _, _, _ -> if (allowed.value) null else "Policy rejects 25" }
        val first: (String, Float?, Boolean) -> String? = { _, _, _ -> if (initiallyValid) null else "Policy rejects 25" }
        val second: (String, Float?, Boolean) -> String? = { _, _, _ -> if (!initiallyValid) null else "Policy rejects 25" }
        val validator = mutableStateOf(first)
        val emitted = mutableListOf<Float>()
        val canonical = mutableStateOf(25f)
        var composed: ((String, Float?, Boolean) -> String?)? = null
        var composedRevision = -1
        rule.setContent { MaterialTheme {
            val observed = revision.value
            val current = if (stable) stableValidator else validator.value
            BallisticUnitTextField(canonical.value, { emitted.add(it); canonical.value = it }, true, "m", "yd", { it }, { it }, { it.toInt().toString() }, current, externalResetKey = "fixed")
            SideEffect { composed = current; composedRevision = observed }
        } }
        rule.waitForIdle()
        assertEquals("25", raw())
        assertEquals(!initiallyValid, errors() > 0)
        rule.runOnIdle { allowed.value = !initiallyValid; validator.value = second; revision.value++ }
        rule.waitForIdle()
        assertSame(if (stable) stableValidator else second, composed)
        assertEquals(1, composedRevision)
        val actualRaw = raw()
        val actualErrors = errors()
        val validatorOnlyEmissions = emitted.toList()
        // Display error does not block the existing finite typing callback contract.
        input().performTextReplacement("26")
        val recoveryErrors = errors()
        val recoveryEmissions = emitted.toList()
        val violations = mutableListOf<String>()
        if (actualRaw != "25") violations += "Draft changed: $actualRaw"
        if ((actualErrors > 0) != initiallyValid) violations += "Error count=$actualErrors expected rejected=$initiallyValid"
        if (validatorOnlyEmissions.isNotEmpty()) violations += "Validator-only emitted=$validatorOnlyEmissions"
        if ((recoveryErrors > 0) != initiallyValid) violations += "Recovery error=$recoveryErrors"
        if (recoveryEmissions != listOf(26f)) violations += "Finite recovery emitted=$recoveryEmissions"
        assertTrue(violations.joinToString("; "), violations.isEmpty())
    }

    private fun customParser(prefill: String, typed: String?, expectedRaw: String, expected: Float?) {
        val applied = mutableListOf<Float>()
        var dismissed = 0
        rule.setContent { MaterialTheme { CustomValueInputContent("Distance fixture", prefill, { dismissed++ }, applied::add, { null }) } }
        if (typed != null) input().performTextReplacement(typed)
        assertEquals(expectedRaw, raw())
        if (expected == null) rule.onNodeWithText("Apply").assertIsNotEnabled() else {
            rule.onNodeWithText("Apply").assertIsEnabled().performClick()
            assertEquals(listOf(expected.toRawBits()), applied.map { it.toRawBits() })
            assertEquals(1, dismissed)
        }
    }
    @Test fun customCommaNormalizes() = customParser("", "25,5", "25.5", 25.5f)
    @Test fun customMalformedDoesNotApply() = customParser("", "1..2", "1..2", null)
    @Test fun customIncompleteDoesNotApply() = customParser("", "-", "-", null)
    @Test fun customExternalNaNDoesNotApply() = customParser("NaN", null, "NaN", null)
    @Test fun customExternalPositiveInfinityDoesNotApply() = customParser("Infinity", null, "Infinity", null)
    @Test fun customExternalNegativeInfinityDoesNotApply() = customParser("-Infinity", null, "-Infinity", null)
    @Test fun customTypedNaNLettersFiltered() = customParser("", "NaN", "", null)
    @Test fun customTypedInfinityLettersFiltered() = customParser("", "Infinity", "", null)
    @Test fun customZeroCompatibility() = customParser("", "0", "0", 0f)
    @Test fun customNegativeCompatibility() = customParser("", "-25", "-25", -25f)
    @Test fun customCancelDoesNotApply() {
        val applied = mutableListOf<Float>(); var dismissed = 0
        rule.setContent { MaterialTheme { CustomValueInputContent("Distance fixture", "25", { dismissed++ }, applied::add, { null }) } }
        rule.onNodeWithText("Cancel").performClick()
        assertTrue(applied.isEmpty()); assertEquals(1, dismissed)
    }
    @Test fun currentValueOnlyChangeIsObservationalPolicyOpen() {
        val current = mutableStateOf("25")
        rule.setContent { MaterialTheme { CustomValueInputContent("Distance fixture", current.value, {}, {}, { null }) } }
        input().performTextReplacement("26")
        rule.runOnIdle { current.value = "100" }
        // Observation only: no new reset API or expectation imposed on production.
        assertEquals("26", raw())
    }
    @Test fun unitZeroAndNegativeRemainFiniteCallbacks() {
        val canonical = mutableStateOf(25f); val emitted = mutableListOf<Float>()
        rule.setContent { MaterialTheme {
            BallisticUnitTextField(canonical.value, { emitted.add(it); canonical.value = it }, true, "m", "yd",
                { it }, { it }, { it.toString() }, { _, _, _ -> null })
        } }
        input().performTextReplacement("0"); assertEquals("0", raw())
        input().performTextReplacement("-25"); assertEquals("-25", raw())
        assertEquals(listOf(0f.toRawBits(), (-25f).toRawBits()), emitted.map { it.toRawBits() })
    }
    @Test fun unitExplicitResetAndUnitReconciliationDoNotEmit() {
        val reset = mutableStateOf(0); val metric = mutableStateOf(true); val emitted = mutableListOf<Float>()
        rule.setContent { MaterialTheme {
            BallisticUnitTextField(25f, emitted::add, metric.value, "m", "yd", { it * 2f }, { it / 2f }, { it.toString() },
                { _, _, _ -> null }, externalResetKey = reset.value)
        } }
        input().performTextReplacement("-"); assertEquals("-", raw())
        rule.runOnIdle { reset.value++ }; assertEquals("25.0", raw())
        rule.runOnIdle { metric.value = false }; assertEquals("50.0", raw())
        assertTrue(emitted.isEmpty())
    }
    @Test fun unitNonfiniteConvertedCanonicalRejectsAndFiniteEditRecovers() {
        val bad = mutableStateOf(true); val canonical = mutableStateOf(25f); val emitted = mutableListOf<Float>()
        rule.setContent { MaterialTheme {
            BallisticUnitTextField(canonical.value, { emitted.add(it); canonical.value = it }, false, "m", "yd",
                { it }, { if(bad.value) Float.POSITIVE_INFINITY else it }, { it.toString() }, { _, _, _ -> null })
        } }
        input().performTextReplacement("26"); assertEquals("26", raw()); assertTrue(emitted.isEmpty())
        rule.runOnIdle { bad.value = false }
        input().performTextReplacement("27"); assertEquals("27", raw()); assertEquals(listOf(27f), emitted)
    }
}
