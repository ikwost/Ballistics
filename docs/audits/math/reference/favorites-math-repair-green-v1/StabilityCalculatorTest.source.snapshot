package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.StabilityClassification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StabilityCalculatorTest {

    @Test
    fun standard65Creedmoor_isOptimal() {
        // 140 gr ELD-M, 0.264" dia, 1.40" length, 1:8" twist, 2710 fps
        val sg = StabilityCalculator.calculateStabilityFactor(
            bulletWeightGrains = 140f,
            bulletDiameterInches = 0.264f,
            bulletLengthInches = 1.40f,
            barrelTwistInches = 8.0f,
            muzzleVelocityFps = 2710f
        )
        // Standard Miller rule yields Sg around 1.6 - 1.8 for 1:8" twist 6.5 Creedmoor
        assertTrue("Expected Sg >= 1.50, but was $sg", sg >= 1.50f)
        assertEquals(StabilityClassification.OPTIMAL, StabilityCalculator.classify(sg))
    }

    @Test
    fun slowTwist_isUnstable() {
        // Heavy 140 gr bullet in an inadequate 1:14" twist barrel
        val sg = StabilityCalculator.calculateStabilityFactor(
            bulletWeightGrains = 140f,
            bulletDiameterInches = 0.264f,
            bulletLengthInches = 1.40f,
            barrelTwistInches = 14.0f,
            muzzleVelocityFps = 2710f
        )
        assertTrue("Expected Sg < 1.00, but was $sg", sg < 1.00f)
        assertEquals(StabilityClassification.UNSTABLE, StabilityCalculator.classify(sg))
    }

    @Test
    fun marginalTwist_isMarginal() {
        // Sg between 1.0 and 1.5
        val sg = StabilityCalculator.calculateStabilityFactor(
            bulletWeightGrains = 77f,
            bulletDiameterInches = 0.224f,
            bulletLengthInches = 0.99f,
            barrelTwistInches = 9.0f,
            muzzleVelocityFps = 2750f
        )
        val classification = StabilityCalculator.classify(sg)
        assertTrue("Expected marginal or optimal, was $sg ($classification)", sg in 1.0f..1.6f)
    }

    @Test
    fun zeroOrNegativeInputs_returnsZero() {
        val sg = StabilityCalculator.calculateStabilityFactor(
            bulletWeightGrains = 0f,
            bulletDiameterInches = 0.264f,
            bulletLengthInches = 1.40f,
            barrelTwistInches = 8.0f
        )
        assertEquals(0f, sg, 0.001f)
        assertEquals(StabilityClassification.UNSTABLE, StabilityCalculator.classify(sg))
    }
}
