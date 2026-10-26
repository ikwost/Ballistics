package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.HorizontalDirection
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.TransonicState
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.VerticalDirection
import com.eli.ballisticspec.core.model.WezUncertainties
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SniperBallisticsSolverTest {

    @Test
    fun `wind from cardinal clock directions maps to physical air velocity`() {
        val expected = listOf(
            Triple(12f, -10f, 0f),
            Triple(3f, 0f, -10f),
            Triple(6f, 10f, 0f),
            Triple(9f, 0f, 10f)
        )
        for ((clockHour, expectedX, expectedZ) in expected) {
            val wind = SniperBallisticsSolver.clockWindComponents(10f, clockHour)
            assertEquals("x wind at $clockHour o'clock", expectedX, wind.airVelocityXMps, 0.000002f)
            assertEquals("z wind at $clockHour o'clock", expectedZ, wind.airVelocityZMps, 0.000002f)
            assertEquals(-wind.crosswindMps, wind.airVelocityZMps, 0f)
        }
    }

    @Test(timeout = 3000)
    fun `nonfinite and nonpositive sniper ranges fail and a later valid range recovers`() {
        fun atRange(distanceMeters: Float) = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.5f,
            bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = distanceMeters),
            windBracket = WindBracket(speedAverageMps = 0f, speedGustMps = 0f)
        )

        for (invalid in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            try {
                atRange(invalid)
                fail("Range $invalid must fail explicitly")
            } catch (_: IllegalArgumentException) {
            }
        }
        assertTrue(atRange(800f).flightTimeSeconds > 0f)
    }

    @Test(timeout = 3000)
    fun `unreached sniper range fails instead of labeling the terminal state as the target`() {
        try {
            SniperBallisticsSolver.solve(
                dragModel = DragModel.G1,
                ballisticCoefficient = 0.5f,
                bulletWeightGrains = 168f,
                calibratedMuzzleVelocityMps = 800f,
                powderTempSensitivityFpsPerF = 0f,
                totalSightHeightInches = 1.5f,
                zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
                currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
                targetInput = SniperTargetInput(distanceMeters = 100_000f),
                windBracket = WindBracket()
            )
            fail("Unreached range must not have a firing solution")
        } catch (_: IllegalStateException) {
        }
    }

    @Test
    fun `vertical Coriolis is included once in the integrated elevation`() {
        val range = 1000f
        val solution = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.5f,
            bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(
                distanceMeters = range,
                latitudeDegrees = 0f,
                azimuthHeadingDegrees = 90f
            ),
            windBracket = WindBracket(speedAverageMps = 0f, speedGustMps = 0f)
        )
        assertTrue("Eastward Eotvos diagnostic should be nonzero", solution.eotvosVerticalMil > 0.001f)
        val integratedHoldMil = kotlin.math.atan2(
            solution.linearDropCm.toDouble() / 100.0,
            range.toDouble()
        ) * 1000.0
        assertEquals(integratedHoldMil, solution.elevationMil.toDouble(), 0.0001)
    }

    @Test
    fun `getDragCoefficient returns accurate values for G1 and G7 across Mach transitions`() {
        val cdG1Subsonic = SniperBallisticsSolver.getDragCoefficient(0.5f, DragModel.G1)
        val cdG1Transonic = SniperBallisticsSolver.getDragCoefficient(1.05f, DragModel.G1)
        val cdG1Supersonic = SniperBallisticsSolver.getDragCoefficient(2.0f, DragModel.G1)

        assertEquals(0.2032f, cdG1Subsonic, 5e-7f)
        assertEquals(0.5427f, cdG1Transonic, 5e-7f)
        assertEquals(0.5934f, cdG1Supersonic, 5e-7f)

        val cdG7Subsonic = SniperBallisticsSolver.getDragCoefficient(0.5f, DragModel.G7)
        val cdG7Transonic = SniperBallisticsSolver.getDragCoefficient(1.05f, DragModel.G7)

        assertTrue("G7 boat-tail projectile should have significantly lower drag than G1", cdG7Subsonic < cdG1Subsonic)
        assertTrue("G7 transonic drag peaks above subsonic", cdG7Transonic > cdG7Subsonic)
    }

    @Test
    fun `computeAtmosphere calculates correct air density and speed of sound at standard sea level`() {
        val standard = SniperBallisticsSolver.computeAtmosphere(
            stationPressureHpa = 1013.25f,
            temperatureCelsius = 15.0f,
            relativeHumidityPercent = 50.0f
        )

        assertEquals(1013.25f, standard.stationPressureHpa, 0.1f)
        assertEquals(15.0f, standard.temperatureCelsius, 0.1f)
        assertEquals(340.3f, standard.speedOfSoundMps, 1.0f)
        assertEquals(0.0f, standard.densityAltitudeMeters, 50.0f) // Close to sea level (~33m with 50% moist air)
    }

    @Test
    fun `computeAtmosphere at high altitude low pressure calculates positive density altitude`() {
        val mountain = SniperBallisticsSolver.computeAtmosphere(
            stationPressureHpa = 850.0f,
            temperatureCelsius = 10.0f,
            relativeHumidityPercent = 30.0f
        )

        assertTrue("Lower station pressure should result in positive density altitude", mountain.densityAltitudeMeters > 1000f)
    }

    @Test
    fun `solve computes realistic 3DOF firing solution for 308 Win at 500m`() {
        val solution = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.245f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 790f, // ~2590 fps
            powderTempSensitivityFpsPerF = 1.0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f, temperatureCelsius = 15f, stationPressureHpa = 1013.25f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 500f),
            windBracket = WindBracket(speedAverageMps = 4.47f, speedGustMps = 6.70f, directionClockHour = 3.0f), // 3 o'clock 90 deg crosswind
            turretClickValueMil = 0.10f,
            trueClickValueRatio = 1.000f
        )

        assertNotNull(solution)
        assertTrue("Elevation MIL at 500m should be positive (bullet drops)", solution.elevationMil > 2.0f)
        assertTrue("Elevation dial clicks should be positive", solution.dialClicksElevation > 20)
        assertTrue("Linear drop in cm should be positive", solution.linearDropCm > 100f)

        // 3 o'clock wind blows bullet to the LEFT -> windage correction is positive (holding into wind)
        assertTrue("Windage correction for 3 o'clock wind should be positive: got ${solution.windageMilAvg}", solution.windageMilAvg > 0.0f)
        assertTrue("Windage gust correction should be greater than average", solution.windageMilGust > solution.windageMilAvg)

        // Supersonic / Transonic check
        assertTrue("Bullet at 500m for 308 Win should still be supersonic or entering transonic", solution.transonicState in listOf(TransonicState.SUPERSONIC, TransonicState.TRANSONIC))
    }

    @Test
    fun `solve accounts for rifle cant angle error`() {
        val baseline = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.300f,
            bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 600f, cantAngleDegrees = 0.0f),
            windBracket = WindBracket(speedAverageMps = 0f, speedGustMps = 0f) // No wind
        )

        val canted = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.300f,
            bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 600f, cantAngleDegrees = 5.0f), // 5 deg right cant
            windBracket = WindBracket(speedAverageMps = 0f, speedGustMps = 0f)
        )

        assertEquals(0.0f, baseline.cantErrorWindageMil, 0.01f)
        assertTrue("5 deg rifle cant should induce a lateral windage shift", canted.cantErrorWindageMil > 0.1f)
    }

    @Test
    fun `solve applies True Click Value turret calibration scaling`() {
        // Scope with 2% mechanical under-travel (0.98 ratio)
        val normalClicks = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.400f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 500f),
            windBracket = WindBracket(),
            turretClickValueMil = 0.10f,
            trueClickValueRatio = 1.000f
        ).dialClicksElevation

        val calibratedClicks = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.400f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 500f),
            windBracket = WindBracket(),
            turretClickValueMil = 0.10f,
            trueClickValueRatio = 0.950f // 5% under-travel requires more clicks
        ).dialClicksElevation

        assertTrue("Under-tracking optic requires more dialed clicks", calibratedClicks > normalClicks)
    }

    @Test
    fun `calculateGyroscopicStabilitySg calculates realistic stability factor across barrel twist rates`() {
        val sgFastTwist = SniperBallisticsSolver.calculateGyroscopicStabilitySg(
            bulletWeightGrains = 175f,
            caliberDiameterInches = 0.308f,
            barrelTwistInches = 8.0f, // 1:8" fast twist
            bulletLengthInches = 1.24f,
            muzzleVelocityFps = 2650f
        )

        val sgSlowTwist = SniperBallisticsSolver.calculateGyroscopicStabilitySg(
            bulletWeightGrains = 175f,
            caliberDiameterInches = 0.308f,
            barrelTwistInches = 12.0f, // 1:12" slower twist
            bulletLengthInches = 1.24f,
            muzzleVelocityFps = 2650f
        )

        assertTrue("Faster barrel twist produces higher gyroscopic stability factor", sgFastTwist > sgSlowTwist)
        assertTrue("Standard 1:8 twist should produce stable bullet (>1.5 Sg)", sgFastTwist > 1.5f)
    }

    @Test
    fun `calculateSpinDriftMil deflects right for right-hand twist barrels`() {
        val driftAt500m = SniperBallisticsSolver.calculateSpinDriftMil(
            sg = 1.6f,
            flightTimeSeconds = 0.72f,
            twistDirectionRight = true,
            targetDistanceMeters = 500f
        )

        val driftAt1000m = SniperBallisticsSolver.calculateSpinDriftMil(
            sg = 1.6f,
            flightTimeSeconds = 1.75f,
            twistDirectionRight = true,
            targetDistanceMeters = 1000f
        )

        assertTrue("Right-hand twist bullet must drift right (positive spin drift)", driftAt500m > 0f)
        assertTrue("Spin drift angle increases over extreme long distance", driftAt1000m > driftAt500m)
    }

    @Test
    fun `calculateCoriolisAndEotvosMil calculates directional hemisphere and azimuth shifts`() {
        // Northern Hemisphere (lat +40) vs Southern Hemisphere (lat -40)
        val (northCoriolis, _) = SniperBallisticsSolver.calculateCoriolisAndEotvosMil(
            latitudeDeg = 40.0f,
            azimuthDeg = 0.0f, // Firing North
            flightTimeSeconds = 1.5f,
            avgVelocityMps = 650f,
            targetDistanceMeters = 1000f
        )

        val (southCoriolis, _) = SniperBallisticsSolver.calculateCoriolisAndEotvosMil(
            latitudeDeg = -40.0f,
            azimuthDeg = 0.0f, // Firing North
            flightTimeSeconds = 1.5f,
            avgVelocityMps = 650f,
            targetDistanceMeters = 1000f
        )

        assertTrue("Northern hemisphere horizontal Coriolis drift is positive (right)", northCoriolis > 0f)
        assertTrue("Southern hemisphere horizontal Coriolis drift is negative (left)", southCoriolis < 0f)

        // Firing East (azimuth 90) vs Firing West (azimuth 270) Eotvos lift
        val (_, eastEotvos) = SniperBallisticsSolver.calculateCoriolisAndEotvosMil(
            latitudeDeg = 32.0f,
            azimuthDeg = 90.0f, // East
            flightTimeSeconds = 1.5f,
            avgVelocityMps = 650f,
            targetDistanceMeters = 1000f
        )

        val (_, westEotvos) = SniperBallisticsSolver.calculateCoriolisAndEotvosMil(
            latitudeDeg = 32.0f,
            azimuthDeg = 270.0f, // West
            flightTimeSeconds = 1.5f,
            avgVelocityMps = 650f,
            targetDistanceMeters = 1000f
        )

        assertTrue("Firing East produces positive Eotvos vertical lift (impacts high)", eastEotvos > 0f)
        assertTrue("Firing West produces negative Eotvos vertical drop (impacts low)", westEotvos < 0f)
    }

    @Test
    fun `calculateMovingTargetLeadMil calculates proportional angular lead`() {
        // 5 m/s target at 90 deg crossing at 500m (flight time 0.70s)
        val leadMil = SniperBallisticsSolver.calculateMovingTargetLeadMil(
            targetSpeedMps = 5.0f,
            targetHeadingDeg = 90.0f,
            flightTimeSeconds = 0.70f,
            targetDistanceMeters = 500.0f
        )

        // Lead meters = 5 * 0.70 = 3.5m -> 3.5 / 500 * 1000 = 7.0 MIL
        assertEquals(7.0f, leadMil, 0.1f)
    }

    @Test
    fun `solve with MOA turret increment calculates quarter-MOA clicks and flags isMilOptic false`() {
        val solution = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.400f,
            bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 91.44f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 500f),
            windBracket = WindBracket(speedAverageMps = 8.0f, directionClockHour = 3.0f),
            turretIncrement = TurretIncrement.MOA_QUARTER
        )

        assertFalse("Optic should be flagged as MOA", solution.isMilOptic)
        assertEquals(TurretIncrement.MOA_QUARTER, solution.turretIncrement)
        assertTrue("Elevation in MOA should be positive", solution.elevationMoa > 5.0f)
        // 1 click = 0.25 MOA -> dialClicksElevation approx 4 * elevationMoa
        val expectedClicks = kotlin.math.round(solution.elevationMoa / 0.25f).toInt()
        assertEquals(expectedClicks, solution.dialClicksElevation)
        assertEquals(VerticalDirection.UP, solution.dialDirectionElevation)
        assertEquals(HorizontalDirection.RIGHT, solution.dialDirectionWindage)
    }

    @Test
    fun `solve decouples moving target lead from physical turret dial clicks`() {
        val staticTargetSolution = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.400f,
            bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 500f, targetSpeedMps = 0f),
            windBracket = WindBracket(speedAverageMps = 3.0f, directionClockHour = 3.0f)
        )

        val movingTargetSolution = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.400f,
            bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 500f, targetSpeedMps = 4.0f, targetHeadingDegrees = 90.0f),
            windBracket = WindBracket(speedAverageMps = 3.0f, directionClockHour = 3.0f)
        )

        // Physical turret dials must ONLY compensate for static wind + spin drift + Coriolis
        assertEquals("Turret windage clicks must NOT dial moving lead",
            staticTargetSolution.dialClicksWindageAvg,
            movingTargetSolution.dialClicksWindageAvg
        )

        // Moving lead must appear in the reticle holdover total
        assertTrue("Total reticle windage hold must include moving target lead",
            movingTargetSolution.windageMilAvg > staticTargetSolution.windageMilAvg
        )
        assertTrue("Moving lead MIL must be positive", movingTargetSolution.movingTargetLeadMil > 0.5f)
    }

    @Test
    fun `MonteCarloWezSimulator generates packed 2D dispersion impact coordinates`() {
        val nominalSolution = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1,
            ballisticCoefficient = 0.350f,
            bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 600f),
            windBracket = WindBracket(speedAverageMps = 3.0f, directionClockHour = 3.0f)
        )

        val targetDims = TargetDimensions.IPSC_A
        val uncertainties = WezUncertainties(
            muzzleVelocitySdFps = 12.0f,
            rangeErrorSdPercent = 1.5f,
            windSpeedSdMps = 1.0f,
            riflePrecisionMoa = 0.5f
        )

        val result = MonteCarloWezSimulator.simulate(
            nominalSolution = nominalSolution,
            targetDistanceMeters = 600f,
            targetDimensions = targetDims,
            uncertainties = uncertainties
        )

        assertNotNull(result)
        assertEquals(1000, result.totalRounds)
        assertEquals(2000, result.impactCoordinatesPacked.size) // 1000 (x, y) pairs
        assertTrue("Hits count should be positive", result.hitsCount > 0)
        assertTrue("Hit probability should be between 0 and 100", result.hitProbabilityPercent in 0f..100f)
        assertTrue("Danger space should be positive", result.dangerSpaceMeters > 0f)
    }
}
