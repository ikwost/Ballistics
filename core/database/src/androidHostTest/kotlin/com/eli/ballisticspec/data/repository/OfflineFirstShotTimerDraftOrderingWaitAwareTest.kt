package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstShotTimerDraftOrderingWaitAwareTest {
    @Test fun preIoClearCompletesImmediatelyAndRejectsEarlierSubmission() = runTest {
        val dao = DeferredShotTimerDaoFixture(); val io = OneHeldIoDispatch(testScheduler)
        val repo = OfflineFirstShotTimerRepository(dao, io); io.holdNext = true
        val a = async(UnconfinedTestDispatcher(testScheduler)) { repo.saveDraft(draftInput("A")) }
        assertTrue(io.entered); assertTrue(dao.trace.isEmpty())
        val clear = async { repo.clearDraft() }; runCurrent()
        // This pre-IO boundary deliberately retains the immediate-completion oracle.
        assertTrue("Pre-IO Clear completes before A release", clear.isCompleted)
        assertEquals(Result.Success(Unit), clear.await()); io.release(); runCurrent()
        withTimeout(5000) { a.await() }; assertTrue(dao.rows.isEmpty())
    }
    private suspend fun TestScope.entered(noncooperative: Boolean, replacement: Boolean) {
        val dao = DeferredShotTimerDaoFixture(); val repo = OfflineFirstShotTimerRepository(dao, StandardTestDispatcher(testScheduler))
        val entry = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        dao.beforeUpsert = { if (it.id == "A") { entry.complete(Unit); if (noncooperative) withContext(NonCancellable) { release.await() } else release.await() } }
        val a = async { repo.saveDraft(draftInput("A")) }; runCurrent(); assertTrue(entry.isCompleted)
        val later = async { if (replacement) repo.saveDraft(draftInput("B", 2000)) else repo.clearDraft() }
        runCurrent() // Later may complete now or remain queued; both are valid.
        release.complete(Unit); runCurrent()
        withTimeout(5000) { assertEquals(Result.Success(Unit), a.await()); assertEquals(Result.Success(Unit), later.await()) }
        println("wait-aware entered noncooperative=$noncooperative replacement=$replacement trace=${dao.trace}; rows=${dao.rows.keys}")
        assertEquals(if (replacement) setOf("B") else emptySet<String>(), dao.rows.keys)
    }
    @Test fun enteredAClearSettlesNull() = runTest { entered(false, false) }
    @Test fun noncooperativeEnteredAClearSettlesNull() = runTest { entered(true, false) }
    @Test fun enteredABReplacementSettlesBOnly() = runTest { entered(false, true) }
    @Test fun noncooperativeEnteredABReplacementSettlesBOnly() = runTest { entered(true, true) }
    @Test fun resetClearIsNotSkippedWhenNewerReplacementFails() = runTest {
        val dao = DeferredShotTimerDaoFixture(); val repo = OfflineFirstShotTimerRepository(dao, StandardTestDispatcher(testScheduler))
        val entry = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        dao.beforeUpsert = { if (it.id == "A") { entry.complete(Unit); withContext(NonCancellable) { release.await() } }; if (it.id == "B") throw IllegalStateException("B failure") }
        val a = async { repo.saveDraft(draftInput("A")) }; runCurrent(); assertTrue(entry.isCompleted)
        val clear = async { repo.clearDraft() }; val b = async { repo.saveDraft(draftInput("B", 2000)) }; runCurrent()
        release.complete(Unit); runCurrent()
        withTimeout(5000) { assertEquals(Result.Success(Unit), a.await()); assertEquals(Result.Success(Unit), clear.await()); assertEquals(Result.Error(DataError.LocalDatabase.WRITE_FAILED), b.await()) }
        assertTrue("Reset still removes invalid A when B fails", dao.rows.isEmpty())
    }
    @Test fun delayedOldClearCannotDeleteLaterSuccessfulB() = runTest {
        val dao = DeferredShotTimerDaoFixture(); val io = OneHeldIoDispatch(testScheduler)
        val repo = OfflineFirstShotTimerRepository(dao, io)
        repo.saveDraft(draftInput("A")); io.holdNext = true
        val clear = async(UnconfinedTestDispatcher(testScheduler)) { repo.clearDraft() }; assertTrue(io.entered)
        val b = async { repo.saveDraft(draftInput("B", 2000)) }; runCurrent()
        // Allow serialization: do not await B while the earlier operation is held.
        io.release(); runCurrent()
        withTimeout(5000) { assertEquals(Result.Success(Unit), clear.await()); assertEquals(Result.Success(Unit), b.await()) }
        assertEquals(setOf("B"), dao.rows.keys)
    }
}
