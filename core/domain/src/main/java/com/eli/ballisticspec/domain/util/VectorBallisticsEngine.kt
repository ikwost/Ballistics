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
 * Implements a simplified ideal-mixture moist-air model, two-level scalable zeroing root-finding,
 * and continuous aerodynamic drag and Coriolis vector physics.
 */
object VectorBallisticsEngine {

    const val GRAVITY_MPS2 = 9.80665f
    const val EARTH_OMEGA = 7.2921159e-5f
    const val AIR_DENSITY_STANDARD = 1.225f
    private const val MAX_ZERO_STEPS = 12_000
    private const val ZERO_STEP_SECONDS = 0.001
    private const val ZERO_RESIDUAL_METERS = 0.0005
    private const val ZERO_ANGLE_WIDTH_RAD = 1e-7

    // JBM BRL G1 Cd vs Mach, sha256 0e40f44240abc62427065d5bf2db67fe4522a093e8a9a6c839f2acc930074635
    private val G1_DRAG_TABLE = floatArrayOf(
        0f, 0.2629f,
        0.05f, 0.2558f,
        0.1f, 0.2487f,
        0.15f, 0.2413f,
        0.2f, 0.2344f,
        0.25f, 0.2278f,
        0.3f, 0.2214f,
        0.35f, 0.2155f,
        0.4f, 0.2104f,
        0.45f, 0.2061f,
        0.5f, 0.2032f,
        0.55f, 0.2020f,
        0.6f, 0.2034f,
        0.7f, 0.2165f,
        0.725f, 0.2230f,
        0.75f, 0.2313f,
        0.775f, 0.2417f,
        0.8f, 0.2546f,
        0.825f, 0.2706f,
        0.85f, 0.2901f,
        0.875f, 0.3136f,
        0.9f, 0.3415f,
        0.925f, 0.3734f,
        0.95f, 0.4084f,
        0.975f, 0.4448f,
        1f, 0.4805f,
        1.025f, 0.5136f,
        1.05f, 0.5427f,
        1.075f, 0.5677f,
        1.1f, 0.5883f,
        1.125f, 0.6053f,
        1.15f, 0.6191f,
        1.2f, 0.6393f,
        1.25f, 0.6518f,
        1.3f, 0.6589f,
        1.35f, 0.6621f,
        1.4f, 0.6625f,
        1.45f, 0.6607f,
        1.5f, 0.6573f,
        1.55f, 0.6528f,
        1.6f, 0.6474f,
        1.65f, 0.6413f,
        1.7f, 0.6347f,
        1.75f, 0.6280f,
        1.8f, 0.6210f,
        1.85f, 0.6141f,
        1.9f, 0.6072f,
        1.95f, 0.6003f,
        2f, 0.5934f,
        2.05f, 0.5867f,
        2.1f, 0.5804f,
        2.15f, 0.5743f,
        2.2f, 0.5685f,
        2.25f, 0.5630f,
        2.3f, 0.5577f,
        2.35f, 0.5527f,
        2.4f, 0.5481f,
        2.45f, 0.5438f,
        2.5f, 0.5397f,
        2.6f, 0.5325f,
        2.7f, 0.5264f,
        2.8f, 0.5211f,
        2.9f, 0.5168f,
        3f, 0.5133f,
        3.1f, 0.5105f,
        3.2f, 0.5084f,
        3.3f, 0.5067f,
        3.4f, 0.5054f,
        3.5f, 0.5040f,
        3.6f, 0.5030f,
        3.7f, 0.5022f,
        3.8f, 0.5016f,
        3.9f, 0.5010f,
        4f, 0.5006f,
        4.2f, 0.4998f,
        4.4f, 0.4995f,
        4.6f, 0.4992f,
        4.8f, 0.4990f,
        5f, 0.4988f
    )

