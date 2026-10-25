package com.eli.ballisticspec.domain.usecase.calibration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CalculateSightScaleFactorUseCaseTest {
    private val useCase = CalculateSightScaleFactorUseCase()
    private fun solve(r: Double = 100.0, a: Double = .01, observed: Double = 1.0) =
        useCase(TallTargetTestInput(r, a, observed))
    private fun rejects(r: Double = 100.0, a: Double = .01, observed: Double = 1.0) {
        assertThrows(IllegalArgumentException::class.java) { solve(r, a, observed) }
    }
    @Test fun independentNormalReference() {
        val result = solve()
        assertEquals(1.0000333346667207, result.expectedShiftMeters, 1e-10)
        assertEquals(1.0000333346667207, result.sightScaleFactor, 1e-10)
        assertEquals(.9999666664444423, result.trueClickValueRatio, 1e-10)
        assertEquals(1.0, result.actualShiftMeters, 0.0)
    }
    @Test fun independentObservedTwoReference() {
        val result = solve(observed = 2.0)
        assertEquals(.5000166673333604, result.sightScaleFactor, 1e-10)
        assertEquals(1.9999333328888846, result.trueClickValueRatio, 1e-10)
    }
    @Test fun scalingRangeAndObservationRetainsRatios() {
        for (scale in listOf(10.0, .01)) {
            val result = solve(r = 100.0 * scale, observed = scale)
            assertEquals(1.0000333346667207, result.sightScaleFactor, 1e-10)
            assertEquals(.9999666664444423, result.trueClickValueRatio, 1e-10)
        }
    }
    @Test fun invalidRangeControlsReject() {
        for (v in listOf(Double.NaN, Double.NEGATIVE_INFINITY, 0.0, -1.0)) rejects(r = v)
    }
    @Test fun invalidAngleControlsReject() {
        for (v in listOf(Double.NaN, Double.NEGATIVE_INFINITY, 0.0, -1.0)) rejects(a = v)
    }
    @Test fun invalidObservationControlsReject() {
        for (v in listOf(Double.NaN, Double.NEGATIVE_INFINITY, 0.0, -1.0)) rejects(observed = v)
    }
    @Test fun infiniteRangeRejects() = rejects(r = Double.POSITIVE_INFINITY)
    @Test fun infiniteAngleRejects() = rejects(a = Double.POSITIVE_INFINITY)
    @Test fun infiniteObservationRejects() = rejects(observed = Double.POSITIVE_INFINITY)
    @Test fun principalBranchPoleRejects() = rejects(a = Math.PI / 2.0)
    @Test fun beyondPrincipalBranchRejects() = rejects(a = 3.0 * Math.PI / 4.0)
    @Test fun expectedShiftOverflowRejects() = rejects(Double.MAX_VALUE, Math.PI / 3.0, 1.0)
    @Test fun expectedShiftUnderflowRejects() = rejects(Double.MIN_VALUE, .01, 1.0)
    @Test fun scaleFactorOverflowRejects() = rejects(1.0, Math.PI / 4.0, Double.MIN_VALUE)
    @Test fun scaleFactorUnderflowRejects() = rejects(1.0, Double.MIN_VALUE, Double.MAX_VALUE)
    @Test fun reciprocalOverflowRejects() = rejects(1.0, .01, Double.MAX_VALUE)
    @Test fun supportedSubnormalDoesNotNeedBlanketRejection() {
        val result = solve(Double.MIN_VALUE, Math.PI / 4.0, Double.MIN_VALUE)
        assertEquals(Double.MIN_VALUE, result.expectedShiftMeters, 0.0)
        assertEquals(1.0, result.sightScaleFactor, 0.0)
        assertEquals(1.0, result.trueClickValueRatio, 0.0)
    }
}
