package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.*
import io.mockk.every
import io.mockk.excludeRecords
import io.mockk.mockkObject
import io.mockk.unmockkObject
import java.lang.reflect.Modifier
import java.security.MessageDigest
import java.util.IdentityHashMap
import java.util.Locale
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/** Actual work cessation and frozen software compatibility; no physical accuracy claim. */
@OptIn(ExperimentalCoroutinesApi::class)
class SniperCooperativeCancellationTest {
    @Test fun uncancelledSniperAndTruingMatchFrozenRawFields() = runTest {
        val expected = CancellationCompatibility.frozen()
        val actual = CancellationCompatibility.sniperCases(StandardTestDispatcher(testScheduler))
        assertEquals(expected.getValue("sniper"), actual)
    }

    @Test fun rawZeroStopsAtRealStep32() = cancelAt("raw", Phase.ZERO)
    @Test fun rawPrimaryStopsAtRealStep32() = cancelAt("raw", Phase.PRIMARY)
    @Test fun profileZeroStopsAtRealStep32() = cancelAt("profile", Phase.ZERO)
    @Test fun profilePrimaryStopsAtRealStep32() = cancelAt("profile", Phase.PRIMARY)
    @Test fun velocityBaselineZeroStopsAtRealStep32() = cancelAt("truing", Phase.ZERO, TruingMode.MUZZLE_VELOCITY)
    @Test fun velocityBaselinePrimaryStopsAtRealStep32() = cancelAt("truing", Phase.PRIMARY, TruingMode.MUZZLE_VELOCITY)
    @Test fun bcBaselineZeroStopsAtRealStep32() = cancelAt("truing", Phase.ZERO, TruingMode.BALLISTIC_COEFFICIENT)
    @Test fun bcBaselinePrimaryStopsAtRealStep32() = cancelAt("truing", Phase.PRIMARY, TruingMode.BALLISTIC_COEFFICIENT)
    @Test fun velocityForward2ZeroStopsAtRealStep32() = cancelAt("truing", Phase.ZERO, TruingMode.MUZZLE_VELOCITY, 2)
    @Test fun velocityForward2PrimaryStopsAtRealStep32() = cancelAt("truing", Phase.PRIMARY, TruingMode.MUZZLE_VELOCITY, 2)
    @Test fun bcForward2ZeroStopsAtRealStep32() = cancelAt("truing", Phase.ZERO, TruingMode.BALLISTIC_COEFFICIENT, 2)
    @Test fun bcForward2PrimaryStopsAtRealStep32() = cancelAt("truing", Phase.PRIMARY, TruingMode.BALLISTIC_COEFFICIENT, 2)

    private enum class Phase { ZERO, PRIMARY }

