package com.eli.ballisticspec.domain.test

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CooperativeCancellationProbeTest {

    @Test
    fun uncancelledLoopCompletesAllStepsAndRecordsExactHitCount() = runTest {
        val probe = CooperativeCancellationProbe()
        var completedSteps = 0

        for (step in 1..20) {
            probe.recordHit { coroutineContext.ensureActive() }
            completedSteps++
        }

        assertEquals(20, probe.hits)
        assertEquals(20, completedSteps)
        assertFalse(probe.cancelTriggered)
    }

    @Test
    fun cancellationAtConfiguredHitEscapesAndHaltsSubsequentIterations() = runTest {
        lateinit var worker: Job
        val probe = CooperativeCancellationProbe(cancelOnHit = 5) {
            worker.cancel()
        }
        var completedSteps = 0
        var caughtCancellation = false

        worker = launch {
            try {
                for (step in 1..20) {
                    probe.recordHit { coroutineContext.ensureActive() }
                    completedSteps++
                }
            } catch (e: CancellationException) {
                caughtCancellation = true
                throw e
            }
        }
        worker.join()

        assertTrue(worker.isCancelled)
        assertTrue(probe.cancelTriggered)
        assertTrue(caughtCancellation)
        assertEquals(5, probe.hits)
        assertEquals(4, completedSteps)
    }

    @Test
    fun rejectsNonPositiveCancelThreshold() {
        assertFailsWith<IllegalArgumentException> {
            CooperativeCancellationProbe(cancelOnHit = 0)
        }
        assertFailsWith<IllegalArgumentException> {
            CooperativeCancellationProbe(cancelOnHit = -3)
        }
    }
}
