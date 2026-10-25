package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Preregistered S2 conditional model conformance, independent DOP853 STRICT v2.
 * DERIVED fixture retains all 21 cases; its source pointers and raw pins live in
 * the resource. Six engine channels and five public channels have fixed bounds.
 * Air-relative speed is diagnostic ONLY. Physical z is never angular windage.
 * Forwarding equality is transport evidence, not independent numerical evidence.
 * This does not validate empirical spin/AJ, field accuracy, WEZ or gust policy.
 */
class SniperWindAcceptanceTest {
    private val bounds = linkedMapOf(
        "drop_m" to (0.002 to 2e-5),
        "speed_mps" to (0.02 to 2e-5),
        "time_s" to (0.00002 to 1e-5),
        "mach" to (0.0001 to 2e-5),
        "energy_j" to (0.15 to 4e-5),
        "lateral_m" to (0.002 to 2e-5)
    )

    @Test
    fun allStrictWindCasesAgainstFrozenBoundsAndExplicitForwarding() = runTest {
        val bytes = requireNotNull(javaClass.getResourceAsStream(
            "/wez-wind-reference-convergence-v2-strict-derived.json"
        )).use { it.readBytes() }
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02X".format(it.toInt() and 255) }
        println("S2 resource_sha256=$sha")
        require(sha == "8434233630CAB71EEDBFE99E6A03E24182176926A47EF3D98B337FDF989FA155")
        val fixture = Json.parseToJsonElement(bytes.toString(Charsets.UTF_8)).jsonObject
        val rows = fixture.getValue("cases").jsonArray.map { it.jsonObject }
        val names = listOf(100, 800, 1000).flatMap { r ->
            listOf("r${r}_calm_control") + listOf("4.47", "30").flatMap { u ->
                listOf(0, 3, 9).map { c -> "r${r}_u${u}_clock$c" }
            }
        }
        require(rows.map { it.getValue("name").jsonPrimitive.content } == names)
        require(names.size == 21 && names.distinct().size == 21)
        val strict = fixture.getValue("strict").jsonObject
        require(strict.getValue("zero_status").jsonPrimitive.content == "PASS")
        require(strict.getValue("mode").jsonPrimitive.content == "strict")
        val physical = fixture.getValue("physical_contract").jsonObject
        val fixtureBounds = physical.getValue("future_S2_engineering_application_bounds").jsonObject
        require(fixtureBounds.keys == bounds.keys + "rule")
        bounds.forEach { (channel, b) ->
            require(fixtureBounds.getValue(channel).jsonArray.map { it.jsonPrimitive.double } == listOf(b.first, b.second))
        }
        println("S2 exact21names=${names.joinToString()}; air_relative_speed_mps=DIAGNOSTIC_ONLY")
        val failures = mutableListOf<String>()
        val useCase = CalculateSniperSolutionUseCase(StandardTestDispatcher(testScheduler))
        rows.forEachIndexed { index, row ->
            val name = names[index]
            val range = listOf(100.0, 800.0, 1000.0)[index / 7]
            val position = index % 7
            require(row.number("range_m") == range)
            require(row.getValue("status").jsonPrimitive.content == "RANGE_REACHED")
            require(row.number("wind_speed_mps") == when (position) { 0 -> 0.0; in 1..3 -> 4.47; else -> 30.0 })
            require(if (position == 0) row.getValue("clock") == JsonNull else
                row.number("clock") == listOf(0.0, 3.0, 9.0)[(position - 1) % 3])
            // Failures are collected: every row/channel is printed before aggregate assertion.
            try {
                val actual = integrate(row, physical)
                actual.forEach { (channel, value) ->
                    report("vector", name, channel, value, row.number(channel), failures)
                }
            } catch (e: Exception) {
                failures += "vector/$name ${e.javaClass.name}: ${e.message}"
                println("vector/$name ERROR ${e.javaClass.name}: ${e.message}")
                (bounds.keys + "air_relative_speed_mps").forEach { channel ->
                    report("vector", name, channel, Double.NaN, row.number(channel), failures)
                }
            }
            try {
                val input = PublicInput(row)
                val direct = input.direct()
                publicChannels(direct).forEach { (channel, value) ->
                    report("public", name, channel, value, row.number(channel), failures)
                }
                try {
                    val forwarded = input.forward(useCase)
                    val equal = direct == forwarded
                    println("transport/$name full_solution_equal=$equal (transport-only)")
                    if (!equal) failures += "transport/$name direct=$direct forwarded=$forwarded"
                } catch (e: Exception) {
                    failures += "transport/$name ${e.javaClass.name}: ${e.message}"
                    println("transport/$name ERROR ${e.javaClass.name}: ${e.message} (transport-only)")
                }
            } catch (e: Exception) {
                failures += "public_or_transport/$name ${e.javaClass.name}: ${e.message}"
                println("public_or_transport/$name ERROR ${e.javaClass.name}: ${e.message}")
                (bounds.keys - "lateral_m").forEach { channel ->
                    report("public", name, channel, Double.NaN, row.number(channel), failures)
                }
            }
            println("S2 row_complete=$name")
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    private fun report(path: String, name: String, channel: String, actual: Double,
                       expected: Double, failures: MutableList<String>) {
        val error = actual - expected
        val bound = bounds[channel]
        val tolerance = bound?.let { max(it.first, it.second * abs(expected)) }
        val pass = actual.isFinite() && expected.isFinite() &&
            (tolerance == null || abs(error) <= tolerance)
        val status = if (tolerance == null) "DIAGNOSTIC_ONLY" else if (pass) "PASS" else "FAIL"
        println("$path/$name/$channel expected=$expected actual=$actual signed_error=$error absolute_error=${abs(error)} tolerance=$tolerance status=$status")
        if (tolerance != null && !pass) failures += "$path/$name/$channel FAIL"
    }

    private fun integrate(row: JsonObject, physical: JsonObject): Map<String, Double> {
        val context = row.getValue("integration").jsonObject
        val wind = context.vector("wind_xyz_mps")
        val omega = context.vector("omega_xyz_rad_s")
        val initial = row.vector("initial_state")
        require(initial.size == 6 && initial.all { it.isFinite() })
        val buffer = Rk4TrajectoryBuffer().apply {
            reset(initial[0], initial[1], initial[2], initial[3], initial[4], initial[5])
        }
        val mass = physical.number("mass_grains") *
            physical.getValue("constants").jsonObject.number("kg_per_grain")
        val range = row.number("range_m")
        require(context.number("range_m") == range)
        val dt = 0.0005 // Frozen before execution; linear terminal interpolation in all six states.
        var time = 0.0
        repeat(20_000) {
            val previous = buffer.state.copyOf()
            VectorBallisticsEngine.stepRk4(
                buf = buffer, dt = dt,
                windX = wind[0], windY = wind[1], windZ = wind[2],
                rho = context.number("rho_kg_m3"), speedOfSound = context.number("sound_mps"),
                dragModel = DragModel.G1, bc = physical.number("bc"), cdfMultiplier = 1.0,
                // G1 branch uses BC and ignores area; no inferred physical area.
                bulletMassKg = mass, bulletAreaM2 = 0.0,
                omegaX = omega[0], omegaY = omega[1], omegaZ = omega[2],
                lookAngleRad = 0.0, dsfMultiplier = 1.0
            )
            val state = buffer.state
            require(state.all { it.isFinite() } && state[0] > previous[0] && state[3] > 0.0) {
                "nonfinite/nonforward engine state at $time"
            }
            if (state[0] >= range) {
                val fraction = (range - previous[0]) / (state[0] - previous[0])
                require(fraction in 0.0..1.0)
                val terminal = DoubleArray(6) { j -> previous[j] + fraction * (state[j] - previous[j]) }
                val ground = norm(terminal[3], terminal[4], terminal[5])
                val air = norm(terminal[3] - wind[0], terminal[4] - wind[1], terminal[5] - wind[2])
                return linkedMapOf("drop_m" to terminal[1], "lateral_m" to terminal[2],
                    "speed_mps" to ground, "air_relative_speed_mps" to air,
                    "time_s" to time + fraction * dt, "mach" to air / context.number("sound_mps"),
                    "energy_j" to 0.5 * mass * ground * ground)
            }
            time += dt
        }
        error("range not reached within fixed 10-second/20000-step horizon")
    }

    private class PublicInput(row: JsonObject) {
        val zero = ZeroConditions(100f, 15f, 1013.25f)
        val atmosphere = SniperBallisticsSolver.computeAtmosphere(1013.25f, 15f, 50f)
        val target = SniperTargetInput(distanceMeters = row.number("range_m").toFloat(),
            lookAngleDegrees = 0f, cantAngleDegrees = 0f, targetSpeedMps = 0f,
            targetHeadingDegrees = 90f, azimuthHeadingDegrees = 0f, latitudeDegrees = 0f)
        // Null clock in the literal calm oracle is preserved there; explicit app input is 0.
        val clock = if (row.getValue("clock") == JsonNull) 0f else row.number("clock").toFloat()
        val wind = WindBracket(speedAverageMps = row.number("wind_speed_mps").toFloat(),
            speedGustMps = row.number("wind_speed_mps").toFloat(),
            directionClockHour = clock, directionDegrees = clock * 30f)

        fun direct() = SniperBallisticsSolver.solve(
            dragModel = DragModel.G1, ballisticCoefficient = 0.5f, bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f, powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f, zeroConditions = zero, currentAtmosphere = atmosphere,
            targetInput = target, windBracket = wind, turretClickValueMil = 0.10f,
            trueClickValueRatio = 1f, barrelTwistInches = null, bulletLengthInches = null,
            caliberDiameterInches = 0.308f, twistDirectionRight = true, turretIncrement = TurretIncrement.MIL_TENTH)

        suspend fun forward(useCase: CalculateSniperSolutionUseCase) = useCase(
            dragModel = DragModel.G1, ballisticCoefficient = 0.5f, bulletWeightGrains = 168f,
            calibratedMuzzleVelocityMps = 800f, powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f, zeroConditions = zero, currentAtmosphere = atmosphere,
            targetInput = target, windBracket = wind, turretClickValueMil = 0.10f,
            trueClickValueRatio = 1f, barrelTwistInches = null, bulletLengthInches = null,
            caliberDiameterInches = 0.308f, twistDirectionRight = true, turretIncrement = TurretIncrement.MIL_TENTH)
    }

    private fun publicChannels(s: SniperFiringSolution) = linkedMapOf(
        "drop_m" to -s.linearDropCm.toDouble() / 100.0,
        "speed_mps" to s.remainingVelocityMps.toDouble(), "time_s" to s.flightTimeSeconds.toDouble(),
        "mach" to s.remainingVelocityMach.toDouble(), "energy_j" to s.kineticEnergyJoules.toDouble())

    private fun norm(x: Double, y: Double, z: Double) = sqrt(x * x + y * y + z * z)
}

private fun JsonObject.number(key: String) = getValue(key).jsonPrimitive.double.also { require(it.isFinite()) }
private fun JsonObject.vector(key: String) = getValue(key).jsonArray.map { it.jsonPrimitive.double }.toDoubleArray()