    // JBM BRL G7 Cd vs Mach, sha256 7338f3bfa037b9c39c39894c269e1e7d46d81c27397caab43a9260ea3607fcd8
    private val G7_DRAG_TABLE = floatArrayOf(
        0f, 0.1198f,
        0.05f, 0.1197f,
        0.1f, 0.1196f,
        0.15f, 0.1194f,
        0.2f, 0.1193f,
        0.25f, 0.1194f,
        0.3f, 0.1194f,
        0.35f, 0.1194f,
        0.4f, 0.1193f,
        0.45f, 0.1193f,
        0.5f, 0.1194f,
        0.55f, 0.1193f,
        0.6f, 0.1194f,
        0.65f, 0.1197f,
        0.7f, 0.1202f,
        0.725f, 0.1207f,
        0.75f, 0.1215f,
        0.775f, 0.1226f,
        0.8f, 0.1242f,
        0.825f, 0.1266f,
        0.85f, 0.1306f,
        0.875f, 0.1368f,
        0.9f, 0.1464f,
        0.925f, 0.1660f,
        0.95f, 0.2054f,
        0.975f, 0.2993f,
        1f, 0.3803f,
        1.025f, 0.4015f,
        1.05f, 0.4043f,
        1.075f, 0.4034f,
        1.1f, 0.4014f,
        1.125f, 0.3987f,
        1.15f, 0.3955f,
        1.2f, 0.3884f,
        1.25f, 0.3810f,
        1.3f, 0.3732f,
        1.35f, 0.3657f,
        1.4f, 0.3580f,
        1.5f, 0.3440f,
        1.55f, 0.3376f,
        1.6f, 0.3315f,
        1.65f, 0.3260f,
        1.7f, 0.3209f,
        1.75f, 0.3160f,
        1.8f, 0.3117f,
        1.85f, 0.3078f,
        1.9f, 0.3042f,
        1.95f, 0.3010f,
        2f, 0.2980f,
        2.05f, 0.2951f,
        2.1f, 0.2922f,
        2.15f, 0.2892f,
        2.2f, 0.2864f,
        2.25f, 0.2835f,
        2.3f, 0.2807f,
        2.35f, 0.2779f,
        2.4f, 0.2752f,
        2.45f, 0.2725f,
        2.5f, 0.2697f,
        2.55f, 0.2670f,
        2.6f, 0.2643f,
        2.65f, 0.2615f,
        2.7f, 0.2588f,
        2.75f, 0.2561f,
        2.8f, 0.2533f,
        2.85f, 0.2506f,
        2.9f, 0.2479f,
        2.95f, 0.2451f,
        3f, 0.2424f,
        3.1f, 0.2368f,
        3.2f, 0.2313f,
        3.3f, 0.2258f,
        3.4f, 0.2205f,
        3.5f, 0.2154f,
        3.6f, 0.2106f,
        3.7f, 0.2060f,
        3.8f, 0.2017f,
        3.9f, 0.1975f,
        4f, 0.1935f,
        4.2f, 0.1861f,
        4.4f, 0.1793f,
        4.6f, 0.1730f,
        4.8f, 0.1672f,
        5f, 0.1618f
    )

    /**
     * Look up drag coefficient Cd for given Mach number and drag model with linear interpolation.
     */
    fun getDragCoefficient(mach: Float, model: DragModel): Float {
        require(mach.isFinite()) { "Mach must be finite" }
        val table = if (model == DragModel.G7) G7_DRAG_TABLE else G1_DRAG_TABLE
        if (mach <= table[0]) return table[1]
        if (mach >= table[table.size - 2]) return table.last()
        var low = 0
        var high = table.size / 2 - 1
        while (high - low > 1) {
            val middle = (low + high) ushr 1
            if (mach < table[2 * middle]) high = middle else low = middle
        }
        val lowIndex = 2 * low
        val highIndex = 2 * high
        val fraction = (mach - table[lowIndex]) / (table[highIndex] - table[lowIndex])
        return table[lowIndex + 1] + fraction * (table[highIndex + 1] - table[lowIndex + 1])
    }

