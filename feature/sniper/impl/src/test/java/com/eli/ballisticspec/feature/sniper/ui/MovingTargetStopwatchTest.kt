package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.ble.*
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/** Fixed model-conformance references: broadside R * angle / divisor / seconds.
 * Divisors are app-declared 1000 MIL and rounded 3437.75 MOA; not field accuracy.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MovingTargetStopwatchTest {
    private val dispatcher = StandardTestDispatcher()
    private val profiles = MutableStateFlow<ShootingProfile?>(null)
    private val bleData = MutableStateFlow<BlePeripheralData?>(null)
    private lateinit var vm: SniperViewModel
    private val clock = FakeClock()
    private class FakeClock : MovingTargetClock {
        var wall = 100000L
        var elapsed = 0L
        var hook: (() -> Unit)? = null
        private fun read(value: Long): Long { val h = hook; hook = null; h?.invoke(); return value }
        override fun wallTimeMillis() = read(wall)
        override fun elapsedRealtimeMillis() = read(elapsed)
        fun advance(ms: Long) { wall += ms; elapsed += ms }
    }
    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        val observe: ObserveActiveProfileUseCase = mockk()
        val sensor: DeviceSensorRepository = mockk()
        val ble: BlePeripheralRepository = mockk()
        every { observe() } returns profiles
        every { sensor.observeSensors() } returns emptyFlow()
        every { ble.liveData } returns bleData
        vm = SniperViewModel(observe, mockk(relaxed = true), GetReticleDefinitionsUseCase(),
            sensor, mockk(relaxed = true), dispatcher, blePeripheralRepository = ble)
        vm.stopwatchClock = clock
    }
    @After fun teardown() { vm.onAction(SniperUiAction.ResetStopwatch); Dispatchers.resetMain() }
    private fun prepare(range: Float = 500f, angle: Float = 2f) {
        vm.onAction(SniperUiAction.UpdateDistance(range))
        vm.onAction(SniperUiAction.UpdateStopwatchSubtension(angle))
    }
    private fun TestScope.start() { runCurrent(); vm.onAction(SniperUiAction.ToggleStopwatch); runCurrent() }
    private fun TestScope.tick(ms: Long) { clock.advance(ms); advanceTimeBy(50); runCurrent() }
    private fun TestScope.observeTwoSeconds() { prepare(); start(); tick(2000); vm.onAction(SniperUiAction.ToggleStopwatch) }
    private fun speed(expected: Double, tolerance: Double = 1e-6) = assertEquals(expected, vm.uiState.value.estimatedTargetSpeedMps.toDouble(), tolerance)

    private fun observeTest(block: suspend TestScope.() -> Unit) = runTest(dispatcher) { try { block() } finally { vm.onAction(SniperUiAction.ResetStopwatch) } }
    @Test fun declaredMilReference() = observeTest { observeTwoSeconds(); speed(.5) }
    @Test fun queuedStartIncludesActionTime() = observeTest {
        runCurrent(); prepare(); clock.advance(100)
        vm.onAction(SniperUiAction.ToggleStopwatch); clock.advance(100); runCurrent(); tick(1900)
        assertEquals(2f, vm.uiState.value.stopwatchElapsedSeconds, 2e-7f)
    }
    @Test fun exactStopIncludesUntickedTail() = observeTest {
        prepare(); start(); tick(2000); clock.advance(37); vm.onAction(SniperUiAction.ToggleStopwatch)
        assertEquals(2.037f, vm.uiState.value.stopwatchElapsedSeconds, 2e-7f); speed(.49091801669121254, 6e-8)
    }
    @Test fun forwardWallJumpDoesNotChangeInterval() = observeTest {
        prepare(); start(); clock.wall += 60000; tick(2000)
        assertEquals(2f, vm.uiState.value.stopwatchElapsedSeconds, 2e-7f); speed(.5)
    }
    @Test fun backwardWallJumpDoesNotChangeInterval() = observeTest {
        prepare(); start(); clock.wall -= 60000; tick(2000)
        assertEquals(2f, vm.uiState.value.stopwatchElapsedSeconds, 2e-7f); speed(.5)
    }
    @Test fun pausedTimeIsExcludedAndResumePreservesMilliseconds() = observeTest {
        prepare(); start(); tick(2000); clock.advance(37); vm.onAction(SniperUiAction.ToggleStopwatch)
        clock.advance(5000); vm.onAction(SniperUiAction.ToggleStopwatch); runCurrent(); tick(1000)
        vm.onAction(SniperUiAction.ToggleStopwatch)
        assertEquals(3.037f, vm.uiState.value.stopwatchElapsedSeconds, 2e-7f)
    }
    @Test fun longPauseCarryAvoidsFloatReconstruction() = observeTest {
        prepare(); start(); tick(16777217); vm.onAction(SniperUiAction.ToggleStopwatch)
        clock.advance(5000); vm.onAction(SniperUiAction.ToggleStopwatch); runCurrent(); clock.advance(1)
        vm.onAction(SniperUiAction.ToggleStopwatch)
        assertEquals((16777218.0 / 1000).toFloat().toRawBits(), vm.uiState.value.stopwatchElapsedSeconds.toRawBits())
    }
    @Test fun resetDuringOldTickCannotRepublish() = observeTest {
        prepare(); start(); clock.hook = { vm.onAction(SniperUiAction.ResetStopwatch) }; tick(2000)
        assertFalse(vm.uiState.value.isStopwatchRunning)
        assertEquals(0f, vm.uiState.value.stopwatchElapsedSeconds, 0f); speed(0.0, 0.0)
    }
    @Test fun rapidStopStartUsesNewGeneration() = observeTest {
        prepare(); start(); tick(1000); clock.advance(37); vm.onAction(SniperUiAction.ToggleStopwatch)
        vm.onAction(SniperUiAction.ToggleStopwatch); vm.onAction(SniperUiAction.ResetStopwatch)
        runCurrent(); tick(50); assertEquals(0f, vm.uiState.value.stopwatchElapsedSeconds, 0f)
        vm.onAction(SniperUiAction.ToggleStopwatch); runCurrent(); tick(2000); speed(.5)
    }
    @Test fun stoppedSubtensionRefreshesAndRangeRefreshes() = observeTest {
        observeTwoSeconds(); vm.onAction(SniperUiAction.UpdateStopwatchSubtension(4f)); speed(1.0)
        vm.onAction(SniperUiAction.UpdateDistance(1000f)); speed(2.0)
    }
    @Test fun stoppedReticleAndProfileChangesUseActualUnit() = observeTest {
        observeTwoSeconds(); vm.onAction(SniperUiAction.UpdateDistance(1000f))
        vm.onAction(SniperUiAction.UpdateStopwatchSubtension(4f))
        val moa = vm.uiState.value.reticleDefinitions.first { it.unit == AngularCorrectionUnit.MOA }
        vm.onAction(SniperUiAction.SelectReticle(moa.id)); speed(.5817758708457567, 1e-7)
        vm.onAction(SniperUiAction.UpdateStopwatchSubtension(13.751f)); speed(2.0)
        profiles.value = ShootingProfile(id="moving",title="Moving",distanceYards=100f,caliberName="308_WIN",
            unitSymbol="INCHES",turretIncrementName="MIL_TENTH",rifleName="Rifle",bulletGrain="175",velocityFps="2600",defaultReticleId="mil_dot")
        runCurrent(); speed(6.8755)
    }
    @Test fun stoppedStepCardMatchAndStageRefresh() = observeTest {
        observeTwoSeconds(); vm.onAction(SniperUiAction.AdjustDistanceStep(500f)); speed(1.0)
        vm.onAction(SniperUiAction.AddRangeCardTarget("Moving", 600f, 0f))
        vm.onAction(SniperUiAction.SelectRangeCardTarget(vm.uiState.value.rangeCardTargets.single().id)); speed(.6)
        vm.onAction(SniperUiAction.LoadMatchStageTargets(listOf(TargetEntry(id="entry",cardId="card",label="Match",distanceMeters=800f))))
        speed(.8)
        vm.onAction(SniperUiAction.AddStageTarget(StageTarget(id="T3",name="T3: 650m",distanceMeters=650f)))
        vm.onAction(SniperUiAction.SelectStageTarget("T3")); speed(.65)
    }
    @Test fun stoppedBleCollectorRefreshesBothRangeRoutes() = observeTest {
        observeTwoSeconds(); bleData.value = BlePeripheralData(deviceName="fixture", targetRangeMeters=1000f); runCurrent(); speed(1.0)
        vm.onAction(SniperUiAction.AddRangeCardTarget("One", 400f, 0f))
        bleData.value = BlePeripheralData(deviceName="fixture", targetRangeMeters=800f); runCurrent(); speed(.8)
    }
    @Test fun invalidRangeAngleAndOverflowRemainUnavailable() = observeTest {
        observeTwoSeconds()
        val stateField = SniperViewModel::class.java.getDeclaredField("_uiState").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val mutableState = stateField.get(vm) as MutableStateFlow<SniperUiState>
        for (range in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, 0f, -1f)) {
            vm.onAction(SniperUiAction.UpdateDistance(range))
            assertEquals(500f, vm.uiState.value.targetInput.distanceMeters, 0f)
            speed(.5)
            mutableState.value = vm.uiState.value.copy(
                targetInput = vm.uiState.value.targetInput.copy(distanceMeters = range)
            )
            vm.onAction(SniperUiAction.UpdateStopwatchSubtension(2f))
            assertTrue(vm.uiState.value.estimatedTargetSpeedMps.isNaN())
            vm.onAction(SniperUiAction.UpdateDistance(500f))
            assertEquals(500f, vm.uiState.value.targetInput.distanceMeters, 0f)
            speed(.5)
        }
        vm.onAction(SniperUiAction.UpdateDistance(500f))
        for (angle in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, 0f, -1f)) {
            vm.onAction(SniperUiAction.UpdateStopwatchSubtension(angle)); assertTrue(vm.uiState.value.estimatedTargetSpeedMps.isNaN())
        }
        prepare(Float.MAX_VALUE, Float.MAX_VALUE); assertTrue(vm.uiState.value.estimatedTargetSpeedMps.isNaN())
        prepare(); speed(.5)
    }
    @Test fun fiftyMillisecondsUnavailableAndFiftyOneValid() = observeTest {
        prepare(); start(); tick(50); assertTrue(vm.uiState.value.estimatedTargetSpeedMps.isNaN())
        clock.advance(1); vm.onAction(SniperUiAction.ToggleStopwatch); speed(1000.0 / 51, 2e-6)
    }
    @Test fun runningAndInvalidApplyPreserveTargetHeadingAndDialog() = observeTest {
        vm.onAction(SniperUiAction.UpdateMovingTarget(3f,45f)); vm.onAction(SniperUiAction.SetMovingTargetDialogVisible(true))
        prepare(); start(); tick(2000); vm.onAction(SniperUiAction.ApplyEstimatedSpeedToTarget)
        assertEquals(3f,vm.uiState.value.targetInput.targetSpeedMps,0f)
        assertEquals(45f,vm.uiState.value.targetInput.targetHeadingDegrees,0f); assertTrue(vm.uiState.value.showMovingTargetDialog)
        vm.onAction(SniperUiAction.ToggleStopwatch); vm.onAction(SniperUiAction.UpdateStopwatchSubtension(Float.NaN))
        vm.onAction(SniperUiAction.ApplyEstimatedSpeedToTarget)
        assertEquals(3f,vm.uiState.value.targetInput.targetSpeedMps,0f)
        assertEquals(45f,vm.uiState.value.targetInput.targetHeadingDegrees,0f); assertTrue(vm.uiState.value.showMovingTargetDialog)
    }
    @Test fun validStoppedApplyUsesBroadsideAndDismisses() = observeTest {
        observeTwoSeconds(); vm.onAction(SniperUiAction.SetMovingTargetDialogVisible(true))
        vm.onAction(SniperUiAction.ApplyEstimatedSpeedToTarget)
        assertEquals(.5f,vm.uiState.value.targetInput.targetSpeedMps,1e-6f)
        assertEquals(90f,vm.uiState.value.targetInput.targetHeadingDegrees,0f); assertFalse(vm.uiState.value.showMovingTargetDialog)
    }
    @Test fun existingSmallSpeedPolicyAndResetArePreserved() = observeTest {
        observeTwoSeconds(); prepare(50f); vm.onAction(SniperUiAction.SetMovingTargetDialogVisible(true))
        vm.onAction(SniperUiAction.ApplyEstimatedSpeedToTarget); assertTrue(vm.uiState.value.showMovingTargetDialog)
        vm.onAction(SniperUiAction.ResetStopwatch); assertEquals(0f,vm.uiState.value.stopwatchElapsedSeconds,0f); speed(0.0,0.0)
    }
}
