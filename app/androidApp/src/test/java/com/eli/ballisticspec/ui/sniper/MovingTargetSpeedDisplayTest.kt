package com.eli.ballisticspec.ui.sniper

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.feature.sniper.ui.SniperHudScreen
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import com.eli.ballisticspec.feature.sniper.ui.components.MovingTargetSpeedDialog
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w720dp-h1200dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MovingTargetSpeedDisplayTest {
    @get:Rule val rule = createComposeRule()
    private fun setContent(content: @Composable () -> Unit) {
        var host: android.view.View? = null
        var density = Float.NaN
        rule.setContent {
            val view = LocalView.current
            val scale = LocalDensity.current.density
            SideEffect { host = view; density = scale }
            content()
        }
        val roots = rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        val dialogs = rule.onAllNodes(isDialog(), useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        rule.runOnIdle {
            val view = requireNotNull(host)
            println("W12_NATIVE_HOST widthPx=${view.width} heightPx=${view.height} density=$density widthDp=${view.width / density} heightDp=${view.height / density}")
            println("W12_NATIVE_ROOTS $roots; DIALOGS $dialogs")
            assertTrue("measured positive Compose root", roots.any { it.width.isFinite() && it.height.isFinite() && it.width > 0f && it.height > 0f })
            assertTrue("measured positive dialog window", dialogs.any { it.width.isFinite() && it.height.isFinite() && it.width > 0f && it.height > 0f })
            assertTrue("measured density", density.isFinite() && density > 0f)
        }
    }
    private fun dialog(speed: Float, running: Boolean = false) {
        setContent { MovingTargetSpeedDialog(500f,running,2f,2f,speed,true,{},{},{},{},{}) }
    }
    @Test fun runningEstimateCannotApply() { dialog(.5f,true); rule.onNodeWithText("Apply to Target Lead").assertIsNotEnabled() }
    @Test fun invalidEstimateIsUnavailableAndCannotApply() { dialog(Float.NaN); rule.onNodeWithText("—").assertExists(); rule.onNodeWithText("Apply to Target Lead").assertIsNotEnabled() }
    @Test fun infiniteEstimateIsUnavailableAndCannotApply() { dialog(Float.POSITIVE_INFINITY); rule.onNodeWithText("—").assertExists(); rule.onNodeWithText("Apply to Target Lead").assertIsNotEnabled() }
    @Test fun ordinaryStoppedEstimateRetainsLocaleUsFormatting() {
        val old = Locale.getDefault()
        try { Locale.setDefault(Locale.GERMAN); dialog(.5f); rule.onNodeWithText("0.5 m/s (1.8 km/h)").assertExists(); rule.onNodeWithText("Apply to Target Lead").assertIsEnabled() }
        finally { Locale.setDefault(old) }
    }
    @Test fun existingSmallSpeedPolicyIsRetained() { dialog(.1f); rule.onNodeWithText("Apply to Target Lead").assertIsNotEnabled() }
    @Test fun invalidSubtensionDoesNotCrashOrEmitAndCanRecover() {
        val angle = mutableStateOf(Float.NaN); val emitted = mutableListOf<Float>()
        setContent { MovingTargetSpeedDialog(500f,false,2f,angle.value,Float.NaN,true,{},{},emitted::add,{},{}) }
        val slider = rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
        slider.assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo,ProgressBarRangeInfo(.5f,.5f..10f,18)))
        rule.runOnIdle { assertTrue(angle.value.isNaN()); assertTrue(emitted.isEmpty()); angle.value=2f }
        rule.onNodeWithText("2.00 MIL").assertExists()
        rule.runOnIdle { assertEquals(2f.toRawBits(),angle.value.toRawBits()); assertTrue(emitted.isEmpty()) }
    }
    @Test fun actualHudMoaReticleUsesMoaCaption() {
        val moa=GetReticleDefinitionsUseCase()().first { it.unit==AngularCorrectionUnit.MOA }
        setContent { SniperHudScreen(SniperUiState(showMovingTargetDialog=true,selectedReticle=moa,stopwatchSubtensionValue=4f),{},{}) }
        rule.onNodeWithText("4.00 MOA").assertExists()
    }
}
