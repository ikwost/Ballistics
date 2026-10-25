package com.eli.ballisticspec.domain.usecase.calibration

import kotlin.math.tan

data class TallTargetTestInput(
    val targetDistanceMeters: Double,
    val dialedAngleRad: Double,
    val measuredShiftMeters: Double
)

data class SightScaleFactorResult(
    val expectedShiftMeters: Double,
    val actualShiftMeters: Double,
    val sightScaleFactor: Double,
    val trueClickValueRatio: Double
)

/**
 * Calculates unit-agnostic Sight Scale Factor (SSF) and True Click Value (TCV)
 * from tall-target scope tracking test results.
 */
class CalculateSightScaleFactorUseCase {
    operator fun invoke(input: TallTargetTestInput): SightScaleFactorResult {
        require(input.targetDistanceMeters > 0.0) { "Target distance must be positive" }
        require(input.measuredShiftMeters > 0.0) { "Measured shift must be positive" }
        require(input.dialedAngleRad > 0.0) { "Dialed angle must be positive" }

        val expected = input.targetDistanceMeters * tan(input.dialedAngleRad)
        val ssf = expected / input.measuredShiftMeters
        val tcv = 1.0 / ssf

        return SightScaleFactorResult(
            expectedShiftMeters = expected,
            actualShiftMeters = input.measuredShiftMeters,
            sightScaleFactor = ssf,
            trueClickValueRatio = tcv
        )
    }
}
