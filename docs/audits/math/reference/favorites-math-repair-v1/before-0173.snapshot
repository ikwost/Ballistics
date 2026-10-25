package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.*
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Input-contract comparison against the existing raw overload, not a field accuracy benchmark. */
class SniperProfileTwistHandoffTest {
    private val zero = ZeroConditions(zeroDistanceMeters = 100f, temperatureCelsius = 15f, stationPressureHpa = 1013.25f)
    private val atmosphere = AtmosphericConditions.standardSeaLevel()
    private val target = SniperTargetInput(distanceMeters = 500f, lookAngleDegrees = 0f,
        cantAngleDegrees = 0f, targetSpeedMps = 0f, targetHeadingDegrees = 90f,
        azimuthHeadingDegrees = 0f, latitudeDegrees = 0f)
    private val wind = WindBracket(speedAverageMps = 5f, speedGustMps = 6f, directionClockHour = 3f)
    private val profile = ShootingProfile(
        id = "twist-contract", title = "308 contract", distanceYards = 100f,
        caliberName = "CAL_308_WIN", unitSymbol = "INCHES", turretIncrementName = "MIL_TENTH",
        rifleName = "Reference", bulletGrain = "175", velocityFps = "2600",
        gunTypeName = "BOLT_ACTION", dragModelName = "G7", ballisticCoefficient = 0.243f,
        barrelTwistInches = 10f, bulletLengthInches = 1.25f, timestampEpochMillis = 0L
    )

    private suspend fun raw(useCase: CalculateSniperSolutionUseCase, right: Boolean = true, selectedWind: WindBracket = wind) = useCase(
        dragModel = DragModel.G7, ballisticCoefficient = 0.243f, bulletWeightGrains = 175f,
        calibratedMuzzleVelocityMps = UnitConverterUtil.fpsToMps(2600f),
        powderTempSensitivityFpsPerF = 0f, totalSightHeightInches = 1.5f,
        zeroConditions = zero, currentAtmosphere = atmosphere, targetInput = target,
        windBracket = selectedWind, barrelTwistInches = 10f, bulletLengthInches = 1.25f,
        caliberDiameterInches = 0.308f, twistDirectionRight = right
    )

    @Test fun leftHandProfileMatchesExplicitRawLeftHandSolution() = runTest {
        val useCase = CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler))
        val right = raw(useCase)
        val left = raw(useCase, false)
        println("PREDECLARED_RAW_RH=$right")
        println("PREDECLARED_RAW_LH=$left")
        assertTrue(right.gyroscopicStabilityFactorSg.isFinite())
        assertTrue(kotlin.math.abs(right.spinDriftMil) > 1e-6f && kotlin.math.abs(right.aerodynamicJumpMil) > 1e-6f)
        assertEquals(-right.spinDriftMil, left.spinDriftMil, 0f)
        assertEquals(-right.aerodynamicJumpMil, left.aerodynamicJumpMil, 0f)
        assertEquals(right.flightTimeSeconds, left.flightTimeSeconds, 0f)
        assertEquals(right.remainingVelocityMps, left.remainingVelocityMps, 0f)
        assertEquals(right.kineticEnergyJoules, left.kineticEnergyJoules, 0f)
        assertEquals(right.gyroscopicStabilityFactorSg, left.gyroscopicStabilityFactorSg, 0f)
        assertEquals(right, left.copy(
            elevationMil = right.elevationMil, elevationMoa = right.elevationMoa,
            dialClicksElevation = right.dialClicksElevation,
            windageMilAvg = right.windageMilAvg, windageMoaAvg = right.windageMoaAvg,
            dialClicksWindageAvg = right.dialClicksWindageAvg,
            windageMilGust = right.windageMilGust, windageMoaGust = right.windageMoaGust,
            dialClicksWindageGust = right.dialClicksWindageGust,
            spinDriftMil = right.spinDriftMil, aerodynamicJumpMil = right.aerodynamicJumpMil,
            dialDirectionElevation = right.dialDirectionElevation,
            dialDirectionWindage = right.dialDirectionWindage
        ))
        assertEquals(left, useCase(profile.copy(twistDirectionName = "LEFT_HAND"), zero, atmosphere, target, wind))
    }

    @Test fun calmAndOppositeCrosswindRetainHandednessContract() = runTest {
        val useCase = CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler))
        for (selectedWind in listOf(wind.copy(speedAverageMps = 0f, speedGustMps = 0f), wind.copy(directionClockHour = 9f))) {
            val right = raw(useCase, true, selectedWind)
            val left = raw(useCase, false, selectedWind)
            assertTrue(kotlin.math.abs(right.spinDriftMil) > 1e-6f)
            assertEquals(-right.spinDriftMil, left.spinDriftMil, 0f)
            assertEquals(-right.aerodynamicJumpMil, left.aerodynamicJumpMil, 0f)
            if (selectedWind.speedAverageMps == 0f) assertEquals(0f, right.aerodynamicJumpMil, 0f)
            else assertTrue(right.aerodynamicJumpMil < -1e-6f)
            assertEquals(left, useCase(profile.copy(twistDirectionName = "LEFT_HAND"), zero, atmosphere, target, selectedWind))
        }
    }

    @Test fun rightHandAndUnknownNamesRetainRawDefaultSolution() = runTest {
        val useCase = CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler))
        val expected = raw(useCase)
        for (name in listOf("RIGHT_HAND", "unknown", "")) {
            assertEquals(name, expected, useCase(profile.copy(twistDirectionName = name), zero, atmosphere, target, wind))
        }
    }

    @Test fun typedLeftHandAliasesReachRawLeftHandSolution() = runTest {
        val useCase = CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler))
        val expected = raw(useCase, false)
        for (name in listOf("LH", " left_hand ", "customLEFT")) {
            assertEquals(name, expected, useCase(profile.copy(twistDirectionName = name), zero, atmosphere, target, wind))
        }
    }

    @Test fun nullProfileRetainsExistingRawRightHandDefaults() = runTest {
        val useCase = CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler))
        val expected = useCase(
            dragModel = DragModel.G1, ballisticCoefficient = 0.243f, bulletWeightGrains = 62f,
            calibratedMuzzleVelocityMps = UnitConverterUtil.fpsToMps(3100f),
            powderTempSensitivityFpsPerF = 0f, totalSightHeightInches = 1.5f,
            zeroConditions = zero, currentAtmosphere = atmosphere, targetInput = target,
            windBracket = wind, caliberDiameterInches = CaliberPreset.fromValue("").diameterInches
        )
        assertEquals(expected, useCase(null, zero, atmosphere, target, wind))
    }
}