    private fun cancelAt(route: String, phase: Phase, mode: TruingMode = TruingMode.MUZZLE_VELOCITY,
                         selectedForward: Int = 1) = runTest {
        // Different dispatcher objects retain withContext's dispatcher-return cancellation boundary.
        val workerDispatcher = StandardTestDispatcher(testScheduler, "worker")
        val computeDispatcher = StandardTestDispatcher(testScheduler, "compute")
        val zeroBuffers = IdentityHashMap<Rk4TrajectoryBuffer, Int>()
        val observed = mutableSetOf<Phase>()
        var activeForward = 0
        var phaseSteps = 0
        var realCalls = 0
        var additionalRealCalls = 0
        var marker = false
        var returned = false
        var workerAssigned = false
        lateinit var worker: Job
        val primaryMass = (175f * 0.00006479891f).toDouble()
        mockkObject(VectorBallisticsEngine)
        try {
            every { VectorBallisticsEngine.stepRk4(any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) } answers {
                val buffer = arg<Rk4TrajectoryBuffer>(0)
                val mass = arg<Double>(10)
                val area = arg<Double>(11)
                val actualPhase = if (mass == .01 && area == .00005) {
                    assertEquals(0.0, arg<Double>(2), 0.0)
                    assertEquals(0.0, arg<Double>(3), 0.0)
                    assertEquals(0.0, arg<Double>(4), 0.0)
                    if (!zeroBuffers.containsKey(buffer)) zeroBuffers[buffer] = zeroBuffers.size + 1
                    activeForward = checkNotNull(zeroBuffers[buffer])
                    Phase.ZERO
                } else {
                    assertEquals("primary mass signature", primaryMass, mass, 0.0)
                    assertTrue("primary area signature", area > .00004 && area < .00006 && area != .00005)
                    if (route != "truing") assertTrue("actual crosswind", kotlin.math.abs(arg<Double>(4)) > 1.0)
                    Phase.PRIMARY
                }
                observed += actualPhase
                if (marker) additionalRealCalls++
                callOriginal()
                realCalls++
                if (actualPhase == phase && activeForward == selectedForward && !marker) {
                    phaseSteps++
                    if (phaseSteps == 32) { marker = true; worker.cancel() }
                }
            }
            // Counts above are independent of MockK's verification log. Keep the real answers
            // and arithmetic, but avoid retaining each RK4 call and its four drag lookups.
            excludeRecords(current = false) {
                VectorBallisticsEngine.stepRk4(any(), any(), any(), any(), any(), any(), any(),
                    any(), any(), any(), any(), any(), any(), any(), any(), any(), any())
                VectorBallisticsEngine.getDragCoefficient(any(), any())
            }
            worker = launch(workerDispatcher, start = CoroutineStart.LAZY) {
                val f = CancellationCompatibility
                when (route) {
                    "raw" -> f.raw(CalculateSniperSolutionUseCase(computeDispatcher), DragModel.G7)
                    "profile" -> CalculateSniperSolutionUseCase(computeDispatcher)(f.profile(DragModel.G7), f.zero, f.atmosphere, f.target, f.wind)
                    "truing" -> ValidateTrajectoryTruingUseCase(computeDispatcher)(f.truingInput(mode))
                    else -> error(route)
                }
                returned = true
            }
            workerAssigned = true
            worker.start()
            runCurrent()
            worker.join()
            println("CANCELLATION_WORK route=$route mode=$mode forward=$selectedForward phase=$phase marker=$marker phaseSteps=$phaseSteps realCalls=$realCalls afterCancel=$additionalRealCalls zeroBuffers=${zeroBuffers.size} signatures=$observed returned=$returned cancelled=${worker.isCancelled}")
            assertTrue("real phase marker reached", marker)
            assertEquals("phase-local cancellation step", 32, phaseSteps)
            assertTrue("zero signature observed", Phase.ZERO in observed)
            if (phase == Phase.PRIMARY) assertTrue("primary signature observed", Phase.PRIMARY in observed)
            assertEquals("REAL RK4 WORK continued after cancellation", 0, additionalRealCalls)
            assertTrue(worker.isCancelled)
            assertFalse("cancelled request returned a result", returned)
        } finally {
            if (workerAssigned) worker.cancel()
            unmockkObject(VectorBallisticsEngine)
        }
    }
}

/** Shared literal inputs and read-only fixture assertion. No method writes/regenerates a fixture. */
internal object CancellationCompatibility {
    const val RESOURCE = "/cooperative-cancellation/uncancelled-v1.json"
    // Filled once from the separately executed, archived capture before any production repair.
    const val FIXTURE_SHA256 = "804D346619C1537FB87604EEC7F71D0898997EFB4BFFFDB90D4D6A9AB0DDBD31"
    val zero = ZeroConditions(300f, 40f, 650f)
    val atmosphere = SniperBallisticsSolver.computeAtmosphere(880f, 25f, 70f)
    val target = SniperTargetInput(distanceMeters = 650f, lookAngleDegrees = 12f, cantAngleDegrees = 3f,
        targetSpeedMps = 2.5f, targetHeadingDegrees = 90f, azimuthHeadingDegrees = 35f, latitudeDegrees = 32f)
    val wind = WindBracket(speedAverageMps = 6f, speedGustMps = 8f, directionClockHour = 9f, directionDegrees = 270f)

    fun profile(drag: DragModel) = ShootingProfile(id = "cancellation-literal", title = "175 grain compatibility",
        distanceYards = 650f, caliberName = "CAL_308_WIN", unitSymbol = "INCHES",
        turretIncrementName = "MOA_QUARTER", rifleName = "Compatibility", bulletGrain = "175",
        velocityFps = "800", velocityUnitName = "METERS_PER_SECOND", gunTypeName = "BOLT_ACTION",
        riserHeightInches = .25f, zeroDistanceYards = 300f, distanceUnitName = "METERS",
        dragModelName = drag.name, ballisticCoefficient = if (drag == DragModel.G1) .5f else .243f,
        powderTempSensitivityFpsPerF = .8f, zeroTemperatureCelsius = 40f, zeroPressureHpa = 650f,
        barrelTwistInches = 10f, bulletLengthInches = 1.32f, trueClickValueRatio = 1.03f,
        twistDirectionName = "LEFT_HAND", timestampEpochMillis = 0L)

