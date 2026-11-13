package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.feature.sniper.ui.*
import com.eli.ballisticspec.feature.sniper.ui.components.WindRoseDial
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w400dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WindStoredGustPresentationTest {
    @get:Rule val rule=createComposeRule()
    private var priorLocale:Locale?=null
    @Before fun germanDefault() { priorLocale=Locale.getDefault(); Locale.setDefault(Locale.GERMANY) }
    @After fun restoreLocale() { Locale.setDefault(priorLocale!!) }
    private fun footer(avg:Float,gust:Float,expected:String,metric:Boolean=true) {
        rule.setContent { MaterialTheme { WindRoseDial(WindBracket(speedAverageMps=avg,speedGustMps=gust),if(metric) WindSpeedUnit.METERS_PER_SECOND else WindSpeedUnit.MILES_PER_HOUR,{},onWindSpeedChanged={_,_->}) } }
        rule.onNodeWithText(expected).assertExists()
    }
    @Test fun metricFooterUsesStoredMirageGust()=footer(4.5f,6.3f,"4.5 m/s (Gust: 6.3)")
    @Test fun imperialFooterUsesStoredMirageGust()=footer(4.5f,6.3f,"10.1 mph (Gust: 14.1)",false)
    @Test fun lowerStoredGustIsNotRewritten()=footer(7f,.7f,"7.0 m/s (Gust: 0.7)")
    @Test fun zeroStoredGustIsNotRewritten()=footer(7f,0f,"7.0 m/s (Gust: 0.0)")
    @Test fun zeroAverageWithPositiveStoredGustIsNotRewritten()=footer(0f,2f,"0.0 m/s (Gust: 2.0)")
    @Test fun calmRetainsZeros()=footer(0f,0f,"0.0 m/s (Gust: 0.0)")
    @Test fun nullCallbackHidesSpeedFooter() {
        rule.setContent { WindRoseDial(WindBracket(speedAverageMps=4.5f,speedGustMps=6.3f),WindSpeedUnit.METERS_PER_SECOND,{}) }
        rule.onNodeWithText("Speed (Avg / Gust)").assertDoesNotExist()
        rule.onNodeWithText("4.5 m/s (Gust: 6.3)").assertDoesNotExist()
    }
    private fun slider(value:Float,expectedGust:Float) {
        val emitted=mutableListOf<Pair<Float,Float>>()
        rule.setContent { WindRoseDial(WindBracket(speedAverageMps=1f,speedGustMps=1.4f),WindSpeedUnit.METERS_PER_SECOND,{},onWindSpeedChanged={a,g->emitted.add(a to g)}) }
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).performSemanticsAction(SemanticsActions.SetProgress){it(value)}
        rule.runOnIdle { assertEquals(listOf(value to expectedGust),emitted) }
    }
    @Test fun sliderZeroKeepsExistingPair()=slider(0f,0f)
    @Test fun sliderFourKeepsExistingPair()=slider(4f,5.6f)
    @Test fun sliderTwentyKeepsExistingPair()=slider(20f,28f)
    private fun mirage(title:String,avg:Float,gust:Float) {
        val emitted=mutableListOf<SniperUiAction>()
        rule.setContent { MaterialTheme { SniperHudScreen(SniperUiState(showMirageDialog=true),emitted::add,{}) } }
        rule.onNodeWithText(title).performScrollTo().performClick()
        rule.runOnIdle {
            val wind=emitted.filterIsInstance<SniperUiAction.UpdateWindSpeed>().single()
            assertEquals(avg,wind.averageMps,Math.ulp(avg)); assertEquals(gust,wind.gustMps,Math.ulp(gust))
            assertEquals(SniperUiAction.SetMirageDialogVisible(false),emitted.last())
        }
    }
    @Test fun boilingMirageActualHudCallback()=mirage("Boiling Mirage (No Value)",.5f,.7f)
    @Test fun lightMirageActualHudCallback()=mirage("Light Lean (~60\u00b0 Wave Angle)",1.8f,2.52f)
    @Test fun diagonalMirageActualHudCallback()=mirage("Fast Diagonal (~45\u00b0 Wave Angle)",2.9f,4.06f)
    @Test fun flatMirageActualHudCallback()=mirage("Flattened Stream (Horizontal)",4.5f,6.3f)
    @Test fun washoutMirageActualHudCallback()=mirage("Turbulent Washout (Mirage Disappears)",6.7f,9.38f)
    private fun integratedFooter(metric:Boolean,expected:String,portrait:Boolean=true) {
        val state=SniperUiState(isMetric=metric,windSpeedUnit=if(metric) WindSpeedUnit.METERS_PER_SECOND else WindSpeedUnit.MILES_PER_HOUR,windBracket=WindBracket(speedAverageMps=4.5f,speedGustMps=6.3f))
        var actualDensity=Float.NaN
        rule.setContent { val density=LocalDensity.current.density; SideEffect { actualDensity=density }; MaterialTheme { SniperHudScreen(state,{},{}) } }
        val root=rule.onRoot().fetchSemanticsNode().boundsInRoot
        println("WIND_NATIVE_LAYOUT root=$root density=$actualDensity intendedPortrait=$portrait")
        assertTrue(actualDensity.isFinite() && actualDensity>0 && root.width.isFinite() && root.width>0)
        assertEquals("actual HUD maxWidth branch",portrait,root.width/actualDensity<=600f)
        // Portrait wind footer is in its actual WIND input tab; landscape has it directly.
        val windTabs=rule.onAllNodesWithText("WIND ENV")
        if(windTabs.fetchSemanticsNodes().isNotEmpty()) windTabs[0].performClick()
        rule.onNodeWithText(expected).assertExists()
    }
    @Test fun portraitIntegratedMetricFooter()=integratedFooter(true,"4.5 m/s (Gust: 6.3)")
    @Test @Config(sdk=[34],qualifiers="w1400dp-h900dp") fun landscapeIntegratedMetricFooter()=integratedFooter(true,"4.5 m/s (Gust: 6.3)",false)
    @Test fun portraitIntegratedImperialFooter()=integratedFooter(false,"10.1 mph (Gust: 14.1)")
    @Test @Config(sdk=[34],qualifiers="w1400dp-h900dp") fun landscapeIntegratedImperialFooter()=integratedFooter(false,"10.1 mph (Gust: 14.1)",false)
}
