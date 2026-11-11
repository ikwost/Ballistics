package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.HorizontalDirection
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TransonicState
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.VerticalDirection
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * High-precision 3DOF Exterior Ballistics Solver for Sniper Mode.
 * Implements standard G1 and G7 aerodynamic drag models, station pressure atmospheric density,
 * powder temperature sensitivity, zero transposition, high-angle slant range geometry,
 * rifle cant angle corrections, and transonic boundary determination.
 */
object SniperBallisticsSolver {

    private const val GRAVITY_MPS2 = 9.80665f
    private const val AIR_DENSITY_STANDARD = 1.225f // kg/m^3 at 1013.25 hPa, 15°C
    private const val GRAIN_TO_KG = 0.00006479891f
    private const val INCH_TO_METER = 0.0254f

    internal data class ClockWindComponents(
        val headwindMps: Float,
        val crosswindMps: Float,
        val crosswindFactor: Float,
        val airVelocityXMps: Float,
        val airVelocityZMps: Float
    )

    /** Clock positions denote wind-from direction; x is forward and z is right. */
    internal fun clockWindComponents(speedMps: Float, clockHour: Float): ClockWindComponents {
        val angleRad = Math.toRadians((clockHour * 30.0) % 360.0).toFloat()
        val crosswindFactor = sin(angleRad)
        val headwindMps = speedMps * cos(angleRad)
        val crosswindMps = speedMps * crosswindFactor
        return ClockWindComponents(
            headwindMps = headwindMps,
            crosswindMps = crosswindMps,
            crosswindFactor = crosswindFactor,
            airVelocityXMps = -headwindMps,
            airVelocityZMps = -crosswindMps
        )
    }

