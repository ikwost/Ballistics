package com.eli.testai.ui.target.util

import androidx.compose.ui.geometry.Offset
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
        assertEquals(Offset(100f, 100f), quad.topLeft)
        assertEquals(Offset(900f, 100f), quad.topRight)
        assertEquals(Offset(900f, 900f), quad.bottomRight)
        assertEquals(Offset(100f, 900f), quad.bottomLeft)
    }

    @Test
    fun `isConvexQuad correctly identifies convex vs concave-crossed quadrilaterals`() {
        val convexQuad = UiPerspectiveQuad(
            topLeft = Offset(0f, 0f),
            topRight = Offset(100f, 0f),
            bottomRight = Offset(100f, 100f),
            bottomLeft = Offset(0f, 100f)
        )
        assertTrue("Standard square should be convex", TargetScannerQuadUtil.isConvexQuad(convexQuad))

        val crossedQuad = UiPerspectiveQuad(
            topLeft = Offset(0f, 0f),
            topRight = Offset(100f, 100f),
            bottomRight = Offset(100f, 0f), // Self-intersecting bow-tie shape
            bottomLeft = Offset(0f, 100f)
        )
        assertFalse("Crossed quad should not be convex", TargetScannerQuadUtil.isConvexQuad(crossedQuad))
    }
}
