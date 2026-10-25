package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.ZeroingLevel
import com.eli.ballisticspec.core.model.ZeroParameters
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/** Crossing residual, unreachable range, and recovery for both zeroing paths. */
class VectorZeroBoundaryTest {
    @Test(timeout = 2000)
    fun returnedBoreMatchesIndependentReferenceAngleAndNearZeroGeometry() {
        val reference = VectorBallisticsEngine.solveBoreVector(
            ZeroParameters(zeroDistanceMeters = 100f, sightHeightMeters = 0.0381f),
            800f, DragModel.G1, 0.5f
        )
        assertEquals(0.0011876185523131094, reference.elevationRad.toDouble(), 3e-6)

        val near = VectorBallisticsEngine.solveBoreVector(
            ZeroParameters(zeroDistanceMeters = 0.001f, sightHeightMeters = 0f),
            800f, DragModel.G1, 0.5f
        )
        val analyticVacuumAngle = VectorBallisticsEngine.GRAVITY_MPS2 * 0.001 / (2.0 * 800.0 * 800.0)
        assertEquals(analyticVacuumAngle, near.elevationRad.toDouble(), 1e-7)
    }

    @Test(timeout = 3000)
    fun shortPositiveZeroAtMinimumTableVelocityConverges() {
        for (level in ZeroingLevel.entries) {
            val zero = ZeroParameters(zeroDistanceMeters = 10f, sightHeightMeters = 0.00254f, level = level)
            val bore = VectorBallisticsEngine.solveBoreVector(zero, 50f, DragModel.G1, 0.5f)
            val (y, z) = sampleAtRange(zero, bore, 50.0, 0.5)
            assertTrue("$level vertical residual $y", abs(y) <= 0.0005)
            assertTrue("$level horizontal residual $z", abs(z) <= 0.0005)
        }
    }

    @Test(timeout = 3000)
    fun complexZeroUsesNormalizedAtmosphereAndMeetsBothOffsetCoordinates() {
        val normalized = ZeroParameters(
            level = ZeroingLevel.COMPLEX,
            zeroDistanceMeters = 100f,
            sightHeightMeters = 0.0381f,
            zeroStationPressureHpa = 1200f,
            zeroTemperatureCelsius = 60f,
            zeroRelativeHumidityPercent = 100f,
            zeroLatitudeDegrees = 35f,
            zeroAzimuthDegrees = 60f,
            zeroLookAngleDegrees = 5f,
            zeroCrosswindMps = 2f,
            zeroOffsetElevationMeters = 0.01f,
            zeroOffsetWindageMeters = -0.015f
        )
        val outOfRange = normalized.copy(
            zeroStationPressureHpa = 1300f,
            zeroTemperatureCelsius = 70f,
            zeroRelativeHumidityPercent = 120f
        )
        val expected = VectorBallisticsEngine.solveBoreVector(normalized, 800f, DragModel.G1, 0.5f)
        val actual = VectorBallisticsEngine.solveBoreVector(outOfRange, 800f, DragModel.G1, 0.5f)
        assertEquals(expected.elevationRad.toDouble(), actual.elevationRad.toDouble(), 1e-8)
        assertEquals(expected.azimuthRad.toDouble(), actual.azimuthRad.toDouble(), 1e-8)

        val (y, z) = sampleAtRange(normalized, actual, 800.0, 0.5)
        assertEquals(normalized.zeroOffsetElevationMeters.toDouble(), y, 0.0005)
        assertEquals(normalized.zeroOffsetWindageMeters.toDouble(), z, 0.0005)
    }

    @Test(timeout = 3000)
    fun unreachablePositiveZeroFailsAndValidRequestRecovers() {
        for (level in ZeroingLevel.entries) {
            expectUnsupported {
                VectorBallisticsEngine.solveBoreVector(
                    ZeroParameters(zeroDistanceMeters = 3000f, level = level),
                    50f, DragModel.G1, 0.01f
                )
            }
            val recovered = VectorBallisticsEngine.solveBoreVector(
                ZeroParameters(zeroDistanceMeters = 100f, level = level),
                800f, DragModel.G1, 0.5f
            )
            assertTrue(recovered.elevationRad.isFinite())
        }
    }

