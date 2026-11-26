package com.eli.ballisticspec.data.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.data.entity.ShotRecordEntity
import com.eli.ballisticspec.data.entity.ShotTimerSessionEntity
import com.eli.ballisticspec.data.mapper.toEntity
import com.eli.ballisticspec.data.repository.OfflineFirstShotTimerRepository
import com.eli.ballisticspec.data.repository.OfflineFirstTargetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.lang.reflect.Modifier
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
            assertEquals(14, db.openHelper.writableDatabase.version)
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
            assertEquals(14, sql.version)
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
            raw.version = 15
        }
        val failure = runCatching { open(name) { _, _ -> } }.exceptionOrNull()
        assertNotNull("Unknown newer database must fail instead of destructive fallback", failure)
        val chain = generateSequence(failure) { it.cause }.joinToString("\n") { it.message.orEmpty() }
        assertTrue("Expected missing 15-to-14 migration, got: $chain", chain.contains("14") && chain.contains("15") && chain.contains("migration", ignoreCase = true))
        SQLiteDatabase.openOrCreateDatabase(file, null).use { raw ->
            assertEquals(15, raw.version)
            raw.rawQuery("SELECT velocityFps, distanceUnitName FROM target_analyses WHERE id='baseline'", null).use {
                assertTrue(it.moveToFirst()); assertEquals("00812.750", it.getString(0)); assertEquals("METERS", it.getString(1))
            }
            raw.rawQuery("SELECT value FROM unrelated_sentinel", null).use {
                assertTrue(it.moveToFirst()); assertEquals("retain me", it.getString(0))
            }
        }
    }

    private fun insertMatchingSchema(db: SQLiteDatabase, table: String, entity: Any, excludedColumns: Set<String>) {
        val values = ContentValues()
        entity.javaClass.declaredFields
            .filterNot { Modifier.isStatic(it.modifiers) || it.isSynthetic || it.name in excludedColumns }
            .forEach { field ->
                field.isAccessible = true
                when (val value = field.get(entity)) {
                    null -> values.putNull(field.name)
                    is String -> values.put(field.name, value)
                    is Boolean -> values.put(field.name, if (value) 1 else 0)
                    is Int -> values.put(field.name, value)
                    is Long -> values.put(field.name, value)
                    is Float -> values.put(field.name, value)
                    else -> error("Unexpected fixture field ${field.name}")
                }
            }
        assertTrue(db.insertOrThrow(table, null, values) != -1L)
    }

    private fun seedBaselineSchema(file: File, resourcePath: String, expectedVersion: Int, excludedColumns: Set<String>) {
        val schema = Json.parseToJsonElement(
            requireNotNull(javaClass.getResource(resourcePath)).readText()
        ).jsonObject.getValue("database").jsonObject
        assertEquals(expectedVersion, schema.getValue("version").jsonPrimitive.int)
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema.getValue("entities").jsonArray.forEach { value ->
                val entity = value.jsonObject
                val table = entity.getValue("tableName").jsonPrimitive.content
                db.execSQL(entity.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                entity["indices"]?.jsonArray?.forEach { index ->
                    db.execSQL(index.jsonObject.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            schema.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            insertMatchingSchema(db, "target_analyses", saved.toEntity(), excludedColumns)
            insertMatchingSchema(
                db,
                "shot_timer_sessions",
                ShotTimerSessionEntity(
                    id = "legacy-timer",
                    title = "Legacy Drill",
                    timestampEpochMillis = 5000L,
                    totalTimeMillis = 2100L,
                    shotCount = 2,
                    firstShotMillis = 1400L,
                    averageSplitMillis = 700L,
                    bestSplitMillis = 700L,
                    worstSplitMillis = 700L,
                    parTimeMillis = 3000L,
                    sensitivityThreshold = 0.80f,
                    echoLockoutMs = 100,
                    rangeEnvironmentName = RangeEnvironment.OUTDOOR_FAST.name,
                    operatingModeName = TimerOperatingMode.LIVE_FIRE.name,
                    drillPresetName = DrillPreset.BILL_DRILL.name,
                    fkProfileId = saved.id,
                    profileName = saved.title,
                    fkTargetAnalysisId = null,
                    isDraft = false,
                    notes = "preserved across migration"
                ),
                excludedColumns
            )
            insertMatchingSchema(db, "shot_records", ShotRecordEntity("shot-1", "legacy-timer", 1, 1400L, 1400L, 0.92f), emptySet())
            insertMatchingSchema(db, "shot_records", ShotRecordEntity("shot-2", "legacy-timer", 2, 700L, 2100L, 0.88f), emptySet())
            db.version = expectedVersion
        }
    }

    private suspend fun verifyMigratedToV14(name: String) {
        open(name) { db, _ ->
            val sql = db.openHelper.writableDatabase
            assertEquals(14, sql.version)
            val timerRepo = OfflineFirstShotTimerRepository(db.shotTimerDao(), Dispatchers.IO)
            val preserved = timerRepo.getSessionByIdStream("legacy-timer").first()
            assertNotNull(preserved)
            assertNull(preserved!!.stageTimeLimitMillis)
            assertEquals(2, preserved.shots.size)
            assertEquals(listOf("shot-1", "shot-2"), preserved.shots.map { it.id })
            assertEquals("preserved across migration", preserved.notes)

            val newSession = ShotTimerSession(
                id = "steel-v14",
                title = "Steel Challenge",
                timestampEpochMillis = 9000L,
                totalTimeMillis = 4200L,
                shotCount = 1,
                firstShotMillis = 4200L,
                averageSplitMillis = 0L,
                bestSplitMillis = 0L,
                worstSplitMillis = 0L,
                parTimeMillis = 3500L,
                drillPreset = DrillPreset.STEEL_CHALLENGE,
                fkProfileId = saved.id,
                profileName = saved.title,
                shots = listOf(ShotRecord("steel-shot-1", "steel-v14", 1, 4200L, 4200L, 0.95f, true, 700L)),
                stageTimeLimitMillis = 30_000L
            )
            assertEquals(Result.Success(Unit), timerRepo.saveSession(newSession))
        }
        open(name) { db, _ ->
            val timerRepo = OfflineFirstShotTimerRepository(db.shotTimerDao(), Dispatchers.IO)
            val reloaded = timerRepo.getSessionByIdStream("steel-v14").first()
            assertEquals(30_000L, reloaded?.stageTimeLimitMillis)
            assertEquals(1, reloaded?.shots?.size)
        }
    }

    @Test fun migrate12To14PreservesShotTimerSessions() = fixture { name, file ->
        seedBaselineSchema(
            file = file,
            resourcePath = "/profile-schema-12.json",
            expectedVersion = 12,
            excludedColumns = setOf("normalizedProfileTitle", "stageTimeLimitMillis")
        )
        verifyMigratedToV14(name)
    }

    @Test fun migrate13To14PreservesShotTimerSessions() = fixture { name, file ->
        seedBaselineSchema(
            file = file,
            resourcePath = "/target-schema-13.json",
            expectedVersion = 13,
            excludedColumns = setOf("stageTimeLimitMillis")
        )
        verifyMigratedToV14(name)
    }
}