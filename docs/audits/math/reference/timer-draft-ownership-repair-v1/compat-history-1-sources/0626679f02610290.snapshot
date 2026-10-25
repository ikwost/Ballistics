package com.eli.ballisticspec.shottimer.service

import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiAction
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Supplements the frozen ownership protocol; no device/acoustic accuracy claim. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShotTimerSaveSnapshotTest {
    @Test fun saveCapturesCurrentControllerBeforeUiCollectorRuns() =
        ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
            val a = f.stage()
            val b = a.mapIndexed { index, shot ->
                shot.copy(sessionId = "current-B", absoluteTimeMillis = if (index == 0) 700L else 1200L,
                    splitTimeMillis = if (index == 0) 700L else 500L)
            }
            val controller = mockk<ShotTimerController>(relaxed = true)
            every { controller.timerState } returns MutableStateFlow<TimerState>(
                TimerState.Stopped(1200L, b.size, b, false))
            every { controller.liveRmsFlow } returns MutableStateFlow(0f)
            f.vm.bindController(controller)
            try {
                // Bind has only queued collection: the rendered state still holds A.
                assertEquals(a, f.ready().splits)
                f.vm.onAction(ShotTimerUiAction.SaveSession("current", "snapshot", null))
                // This fake Save has no held operations; bind collectors remain long-lived.
                f.drain()
                val saved = f.repo.saved.single()
                assertEquals("current-B", saved.id)
                assertEquals(b, saved.shots)
                assertEquals(1200L, saved.totalTimeMillis)
                assertEquals(700L, saved.firstShotMillis)
                assertEquals(500L, saved.averageSplitMillis)
                assertEquals(500L, saved.bestSplitMillis)
                assertEquals(500L, saved.worstSplitMillis)
                assertEquals(2, saved.shotCount)
            } finally {
                f.vm.unbindController()
            }
        }

    @Test fun unboundRestoredSessionUsesRetainedSnapshot() =
        ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
            val a = f.stage()
            f.stopService(); f.settle()
            f.vm.unbindController()
            f.vm = f.newViewModel(bind = false)
            assertTrue(f.ready().timerState is TimerState.Stopped)
            assertEquals(a, f.ready().splits)
            f.vm.onAction(ShotTimerUiAction.SaveSession("restored", "snapshot", null))
            f.settle()
            val saved = f.repo.saved.single()
            assertEquals(a.first().sessionId, saved.id)
            assertEquals(a, saved.shots)
            assertEquals(902L, saved.totalTimeMillis)
            assertEquals(602L, saved.firstShotMillis)
            assertEquals(300L, saved.averageSplitMillis)
            assertNull(f.repo.draft.value)
        }
}
