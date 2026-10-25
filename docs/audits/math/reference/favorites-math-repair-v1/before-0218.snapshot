package com.eli.ballisticspec.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** Independent NIST Wilson literal coverage of the extracted, active Float block. */
class WezWilsonReferenceTest {
    @Test fun zeroHits() = verify(0, 0.0, .3826898586390522)
    @Test fun oneHit() = verify(1, .01765418290572713, .5642702960160471)
    @Test fun halfHits() = verify(500, 46.90690341793595, 53.09309658206405)
    @Test fun allButOneHit() = verify(999, 99.43572970398398, 99.98234581709428)
    @Test fun allHits() = verify(1000, 99.61731014136095, 100.0)
    private fun verify(hits: Int, lower: Double, upper: Double) {
        val point = hits.toFloat() / 1000 * 100f
        val result = calculateWezWilsonInterval(hits, 1000, point)
        assertEquals(point, result.pointEstimatePercent, 0f)
        assertEquals(lower, result.lowerBoundPercent.toDouble(), 1e-5)
        assertEquals(upper, result.upperBoundPercent.toDouble(), 1e-5)
        assertEquals((result.upperBoundPercent - result.lowerBoundPercent) / 2f, result.marginOfErrorPercent, 0f)
        println("W06_WILSON hits=$hits lower=${result.lowerBoundPercent} upper=${result.upperBoundPercent}")
    }
}
