package com.eli.ballisticspec.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PortableDecimalFormatterParityTest {
    @Test
    fun roundsHalfUpAndHandlesCarryAcrossTheDecimalPoint() {
        assertEquals("1.01", PortableDecimalFormatter.formatFixedUs(1.005, 2))
        assertEquals("-1.01", PortableDecimalFormatter.formatFixedUs(-1.005, 2))
        assertEquals("10.00", PortableDecimalFormatter.formatFixedUs(9.995, 2))
        assertEquals("3", PortableDecimalFormatter.formatFixedUs(2.5, 0))
        assertEquals("3", PortableDecimalFormatter.formatFixedUs(2.5, -1))
    }

    @Test
    fun expandsScientificNotationAndNormalizesRoundedZero() {
        assertEquals("0.00001", PortableDecimalFormatter.formatFixedUs(1e-5, 5))
        assertEquals("100000000000000000000.00", PortableDecimalFormatter.formatFixedUs(1e20, 2))
        assertEquals("0." + "0".repeat(323) + "5", PortableDecimalFormatter.formatFixedUs(Double.MIN_VALUE, 324))
        assertEquals("0.00", PortableDecimalFormatter.formatFixedUs(-0.0, 2))
        assertEquals("0.00", PortableDecimalFormatter.formatFixedUs(-0.001, 2))
    }

    @Test
    fun derivesDecimalPlacesFromPlainAndScientificSteps() {
        assertEquals(0, PortableDecimalFormatter.decimalPlacesForStep(1f))
        assertEquals(2, PortableDecimalFormatter.decimalPlacesForStep(0.25f))
        assertEquals(4, PortableDecimalFormatter.decimalPlacesForStep(1e-4f))
        assertEquals(7, PortableDecimalFormatter.decimalPlacesForStep(2.5e-6f))
    }

    @Test
    fun rejectsNonFiniteValuesAndInvalidSteps() {
        assertFailsWith<IllegalArgumentException> { PortableDecimalFormatter.formatFixedUs(Double.NaN, 2) }
        assertFailsWith<IllegalArgumentException> { PortableDecimalFormatter.formatFixedUs(Double.POSITIVE_INFINITY, 2) }
        for (step in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { PortableDecimalFormatter.decimalPlacesForStep(step) }
        }
    }
}
