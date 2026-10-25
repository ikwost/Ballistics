package com.eli.ballisticspec.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BallisticFormatterTest {

    @Test
    fun formatElevation_arrows_precise() {
        val formatted = BallisticFormatter.formatElevation(
            elevationMil = 5.25f,
            style = HoldIndicatorStyle.ARROWS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("▲ 5.25", formatted)
    }

    @Test
    fun formatElevation_arrows_negative() {
        val formatted = BallisticFormatter.formatElevation(
            elevationMil = -1.50f,
            style = HoldIndicatorStyle.ARROWS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("▼ 1.50", formatted)
    }

    @Test
    fun formatElevation_letters_rounded() {
        val formatted = BallisticFormatter.formatElevation(
            elevationMil = 5.23f,
            style = HoldIndicatorStyle.LETTERS,
            precision = HoldPrecision.ROUNDED,
            clickSizeMil = 0.1f
        )
        assertEquals("5.2 U", formatted)
    }

    @Test
    fun formatElevation_plusMinus_precise() {
        val formatted = BallisticFormatter.formatElevation(
            elevationMil = 5.25f,
            style = HoldIndicatorStyle.PLUS_MINUS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("+5.25", formatted)
    }

    @Test
    fun formatWindage_arrows_leftAndRight() {
        val left = BallisticFormatter.formatWindage(
            windageMil = 1.50f,
            style = HoldIndicatorStyle.ARROWS,
            precision = HoldPrecision.PRECISE
        )
        val right = BallisticFormatter.formatWindage(
            windageMil = -1.50f,
            style = HoldIndicatorStyle.ARROWS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("◄ 1.50", left)
        assertEquals("► 1.50", right)
    }

    @Test
    fun formatWindage_letters() {
        val left = BallisticFormatter.formatWindage(
            windageMil = 1.50f,
            style = HoldIndicatorStyle.LETTERS,
            precision = HoldPrecision.PRECISE
        )
        val right = BallisticFormatter.formatWindage(
            windageMil = -1.50f,
            style = HoldIndicatorStyle.LETTERS,
            precision = HoldPrecision.PRECISE
        )
        assertEquals("1.50 L", left)
        assertEquals("1.50 R", right)
    }

    @Test fun roundedQuantumKeepsAdjacentFiveHundredthAndEighthValuesDistinct() {
        for ((v, expected) in listOf(.10f to "0.10 U", .15f to "0.15 U", .20f to "0.20 U")) {
            assertEquals(expected, BallisticFormatter.formatElevation(v, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, .05f))
        }
        assertEquals("0.125 R", BallisticFormatter.formatWindage(-.125f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, .125f))
        assertEquals("5.2 U", BallisticFormatter.formatElevation(5.23f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED))
    }

    @Test fun tiesAndWindDirectionRetainExistingFloatRoundConvention() {
        assertEquals("0.0 U", BallisticFormatter.formatElevation(.25f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, .5f))
        assertEquals("1.0 U", BallisticFormatter.formatElevation(.75f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, .5f))
        assertEquals("0.50 L", BallisticFormatter.formatWindage(.5f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, .05f))
        assertEquals("0.50 R", BallisticFormatter.formatWindage(-.5f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, .05f))
    }

    private fun rejected(block: () -> String) {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { block() }
    }
    @Test fun nonfiniteHoldsRejectForBothFunctionsAndPrecisions() {
        for (value in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            for (precision in HoldPrecision.entries) {
                rejected { BallisticFormatter.formatElevation(value, HoldIndicatorStyle.LETTERS, precision) }
                rejected { BallisticFormatter.formatWindage(value, HoldIndicatorStyle.LETTERS, precision) }
            }
        }
    }
    @Test fun roundedRejectsInvalidUsedStepAndFloatQuantizationOverflow() {
        for (step in listOf(0f, -.1f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            rejected { BallisticFormatter.formatElevation(1f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, step) }
            rejected { BallisticFormatter.formatWindage(1f, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, step) }
        }
        rejected { BallisticFormatter.formatElevation(Float.MAX_VALUE, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, .1f) }
        rejected { BallisticFormatter.formatWindage(Float.MAX_VALUE, HoldIndicatorStyle.LETTERS, HoldPrecision.ROUNDED, Float.MIN_VALUE) }
    }
    @Test fun preciseDoesNotUseClickStepAndRemainsTwoDecimalsUnderGermanLocale() {
        val original = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            for (step in listOf(0f, -.1f, Float.NaN, Float.POSITIVE_INFINITY)) {
                assertEquals("5.23 U", BallisticFormatter.formatElevation(5.23f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE, step))
                assertEquals("1.50 L", BallisticFormatter.formatWindage(1.5f, HoldIndicatorStyle.LETTERS, HoldPrecision.PRECISE, step))
            }
        } finally { java.util.Locale.setDefault(original) }
    }
}
