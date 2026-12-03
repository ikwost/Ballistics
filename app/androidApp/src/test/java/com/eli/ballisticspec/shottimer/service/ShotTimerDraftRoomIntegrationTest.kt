package com.eli.ballisticspec.shottimer.service

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.di.TestMetroApplication
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiAction
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Actual PCM -> service -> VM/use cases -> OfflineFirst repository -> Room. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = TestMetroApplication::class)
class ShotTimerDraftRoomIntegrationTest {
    @Test fun actualViewModelStopUsesSingleMatchedParentRoomDraft() = ShotTimerDraftOwnershipRoomIntegrationFixture().use { f ->
        val a = f.stage(); f.stopVm(); f.settle()
        assertEquals(1, f.repo.entries.size)
        val draft = runBlocking { withTimeout(5000) { f.repo.real.getLatestDraftStream().first() } }!!
        assertEquals(a, draft.shots); assertEquals(a.first().sessionId, draft.id)
        assertEquals(902L, draft.totalTimeMillis); assertEquals(602L, draft.firstShotMillis)
        assertEquals(300L, draft.averageSplitMillis); assertEquals(800L, draft.parTimeMillis)
        assertEquals(.8f, draft.sensitivityThreshold, 0f); assertEquals(100, draft.echoLockoutMs)
        assertEquals(RangeEnvironment.OUTDOOR_FAST, draft.rangeEnvironment)
        assertEquals(TimerOperatingMode.LIVE_FIRE, draft.operatingMode)
    }
    @Test fun actualViewModelSavePromotesExistingStageWithImmutableShotsAndNoDraft() = ShotTimerDraftOwnershipRoomIntegrationFixture().use { f ->
        val a = f.stage(); f.stopService(); f.settle()
        f.vm.onAction(ShotTimerUiAction.SaveSession("saved A", "raw notes A", null)); f.drain(); f.settle()
        val saved = runBlocking { withTimeout(5000) { f.repo.real.getSessionsStream().first() } }
        assertEquals("Actual successful Room Save", 1, saved.size)
        val result = saved.single(); assertEquals(a.first().sessionId, result.id); assertEquals(a, result.shots)
        assertEquals("saved A", result.title); assertEquals("raw notes A", result.notes)
        assertEquals(902L, result.totalTimeMillis); assertEquals(602L, result.firstShotMillis)
        assertEquals(300L, result.averageSplitMillis); assertEquals(300L, result.bestSplitMillis); assertEquals(300L, result.worstSplitMillis)
        assertFalse(result.isDraft)
        assertNull(runBlocking { f.repo.real.getLatestDraftStream().first() })
        assertEquals(TimerState.Idle, f.ready().timerState)
        f.stage(false); assertEquals(result, runBlocking { f.repo.real.getSessionsStream().first().single() })
    }
    @Test fun repeatedActualViewModelStopHasOneWriter() = ShotTimerDraftOwnershipRoomIntegrationFixture().use { f ->
        val a = f.stage(); f.stopVm(); f.stopVm(); f.settle()
        assertEquals(1, f.repo.entries.size)
        assertEquals(a, runBlocking { f.repo.real.getLatestDraftStream().first() }!!.shots)
    }
    @Test fun admittedClearSurvivesDestroyingItsViewModel() = ShotTimerDraftOwnershipRoomIntegrationFixture().use { f ->
        f.stage(); f.stopService(); f.settle()
        val clear = RoomIntegrationDraftWriteGate { true }; f.repo.clearGate = clear
        f.reset(); f.awaitGate(clear); f.destroyViewModels()
        clear.release.complete(Unit); f.settle()
        assertNull(runBlocking { withTimeout(5000) { f.repo.real.getLatestDraftStream().first() } })
        assertEquals(TimerState.Idle, f.service.timerState.value)
    }
}
