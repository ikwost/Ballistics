package com.eli.ballisticspec.ui.target.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetZoomMetricsTest {

    @Test
    fun unscaled_whenZoomIsOneOrLess_returnsDefaultMetrics() {
        val metrics1 = TargetZoomMetrics.of(1.0f)
        val metrics05 = TargetZoomMetrics.of(0.5f)

        assertEquals(1.0f, metrics1.dotScale, 0.001f)
        assertEquals(1.0f, metrics1.strokeScale, 0.001f)
        assertEquals(72f, metrics1.handleHitRadius, 0.001f)

        assertEquals(1.0f, metrics05.dotScale, 0.001f)
        assertEquals(1.0f, metrics05.strokeScale, 0.001f)
        assertEquals(72f, metrics05.handleHitRadius, 0.001f)
    }

    @Test
    fun dotScale_monotonicallyDecreasesAsZoomIncreases() {
        val m1 = TargetZoomMetrics.of(1.0f)
        val m2 = TargetZoomMetrics.of(2.0f)
        val m3 = TargetZoomMetrics.of(3.0f)
        val m4 = TargetZoomMetrics.of(4.0f)
        val m5 = TargetZoomMetrics.of(5.0f)

        assertTrue(m1.dotScale > m2.dotScale)
        assertTrue(m2.dotScale > m3.dotScale)
        assertTrue(m3.dotScale > m4.dotScale)
        assertTrue(m4.dotScale > m5.dotScale)
    }

    @Test
    fun dotScale_atMaxZoom_growsNaturallyOnScreen() {
        val m5 = TargetZoomMetrics.of(5.0f)
        // At 5x zoom, screen size = dotScale * 5x = (1 / sqrt(5)) * 5 = sqrt(5) ≈ 2.236x
        val effectiveScreenScale = m5.dotScale * 5.0f
        assertTrue(effectiveScreenScale in 2.0f..2.5f)
        // In canvas coordinates, dotScale is properly reduced
        assertTrue(m5.dotScale in 0.4f..0.5f)
    }

    @Test
    fun strokeWidth_enforcesMinimumVisibleThickness() {
        val m5 = TargetZoomMetrics.of(5.0f)
        val tinyStroke = m5.strokeWidth(0.5f, minWidth = 0.8f)
        assertEquals(0.8f, tinyStroke, 0.001f)

        val largeStroke = m5.strokeWidth(20.0f, minWidth = 0.8f)
        assertTrue(largeStroke > 0.8f)
    }

    @Test
    fun handleHitRadius_scalesInverselyAndClamps() {
        val m1 = TargetZoomMetrics.of(1.0f)
        val m2 = TargetZoomMetrics.of(2.0f)
        val m5 = TargetZoomMetrics.of(5.0f)

        assertEquals(72f, m1.handleHitRadius, 0.001f)
        assertEquals(36f, m2.handleHitRadius, 0.001f)
        // At 5x, 72/5 = 14.4, clamped to 32f minimum
        assertEquals(32f, m5.handleHitRadius, 0.001f)
    }

    @Test
    fun badgeFontSize_maintainsConstantScreenSp() {
        val m1 = TargetZoomMetrics.of(1.0f)
        val m2 = TargetZoomMetrics.of(2.0f)
        val m5 = TargetZoomMetrics.of(5.0f)

        assertEquals(11f, m1.badgeFontSize(11f).value, 0.001f)
        assertEquals(5.5f, m2.badgeFontSize(11f).value, 0.001f)
        assertEquals(2.2f, m5.badgeFontSize(11f).value, 0.001f)
    }

    @Test
    fun screenPxToCanvas_scalesInverselyWithZoom() {
        val m1 = TargetZoomMetrics.of(1.0f)
        val m2 = TargetZoomMetrics.of(2.0f)
        val m5 = TargetZoomMetrics.of(5.0f)

        assertEquals(20f, m1.screenPxToCanvas(20f), 0.001f)
        assertEquals(10f, m2.screenPxToCanvas(20f), 0.001f)
        assertEquals(4f, m5.screenPxToCanvas(20f), 0.001f)
    }

    @Test
    fun badgeFontSize_defaultMatchesMaterial3LabelSmallToken() {
        val m1 = TargetZoomMetrics.of(1.0f)
        val m3 = TargetZoomMetrics.of(3.0f)

        // Default should be 11sp (Material 3 Label Small)
        assertEquals(11f, m1.badgeFontSize().value, 0.001f)
        assertEquals(11f / 3f, m3.badgeFontSize().value, 0.001f)
    }
}