    /**
     * Standard G1 Drag Table: (Mach, Cd)
     */
    private val G1_DRAG_TABLE = floatArrayOf(
        0.00f, 0.2629f,
        0.20f, 0.2541f,
        0.40f, 0.2452f,
        0.60f, 0.2365f,
        0.70f, 0.2323f,
        0.80f, 0.2330f,
        0.85f, 0.2384f,
        0.90f, 0.2520f,
        0.95f, 0.2861f,
        1.00f, 0.3548f,
        1.05f, 0.4124f,
        1.10f, 0.4287f,
        1.15f, 0.4296f,
        1.20f, 0.4243f,
        1.30f, 0.4100f,
        1.40f, 0.3951f,
        1.50f, 0.3809f,
        1.60f, 0.3676f,
        1.80f, 0.3439f,
        2.00f, 0.3239f,
        2.50f, 0.2858f,
        3.00f, 0.2586f,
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
     * Look up drag coefficient Cd for given Mach number and drag model.
     */
    fun getDragCoefficient(mach: Float, model: DragModel): Float {
        return VectorBallisticsEngine.getDragCoefficient(mach, model)
    }

    /**
     * Computes atmospheric parameters (density, density altitude, speed of sound)
     * using CIP/ICAO moist air thermodynamics.
     */
    fun computeAtmosphere(
        stationPressureHpa: Float,
        temperatureCelsius: Float,
        relativeHumidityPercent: Float = 50.0f
    ): AtmosphericConditions {
        return VectorBallisticsEngine.computeMoistAtmosphere(
            pressureHpa = stationPressureHpa,
            tempCelsius = temperatureCelsius,
            relativeHumidityPercent = relativeHumidityPercent
        )
    }

    /**
     * Solves full sniper firing solution using unified VectorBallisticsEngine.
     */
    fun solve(
        dragModel: DragModel,
        ballisticCoefficient: Float,
        bulletWeightGrains: Float,
        calibratedMuzzleVelocityMps: Float,
        powderTempSensitivityFpsPerF: Float,
        totalSightHeightInches: Float,
        zeroConditions: ZeroConditions,
        currentAtmosphere: AtmosphericConditions,
        targetInput: SniperTargetInput,
        windBracket: WindBracket,
        turretClickValueMil: Float = 0.10f,
        trueClickValueRatio: Float = 1.000f,
        barrelTwistInches: Float? = null,
        bulletLengthInches: Float? = null,
        caliberDiameterInches: Float = 0.308f,
        twistDirectionRight: Boolean = true,
        turretIncrement: TurretIncrement = TurretIncrement.MIL_TENTH
    ): SniperFiringSolution = solveCancellable(
        dragModel, ballisticCoefficient, bulletWeightGrains, calibratedMuzzleVelocityMps,
        powderTempSensitivityFpsPerF, totalSightHeightInches, zeroConditions, currentAtmosphere,
        targetInput, windBracket, turretClickValueMil, trueClickValueRatio, barrelTwistInches,
        bulletLengthInches, caliberDiameterInches, twistDirectionRight, turretIncrement,
        checkActive = {}
    )

    private val localRk4Buffer = ThreadLocal.withInitial { Rk4TrajectoryBuffer() }

    internal fun solveCancellable(
        dragModel: DragModel,
        ballisticCoefficient: Float,
        bulletWeightGrains: Float,
        calibratedMuzzleVelocityMps: Float,
        powderTempSensitivityFpsPerF: Float,
        totalSightHeightInches: Float,
        zeroConditions: ZeroConditions,
        currentAtmosphere: AtmosphericConditions,
        targetInput: SniperTargetInput,
        windBracket: WindBracket,
        turretClickValueMil: Float = 0.10f,
        trueClickValueRatio: Float = 1.000f,
        barrelTwistInches: Float? = null,
        bulletLengthInches: Float? = null,
        caliberDiameterInches: Float = 0.308f,
        twistDirectionRight: Boolean = true,
        turretIncrement: TurretIncrement = TurretIncrement.MIL_TENTH,
        checkActive: () -> Unit
    ): SniperFiringSolution {
        checkActive()
        require(targetInput.distanceMeters.isFinite() && targetInput.distanceMeters > 0f) {
            "Target distance must be finite and positive"
        }
        val bc = ballisticCoefficient.coerceIn(0.01f, 1.50f)
        val sightHeightMeters = totalSightHeightInches.coerceIn(0.1f, 10.0f) * INCH_TO_METER
        val bulletMassKg = bulletWeightGrains.coerceIn(10f, 1000f) * GRAIN_TO_KG

        // 1. Powder Temperature Velocity Shift
        val deltaTempF = (currentAtmosphere.temperatureCelsius - zeroConditions.zeroPowderTempCelsius) * 1.8f
        val velocityShiftFps = deltaTempF * powderTempSensitivityFpsPerF
        val velocityShiftMps = UnitConverterUtil.fpsToMps(velocityShiftFps)
        val liveV0Mps = (calibratedMuzzleVelocityMps + velocityShiftMps).coerceIn(100f, 2000f)

        // 2. Air Density and Drag Scaling (Moist Air)
        val liveAtm = VectorBallisticsEngine.computeMoistAtmosphere(
            pressureHpa = currentAtmosphere.stationPressureHpa,
            tempCelsius = currentAtmosphere.temperatureCelsius,
            relativeHumidityPercent = currentAtmosphere.relativeHumidityPercent
        )
        val liveDensityKgM3 = VectorBallisticsEngine.computeMoistAirDensity(liveAtm).toDouble()

        // 3. Solve initial bore angle theta_bore at Zero Conditions via VectorBallisticsEngine
        val zeroParams = com.eli.ballisticspec.core.model.ZeroParameters(
            zeroDistanceMeters = zeroConditions.zeroDistanceMeters,
            sightHeightMeters = sightHeightMeters,
            level = com.eli.ballisticspec.core.model.ZeroingLevel.SIMPLE,
            zeroTemperatureCelsius = zeroConditions.temperatureCelsius,
            zeroStationPressureHpa = zeroConditions.stationPressureHpa,
            zeroPowderTempCelsius = zeroConditions.zeroPowderTempCelsius
        )
        val boreVector = VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphereCancellable(
            zeroParams = zeroParams,
            v0Mps = calibratedMuzzleVelocityMps,
            dragModel = dragModel,
            bc = bc,
            checkActive = checkActive
        )
        val thetaBore = boreVector.elevationRad

        // 4. Slant Range Geometry
        val lookAngleRad = Math.toRadians(targetInput.lookAngleDegrees.toDouble()).toFloat()
        val cosLook = cos(lookAngleRad)
        val sinLook = sin(lookAngleRad)

        // 5. Numerical Trajectory Integration (Live Conditions via RK4)
        val targetDistM = targetInput.distanceMeters.coerceAtLeast(1.0f)
        val dt = 0.0005 // 0.5 ms step size
        val buf = localRk4Buffer.get()
        buf.reset(
            0.0,
            -sightHeightMeters.toDouble(),
            0.0,
            liveV0Mps.toDouble() * cos(thetaBore.toDouble()),
            liveV0Mps.toDouble() * sin(thetaBore.toDouble()),
            0.0
        )

        val vs = liveAtm.speedOfSoundMps

        // Wind components:
        val wind = clockWindComponents(windBracket.speedAverageMps, windBracket.directionClockHour)
        val crosswindAvgMps = wind.crosswindMps
        val crosswindGustMps = windBracket.speedGustMps * wind.crosswindFactor
        val headwindAvgMps = wind.headwindMps

        val omega = VectorBallisticsEngine.computeCoriolisOmega(
            latitudeDeg = targetInput.latitudeDegrees,
            azimuthDeg = targetInput.azimuthHeadingDegrees,
            lookAngleDeg = targetInput.lookAngleDegrees
        )

        var prevX = 0.0
        var prevY = -sightHeightMeters.toDouble()
        var prevT = 0.0
        var prevVx = buf.state[3]
        var prevVy = buf.state[4]
        var prevVz = buf.state[5]

        var maxOrdinateY = -sightHeightMeters.toDouble()
        var apexX = 0.0
        var t = 0.0

        val bulletAreaM2 = Math.PI * (caliberDiameterInches * INCH_TO_METER).toDouble().pow(2.0) * 0.25

        while (buf.state[0] < targetDistM && t < 10.0) {
            checkActive()
            prevX = buf.state[0]
            prevY = buf.state[1]
            prevT = t
            prevVx = buf.state[3]
            prevVy = buf.state[4]
            prevVz = buf.state[5]

            if (buf.state[1] > maxOrdinateY) {
                maxOrdinateY = buf.state[1]
                apexX = buf.state[0]
            }

            VectorBallisticsEngine.stepRk4(
                buf = buf,
                dt = dt,
                windX = wind.airVelocityXMps.toDouble(),
                windY = 0.0,
                windZ = wind.airVelocityZMps.toDouble(),
                rho = liveDensityKgM3,
                speedOfSound = vs.toDouble(),
                dragModel = dragModel,
                bc = bc.toDouble(),
                cdfMultiplier = 1.0,
                bulletMassKg = bulletMassKg.toDouble(),
                bulletAreaM2 = bulletAreaM2,
                omegaX = omega.x.toDouble(),
                omegaY = omega.y.toDouble(),
                omegaZ = omega.z.toDouble(),
                lookAngleRad = lookAngleRad.toDouble(),
                dsfMultiplier = 1.0
            )
            check(buf.state.all(Double::isFinite) && buf.state[0] > prevX) {
                "Sniper trajectory lost finite forward progress"
            }
            t += dt
        }
        checkActive()
        check(buf.state[0] >= targetDistM) {
            "Sniper trajectory did not reach requested distance within 10 seconds"
        }

        // Sub-millimeter Linear Interpolation on final step to eliminate overshoot drop errors
        val fraction = if (buf.state[0] > prevX) ((targetDistM - prevX) / (buf.state[0] - prevX)).coerceIn(0.0, 1.0) else 1.0
        val exactY = (prevY + fraction * (buf.state[1] - prevY)).toFloat()
        val exactT = (prevT + fraction * (t - prevT)).toFloat()
        val exactVx = (prevVx + fraction * (buf.state[3] - prevVx)).toFloat()
        val exactVy = (prevVy + fraction * (buf.state[4] - prevVy)).toFloat()
        val exactVz = (prevVz + fraction * (buf.state[5] - prevVz)).toFloat()

        // Trajectory Apex (Max Ordinate above LOS) & Terminal Fall Angle
        val maxOrdinateMeters = maxOrdinateY.coerceAtLeast(0.0).toFloat()
        val maxOrdinateInches = UnitConverterUtil.cmToInches(maxOrdinateMeters * 100f)
        val apexDistanceMeters = apexX.toFloat()
        val apexDistanceYards = apexDistanceMeters * 1.09361f

        val angleFallRad = kotlin.math.abs(atan2(exactVy.toDouble(), exactVx.toDouble())).toFloat()
        val angleFallDegrees = Math.toDegrees(angleFallRad.toDouble()).toFloat()
        val dangerSpaceMeters = if (angleFallRad > 0.001f) (0.50f / tan(angleFallRad)) else 500f
        val dangerSpaceYards = dangerSpaceMeters * 1.09361f

        val terminalV = sqrt(
            exactVx.toDouble() * exactVx + exactVy.toDouble() * exactVy + exactVz.toDouble() * exactVz
        ).toFloat()
        // Aerodynamic Mach is relative to the moving air. Keep reported speed
        // and ground-frame kinetic energy tied to the projectile's ground velocity.
        val terminalAirSpeed = sqrt(
            (exactVx.toDouble() + headwindAvgMps.toDouble()).pow(2.0) +
                exactVy.toDouble().pow(2.0) +
                (exactVz.toDouble() - wind.airVelocityZMps.toDouble()).pow(2.0)
        ).toFloat()
        val terminalMach = terminalAirSpeed / vs

        // Linear drop relative to Line of Sight
        val linearDropMeters = -exactY
        val linearDropCm = linearDropMeters * 100f
        val linearDropInches = UnitConverterUtil.cmToInches(linearDropCm)

        // Angular Elevation Correction: angle = atan2(-exactY, targetDist)
        val elevationRad = atan2(linearDropMeters.toDouble(), targetDistM.toDouble()).toFloat()
        var elevationMil = elevationRad * 1000f
        var elevationMoa = Math.toDegrees(elevationRad.toDouble()).toFloat() * 60f

        // Didion's crosswind drift calculation: Z = W * (t - x / V0)
        val lagTime = (exactT - (targetDistM / liveV0Mps)).coerceAtLeast(0.0f)
        val windDeflectionAvgM = crosswindAvgMps * lagTime
        val windDeflectionGustM = crosswindGustMps * lagTime

        var windageMilAvg = if (targetDistM > 0f) (atan2(windDeflectionAvgM.toDouble(), targetDistM.toDouble()).toFloat() * 1000f) else 0f
        var windageMilGust = if (targetDistM > 0f) (atan2(windDeflectionGustM.toDouble(), targetDistM.toDouble()).toFloat() * 1000f) else 0f

        // Cant Angle Correction
        var cantElevationShiftMil = 0.0f
        var cantWindageShiftMil = 0.0f
        if (abs(targetInput.cantAngleDegrees) > 0.01f) {
            val cantRad = Math.toRadians(targetInput.cantAngleDegrees.toDouble()).toFloat()
            cantElevationShiftMil = elevationMil * (cos(cantRad) - 1.0f)
            cantWindageShiftMil = elevationMil * sin(cantRad)

            elevationMil += cantElevationShiftMil
            elevationMoa += cantElevationShiftMil * 3.43775f

            windageMilAvg += cantWindageShiftMil
            windageMilGust += cantWindageShiftMil
        }

        // Kinetic Energy
        val energyJoules = 0.5f * bulletMassKg * terminalV * terminalV
        val energyFtLbs = energyJoules * 0.737562f

        // Transonic Boundary Classification
        val transonicState = when {
            terminalMach > 1.20f -> TransonicState.SUPERSONIC
            terminalMach >= 0.80f -> TransonicState.TRANSONIC
            else -> TransonicState.SUBSONIC
        }

        // Phase 2: Advanced Aerodynamics Integration
        val sg = calculateGyroscopicStabilitySg(
            bulletWeightGrains = bulletWeightGrains,
            caliberDiameterInches = caliberDiameterInches,
            barrelTwistInches = barrelTwistInches ?: 10.0f,
            bulletLengthInches = bulletLengthInches ?: (caliberDiameterInches * 4.2f),
            muzzleVelocityFps = UnitConverterUtil.mpsToFps(liveV0Mps),
            temperatureF = currentAtmosphere.temperatureFahrenheit,
            stationPressureInHg = currentAtmosphere.stationPressureInHg
        )

        val spinDriftMil = calculateSpinDriftMil(
            sg = sg,
            flightTimeSeconds = exactT,
            twistDirectionRight = twistDirectionRight,
            targetDistanceMeters = targetDistM
        )

        val (coriolisHorizontalMil, eotvosVerticalMil) = calculateCoriolisAndEotvosMil(
            latitudeDeg = targetInput.latitudeDegrees,
            azimuthDeg = targetInput.azimuthHeadingDegrees,
            flightTimeSeconds = exactT,
            avgVelocityMps = (liveV0Mps + terminalV) / 2f,
            targetDistanceMeters = targetDistM
        )

        val aerodynamicJumpMil = calculateAerodynamicJumpMil(
            crosswindAvgMps = crosswindAvgMps,
            sg = sg,
            twistDirectionRight = twistDirectionRight
        )

        val movingTargetLeadMil = calculateMovingTargetLeadMil(
            targetSpeedMps = targetInput.targetSpeedMps,
            targetHeadingDeg = targetInput.targetHeadingDegrees,
            flightTimeSeconds = exactT,
            targetDistanceMeters = targetDistM
        )

        // Apply dynamic aerodynamic additions to total holdover values
        // Aerodynamic jump from right-to-left crosswind strikes high -> elevation hold is reduced
        // RK4's vertical position already includes Coriolis/Eotvos acceleration.
        val totalElevationMil = elevationMil - aerodynamicJumpMil
        val totalElevationMoa = totalElevationMil * 3.43775f

        // Static Windage Holdover (For physical turret dialing and static reticle hold):
        // 3 o'clock crosswind blows left (+). Right-hand spin drift pushes right (-). Coriolis in NH pushes right (-).
        val staticWindageMilAvg = windageMilAvg - spinDriftMil - coriolisHorizontalMil
        val staticWindageMilGust = windageMilGust - spinDriftMil - coriolisHorizontalMil
        val staticWindageMoaAvg = staticWindageMilAvg * 3.43775f
        val staticWindageMoaGust = staticWindageMilGust * 3.43775f

        // Moving target lead is held dynamically on the reticle stadia, NOT dialed on turrets
        val totalWindageMilAvg = staticWindageMilAvg + movingTargetLeadMil
        val totalWindageMilGust = staticWindageMilGust + movingTargetLeadMil
        val totalWindageMoaAvg = totalWindageMilAvg * 3.43775f
        val totalWindageMoaGust = totalWindageMilGust * 3.43775f

        // Turret Dial Clicks Calculation respecting TurretIncrement (MOA or MIL) & True Click Value
        val isMil = turretIncrement.isMil
        val totalDialClicksElevation: Int
        val totalDialClicksWindAvg: Int
        val totalDialClicksWindGust: Int

        if (isMil) {
            val clickMil = ((turretIncrement.stepMOA / 3.43775f) * trueClickValueRatio).coerceAtLeast(0.001f)
            totalDialClicksElevation = (totalElevationMil / clickMil).roundToInt()
            totalDialClicksWindAvg = (staticWindageMilAvg / clickMil).roundToInt()
            totalDialClicksWindGust = (staticWindageMilGust / clickMil).roundToInt()
        } else {
            val clickMoa = (turretIncrement.stepMOA * trueClickValueRatio).coerceAtLeast(0.001f)
            totalDialClicksElevation = (totalElevationMoa / clickMoa).roundToInt()
            totalDialClicksWindAvg = (staticWindageMoaAvg / clickMoa).roundToInt()
            totalDialClicksWindGust = (staticWindageMoaGust / clickMoa).roundToInt()
        }

        val dialDirectionElev = if (totalElevationMil >= 0f) VerticalDirection.UP else VerticalDirection.DOWN
        // If static deflection is positive (left), dial must be turned RIGHT to steer bullet back to center
        val dialDirectionWind = if (staticWindageMilAvg >= 0f) HorizontalDirection.RIGHT else HorizontalDirection.LEFT

        checkActive()
        return SniperFiringSolution(
            elevationMil = totalElevationMil,
            elevationMoa = totalElevationMoa,
            dialClicksElevation = totalDialClicksElevation,
            linearDropCm = linearDropCm,
            linearDropInches = linearDropInches,
            windageMilAvg = totalWindageMilAvg,
            windageMoaAvg = totalWindageMoaAvg,
            dialClicksWindageAvg = totalDialClicksWindAvg,
            windageMilGust = totalWindageMilGust,
            windageMoaGust = totalWindageMoaGust,
            dialClicksWindageGust = totalDialClicksWindGust,
            flightTimeSeconds = exactT,
            remainingVelocityMps = terminalV,
            remainingVelocityFps = UnitConverterUtil.mpsToFps(terminalV),
            remainingVelocityMach = terminalMach,
            kineticEnergyJoules = energyJoules,
            kineticEnergyFtLbs = energyFtLbs,
            transonicState = transonicState,
            muzzleVelocityShiftFps = velocityShiftFps,
            cantErrorElevationMil = cantElevationShiftMil,
            cantErrorWindageMil = cantWindageShiftMil,
            gyroscopicStabilityFactorSg = sg,
            spinDriftMil = spinDriftMil,
            coriolisHorizontalMil = coriolisHorizontalMil,
            eotvosVerticalMil = eotvosVerticalMil,
            aerodynamicJumpMil = aerodynamicJumpMil,
            movingTargetLeadMil = movingTargetLeadMil,
            dialDirectionElevation = dialDirectionElev,
            dialDirectionWindage = dialDirectionWind,
            isMilOptic = isMil,
            turretIncrement = turretIncrement,
            maxOrdinateInches = maxOrdinateInches,
            maxOrdinateMeters = maxOrdinateMeters,
            apexDistanceMeters = apexDistanceMeters,
            apexDistanceYards = apexDistanceYards,
            angleFallDegrees = angleFallDegrees,
            dangerSpaceMeters = dangerSpaceMeters,
            dangerSpaceYards = dangerSpaceYards,
            trueAzimuthDegrees = targetInput.azimuthHeadingDegrees
        )
    }

    /**
     * Calculates the Miller Twist Rule Gyroscopic Stability Factor (Sg).
     */
    fun calculateGyroscopicStabilitySg(
        bulletWeightGrains: Float,
        caliberDiameterInches: Float,
        barrelTwistInches: Float,
        bulletLengthInches: Float,
        muzzleVelocityFps: Float,
        temperatureF: Float = 59.0f,
        stationPressureInHg: Float = 29.92f
    ): Float {
        val d = caliberDiameterInches.coerceIn(0.17f, 0.60f)
        val m = bulletWeightGrains.coerceIn(15f, 1000f)
        val twist = barrelTwistInches.coerceIn(5f, 30f)
        val length = bulletLengthInches.coerceIn(0.3f, 4.0f)
        val v = muzzleVelocityFps.coerceIn(500f, 5000f)

        val tCalibers = twist / d
        val lCalibers = length / d

        val baseSg = (30f * m) / (tCalibers * tCalibers * (d * d * d) * lCalibers * (1f + lCalibers * lCalibers))
        val velocityFactor = Math.cbrt((v / 2800.0)).toFloat()
        val tempFactor = (temperatureF + 460.0f) / 519.0f
        val pressureFactor = 29.92f / stationPressureInHg.coerceAtLeast(10.0f)

        val sg = baseSg * velocityFactor * (tempFactor * pressureFactor)
        return sg.coerceIn(0.5f, 5.0f)
    }

    /**
     * Calculates lateral gyroscopic spin drift in MIL.
     */
    fun calculateSpinDriftMil(
        sg: Float,
        flightTimeSeconds: Float,
        twistDirectionRight: Boolean = true,
        targetDistanceMeters: Float
    ): Float {
        if (targetDistanceMeters <= 0f) return 0f
        val dir = if (twistDirectionRight) 1.0f else -1.0f
        val driftInches = 1.25f * (sg + 1.2f) * Math.pow(flightTimeSeconds.toDouble(), 1.83).toFloat() * dir
        return (driftInches * 25.4f) / targetDistanceMeters
    }

    /**
     * Calculates 3D Coriolis acceleration and vertical Eotvos effect in MIL.
     */
    fun calculateCoriolisAndEotvosMil(
        latitudeDeg: Float,
        azimuthDeg: Float,
        flightTimeSeconds: Float,
        avgVelocityMps: Float,
        targetDistanceMeters: Float
    ): Pair<Float, Float> {
        if (targetDistanceMeters <= 0f) return Pair(0f, 0f)
        val omega = 7.2921159e-5f
        val latRad = Math.toRadians(latitudeDeg.toDouble()).toFloat()
        val azRad = Math.toRadians(azimuthDeg.toDouble()).toFloat()

        val zCoriolisMeters = omega * sin(latRad) * avgVelocityMps * (flightTimeSeconds * flightTimeSeconds)
        val coriolisMil = (zCoriolisMeters / targetDistanceMeters) * 1000f

        val yEotvosMeters = omega * cos(latRad) * sin(azRad) * avgVelocityMps * (flightTimeSeconds * flightTimeSeconds)
        val eotvosMil = (yEotvosMeters / targetDistanceMeters) * 1000f

        return Pair(coriolisMil, eotvosMil)
    }

    /**
     * Calculates aerodynamic jump (vertical deflection from crosswind interacting with bullet spin).
     */
    fun calculateAerodynamicJumpMil(
        crosswindAvgMps: Float,
        sg: Float,
        twistDirectionRight: Boolean = true
    ): Float {
        val dir = if (twistDirectionRight) 1.0f else -1.0f
        return (0.010f * crosswindAvgMps * (1.5f / sg.coerceAtLeast(0.5f)) * dir)
    }

    /**
     * Calculates dynamic lead holdover in MIL for moving targets.
     */
    fun calculateMovingTargetLeadMil(
        targetSpeedMps: Float,
        targetHeadingDeg: Float,
        flightTimeSeconds: Float,
        targetDistanceMeters: Float
    ): Float {
        if (targetDistanceMeters <= 0f || targetSpeedMps <= 0f) return 0f
        val headingRad = Math.toRadians(targetHeadingDeg.toDouble()).toFloat()
        val crossSpeed = targetSpeedMps * sin(headingRad)
        val leadMeters = crossSpeed * flightTimeSeconds
        return (leadMeters / targetDistanceMeters) * 1000f
    }

    /**
     * Calculates instantaneous aerodynamic drag acceleration in m/s^2.
     */
    fun calculateDragAcceleration(
        v: Float,
        mach: Float,
        dragModel: DragModel,
        bc: Float,
        densityRatio: Float
    ): Float {
        require(v.isFinite() && v >= 0f) { "Speed must be finite and nonnegative" }
        require(mach.isFinite() && mach >= 0f) { "Mach must be finite and nonnegative" }
        require(densityRatio.isFinite() && densityRatio >= 0f) { "Density ratio must be finite and nonnegative" }
        require(bc.isFinite() && bc > 0f) { "Ballistic coefficient must be finite and positive" }
        if (v == 0f || densityRatio == 0f) return 0f
        val cd = getDragCoefficient(mach, dragModel).toDouble()
        val effectiveBc = bc.coerceAtLeast(0.01f).toDouble()
        val speed = v.toDouble()
        val acceleration = (Math.PI * (1.225 * densityRatio.toDouble()) * cd * speed * speed /
            (8.0 * 703.069579639159 * effectiveBc)).toFloat()
        require(acceleration.isFinite() && acceleration >= 0f) { "Drag acceleration must be finite and nonnegative" }
        return acceleration
    }

    /**
     * Bisection root-finder solving initial barrel angle theta_bore so bullet intersects y=0 at zeroDistance.
     */
    private fun solveBoreAngle(
        dragModel: DragModel,
        bc: Float,
        v0Mps: Float,
        airDensity: Float,
        speedOfSound: Float,
        sightHeightMeters: Float,
        zeroDistanceMeters: Float
    ): Float {
        var low = 0.0f
        var high = 0.15f // ~8.6 degrees max for heavy subsonic / steep angles
        var bestAngle = 0.001f

        val densityRatio = airDensity / AIR_DENSITY_STANDARD
        val dt = 0.0005f

        for (iter in 0..25) {
            val mid = (low + high) / 2f
            var x = 0.0f
            var y = -sightHeightMeters
            var vx = v0Mps * cos(mid)
            var vy = v0Mps * sin(mid)
            var t = 0.0f

            var prevX = 0.0f
            var prevY = -sightHeightMeters

            while (x < zeroDistanceMeters && t < 3.0f) {
                prevX = x
                prevY = y

                val v = hypot(vx.toDouble(), vy.toDouble()).toFloat()
                val mach = v / speedOfSound
                val dragAcc = calculateDragAcceleration(v, mach, dragModel, bc, densityRatio)

                val ax = -dragAcc * (vx / v)
                val ay = -GRAVITY_MPS2 - dragAcc * (vy / v)

                vx += ax * dt
                vy += ay * dt

                x += vx * dt
                y += vy * dt
                t += dt
            }

            val fraction = if (x > prevX) ((zeroDistanceMeters - prevX) / (x - prevX)).coerceIn(0.0f, 1.0f) else 1.0f
            val finalY = prevY + fraction * (y - prevY)

            if (finalY < 0f) {
                low = mid
            } else {
                high = mid
            }
            bestAngle = mid
        }
        return bestAngle
    }
}
