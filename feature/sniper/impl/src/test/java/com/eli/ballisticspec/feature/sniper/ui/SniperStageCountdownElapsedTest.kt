package com.eli.ballisticspec.feature.sniper.ui

import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Delay
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import kotlin.coroutines.CoroutineContext

/** Accepted elapsed-time policy through real ViewModel actions and held coroutine dispatch. */
@OptIn(ExperimentalCoroutinesApi::class, InternalCoroutinesApi::class)
class SniperStageCountdownElapsedTest {
    private val scheduler = TestCoroutineScheduler()
    private val delegate = StandardTestDispatcher(scheduler)
    private val main = HeldDispatchDispatcher(delegate)
    private val store = ViewModelStore()
    private lateinit var model: SniperViewModel

    /** Hold actual coroutine resumptions while the virtual delay clock continues advancing. */
    private class HeldDispatchDispatcher(private val delegate: TestDispatcher) : CoroutineDispatcher(), Delay {
        var held = false
        private val pending = ArrayDeque<Pair<CoroutineContext, Runnable>>()
        val pendingCount get() = pending.size
        override fun dispatch(context: CoroutineContext, block: Runnable) {
            if (held) pending.addLast(context to block) else delegate.dispatch(context, block)
        }
        override fun scheduleResumeAfterDelay(timeMillis: Long, continuation: CancellableContinuation<Unit>) =
            (delegate as Delay).scheduleResumeAfterDelay(timeMillis, continuation)
        override fun invokeOnTimeout(timeMillis: Long, block: Runnable, context: CoroutineContext): DisposableHandle =
            (delegate as Delay).invokeOnTimeout(timeMillis, block, context)
        fun release() {
            held = false
            while (pending.isNotEmpty()) {
                val (context, block) = pending.removeFirst()
                delegate.dispatch(context, block)
            }
        }
    }

    @Before fun setUp() {
        Dispatchers.setMain(main)
        val profiles = mockk<ObserveActiveProfileUseCase>()
        val sensors = mockk<DeviceSensorRepository>()
        // No profile/sensor emissions: exercise the real timer without unrelated solver work.
        every { profiles() } returns emptyFlow()
        every { sensors.observeSensors() } returns emptyFlow()
        model = SniperViewModel(profiles, mockk(), GetReticleDefinitionsUseCase(), sensors, mockk(), delegate, stageCountdownClock = object : StageCountdownClock {
            override fun elapsedRealtimeMillis() = scheduler.currentTime
        })
        store.put("countdown", model)
        scheduler.runCurrent()
    }

    @After fun tearDown() {
        store.clear()
        main.release()
        scheduler.runCurrent()
        Dispatchers.resetMain()
    }

    private fun state(seconds: Int?, running: Boolean) {
        assertEquals("remaining at virtual ${scheduler.currentTime}ms", seconds, model.uiState.value.stageTimerSecondsRemaining)
        assertEquals("running at virtual ${scheduler.currentTime}ms", running, model.uiState.value.isStageTimerRunning)
    }
    private fun elapse(millis: Long) { scheduler.advanceTimeBy(millis); scheduler.runCurrent() }
    private fun start() { model.onAction(SniperUiAction.ToggleStageTimer); scheduler.runCurrent() }

    @Test fun ninetyDistinctOneSecondTicksCompleteAtZeroAndStayThere() {
        state(null, false)
        start()
        state(90, true)
        for (tick in 1..90) {
            elapse(999)
            state(91 - tick, true)
            elapse(1)
            state(90 - tick, tick < 90)
        }
        elapse(90_000)
        state(0, false)
    }

    @Test fun fractionalPausePreserves750MillisAndResumeUsesRemaining250Millis() {
        start()
        elapse(1_750)
        state(89, true)
        model.onAction(SniperUiAction.ToggleStageTimer)
        state(89, false)
        elapse(30_000)
        state(89, false)
        start()
        elapse(249)
        state(89, true)
        elapse(1)
        state(88, true)
    }

    @Test fun twoHalfSecondsAcrossPauseConsumeOneSecond() {
        start()
        elapse(500)
        model.onAction(SniperUiAction.ToggleStageTimer)
        elapse(30_000)
        start()
        elapse(499)
        state(90, true)
        elapse(1)
        state(89, true)
    }

