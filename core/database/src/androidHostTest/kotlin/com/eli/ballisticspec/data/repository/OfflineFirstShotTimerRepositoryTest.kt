package com.eli.ballisticspec.data.repository

import app.cash.turbine.test
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.data.dao.ShotTimerDao
import com.eli.ballisticspec.data.entity.ShotRecordEntity
import com.eli.ballisticspec.data.entity.ShotTimerSessionEntity
import com.eli.ballisticspec.data.entity.ShotTimerSessionWithShots
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstShotTimerRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val dao: ShotTimerDao = mockk(relaxed = true)
    private lateinit var repository: OfflineFirstShotTimerRepository

    @Before
    fun setup() {
        repository = OfflineFirstShotTimerRepository(
            shotTimerDao = dao,
            ioDispatcher = testDispatcher
        )
    }

    @Test
    fun testGetSessionsStreamMapsCorrectly() = runTest(testDispatcher) {
        val sessionEntity = ShotTimerSessionEntity(
            id = "s1",
            title = "Test Drill",
            timestampEpochMillis = 1000L,
            totalTimeMillis = 2500L,
            shotCount = 2,
            firstShotMillis = 1500L,
            averageSplitMillis = 1000L,
            bestSplitMillis = 1000L,
            worstSplitMillis = 1000L,
            parTimeMillis = 3000L,
            sensitivityThreshold = 0.80f,
            echoLockoutMs = 100,
            rangeEnvironmentName = RangeEnvironment.OUTDOOR_FAST.name,
            operatingModeName = TimerOperatingMode.LIVE_FIRE.name,
            fkProfileId = null,
            profileName = null,
            fkTargetAnalysisId = null,
            isDraft = false,
            notes = "Test Note",
            stageTimeLimitMillis = 30_000L
        )
        val shot1 = ShotRecordEntity("r1", "s1", 1, 1500L, 1500L, 0.9f)
        val shot2 = ShotRecordEntity("r2", "s1", 2, 1000L, 2500L, 0.85f)

        every { dao.getSessionsStream() } returns flowOf(
            listOf(ShotTimerSessionWithShots(sessionEntity, listOf(shot1, shot2)))
        )

        repository.getSessionsStream().test {
            val sessions = awaitItem()
            assertEquals(1, sessions.size)
            val first = sessions[0]
            assertEquals("s1", first.id)
            assertEquals("Test Drill", first.title)
            assertEquals(30_000L, first.stageTimeLimitMillis)
            assertEquals(2, first.shots.size)
            assertEquals(1500L, first.shots[0].splitTimeMillis)
            assertEquals(1000L, first.shots[1].splitTimeMillis)
            awaitComplete()
        }
    }

    @Test
    fun testSaveSessionCallsDao() = runTest(testDispatcher) {
        val session = ShotTimerSession(
            id = "s1",
            title = "Drill",
            timestampEpochMillis = 1000L,
            totalTimeMillis = 1000L,
            shotCount = 1,
            firstShotMillis = 1000L,
            averageSplitMillis = 0L,
            bestSplitMillis = 0L,
            worstSplitMillis = 0L,
            shots = listOf(ShotRecord(id = "r1", sessionId = "s1", shotNumber = 1, splitTimeMillis = 1000L, absoluteTimeMillis = 1000L)),
            stageTimeLimitMillis = 45_000L
        )

        coEvery { dao.upsertSessionWithShots(any(), any()) } returns Unit

        val result = repository.saveSession(session)
        assertEquals(com.eli.ballisticspec.core.model.Result.Success(Unit), result)
        coVerify { dao.upsertSessionWithShots(match { it.id == "s1" && !it.isDraft && it.stageTimeLimitMillis == 45_000L }, match { it.size == 1 }) }
    }

    @Test
    fun testSaveDraftUsesAtomicDaoCompoundOperation() = runTest(testDispatcher) {
        val session = ShotTimerSession(
            id = "draft_1",
            title = "Active Draft",
            timestampEpochMillis = 1000L,
            totalTimeMillis = 1500L,
            shotCount = 1,
            firstShotMillis = 1500L,
            averageSplitMillis = 0L,
            bestSplitMillis = 0L,
            worstSplitMillis = 0L,
            shots = listOf(ShotRecord(id = "r1", sessionId = "draft_1", shotNumber = 1, splitTimeMillis = 1500L, absoluteTimeMillis = 1500L))
        )

        coEvery { dao.clearDraftSessions() } returns Unit
        coEvery { dao.upsertSessionWithShots(any(), any()) } returns Unit

        val result = repository.saveDraft(session)
        assertEquals(com.eli.ballisticspec.core.model.Result.Success(Unit), result)
        coVerify {
            dao.upsertSessionWithShots(match { it.id == "draft_1" && it.isDraft }, match { it.size == 1 })
        }
        coVerify(exactly = 0) { dao.clearDraftSessions() }
    }

    @Test
    fun testClearDraftCallsDao() = runTest(testDispatcher) {
        coEvery { dao.clearDraftSessions() } returns Unit

        val result = repository.clearDraft()
        assertEquals(com.eli.ballisticspec.core.model.Result.Success(Unit), result)
        coVerify { dao.clearDraftSessions() }
    }

    @Test
    fun testDeleteSessionCallsDao() = runTest(testDispatcher) {
        coEvery { dao.deleteSessionWithShots("s1") } returns Unit

        val result = repository.deleteSession("s1")
        assertEquals(com.eli.ballisticspec.core.model.Result.Success(Unit), result)
        coVerify { dao.deleteSessionWithShots("s1") }
    }
}
