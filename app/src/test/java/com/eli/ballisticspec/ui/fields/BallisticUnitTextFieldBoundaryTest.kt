package com.eli.ballisticspec.ui.fields

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.SemanticsProperties
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticUnitTextField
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BallisticUnitTextFieldBoundaryTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var priorLocale: Locale
    @Before fun setup() { priorLocale = Locale.getDefault(); Locale.setDefault(Locale.US) }
    @After fun restoreLocale() { Locale.setDefault(priorLocale) }
    private fun input() = rule.onNode(hasSetTextAction())
    private fun raw(expected: String) = input().assert(SemanticsMatcher.expectValue(SemanticsProperties.InputText, AnnotatedString(expected)))

    @Test fun convertedNaNDoesNotEmitAndRecovers() = invalidConversion(Float.NaN)
    @Test fun convertedPositiveInfinityDoesNotEmitAndRecovers() = invalidConversion(Float.POSITIVE_INFINITY)
    @Test fun convertedNegativeInfinityDoesNotEmitAndRecovers() = invalidConversion(Float.NEGATIVE_INFINITY)
    private fun invalidConversion(bad: Float) {
        val canonical = mutableStateOf(10f)
        val badMode = mutableStateOf(true)
        val emitted = mutableListOf<Float>()
        val validated = mutableListOf<Pair<String, Float?>>()
        rule.setContent { MaterialTheme {
            BallisticUnitTextField(canonical.value, { emitted.add(it); canonical.value=it }, false, "M", "I",
                { it }, { if (badMode.value) bad else it }, { it.toString() },
                { text, parsed, _ -> validated.add(text to parsed); null })
        } }
        input().performTextReplacement("25")
        rule.runOnIdle { assertTrue("Converted nonfinite canonical must not emit", emitted.isEmpty()) }
        raw("25")
        rule.runOnIdle {
            assertEquals(10f.toRawBits(), canonical.value.toRawBits())
            assertTrue(validated.any { it.first == "25" && it.second == 25f })
            badMode.value=false
        }
        input().performTextReplacement("26")
        raw("26")
        rule.runOnIdle { assertEquals(listOf(26f.toRawBits()), emitted.map { it.toRawBits() }); assertEquals(26f.toRawBits(), canonical.value.toRawBits()) }
    }

    private val canonical = mutableStateOf(10f)
    private val metric = mutableStateOf(true)
    private val reset = mutableStateOf(0)
    private val emitted = mutableListOf<Float>()
    private val validated = mutableListOf<String>()
    private fun mount() {
        rule.setContent { MaterialTheme {
            BallisticUnitTextField(canonical.value, { emitted.add(it); canonical.value=it }, metric.value, "M", "I",
                { it*2f }, { it/2f }, { it.toString() }, { text, parsed, _ ->
                    validated.add(text)
                    if (parsed != null && !parsed.isFinite()) "External nonfinite fixture" else null
                }, externalResetKey=reset.value)
        } }
    }
    @Test fun germanCommaNormalizesRawAndEmitsExactFiniteValue() {
        Locale.setDefault(Locale.GERMANY); mount()
        input().performTextReplacement("25,5"); raw("25.5")
        rule.runOnIdle { assertEquals(listOf(25.5f.toRawBits()), emitted.map { it.toRawBits() }) }
    }
    @Test fun incompleteMinusAndMultipleDotsDoNotEmit() {
        mount(); input().performTextReplacement("-"); raw("-")
        input().performTextReplacement("1..2"); raw("1..2")
        rule.runOnIdle { assertTrue(emitted.isEmpty()) }
    }
    @Test fun trailingDecimalSurvivesCanonicalEcho() {
        mount(); input().performTextReplacement("2."); raw("2.")
        rule.runOnIdle { assertEquals(listOf(2f.toRawBits()), emitted.map { it.toRawBits() }) }
    }
    @Test fun externalResetReformatsWithoutCallback() {
        mount(); input().performTextReplacement("-")
        rule.runOnIdle { reset.value++ }; raw("10.0")
        rule.runOnIdle { assertTrue(emitted.isEmpty()) }
    }
    @Test fun externalCanonicalReplacementReformatsWithoutCallback() {
        mount(); rule.runOnIdle { canonical.value=30f }; raw("30.0")
        rule.runOnIdle { assertTrue(emitted.isEmpty()) }
    }
    @Test fun unitReplacementReformatsWithoutCallback() {
        mount(); rule.runOnIdle { metric.value=false }; raw("20.0")
        rule.runOnIdle { assertTrue(emitted.isEmpty()); assertEquals(10f.toRawBits(), canonical.value.toRawBits()) }
    }
    @Test fun externalNonfiniteValuesUseDisplayAndValidatorWithoutEmission() {
        mount()
        for (value in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            rule.runOnIdle { canonical.value=value }
            raw(value.toString())
            rule.onNodeWithText("External nonfinite fixture").assertExists()
            rule.runOnIdle { assertTrue(emitted.isEmpty()); assertTrue(validated.contains(value.toString())) }
        }
    }
    @Test fun typedNaNIsFilteredToEmptyBeforeCanonicalBoundary() = typedLetters("NaN")
    @Test fun typedInfinityIsFilteredToEmptyBeforeCanonicalBoundary() = typedLetters("Infinity")
    private fun typedLetters(text: String) {
        mount(); input().performTextReplacement(text); raw("")
        rule.runOnIdle { assertTrue(emitted.isEmpty()); assertTrue(validated.contains("")) }
    }
}
