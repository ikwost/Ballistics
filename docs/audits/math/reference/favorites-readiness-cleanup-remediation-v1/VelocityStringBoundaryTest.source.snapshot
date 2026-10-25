package com.eli.ballisticspec.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class VelocityStringBoundaryTest {
    @Test fun fpsNaNRejects() { assertEquals("", UnitConverterUtil.fpsToMpsString("NaN")) }
    @Test fun fpsPositiveInfinityRejects() { assertEquals("", UnitConverterUtil.fpsToMpsString("Infinity")) }
    @Test fun fpsNegativeInfinityRejects() { assertEquals("", UnitConverterUtil.fpsToMpsString("-Infinity")) }
    @Test fun mpsNaNRejects() { assertEquals("", UnitConverterUtil.mpsToFpsString("NaN")) }
    @Test fun mpsPositiveInfinityRejects() { assertEquals("", UnitConverterUtil.mpsToFpsString("Infinity")) }
    @Test fun mpsNegativeInfinityRejects() { assertEquals("", UnitConverterUtil.mpsToFpsString("-Infinity")) }
    @Test fun fpsFiniteOverflowRejects() { assertEquals("", UnitConverterUtil.fpsToMpsString("1e30")) }
    @Test fun mpsFiniteOverflowRejects() { assertEquals("", UnitConverterUtil.mpsToFpsString("1e30")) }
    @Test fun fpsExactFloatAboveIntMaxRejects() { assertEquals("", UnitConverterUtil.fpsToMpsString("7045550080")) }
    @Test fun mpsExactFloatAboveIntMaxRejects() { assertEquals("", UnitConverterUtil.mpsToFpsString("654553024")) }
    @Test fun ordinaryValuesKeepExistingRounding() {
        assertEquals("914", UnitConverterUtil.fpsToMpsString("3000"))
        assertEquals("3000", UnitConverterUtil.mpsToFpsString("914.4"))
    }
    @Test fun nearTenStrictBoundaryAndOutsideKeepExistingPolicy() {
        assertEquals("1000", UnitConverterUtil.mpsToFpsString("305"))
        assertEquals("1004", UnitConverterUtil.mpsToFpsString("306"))
        assertEquals("982", UnitConverterUtil.mpsToFpsString("299.46600341796875"))
    }
    @Test fun negativeFiniteAndZeroRemainSupported() {
        assertEquals("-914", UnitConverterUtil.fpsToMpsString("-3000"))
        assertEquals("-3000", UnitConverterUtil.mpsToFpsString("-914.4"))
        assertEquals("0", UnitConverterUtil.fpsToMpsString("0"))
        assertEquals("0", UnitConverterUtil.mpsToFpsString("-0.0"))
    }
    @Test fun blankAndMalformedRemainEmpty() {
        for (raw in listOf("", " ", "not-a-number", "1..2")) {
            assertEquals("", UnitConverterUtil.fpsToMpsString(raw))
            assertEquals("", UnitConverterUtil.mpsToFpsString(raw))
        }
    }
}
