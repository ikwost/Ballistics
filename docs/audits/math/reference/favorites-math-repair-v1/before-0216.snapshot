package com.eli.ballisticspec.domain.util

import org.junit.Assert.*
import org.junit.Test

class WezVarianceSummaryReferenceTest {
    @Test fun clutterQuadraticReference() = assertRange(1.0, 2.0, 3.0, true, 129556.6875)
    @Test fun gaussianQuadraticReference() = assertRange(1.0, 2.0, 3.0, false, 657.0)
    @Test fun signedLinearReference() = assertRange(-50.0, 1.0, 2.0, true, 110356.6875)
    @Test fun zeroGaussianClutterReference() = assertRange(0.0, 1.0, 0.0, true, 29029.6875)
    @Test fun linearClutterReference() = assertRange(1.0, 0.0, 4.0, true, 79.1875)
    @Test fun zeroReference() = assertEquals(0.0, rangeDisplacementVariance(0.0, 0.0, 0.0, true), 0.0)
    @Test fun negativeCurvatureReference() = assertRange(1.0, -2.0, 3.0, true, 122481.1875)
    @Test fun signedCoefficientsAndInvalidInputs() {
        for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            rejected { rangeDisplacementVariance(bad, 0.0, 0.0, false) }
            rejected { rangeDisplacementVariance(0.0, bad, 0.0, false) }
            rejected { rangeDisplacementVariance(0.0, 0.0, bad, false) }
        }
        rejected { rangeDisplacementVariance(0.0, 0.0, -1.0, false) }
        rejected { rangeDisplacementVariance(Double.MAX_VALUE, 0.0, 1.0, false) }
        rejected { rangeDisplacementVariance(1.0, 0.0, Double.MAX_VALUE, false) }
        assertEquals(0.0, rangeDisplacementVariance(0.0, 0.0, Double.MAX_VALUE, true), 0.0)
    }
    @Test fun fixedOrderOneHotAndTies() {
        for (index in 0 until 10) {
            val traces = DoubleArray(10); traces[index] = 1.0
            assertEquals(WezVarianceDriver.entries[index], selectWezVarianceDriver(traces))
            for (later in index + 1 until 10) traces[later] = 1.0
            assertEquals(WezVarianceDriver.entries[index], selectWezVarianceDriver(traces))
        }
        assertEquals(WezVarianceDriver.NONE, selectWezVarianceDriver(DoubleArray(10)))
        val tiny = DoubleArray(10); tiny[0] = Double.MIN_VALUE
        assertEquals(WezVarianceDriver.WIND, selectWezVarianceDriver(tiny))
    }
    @Test fun groupedTraceAndInvalidSelector() {
        assertEquals(WezVarianceDriver.PRECISION, selectWezVarianceDriver(doubleArrayOf(1.0, 1.0, 2.0, 0.0, 1.5, 0.0, 0.0, 0.0, 0.0, 0.0)))
        rejected { selectWezVarianceDriver(DoubleArray(9)) }
        for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1.0)) {
            val traces = DoubleArray(10); traces[0] = bad
            rejected { selectWezVarianceDriver(traces) }
        }
    }
    @Test fun totalsAndPercentBounds() {
        assertEquals(1e-9f.toDouble(), wezVarianceTotal(0.0, 0.0), 0.0)
        assertEquals(50f, wezVariancePercent(2.0, wezVarianceTotal(2.0, 2.0)), 0f)
        assertEquals(0f, wezVariancePercent(0.0, 1.0), 0f)
        assertEquals(100f, wezVariancePercent(1.0, 1.0), 0f)
        rejected { wezVariancePercent(2.0, 1.0) }
        rejected { wezVarianceTotal(Double.MAX_VALUE, Double.MAX_VALUE) }
        rejected { wezVariancePercent(1.0, 0.0) }
        for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -1.0)) {
            rejected { finiteWezVariance(bad) }
            rejected { wezVariancePercent(bad, 1.0) }
        }
    }
    private fun assertRange(a: Double, b: Double, sigma: Double, clutter: Boolean, expected: Double) {
        assertEquals(expected, rangeDisplacementVariance(a, b, sigma, clutter), 1e-9)
    }
    private fun rejected(block: () -> Unit) {
        try { block(); fail("Unsupported variance must reject") } catch (_: IllegalArgumentException) { }
    }
}
