package com.eli.ballisticspec.data.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.data.repository.OfflineFirstTargetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.util.UUID

/** Pre-release policy tests, not recovery tests for historical exported schemas. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class TargetDatabaseMigrationTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val saved = ShootingProfile(
        id = "baseline", title = "Baseline", distanceYards = 91.25f,
        caliberName = "CAL_308_WIN", unitSymbol = "CENTIMETERS",
        turretIncrementName = "MIL_TENTH", rifleName = "Rifle", bulletGrain = "175.5",
        velocityFps = "00812.750", distanceUnitName = "METERS",
        velocityUnitName = "METERS_PER_SECOND", timestampEpochMillis = 1234,
        notes = "preserve current baseline"
    )

    private fun fixture(block: suspend (String, File) -> Unit) {
        val name = "p-${UUID.randomUUID()}.db"
        val file = context.getDatabasePath(name)
        assertTrue("Native host path exceeds fixture budget", file.absolutePath.length < 240)
        file.parentFile!!.mkdirs()
        try { runBlocking { withTimeout(20_000) { withContext(Dispatchers.IO) { block(name, file) } } } }
        finally { context.deleteDatabase(name) }
    }

    private suspend fun open(name: String, block: suspend (TargetDatabase, OfflineFirstTargetRepository) -> Unit) {
        val db = TargetDatabase.createDatabase(context, name)
        try {
            db.openHelper.writableDatabase
            block(db, OfflineFirstTargetRepository(db.targetDao(), Dispatchers.IO))
        } finally { db.close() }
    }

    @Test fun currentReopen() = fixture { name, _ ->
        open(name) { _, repo -> assertEquals(Result.Success(Unit), repo.saveShootingProfile(saved)) }
        open(name) { db, repo ->
            assertEquals(listOf(saved.copy(isActive = true)), repo.getShootingProfiles().first())
            assertEquals(saved.copy(isActive = true), repo.activeProfile.first())
            val raw = db.targetDao().getTargetAnalysesStream().first().single()
            assertEquals("METERS", raw.distanceUnitName)
            assertEquals("METERS_PER_SECOND", raw.velocityUnitName)
            assertEquals("00812.750", raw.velocityFps)
            assertEquals(13, db.openHelper.writableDatabase.version)
        }
    }

    private fun obsolete(version: Int) = fixture { name, file ->
        SQLiteDatabase.openOrCreateDatabase(file, null).use { raw ->
            raw.execSQL("CREATE TABLE legacy_record (value TEXT NOT NULL)")
            raw.execSQL("INSERT INTO legacy_record VALUES ('disposable')")
            raw.execSQL("CREATE TABLE unrelated_sentinel (value TEXT NOT NULL)")
            raw.execSQL("INSERT INTO unrelated_sentinel VALUES ('disposable too')")
            raw.version = version
        }
        open(name) { db, repo ->
            val sql = db.openHelper.writableDatabase
            sql.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('legacy_record','unrelated_sentinel')").use {
                assertEquals(0, it.count)
            }
            assertEquals(13, sql.version)
            assertTrue(repo.getShootingProfiles().first().isEmpty())
            assertEquals(Result.Success(Unit), repo.saveShootingProfile(saved))
        }
        open(name) { _, repo -> assertEquals(listOf(saved.copy(isActive = true)), repo.getShootingProfiles().first()) }
    }

    @Test fun oldestReset() = obsolete(1)
    @Test fun lastDevReset() = obsolete(11)

    @Test fun newerRefused() = fixture { name, file ->
        open(name) { _, repo -> assertEquals(Result.Success(Unit), repo.saveShootingProfile(saved)) }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { raw ->
            raw.execSQL("CREATE TABLE unrelated_sentinel (value TEXT NOT NULL)")
            raw.execSQL("INSERT INTO unrelated_sentinel VALUES ('retain me')")
            raw.version = 14
        }
        val failure = runCatching { open(name) { _, _ -> } }.exceptionOrNull()
        assertNotNull("Unknown newer database must fail instead of destructive fallback", failure)
        val chain = generateSequence(failure) { it.cause }.joinToString("\n") { it.message.orEmpty() }
        assertTrue("Expected missing 14-to-13 migration, got: $chain", chain.contains("13") && chain.contains("14") && chain.contains("migration", ignoreCase = true))
        SQLiteDatabase.openOrCreateDatabase(file, null).use { raw ->
            assertEquals(14, raw.version)
            raw.rawQuery("SELECT velocityFps, distanceUnitName FROM target_analyses WHERE id='baseline'", null).use {
                assertTrue(it.moveToFirst()); assertEquals("00812.750", it.getString(0)); assertEquals("METERS", it.getString(1))
            }
            raw.rawQuery("SELECT value FROM unrelated_sentinel", null).use {
                assertTrue(it.moveToFirst()); assertEquals("retain me", it.getString(0))
            }
        }
    }
}