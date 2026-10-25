package com.eli.ballisticspec.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.data.database.TargetDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Actual Room/SQLite evidence; the mismatched DTO mirrors shape, not VM-to-Room E2E. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfflineFirstShotTimerDraftRoomTest {
    private lateinit var db: TargetDatabase
    private lateinit var repo: OfflineFirstShotTimerRepository
    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TargetDatabase::class.java).allowMainThreadQueries().build()
        repo = OfflineFirstShotTimerRepository(db.shotTimerDao(), Dispatchers.IO)
    }
    @After fun cleanup() { if (::db.isInitialized) db.close() }
    @Test fun matchingSessionIdsRoundTripAndClearPreservesSavedRows() = runBlocking {
        val saved = draftInput("saved"); val draft = draftInput("draft")
        assertEquals(Result.Success(Unit), repo.saveSession(saved)); assertEquals(Result.Success(Unit), repo.saveDraft(draft))
        assertEquals(draft.copy(isDraft = true), repo.getLatestDraftStream().first())
        assertEquals(Result.Success(Unit), repo.clearDraft()); assertNull(repo.getLatestDraftStream().first())
        assertEquals(saved, repo.getSessionsStream().first().single())
    }
    @Test fun replacementFailureAfterClearDoesNotSilentlyCertifyAtomicity() = runBlocking {
        repo.saveDraft(draftInput("prior")); val bad = draftInput("replacement").copy(shots = draftInput("missing-parent").shots)
        assertEquals(Result.Error(DataError.LocalDatabase.WRITE_FAILED), repo.saveDraft(bad))
        assertNull("Actual SQL characterization: previous clear survives replacement transaction failure", repo.getLatestDraftStream().first())
        assertNull(repo.getSessionByIdStream("replacement").first())
    }
    @Test fun mismatchedParentAndShotSessionIdsCannotBeReportedAsSaved() = runBlocking {
        val mismatched = draftInput("vm-new-parent").copy(shots = draftInput("service-stage").shots)
        assertEquals(Result.Error(DataError.LocalDatabase.WRITE_FAILED), repo.saveSession(mismatched))
        assertTrue(repo.getSessionsStream().first().isEmpty()); assertNull(repo.getSessionByIdStream("vm-new-parent").first())
    }
}