    @Test fun resetCancelsOldTickAndRestartHasOnlyOneNewCadence() {
        start()
        elapse(1_750)
        model.onAction(SniperUiAction.ResetStageTimer)
        state(90, false)
        start()
        elapse(250) // Cancelled old job would have decremented here.
        state(90, true)
        elapse(749)
        state(90, true)
        elapse(1)
        state(89, true)
        model.onAction(SniperUiAction.ResetStageTimer)
        elapse(100_000)
        state(90, false)
    }

    @Test fun toggleAtCompletedZeroDoesNotReloadOrGoNegative() {
        start()
        elapse(90_000)
        state(0, false)
        start()
        state(0, false)
        elapse(5_000)
        state(0, false)
        model.onAction(SniperUiAction.ResetStageTimer)
        state(90, false)
    }

    @Test fun pauseBeforeLaunchDispatchPreventsAnyLateTick() {
        model.onAction(SniperUiAction.ToggleStageTimer)
        model.onAction(SniperUiAction.ToggleStageTimer)
        state(90, false)
        elapse(100_000)
        state(90, false)
    }

    @Test fun resetBeforeLaunchDispatchPreventsAnyLateTick() {
        model.onAction(SniperUiAction.ToggleStageTimer)
        model.onAction(SniperUiAction.ResetStageTimer)
        state(90, false)
        elapse(100_000)
        state(90, false)
    }

    @Test fun singleDelayedWakeAt5100MillisPublishes85AndAlignsNextBoundary() {
        start()
        main.held = true
        elapse(5_100)
        state(90, true)
        assertEquals("Exactly one real delayed continuation is waiting", 1, main.pendingCount)
        main.release()
        scheduler.runCurrent()
        state(85, true)
        elapse(899)
        state(85, true)
        elapse(1)
        state(84, true)
    }

    @Test fun delayedInitialLaunchCountsFromSynchronousActionTime() {
        main.held = true
        model.onAction(SniperUiAction.ToggleStageTimer)
        state(90, true)
        elapse(5_100)
        main.release()
        scheduler.runCurrent()
        state(85, true)
    }

    @Test fun pauseAfterDeadlineStopsAtZeroWithoutWaitingForHeldWake() {
        start()
        main.held = true
        elapse(90_500)
        state(90, true)
        model.onAction(SniperUiAction.ToggleStageTimer)
        state(0, false)
        main.release()
        scheduler.runCurrent()
        state(0, false)
    }

    @Test fun clearingViewModelStoreCancelsPendingCountdownWrites() {
        start()
        elapse(1_750)
        state(89, true)
        val beforeClear = model.uiState.value
        store.clear()
        elapse(100_000)
        assertEquals("Cleared owner must not publish a delayed tick or completion", beforeClear, model.uiState.value)
    }

    @Test fun repeatedQuarterSecondRunsPreserveFractionsAcrossLongPauses() {
        start()
        repeat(3) {
            elapse(250)
            model.onAction(SniperUiAction.ToggleStageTimer)
            state(90, false)
            elapse(30_000)
            start()
        }
        elapse(249)
        state(90, true)
        elapse(1)
        state(89, true)
    }

    @Test fun resetAndRestartWhileOldWakeHeldCannotPublishStaleRemaining() {
        start()
        main.held = true
        elapse(5_100)
        assertEquals(1, main.pendingCount)
        model.onAction(SniperUiAction.ResetStageTimer)
        state(90, false)
        model.onAction(SniperUiAction.ToggleStageTimer)
        main.release()
        scheduler.runCurrent()
        state(90, true)
        elapse(999)
        state(90, true)
        elapse(1)
        state(89, true)
    }

    @Test fun clearingOwnerWhileWakeHeldPreventsLatePublication() {
        start()
        main.held = true
        elapse(5_100)
        assertEquals(1, main.pendingCount)
        val beforeClear = model.uiState.value
        store.clear()
        main.release()
        scheduler.runCurrent()
        elapse(100_000)
        assertEquals(beforeClear, model.uiState.value)
    }
}
