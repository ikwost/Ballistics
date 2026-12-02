package com.eli.ballisticspec.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class BallisticFormatterCommonTest {

    @Serializable
    private data class HoldFormattingPrefs(
        val style: HoldIndicatorStyle = HoldIndicatorStyle.ARROWS,
        val precision: HoldPrecision = HoldPrecision.PRECISE
    )

    private val json = Json { encodeDefaults = true }

    @Test
    fun formatsElevationAndWindageAcrossAllStylesAndPrecisions() {
        assertEquals("▲ 5.25", BallisticFormatter.formatElevation(5.25f, HoldIndicatorStyle.ARROWS, HoldPrecision.PRECISE))
        assertEquals("▼ 1.50", BallisticFormatter.formatElevation(-1.50f, HoldIndicatorStyle.ARROWS, HoldPrecision.PRECISE))
        assertEquals("5.2 U", BallisticFormatter.formatElevation(5.23f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.1f))
        assertEquals("5.2 D", BallisticFormatter.formatElevation(-5.23f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.1f))
        assertEquals("+5.25", BallisticFormatter.formatElevation(5.25f, HoldIndicatorStyle.PLUS_MINUS, HoldPrecision.PRECISE))
        assertEquals("-5.25", BallisticFormatter.formatElevation(-5.25f, HoldIndicatorStyle.PLUS_MINUS, HoldPrecision.PRECISE))

        assertEquals("◄ 1.50", BallisticFormatter.formatWindage(1.50f, HoldIndicatorStyle.ARROWS, HoldPrecision.PRECISE))
        assertEquals("► 1.50", BallisticFormatter.formatWindage(-1.50f, HoldIndicatorStyle.ARROWS, HoldPrecision.PRECISE))
        assertEquals("1.50 L", BallisticFormatter.formatWindage(1.50f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE))
        assertEquals("1.50 R", BallisticFormatter.formatWindage(-1.50f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE))
        assertEquals("+0.13", BallisticFormatter.formatWindage(0.125f, HoldIndicatorStyle.PLUS_MINUS, HoldPrecision.PRECISE))
        assertEquals("-0.13", BallisticFormatter.formatWindage(-0.125f, HoldIndicatorStyle.PLUS_MINUS, HoldPrecision.PRECISE))
    }

    @Test
    fun roundedPrecisionDerivesDecimalPlacesFromStepIncludingScientificNotation() {
        assertEquals("0.10 U", BallisticFormatter.formatElevation(0.10f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.05f))
        assertEquals("0.15 U", BallisticFormatter.formatElevation(0.15f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.05f))
        assertEquals("0.20 U", BallisticFormatter.formatElevation(0.20f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.05f))
        assertEquals("0.125 R", BallisticFormatter.formatWindage(-0.125f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.125f))
        assertEquals("5 U", BallisticFormatter.formatElevation(5.23f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 1.0f))
        assertEquals("10 U", BallisticFormatter.formatElevation(7.0f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 10.0f))
        assertEquals("0.0003 U", BallisticFormatter.formatElevation(0.0003f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 1.0E-4f))
        assertEquals("0.000250 U", BallisticFormatter.formatElevation(0.00025f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 1.25E-4f))
        assertEquals("0." + "0".repeat(46) + " U", BallisticFormatter.formatElevation(0f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, Float.MIN_VALUE))
        assertEquals("10000000 U", BallisticFormatter.formatElevation(1.0E7f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 1.0E7f))
    }

    @Test
    fun preservesHalfUpDisplayRoundingAndFloatQuantizationTies() {
        assertEquals("0.13 U", BallisticFormatter.formatElevation(0.125f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE))
        assertEquals("0.63 U", BallisticFormatter.formatElevation(0.625f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE))
        assertEquals("1.00 U", BallisticFormatter.formatElevation(0.995f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE))
        assertEquals("0.10 U", BallisticFormatter.formatElevation(0.099f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE))
        assertEquals("0 U", BallisticFormatter.formatElevation(0.5f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 1.0f))
        assertEquals("2 U", BallisticFormatter.formatElevation(1.5f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 1.0f))
        assertEquals("0.0 U", BallisticFormatter.formatElevation(0.25f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.5f))
        assertEquals("1.0 U", BallisticFormatter.formatElevation(0.75f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.5f))
        assertEquals("10 U", BallisticFormatter.formatElevation(9.999f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 1.0f))
    }

    @Test
    fun handlesSignedZeroTinyNegativeAndLargeFiniteHolds() {
        assertEquals("+0.00", BallisticFormatter.formatElevation(0.0f, HoldIndicatorStyle.PLUS_MINUS, HoldPrecision.PRECISE))
        assertEquals("+0.00", BallisticFormatter.formatElevation(-0.0f, HoldIndicatorStyle.PLUS_MINUS, HoldPrecision.PRECISE))
        assertEquals("0.00 U", BallisticFormatter.formatElevation(-0.0f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE))
        assertEquals("▲ 0.00", BallisticFormatter.formatElevation(-0.0f, HoldIndicatorStyle.ARROWS, HoldPrecision.PRECISE))

        assertEquals("+0.0", BallisticFormatter.formatElevation(-0.04f, HoldIndicatorStyle.PLUS_MINUS, HoldPrecision.ROUNDED, 0.1f))
        assertEquals("0.0 U", BallisticFormatter.formatElevation(-0.04f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.1f))
        assertEquals("▲ 0.0", BallisticFormatter.formatElevation(-0.04f, HoldIndicatorStyle.ARROWS, HoldPrecision.ROUNDED, 0.1f))

        assertEquals("-0.00", BallisticFormatter.formatElevation(-0.001f, HoldIndicatorStyle.PLUS_MINUS, HoldPrecision.PRECISE))
        assertEquals("0.00 D", BallisticFormatter.formatElevation(-0.001f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE))
        assertEquals("▼ 0.00", BallisticFormatter.formatElevation(-0.001f, HoldIndicatorStyle.ARROWS, HoldPrecision.PRECISE))
        assertEquals("► 0.00", BallisticFormatter.formatWindage(-0.001f, HoldIndicatorStyle.ARROWS, HoldPrecision.PRECISE))
        assertEquals("0.00 R", BallisticFormatter.formatWindage(-0.001f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE))

        assertEquals(
            "340282346638528860000000000000000000000.00 U",
            BallisticFormatter.formatElevation(Float.MAX_VALUE, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE)
        )
    }

    @Test
    fun rejectsNonFiniteHoldsInvalidStepsAndQuantizationOverflow() {
        for (value in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            for (precision in HoldPrecision.entries) {
                assertFailsWith<IllegalArgumentException> {
                    BallisticFormatter.formatElevation(value, HoldIndicatorStyle.LETTERS, precision)
                }
                assertFailsWith<IllegalArgumentException> {
                    BallisticFormatter.formatWindage(value, HoldIndicatorStyle.LETTERS, precision)
                }
            }
        }

        for (step in listOf(0f, -0.1f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> {
                BallisticFormatter.formatElevation(1f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, step)
            }
            assertFailsWith<IllegalArgumentException> {
                BallisticFormatter.formatWindage(1f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, step)
            }
            assertEquals("5.23 U", BallisticFormatter.formatElevation(5.23f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE, step))
            assertEquals("1.50 L", BallisticFormatter.formatWindage(1.5f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE, step))
        }

        assertFailsWith<IllegalArgumentException> {
            BallisticFormatter.formatElevation(Float.MAX_VALUE, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, 0.1f)
        }
        assertFailsWith<IllegalArgumentException> {
            BallisticFormatter.formatWindage(Float.MAX_VALUE, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, Float.MIN_VALUE)
        }
    }

    @Test
    fun holdEnumsRoundTripJsonAndParseCaseInsensitively() {
        assertEquals(HoldIndicatorStyle.ARROWS, HoldIndicatorStyle.fromValue("unknown"))
        assertEquals(HoldIndicatorStyle.LETTERS, HoldIndicatorStyle.fromValue(" letters "))
        assertEquals(HoldIndicatorStyle.PLUS_MINUS, HoldIndicatorStyle.fromValue("plus_minus"))

        assertEquals(HoldPrecision.PRECISE, HoldPrecision.fromValue("unknown"))
        assertEquals(HoldPrecision.ROUNDED, HoldPrecision.fromValue(" rounded "))

        for (style in HoldIndicatorStyle.entries) {
            for (precision in HoldPrecision.entries) {
                val encoded = json.encodeToString(HoldFormattingPrefs(style = style, precision = precision))
                val decoded = json.decodeFromString<HoldFormattingPrefs>(encoded)
                assertEquals(HoldFormattingPrefs(style = style, precision = precision), decoded)
            }
        }
    }
}
