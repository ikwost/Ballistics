package com.eli.ballisticspec.domain.usecase.calibration

import kotlin.math.PI
import kotlin.math.tan
import dev.zacsweers.metro.Inject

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
@Inject
class CalculateSightScaleFactorUseCase {
    operator fun invoke(input: TallTargetTestInput): SightScaleFactorResult {
        require(input.targetDistanceMeters.isFinite() && input.targetDistanceMeters > 0.0) { "Target distance must be positive" }
        require(input.measuredShiftMeters.isFinite() && input.measuredShiftMeters > 0.0) { "Measured shift must be positive" }
        require(input.dialedAngleRad.isFinite() && input.dialedAngleRad > 0.0 && input.dialedAngleRad < PI / 2.0) { "Dialed angle must be within the positive principal branch" }

        val expected = input.targetDistanceMeters * tan(input.dialedAngleRad)
        require(expected.isFinite() && expected > 0.0) { "Expected shift must be finite and positive" }
        val ssf = expected / input.measuredShiftMeters
        require(ssf.isFinite() && ssf > 0.0) { "Sight scale factor must be finite and positive" }
        val tcv = 1.0 / ssf
        require(tcv.isFinite() && tcv > 0.0) { "True click value ratio must be finite and positive" }

        return SightScaleFactorResult(
            expectedShiftMeters = expected,
            actualShiftMeters = input.measuredShiftMeters,
            sightScaleFactor = ssf,
            trueClickValueRatio = tcv
        )
    }
}
