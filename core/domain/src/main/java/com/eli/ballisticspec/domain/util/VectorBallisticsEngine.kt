package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.ZeroingLevel
import com.eli.ballisticspec.core.model.ZeroParameters
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * 3D vector representing Cartesian coordinates or velocities.
 */
data class Vector3D(val x: Float, val y: Float, val z: Float) {
    operator fun plus(other: Vector3D) = Vector3D(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vector3D) = Vector3D(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Float) = Vector3D(x * scalar, y * scalar, z * scalar)
    fun magnitude(): Float = sqrt(x * x + y * y + z * z)
}

/**
 * Orientation of the firearm bore relative to the optical line of sight.
 */
data class BoreVector(
    val elevationRad: Float,
    val azimuthRad: Float
)

/**
 * Reusable allocation-free state buffer for RK4 numerical integration.
 */
class Rk4TrajectoryBuffer {
    val state = DoubleArray(6) // x, y, z, vx, vy, vz
    val k1 = DoubleArray(6)
    val k2 = DoubleArray(6)
    val k3 = DoubleArray(6)
    val k4 = DoubleArray(6)
    val tempState = DoubleArray(6)

    fun reset(x0: Double, y0: Double, z0: Double, vx0: Double, vy0: Double, vz0: Double) {
        state[0] = x0; state[1] = y0; state[2] = z0
        state[3] = vx0; state[4] = vy0; state[5] = vz0
    }
}

/**
 * High-precision 6-variable 4th-Order Runge-Kutta (RK4) 3DOF Vector Ballistics Engine.
 * Implements CIP/ICAO moist air thermodynamics, two-level scalable zeroing root-finding,
 * and continuous aerodynamic drag and Coriolis vector physics.
 */
object VectorBallisticsEngine {

    const val GRAVITY_MPS2 = 9.80665f
    const val EARTH_OMEGA = 7.2921159e-5f
    const val AIR_DENSITY_STANDARD = 1.225f

    /**
     * Standard G1 Drag Table: (Mach, Cd)
     */
    private val G1_DRAG_TABLE = floatArrayOf(
        0.00f, 0.2629f,
        0.20f, 0.2581f,
        0.40f, 0.2544f,
        0.60f, 0.2527f,
        0.70f, 0.2543f,
        0.80f, 0.2612f,
        0.85f, 0.2747f,
        0.90f, 0.3121f,
        0.95f, 0.3957f,
        1.00f, 0.5482f,
        1.05f, 0.6394f,
        1.10f, 0.6724f,
        1.15f, 0.6791f,
        1.20f, 0.6742f,
        1.30f, 0.6548f,
        1.40f, 0.6315f,
        1.50f, 0.6074f,
        1.60f, 0.5841f,
        1.80f, 0.5422f,
        2.00f, 0.5074f,
        2.50f, 0.4431f,
        3.00f, 0.3970f,
        3.50f, 0.2381f,
        4.00f, 0.2217f,
        4.50f, 0.2081f
    )

    /**
     * Standard G7 Drag Table: (Mach, Cd)
     */
    private val G7_DRAG_TABLE = floatArrayOf(
        0.00f, 0.1198f,
        0.20f, 0.1171f,
        0.40f, 0.1147f,
        0.60f, 0.1126f,
        0.70f, 0.1118f,
        0.80f, 0.1130f,
        0.85f, 0.1165f,
        0.90f, 0.1251f,
        0.95f, 0.1558f,
        1.00f, 0.2478f,
        1.05f, 0.3188f,
        1.10f, 0.3468f,
        1.15f, 0.3541f,
        1.20f, 0.3533f,
        1.30f, 0.3444f,
        1.40f, 0.3323f,
        1.50f, 0.3201f,
        1.60f, 0.3087f,
        1.80f, 0.2889f,
        2.00f, 0.2721f,
        2.50f, 0.2393f,
        3.00f, 0.2155f,
        3.50f, 0.1970f,
        4.00f, 0.1818f,
        4.50f, 0.1687f
    )

