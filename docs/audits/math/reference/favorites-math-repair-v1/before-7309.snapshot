package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

/** First analytical coverage of the production-active shared bounds helper. */
class TargetCanvasPanClampTest {
    @Test fun halfStepZoomUsesReducedCenteredBounds() = check(Offset(100f, -75f), Offset(180f, -140f), Size(400f, 300f), 1.5f)
    @Test fun identityZoomClearsPan() = check(Offset.Zero, Offset(180f, -140f), Size(400f, 300f), 1f)
    @Test fun smallerViewportUsesItsOwnDimensions() = check(Offset(100f, -50f), Offset(180f, -140f), Size(200f, 100f), 2f)
    @Test fun existingGestureBoundsRemainUnchanged() = check(Offset(200f, -150f), Offset(240f, -160f), Size(400f, 300f), 2f)
    @Test fun alreadyValidPanIsRetained() = check(Offset(180f, -140f), Offset(180f, -140f), Size(400f, 300f), 2f)
    @Test fun unmeasuredZeroViewportHasZeroBounds() = check(Offset.Zero, Offset(180f, -140f), Size.Zero, 2f)
    private fun check(expected: Offset, pan: Offset, size: Size, zoom: Float) {
        val actual = clampTargetCanvasPan(pan, size, zoom)
        assertEquals(expected.x, actual.x, .001f)
        assertEquals(expected.y, actual.y, .001f)
    }
}
