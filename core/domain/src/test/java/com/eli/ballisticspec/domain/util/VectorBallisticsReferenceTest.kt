package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.ZeroParameters
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Independent numerical-model fixtures: docs/audits/math/reference/point_mass_fixture.json. */
class VectorBallisticsReferenceTest {
    @Test
    fun brlReferenceDragNodes() {
        assertEquals(0.4805f, VectorBallisticsEngine.getDragCoefficient(1f, DragModel.G1), 5e-7f)
        assertEquals(0.5934f, VectorBallisticsEngine.getDragCoefficient(2f, DragModel.G1), 5e-7f)
        assertEquals(0.3803f, VectorBallisticsEngine.getDragCoefficient(1f, DragModel.G7), 5e-7f)
        assertEquals(0.2980f, VectorBallisticsEngine.getDragCoefficient(2f, DragModel.G7), 5e-7f)
    }

    @Test
    fun standardDragUsesConventionalBallisticCoefficientArea() {
        val buffer = Rk4TrajectoryBuffer().also { it.reset(0.0, 0.0, 0.0, 680.58, 0.0, 0.0) }
        step(buffer, DragModel.G1, 0.5, 1.225, 340.29)
        // NASA drag + U.S. Army TR-3620 BC definition + JBM BRL G1 Cd at Mach 2.
        assertEquals(-376.1261855595, buffer.k1[3], 0.01)
    }

    @Test
    fun equatorialEastwardCoriolisAcceleratesUpward() {
        val omega = VectorBallisticsEngine.computeCoriolisOmega(0f, 90f, 0f)
        assertEquals(-VectorBallisticsEngine.EARTH_OMEGA, omega.z, 1e-10f)
        val buffer = Rk4TrajectoryBuffer().also { it.reset(0.0, 0.0, 0.0, 800.0, 0.0, 0.0) }
        step(buffer, DragModel.G1, 0.5, 0.0, 340.29, omega.z.toDouble())
        assertEquals(-9.6899761456, buffer.k1[4], 5e-7)
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonfiniteMachIsRejected() {
        VectorBallisticsEngine.getDragCoefficient(Float.NaN, DragModel.G1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonfiniteMuzzleVelocityCannotProduceAZeroAngle() {
        VectorBallisticsEngine.solveBoreVector(
            ZeroParameters(zeroDistanceMeters = 100f), Float.NaN, DragModel.G1, 0.5f
        )
    }

    @Test
    fun vectorIntegrationMatchesIndependentDop853RangeFixtures() {
        // Signed ordinate is negative below LOS. Same constant atmosphere and no wind/rotation.
        val cases = listOf(
            RefCase(DragModel.G1, 0.5, 800.0, 0.0011876185523131094, listOf(
                RefPoint(25.0, -0.013258981945051979, 784.9580496445257, 0.03154808926014057),
                RefPoint(100.0, 0.0, 740.8107312300837, 0.1299022371594216),
                RefPoint(300.0, -0.4921517549212803, 629.9722394680815, 0.4226987953561198),
                RefPoint(500.0, -1.9840418058048455, 529.6117558678147, 0.7690903025598195),
                RefPoint(1000.0, -13.299970030054105, 345.57954741364216, 1.9568425869705428),
                RefPoint(1500.0, -45.10226544303525, 273.89306441171243, 3.6116838631219026)
            )),
            RefCase(DragModel.G7, 0.25, 800.0, 0.0011878894128668673, listOf(
                RefPoint(100.0, 0.0, 740.4129491291893, 0.12993564332146768),
                RefPoint(500.0, -1.9887646225980582, 527.5595738523192, 0.7701841329715173),
                RefPoint(1500.0, -47.82074849577409, 267.2134514331879, 3.7244321843594257)
            )),
            RefCase(DragModel.G1, 0.3, 400.0, 0.0037497483438556985, listOf(
                RefPoint(100.0, 0.0, 350.3123353412339, 0.2679092969689251),
                RefPoint(300.0, -2.49857096334596, 293.16171331033814, 0.8981397328737248),
                RefPoint(500.0, -9.553372341726208, 260.23746972091726, 1.6248792345617078)
            ))
        )
        for (case in cases) {
            val solvedBore = VectorBallisticsEngine.solveBoreVector(
                ZeroParameters(zeroDistanceMeters = 100f, sightHeightMeters = 0.0381f),
                case.muzzle.toFloat(), case.model, case.bc.toFloat()
            )
            assertEquals("${case.model} solved bore", case.bore,
                solvedBore.elevationRad.toDouble(), 3e-6)
            val buffer = Rk4TrajectoryBuffer().also {
                it.reset(0.0, -0.0381, 0.0,
                    case.muzzle * cos(solvedBore.elevationRad.toDouble()),
                    case.muzzle * sin(solvedBore.elevationRad.toDouble()), 0.0)
            }
            var time = 0.0
            for (point in case.points) {
                while (buffer.state[0] < point.range && time < 12.0) {
                    val previous = buffer.state.copyOf()
                    val previousTime = time
                    step(buffer, case.model, case.bc, 1.225, 340.29)
                    time += 0.001
                    if (buffer.state[0] >= point.range) {
                        val fraction = (point.range - previous[0]) / (buffer.state[0] - previous[0])
                        val y = previous[1] + fraction * (buffer.state[1] - previous[1])
                        val vx = previous[3] + fraction * (buffer.state[3] - previous[3])
                        val vy = previous[4] + fraction * (buffer.state[4] - previous[4])
                        val sampleTime = previousTime + fraction * 0.001
                        val label = "${case.model} BC ${case.bc} at ${point.range} m"
                        assertEquals("$label drop", point.drop, y,
                            max(0.002, 2e-5 * kotlin.math.abs(point.drop)))
                        assertEquals("$label speed", point.speed, hypot(vx, vy),
                            max(0.02, 2e-5 * point.speed))
                        assertEquals("$label time", point.time, sampleTime,
                            max(0.00002, 1e-5 * point.time))
                    }
                }
                assertTrue("Range ${point.range} m was not reached", buffer.state[0] >= point.range)
            }
        }
    }

    private fun step(
        buffer: Rk4TrajectoryBuffer, model: DragModel, bc: Double,
        rho: Double, sound: Double, omegaZ: Double = 0.0
    ) = VectorBallisticsEngine.stepRk4(
        buffer, 0.001, 0.0, 0.0, 0.0, rho, sound, model, bc, 1.0,
        0.01, 0.00005, 0.0, 0.0, omegaZ, 0.0, 1.0
    )

    private data class RefCase(
        val model: DragModel, val bc: Double, val muzzle: Double,
        val bore: Double, val points: List<RefPoint>
    )
    private data class RefPoint(val range: Double, val drop: Double, val speed: Double, val time: Double)
}
