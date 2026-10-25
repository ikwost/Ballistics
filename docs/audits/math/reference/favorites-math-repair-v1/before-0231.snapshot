package com.eli.ballisticspec.core.model

import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Test

/** NIST Wilson endpoint literals, z1.96/n1000; no production interval extraction. */
class WilsonIntervalPresentationReferenceTest {
    @Test fun zeroHitsDisplaysActualBounds() = verify(0f, 0f, .3826898586390522f, .1913449293195261f, "0.0%", "0.4%")
    @Test fun oneHitDisplaysActualBounds() = verify(.1f, .01765418290572713f, .5642702960160471f, .27330805655515994f, "0.0%", "0.6%")
    @Test fun halfHitsDisplaysActualBounds() = verify(50f, 46.90690341793595f, 53.09309658206405f, 3.09309658206405f, "46.9%", "53.1%")
    @Test fun allButOneHitDisplaysActualBounds() = verify(99.9f, 99.43572970398398f, 99.98234581709428f, .27330805655516f, "99.4%", "100.0%")
    @Test fun allHitsDisplaysActualBounds() = verify(100f, 99.61731014136095f, 100f, .1913449293195261f, "99.6%", "100.0%")

    @Test fun decimalPunctuationRemainsUsUnderGermanLocale() {
        val prior = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            val actual = WilsonConfidenceInterval(50f, 46.90690341793595f, 53.09309658206405f, 3.09309658206405f).displayText
            assertTrue("US point decimal punctuation missing: $actual", actual.contains("50.0%"))
        } finally {
            Locale.setDefault(prior)
        }
    }

    private fun verify(point: Float, lower: Float, upper: Float, halfWidth: Float, lowerText: String, upperText: String) {
        val prior = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            val actual = WilsonConfidenceInterval(point, lower, upper, halfWidth).displayText
            println("W06_DISPLAY point=$point lower=$lower upper=$upper actual=$actual expected=$lowerText/$upperText locale=US")
            assertTrue("Actual lower bound missing: $actual", actual.contains(lowerText))
            assertTrue("Actual upper bound missing: $actual", actual.contains(upperText))
        } finally {
            Locale.setDefault(prior)
        }
    }
}
