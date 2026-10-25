package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ReticleTargetSizeBoundaryTest {
    private fun geometry(scale: Float = 1f, moa: Boolean = false) =
        ReticleCanvasGeometry(Offset.Zero, 1f, scale, moa)
    private fun rejects(size: Float = 10f, range: Float = 100f, scale: Float = 1f) {
        assertThrows(IllegalArgumentException::class.java) { geometry(scale).targetSizePx(size, range) }
    }
    @Test fun hugeFiniteSizeRetainsFiniteApparentPixels() {
        assertEquals(3.4028235e36, geometry().targetSizePx(Float.MAX_VALUE, 1000f).toDouble(), 3.4028235e36 * 2e-6)
    }
    @Test fun ordinaryTenCentimetersIsOnePixel() = assertEquals(1f, geometry().targetSizePx(10f, 100f), 0f)
    @Test fun ordinaryFiftyCentimetersIsFivePixels() = assertEquals(5f, geometry().targetSizePx(50f, 100f), 0f)
    @Test fun moaUsesRetainedRoundedFactor() = assertEquals(3.43775f, geometry(moa = true).targetSizePx(10f, 100f), 1e-5f)
    @Test fun maximalSizeAndRangeHaveExactFiniteRatio() = assertEquals(10f, geometry().targetSizePx(Float.MAX_VALUE, Float.MAX_VALUE), 0f)
    @Test fun minimumSizeAtTenMetersRemainsPositiveSubnormal() {
        assertEquals(Float.MIN_VALUE.toBits(), geometry().targetSizePx(Float.MIN_VALUE, 10f).toBits())
    }
    @Test fun maximalScaleRecoversTinyIntermediate() {
        assertEquals(Float.fromBits(10).toBits(), geometry(Float.MAX_VALUE).targetSizePx(Float.MIN_VALUE, Float.MAX_VALUE).toBits())
    }
    @Test fun maximalScaleWithUnitAngularSizeRemainsFinite() {
        assertEquals(Float.MAX_VALUE.toBits(), geometry(Float.MAX_VALUE).targetSizePx(10f, 100f).toBits())
    }
    @Test fun invalidSizeRejects() {
        for (x in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -0f, 0f, -1f)) rejects(size = x)
    }
    @Test fun invalidRangeRejects() {
        for (x in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -0f, 0f, -1f)) rejects(range = x)
    }
    @Test fun invalidPhysicalScaleRejects() {
        for (x in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -0f, 0f, -1f)) rejects(scale = x)
    }
    @Test fun finalOverflowRejects() = rejects(size = Float.MAX_VALUE, range = 1f)
    @Test fun finalUnderflowRejects() = rejects(size = Float.MIN_VALUE, range = Float.MAX_VALUE)
    @Test fun unusedCenterAndMarkDoNotAlterSizeValidity() {
        val g = ReticleCanvasGeometry(Offset(Float.NaN, Float.POSITIVE_INFINITY), Float.NaN, 1f, false)
        assertEquals(1f, g.targetSizePx(10f, 100f), 0f)
    }
}
