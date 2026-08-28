package com.eli.testai.ui.navigation

import com.eli.testai.core.designsystem.ui.theme.BallisticMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BallisticMotionTest {

    @Test
    fun `slideForward returns non-null ContentTransform`() {
        val transform = BallisticMotion.slideForward()
        assertNotNull(transform)
    }

    @Test
    fun `slideBack returns non-null ContentTransform`() {
        val transform = BallisticMotion.slideBack()
        assertNotNull(transform)
    }

    @Test
    fun `slideForwardTelegram returns non-null ContentTransform with depth scaling`() {
        val transform = BallisticMotion.slideForwardTelegram()
        assertNotNull(transform)
    }

    @Test
    fun `slideBackTelegram returns non-null ContentTransform with depth scaling`() {
        val transform = BallisticMotion.slideBackTelegram()
        assertNotNull(transform)
    }

    @Test
    fun `scalePopIn and slideDirectional return non-null ContentTransforms`() {
        assertNotNull(BallisticMotion.scalePopIn())
        assertNotNull(BallisticMotion.slideDirectional(isForward = true))
        assertNotNull(BallisticMotion.slideDirectional(isForward = false))
    }

    @Test
    fun `slideUpOverlay returns non-null ContentTransform`() {
        val transform = BallisticMotion.slideUpOverlay()
        assertNotNull(transform)
    }

    @Test
    fun `slideDownOverlay returns non-null ContentTransform`() {
        val transform = BallisticMotion.slideDownOverlay()
        assertNotNull(transform)
    }

    @Test
    fun `fadeThrough and sharedAxis return non-null ContentTransforms`() {
        assertNotNull(BallisticMotion.fadeThrough())
        assertNotNull(BallisticMotion.sharedAxisForward())
        assertNotNull(BallisticMotion.sharedAxisBackward())
    }

    @Test
    fun `drawerTrailingReveal returns non-null ContentTransform`() {
        val transform = BallisticMotion.drawerTrailingReveal()
        assertNotNull(transform)
    }

    @Test
    fun `parallax divisor is 3 for standard 33 percent outgoing parallax and depth scale is 0_95`() {
        assertEquals(3, BallisticMotion.ParallaxDivisor)
        assertEquals(0.95f, BallisticMotion.DepthScale, 0.001f)
    }

    @Test
    fun `spring tuning constants match Telegram and expressive physics profile`() {
        assertEquals(380f, BallisticMotion.DefaultSpatialStiffness, 0.001f)
        assertEquals(1.0f, BallisticMotion.DefaultSpatialDampingRatio, 0.001f)
        assertEquals(950f, BallisticMotion.FastSpatialStiffness, 0.001f)
        assertEquals(1.0f, BallisticMotion.FastSpatialDampingRatio, 0.001f)
        assertEquals(500f, BallisticMotion.EffectsStiffness, 0.001f)

        assertEquals(380f, BallisticMotion.TelegramSpatialStiffness, 0.001f)
        assertEquals(1.0f, BallisticMotion.TelegramSpatialDampingRatio, 0.001f)
        assertEquals(500f, BallisticMotion.TelegramBouncyStiffness, 0.001f)
        assertEquals(0.65f, BallisticMotion.TelegramBouncyDampingRatio, 0.001f)
    }
}
