package com.eli.ballisticspec.ui.sniper

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.feature.sniper.ui.components.MovingTargetSpeedDialog
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Independent finite-display invariant, declared before repair: Float.MAX_VALUE
 * is finite; multiplying it by either represented positive unit factor in Double
 * remains finite. A unit conversion must not print Infinity for this supplied value.
 * This is a direct dialog display boundary, not physical target-speed plausibility.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w720dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MovingTargetSpeedLargeDisplayTest {
    @get:Rule val rule=createComposeRule()
    @Test fun finiteLargeSpeedKeepsAuxiliaryUnitsFinite() {
        rule.setContent { MovingTargetSpeedDialog(500f,false,2f,2f,Float.MAX_VALUE,true,{},{},{},{},{}) }
        val dialogs=rule.onAllNodes(isDialog(),useUnmergedTree=true).fetchSemanticsNodes().map { it.boundsInRoot }
        println("W12_NATIVE_LARGE_DIALOGS $dialogs")
        assertTrue(dialogs.any { it.width.isFinite() && it.height.isFinite() && it.width>0f && it.height>0f })
        val speed=rule.onNode(hasText("km/h",substring=true)).assertIsDisplayed().fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString { it.text }
        assertFalse("finite represented speed must not render Infinity",speed.contains("Infinity"))
        assertFalse("finite represented speed must not render NaN",speed.contains("NaN"))
    }
}
