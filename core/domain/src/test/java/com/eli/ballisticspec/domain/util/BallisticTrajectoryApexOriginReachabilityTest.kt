package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import org.junit.Assert.*
import org.junit.Test

/** Bounded original full-path reachability evidence, not an all-input or accuracy proof. */
class BallisticTrajectoryApexOriginReachabilityTest {
    private fun p(v: Float=800f, bc: Float=.5f, sight: Float=1.5f, zero: Float=100f) =
        BallisticTrajectoryParams(muzzleVelocityMps=v, ballisticCoefficientG1=bc, sightHeightInches=sight, zeroDistance=zero, unitSystem=MeasurementUnitSystem.METRIC)
    private fun verify(id: String, params: BallisticTrajectoryParams, guardAllowed: Boolean=false) {
        val result = try { BallisticTrajectoryMath.calculateTrajectory(params) }
        catch (e: IllegalStateException) {
            println("APEX_CASE $id GUARDED ${e.message}")
            if (!guardAllowed) throw e
            assertTrue(e.message.orEmpty().contains("Zero") || e.message.orEmpty().contains("Trajectory"))
            return
        }
        val origin=result.denseCurvePoints.first()
        val originHeight=if(params.unitSystem==MeasurementUnitSystem.IMPERIAL) origin.deviationInches else origin.deviationCm
        println("APEX_CASE $id SUCCESS origin=$originHeight apex=${result.apexHeightDeviation} distance=${result.apexDistance}")
        assertEquals(0f,origin.distance,0f)
        assertTrue("signed apex below recorded origin: $id",result.apexHeightDeviation.isFinite() && result.apexHeightDeviation>=originHeight)
        assertTrue(result.apexDistance.isFinite() && result.apexDistance>=0f)
    }
    @Test fun normal100()=verify("normal100",p())
    @Test fun normal200()=verify("normal200",p(zero=200f))
    @Test fun slowHighBc()=verify("slow_high_bc",p(50f,1.5f,.1f,10f),true)
    @Test fun fastHighBc()=verify("fast_high_bc",p(2000f,1.5f,.1f,45.5f),true)
    @Test fun fastLowBc()=verify("fast_low_bc",p(2000f,.01f,.1f,45.5f),true)
    @Test fun slowLowBc()=verify("slow_low_bc",p(50f,.01f,.1f,1.2f),true)
    @Test fun highSight()=verify("high_sight",p(800f,.5f,10f,100f),true)
    @Test fun imperialNormalRepresentations() {
        for(z in listOf(100f,200f)) verify("imperial_$z",p(zero=(z/.9144).toFloat()).copy(unitSystem=MeasurementUnitSystem.IMPERIAL))
    }
    private fun compareSuccessful(a: BallisticTrajectoryParams,b: BallisticTrajectoryParams) {
        val x=BallisticTrajectoryMath.calculateTrajectory(a);val y=BallisticTrajectoryMath.calculateTrajectory(b)
        assertEquals(x.apexDistance.toRawBits(),y.apexDistance.toRawBits())
        assertEquals(x.apexHeightDeviation.toRawBits(),y.apexHeightDeviation.toRawBits())
        assertEquals(x.denseCurvePoints,y.denseCurvePoints);assertEquals(x.points,y.points)
    }
    private fun guarded(id: String,params: BallisticTrajectoryParams): IllegalStateException {
        try { BallisticTrajectoryMath.calculateTrajectory(params) }
        catch(e: IllegalStateException) { println("APEX_CONTROL $id GUARDED ${e.message}");return e }
        throw AssertionError("expected source guard $id")
    }
    @Test fun rawZeroSightClampEquivalent()=compareSuccessful(p(sight=0f),p(sight=.1f))
    @Test fun extremeHighFiniteClampEquivalent()=compareSuccessful(p(v=Float.MAX_VALUE,bc=Float.MAX_VALUE),p(v=2000f,bc=1.5f))
    @Test fun extremeLowFiniteClampEquivalentGuard() {
        val raw=guarded("extreme_low_raw",p(v=Float.MIN_VALUE,bc=Float.MIN_VALUE))
        val clamped=guarded("extreme_low_clamped",p(v=50f,bc=.01f))
        assertEquals(raw.javaClass,clamped.javaClass);assertEquals(raw.message,clamped.message)
        assertEquals("Zero angle is outside supported bracket",raw.message)
    }
    @Test fun shortZeroGuard() { guarded("short_zero",p(zero=.001f)) }
    @Test fun highSightShortZeroGuard() { guarded("high_short",p(sight=10f,zero=1f)) }
    @Test fun lowVelocityBcLongZeroGuard() { guarded("low_long",p(50f,.01f,.1f,3000f)) }
    @Test fun unreachableCustomGuard() { guarded("unreachable_custom",p().copy(customDistances=listOf(100000f))) }
    @Test fun nonfiniteInputsAreRejected() {
        for(params in listOf(p(v=Float.NaN),p(v=Float.POSITIVE_INFINITY),p(bc=Float.NaN),p(sight=Float.NaN),p(zero=Float.NaN),p().copy(customDistances=listOf(Float.POSITIVE_INFINITY)))) {
            try { BallisticTrajectoryMath.calculateTrajectory(params);fail("nonfinite accepted") }
            catch(e: IllegalArgumentException) { println("APEX_CONTROL NONFINITE_REJECTED") }
        }
    }
}
