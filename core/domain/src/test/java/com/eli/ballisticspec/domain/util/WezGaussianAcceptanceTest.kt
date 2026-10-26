package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AimingMethod
import com.eli.ballisticspec.core.model.HorizontalDirection
import com.eli.ballisticspec.core.model.PrecisionInputBasis
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.TargetGeometryType
import com.eli.ballisticspec.core.model.TransonicState
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.VerticalDirection
import com.eli.ballisticspec.core.model.WezSimulationResult
import com.eli.ballisticspec.core.model.WezUncertainties
import java.security.MessageDigest
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Conditional Gaussian diagnostics from S1 manifest6832337A0C354016762F60771BC9142798DE6B029798270C549D7E9C3FF5B8E5,
 * protocol85458CEC13070CA15958F2E407E4B9CE11FB95FAB7FEDB8C8FDCC2651FD638CD.
 * The classloader fixture is immutable; only its Gaussian section supplies expectations.
 * Ideal IID Gaussian/Binomial conditioning does not calibrate ES divisors, the fixed
 * Java/Float population or empirical hit probability. No trajectory solver/use case runs.
 */
class WezGaussianAcceptanceTest {
    private data class Fixture(
        val name: String,
        val target: TargetDimensions,
        val lowerInclusive: Int,
        val upperInclusive: Int,
        val representedProbability: Double
    )

