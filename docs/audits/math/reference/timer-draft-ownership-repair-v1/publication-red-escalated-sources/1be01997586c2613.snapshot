package com.eli.ballisticspec.shottimer.service

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiAction
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Entered writes may serialize Clear/B; only publication is immediately invalidated. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShotTimerDraftOwnershipWaitAwareV2Test {
    private fun resetLate(vmStop: Boolean, recreated: Boolean = false, recording: Boolean = false) =
        ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
            val a = f.stage(); val gate = f.holdStage(a.first().sessionId)
            if (!recording) { if (vmStop) f.stopVm() else f.stopService(); f.awaitGate(gate) }
            if (recreated) { f.vm.unbindController(); f.vm = f.newViewModel() }
            val from = f.currentViewModelTrace().size
            f.reset()
            assertEquals(TimerState.Idle, f.service.timerState.value)
            assertEquals(TimerState.Idle, f.ready().timerState)
            f.drain()
            val pendingStale = f.currentViewModelTrace().drop(from).any { it is TimerState.Stopped && it.splits == a }
            // Never require Clear completion while A is held after actual write entry.
            gate.release.complete(Unit); f.settle(); f.evidence("wait-aware-reset-vm=$vmStop-recreated=$recreated")
            assertFalse(pendingStale)
            assertFalse(f.currentViewModelTrace().drop(from).any { it is TimerState.Stopped && it.splits == a })
            assertNull(f.repo.draft.value); assertEquals(TimerState.Idle, f.ready().timerState)
        }
    @Test fun resetRejectsLateServiceWrite() = resetLate(false)
    @Test fun resetRejectsLateActualViewModelStopWrite() = resetLate(true)
    @Test fun recreatedViewModelResetRejectsPreviousOwnerWrite() = resetLate(true, recreated = true)
    @Test fun resetDuringRecordingRejectsStopWrite() = resetLate(false, recording = true)

    private fun replacement(vmStop: Boolean) = ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
        val a = f.stage(); val gate = f.holdStage(a.first().sessionId)
        if (vmStop) f.stopVm() else f.stopService(); f.awaitGate(gate)
        val b = f.stage(false)
        assertEquals(b, (f.ready().timerState as TimerState.Recording).currentSplits)
        f.stopService(); assertEquals(b, (f.ready().timerState as TimerState.Stopped).splits)
        val from = f.uiTrace.size; f.drain()
        gate.release.complete(Unit); f.settle(); f.evidence("wait-aware-B-vm=$vmStop")
        assertFalse(f.uiTrace.drop(from).any { it is TimerState.Stopped && it.splits == a })
        assertEquals(b, f.repo.draft.value!!.shots); assertEquals(b, (f.ready().timerState as TimerState.Stopped).splits)
    }
    @Test fun replacementBRejectsLateServiceA() = replacement(false)
    @Test fun replacementBRejectsLateActualViewModelStopA() = replacement(true)

    @Test fun releasedAIsNotPublishedWhileClearIsHeld() = ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
        val a = f.stage(); val gate = f.holdStage(a.first().sessionId); f.stopService(); f.awaitGate(gate)
        val clear = WaitAwareV2DraftWriteGate { true }; f.repo.clearGate = clear
        val from = f.uiTrace.size; f.reset(); assertEquals(TimerState.Idle, f.ready().timerState)
        // Release A before awaiting Clear entry: valid serialization must reach this boundary.
        gate.release.complete(Unit); f.awaitDraftCompletion(gate); f.awaitGate(clear); f.drain()
        val stale = f.uiTrace.drop(from).any { it is TimerState.Stopped && it.splits == a }
        val heldState = f.ready().timerState
        clear.release.complete(Unit); f.settle(); f.evidence("wait-aware-held-clear")
        assertFalse(stale); assertEquals(TimerState.Idle, heldState); assertNull(f.repo.draft.value)
    }
    @Test fun actualViewModelStopHasOneWriterWithMatchingParentIds() = ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
        val a = f.stage(); f.stopVm(); f.settle()
        assertEquals("VM Stop must use one persistence writer", 1, f.repo.entries.size)
        val payload = f.repo.entries.single(); assertEquals(a, payload.shots)
        assertTrue(payload.shots.all { it.sessionId == payload.id })
    }
    @Test fun successfulSaveUsesMatchingImmutableParentAndShotIds() = ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
        val a = f.stage(); f.stopService(); f.settle()
        f.vm.onAction(ShotTimerUiAction.SaveSession("saved A", "raw notes", null)); f.drain(); f.settle()
        val payload = f.repo.saved.single(); assertEquals(a, payload.shots)
        assertTrue("Save parent must match retained shot FKs", payload.shots.all { it.sessionId == payload.id })
        assertEquals("raw notes", payload.notes); assertNull(f.repo.draft.value)
    }
    @Test fun oldSuccessfulSaveCompletionKeepsNewRecordingOwner() = ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
        val a = f.stage(); f.stopService(); f.settle()
        val gate = WaitAwareV2DraftWriteGate { true }; f.repo.saveGate = gate
        f.vm.onAction(ShotTimerUiAction.SaveSession("saved A", "notes", null)); f.drain(); f.awaitGate(gate)
        val payload = f.repo.saved.single(); val b = f.stage(false); assertEquals(a, payload.shots)
        gate.release.complete(Unit); f.settle(); f.evidence("wait-aware-late-save")
        assertTrue(f.ready().timerState is TimerState.Recording)
        assertEquals(b, (f.ready().timerState as TimerState.Recording).currentSplits)
        assertEquals(a, payload.shots)
    }
    @Test fun stoppedSnapshotIsImmutableAndRestartPreservesValidDraft() = ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
        val a = f.stage(); f.stopService(); f.settle(); val draft = f.repo.draft.value!!
        assertEquals(a, draft.shots); assertEquals(902L, draft.totalTimeMillis); assertEquals(300L, draft.averageSplitMillis)
        assertTrue(draft.shots.all { it.sessionId == draft.id })
        f.stage(false); assertEquals(draft, f.repo.draft.value); assertEquals(a, draft.shots)
    }
    @Test fun idleRecreationRestoresExactValidSnapshot() = ShotTimerDraftOwnershipWaitAwareV2Fixture().use { f ->
        val a = f.stage(); f.stopService(); f.settle(); val draft = f.repo.draft.value!!
        f.vm.unbindController(); f.vm = f.newViewModel(bind = false); f.drain()
        assertEquals(a, f.ready().splits); assertEquals(902L, f.ready().metrics.totalTimeMs)
        assertEquals(602L, f.ready().metrics.firstShotMs); assertEquals(300L, f.ready().metrics.avgSplitMs)
        assertEquals(draft.parTimeMillis, f.ready().parTimeMillis); assertEquals(draft.operatingMode, f.ready().operatingMode)
    }
}
