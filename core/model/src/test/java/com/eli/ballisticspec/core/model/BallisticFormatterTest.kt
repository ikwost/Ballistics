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

    @Test fun matchesJvmStringFormatAndBigDecimalAcrossFiniteEdgeCases() {
        val values = listOf(
            0f, -0.0f,
            0.001f, -0.001f,
            0.005f, -0.005f,
            0.015f, -0.015f,
            0.025f, -0.025f,
            0.125f, -0.125f,
            0.375f, -0.375f,
            0.625f, -0.625f,
            0.875f, -0.875f,
            0.099f, -0.099f,
            0.995f, -0.995f,
            5.23f, -5.23f,
            Float.MAX_VALUE, -Float.MAX_VALUE,
            Float.MIN_VALUE, -Float.MIN_VALUE
        )
        val steps = listOf(0.1f, 0.05f, 0.125f, 0.5f, 1.0f, 10.0f, 1.0E-4f, 1.25E-4f, 1.0E7f)
        val originalLocale = java.util.Locale.getDefault()
        try {
            for (locale in listOf(java.util.Locale.US, java.util.Locale.GERMANY)) {
                java.util.Locale.setDefault(locale)
                for (value in values) {
                    for (step in steps) {
                        for (precision in HoldPrecision.entries) {
                            val expectedRounded = if (precision == HoldPrecision.ROUNDED) {
                                val clicks = value / step
                                val quantized = if (clicks.isFinite()) kotlin.math.round(clicks) * step else Float.NaN
                                if (quantized.isFinite()) quantized else null
                            } else {
                                value
                            }
                            if (expectedRounded == null) {
                                for (style in HoldIndicatorStyle.entries) {
                                    rejected { BallisticFormatter.formatElevation(value, style, precision, step) }
                                    rejected { BallisticFormatter.formatWindage(value, style, precision, step) }
                                }
                                continue
                            }
                            val decimals = if (precision == HoldPrecision.ROUNDED) {
                                java.math.BigDecimal(step.toString()).stripTrailingZeros().scale().coerceAtLeast(0)
                            } else {
                                2
                            }
                            val formatted = java.lang.String.format(
                                java.util.Locale.US,
                                "%.${decimals}f",
                                kotlin.math.abs(expectedRounded)
                            )
                            for (style in HoldIndicatorStyle.entries) {
                                val expectedElevation = when (style) {
                                    HoldIndicatorStyle.ARROWS -> if (expectedRounded >= 0) "▲ $formatted" else "▼ $formatted"
                                    HoldIndicatorStyle.LETTERS -> if (expectedRounded >= 0) "$formatted U" else "$formatted D"
                                    HoldIndicatorStyle.PLUS_MINUS -> if (expectedRounded >= 0) "+$formatted" else "-$formatted"
                                }
                                val expectedWindage = when (style) {
                                    HoldIndicatorStyle.ARROWS -> if (expectedRounded >= 0) "◄ $formatted" else "► $formatted"
                                    HoldIndicatorStyle.LETTERS -> if (expectedRounded >= 0) "$formatted L" else "$formatted R"
                                    HoldIndicatorStyle.PLUS_MINUS -> if (expectedRounded >= 0) "+$formatted" else "-$formatted"
                                }
                                assertEquals(
                                    "elevation value=$value step=$step precision=$precision style=$style locale=$locale",
                                    expectedElevation,
                                    BallisticFormatter.formatElevation(value, style, precision, step)
                                )
                                assertEquals(
                                    "windage value=$value step=$step precision=$precision style=$style locale=$locale",
                                    expectedWindage,
                                    BallisticFormatter.formatWindage(value, style, precision, step)
                                )
                            }
                        }
                    }
                }
            }
        } finally {
            java.util.Locale.setDefault(originalLocale)
        }
    }
}