    private fun fixtures(): List<Fixture> {
        val bytes = checkNotNull(javaClass.getResourceAsStream("/wez/s1-fixtures.json")) {
            "Missing frozen Gaussian classpath fixture"
        }.use { it.readBytes() }
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(Locale.US, it.toInt() and 0xff) }.uppercase(Locale.US)
        assertEquals("F62B1AF66C83A26C21D891E96D656DD93805636E86488A4588377A5BEE16CA05", hash)
        assertEquals(49909, bytes.size)
        val gaussian = Json.parseToJsonElement(bytes.decodeToString()).jsonObject
            .getValue("gaussian_geometry").jsonObject
        val conditioning = gaussian.getValue("float32_conditioning").jsonObject
        assertEquals(1078020014, conditioning.getValue("precision").jsonObject.getValue("binary32_u32").jsonPrimitive.int)
        assertEquals(1078020014, conditioning.getValue("divisor").jsonObject.getValue("binary32_u32").jsonPrimitive.int)
        assertEquals(966296148, conditioning.getValue("conversion").jsonObject.getValue("binary32_u32").jsonPrimitive.int)
        assertEquals(1049947974, conditioning.getValue("sigma_m").jsonObject.getValue("binary32_u32").jsonPrimitive.int)
        val names = listOf("square_1sigma", "square_2sigma", "circle_1sigma", "circle_2sigma")
        val bits = listOf(1114158557, 1122547165, 1114158557, 1122547165)
        val lower = listOf(398, 870, 327, 816)
        val upper = listOf(534, 947, 461, 909)
        val probabilities = listOf(.46606492642707853, .9110697360846177, .39346932537356744, .8646647034525133)
        val cases = gaussian.getValue("cases").jsonArray
        assertEquals(4, cases.size)
        return cases.mapIndexed { index, element ->
            val case = element.jsonObject
            val name = case.getValue("name").jsonPrimitive.content
            val dimensionBits = case.getValue("dimension_cm_binary32_u32").jsonPrimitive.int
            val band = case.getValue("future_S2_inclusive_hit_band").jsonArray
            val probability = case.getValue("represented_probability").jsonPrimitive.double
            assertEquals(names[index], name)
            assertEquals(bits[index], dimensionBits)
            assertEquals(2, band.size)
            assertEquals(lower[index], band[0].jsonPrimitive.int)
            assertEquals(upper[index], band[1].jsonPrimitive.int)
            assertEquals(probabilities[index], probability, 0.0)
            val type = if (index < 2) TargetGeometryType.IPSC_A_ZONE else TargetGeometryType.CIRCULAR_GONG
            assertEquals(type.name, case.getValue("type").jsonPrimitive.content)
            val dimension = Float.fromBits(dimensionBits)
            Fixture(name, TargetDimensions(type = type, widthCm = dimension, heightCm = dimension,
                isCircular = index >= 2, aspectAngleDegrees = 0f, isHuntingVital = false),
                band[0].jsonPrimitive.int, band[1].jsonPrimitive.int, probability)
        }
    }

    // Deliberate mechanical-only stub, not a physically accepted firing trajectory.
    private val nominal = SniperFiringSolution(
        elevationMil = 0f, elevationMoa = 0f, dialClicksElevation = 0,
        linearDropCm = 0f, linearDropInches = 0f,
        windageMilAvg = 0f, windageMoaAvg = 0f, dialClicksWindageAvg = 0,
        windageMilGust = 0f, windageMoaGust = 0f, dialClicksWindageGust = 0,
        flightTimeSeconds = 0f, remainingVelocityMps = 800f, remainingVelocityFps = 2624.6719f,
        remainingVelocityMach = 2f, kineticEnergyJoules = 0f, kineticEnergyFtLbs = 0f,
        transonicState = TransonicState.SUPERSONIC,
        muzzleVelocityShiftFps = 0f, zeroShiftElevationMil = 0f,
        cantErrorElevationMil = 0f, cantErrorWindageMil = 0f,
        gyroscopicStabilityFactorSg = 2f, spinDriftMil = 0f, coriolisHorizontalMil = 0f,
        eotvosVerticalMil = 0f, aerodynamicJumpMil = 0f, movingTargetLeadMil = 0f,
        dialDirectionElevation = VerticalDirection.UP, dialDirectionWindage = HorizontalDirection.RIGHT, isMilOptic = true,
        turretIncrement = TurretIncrement.MIL_TENTH,
        maxOrdinateInches = 0f, maxOrdinateMeters = 0f, apexDistanceMeters = 0f, apexDistanceYards = 0f,
        angleFallDegrees = 0f, dangerSpaceMeters = 0f, dangerSpaceYards = 0f, trueAzimuthDegrees = 0f
    )
    private val mechanicalOnly = WezUncertainties(
        muzzleVelocitySdFps = 0f, rangeErrorSdPercent = 0f, windSpeedSdMps = 0f,
        windAngleSdDegrees = 0f, cantErrorSdDegrees = 0f, downrangeWindSdMps = 0f,
        ballisticCoefficientSdPercent = 0f, powderTempSdFahrenheit = 0f, stationPressureSdHpa = 0f,
        inclinationSdDegrees = 0f, azimuthSdDegrees = 0f,
        riflePrecisionMoa = 3.02f, precisionBasis = PrecisionInputBasis.EXTREME_SPREAD_5_SHOT,
        aimingMethod = AimingMethod.RETICLE_HOLD, targetAspectAngleDegrees = 0f, terrainClutterEnabled = false
    )

    private fun simulate(fixture: Fixture, seed: Int, uncertainties: WezUncertainties = mechanicalOnly): WezSimulationResult =
        MonteCarloWezSimulator.simulate(nominalSolution = nominal, targetDistanceMeters = 1000f,
            targetDimensions = fixture.target, uncertainties = uncertainties,
            nominalWindSpeedMps = 0f, randomSeed = seed.toLong())

    @Test fun all64FrozenShapeSeedDiagnosticsStayWithinTheirLiteralBands() {
        val failures = mutableListOf<String>()
        var observations = 0
        for (fixture in fixtures()) {
            for (seed in 0..15) {
                observations++
                try {
                    val result = simulate(fixture, seed)
                    val packedFinite = result.impactCoordinatesPacked.all { it.isFinite() }
                    val bandPass = result.hitsCount in fixture.lowerInclusive..fixture.upperInclusive
                    val valid = result.totalRounds == 1000 && result.hitsCount in 0..1000 &&
                        result.impactCoordinatesPacked.size == 2000 && packedFinite && bandPass
                    val row = buildJsonObject {
                        put("shape", fixture.name); put("seed", seed); put("hits", result.hitsCount)
                        put("n", result.totalRounds); put("lowerInclusive", fixture.lowerInclusive)
                        put("upperInclusive", fixture.upperInclusive); put("representedProbability", fixture.representedProbability)
                        put("packedSize", result.impactCoordinatesPacked.size); put("packedFinite", packedFinite)
                        put("withinBand", bandPass); put("valid", valid)
                    }
                    println("S2_GAUSSIAN $row")
                    if (!valid) failures += row.toString()
                } catch (error: Exception) {
                    val row = buildJsonObject {
                        put("shape", fixture.name); put("seed", seed)
                        put("exception", error.javaClass.name); put("message", error.message ?: "")
                        put("valid", false)
                    }
                    println("S2_GAUSSIAN $row")
                    failures += row.toString()
                }
            }
        }
        println("S2_GAUSSIAN_SUMMARY observations=$observations failures=${failures.size}")
        assertEquals(64, observations)
        assertTrue("Frozen Gaussian diagnostics failed after all64 observations:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test fun seedZeroRepeatsEveryPackedCoordinateExactlyForEachShape() {
        for (fixture in fixtures()) {
            val first = simulate(fixture, 0)
            val second = simulate(fixture, 0)
            assertEquals(1000, first.totalRounds)
            assertEquals(first.totalRounds, second.totalRounds)
            assertEquals(first.hitsCount, second.hitsCount)
            assertEquals(2000, first.impactCoordinatesPacked.size)
            assertTrue(first.impactCoordinatesPacked.all { it.isFinite() })
            assertTrue(second.impactCoordinatesPacked.all { it.isFinite() })
            assertArrayEquals(first.impactCoordinatesPacked, second.impactCoordinatesPacked, 0f)
            assertArrayEquals(first.impactCoordinatesPacked.map { it.toRawBits() }.toIntArray(),
                second.impactCoordinatesPacked.map { it.toRawBits() }.toIntArray())
            println("S2_REPEAT shape=${fixture.name} seed=0 n=${first.totalRounds} hits=${first.hitsCount} packed=2000 exact=true")
        }
    }

    @Test fun zeroMechanicalNoiseIsCenteredForAllFourShapes() {
        val zeroNoise = mechanicalOnly.copy(riflePrecisionMoa = 0f)
        for (fixture in fixtures()) {
            val result = simulate(fixture, 0, zeroNoise)
            assertEquals(1000, result.totalRounds)
            assertEquals(1000, result.hitsCount)
            assertEquals(2000, result.impactCoordinatesPacked.size)
            assertTrue(result.impactCoordinatesPacked.all { it.isFinite() && it == 0f })
            println("S2_ZERO shape=${fixture.name} seed=0 n=1000 hits=1000 packed=2000 allZero=true")
        }
    }
}
