package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShotTimerUseCasesTest {

    private class FakeShotTimerRepository : ShotTimerRepository {
        private val sessionsFlow = MutableStateFlow<List<ShotTimerSession>>(emptyList())
        private val draftFlow = MutableStateFlow<ShotTimerSession?>(null)
        var saveDraftCalls = 0
        var clearDraftCalls = 0

        override fun getSessionsStream(): Flow<List<ShotTimerSession>> = sessionsFlow

        override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> =
            sessionsFlow.map { list -> list.firstOrNull { it.id == sessionId } }

        override fun getLatestDraftStream(): Flow<ShotTimerSession?> = draftFlow

        override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> {
            saveDraftCalls++
            draftFlow.value = session.copy(isDraft = true)
            return Result.Success(Unit)
        }

        override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> {
            val saved = session.copy(isDraft = false)
            sessionsFlow.value = sessionsFlow.value.filterNot { it.id == saved.id } + saved
            if (draftFlow.value?.id == saved.id) {
                draftFlow.value = null
            }
            return Result.Success(Unit)
        }

        override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> {
            sessionsFlow.value = sessionsFlow.value.filterNot { it.id == sessionId }
            return Result.Success(Unit)
        }

        override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> {
            clearDraftCalls++
            draftFlow.value = null
            return Result.Success(Unit)
        }

        fun emitRawDraft(draft: ShotTimerSession?) {
            draftFlow.value = draft
        }
    }

    private fun sampleSession(
        id: String = "sess-1",
        shotCount: Int = 2,
        stageTimeLimitMillis: Long? = 30_000L
    ): ShotTimerSession {
        val shots = (1..shotCount).map { idx ->
            ShotRecord(
                id = "$id-shot-$idx",
                sessionId = id,
                shotNumber = idx,
                splitTimeMillis = if (idx == 1) 1200L else 350L,
                absoluteTimeMillis = 1200L + (idx - 1) * 350L
            )
        }
        return ShotTimerSession(
            id = id,
            title = "Steel Challenge",
            timestampEpochMillis = 123456L,
            totalTimeMillis = shots.lastOrNull()?.absoluteTimeMillis ?: 0L,
            shotCount = shots.size,
            firstShotMillis = shots.firstOrNull()?.absoluteTimeMillis ?: 0L,
            averageSplitMillis = if (shots.size > 1) 350L else 0L,
            bestSplitMillis = if (shots.size > 1) 350L else 0L,
            worstSplitMillis = if (shots.size > 1) 350L else 0L,
            parTimeMillis = 3500L,
            drillPreset = DrillPreset.STEEL_CHALLENGE,
            shots = shots,
            stageTimeLimitMillis = stageTimeLimitMillis
        )
    }

    @Test
    fun calculateShotSplitsHandlesEmptySingleAndMultiShot() {
        val calc = CalculateShotSplitsUseCase()

        assertEquals(
            CalculateShotSplitsUseCase.SplitMetrics(0L, 0L, 0L, 0L, 0L),
            calc.calculate(emptyList())
        )

        val single = listOf(ShotRecord(sessionId = "s", shotNumber = 1, splitTimeMillis = 1100L, absoluteTimeMillis = 1100L))
        assertEquals(
            CalculateShotSplitsUseCase.SplitMetrics(1100L, 1100L, 0L, 0L, 0L),
            calc.calculate(single)
        )

        val multi = listOf(
            ShotRecord(sessionId = "s", shotNumber = 1, splitTimeMillis = 1100L, absoluteTimeMillis = 1100L),
            ShotRecord(sessionId = "s", shotNumber = 2, splitTimeMillis = 250L, absoluteTimeMillis = 1350L),
            ShotRecord(sessionId = "s", shotNumber = 3, splitTimeMillis = 450L, absoluteTimeMillis = 1800L)
        )
        assertEquals(
            CalculateShotSplitsUseCase.SplitMetrics(
                totalTimeMs = 1800L,
                firstShotMs = 1100L,
                avgSplitMs = 350L,
                bestSplitMs = 250L,
                worstSplitMs = 450L
            ),
            calc.calculate(multi)
        )
    }

    @Test
    fun observeLatestDraftFiltersZeroShotDraftsAndPreservesStageTimeLimitMillis() = runTest {
        val repo = FakeShotTimerRepository()
        val observeDraft = ObserveLatestShotTimerDraftUseCase(repo)

        repo.emitRawDraft(sampleSession(id = "empty-draft", shotCount = 0, stageTimeLimitMillis = 30_000L))
        assertNull("0-shot draft must never surface as restorable", observeDraft().first())

        val valid = sampleSession(id = "valid-draft", shotCount = 2, stageTimeLimitMillis = 45_000L)
        repo.emitRawDraft(valid)
        val restored = observeDraft().first()
        assertEquals(45_000L, restored?.stageTimeLimitMillis)
        assertEquals(2, restored?.shots?.size)
    }

    @Test
    fun draftOwnershipFencesStaleSavesRestoreAndClearIfOwned() = runTest {
        val repo = FakeShotTimerRepository()
        val saveDraft = SaveShotTimerDraftUseCase(repo)
        val clearDraft = ClearShotTimerDraftUseCase(repo)
        val saveSession = SaveShotTimerSessionUseCase(repo)
        val observeDraft = ObserveLatestShotTimerDraftUseCase(repo)
        val ownership = observeDraft.ownership

        val oldOwner = ownership.invalidate()
        val newOwner = ownership.invalidate()

        // Stale owner cannot write draft
        val sessionA = sampleSession(id = "a", stageTimeLimitMillis = 30_000L)
        saveDraft.saveOwned(oldOwner, sessionA)
        assertEquals(0, repo.saveDraftCalls)
        assertNull(observeDraft().first())

        // Stale owner ifCurrent / restoreIfAllowed are blocked
        var staleCallbackRan = false
        ownership.ifCurrent(oldOwner) { staleCallbackRan = true }
        assertFalse(staleCallbackRan)
        ownership.restoreIfAllowed(sessionA) { staleCallbackRan = true }
        assertFalse(staleCallbackRan)

        // Current owner saves draft and re-enables restoration
        saveDraft.saveOwned(newOwner, sessionA)
        assertEquals(1, repo.saveDraftCalls)
        assertEquals(30_000L, observeDraft().first()?.stageTimeLimitMillis)

        var restoreRan = false
        ownership.restoreIfAllowed(sessionA) { restoreRan = true }
        assertTrue(restoreRan)

        // clearIfOwned ignores stale owner, succeeds for current owner
        assertNull(clearDraft.clearIfOwned(oldOwner))
        assertEquals(0, repo.clearDraftCalls)

        val cleared = clearDraft.clearIfOwned(newOwner)
        assertEquals(Result.Success(Unit), cleared)
        assertEquals(1, repo.clearDraftCalls)
        assertNull(observeDraft().first())

        // saveSession preserves stageTimeLimitMillis end-to-end
        val finalSession = sampleSession(id = "final", stageTimeLimitMillis = 25_000L)
        assertEquals(Result.Success(Unit), saveSession(finalSession))
        assertEquals(25_000L, repo.getSessionByIdStream("final").first()?.stageTimeLimitMillis)
    }
}
