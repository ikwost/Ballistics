package com.eli.ballisticspec.feature.sniper.ui.components

import org.junit.Assert.*
import org.junit.Test

/** FIRST helper coverage over a reviewed source-equivalent extraction of the legacy kernel.
 * This does not reproduce the public dialog callback or its blocked custom-text path. */
class TargetMillingRangeBoundaryTest {
    private fun range(text: String, angle: Float = 1f, mil: Boolean = true): Float =
        calculateTargetMillingRange(text, true, 76.2f, angle, mil)
    private fun invalid(text: String, angle: Float = 1f) { assertTrue("Unavailable milling result", range(text, angle).isNaN()) }
    @Test fun malformedDoesNotSubstituteDefault() = invalid("bad")
    @Test fun blankDoesNotSubstituteDefault() = invalid("")
    @Test fun nanIsUnavailable() = invalid("NaN")
    @Test fun positiveInfinityIsUnavailable() = invalid("Infinity")
    @Test fun negativeInfinityIsUnavailable() = invalid("-Infinity")
    @Test fun zeroHeightIsUnavailable() = invalid("0")
    @Test fun negativeHeightIsUnavailable() = invalid("-50")
    @Test fun finalFloatOverflowIsUnavailable() = invalid("1e100")
    @Test fun finalFloatZeroUnderflowIsUnavailable() = invalid("1e-100")
    @Test fun doubleNumeratorOverflowIsUnavailable() = invalid("1e308")
    @Test fun zeroAngleIsUnavailable() = invalid("50", 0f)
    @Test fun negativeAngleIsUnavailable() = invalid("50", -1f)
    @Test fun equalLegacyAngleThresholdIsUnavailable() = invalid("50", .05f)
    @Test fun nanAngleIsUnavailable() = invalid("50", Float.NaN)
    @Test fun infiniteAngleIsUnavailable() = invalid("50", Float.POSITIVE_INFINITY)
    @Test fun promotedNumeratorPreservesFiniteFinalFloat() { assertEquals(3e38f, range("3e38", 10f), 3e32f) }
    @Test fun largeFiniteRangeAboveIntIsSupported() { assertEquals(3e9f, range("3e8"), 3e3f) }
    @Test fun earlierThreeE37ControlDidNotOverflowFloatNumerator() { assertEquals(3e37f, range("3e37", 10f), 3e31f) }
    @Test fun promotedTextBelowFloatMinimumCanProduceRepresentableResult() { assertEquals(Float.MIN_VALUE.toRawBits(), range("1e-46").toRawBits()) }
    @Test fun milFiftyCentimeterReferenceIsFiveHundredMeters() { assertEquals(500f, range("50"), .001f) }
    @Test fun analyticMoaRelationUsesDeclaredConstant() { assertEquals(500f, range("50", 3.43775f, false), .001f) }
    @Test fun oneMoaRetainsRoundedConstant() { assertEquals(1718.875f, range("50", 1f, false), .001f) }
    @Test fun nominalPresetStillIgnoresCustomText() { assertEquals(508f, calculateTargetMillingRange("bad", false, 76.2f, 1.5f, true), .001f) }
    @Test fun exactlyTenRangeIsPreservedForExistingConfirmThreshold() { assertEquals(10f, range("1"), 0f) }
    @Test fun greaterThanTenIsPreservedForExistingConfirmThreshold() { assertEquals(11f, range("1.1"), .001f) }
    @Test fun validTextRecoversAfterInvalidHelperCall() { assertTrue(range("bad").isNaN()); assertEquals(500f, range("50"), .001f) }
    @Test fun overflowingPresetFloatNumeratorRetainsValidatedDoubleFallback() {
        assertEquals(3e38f, calculateTargetMillingRange("bad", false, 3e38f, 10f, true), 3e32f)
    }
}
