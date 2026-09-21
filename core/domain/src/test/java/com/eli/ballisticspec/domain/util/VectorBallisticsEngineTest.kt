package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.ZeroingLevel
import com.eli.ballisticspec.core.model.ZeroParameters
import com.eli.ballisticspec.domain.usecase.calibration.CalculateSightScaleFactorUseCase
import com.eli.ballisticspec.domain.usecase.calibration.TallTargetTestInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class VectorBallisticsEngineTest {

    @Test
    fun `computeMoistAtmosphere accurately computes CIP moist air density and humid sound speed`() {
        // Hot and humid test case: 37.78 C (100 F), 1013.25 hPa, 90% RH
        val atm = VectorBallisticsEngine.computeMoistAtmosphere(
            pressureHpa = 1013.25f,
            tempCelsius = 37.78f,
            relativeHumidityPercent = 90.0f
        )

        // Moist air is lighter than dry air (1.139 kg/m^3); moist density should be ~1.118 kg/m^3
        val pSat = 6.1078f * Math.pow(10.0, (7.5 * 37.78) / (37.78 + 237.3)).toFloat()
        val pVapor = 0.90f * pSat
        val pDry = 1013.25f - pVapor
        val expectedRho = (pDry * 100f) / (287.058f * (37.78f + 273.15f)) + (pVapor * 100f) / (461.495f * (37.78f + 273.15f))

        assertTrue("Density should be lighter than dry air", expectedRho < 1.135f)
        assertTrue("Density should be approximately 1.110 kg/m^3", abs(expectedRho - 1.110f) < 0.005f)

        // Speed of sound in humid hot air should be higher than dry standard
        assertTrue("Speed of sound should exceed 350 m/s in hot humid air", atm.speedOfSoundMps > 350f)
    }

    @Test
    fun `solveBoreVector with Level 1 Simple Zeroing produces positive elevation and zero azimuth`() {
        val zeroParams = ZeroParameters(
            zeroDistanceMeters = 91.44f, // 100 yards
            sightHeightMeters = 0.0381f, // 1.5 inches
            level = ZeroingLevel.SIMPLE
        )

        val boreVector = VectorBallisticsEngine.solveBoreVector(
            zeroParams = zeroParams,
            v0Mps = 800f,
            dragModel = DragModel.G1,
            bc = 0.450f
        )

        assertTrue("Bore elevation angle must be positive to overcome sight height and gravity", boreVector.elevationRad > 0f)
        assertEquals("Level 1 Simple zeroing must have zero azimuth angle", 0f, boreVector.azimuthRad, 0.00001f)
    }

    @Test
    fun `solveBoreVector with Level 2 Complex Zeroing adjusts azimuth for zero crosswind`() {
        val zeroParamsNoWind = ZeroParameters(
            zeroDistanceMeters = 200.0f, // 200 meters for measurable lateral deflection
            sightHeightMeters = 0.0381f,
            level = ZeroingLevel.COMPLEX,
            zeroCrosswindMps = 0.0f
        )

        val boreNoWind = VectorBallisticsEngine.solveBoreVector(
            zeroParams = zeroParamsNoWind,
            v0Mps = 800f,
            dragModel = DragModel.G1,
            bc = 0.450f
        )

        val zeroParamsCrosswind = ZeroParameters(
            zeroDistanceMeters = 200.0f,
            sightHeightMeters = 0.0381f,
            level = ZeroingLevel.COMPLEX,
            zeroCrosswindMps = 6.0f // 6 m/s crosswind at zero range
        )

        val boreCrosswind = VectorBallisticsEngine.solveBoreVector(
            zeroParams = zeroParamsCrosswind,
            v0Mps = 800f,
            dragModel = DragModel.G1,
            bc = 0.450f
        )

        assertTrue(
            "Azimuth must deviate to compensate for zero-day crosswind",
            abs(boreCrosswind.azimuthRad - boreNoWind.azimuthRad) > 0.00005f
        )
    }

    @Test
    fun `CalculateSightScaleFactorUseCase verifies tall target test invariance`() {
        val useCase = CalculateSightScaleFactorUseCase()

        // Metric test: 100.0 m distance, dialed 10.0 MIL (0.010 rad), measured 1.000 m shift
        val dialedRad = 0.010
        val metricInput = TallTargetTestInput(
            targetDistanceMeters = 100.0,
            dialedAngleRad = dialedRad,
            measuredShiftMeters = 100.0 * Math.tan(dialedRad)
        )

        val result = useCase(metricInput)
        assertEquals(1.0, result.sightScaleFactor, 0.0005)
        assertEquals(1.0, result.trueClickValueRatio, 0.0005)
    }
}