    /**
     * Computes a simplified ideal-mixture moist atmosphere from bounded inputs.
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

        // Saturation vapor pressure via a Tetens-style approximation.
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

    /** Density of the dry-air/vapor ideal mixture under the same bounded inputs as the card. */
    fun computeMoistAirDensity(atmosphere: AtmosphericConditions): Float {
        val pressure = atmosphere.stationPressureHpa.coerceIn(300f, 1200f)
        val temperature = atmosphere.temperatureCelsius.coerceIn(-50f, 60f)
        val humidity = atmosphere.relativeHumidityPercent.coerceIn(0f, 100f)
        val kelvin = temperature + 273.15f
        val vapor = humidity / 100f * 6.1078f *
            10f.pow(7.5f * temperature / (temperature + 237.3f))
        return ((pressure - vapor) * 100f) / (287.058f * kelvin) +
            (vapor * 100f) / (461.495f * kelvin)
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
        val oz = -EARTH_OMEGA * (cosLat * sinAz)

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
            // BC is lb/in²; 703.069579639159 converts lb/in² to kg/m².
            (Math.PI * rho * effectiveCd * vMagSq) / (8.0 * 703.069579639159 * bc)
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
    ): BoreVector = solveBoreVectorCancellable(
        zeroParams, v0Mps, dragModel, bc, bulletMassKg, bulletDiameterM, barrelTwistInches,
        checkActive = {}
    )

    internal fun solveBoreVectorCancellable(
        zeroParams: ZeroParameters,
        v0Mps: Float,
        dragModel: DragModel,
        bc: Float,
        bulletMassKg: Float,
        bulletDiameterM: Float,
        barrelTwistInches: Float,
        checkActive: () -> Unit
    ): BoreVector {
        checkActive()
        require(v0Mps.isFinite() && v0Mps > 0f) { "Muzzle velocity must be finite and positive" }
        require(bc.isFinite() && bc > 0f) { "Ballistic coefficient must be finite and positive" }
        require(zeroParams.zeroDistanceMeters.isFinite() &&
            zeroParams.zeroDistanceMeters in 0.001f..3000f) {
            "Zero distance must be within [0.001, 3000] m"
        }
        require(zeroParams.sightHeightMeters.isFinite() && zeroParams.sightHeightMeters >= 0f)
        if (zeroParams.level == ZeroingLevel.COMPLEX) {
            require(bulletMassKg.isFinite() && bulletMassKg > 0f)
            require(bulletDiameterM.isFinite() && bulletDiameterM > 0f)
            require(barrelTwistInches.isFinite() && barrelTwistInches > 0f)
            require(listOf(
                zeroParams.zeroTemperatureCelsius, zeroParams.zeroStationPressureHpa,
                zeroParams.zeroRelativeHumidityPercent, zeroParams.zeroLookAngleDegrees,
                zeroParams.zeroAzimuthDegrees, zeroParams.zeroLatitudeDegrees,
                zeroParams.zeroCrosswindMps, zeroParams.zeroOffsetElevationMeters,
                zeroParams.zeroOffsetWindageMeters
            ).all(Float::isFinite))
        }
        return when (zeroParams.level) {
            ZeroingLevel.SIMPLE -> solveBoreElevationSimple(
                v0Mps = v0Mps,
                dragModel = dragModel,
                bc = bc,
                zeroDistanceMeters = zeroParams.zeroDistanceMeters,
                sightHeightMeters = zeroParams.sightHeightMeters,
                rho = 1.225,
                speedOfSound = 340.29,
                checkActive = checkActive
            )
            ZeroingLevel.COMPLEX -> solveBoreVectorComplex(
                zeroParams = zeroParams,
                v0Mps = v0Mps,
                dragModel = dragModel,
                bc = bc,
                bulletMassKg = bulletMassKg,
                bulletDiameterM = bulletDiameterM,
                barrelTwistInches = barrelTwistInches,
                checkActive = checkActive
            )
        }
    }

