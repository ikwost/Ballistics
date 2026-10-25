package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import com.eli.ballisticspec.core.model.ZeroParameters
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the solver's live-atmosphere and three-axis endpoint boundaries using the shared ODE. */
class SniperIntegrationBoundaryTest {
    @Test
    fun humidLiveAirDensityReachesTheIntegratedTrajectory() {
        val atmosphere = SniperBallisticsSolver.computeAtmosphere(1013.25f, 30f, 100f)
        val target = SniperTargetInput(distanceMeters = 800f)
        val wind = WindBracket(speedAverageMps = 0f, speedGustMps = 0f)
        val solution = solve(atmosphere, target, wind)
        val moist = integrate(atmosphere, target, wind, moistDensity = true)
        val dry = integrate(atmosphere, target, wind, moistDensity = false)

        assertTrue("The fixture must distinguish moist from dry drag", kotlin.math.abs(moist.speed - dry.speed) > 0.05)
        assertEquals(moist.speed, solution.remainingVelocityMps.toDouble(), 0.005)
        assertEquals(-moist.y * 100.0, solution.linearDropCm.toDouble(), 0.05)
    }

    @Test
    fun terminalSpeedAndEnergyIncludeTheLateralVelocityComponent() {
        val atmosphere = AtmosphericConditions.standardSeaLevel()
        val target = SniperTargetInput(distanceMeters = 1000f)
        val wind = WindBracket(speedAverageMps = 30f, speedGustMps = 30f, directionClockHour = 3f)
        val solution = solve(atmosphere, target, wind)
        val endpoint = integrate(atmosphere, target, wind, moistDensity = true)
        val planar = hypot(endpoint.vx, endpoint.vy)

        assertTrue("Crosswind must produce an observable lateral component", kotlin.math.abs(endpoint.vz) > 1.0)
        assertTrue("The fixture must distinguish 2D and 3D speed", endpoint.speed - planar > 0.01)
        assertEquals(endpoint.speed, solution.remainingVelocityMps.toDouble(), 0.005)
        val massKg = (168f * 0.00006479891f).toDouble()
        assertEquals(0.5 * massKg * endpoint.speed * endpoint.speed,
            solution.kineticEnergyJoules.toDouble(), 0.1)
    }

    private fun solve(
        atmosphere: AtmosphericConditions,
        target: SniperTargetInput,
        wind: WindBracket
    ) = SniperBallisticsSolver.solve(
        dragModel = DragModel.G1,
        ballisticCoefficient = 0.5f,
        bulletWeightGrains = 168f,
        calibratedMuzzleVelocityMps = 800f,
        powderTempSensitivityFpsPerF = 0f,
        totalSightHeightInches = 1.5f,
        zeroConditions = ZeroConditions(zeroDistanceMeters = 100f, temperatureCelsius = atmosphere.temperatureCelsius),
        currentAtmosphere = atmosphere,
        targetInput = target,
        windBracket = wind
    )

    private data class Endpoint(val y: Double, val vx: Double, val vy: Double, val vz: Double) {
        val speed: Double get() = sqrt(vx * vx + vy * vy + vz * vz)
    }

    private fun integrate(
        atmosphere: AtmosphericConditions,
        target: SniperTargetInput,
        wind: WindBracket,
        moistDensity: Boolean
    ): Endpoint {
        val sightHeight = (1.5f * 0.0254f).toDouble()
        val bore = VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(
            ZeroParameters(zeroDistanceMeters = 100f, sightHeightMeters = sightHeight.toFloat(),
                zeroTemperatureCelsius = atmosphere.temperatureCelsius, zeroStationPressureHpa = 1013.25f),
            800f, DragModel.G1, 0.5f
        )
        val live = VectorBallisticsEngine.computeMoistAtmosphere(
            atmosphere.stationPressureHpa, atmosphere.temperatureCelsius,
            atmosphere.relativeHumidityPercent
        )
        val rho = if (moistDensity) VectorBallisticsEngine.computeMoistAirDensity(live).toDouble()
        else (live.stationPressureHpa * 100.0) / (287.058 * (live.temperatureCelsius + 273.15))
        val omega = VectorBallisticsEngine.computeCoriolisOmega(
            target.latitudeDegrees, target.azimuthHeadingDegrees, target.lookAngleDegrees
        )
        val windAngle = Math.toRadians((wind.directionClockHour * 30.0) % 360.0).toFloat()
        val windX = -wind.speedAverageMps * cos(windAngle)
        val windZ = -wind.speedAverageMps * sin(windAngle)
        val lookAngle = Math.toRadians(target.lookAngleDegrees.toDouble())
        val diameter = 0.308f * 0.0254f
        val area = Math.PI * diameter.toDouble().pow(2.0) * 0.25
        val mass = 168f * 0.00006479891f
        val buf = Rk4TrajectoryBuffer().also {
            it.reset(0.0, -sightHeight, 0.0,
                800.0 * cos(bore.elevationRad.toDouble()),
                800.0 * sin(bore.elevationRad.toDouble()), 0.0)
        }
        var time = 0.0
        while (buf.state[0] < target.distanceMeters && time < 10.0) {
            val x = buf.state[0]
            val y = buf.state[1]
            val vx = buf.state[3]
            val vy = buf.state[4]
            val vz = buf.state[5]
            VectorBallisticsEngine.stepRk4(
                buf, 0.0005, windX.toDouble(), 0.0, windZ.toDouble(),
                rho, live.speedOfSoundMps.toDouble(), DragModel.G1, 0.5,
                1.0, mass.toDouble(), area,
                omega.x.toDouble(), omega.y.toDouble(), omega.z.toDouble(),
                lookAngle, 1.0
            )
            time += 0.0005
            if (buf.state[0] >= target.distanceMeters) {
                val f = (target.distanceMeters - x) / (buf.state[0] - x)
                return Endpoint(
                    y + f * (buf.state[1] - y),
                    vx + f * (buf.state[3] - vx),
                    vy + f * (buf.state[4] - vy),
                    vz + f * (buf.state[5] - vz)
                )
            }
        }
        error("Reference sampler did not reach the requested range")
    }
}
