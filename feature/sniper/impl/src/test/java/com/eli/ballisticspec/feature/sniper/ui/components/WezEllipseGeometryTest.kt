package com.eli.ballisticspec.feature.sniper.ui.components

import com.eli.ballisticspec.core.model.WezConfidenceEllipse
import org.junit.Assert.*
import org.junit.Test

/** Prepared before helper implementation; first execution is new reference coverage. */
class WezEllipseGeometryTest {
    private val centroid = WezScatterCentroid(10.0, -20.0)
    private fun ellipse(a: Float = 4.292f, b: Float = 2.146f, tilt: Float = 45f) =
        WezConfidenceEllipse(a, b, tilt, 90)
    private fun project(e: WezConfidenceEllipse = ellipse()) =
        projectWezEllipse(centroid, e, 100.0, 100.0, 2.0)

    @Test fun actualPackedCentroidUsesBothSignedCoordinates() {
        val c = validatedWezCentroid(floatArrayOf(13f,-17f,7f,-23f,11f,-21f,9f,-19f))!!
        assertEquals(10.0,c.xCm,1e-8); assertEquals(-20.0,c.yCm,1e-8)
    }
    @Test fun literalPresentationAxesProjectYUpAndMajorEndpoint() {
        val p = project()!!
        assertEquals(120f,p.centerX,.01f); assertEquals(140f,p.centerY,.01f)
        assertEquals(-45f,p.canvasAngleDeg,0f)
        assertEquals(126.0698046f,p.lineEndX,.01f)
        assertEquals(133.9301954f,p.lineEndY,.01f)
    }
    @Test fun eachFiniteAngleHasUndirectedCanonicalOrientation() {
        listOf(225f to -45f,-225f to 45f,1073741824f to -64f,Float.MAX_VALUE to 0f).forEach { (tilt,expected) ->
            assertEquals(expected,project(ellipse(tilt=tilt))!!.canvasAngleDeg,0f)
        }
    }
    @Test fun independentlyInvalidEllipseDoesNotHideOtherProjection() {
        assertNull(project(ellipse(tilt=Float.NaN)))
        assertNotNull(project(ellipse(tilt=-45f)))
    }
    @Test fun rankOneIsDiameterAndRankZeroIsOmitted() {
        val p=project(ellipse(b=0f))!!
        assertTrue(p.isLine)
        assertEquals(0f,p.fullHeightPx,0f)
        assertNull(project(ellipse(a=0f,b=0f)))
    }
    @Test fun tinyPositiveAxesRemainEligible() {
        val p=project(ellipse(a=.01f,b=.005f))!!
        assertFalse(p.isLine); assertTrue(p.fullWidthPx>0f && p.fullHeightPx>0f)
    }
    @Test fun malformedPackedHasNoCentroid() {
        assertNull(validatedWezCentroid(floatArrayOf()))
        assertNull(validatedWezCentroid(floatArrayOf(1f)))
        assertNull(validatedWezCentroid(floatArrayOf(Float.NaN,0f)))
        assertNull(validatedWezCentroid(floatArrayOf(0f,Float.POSITIVE_INFINITY)))
    }
    @Test fun separatePackedReplacementHasNewCentroid() {
        assertEquals(0.0,validatedWezCentroid(floatArrayOf(-1f,0f,1f,0f))!!.xCm,0.0)
        assertEquals(10.0,validatedWezCentroid(floatArrayOf(10f,-20f,10f,-20f))!!.xCm,0.0)
    }
    @Test fun invalidAxesAnglesAndScalesSuppressOnlyTheirProjection() {
        listOf(ellipse(a=-1f),ellipse(a=1f,b=2f),ellipse(a=Float.NaN),ellipse(b=Float.POSITIVE_INFINITY),ellipse(tilt=Float.NEGATIVE_INFINITY)).forEach { assertNull(project(it)) }
        listOf(0.0,-1.0,Double.NaN,Double.POSITIVE_INFINITY).forEach { scale ->
            assertNull(projectWezEllipse(centroid,ellipse(),100.0,100.0,scale))
        }
    }
    @Test fun unrepresentableCenterAndFullSizeAreSuppressed() {
        assertNull(projectWezEllipse(WezScatterCentroid(Float.MAX_VALUE.toDouble(),0.0),ellipse(),0.0,0.0,2.0))
        assertNull(project(ellipse(a=Float.MAX_VALUE)))
    }
    @Test fun rotatedControlBoxAndRankOneEndpointsMustBeRepresentable() {
        val limit=Float.MAX_VALUE.toDouble()
        assertNull(projectWezEllipse(WezScatterCentroid(0.0,0.0),ellipse(a=Float.MAX_VALUE*.1f,b=Float.MAX_VALUE*.1f),limit*.9,0.0,1.0))
        assertNull(projectWezEllipse(WezScatterCentroid(0.0,0.0),ellipse(a=Float.MAX_VALUE*.2f,b=0f,tilt=0f),limit*.9,0.0,1.0))
    }
    @Test fun extremeFiniteCenterRetainsFiniteLocalFrameData() {
        val p=projectWezEllipse(WezScatterCentroid(0.0,0.0),ellipse(a=20f,b=5f,tilt=90f),2e38,2e38,1.0)!!
        assertTrue(p.centerX.isFinite() && p.centerY.isFinite())
        assertEquals(40f,p.fullWidthPx,0f); assertEquals(10f,p.fullHeightPx,0f)
    }
}
