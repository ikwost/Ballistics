package com.eli.ballisticspec.domain.util

import org.junit.Assert.*
import org.junit.Test

/** Independent literal population moments; active helper, not a copied test kernel. */
class WezMomentsReferenceTest {
    private fun moments(vararg pairs: Pair<Float, Float>): WezSampleMomentsResult {
        val accumulator=WezSampleMoments()
        pairs.forEach { accumulator.add(it.first,it.second) }
        return accumulator.finish(pairs.size)
    }
    private fun verify(r: WezSampleMomentsResult,mx: Double,my: Double,vx: Double,vy: Double,cov: Double,l1: Double,l2: Double,tilt: Double,tol: Double=1e-8) {
        assertEquals(mx,r.meanX.toDouble(),tol);assertEquals(my,r.meanY.toDouble(),tol)
        assertEquals(vx,r.varX.toDouble(),tol);assertEquals(vy,r.varY.toDouble(),tol)
        assertEquals(cov,r.covXY.toDouble(),tol);assertEquals(l1,r.lambda1.toDouble(),tol);assertEquals(l2,r.lambda2.toDouble(),tol)
        val angleError=((r.tiltAngleDeg.toDouble()-tilt+90)%180+180)%180-90
        assertEquals(0.0,angleError,.001)
    }
    @Test fun literalDiagonalPopulationCovariance() {
        val r=moments(2f to 1f,2f to -1f,-2f to 1f,-2f to -1f)
        verify(r,0.0,0.0,4.0,1.0,0.0,4.0,1.0,0.0)
        assertEquals(2.3548,r.ellipse50.semiMajorAxisCm.toDouble(),.002)
        assertEquals(1.1774,r.ellipse50.semiMinorAxisCm.toDouble(),.002)
        assertEquals(4.292,r.ellipse90.semiMajorAxisCm.toDouble(),.002)
        assertEquals(2.146,r.ellipse90.semiMinorAxisCm.toDouble(),.002)
    }
    @Test fun literalRotatedPopulationCovariance() {
        val r=moments(3f to 3f,-3f to -3f,1f to -1f,-1f to 1f)
        verify(r,0.0,0.0,5.0,5.0,4.0,9.0,1.0,45.0)
        assertEquals(3.5322,r.ellipse50.semiMajorAxisCm.toDouble(),.002)
        assertEquals(6.438,r.ellipse90.semiMajorAxisCm.toDouble(),.002)
    }
    @Test fun translatedRotatedCovariancePreservesMeansAndAxes() {
        verify(moments(13f to -17f,7f to -23f,11f to -21f,9f to -19f),10.0,-20.0,5.0,5.0,4.0,9.0,1.0,45.0)
    }
    @Test fun rankOneHasExactlyZeroMinorAxis() {
        val r=moments(-2f to -4f,-1f to -2f,1f to 2f,2f to 4f)
        verify(r,0.0,0.0,2.5,10.0,5.0,12.5,0.0,63.4349488)
        assertEquals(0f,r.ellipse50.semiMinorAxisCm,0f);assertEquals(0f,r.ellipse90.semiMinorAxisCm,0f)
        assertEquals(4.162737620727129,r.ellipse50.semiMajorAxisCm.toDouble(),.002)
        assertEquals(7.587255775264516,r.ellipse90.semiMajorAxisCm.toDouble(),.002)
    }
    @Test fun repeatedPointHasNoManufacturedOval() {
        val r=moments(7f to -3f,7f to -3f,7f to -3f,7f to -3f)
        assertEquals(7.0,r.meanX.toDouble(),1e-8);assertEquals(-3.0,r.meanY.toDouble(),1e-8)
        assertEquals(0.0,r.varX.toDouble(),0.0);assertEquals(0.0,r.varY.toDouble(),0.0)
        assertEquals(0f,r.ellipse50.semiMajorAxisCm,0f);assertEquals(0f,r.ellipse90.semiMajorAxisCm,0f)
    }
    @Test fun repeatedHugeFiniteFloatDoesNotOverflowCenteredMoments() {
        val r=moments(1e20f to 1e20f,1e20f to 1e20f,1e20f to 1e20f,1e20f to 1e20f)
        assertEquals(1e20f.toDouble(),r.meanX.toDouble(),0.0)
        assertEquals(0f,r.ellipse50.semiMajorAxisCm,0f);assertEquals(0f,r.ellipse90.semiMajorAxisCm,0f)
    }
    @Test fun representableLargeTranslationKeepsPopulationVariance() {
        val b=1e8f
        verify(moments((b+16f) to (b+8f),(b+16f) to (b-8f),(b-16f) to (b+8f),(b-16f) to (b-8f)),1e8,1e8,256.0,64.0,0.0,256.0,64.0,0.0,1e-4)
    }
    @Test fun singletonHasZeroAxes() {
        val r=moments(7f to -3f)
        assertEquals(0f,r.ellipse50.semiMajorAxisCm,0f);assertEquals(0f,r.ellipse90.semiMinorAxisCm,0f)
    }
    @Test fun emptyFinalizationRejects() {
        try { WezSampleMoments().finish(0);fail("Empty finalization must reject") } catch (_: IllegalArgumentException) { }
    }
    @Test fun nonfiniteMomentInputRejects() {
        for (bad in listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY)) {
            try { moments(bad to 0f);fail("Nonfinite sample must reject") } catch (_: IllegalArgumentException) { }
        }
    }
}
