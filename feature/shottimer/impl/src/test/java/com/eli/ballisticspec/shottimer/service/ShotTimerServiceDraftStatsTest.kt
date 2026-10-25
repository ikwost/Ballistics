package com.eli.ballisticspec.shottimer.service

import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShotTimerServiceDraftStatsTest {
    private lateinit var savedDraft: CompletableDeferred<ShotTimerSession>
    private lateinit var repository: ShotTimerRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        savedDraft = CompletableDeferred()
        repository = mockk(relaxed = true)
        coEvery { repository.saveDraft(any()) } coAnswers {
            savedDraft.complete(firstArg())
            Result.Success(Unit)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun oneShotDraftHasDrawTimeButNoIntershotSplits() = runBlocking {
        val draft = saveDraftFor(longArrayOf(1_450L), longArrayOf(1_450L))
        assertEquals(1_450L, draft.totalTimeMillis)
        assertEquals(1_450L, draft.firstShotMillis)
        assertEquals(0L, draft.averageSplitMillis)
        assertEquals(0L, draft.bestSplitMillis)
        assertEquals(0L, draft.worstSplitMillis)
        assertEquals(1_450L, draft.shots.single().splitTimeMillis)
    }

    @Test
    fun twoShotDraftHasOneIntershotInterval() = runBlocking {
        val draft = saveDraftFor(longArrayOf(1_200L, 1_450L), longArrayOf(1_200L, 250L))
        assertEquals(1_450L, draft.totalTimeMillis)
        assertEquals(1_200L, draft.firstShotMillis)
        assertEquals(250L, draft.averageSplitMillis)
        assertEquals(250L, draft.bestSplitMillis)
        assertEquals(250L, draft.worstSplitMillis)
    }

    @Test
    fun fourShotDraftMatchesLiveSplitMetrics() = runBlocking {
        val draft = saveDraftFor(
            longArrayOf(1_200L, 1_450L, 1_800L, 2_000L),
            longArrayOf(1_200L, 250L, 350L, 200L)
        )
        assertEquals(2_000L, draft.totalTimeMillis)
        assertEquals(1_200L, draft.firstShotMillis)
        assertEquals(266L, draft.averageSplitMillis)
        assertEquals(200L, draft.bestSplitMillis)
        assertEquals(350L, draft.worstSplitMillis)
        assertEquals(listOf(1_200L, 250L, 350L, 200L), draft.shots.map { it.splitTimeMillis })
    }

    @Test
    fun zeroIntervalsRemainZeroRatherThanBecomingDrawTime() = runBlocking {
        val draft = saveDraftFor(
            longArrayOf(1_000L, 1_000L, 1_001L),
            longArrayOf(1_000L, 0L, 1L)
        )
        assertEquals(0L, draft.averageSplitMillis)
        assertEquals(0L, draft.bestSplitMillis)
        assertEquals(1L, draft.worstSplitMillis)
    }

    @Test
    fun postBeepZeroShotStopKeepsStoppedStateWithoutDraft() {
        val controller = Robolectric.buildService(ShotTimerService::class.java).create()
        try {
            val service = controller.get()
            service.shotTimerRepositoryProvider = { repository }
            service.calculateShotSplitsProvider = { CalculateShotSplitsUseCase() }
            field(service, "startBeepNanoTime", 1L)
            (service.timerState as kotlinx.coroutines.flow.MutableStateFlow<TimerState>).value =
                TimerState.Recording(0L, 0, emptyList())

            service.stopTimerStage()

            val stopped = service.timerState.value as TimerState.Stopped
            assertEquals(0, stopped.shotCount)
            coVerify(exactly = 0) { repository.saveDraft(any()) }
        } finally {
            controller.destroy()
        }
    }

    private suspend fun saveDraftFor(absolute: LongArray, split: LongArray): ShotTimerSession {
        val controller = Robolectric.buildService(ShotTimerService::class.java).create()
        try {
            val service = controller.get()
            service.shotTimerRepositoryProvider = { repository }
            service.calculateShotSplitsProvider = { CalculateShotSplitsUseCase() }
            val shots = absolute.indices.map { index ->
                ShotRecord(
                    id = "shot-${index + 1}",
                    sessionId = "fixture-session",
                    shotNumber = index + 1,
                    splitTimeMillis = split[index],
                    absoluteTimeMillis = absolute[index]
                )
            }
            @Suppress("UNCHECKED_CAST")
            val serviceShots = field(service, "shotsList") as CopyOnWriteArrayList<ShotRecord>
            serviceShots.addAll(shots)
            field(service, "cachedSplitsSnapshot", shots)
            field(service, "startBeepNanoTime", 1L)
            (service.timerState as kotlinx.coroutines.flow.MutableStateFlow<TimerState>).value =
                TimerState.Recording(absolute.last(), shots.size, shots)

            service.stopTimerStage()
            val draft = withTimeout(5_000L) { savedDraft.await() }
            assertEquals(shots, draft.shots)
            return draft
        } finally {
            controller.destroy()
        }
    }

    private fun field(service: ShotTimerService, name: String): Any? {
        val field = ShotTimerService::class.java.getDeclaredField(name)
        field.isAccessible = true
        return field.get(service)
    }

    private fun field(service: ShotTimerService, name: String, value: Any) {
        val field = ShotTimerService::class.java.getDeclaredField(name)
        field.isAccessible = true
        field.set(service, value)
    }
}
