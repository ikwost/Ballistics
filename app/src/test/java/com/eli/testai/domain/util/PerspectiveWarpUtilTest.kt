package com.eli.testai.ui.target.util

import com.eli.testai.core.model.PointF
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerspectiveWarpUtilTest {

    @Test
    fun `createDefaultQuad generates valid centered quadrilateral with margin insets`() {
        val quad = TargetScannerQuadUtil.createDefaultQuad(
            canvasWidth = 1000f,
            canvasHeight = 1000f,
            bitmapWidth = 1000,
            bitmapHeight = 1000
        )

        assertNotNull(quad)
        assertEquals(PointF(100f, 100f), quad.topLeft)
        assertEquals(PointF(900f, 100f), quad.topRight)
        assertEquals(PointF(900f, 900f), quad.bottomRight)
        assertEquals(PointF(100f, 900f), quad.bottomLeft)
    }

    @Test
    fun `isConvexQuad correctly identifies convex vs concave-crossed quadrilaterals`() {
        val convexQuad = UiPerspectiveQuad(
            topLeft = PointF(0f, 0f),
            topRight = PointF(100f, 0f),
            bottomRight = PointF(100f, 100f),
            bottomLeft = PointF(0f, 100f)
        )
        assertTrue("Standard square should be convex", TargetScannerQuadUtil.isConvexQuad(convexQuad))

        val crossedQuad = UiPerspectiveQuad(
            topLeft = PointF(0f, 0f),
            topRight = PointF(100f, 100f),
            bottomRight = PointF(100f, 0f), // Self-intersecting bow-tie shape
            bottomLeft = PointF(0f, 100f)
        )
        assertFalse("Crossed quad should not be convex", TargetScannerQuadUtil.isConvexQuad(crossedQuad))
    }
}