    fun sync(drag: DragModel) = SniperBallisticsSolver.solve(drag, if (drag == DragModel.G1) .5f else .243f,
        175f, 800f, .8f, 1.75f, zero, atmosphere, target, wind, .1f, 1.03f, 10f, 1.32f,
        .308f, false, TurretIncrement.MOA_QUARTER)
    suspend fun raw(useCase: CalculateSniperSolutionUseCase, drag: DragModel) = useCase(drag,
        if (drag == DragModel.G1) .5f else .243f, 175f, 800f, .8f, 1.75f, zero, atmosphere, target,
        wind, .1f, 1.03f, 10f, 1.32f, .308f, false, TurretIncrement.MOA_QUARTER)
    fun truingInput(mode: TruingMode) = TruingInput(profile(DragModel.G7), targetDistanceMeters = 400f,
        observedElevationMil = 1.3f, turretIncrement = TurretIncrement.MOA_QUARTER, atmosphere = atmosphere, mode = mode)

    suspend fun sniperCases(dispatcher: kotlinx.coroutines.CoroutineDispatcher) = buildJsonObject {
        put("literalZero", encode(zero)); put("literalAtmosphere", encode(atmosphere))
        put("literalTarget", encode(target)); put("literalWind", encode(wind))
        for (drag in listOf(DragModel.G1, DragModel.G7)) {
            val p = profile(drag)
            put("profile-${drag.name}", encode(p))
            put("sync-${drag.name}", encode(sync(drag)))
            val useCase = CalculateSniperSolutionUseCase(dispatcher)
            put("rawSuspend-${drag.name}", encode(raw(useCase, drag)))
            put("profileSuspend-${drag.name}", encode(useCase(p, zero, atmosphere, target, wind)))
            val z = ZeroParameters(zeroDistanceMeters = 300f, sightHeightMeters = .04445f,
                zeroTemperatureCelsius = 40f, zeroStationPressureHpa = 650f)
            put("vectorLiteral-${drag.name}", encode(z))
            put("vectorLegacySimple-${drag.name}", encode(VectorBallisticsEngine.solveBoreVector(z, 800f, drag, p.ballisticCoefficient)))
            put("vectorDryAdapter-${drag.name}", encode(VectorBallisticsEngine.solveBoreVectorAtDryZeroAtmosphere(z, 800f, drag, p.ballisticCoefficient)))
            val complex = z.copy(level = ZeroingLevel.COMPLEX, zeroCrosswindMps = 3f,
                zeroRelativeHumidityPercent = 65f, zeroLookAngleDegrees = 5f, zeroAzimuthDegrees = 35f,
                zeroLatitudeDegrees = 32f, zeroOffsetElevationMeters = .02f, zeroOffsetWindageMeters = -.01f)
            put("vectorComplexLiteral-${drag.name}", encode(complex))
            put("vectorComplex-${drag.name}", encode(VectorBallisticsEngine.solveBoreVector(complex, 800f, drag,
                p.ballisticCoefficient, .01134f, .0078232f, 10f)))
        }
        for (mode in TruingMode.entries) {
            val input = truingInput(mode)
            put("truingLiteral-${mode.name}", encode(input))
            put("truing-${mode.name}", encode(ValidateTrajectoryTruingUseCase(dispatcher)(input)))
        }
    }

    fun wezInputs(terrain: Boolean) = WezUncertainties(muzzleVelocitySdFps = 17f, rangeErrorSdPercent = 1.3f,
        windSpeedSdMps = 1.1f, windAngleSdDegrees = 12f, riflePrecisionMoa = .8f, cantErrorSdDegrees = .7f,
        downrangeWindSdMps = 1.7f, ballisticCoefficientSdPercent = 1.2f, powderTempSdFahrenheit = 2f,
        stationPressureSdHpa = 2.5f, inclinationSdDegrees = .4f, azimuthSdDegrees = 1.5f,
        precisionBasis = PrecisionInputBasis.EXTREME_SPREAD_5_SHOT, aimingMethod = AimingMethod.TURRET_DIAL,
        targetAspectAngleDegrees = 15f, terrainClutterEnabled = terrain)
    val wezTarget = TargetDimensions(TargetGeometryType.NATO_E_TYPE, 50f, 100f, aspectAngleDegrees = 15f)