    /**
     * Look up drag coefficient Cd for given Mach number and drag model with linear interpolation.
     */
    fun getDragCoefficient(mach: Float, model: DragModel): Float {
        val table = if (model == DragModel.G7) G7_DRAG_TABLE else G1_DRAG_TABLE
        val clampedMach = mach.coerceIn(0.0f, 4.5f)

        var i = 0
        while (i < table.size - 2) {
            val m1 = table[i]
            val cd1 = table[i + 1]
            val m2 = table[i + 2]
            val cd2 = table[i + 3]

            if (clampedMach in m1..m2) {
                val factor = (clampedMach - m1) / (m2 - m1)
                return cd1 + factor * (cd2 - cd1)
            }
            i += 2
        }
        return table[table.size - 1]
    }

    /**
     * Computes CIP / ICAO moist atmosphere thermodynamics.
     * Incorporates saturation vapor pressure, vapor/dry partial pressures,
     * moist air density, humid speed of sound, and density altitude.
     */
    fun computeMoistAtmosphere(
        pressureHpa: Float,
        tempCelsius: Float,
        relativeHumidityPercent: Float
    ): AtmosphericConditions {
        val p = pressureHpa.coerceIn(300f, 1200f)
        val tC = tempCelsius.coerceIn(-50f, 60f)
        val rh = relativeHumidityPercent.coerceIn(0f, 100f)
        val tK = tC + 273.15f

        // Saturation Vapor Pressure via Magnus-Tetens / CIP formula
        val pSat = 6.1078f * 10f.pow((7.5f * tC) / (tC + 237.3f))
        val pVapor = (rh / 100f) * pSat
        val pDry = p - pVapor

        // Moist Air Density: rho = (pDry * 100) / (Rd * T) + (pVapor * 100) / (Rv * T)
        val rho = (pDry * 100f) / (287.058f * tK) + (pVapor * 100f) / (461.495f * tK)

        // Humid Speed of Sound: vs = 20.047 * sqrt(T) * sqrt(1 + 0.3192 * (pVapor / p))
        val vs = 20.047f * sqrt(tK) * sqrt(1f + 0.3192f * (pVapor / p))

        // Density Altitude relative to standard sea level (rho0 = 1.225 kg/m^3)
        val da = 44330.0f * (1.0f - (rho / AIR_DENSITY_STANDARD).pow(0.234969f))

        return AtmosphericConditions(
            stationPressureHpa = p,
            temperatureCelsius = tC,
            relativeHumidityPercent = rh,
            densityAltitudeMeters = da,
            speedOfSoundMps = vs
        )
    }

    /**
     * Calculates Earth's angular rotation vector components in the topocentric slant-look frame.
     */
    fun computeCoriolisOmega(
        latitudeDeg: Float,
        azimuthDeg: Float,
        lookAngleDeg: Float
    ): Vector3D {
        val latRad = Math.toRadians(latitudeDeg.toDouble()).toFloat()
        val azRad = Math.toRadians(azimuthDeg.toDouble()).toFloat()
        val lookRad = Math.toRadians(lookAngleDeg.toDouble()).toFloat()

        val cosLat = cos(latRad)
        val sinLat = sin(latRad)
        val cosAz = cos(azRad)
        val sinAz = sin(azRad)
        val cosLook = cos(lookRad)
        val sinLook = sin(lookRad)

        val ox = EARTH_OMEGA * (cosLat * cosAz * cosLook + sinLat * sinLook)
        val oy = EARTH_OMEGA * (-cosLat * cosAz * sinLook + sinLat * cosLook)
        val oz = EARTH_OMEGA * (cosLat * sinAz)

        return Vector3D(ox, oy, oz)
    }

