package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.*
import org.junit.Test

/** Literal expected values from independent b15_zero_atmosphere_fixture.json SHA778A8ADDE497E86676B98FADD3DCF6947029DCF4A636F121DB8BCE99EF065246.
 * Model conformance only; the reference imports no application code. */
class SniperZeroAtmosphereReferenceTest {
    private fun publicSolve(zero: ZeroConditions, distance: Float = 800f,
                            live: AtmosphericConditions = SniperBallisticsSolver.computeAtmosphere(1013.25f, 15f, 0f)) = SniperBallisticsSolver.solve(
        DragModel.G1, .5f, 168f, 800f, 0f, 1.5f, zero, live,
        SniperTargetInput(distanceMeters = distance, latitudeDegrees = 0f, azimuthHeadingDegrees = 0f,
            lookAngleDegrees = 0f, cantAngleDegrees = 0f, targetSpeedMps = 0f),
        WindBracket(speedAverageMps = 0f, speedGustMps = 0f),
        barrelTwistInches = 10f, bulletLengthInches = 1.25f, caliberDiameterInches = .308f)

    private fun compare(label: String, actual: Double, expected: Double, absolute: Double, relative: Double = 0.0) {
        assertTrue(label + ": expected=" + expected + " actual=" + actual,
            actual.isFinite() && abs(actual - expected) <= max(absolute, relative * abs(expected)))
    }
    private suspend fun checkPublicRoutes(temp: Float, pressure: Float, expected: DoubleArray,
                                         useCase: CalculateSniperSolutionUseCase) {
        val zero = ZeroConditions(300f, temp, pressure)
        val live = SniperBallisticsSolver.computeAtmosphere(1013.25f, 15f, 0f)
        val routed = useCase(DragModel.G1, .5f, 168f, 800f, 0f, 1.5f, zero, live,
            SniperTargetInput(distanceMeters = 800f, latitudeDegrees = 0f, azimuthHeadingDegrees = 0f,
                lookAngleDegrees = 0f, cantAngleDegrees = 0f, targetSpeedMps = 0f),
            WindBracket(speedAverageMps = 0f, speedGustMps = 0f),
            barrelTwistInches = 10f, bulletLengthInches = 1.25f, caliberDiameterInches = .308f)
        for (result in listOf(publicSolve(zero), routed)) {
            compare("signed y m", -result.linearDropCm.toDouble() / 100.0, expected[0], .002, 2e-5)
            compare("ground speed m/s", result.remainingVelocityMps.toDouble(), expected[1], .02, 2e-5)
            compare("time s", result.flightTimeSeconds.toDouble(), expected[2], .00002, 1e-5)
            compare("air-relative Mach", result.remainingVelocityMach.toDouble(), expected[3], .0001, 2e-5)
            compare("energy J", result.kineticEnergyJoules.toDouble(), expected[4], .15, 4e-5)
            compare("elevation MIL", result.elevationMil.toDouble(), expected[5], .003)
        }
    }
    @Test fun zero_standardPublicSolverAndUseCaseMatchIndependentReference() = runTest {
        checkPublicRoutes(15.0f, 1013.25f,
            doubleArrayOf(-5.745230237184132, 404.6425436146931, 1.4195179555809803, 1.1890848331197956, 891.230561531633, 7.181414338929085),
            CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler)))
    }
    @Test fun zero_low_pressurePublicSolverAndUseCaseMatchIndependentReference() = runTest {
        checkPublicRoutes(15.0f, 650.0f,
            doubleArrayOf(-5.871798977004116, 404.64387085558116, 1.4195175244069655, 1.1890887333572637, 891.2364080724901, 7.3396169234179025),
            CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler)))
    }
    @Test fun zero_hotPublicSolverAndUseCaseMatchIndependentReference() = runTest {
        checkPublicRoutes(40.0f, 1013.25f,
            doubleArrayOf(-5.768448475233434, 404.6427876584989, 1.4195178726864457, 1.1890855502682829, 891.2316365513861, 7.210435633675371),
            CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler)))
    }
    @Test fun legacyPublicSimpleBoreRetainsFixedStandardAtmosphereDiagnostic() {
        val bore = VectorBallisticsEngine.solveBoreVector(ZeroParameters(zeroDistanceMeters = 300f, sightHeightMeters = .0381f), 800f, DragModel.G1, .5f)
        compare("legacy SIMPLE bore rad", bore.elevationRad.toDouble(), 0.002828136182278062, .000003)
        assertEquals(0f, bore.azimuthRad, 0f)
    }
    @Test fun publicSolverRejectsNonfiniteZeroTemperature() {
        for (value in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) { publicSolve(ZeroConditions(300f, value, 1013.25f)) }
        }
    }
    @Test fun publicSolverRejectsNonfiniteZeroPressure() {
        for (value in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) { publicSolve(ZeroConditions(300f, 15f, value)) }
        }
    }
    @Test fun zero_standardInternalBoreAndActualForwardZeroCrossingMatchSupportedContext() {
        val zero = ZeroConditions(300f, 15.0f, 1013.25f)
        val bore = VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(zero.toZeroParameters(.0381f), 800f, DragModel.G1, .5f)
        compare("represented dry bore rad", bore.elevationRad.toDouble(), 0.0028281323000706464, .000003)
        val live = SniperBallisticsSolver.computeAtmosphere(1013.25f, 15.0f, 0f)
        val crossing = publicSolve(zero, distance = 300f, live = live)
        // Live rotation differs from the no-rotation zero ODE; this is a bounded crossing check.
        assertTrue(abs(-crossing.linearDropCm.toDouble() / 100.0) <= .0005)
    }
    @Test fun zero_low_pressureInternalBoreAndActualForwardZeroCrossingMatchSupportedContext() {
        val zero = ZeroConditions(300f, 15.0f, 650.0f)
        val bore = VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(zero.toZeroParameters(.0381f), 800f, DragModel.G1, .5f)
        compare("represented dry bore rad", bore.elevationRad.toDouble(), 0.0026699144112115247, .000003)
        val live = SniperBallisticsSolver.computeAtmosphere(650.0f, 15.0f, 0f)
        val crossing = publicSolve(zero, distance = 300f, live = live)
        // Live rotation differs from the no-rotation zero ODE; this is a bounded crossing check.
        assertTrue(abs(-crossing.linearDropCm.toDouble() / 100.0) <= .0005)
    }
    @Test fun zero_hotInternalBoreAndActualForwardZeroCrossingMatchSupportedContext() {
        val zero = ZeroConditions(300f, 40.0f, 1013.25f)
        val bore = VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(zero.toZeroParameters(.0381f), 800f, DragModel.G1, .5f)
        compare("represented dry bore rad", bore.elevationRad.toDouble(), 0.002799108186427751, .000003)
        val live = SniperBallisticsSolver.computeAtmosphere(1013.25f, 40.0f, 0f)
        val crossing = publicSolve(zero, distance = 300f, live = live)
        // Live rotation differs from the no-rotation zero ODE; this is a bounded crossing check.
        assertTrue(abs(-crossing.linearDropCm.toDouble() / 100.0) <= .0005)
    }
    @Test fun internalDryZeroRejectsNonfiniteTemperatureAndPressureBeforeClamping() {
        for (value in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) {
                VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(ZeroParameters(zeroTemperatureCelsius = value), 800f, DragModel.G1, .5f)
            }
            assertThrows(IllegalArgumentException::class.java) {
                VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(ZeroParameters(zeroStationPressureHpa = value), 800f, DragModel.G1, .5f)
            }
        }
    }
    @Test fun internalDryZeroPreservesFiniteSupportedInputGuards() {
        for (value in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) {
                VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(ZeroParameters(), value, DragModel.G1, .5f)
            }
            assertThrows(IllegalArgumentException::class.java) {
                VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(ZeroParameters(), 800f, DragModel.G1, value)
            }
            assertThrows(IllegalArgumentException::class.java) {
                VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(ZeroParameters(zeroDistanceMeters = value), 800f, DragModel.G1, .5f)
            }
        }
        for (value in listOf(-1f, Float.NaN, Float.POSITIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) {
                VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(ZeroParameters(sightHeightMeters = value), 800f, DragModel.G1, .5f)
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(ZeroParameters(zeroDistanceMeters = 3000.01f), 800f, DragModel.G1, .5f)
        }
        assertThrows(IllegalArgumentException::class.java) {
            VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(ZeroParameters(level = ZeroingLevel.COMPLEX), 800f, DragModel.G1, .5f)
        }
    }
    @Test fun finiteDryZeroAtmosphereBoundsKeepExistingClampPolicy() {
        fun bore(t: Float, p: Float) = VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(
            ZeroParameters(zeroDistanceMeters = 300f, zeroTemperatureCelsius = t, zeroStationPressureHpa = p), 800f, DragModel.G1, .5f).elevationRad
        assertEquals(bore(-50f, 300f), bore(-100f, 0f), 0f)
        assertEquals(bore(-50f, 300f), bore(-100f, -1f), 0f)
        assertEquals(bore(60f, 1200f), bore(100f, 2000f), 0f)
    }
}