    suspend fun wezCases(dispatcher: kotlinx.coroutines.CoroutineDispatcher): JsonObject = withFixtureLocale { buildJsonObject {
        val nominal = sync(DragModel.G7)
        put("nominal", encode(nominal)); put("target", encode(wezTarget)); put("distanceMeters", encode(650f))
        put("nominalWindSpeedMps", encode(4.47f))
        for (terrain in listOf(false, true)) {
            val u = wezInputs(terrain)
            put("uncertainties-$terrain", encode(u))
            for (seed in listOf(42L, 731L)) {
                put("seed-$terrain-$seed", encode(seed))
                val result = MonteCarloWezSimulator.simulate(nominal, 650f, wezTarget, u, 4.47f, seed)
                validateWez(result)
                put("sync-$terrain-$seed", encode(result))
            }
            val routed = SimulateWezHitProbabilityUseCase(dispatcher)(nominal, 650f, wezTarget, u)
            validateWez(routed)
            put("suspend-$terrain-42", encode(routed))
        }
    } }

    private suspend fun <T> withFixtureLocale(block: suspend () -> T): T {
        val previous = Locale.getDefault()
        return try { Locale.setDefault(Locale.US); block() } finally { Locale.setDefault(previous) }
    }

    private fun validateWez(result: WezSimulationResult) {
        check(result.totalRounds > 0)
        check(result.impactCoordinatesPacked.size == result.totalRounds * 2)
        check(result.distanceCurve.isEmpty())
        check(result.javaClass.declaredFields.filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic }
            .map { it.name }.toSet() == setOf("totalRounds", "hitsCount", "hitProbabilityPercent", "dangerSpaceMeters",
                "primaryMissFactor", "elevationSpreadCm", "windageSpreadCm", "hitRatioText", "impactCoordinatesPacked",
                "sensitivityAttribution", "wilsonInterval", "ellipse50", "ellipse90", "horizontalPareto", "verticalPareto", "distanceCurve"))
    }

    /** Every stored field has its declared type; floating data preserves signed zero and raw bits. */
    fun encode(value: Any?): JsonElement = when (value) {
        null -> JsonNull
        is Float -> buildJsonObject { put("type", "Float"); put("rawBits", value.toRawBits()) }
        is Double -> buildJsonObject { put("type", "Double"); put("rawBits", value.toRawBits().toString()) }
        is FloatArray -> buildJsonObject {
            put("type", "FloatArray"); put("size", value.size)
            put("rawBits", JsonArray(value.map { JsonPrimitive(it.toRawBits()) }))
        }
        is String -> buildJsonObject { put("type", "String"); put("value", value) }
        is Int -> buildJsonObject { put("type", "Int"); put("value", value) }
        is Long -> buildJsonObject { put("type", "Long"); put("value", value.toString()) }
        is Boolean -> buildJsonObject { put("type", "Boolean"); put("value", value) }
        is Enum<*> -> buildJsonObject { put("type", value.javaClass.name); put("value", value.name) }
        is List<*> -> buildJsonObject { put("type", "List"); put("size", value.size); put("values", JsonArray(value.map(::encode))) }
        else -> buildJsonObject {
            check(value.javaClass.name.startsWith("com.eli.ballisticspec.")) { "Unexpected stored type ${value.javaClass}" }
            put("type", value.javaClass.name)
            put("fields", buildJsonObject {
                for (field in value.javaClass.declaredFields.filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic }.sortedBy { it.name }) {
                    field.isAccessible = true
                    put(field.name, buildJsonObject { put("declaredType", field.type.name); put("value", encode(field.get(value))) })
                }
            })
        }
    }

    fun frozen(): JsonObject {
        val bytes = checkNotNull(javaClass.getResourceAsStream(RESOURCE)).use { it.readBytes() }
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02X".format(it.toInt() and 255) }
        assertEquals("immutable pre-repair compatibility fixture", FIXTURE_SHA256, sha)
        return Json.parseToJsonElement(bytes.decodeToString()).jsonObject
    }
}
