package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.feature.sniper.ui.components.WindRoseDial
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w720dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WindRoseDialTest {
    @get:Rule val rule = createComposeRule()
    private val emitted = mutableListOf<Float>()
    private var density = Float.NaN
    private fun compose(clock: Float = 3f, rtl: Boolean = false): SemanticsNodeInteraction {
        rule.setContent {
            val actualDensity = LocalDensity.current.density
            SideEffect { density = actualDensity }
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                MaterialTheme(colorScheme = lightColorScheme(primary = Color.Blue, tertiary = Color.Magenta, error = Color.Red)) {
                    WindRoseDial(WindBracket(directionClockHour = clock), WindSpeedUnit.METERS_PER_SECOND, emitted::add)
                }
            }
        }
        val dial = rule.onNodeWithTag("wind_rose_dial", useUnmergedTree = true)
        val bounds = dial.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val root = rule.onRoot(useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        println("W13_NATIVE_DIAL bounds=$bounds root=$root density=$density")
        assertTrue(root.width.isFinite() && root.height.isFinite() && root.width > 0f && root.height > 0f)
        assertTrue(density.isFinite() && density > 0f)
        assertEquals("actual dial width dp", 160f, bounds.width / density, .51f / density)
        assertEquals("actual dial height dp", 160f, bounds.height / density, .51f / density)
        return dial
    }
    private fun touch(hour: Float, xUnit: Float, yUnit: Float, drag: Boolean = false, rtl: Boolean = false, tolerance: Float = 0f) {
        val dial = compose(rtl = rtl)
        val bounds = dial.fetchSemanticsNode().boundsInRoot
        val center = Offset(bounds.width / 2f, bounds.height / 2f)
        val radius = bounds.width * .45f
        val target = center + Offset(radius * xUnit, radius * yUnit)
        dial.performTouchInput {
            if (drag) { down(center + Offset(radius, 0f)); moveTo(target) } else down(target)
            up()
        }
        rule.runOnIdle {
            assertTrue("actual down/drag emits", emitted.isNotEmpty())
            assertEquals(hour, emitted.last(), tolerance)
        }
    }
    @Test fun topDownLtr() = touch(12f, 0f, -1f)
    @Test fun rightDownLtr() = touch(3f, 1f, 0f)
    @Test fun bottomDownLtr() = touch(6f, 0f, 1f)
    @Test fun leftDownLtr() = touch(9f, -1f, 0f)
    @Test fun topDragLtr() = touch(12f, 0f, -1f, drag = true)
    @Test fun rightDragLtr() = touch(3f, 1f, 0f, drag = true)
    @Test fun bottomDragLtr() = touch(6f, 0f, 1f, drag = true)
    @Test fun leftDragLtr() = touch(9f, -1f, 0f, drag = true)
    @Test fun topDownRtl() = touch(12f, 0f, -1f, rtl = true)
    @Test fun rightDownRtl() = touch(3f, 1f, 0f, rtl = true)
    @Test fun bottomDownRtl() = touch(6f, 0f, 1f, rtl = true)
    @Test fun leftDownRtl() = touch(9f, -1f, 0f, rtl = true)
    @Test fun topDragRtl() = touch(12f, 0f, -1f, drag = true, rtl = true)
    @Test fun rightDragRtl() = touch(3f, 1f, 0f, drag = true, rtl = true)
    @Test fun bottomDragRtl() = touch(6f, 0f, 1f, drag = true, rtl = true)
    @Test fun leftDragRtl() = touch(9f, -1f, 0f, drag = true, rtl = true)
    @Test fun oneDegreeDownLtr() = touch(1f / 30f, .01745240643728351f, -.9998476951563913f, tolerance = 1e-6f)
    @Test fun oneDegreeDragLtr() = touch(1f / 30f, .01745240643728351f, -.9998476951563913f, drag = true, tolerance = 1e-6f)
    @Test fun oneDegreeDownRtl() = touch(1f / 30f, .01745240643728351f, -.9998476951563913f, rtl = true, tolerance = 1e-6f)
    @Test fun oneDegreeDragRtl() = touch(1f / 30f, .01745240643728351f, -.9998476951563913f, drag = true, rtl = true, tolerance = 1e-6f)
    private fun centerIgnored(drag: Boolean, rtl: Boolean) {
        val dial = compose(rtl = rtl)
        val bounds = dial.fetchSemanticsNode().boundsInRoot
        val center = Offset(bounds.width / 2f, bounds.height / 2f)
        dial.performTouchInput {
            if (drag) { down(center + Offset(bounds.width * .45f, 0f)); moveTo(center) } else down(center)
            up()
        }
        rule.runOnIdle {
            if (drag) { assertEquals(listOf(3f), emitted) } else assertTrue(emitted.isEmpty())
        }
    }
    @Test fun centerDownLtrIsIgnored() = centerIgnored(false, false)
    @Test fun centerDragLtrIsIgnored() = centerIgnored(true, false)
    @Test fun centerDownRtlIsIgnored() = centerIgnored(false, true)
    @Test fun centerDragRtlIsIgnored() = centerIgnored(true, true)
    private fun assertVectorPresent(dial: SemanticsNodeInteraction, present: Boolean) {
        val pixels = dial.captureToImage().toPixelMap()
        var magenta = 0
        var red = 0
        for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
            val c = pixels[x, y]
            if (c.red > .8f && c.blue > .8f && c.green < .2f) magenta++
            if (c.red > .8f && c.green < .2f && c.blue < .2f) red++
        }
        println("W13_NATIVE_VECTOR magenta=$magenta red=$red")
        if (present) { assertTrue(magenta > 0); assertTrue(red > 0) }
        else { assertEquals(0, magenta); assertEquals(0, red) }
    }
    private fun assertPhysicalVector(dial: SemanticsNodeInteraction, xUnit: Double, yUnit: Double) {
        val pixels = dial.captureToImage().toPixelMap()
        val radius = pixels.width / 2.0 - 8.0 * density
        fun magentaNear(sign: Double): Boolean {
            val cx = (pixels.width / 2.0 + sign * .65 * radius * xUnit).toInt()
            val cy = (pixels.height / 2.0 + sign * .65 * radius * yUnit).toInt()
            for (dy in -2..2) for (dx in -2..2) {
                val c = pixels[cx + dx, cy + dy]
                if (c.red > .8f && c.blue > .8f && c.green < .2f) return true
            }
            return false
        }
        assertTrue("physical wind origin line body", magentaNear(1.0))
        assertFalse("opposite clock has no wind line", magentaNear(-1.0))
    }
    @Test fun ordinaryRightVectorLtr() { val dial = compose(3f); assertPhysicalVector(dial, 1.0, 0.0) }
    @Test fun ordinaryRightVectorRtl() { val dial = compose(3f, rtl = true); assertPhysicalVector(dial, 1.0, 0.0) }
    @Test fun wrappedPropKeepsPhysicalRightLabelAndVector() {
        val dial = compose(15f)
        rule.onNodeWithText("3:00 Full Crosswind (R to L)").assertExists()
        assertVectorPresent(dial, true)
        assertPhysicalVector(dial, 1.0, 0.0)
    }
    @Test fun hugeFinitePropKeepsEightHourLabelAndVector() {
        val dial = compose(Math.nextDown(Float.MAX_VALUE))
        rule.onNodeWithText("8:00 Left Oblique").assertExists()
        assertVectorPresent(dial, true)
        assertPhysicalVector(dial, -.86602540378443864676, .5)
    }
    private fun unavailable(clock: Float) {
        val dial = compose(clock)
        rule.onNodeWithText("\u2014").assertExists()
        assertVectorPresent(dial, false)
        rule.runOnIdle { assertTrue(emitted.isEmpty()) }
    }
    @Test fun nanPropHasUnavailableDirection() = unavailable(Float.NaN)
    @Test fun positiveInfinityPropHasUnavailableDirection() = unavailable(Float.POSITIVE_INFINITY)
    @Test fun negativeInfinityPropHasUnavailableDirection() = unavailable(Float.NEGATIVE_INFINITY)
}
