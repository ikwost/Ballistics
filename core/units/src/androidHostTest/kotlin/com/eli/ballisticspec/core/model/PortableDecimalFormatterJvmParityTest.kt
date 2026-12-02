package com.eli.ballisticspec.core.model

import java.math.BigDecimal
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class PortableDecimalFormatterJvmParityTest {
    @Test
    fun matchesUsFormatterWithTheDocumentedZeroNormalization() {
        val values = listOf(
            -0.0, -0.001, 1.005, -2.675, 9.995, 0.125, 2.5, -3.75,
            Float.MAX_VALUE.toDouble(), Double.MAX_VALUE, Double.MIN_VALUE, 1e-4, 1e20, 1e23
        )
        for (value in values) {
            for (places in listOf(0, 1, 2, 4, 12)) {
                val formatted = String.format(Locale.US, "%.${places}f", value)
                val expected = if (formatted.startsWith('-') && formatted.drop(1).all { it == '0' || it == '.' }) {
                    formatted.drop(1)
                } else {
                    formatted
                }
                assertEquals(expected, PortableDecimalFormatter.formatFixedUs(value, places), "value=$value places=$places")
            }
        }
    }

    @Test
    fun matchesBigDecimalScaleAcrossFloatRepresentations() {
        for (step in listOf(Float.MIN_VALUE, 2.5e-6f, 1e-4f, 0.25f, 1f, 20f, Float.MAX_VALUE)) {
            val expected = BigDecimal(step.toString()).stripTrailingZeros().scale().coerceAtLeast(0)
            assertEquals(expected, PortableDecimalFormatter.decimalPlacesForStep(step), "step=$step")
        }
    }
}
