package com.eli.ballisticspec.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.data.database.TargetDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfflineFirstShotTimerAtomicDraftRoomTest {
    private fun room(block: suspend (OfflineFirstShotTimerRepository) -> Unit) {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), TargetDatabase::class.java).allowMainThreadQueries().build()
        try { runBlocking { withTimeout(5000) { block(OfflineFirstShotTimerRepository(db.shotTimerDao(), Dispatchers.IO)) } } } finally { db.close() }
    }
    @Test fun actualSqlReplacementFailureRollsBackPriorDraft() = room { repo ->
        val prior = draftInput("prior"); assertEquals(Result.Success(Unit), repo.saveDraft(prior))
        // Valid parent/shot identity, but actual SQL profile FK fails inside upsert.
        val invalid = draftInput("replacement").copy(fkProfileId = "nonexistent-profile")
        assertEquals(Result.Error(DataError.LocalDatabase.WRITE_FAILED), repo.saveDraft(invalid))
        assertEquals(prior.copy(isDraft = true), repo.getLatestDraftStream().first())
        assertNull(repo.getSessionByIdStream("replacement").first())
    }
    @Test fun malformedMultipleParentsRejectedWithoutLosingValidDraft() = room { repo ->
        val prior = draftInput("prior"); repo.saveDraft(prior)
        val bad = draftInput("bad").copy(shots = listOf(draftInput("bad").shots.first(), draftInput("other").shots.last()))
        assertEquals(Result.Error(DataError.LocalDatabase.WRITE_FAILED), repo.saveDraft(bad))
        assertEquals(Result.Error(DataError.LocalDatabase.WRITE_FAILED), repo.saveSession(bad))
        assertEquals(prior.copy(isDraft = true), repo.getLatestDraftStream().first())
        assertTrue(repo.getSessionsStream().first().isEmpty())
    }
    @Test fun matchedStagePromotionKeepsEveryShotFieldAndSavedRowAfterClear() = room { repo ->
        val a = draftInput("A"); repo.saveDraft(a)
        assertEquals(Result.Success(Unit), repo.saveSession(a.copy(title = "saved A", notes = "raw notes")))
        assertNull(repo.getLatestDraftStream().first())
        assertEquals(a.copy(title = "saved A", notes = "raw notes"), repo.getSessionsStream().first().single())
        repo.clearDraft(); assertEquals(a.shots, repo.getSessionsStream().first().single().shots)
    }
}
