package com.eli.ballisticspec.domain.geometry

import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.ui.target.util.TargetImageDrawBounds
import kotlin.test.Test
import kotlin.test.assertEquals

class TargetImageCoordinateMathTest {
    @Test
    fun roundTripsTopAlignedPhotoPointsAndClampsCanvasInputOnly() {
        val bounds = TargetImageCoordinateMath.calculateImageDrawBounds(40f, 100f, 200f, 100f)
        assertEquals(TargetImageDrawBounds(1f, 40f, 100f, 80f, 0f), bounds)
        assertEquals(PointF(100f, 20f), TargetImageCoordinateMath.normalizedToCanvas(0.5f, 0.2f, bounds, ::PointF))
        assertEquals(PointF(0.5f, 0.2f), TargetImageCoordinateMath.canvasToNormalized(100f, 20f, bounds, ::PointF))
        assertEquals(PointF(0f, 1f), TargetImageCoordinateMath.canvasToNormalized(70f, 110f, bounds, ::PointF))
        assertEquals(PointF(40f, 200f), TargetImageCoordinateMath.normalizedToCanvas(-1f, 2f, bounds, ::PointF))
    }

    @Test
    fun retainsUnitScaleFallbackWhenDimensionsAreNonpositive() {
        val bounds = TargetImageCoordinateMath.calculateImageDrawBounds(0f, 4f, 0f, 40f)
        assertEquals(TargetImageDrawBounds(1f, 1f, 40f, 0f, 0f), bounds)
    }
}
