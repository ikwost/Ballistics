package com.eli.ballisticspec.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class WezIsotropicOrderingTest {
    @Test fun fiveStoredFloatPointsHaveIsotropicPopulationEllipse() {
        val moments = WezSampleMoments()
        arrayOf(0f to 0f, 1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f).forEach { (x, y) -> moments.add(x, y) }
        val result = moments.finish(5)
        assertEquals(0.0, result.meanX, 1e-8)
        assertEquals(0.0, result.meanY, 1e-8)
        assertEquals(.4, result.varX, 1e-8)
        assertEquals(.4, result.varY, 1e-8)
        assertEquals(0.0, result.covXY, 1e-8)
        assertEquals(.4, result.lambda1, 1e-15)
        assertEquals(.4, result.lambda2, 1e-15)
        assertEquals(result.ellipse90.semiMajorAxisCm, result.ellipse90.semiMinorAxisCm, 0f)
    }
    @Test fun directIsotropicEigenControlPreservesOrdering() {
        val result = calculateWezEigenSystem(.4, .4, 0.0)
        assertEquals(.4, result.lambda1, 1e-15)
        assertEquals(.4, result.lambda2, 1e-15)
    }
}
