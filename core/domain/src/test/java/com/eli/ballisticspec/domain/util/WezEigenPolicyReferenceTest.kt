package com.eli.ballisticspec.domain.util

import org.junit.Assert.*
import org.junit.Test

/** New active eigen-policy coverage; fixed engineering limits, not historical baseline RED. */
class WezEigenPolicyReferenceTest {
    @Test fun positiveTinyMinorIsRetained() {
        val result = calculateWezEigenSystem(1.0, 1e-20, 0.0)
        assertEquals(1.0, result.lambda1, 0.0)
        assertTrue(result.lambda2 > 0.0)
        assertEquals(1e-20, result.lambda2, 1e-32)
    }
    @Test fun negativeDeterminantAtSixtyFourUlpBoundaryClampsOnlyMinor() {
        val result = calculateWezEigenSystem(1.0, 1.0, 1.0 + 32 * Math.ulp(1.0))
        assertEquals(0.0, result.lambda2, 0.0)
        assertTrue(result.lambda1 > 0.0)
    }
    @Test fun negativeDeterminantBeyondBoundaryRejects() = rejects {
        calculateWezEigenSystem(1.0, 1.0, 1.0 + 33 * Math.ulp(1.0))
    }
    @Test fun indefiniteCovarianceRejects() = rejects { calculateWezEigenSystem(1.0, 1.0, 2.0) }
    @Test fun negativeVarianceRejects() = rejects { calculateWezEigenSystem(-1.0, 1.0, 0.0) }
    @Test fun nonfiniteCovarianceRejects() {
        listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { bad ->
            rejects { calculateWezEigenSystem(1.0, 1.0, bad) }
        }
    }
    @Test fun overflowingDoubleIntermediateRejects() = rejects {
        calculateWezEigenSystem(Double.MAX_VALUE, Double.MAX_VALUE, 0.0)
    }
    @Test fun zeroCovarianceHasNoPositiveEigenvalue() {
        val result = calculateWezEigenSystem(0.0, 0.0, 0.0)
        assertEquals(0.0, result.lambda1, 0.0); assertEquals(0.0, result.lambda2, 0.0)
    }
    @Test fun finalFloatEllipseOverflowRejects() = rejects {
        val moments = WezSampleMoments()
        moments.add(Float.MAX_VALUE, 0f); moments.add(-Float.MAX_VALUE, 0f)
        moments.finish(2)
    }
    @Test fun smallestFiniteFloatSpreadHasPositiveAxes() {
        val moments = WezSampleMoments()
        moments.add(Float.MIN_VALUE, 0f); moments.add(-Float.MIN_VALUE, 0f)
        val result = moments.finish(2)
        assertTrue(result.varX > 0.0); assertTrue(result.ellipse50.semiMajorAxisCm > 0f)
        assertEquals(0f, result.ellipse50.semiMinorAxisCm, 0f)
    }
    @Test fun internalCountMismatchRejects() = rejects {
        val moments = WezSampleMoments(); moments.add(0f, 0f); moments.finish(2)
    }
    private fun rejects(block: () -> Unit) {
        try { block(); fail("Unsupported covariance must reject") } catch (_: IllegalArgumentException) { }
    }
}