    /**
     * Evaluates state derivatives using primitive double arrays for zero-allocation performance.
     */
    private fun evaluateDerivativesArray(
        s: DoubleArray,
        out: DoubleArray,
        windX: Double,
        windY: Double,
        windZ: Double,
        rho: Double,
        speedOfSound: Double,
        dragModel: DragModel,
        bc: Double,
        cdfMultiplier: Double,
        bulletMassKg: Double,
        bulletAreaM2: Double,
        omegaX: Double,
        omegaY: Double,
        omegaZ: Double,
        lookAngleRad: Double,
        dsfMultiplier: Double
    ) {
        val vx = s[3]
        val vy = s[4]
        val vz = s[5]

        val vRelX = vx - windX
        val vRelY = vy - windY
        val vRelZ = vz - windZ

        val vMagSq = vRelX * vRelX + vRelY * vRelY + vRelZ * vRelZ
        val vMag = sqrt(vMagSq).coerceAtLeast(0.1)
        val mach = (vMag / speedOfSound).toFloat()

        val cdBase = getDragCoefficient(mach, dragModel).toDouble()
        val effectiveCd = if (mach < 1.20) cdBase * dsfMultiplier else cdBase * cdfMultiplier

        val dragAccMag: Double = if (dragModel == DragModel.G1 || dragModel == DragModel.G7) {
            // Standard empirical drag: a = (rho / rho0) * (k_ref / bc) * (Cd / Cd_ref) * v^2
            val kDrag = 0.0000412 * (effectiveCd / 0.4124)
            val densityRatio = rho / 1.225
            (densityRatio * kDrag / bc.coerceAtLeast(0.01)) * (vMag * vMag)
        } else {
            // True physical aerodynamic deceleration: a = (rho * A * Cd * v^2) / (2 * m)
            val effectiveMass = bulletMassKg.coerceAtLeast(0.001)
            val effectiveArea = bulletAreaM2.coerceAtLeast(1e-6)
            (0.5 * rho * effectiveArea * effectiveCd * vMagSq) / effectiveMass
        }

        val aDragX = -dragAccMag * (vRelX / vMag)
        val aDragY = -dragAccMag * (vRelY / vMag)
        val aDragZ = -dragAccMag * (vRelZ / vMag)

        val aGravX = -GRAVITY_MPS2 * sin(lookAngleRad)
        val aGravY = -GRAVITY_MPS2 * cos(lookAngleRad)
        val aGravZ = 0.0

        // Coriolis: -2 * (omega x v)
        val aCorX = -2.0 * (omegaY * vz - omegaZ * vy)
        val aCorY = -2.0 * (omegaZ * vx - omegaX * vz)
        val aCorZ = -2.0 * (omegaX * vy - omegaY * vx)

        out[0] = vx
        out[1] = vy
        out[2] = vz
        out[3] = aDragX + aGravX + aCorX
        out[4] = aDragY + aGravY + aCorY
        out[5] = aDragZ + aGravZ + aCorZ
    }

    /**
     * Performs a single 4th-order Runge-Kutta step using the provided trajectory buffer.
     */
    fun stepRk4(
        buf: Rk4TrajectoryBuffer,
        dt: Double,
        windX: Double,
        windY: Double,
        windZ: Double,
        rho: Double,
        speedOfSound: Double,
        dragModel: DragModel,
        bc: Double,
        cdfMultiplier: Double,
        bulletMassKg: Double,
        bulletAreaM2: Double,
        omegaX: Double,
        omegaY: Double,
        omegaZ: Double,
        lookAngleRad: Double,
        dsfMultiplier: Double
    ) {
        val s = buf.state
        val temp = buf.tempState

        // k1
        evaluateDerivativesArray(s, buf.k1, windX, windY, windZ, rho, speedOfSound, dragModel, bc, cdfMultiplier, bulletMassKg, bulletAreaM2, omegaX, omegaY, omegaZ, lookAngleRad, dsfMultiplier)

        // k2
        val dtHalf = dt * 0.5
        for (i in 0..5) temp[i] = s[i] + buf.k1[i] * dtHalf
        evaluateDerivativesArray(temp, buf.k2, windX, windY, windZ, rho, speedOfSound, dragModel, bc, cdfMultiplier, bulletMassKg, bulletAreaM2, omegaX, omegaY, omegaZ, lookAngleRad, dsfMultiplier)

        // k3
        for (i in 0..5) temp[i] = s[i] + buf.k2[i] * dtHalf
        evaluateDerivativesArray(temp, buf.k3, windX, windY, windZ, rho, speedOfSound, dragModel, bc, cdfMultiplier, bulletMassKg, bulletAreaM2, omegaX, omegaY, omegaZ, lookAngleRad, dsfMultiplier)

        // k4
        for (i in 0..5) temp[i] = s[i] + buf.k3[i] * dt
        evaluateDerivativesArray(temp, buf.k4, windX, windY, windZ, rho, speedOfSound, dragModel, bc, cdfMultiplier, bulletMassKg, bulletAreaM2, omegaX, omegaY, omegaZ, lookAngleRad, dsfMultiplier)

        // Update state: s = s + (dt / 6) * (k1 + 2*k2 + 2*k3 + k4)
        val dtSixth = dt / 6.0
        for (i in 0..5) {
            s[i] += dtSixth * (buf.k1[i] + 2.0 * buf.k2[i] + 2.0 * buf.k3[i] + buf.k4[i])
        }
    }

