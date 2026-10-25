package com.eli.ballisticspec.feature.sniper.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Exact stored Float sum is 2; mean is 1/2, fixed before outputs. New helper regression. */
class WezCentroidCancellationTest {
    @Test fun xCancellationRetainsBothUnitContributions() {
        val c=validatedWezCentroid(floatArrayOf(1e20f,0f,1f,0f,-1e20f,0f,1f,0f))!!
        assertEquals(.5,c.xCm,1e-8);assertEquals(0.0,c.yCm,1e-8)
    }
    @Test fun yCancellationRetainsBothUnitContributions() {
        val c=validatedWezCentroid(floatArrayOf(0f,1e20f,0f,1f,0f,-1e20f,0f,1f))!!
        assertEquals(0.0,c.xCm,1e-8);assertEquals(.5,c.yCm,1e-8)
    }
    @Test fun reversedXSequenceHasSameExactMean() {
        val c=validatedWezCentroid(floatArrayOf(1f,0f,-1e20f,0f,1f,0f,1e20f,0f))!!
        assertEquals(.5,c.xCm,1e-8);assertEquals(0.0,c.yCm,1e-8)
    }
    @Test fun pairedPermutationHasSameExactMean() {
        val c=validatedWezCentroid(floatArrayOf(1e20f,0f,-1e20f,0f,1f,0f,1f,0f))!!
        assertEquals(.5,c.xCm,1e-8);assertEquals(0.0,c.yCm,1e-8)
    }
}
