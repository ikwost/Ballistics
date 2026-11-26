package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstShotTimerDraftOrderingTest {
    @Test fun clearAfterSubmittedSaveRejectsHeldIoEntry() = runTest {
        val dao = DeferredShotTimerDaoFixture(); val io = OneHeldIoDispatch(testScheduler)
        val repo = OfflineFirstShotTimerRepository(dao, io)
        io.holdNext = true
        val old = async(UnconfinedTestDispatcher(testScheduler)) { repo.saveDraft(draftInput("A")) }
        assertTrue(io.entered); assertTrue(dao.trace.isEmpty())
        val clear = async { repo.clearDraft() }; runCurrent(); assertEquals(Result.Success(Unit), clear.await())
        io.release(); runCurrent(); old.await()
        println("submitted ordering trace=${dao.trace}; rows=${dao.rows.keys}")
        assertTrue("Clear must invalidate earlier submitted save", dao.rows.isEmpty())
    }
    private suspend fun TestScope.started(noncooperative: Boolean, newer: Boolean) {
        val dao = DeferredShotTimerDaoFixture(); val repo = OfflineFirstShotTimerRepository(dao, StandardTestDispatcher(testScheduler))
        val entered = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        dao.beforeUpsert = { if (it.id == "A") { entered.complete(Unit); if (noncooperative) withContext(NonCancellable) { release.await() } else release.await() } }
        val old = async { repo.saveDraft(draftInput("A")) }; runCurrent(); assertTrue(entered.isCompleted)
        if (newer) { val b = async { repo.saveDraft(draftInput("B", 2000)) }; runCurrent(); assertEquals(Result.Success(Unit), b.await()) }
        else { val clear = async { repo.clearDraft() }; runCurrent(); assertEquals(Result.Success(Unit), clear.await()) }
        release.complete(Unit); runCurrent(); old.await()
        println("started noncooperative=$noncooperative newer=$newer trace=${dao.trace}; rows=${dao.rows.keys}")
        if (newer) assertEquals("Only latest B may remain", setOf("B"), dao.rows.keys)
        else assertTrue("No old draft after completed clear", dao.rows.isEmpty())
    }
    @Test fun clearAfterStartedSaveRejectsLateUpsert() = runTest { started(false, false) }
    @Test fun newerDraftThenOlderUpsertCannotReplaceNewest() = runTest { started(false, true) }
    @Test fun noncooperativeStartedWriteRetainsClearOrdering() = runTest { started(true, false) }
    @Test fun successfulDraftPreservesEveryMappedFieldAndShotOrder() = runTest {
        val dao = DeferredShotTimerDaoFixture().apply { reverseRelation = true }
        val repo = OfflineFirstShotTimerRepository(dao, UnconfinedTestDispatcher(testScheduler)); val input = draftInput("A")
        assertEquals(Result.Success(Unit), repo.saveDraft(input))
        val restored = repo.getLatestDraftStream().first()
        assertEquals(input.copy(isDraft = true), restored)
        assertEquals(30_000L, restored?.stageTimeLimitMillis)
        assertEquals(listOf(2, 1), dao.rows.getValue("A").shots.map { it.shotNumber })
    }
    @Test fun ordinaryClearRemovesDraftAndRetainsSavedSession() = runTest {
        val dao = DeferredShotTimerDaoFixture(); val repo = OfflineFirstShotTimerRepository(dao, UnconfinedTestDispatcher(testScheduler))
        val saved = draftInput("saved"); repo.saveSession(saved); repo.saveDraft(draftInput("draft")); repo.clearDraft()
        assertNull(repo.getLatestDraftStream().first()); assertEquals(saved, repo.getSessionsStream().first().single())
    }
    @Test fun writeFailureReturnsErrorAndRecordsActualLossBoundary() = runTest {
        val dao = DeferredShotTimerDaoFixture(); val repo = OfflineFirstShotTimerRepository(dao, UnconfinedTestDispatcher(testScheduler))
        repo.saveDraft(draftInput("prior")); dao.failUpsert = true
        assertEquals(Result.Error(DataError.LocalDatabase.WRITE_FAILED), repo.saveDraft(draftInput("replacement")))
        assertNull("Characterization: prior clear committed before failed upsert", repo.getLatestDraftStream().first())
        println("non-atomic replacement trace=${dao.trace}")
    }
}