    /**
     * Solves the rifle's 3D bore vector (elevation thetaBore and azimuth psiBore).
     * Seamlessly handles both Level 1 (Simple Ballistics) and Level 2 (Complex Sniper) zeroing.
     */
    fun solveBoreVector(
        zeroParams: ZeroParameters,
        v0Mps: Float,
        dragModel: DragModel,
        bc: Float,
        bulletMassKg: Float = 0.01088f, // 168 gr default
        bulletDiameterM: Float = 0.00782f, // .308 default
        barrelTwistInches: Float = 10.0f
    ): BoreVector {
        return when (zeroParams.level) {
            ZeroingLevel.SIMPLE -> solveBoreElevationSimple(
                v0Mps = v0Mps,
                dragModel = dragModel,
                bc = bc,
                zeroDistanceMeters = zeroParams.zeroDistanceMeters,
                sightHeightMeters = zeroParams.sightHeightMeters
            )
            ZeroingLevel.COMPLEX -> solveBoreVectorComplex(
                zeroParams = zeroParams,
                v0Mps = v0Mps,
                dragModel = dragModel,
                bc = bc,
                bulletMassKg = bulletMassKg,
                bulletDiameterM = bulletDiameterM,
                barrelTwistInches = barrelTwistInches
            )
        }
    }

    /**
     * Level 1: Simple Ballistics Zeroing.
     * Solves vertical bore elevation angle under ICAO standard sea-level atmosphere,
     * flat range (0 look angle), no wind, no Coriolis, and zero azimuth offset.
     */
    private fun solveBoreElevationSimple(
        v0Mps: Float,
        dragModel: DragModel,
        bc: Float,
        zeroDistanceMeters: Float,
        sightHeightMeters: Float
    ): BoreVector {
        val targetDist = zeroDistanceMeters.coerceAtLeast(1.0f).toDouble()
        val sightH = sightHeightMeters.toDouble()
        val v0 = v0Mps.toDouble()
        val bcD = bc.toDouble()

        var lowAngle = -0.05
        var highAngle = 0.15
        var bestAngle = 0.0
        val dt = 0.001 // 1 ms for fast zeroing bisection
        val buf = Rk4TrajectoryBuffer()

        for (iter in 0..30) {
            val midAngle = (lowAngle + highAngle) / 2.0
            bestAngle = midAngle

            // Initial state: x=0, y=-sightHeight, z=0, vx=v0*cos(mid), vy=v0*sin(mid), vz=0
            buf.reset(0.0, -sightH, 0.0, v0 * cos(midAngle), v0 * sin(midAngle), 0.0)
            var prevX = 0.0
            var prevY = -sightH

            while (buf.state[0] < targetDist && buf.state[0] < 3000.0) {
                prevX = buf.state[0]
                prevY = buf.state[1]

                stepRk4(
                    buf = buf,
                    dt = dt,
                    windX = 0.0,
                    windY = 0.0,
                    windZ = 0.0,
                    rho = 1.225,
                    speedOfSound = 340.29,
                    dragModel = dragModel,
                    bc = bcD,
                    cdfMultiplier = 1.0,
                    bulletMassKg = 0.01,
                    bulletAreaM2 = 0.00005,
                    omegaX = 0.0,
                    omegaY = 0.0,
                    omegaZ = 0.0,
                    lookAngleRad = 0.0,
                    dsfMultiplier = 1.0
                )
            }

            val fraction = if (buf.state[0] > prevX) ((targetDist - prevX) / (buf.state[0] - prevX)).coerceIn(0.0, 1.0) else 1.0
            val yAtZero = prevY + fraction * (buf.state[1] - prevY)

            if (yAtZero < 0.0) {
                lowAngle = midAngle
            } else {
                highAngle = midAngle
            }
        }

        return BoreVector(elevationRad = bestAngle.toFloat(), azimuthRad = 0f)
    }

