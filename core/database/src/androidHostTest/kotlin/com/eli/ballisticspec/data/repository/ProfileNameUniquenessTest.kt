package com.eli.ballisticspec.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.database.createDatabase
import com.eli.ballisticspec.data.mapper.toEntity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class ProfileNameUniquenessTest {
    private fun profile(id: String, title: String) = ShootingProfile(
        id, title, 100f, "CAL_308_WIN", "INCHES", "MOA_QUARTER", "Rifle", "175", "2800",
        timestampEpochMillis = if (id == "a") 1000 else 2000
    )
    private fun fixture(reopen: Boolean = false, block: suspend (TargetDatabase, TargetDatabase) -> Unit) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "n-${UUID.randomUUID()}.db"
        assertTrue(context.getDatabasePath(name).absolutePath.length < 240)
        val a = TargetDatabase.createDatabase(context, name)
        val b = TargetDatabase.createDatabase(context, name)
        var originalOpen = true
        try { runBlocking { withTimeout(20_000) { withContext(Dispatchers.IO) {
            a.openHelper.writableDatabase; b.openHelper.writableDatabase; block(a, b)
            if (reopen) {
                val expected = repo(a).getShootingProfiles().first()
                b.close(); a.close(); originalOpen = false
                val fresh = TargetDatabase.createDatabase(context, name)
                try {
                    assertEquals(expected, repo(fresh).getShootingProfiles().first())
                    assertEquals(expected.single { it.isActive }, repo(fresh).activeProfile.first())
                } finally { fresh.close() }
            }
        } } } } finally {
            if (originalOpen) { b.close(); a.close() }
            context.deleteDatabase(name)
        }
    }
    private fun repo(db: TargetDatabase) = OfflineFirstTargetRepository(db.targetDao(), Dispatchers.IO)
    private suspend fun race(a: TargetDatabase, b: TargetDatabase, x: ShootingProfile, y: ShootingProfile) = coroutineScope {
        val readyA = CompletableDeferred<Unit>(); val readyB = CompletableDeferred<Unit>(); val go = CompletableDeferred<Unit>()
        val first = async(Dispatchers.IO) { readyA.complete(Unit); go.await(); repo(a).saveShootingProfile(x) }
        val second = async(Dispatchers.IO) { readyB.complete(Unit); go.await(); repo(b).saveShootingProfile(y) }
        readyA.await(); readyB.await(); go.complete(Unit); listOf(first.await(), second.await())
    }
    @Test fun nameRace() = fixture(reopen = true) { a, b ->
        val results = race(a, b, profile("a", "  Cafe\u0301  "), profile("b", "CAF\u00c9"))
        assertEquals(1, results.count { it is Result.Success })
        assertEquals(listOf(DataError.LocalDatabase.DUPLICATE_PROFILE_TITLE), results.filterIsInstance<Result.Error<DataError.LocalDatabase>>().map { it.error })
        val rows = repo(a).getShootingProfiles().first()
        assertEquals(1, rows.size); assertEquals(rows.single(), repo(b).activeProfile.first())
    }
    @Test fun conflictEdit() = fixture { a, _ ->
        val first = profile("a", "First"); val second = profile("b", "Second")
        assertEquals(Result.Success(Unit), repo(a).saveShootingProfile(first))
        assertEquals(Result.Success(Unit), repo(a).saveShootingProfile(second))
        assertEquals(Result.Error(DataError.LocalDatabase.DUPLICATE_PROFILE_TITLE), repo(a).saveShootingProfile(first.copy(title = " SECOND ", notes = "must not persist")))
        assertEquals(listOf(second.copy(isActive = true), first), repo(a).getShootingProfiles().first())
        assertEquals(second.copy(isActive = true), repo(a).activeProfile.first())
    }
    @Test fun directDao() = fixture { a, _ ->
        a.targetDao().replaceActiveProfile(profile("a", "Alpha").toEntity())
        val failure = runCatching { a.targetDao().upsertTargetAnalysis(profile("b", " ALPHA ").toEntity().copy(normalizedProfileTitle = "forged")) }.exceptionOrNull()
        assertNotNull("Direct DAO application writes must enforce normalized uniqueness", failure)
        assertEquals("a", repo(a).getShootingProfiles().first().single().id)
    }
    @Test fun sameIdAndSessions() = fixture { a, _ ->
        val original = profile("a", "Caf\u00e9")
        assertEquals(Result.Success(Unit), repo(a).saveShootingProfile(original))
        val edited = original.copy(title = "CAFE\u0301", notes = "edited")
        repeat(2) { assertEquals(Result.Success(Unit), repo(a).saveShootingProfile(edited)) }
        a.targetDao().upsertTargetAnalysis(profile("s1", "Caf\u00e9").toEntity().copy(isSession = true, isActive = false))
        a.targetDao().upsertTargetAnalysis(profile("s2", "Caf\u00e9").toEntity().copy(isSession = true, isActive = false))
        assertEquals(listOf(edited.copy(isActive = true)), repo(a).getShootingProfiles().first())
        assertEquals(2, a.targetDao().getTargetSessionsStream().first().size)
    }
    @Test fun indexBackstop() = fixture { a, _ ->
        assertEquals(Result.Success(Unit), repo(a).saveShootingProfile(profile("a", "Alpha")))
        val before = repo(a).getShootingProfiles().first()
        val failure = runCatching {
            // Deliberately bypass the wrapper to verify the actual unique index, not its precheck.
            a.targetDao().insertTargetAnalysis(profile("b", "ALPHA").toEntity().copy(normalizedProfileTitle = "alpha"))
        }.exceptionOrNull()
        assertTrue(generateSequence(failure) { it.cause }.any { it is android.database.sqlite.SQLiteConstraintException })
        assertEquals(before, repo(a).getShootingProfiles().first())
        assertEquals(before.single(), repo(a).activeProfile.first())
    }
    @Test fun invalidNames() = fixture { a, _ ->
        val original = profile("a", "Valid")
        assertEquals(Result.Success(Unit), repo(a).saveShootingProfile(original))
        listOf("   ", "x".repeat(51)).forEach { invalid ->
            assertEquals(Result.Error(DataError.LocalDatabase.WRITE_FAILED), repo(a).saveShootingProfile(profile("b", invalid)))
            assertEquals(listOf(original.copy(isActive = true)), repo(a).getShootingProfiles().first())
            assertEquals(original.copy(isActive = true), repo(a).activeProfile.first())
        }
    }
    @Test fun distinctRace() = fixture { a, b ->
        assertTrue(race(a, b, profile("a", "A B"), profile("b", "A  B")).all { it is Result.Success })
        assertEquals(2, repo(a).getShootingProfiles().first().size)
        assertEquals(1, a.targetDao().getTargetAnalysesStream().first().count { it.isActive })
    }
}