    /** Dry represented zero atmosphere for the Sniper adapter; public SIMPLE retains its legacy constants. */
    internal fun solveBoreVectorAtDryZeroAtmosphere(
        zeroParams: ZeroParameters,
        v0Mps: Float,
        dragModel: DragModel,
        bc: Float
    ): BoreVector = solveBoreVectorAtDryZeroAtmosphereCancellable(
        zeroParams, v0Mps, dragModel, bc, checkActive = {}
    )

    internal fun solveBoreVectorAtDryZeroAtmosphereCancellable(
        zeroParams: ZeroParameters,
        v0Mps: Float,
        dragModel: DragModel,
        bc: Float,
        checkActive: () -> Unit
    ): BoreVector {
        checkActive()
        require(zeroParams.level == ZeroingLevel.SIMPLE) { "Dry zero adapter supports SIMPLE only" }
        require(v0Mps.isFinite() && v0Mps > 0f) { "Muzzle velocity must be finite and positive" }
        require(bc.isFinite() && bc > 0f) { "Ballistic coefficient must be finite and positive" }
        require(zeroParams.zeroDistanceMeters.isFinite() && zeroParams.zeroDistanceMeters in 0.001f..3000f)
        require(zeroParams.sightHeightMeters.isFinite() && zeroParams.sightHeightMeters >= 0f)
        require(zeroParams.zeroTemperatureCelsius.isFinite() && zeroParams.zeroStationPressureHpa.isFinite()) {
            "Zero temperature and pressure must be finite"
        }
        val kelvin = zeroParams.zeroTemperatureCelsius.coerceIn(-50f, 60f).toDouble() + 273.15
        val pressureHpa = zeroParams.zeroStationPressureHpa.coerceIn(300f, 1200f).toDouble()
        val density = pressureHpa * 100.0 / (287.058 * kelvin)
        val sound = 20.047 * sqrt(kelvin)
        return solveBoreElevationSimple(
            v0Mps, dragModel, bc, zeroParams.zeroDistanceMeters, zeroParams.sightHeightMeters,
            rho = density, speedOfSound = sound, checkActive = checkActive
        )
    }