    /**
     * Level 2: Complex Sniper Zeroing.
     * Solves full 3D bore vector (thetaBore, psiBore) accounting for exact zero atmosphere,
     * zero crosswind, zero look angle, zero Coriolis, and POI offsets.
     */
    private fun solveBoreVectorComplex(
        zeroParams: ZeroParameters,
        v0Mps: Float,
        dragModel: DragModel,
        bc: Float,
        bulletMassKg: Float,
        bulletDiameterM: Float,
        barrelTwistInches: Float
    ): BoreVector {
        val targetDist = zeroParams.zeroDistanceMeters.coerceAtLeast(1.0f).toDouble()
        val sightH = zeroParams.sightHeightMeters.toDouble()
        val v0 = v0Mps.toDouble()
        val bcD = bc.toDouble()
        val massD = bulletMassKg.toDouble()
        val areaD = (Math.PI * bulletDiameterM * bulletDiameterM * 0.25)
        val lookAngleRad = Math.toRadians(zeroParams.zeroLookAngleDegrees.toDouble())

        // Compute zero atmosphere
        val zeroAtm = computeMoistAtmosphere(
            pressureHpa = zeroParams.zeroStationPressureHpa,
            tempCelsius = zeroParams.zeroTemperatureCelsius,
            relativeHumidityPercent = zeroParams.zeroRelativeHumidityPercent
        )
        val rho = zeroAtm.stationPressureHpa.toDouble().let {
            val tK = zeroParams.zeroTemperatureCelsius + 273.15
            val pSat = 6.1078 * 10.0.pow((7.5 * zeroParams.zeroTemperatureCelsius) / (zeroParams.zeroTemperatureCelsius + 237.3))
            val pVapor = (zeroParams.zeroRelativeHumidityPercent / 100.0) * pSat
            val pDry = zeroParams.zeroStationPressureHpa - pVapor
            ((pDry * 100.0) / (287.058 * tK) + (pVapor * 100.0) / (461.495 * tK))
        }
        val speedOfSound = zeroAtm.speedOfSoundMps.toDouble()

        val omega = computeCoriolisOmega(
            latitudeDeg = zeroParams.zeroLatitudeDegrees,
            azimuthDeg = zeroParams.zeroAzimuthDegrees,
            lookAngleDeg = zeroParams.zeroLookAngleDegrees
        )

        val targetY = zeroParams.zeroOffsetElevationMeters.toDouble()
        val targetZ = zeroParams.zeroOffsetWindageMeters.toDouble()

        var elevLow = -0.05
        var elevHigh = 0.15
        var bestElev = 0.0
        var bestAzimuth = 0.0
        val dt = 0.001
        val buf = Rk4TrajectoryBuffer()

        // 2D root-finding: elevation bisection outer loop, azimuth inner correction
        for (iter in 0..30) {
            val midElev = (elevLow + elevHigh) / 2.0
            bestElev = midElev

            buf.reset(
                0.0,
                -sightH,
                0.0,
                v0 * cos(midElev) * cos(bestAzimuth),
                v0 * sin(midElev),
                v0 * cos(midElev) * sin(bestAzimuth)
            )

            var prevX = 0.0
            var prevY = -sightH
            var prevZ = 0.0

            while (buf.state[0] < targetDist && buf.state[0] < 3000.0) {
                prevX = buf.state[0]
                prevY = buf.state[1]
                prevZ = buf.state[2]

                stepRk4(
                    buf = buf,
                    dt = dt,
                    windX = 0.0,
                    windY = 0.0,
                    windZ = zeroParams.zeroCrosswindMps.toDouble(),
                    rho = rho,
                    speedOfSound = speedOfSound,
                    dragModel = dragModel,
                    bc = bcD,
                    cdfMultiplier = 1.0,
                    bulletMassKg = massD,
                    bulletAreaM2 = areaD,
                    omegaX = omega.x.toDouble(),
                    omegaY = omega.y.toDouble(),
                    omegaZ = omega.z.toDouble(),
                    lookAngleRad = lookAngleRad,
                    dsfMultiplier = 1.0
                )
            }

            val fraction = if (buf.state[0] > prevX) ((targetDist - prevX) / (buf.state[0] - prevX)).coerceIn(0.0, 1.0) else 1.0
            val yAtZero = prevY + fraction * (buf.state[1] - prevY)
            val zAtZero = prevZ + fraction * (buf.state[2] - prevZ)

            // Adjust azimuth to steer zAtZero toward targetZ
            val zError = zAtZero - targetZ
            bestAzimuth -= atan2(zError, targetDist) * 0.5

            if (yAtZero < targetY) {
                elevLow = midElev
            } else {
                elevHigh = midElev
            }
        }

        return BoreVector(elevationRad = bestElev.toFloat(), azimuthRad = bestAzimuth.toFloat())
    }
}
