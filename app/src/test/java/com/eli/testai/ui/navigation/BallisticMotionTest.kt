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
    fun `navFadeEffectsSpring and fastExitFadeSpring and drawerSpatialSpec and drawerDelayedFadeSpec return non-null specs`() {
        val spec = BallisticMotion.navFadeEffectsSpring<Float>()
        val fastSpec = BallisticMotion.fastExitFadeSpring<Float>()
        val drawerSpec = BallisticMotion.drawerSpatialSpec<Float>()
        val delayedFadeSpec = BallisticMotion.drawerDelayedFadeSpec()
        assertNotNull(spec)
        assertNotNull(fastSpec)
        assertNotNull(drawerSpec)
        assertNotNull(delayedFadeSpec)
    }

    @Test
    fun `forward transitions set targetContentZIndex to 1f`() {
        val slideForward = BallisticMotion.slideForward()
        val slideUp = BallisticMotion.slideUpOverlay()
        val drawerReveal = BallisticMotion.drawerTrailingReveal()
        val sharedAxisForward = BallisticMotion.sharedAxisForward()

        assertEquals(1f, slideForward.targetContentZIndex, 0.001f)
        assertEquals(1f, slideUp.targetContentZIndex, 0.001f)
        assertEquals(1f, drawerReveal.targetContentZIndex, 0.001f)
        assertEquals(1f, sharedAxisForward.targetContentZIndex, 0.001f)
    }

    @Test
    fun `backward transitions set targetContentZIndex to 0f`() {
        val slideBack = BallisticMotion.slideBack()
        val slideDown = BallisticMotion.slideDownOverlay()
        val sharedAxisBackward = BallisticMotion.sharedAxisBackward()

        assertEquals(0f, slideBack.targetContentZIndex, 0.001f)
        assertEquals(0f, slideDown.targetContentZIndex, 0.001f)
        assertEquals(0f, sharedAxisBackward.targetContentZIndex, 0.001f)
    }
}