    /**
     * Level 1: Simple Ballistics Zeroing.
     * Solves vertical bore elevation under supplied density/sound, flat range,
     * no wind, no Coriolis, and zero azimuth offset.
     */
    private fun solveBoreElevationSimple(
        v0Mps: Float,
        dragModel: DragModel,
        bc: Float,
        zeroDistanceMeters: Float,
        sightHeightMeters: Float,
        rho: Double,
        speedOfSound: Double,
        checkActive: () -> Unit
    ): BoreVector {
        checkActive()
        val targetDist = zeroDistanceMeters.toDouble()
        val sightH = sightHeightMeters.toDouble()
        val v0 = v0Mps.toDouble()
        val bcD = bc.toDouble()
        val buf = Rk4TrajectoryBuffer()

        fun ordinateAt(angle: Double): Double {
            checkActive()
            buf.reset(0.0, -sightH, 0.0, v0 * cos(angle), v0 * sin(angle), 0.0)
            repeat(MAX_ZERO_STEPS) {
                checkActive()
                val prevX = buf.state[0]
                val prevY = buf.state[1]
                check(buf.state[3].isFinite() && buf.state[3] > 0.0)
                val stepDuration = minOf(
                    ZERO_STEP_SECONDS, 1.05 * (targetDist - prevX) / buf.state[3]
                )
                check(stepDuration.isFinite() && stepDuration > 0.0)
                stepRk4(
                    buf = buf, dt = stepDuration,
                    windX = 0.0, windY = 0.0, windZ = 0.0,
                    rho = rho, speedOfSound = speedOfSound, dragModel = dragModel, bc = bcD,
                    cdfMultiplier = 1.0, bulletMassKg = 0.01, bulletAreaM2 = 0.00005,
                    omegaX = 0.0, omegaY = 0.0, omegaZ = 0.0,
                    lookAngleRad = 0.0, dsfMultiplier = 1.0
                )
                check(buf.state.all(Double::isFinite) && buf.state[0] > prevX) {
                    "Zero trajectory lost finite forward progress"
                }
                if (buf.state[0] >= targetDist) {
                    val fraction = (targetDist - prevX) / (buf.state[0] - prevX)
                    checkActive()
                    return prevY + fraction * (buf.state[1] - prevY)
                }
            }
            throw IllegalStateException("Zero distance not reached within 12 seconds")
        }

        var lowAngle = -0.05
        var highAngle = 0.15
        val lowError = ordinateAt(lowAngle)
        val highError = ordinateAt(highAngle)
        if (lowError == 0.0) {
            checkActive()
            return BoreVector(lowAngle.toFloat(), 0f)
        }
        if (highError == 0.0) {
            checkActive()
            return BoreVector(highAngle.toFloat(), 0f)
        }
        check(lowError < 0.0 && highError > 0.0) { "Zero angle is outside supported bracket" }
        repeat(40) {
            checkActive()
            val midAngle = (lowAngle + highAngle) * 0.5
            val error = ordinateAt(midAngle)
            if (error < 0.0) {
                lowAngle = midAngle
            } else {
                highAngle = midAngle
            }
            if (highAngle - lowAngle <= ZERO_ANGLE_WIDTH_RAD) {
                val angle = (lowAngle + highAngle) * 0.5
                check(abs(ordinateAt(angle)) <= ZERO_RESIDUAL_METERS) {
                    "Zero angle did not meet crossing residual"
                }
                checkActive()
                return BoreVector(angle.toFloat(), 0f)
            }
        }
        throw IllegalStateException("Zero angle did not converge within 40 iterations")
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
        barrelTwistInches: Float,
        checkActive: () -> Unit
    ): BoreVector {
        checkActive()
        val targetDist = zeroParams.zeroDistanceMeters.toDouble()
        val sightH = zeroParams.sightHeightMeters.toDouble()
        val v0 = v0Mps.toDouble()
        val area = Math.PI * bulletDiameterM * bulletDiameterM * 0.25
        val lookAngleRad = Math.toRadians(zeroParams.zeroLookAngleDegrees.toDouble())
        val atmosphere = computeMoistAtmosphere(
            zeroParams.zeroStationPressureHpa,
            zeroParams.zeroTemperatureCelsius,
            zeroParams.zeroRelativeHumidityPercent
        )
        val rho = computeMoistAirDensity(atmosphere).toDouble()
        val sound = atmosphere.speedOfSoundMps.toDouble()
        val omega = computeCoriolisOmega(
            zeroParams.zeroLatitudeDegrees,
            zeroParams.zeroAzimuthDegrees,
            zeroParams.zeroLookAngleDegrees
        )
        val targetY = zeroParams.zeroOffsetElevationMeters.toDouble()
        val targetZ = zeroParams.zeroOffsetWindageMeters.toDouble()
        val buf = Rk4TrajectoryBuffer()

        fun sampleAtRange(elevation: Double, azimuth: Double): Pair<Double, Double> {
            checkActive()
            buf.reset(
                0.0, -sightH, 0.0,
                v0 * cos(elevation) * cos(azimuth),
                v0 * sin(elevation),
                v0 * cos(elevation) * sin(azimuth)
            )
            repeat(MAX_ZERO_STEPS) {
                checkActive()
                val prevX = buf.state[0]
                val prevY = buf.state[1]
                val prevZ = buf.state[2]
                check(buf.state[3].isFinite() && buf.state[3] > 0.0)
                val stepDuration = minOf(
                    ZERO_STEP_SECONDS, 1.05 * (targetDist - prevX) / buf.state[3]
                )
                check(stepDuration.isFinite() && stepDuration > 0.0)
                stepRk4(
                    buf = buf, dt = stepDuration,
                    windX = 0.0, windY = 0.0, windZ = zeroParams.zeroCrosswindMps.toDouble(),
                    rho = rho, speedOfSound = sound, dragModel = dragModel, bc = bc.toDouble(),
                    cdfMultiplier = 1.0, bulletMassKg = bulletMassKg.toDouble(),
                    bulletAreaM2 = area,
                    omegaX = omega.x.toDouble(), omegaY = omega.y.toDouble(),
                    omegaZ = omega.z.toDouble(), lookAngleRad = lookAngleRad,
                    dsfMultiplier = 1.0
                )
                check(buf.state.all(Double::isFinite) && buf.state[0] > prevX) {
                    "Complex zero trajectory lost finite forward progress"
                }
                if (buf.state[0] >= targetDist) {
                    val fraction = (targetDist - prevX) / (buf.state[0] - prevX)
                    checkActive()
                    return Pair(
                        prevY + fraction * (buf.state[1] - prevY),
                        prevZ + fraction * (buf.state[2] - prevZ)
                    )
                }
            }
            throw IllegalStateException("Complex zero distance not reached within 12 seconds")
        }

        fun solveAzimuth(elevation: Double, initialAzimuth: Double): Triple<Double, Double, Double> {
            checkActive()
            var azimuth = initialAzimuth
            repeat(12) {
                checkActive()
                val (y, z) = sampleAtRange(elevation, azimuth)
                val error = z - targetZ
                val correction = atan2(error, targetDist)
                if (abs(error) <= ZERO_RESIDUAL_METERS * 0.5 &&
                    abs(correction) <= ZERO_ANGLE_WIDTH_RAD
                ) {
                    checkActive()
                    return Triple(y, z, azimuth)
                }
                azimuth -= correction
                check(azimuth.isFinite() && abs(azimuth) <= 0.5) {
                    "Complex zero azimuth is outside supported bracket"
                }
            }
            throw IllegalStateException("Complex zero azimuth did not converge")
        }

        var lowElevation = -0.05
        var highElevation = 0.15
        val lowSample = solveAzimuth(lowElevation, 0.0)
        val highSample = solveAzimuth(highElevation, lowSample.third)
        if (lowSample.first == targetY) {
            checkActive()
            return BoreVector(lowElevation.toFloat(), lowSample.third.toFloat())
        }
        if (highSample.first == targetY) {
            checkActive()
            return BoreVector(highElevation.toFloat(), highSample.third.toFloat())
        }
        check(lowSample.first < targetY && highSample.first > targetY) {
            "Complex zero elevation is outside supported bracket"
        }

        var azimuthSeed = lowSample.third
        repeat(40) {
            checkActive()
            val midElevation = (lowElevation + highElevation) * 0.5
            val sample = solveAzimuth(midElevation, azimuthSeed)
            val error = sample.first - targetY
            if (error < 0.0) lowElevation = midElevation else highElevation = midElevation
            azimuthSeed = sample.third
            if (highElevation - lowElevation <= ZERO_ANGLE_WIDTH_RAD) {
                val elevation = (lowElevation + highElevation) * 0.5
                val final = solveAzimuth(elevation, azimuthSeed)
                check(abs(final.first - targetY) <= ZERO_RESIDUAL_METERS &&
                    abs(final.second - targetZ) <= ZERO_RESIDUAL_METERS) {
                    "Complex zero did not meet crossing residual"
                }
                checkActive()
                return BoreVector(elevation.toFloat(), final.third.toFloat())
            }
        }
        throw IllegalStateException("Complex zero elevation did not converge within 40 iterations")
    }
}
