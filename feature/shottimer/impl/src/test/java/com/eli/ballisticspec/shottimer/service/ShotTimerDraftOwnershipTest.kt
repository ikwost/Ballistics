package com.eli.ballisticspec.shottimer.service

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiAction
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShotTimerDraftOwnershipTest {
    private fun await(gate: DraftWriteGate) = runBlocking { withTimeout(5000) { gate.entered.await() } }
    @Test fun realPcmStopPreservesExactStageSnapshot() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); f.stopService(); f.repo.awaitCommits(1); f.drain()
        val snapshot = f.repo.commits.first(); assertEquals(a, snapshot.shots); assertEquals(a.first().sessionId, snapshot.id)
        assertEquals(902L, snapshot.totalTimeMillis); assertEquals(602L, snapshot.firstShotMillis)
        assertEquals(300L, snapshot.averageSplitMillis); assertEquals(300L, snapshot.bestSplitMillis); assertEquals(300L, snapshot.worstSplitMillis)
        assertEquals(800L, snapshot.parTimeMillis); assertEquals(.8f, snapshot.sensitivityThreshold, 0f); assertEquals(100, snapshot.echoLockoutMs)
        assertEquals(RangeEnvironment.OUTDOOR_FAST, snapshot.rangeEnvironment); assertEquals(TimerOperatingMode.LIVE_FIRE, snapshot.operatingMode)
        assertEquals(DrillPreset.FREE_PRACTICE, snapshot.drillPreset); assertTrue(snapshot.isDraft)
        assertEquals("Free Practice (2 shots)", snapshot.title); assertEquals(2, snapshot.shotCount)
        assertTrue(snapshot.timestampEpochMillis > 0); assertNull(snapshot.fkProfileId); assertNull(snapshot.fkTargetAnalysisId)
        assertNull(snapshot.profileName); assertEquals("", snapshot.notes)
        val b = f.stage(false); assertTrue(a.map { it.sessionId }.toSet().intersect(b.map { it.sessionId }.toSet()).isEmpty())
        assertEquals(a, snapshot.shots)
    }
    @Test fun actualViewModelStopPreservesRawParentMismatchFinding() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); f.stopVm(); f.repo.awaitEntries(2); f.repo.awaitCommits(2); f.drain()
        val payload = f.repo.entries.single { it.id != a.first().sessionId }
        assertEquals(a, payload.shots); assertNotEquals(payload.id, payload.shots.first().sessionId)
        assertEquals(902L, payload.totalTimeMillis); assertEquals(300L, payload.averageSplitMillis)
    }
    @Test fun postBeepNoShotStopPersistsNoDraft() = ShotTimerDraftOwnershipFixture().use { f ->
        f.begin(); f.tick(100); f.stopService(); val stopped = f.service.timerState.value as TimerState.Stopped
        assertEquals(500L, stopped.totalTimeMillis); assertEquals(0, stopped.shotCount); assertTrue(f.repo.entries.isEmpty()); assertNull(f.repo.draft.value)
    }
    @Test fun preBeepAbortReturnsIdleWithoutDraft() = ShotTimerDraftOwnershipFixture().use { f ->
        f.vm.onAction(ShotTimerUiAction.SelectDelayMode(StartDelayMode.FIXED_2S)); f.vm.onAction(ShotTimerUiAction.StartTimer); f.drain(); f.tick(100)
        f.stopService(); assertEquals(TimerState.Idle, f.service.timerState.value); assertTrue(f.repo.entries.isEmpty()); assertNull(f.read("wakeLock"))
        assertFalse((f.read("stageJob") as Job).isActive)
    }
    private fun resetLate(vmWrite: Boolean) = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); val gate = f.holdStage(a.first().sessionId, vmWrite)
        if (vmWrite) f.stopVm() else f.stopService(); await(gate)
        f.reset(); val traceStart = f.uiTrace.size; assertTrue(f.repo.clears > 0)
        gate.release.complete(Unit); f.drain(); f.repo.awaitCommits(if (vmWrite) 3 else 2); f.drain()
        f.evidence("late-write-after-reset-vm=$vmWrite")
        assertFalse("No old Stopped transition after Reset", f.uiTrace.drop(traceStart).any { it is TimerState.Stopped && it.splits == a })
        assertNull("Reset must invalidate old draft", f.repo.draft.value); assertEquals(TimerState.Idle, f.ready().timerState)
    }
    @Test fun resetThenLateServiceDraftCannotRestoreStageA() = resetLate(false)
    @Test fun resetThenLateViewModelDraftCannotRestoreStageA() = resetLate(true)
    @Test fun resetDuringRecordingDoesNotResurrectItsStopDraft() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); val gate = f.holdStage(a.first().sessionId); f.reset(); await(gate); assertTrue(f.repo.clears > 0)
        val from = f.uiTrace.size; gate.release.complete(Unit); f.drain(); f.repo.awaitCommits(1); f.drain()
        f.evidence("reset-during-recording-released-stop-draft")
        assertFalse(f.uiTrace.drop(from).any { it is TimerState.Stopped && it.splits == a }); assertNull(f.repo.draft.value)
    }
    private fun newest(vmWrite: Boolean) = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); val gate = f.holdStage(a.first().sessionId, vmWrite)
        if (vmWrite) f.stopVm() else f.stopService(); await(gate)
        val b = f.stage(false); f.stopService(); f.repo.awaitCommits(if (vmWrite) 2 else 1); f.drain()
        assertEquals(b, f.repo.draft.value!!.shots); gate.release.complete(Unit); f.drain(); f.repo.awaitCommits(if (vmWrite) 3 else 2); f.drain()
        f.evidence("B-then-late-A-vm=$vmWrite")
        assertEquals("Latest B only", b, f.repo.draft.value!!.shots)
    }
    @Test fun stageBCommitThenLateServiceStageACannotReplaceB() = newest(false)
    @Test fun stageBCommitThenLateViewModelStageACannotReplaceB() = newest(true)
    @Test fun queuedOldStopDoesNotReadStageBSplits() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); f.vm.onAction(ShotTimerUiAction.StopTimer)
        // B starts synchronously before queued Main Stop body; this variant never seeds B state.
        f.binder.startTimerStage(0, .8f, 100, 800, RangeEnvironment.OUTDOOR_FAST, TimerOperatingMode.LIVE_FIRE, null, DrillPreset.FREE_PRACTICE)
        f.drain(); f.repo.awaitEntries(1)
        val vmPayloads = f.repo.entries.filter { it.id != a.first().sessionId }
        assertTrue("Queued old Stop may capture A or skip; cannot fabricate later-stage splits", vmPayloads.all { it.shots == a })
        println("queued Stop observed VM payloads=${vmPayloads.map { it.shots }}")
    }
    @Test fun newViewModelResetRejectsOldViewModelPendingDraft() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); val gate = f.holdStage(a.first().sessionId, true); f.stopVm(); await(gate)
        f.vm.unbindController(); f.vm = f.newViewModel(); f.reset(); val from = f.currentViewModelTrace().size
        gate.release.complete(Unit); f.drain(); f.repo.awaitCommits(3); f.drain()
        f.evidence("new-VM-after-old-VM-release")
        assertFalse(f.currentViewModelTrace().drop(from).any { it is TimerState.Stopped && it.splits == a }); assertNull(f.repo.draft.value)
    }
    @Test fun startedWriteCannotBrieflyRestoreAfterResetWhileClearWaits() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); val gate = f.holdStage(a.first().sessionId); f.stopService(); await(gate)
        val clear = DraftWriteGate { true }; f.repo.clearGate = clear; f.reset(); await(clear)
        val from = f.uiTrace.size; gate.release.complete(Unit); f.drain(); f.repo.awaitCommits(2); f.drain()
        val stale = f.uiTrace.drop(from).any { it is TimerState.Stopped && it.splits == a }
        println("intermediate old Stopped before clear=$stale; current=${f.ready().timerState}")
        clear.release.complete(Unit); f.drain(); val finalNull = f.repo.draft.value == null
        println("final draft NULL=$finalNull; final currentVM=${f.ready().timerState}")
        assertFalse("Transient stale restoration is not cured by final NULL", stale); assertTrue(finalNull)
    }
    @Test fun savePayloadIsImmutableAndSuccessfulSaveLeavesNoDraft() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); f.stopService(); f.repo.awaitCommits(1); f.drain()
        f.vm.onAction(ShotTimerUiAction.SaveSession("saved A", "notes A", null)); f.drain(); f.repo.awaitCommits(2); f.drain()
        val payload = f.repo.saved.single(); assertEquals(a, payload.shots); assertEquals("notes A", payload.notes)
        assertNotEquals(payload.id, payload.shots.first().sessionId); assertNull(f.repo.draft.value)
    }
    @Test fun oldSuccessfulSaveCompletionCannotClearOrResetStageB() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); f.stopService(); f.repo.awaitCommits(1); f.drain()
        val gate = DraftWriteGate { true }; f.repo.saveGate = gate
        f.vm.onAction(ShotTimerUiAction.SaveSession("saved A", "raw note", null)); f.drain(); await(gate)
        val immutable = f.repo.saved.single(); val b = f.stage(false); assertEquals(a, immutable.shots)
        gate.release.complete(Unit); f.drain(); f.repo.awaitEntries(2); f.drain()
        f.evidence("old-saved-A-completion-after-B")
        assertTrue("A save completion must not reset B", f.ready().timerState is TimerState.Recording)
        assertEquals(b, (f.ready().timerState as TimerState.Recording).currentSplits)
    }
    @Test fun restartAlonePreservesValidStoppedDraft() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); f.stopService(); f.repo.awaitCommits(1); f.drain(); val draft = f.repo.draft.value
        f.stage(false); assertEquals(draft, f.repo.draft.value); assertEquals(a, draft!!.shots)
    }
    @Test fun idleViewModelRecreationRestoresExactValidDraft() = ShotTimerDraftOwnershipFixture().use { f ->
        val a = f.stage(); f.stopService(); f.repo.awaitCommits(1); f.drain(); val draft = f.repo.draft.value!!
        f.vm.unbindController()
        // Fresh unbound coordinator starts Idle; actual observer restores the committed draft.
        f.vm = f.newViewModel(bind = false); f.drain()
        assertEquals(a, f.ready().splits); assertEquals(902L, f.ready().metrics.totalTimeMs)
        assertEquals(draft.parTimeMillis, f.ready().parTimeMillis); assertEquals(draft.drillPreset, f.ready().drillPreset)
        assertEquals(draft.sensitivityThreshold, f.ready().sensitivityThreshold, 0f); assertEquals(draft.echoLockoutMs, f.ready().echoLockoutMs)
        assertEquals(draft.rangeEnvironment, f.ready().rangeEnvironment); assertEquals(draft.operatingMode, f.ready().operatingMode)
        assertEquals(602L, f.ready().metrics.firstShotMs); assertEquals(300L, f.ready().metrics.avgSplitMs)
        assertEquals(300L, f.ready().metrics.bestSplitMs); assertEquals(300L, f.ready().metrics.worstSplitMs)
    }
}
