package com.eli.ballisticspec.core.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Literal software-template boundaries; no official target or empirical accuracy claim. */
class TargetDimensionsBoundaryTest {
    private fun rectangle(width: Float = 100f, height: Float = 200f, aspect: Float = 0f) =
        TargetDimensions(TargetGeometryType.IPSC_A_ZONE, width, height, aspectAngleDegrees = aspect)

    @Test fun scaledIpscHeadUsesRelativeWidthAndHeight() {
        val target = TargetDimensions(TargetGeometryType.IPSC_FULL_SILHOUETTE, 90f, 150f)
        assertTrue(target.isHit(0f, 60f))
        assertTrue(target.isHit(15f, 60f))
        assertFalse(target.isHit(15.01f, 60f))
    }
    @Test fun scaledIpscBodyHeadJoinAndHeightLimits() {
        val target = TargetDimensions(TargetGeometryType.IPSC_FULL_SILHOUETTE, 90f, 150f)
        assertTrue(target.isHit(45f, 45f))
        assertFalse(target.isHit(45f, 45.01f))
        assertTrue(target.isHit(15f, 75f))
        assertFalse(target.isHit(0f, 75.01f))
        assertTrue(target.isHit(-45f, -75f))
    }
    @Test fun scaledNatoShoulderUsesNormalizedTaper() {
        val target = TargetDimensions(TargetGeometryType.NATO_E_TYPE, 100f, 200f)
        assertTrue(target.isHit(37.5f, 60f))
        assertFalse(target.isHit(37.51f, 60f))
    }
    @Test fun scaledNatoHeadUsesRelativeDimensions() {
        val target = TargetDimensions(TargetGeometryType.NATO_E_TYPE, 100f, 200f)
        assertTrue(target.isHit(25f, 80f))
        assertFalse(target.isHit(25.01f, 80f))
    }
    @Test fun rectangularTypeOverridesLegacyCircularFlag() {
        assertTrue(rectangle().copy(isCircular = true).isHit(49f, 99f))
    }
    @Test fun ellipticalTypesOverrideLegacyNoncircularFlag() {
        for (type in listOf(TargetGeometryType.CIRCULAR_GONG, TargetGeometryType.WHITETAIL_DEER,
                TargetGeometryType.ELK, TargetGeometryType.COYOTE)) {
            val target = TargetDimensions(type, 100f, 200f, isCircular = false)
            assertTrue(target.isHit(50f, 0f))
            assertTrue(target.isHit(0f, 100f))
            assertFalse(target.isHit(49f, 99f))
        }
    }
    @Test fun positiveAndNegative60DegreeAspectHaveHalfWidth() {
        for (aspect in listOf(60f, -60f)) {
            val target = rectangle(aspect = aspect)
            assertTrue(target.isHit(24.99f, 0f))
            assertFalse(target.isHit(25.01f, 0f))
            assertTrue(target.isHit(0f, 100f))
        }
    }
    @Test fun nearEdgeOnAspectHasNoArtificialCosineFloor() {
        assertFalse(rectangle(aspect = 89.9f).isHit(.2f, 0f))
    }
    @Test fun zeroWidthIsUnsupported() { assertFalse(rectangle(width = 0f).isHit(0f, 0f)) }
    @Test fun negativeWidthIsUnsupported() { assertFalse(rectangle(width = -100f).isHit(0f, 0f)) }
    @Test fun nonfiniteWidthIsUnsupported() {
        for (value in listOf(Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NaN))
            assertFalse(rectangle(width = value).isHit(0f, 0f))
    }
    @Test fun zeroHeightIsUnsupported() { assertFalse(rectangle(height = 0f).isHit(0f, 0f)) }
    @Test fun negativeHeightIsUnsupported() { assertFalse(rectangle(height = -200f).isHit(0f, 0f)) }
    @Test fun nonfiniteHeightIsUnsupported() {
        for (value in listOf(Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NaN))
            assertFalse(rectangle(height = value).isHit(0f, 0f))
    }
    @Test fun unsupportedAspectReturnsFalse() {
        for (value in listOf(90f, -90f, 180f, -180f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY))
            assertFalse(rectangle(aspect = value).isHit(0f, 0f))
    }
    @Test fun nonfiniteCoordinatesReturnFalse() {
        for (value in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertFalse(rectangle().isHit(value, 0f))
            assertFalse(rectangle().isHit(0f, value))
        }
    }
    @Test fun finitePositiveSubnormalDimensionsRemainSupportedAtCenter() {
        assertTrue(TargetDimensions(TargetGeometryType.CIRCULAR_GONG, Float.MIN_VALUE, Float.MIN_VALUE).isHit(0f, 0f))
    }
}
