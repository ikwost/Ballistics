package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.TargetContour
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.spyk
import io.mockk.unmockkObject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

/** Counts actual contour work; predicates, RNG and arithmetic always execute their originals. */
@OptIn(ExperimentalCoroutinesApi::class)
class WezCooperativeCancellationTest {
    @Test fun uncancelledNormalAndTerrainMatchEveryFrozenImpactAndSummary() = runTest {
        val expected = CancellationCompatibility.frozen()
        val actual = CancellationCompatibility.wezCases(StandardTestDispatcher(testScheduler))
        assertEquals(expected.getValue("wez"), actual)
    }
    @Test fun cancelAfterRealPrepareStopsBeforeFirstContains() = cancelAt(0)
    @Test fun cancelAfterRealContains32StopsBeforeContains33() = cancelAt(32)

    private fun cancelAt(afterContains: Int) = runTest {
        val f = CancellationCompatibility
        val nominal = f.sync(DragModel.G7) // Real uncancelled nominal outside the measured WEZ phase.
        val computeDispatcher = StandardTestDispatcher(testScheduler, "wez-compute")
        val workerDispatcher = StandardTestDispatcher(testScheduler, "wez-worker")
        var prepareCalls = 0
        var containsCalls = 0
        var afterCancelCalls = 0
        var marker = false
        var returned = false
        var workerAssigned = false
        lateinit var worker: Job
        mockkObject(TargetContour.Companion)
        try {
            every { TargetContour.prepare(any()) } answers {
                val real = checkNotNull(callOriginal())
                prepareCalls++
                assertEquals(f.wezTarget.type, real.type)
                assertTrue(real.projectedHalfWidthCm > 0.0 && real.halfHeightCm > 0.0)
                val contour = spyk(real)
                every { contour.contains(any(), any()) } answers {
                    if (marker) afterCancelCalls++
                    val actual = callOriginal()
                    containsCalls++
                    if (!marker && afterContains > 0 && containsCalls == afterContains) {
                        marker = true; worker.cancel()
                    }
                    actual
                }
                if (afterContains == 0) { marker = true; worker.cancel() }
                contour
            }
            worker = launch(workerDispatcher, start = CoroutineStart.LAZY) {
                SimulateWezHitProbabilityUseCase(computeDispatcher)(nominal, 650f, f.wezTarget, f.wezInputs(true))
                returned = true
            }
            workerAssigned = true
            worker.start(); runCurrent(); worker.join()
            println("CANCELLATION_WEZ afterContains=$afterContains prepare=$prepareCalls contains=$containsCalls afterCancel=$afterCancelCalls marker=$marker returned=$returned cancelled=${worker.isCancelled}")
            assertTrue("real prepare/contains cancellation marker reached", marker)
            assertEquals(1, prepareCalls)
            assertEquals("REAL CONTOUR WORK continued after cancellation", 0, afterCancelCalls)
            assertEquals(afterContains, containsCalls)
            assertTrue(worker.isCancelled)
            assertFalse(returned)
        } finally {
            if (workerAssigned) worker.cancel()
            unmockkObject(TargetContour.Companion)
        }
    }
}