    @Test(timeout = 2000)
    fun tallSightAndNonfiniteInputsFailExplicitly() {
        for (level in ZeroingLevel.entries) {
            expectUnsupported {
                VectorBallisticsEngine.solveBoreVector(
                    ZeroParameters(zeroDistanceMeters = 1f, sightHeightMeters = 0.254f, level = level),
                    800f, DragModel.G1, 0.5f
                )
            }
        }
        expectUnsupported { VectorBallisticsEngine.solveBoreVector(
            ZeroParameters(), 800f, DragModel.G1, Float.NaN
        ) }
        expectUnsupported { VectorBallisticsEngine.solveBoreVector(
            ZeroParameters(zeroDistanceMeters = Float.POSITIVE_INFINITY), 800f, DragModel.G1, 0.5f
        ) }
        expectUnsupported { VectorBallisticsEngine.solveBoreVector(
            ZeroParameters(level = ZeroingLevel.COMPLEX, zeroStationPressureHpa = Float.NaN),
            800f, DragModel.G1, 0.5f
        ) }
    }

    private fun expectUnsupported(block: () -> Any) {
        try {
            block()
            fail("Expected unsupported zero to fail")
        } catch (_: IllegalArgumentException) {
        } catch (_: IllegalStateException) {
        }
    }

    private fun sampleAtRange(
        zero: ZeroParameters, bore: BoreVector, velocity: Double, bc: Double
    ): Pair<Double, Double> {
        val buf = Rk4TrajectoryBuffer().also {
            it.reset(0.0, -zero.sightHeightMeters.toDouble(), 0.0,
                velocity * cos(bore.elevationRad.toDouble()) * cos(bore.azimuthRad.toDouble()),
                velocity * sin(bore.elevationRad.toDouble()),
                velocity * cos(bore.elevationRad.toDouble()) * sin(bore.azimuthRad.toDouble()))
        }
        val atmosphere = VectorBallisticsEngine.computeMoistAtmosphere(
            zero.zeroStationPressureHpa, zero.zeroTemperatureCelsius, zero.zeroRelativeHumidityPercent
        )
        val simple = zero.level == ZeroingLevel.SIMPLE
        val rho = if (simple) 1.225 else VectorBallisticsEngine.computeMoistAirDensity(atmosphere).toDouble()
        val omega = if (simple) Vector3D(0f, 0f, 0f) else VectorBallisticsEngine.computeCoriolisOmega(
            zero.zeroLatitudeDegrees, zero.zeroAzimuthDegrees, zero.zeroLookAngleDegrees
        )
        repeat(12_000) {
            val previous = buf.state.copyOf()
            VectorBallisticsEngine.stepRk4(
                buf, 0.001, 0.0, 0.0, if (simple) 0.0 else zero.zeroCrosswindMps.toDouble(),
                rho, if (simple) 340.29 else atmosphere.speedOfSoundMps.toDouble(),
                DragModel.G1, bc, 1.0, 0.01088, 0.00005,
                omega.x.toDouble(), omega.y.toDouble(), omega.z.toDouble(),
                if (simple) 0.0 else Math.toRadians(zero.zeroLookAngleDegrees.toDouble()), 1.0
            )
            if (buf.state[0] >= zero.zeroDistanceMeters) {
                val f = (zero.zeroDistanceMeters - previous[0]) / (buf.state[0] - previous[0])
                return Pair(previous[1] + f * (buf.state[1] - previous[1]),
                    previous[2] + f * (buf.state[2] - previous[2]))
            }
        }
        fail("Crossing was not reached")
        return Pair(Double.NaN, Double.NaN)
    }
}
