package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.components.WezSimulationSheet
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Independent larger presentation ellipses; not domain covariance/coverage fixtures. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w400dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WezEllipseRenderingTest {
    @get:Rule val rule=createComposeRule()
    private val colors=lightColorScheme(surfaceContainer=Color.Black,surfaceContainerLowest=Color.Black,surfaceContainerHighest=Color.Black,
        outline=Color.Black,outlineVariant=Color.Black,primary=Color.Blue,tertiary=Color.Green,error=Color.Red)
    private val zero=WezConfidenceEllipse(0f,0f,0f,50)
    private fun ellipse(major: Float,minor: Float,tilt: Float=0f,percent: Int=90)=WezConfidenceEllipse(major,minor,tilt,percent)
    private fun result(packed: FloatArray=floatArrayOf(1f,0f,-1f,0f),e50: WezConfidenceEllipse=zero,e90: WezConfidenceEllipse=ellipse(20f,5f))=
        WezSimulationResult(hitsCount=0,hitProbabilityPercent=0f,dangerSpaceMeters=0f,primaryMissFactor="",
            elevationSpreadCm=0f,windageSpreadCm=0f,impactCoordinatesPacked=packed,ellipse50=e50,ellipse90=e90)
    private fun draw(value: WezSimulationResult): Pair<PixelMap, (WezSimulationResult)->Unit> {
        val state=mutableStateOf<WezSimulationResult?>(null)
        var requests=0
        var requested: TargetDimensions?=null
        var density=Float.NaN
        rule.setContent { density=LocalDensity.current.density;MaterialTheme(colorScheme=colors) {
            WezSimulationSheet(state.value,{ target,_ ->requests++;requested=target;state.value=value},{})
        } }
        rule.onNodeWithText(WezTargetSilhouette.NATO_E_TYPE.displayName).performScrollTo().performClick()
        rule.onNodeWithText("Run 1,000-Shot Monte Carlo WEZ").performScrollTo().performClick()
        rule.waitForIdle();assertEquals(1,requests)
        assertEquals(TargetGeometryType.NATO_E_TYPE,requested!!.type)
        assertEquals(50f,requested!!.widthCm,0f);assertEquals(100f,requested!!.heightCm,0f)
        rule.onNodeWithTag("wez_target_plot").performScrollTo()
        rule.waitForIdle()
        val pixels=rule.onNodeWithTag("wez_target_plot").captureToImage().toPixelMap()
        assertEquals(2f,density,0f);assertEquals(440,pixels.height);assertTrue(minOf(pixels.width,pixels.height)>=440)
        assertEquals(2.0,minOf(pixels.width,pixels.height)/220.0,0.0)
        println("W07_NATIVE width=${pixels.width} height=${pixels.height} density=$density target50x100cm scale2px_per_cm")
        return pixels to { next ->rule.runOnIdle { state.value=next };rule.waitForIdle() }
    }
    private fun hasColor(p: PixelMap,dx: Int,dy: Int,green: Boolean): Boolean {
        val cx=p.width/2+dx;val cy=p.height/2+dy
        return (-1..1).any { x ->(-1..1).any { y ->
            val c=p[cx+x,cy+y]
            if(green) c.green>.35f && c.red<.15f && c.blue<.15f else c.red>.35f && c.green<.15f && c.blue<.15f
        } }
    }
    private fun probe(value: WezSimulationResult,dx: Int,dy: Int,green: Boolean=false,expected: Boolean=true) {
        val p=draw(value).first
        assertEquals("Frozen ellipse probe offset($dx,$dy),green=$green",expected,hasColor(p,dx,dy,green))
    }
    @Test fun nonzeroCentroidMovesEllipseWithYInversion()=probe(result(floatArrayOf(10f,-20f,10f,-20f)),60,40)
    @Test fun positiveTiltUsesNegativeCanvasRotation()=probe(result(e90=ellipse(28.284271f,5f,45f)),40,-40)
    @Test fun negativeTiltUsesPositiveCanvasRotation()=probe(result(e90=ellipse(28.284271f,5f,-45f)),40,40)
    @Test fun eachEllipseUsesItsOwnTilt()=probe(result(e50=ellipse(20f,5f,0f,50),e90=ellipse(30f,5f,90f)),40,0,green=true)
    @Test fun validFiftyRemainsWhenNinetyIsZero()=probe(result(e50=ellipse(20f,5f,0f,50),e90=zero),40,0,green=true)
    @Test fun validFiftyRemainsWhenNinetyIsNonfinite()=probe(result(e50=ellipse(20f,5f,0f,50),e90=ellipse(Float.NaN,5f)),40,0,green=true)
    @Test fun rankOneDrawsDiameterLine()=probe(result(e90=ellipse(20f,0f)),20,0)
    @Test fun rankZeroOmitsEllipse()=probe(result(e90=zero),20,0,expected=false)
    @Test fun emptyPackedSuppressesEllipses()=probe(result(floatArrayOf()),40,0,expected=false)
    @Test fun oddPackedSuppressesEllipses()=probe(result(floatArrayOf(0f)),40,0,expected=false)
    @Test fun nonfinitePackedSuppressesEllipses()=probe(result(floatArrayOf(Float.NaN,0f)),40,0,expected=false)
    @Test fun invalidFiftyCannotHideValidNinety()=probe(result(e50=ellipse(Float.NaN,5f,0f,50)),40,0)
    @Test fun invalidFiftyTiltIsSuppressedIndependently()=probe(result(e50=ellipse(20f,5f,Float.NaN,50),e90=ellipse(30f,5f,90f)),0,-40,green=true,expected=false)
    @Test fun unorderedAxesSuppressEllipse()=probe(result(e90=ellipse(5f,20f)),10,0,expected=false)
    @Test fun newPackedArrayReplacementChangesCentroid() {
        val (first,replace)=draw(result())
        assertTrue(hasColor(first,40,0,false))
        replace(result(floatArrayOf(10f,-20f,10f,-20f)))
        val next=rule.onNodeWithTag("wez_target_plot").captureToImage().toPixelMap()
        assertTrue("Fresh packed identity must move centroid",hasColor(next,60,40,false))
    }
}
