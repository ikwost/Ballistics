package com.eli.ballisticspec.ui.sniper

import android.view.View
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.*
import com.eli.ballisticspec.feature.sniper.ui.*
import com.eli.ballisticspec.feature.sniper.ui.components.MultiTargetRangeCardView
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34], qualifiers="w400dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperRangeCardPresentationTest {
    @get:Rule val rule=createComposeRule()
    private val added=mutableListOf<Triple<String,Float,Float>>()
    private var hostView: View? = null
    private fun matrix(metric:Boolean=true, targets:List<RangeCardTarget> = emptyList()) {
        rule.setContent {
            val view = LocalView.current
            SideEffect { hostView = view }
            MaterialTheme { MultiTargetRangeCardView(targets,null,metric,{},{},{n,d,a->added.add(Triple(n,d,a))}) }
        }
    }
    private fun edit(label:String,value:String) = rule.onNode(hasSetTextAction() and hasText(label)).setDialogText(rule, value, hostView)
    private fun open() {
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Add Target").performClick()
        rule.pumpDialogFrames(hostView)
    }
    private fun reject(distance:String="400",angle:String="0") {
        matrix(); open(); edit("Distance (meters)",distance); edit("Look Angle / Incline (degrees)",angle)
        rule.onNodeWithText("Add",useUnmergedTree=true).performClick()
        rule.pumpDialogFrames(hostView)
        rule.onNodeWithText("Add Target Stage").assertExists()
        rule.runOnIdle { assertTrue("invalid parsed value emits no callback",added.isEmpty()) }
        edit("Distance (meters)","400"); edit("Look Angle / Incline (degrees)","0")
        rule.onNodeWithText("Add",useUnmergedTree=true).performClick()
        rule.pumpDialogFrames(hostView)
        rule.onNodeWithText("Add Target Stage").assertDoesNotExist()
        rule.runOnIdle { assertEquals(1,added.size); assertEquals(400f,added.single().second,0f) }
    }
    @Test fun parsedNanRangeRetainsDialogAndRecovers()=reject("NaN")
    @Test fun parsedPositiveInfinityRangeRetainsDialogAndRecovers()=reject("Infinity")
    @Test fun parsedNegativeInfinityRangeRetainsDialogAndRecovers()=reject("-Infinity")
    @Test fun parsedPositiveZeroRangeRetainsDialogAndRecovers()=reject("0")
    @Test fun parsedNegativeZeroRangeRetainsDialogAndRecovers()=reject("-0")
    @Test fun parsedNegativeRangeRetainsDialogAndRecovers()=reject("-1")
    @Test fun parsedNanInclineRetainsDialogAndRecovers()=reject(angle="NaN")
    @Test fun parsedPositiveInfinityInclineRetainsDialogAndRecovers()=reject(angle="Infinity")
    @Test fun parsedNegativeInfinityInclineRetainsDialogAndRecovers()=reject(angle="-Infinity")
    @Test fun malformedFallbackAndRawNameStayCompatible() {
        matrix(); open(); edit("Target Name (e.g. T1, Alpha)","  raw name  ")
        edit("Distance (meters)","bad"); edit("Look Angle / Incline (degrees)","bad")
        rule.onNodeWithText("Add",useUnmergedTree=true).performClick()
        rule.pumpDialogFrames(hostView)
        rule.onNodeWithText("Add Target Stage").assertDoesNotExist()
        rule.runOnIdle { assertEquals(Triple("  raw name  ",500f,0f),added.single()) }
    }
    @Test fun yardsEmitCanonicalMetres() {
        matrix(false); open(); edit("Distance (yards)","500")
        rule.onNodeWithText("Add",useUnmergedTree=true).performClick()
        rule.pumpDialogFrames(hostView)
        rule.runOnIdle { assertEquals(457.2f,added.single().second,5e-5f) }
    }
    @Test fun cancelDismissesWithoutCallback() {
        matrix(); open(); rule.onNodeWithText("Cancel").performClick()
        rule.pumpDialogFrames(hostView)
        rule.onNodeWithText("Add Target Stage").assertDoesNotExist(); rule.runOnIdle { assertTrue(added.isEmpty()) }
    }
    @Test fun tenCardUiCapRemains() {
        matrix(targets=(1..10).map{RangeCardTarget("$it","Target $it",400f)})
        rule.onNodeWithText("Add Target").assertIsNotEnabled()
    }
    private fun prop(distance:Float,expected:String,metric:Boolean=true,angle:Float=0f) {
        val previous=Locale.getDefault(); Locale.setDefault(Locale.GERMANY)
        try { matrix(metric,listOf(RangeCardTarget("prop","Prop",distance,lookAngleDegrees=angle))); rule.onNodeWithText(expected).assertExists() }
        finally { Locale.setDefault(previous) }
    }
    @Test fun nanDirectPropIsUnavailableAndDoesNotThrow()=prop(Float.NaN,"\u2014m")
    @Test fun positiveInfinityDirectPropIsUnavailable()=prop(Float.POSITIVE_INFINITY,"\u2014m")
    @Test fun negativeInfinityDirectPropIsUnavailable()=prop(Float.NEGATIVE_INFINITY,"\u2014m")
    @Test fun zeroDirectPropIsUnavailable()=prop(0f,"\u2014m")
    @Test fun negativeDirectPropIsUnavailable()=prop(-1f,"\u2014m")
    @Test fun hugeFiniteMetricIsScientificUnderGermanLocale()=prop(3e9f,"3.000e+09m")
    @Test fun hugeFiniteImperialIsScientificUnderGermanLocale()=prop(3e9f,"3.281e+09yd",false)
    @Test fun floatOverflowYardsStillShowFiniteScientific()=prop(3.2e38f,"3.500e+38yd",false)
    @Test fun ordinaryMetricKeepsNearestRounding()=prop(400.6f,"401m")
    @Test fun ordinaryYardsKeepsNearestRounding()=prop(457.2f,"500yd",false)
    private fun integrated(loaded:Boolean, operation:String, portrait:Boolean=true) {
        val dispatcher=UnconfinedTestDispatcher(); Dispatchers.setMain(dispatcher)
        try {
            val observe:ObserveActiveProfileUseCase=mockk(); every{observe()} returns flowOf(null)
            val sensor:DeviceSensorRepository=mockk(); every{sensor.observeSensors()} returns emptyFlow()
            val calculate:CalculateSniperSolutionUseCase=mockk()
            coEvery{calculate.invoke(profile=any(),zeroConditions=any(),currentAtmosphere=any(),targetInput=any(),windBracket=any())} throws IllegalStateException("No physical solver in paint fixture")
            val vm=SniperViewModel(observe,calculate,GetReticleDefinitionsUseCase(),sensor,mockk(relaxed=true),dispatcher)
            dispatcher.scheduler.advanceUntilIdle()
            vm.onAction(SniperUiAction.SetDisplayMode(ReticleDisplayMode.RANGE_CARD_VIEW))
            if(loaded) vm.onAction(SniperUiAction.LoadMatchStageTargets(listOf(TargetEntry("range-a","card","Range Alpha",400f),TargetEntry("range-b","card","Range Bravo",600f))))
            else { vm.onAction(SniperUiAction.AddRangeCardTarget("Range Alpha",400f)); vm.onAction(SniperUiAction.AddRangeCardTarget("Range Bravo",600f)) }
            dispatcher.scheduler.advanceUntilIdle()
            val first=vm.uiState.value.rangeCardTargets.first().id
            val stage=vm.uiState.value.activeStageTargetId
            var actualDensity=Float.NaN
            var activeColor=Color.Unspecified
            var inactiveColor=Color.Unspecified
            rule.setContent {
                val state by vm.uiState.collectAsState()
                val density=LocalDensity.current.density
                SideEffect { actualDensity=density }
                MaterialTheme {
                    activeColor=MaterialTheme.colorScheme.primaryContainer
                    inactiveColor=MaterialTheme.colorScheme.surfaceContainer
                    SniperHudScreen(state,vm::onAction,{})
                }
            }
            assertTrue(activeColor!=Color.Unspecified && activeColor!=inactiveColor)
            val root=rule.onRoot().fetchSemanticsNode().boundsInRoot
            println("RANGE_NATIVE_LAYOUT root=$root density=$actualDensity intendedPortrait=$portrait")
            assertTrue(actualDensity.isFinite() && actualDensity>0f && root.width.isFinite() && root.width>0)
            assertEquals("actual HUD maxWidth branch",portrait,root.width/actualDensity<=600f)
            val card=rule.onNode(hasText("Range Alpha") and hasClickAction())
            card.assertExists()
            if(!loaded) card.performClick()
            rule.runOnIdle { assertEquals(first,vm.uiState.value.activeTargetId); assertEquals(stage,vm.uiState.value.activeStageTargetId) }
            if(operation=="reclick") card.performClick()
            if(operation=="delete") rule.onAllNodesWithContentDescription("Delete target")[0].performClick()
            rule.waitForIdle()
            if(operation=="delete") {
                rule.onNodeWithText("Range Alpha").assertDoesNotExist()
                rule.runOnIdle { assertNull(vm.uiState.value.activeTargetId); assertEquals(stage,vm.uiState.value.activeStageTargetId) }
                assertActiveHighlight(rule.onNode(hasText("Range Bravo") and hasClickAction()),false,activeColor)
            } else {
                rule.runOnIdle { if(operation=="reclick") assertNull(vm.uiState.value.activeTargetId) }
                assertActiveHighlight(card,operation!="reclick",activeColor)
            }
        } finally { Dispatchers.resetMain() }
    }
    private fun assertActiveHighlight(card:SemanticsNodeInteraction,active:Boolean,activeColor:Color) {
        val bounds=card.fetchSemanticsNode().boundsInRoot
        println("RANGE_NATIVE_CARD actualBounds=$bounds active=$active")
        assertTrue(bounds.width.isFinite() && bounds.height.isFinite() && bounds.width>8 && bounds.height>8)
        val pixels=card.captureToImage().toPixelMap(); var matched=0
        for(y in 4 until pixels.height-4) for(x in 4 until pixels.width-4) {
            val c=pixels[x,y]
            if(kotlin.math.abs(c.red-activeColor.red)<=2f/255f &&
                kotlin.math.abs(c.green-activeColor.green)<=2f/255f &&
                kotlin.math.abs(c.blue-activeColor.blue)<=2f/255f) matched++
        }
        println("RANGE_NATIVE_MASK width=${pixels.width} height=${pixels.height} matched=$matched")
        if(active) assertTrue("actual active card primaryContainer interior",matched>=20) else assertEquals("inactive has no active primaryContainer interior",0,matched)
    }
    @Test fun portraitClickPaintUsesRangeId()=integrated(false,"click")
    @Test fun portraitReclickClearsPaint()=integrated(false,"reclick")
    @Test fun portraitDeleteClearsSelectionAndPaint()=integrated(false,"delete")
    @Test fun portraitLoadedFirstPaintUsesRangeId()=integrated(true,"load")
    @Test @Config(sdk=[34],qualifiers="w1400dp-h900dp") fun landscapeClickPaintUsesRangeId()=integrated(false,"click",false)
    @Test @Config(sdk=[34],qualifiers="w1400dp-h900dp") fun landscapeReclickClearsPaint()=integrated(false,"reclick",false)
    @Test @Config(sdk=[34],qualifiers="w1400dp-h900dp") fun landscapeDeleteClearsSelectionAndPaint()=integrated(false,"delete",false)
    @Test @Config(sdk=[34],qualifiers="w1400dp-h900dp") fun landscapeLoadedFirstPaintUsesRangeId()=integrated(true,"load",false)
}
