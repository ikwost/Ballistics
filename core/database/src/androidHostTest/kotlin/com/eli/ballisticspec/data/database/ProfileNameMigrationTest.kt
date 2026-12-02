package com.eli.ballisticspec.data.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.data.entity.ShotTimerSessionEntity
import com.eli.ballisticspec.data.entity.ShotRecordEntity
import com.eli.ballisticspec.data.mapper.toEntity
import com.eli.ballisticspec.data.repository.OfflineFirstTargetRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.lang.reflect.Modifier
import java.util.UUID

/** Baselines are created from the unchanged exported schema 12, never a relabeled current DB. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class ProfileNameMigrationTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private fun profile(id: String, title: String) = ShootingProfile(
        id, title, 91.25f, "CAL_308_WIN", "CENTIMETERS", "MIL_TENTH", "Rifle", "175.5", "00812.750",
        distanceUnitName = "METERS", velocityUnitName = "METERS_PER_SECOND", isActive = id == "a",
        notes = "raw notes", imageUri = "content://example/$id", timestampEpochMillis = 1234,
        zeroRelativeHumidityPercent = 66.5f, zeroLatitudeDegrees = -32.75f,
        mvTempTable = listOf(MvTempNode(25f, 2890f), MvTempNode(-5f, 2700f)), isMvTempTableEnabled = true
    )
    private fun fixture(block: suspend (String, File) -> Unit) {
        val name = "m-${UUID.randomUUID()}.db"; val file = context.getDatabasePath(name)
        assertTrue(file.absolutePath.length < 240); file.parentFile!!.mkdirs()
        try { runBlocking { withTimeout(20_000) { withContext(Dispatchers.IO) { block(name, file) } } } }
        finally { context.deleteDatabase(name) }
    }
    private fun insert(db: SQLiteDatabase, table: String, entity: Any) {
        val values = ContentValues()
        entity.javaClass.declaredFields.filterNot { Modifier.isStatic(it.modifiers) || it.isSynthetic || it.name == "normalizedProfileTitle" || it.name == "stageTimeLimitMillis" }.forEach { field ->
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
    private fun baseline(file: File, a: ShootingProfile, b: ShootingProfile) {
        val schema = Json.parseToJsonElement(requireNotNull(javaClass.getResource("/profile-schema-12.json")).readText()).jsonObject.getValue("database").jsonObject
        assertEquals(12, schema.getValue("version").jsonPrimitive.int)
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema.getValue("entities").jsonArray.forEach { value ->
                val entity = value.jsonObject; val table = entity.getValue("tableName").jsonPrimitive.content
                db.execSQL(entity.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                entity["indices"]?.jsonArray?.forEach { index ->
                    db.execSQL(index.jsonObject.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            schema.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            insert(db, "target_analyses", a.toEntity()); insert(db, "target_analyses", b.toEntity())
            insert(db, "target_analyses", profile("s", a.title).toEntity().copy(isSession = true, isActive = false))
            insert(db, "shot_timer_sessions", ShotTimerSessionEntity(
                id = "timer", title = "Timer", timestampEpochMillis = 1, totalTimeMillis = 2, shotCount = 1,
                firstShotMillis = 2, averageSplitMillis = 0, bestSplitMillis = 0, worstSplitMillis = 0,
                parTimeMillis = null, sensitivityThreshold = .8f, echoLockoutMs = 100,
                rangeEnvironmentName = "OUTDOOR", operatingModeName = "FREE", fkProfileId = a.id,
                profileName = a.title, fkTargetAnalysisId = "s", notes = "retain relation"
            ))
            insert(db, "shot_records", ShotRecordEntity("shot", "timer", 1, 2, 2, .9f))
            db.execSQL("CREATE TABLE sentinel(value TEXT)"); db.execSQL("INSERT INTO sentinel VALUES ('keep')")
            db.version = 12
        }
    }
    private fun snapshot(file: File): List<List<String?>> = SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
        db.rawQuery("SELECT * FROM target_analyses ORDER BY id", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.columnNames.indices.map { cursor.getString(it) }) }
        }
    }
    private suspend fun open(name: String, block: suspend (TargetDatabase) -> Unit) {
        val db = TargetDatabase.createDatabase(context, name)
        try { db.openHelper.writableDatabase; block(db) } finally { db.close() }
    }
    @Test fun validMigration() = fixture { name, file ->
        val a = profile("a", " Café "); val b = profile("b", "Other")
        baseline(file, a, b)
        open(name) { db ->
            val repo = OfflineFirstTargetRepository(db.targetDao(), Dispatchers.IO)
            assertEquals(listOf(a, b), repo.getShootingProfiles().first().sortedBy { it.id })
            assertEquals(a, repo.activeProfile.first())
            val rows = db.targetDao().getTargetAnalysesStream().first().associateBy { it.id }
            assertEquals("café", rows.getValue("a").normalizedProfileTitle)
            assertEquals("other", rows.getValue("b").normalizedProfileTitle)
            assertNull(db.targetDao().getTargetSessionsStream().first().single().normalizedProfileTitle)
            assertEquals(Result.Success(Unit), repo.saveShootingProfile(a.copy(notes = "updated")))
            val timer = db.shotTimerDao().getSessionByIdStream("timer").first()!!
            assertEquals("a", timer.session.fkProfileId); assertEquals("s", timer.session.fkTargetAnalysisId)
            assertEquals("shot", timer.shots.single().id)
            db.openHelper.writableDatabase.query("SELECT value FROM sentinel").use { assertTrue(it.moveToFirst()); assertEquals("keep", it.getString(0)) }
        }
        open(name) { db ->
            assertEquals(14, db.openHelper.writableDatabase.version)
            assertEquals("updated", db.targetDao().getActiveProfileStream().first()!!.notes)
            assertEquals("a", db.shotTimerDao().getSessionByIdStream("timer").first()!!.session.fkProfileId)
        }
    }
    private fun rejected(title: String, expected: String) = fixture { name, file ->
        baseline(file, profile("a", "Café"), profile("b", title))
        val before = snapshot(file)
        val failure = runCatching { open(name) { } }.exceptionOrNull()
        assertTrue(generateSequence(failure) { it.cause }.any { it.message.orEmpty().contains(expected) })
        assertEquals(before, snapshot(file))
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            assertEquals(12, db.version)
            db.rawQuery("PRAGMA table_info(target_analyses)", null).use { cursor ->
                val names = buildList { while (cursor.moveToNext()) add(cursor.getString(cursor.getColumnIndexOrThrow("name"))) }
                assertFalse(names.contains("normalizedProfileTitle"))
            }
            db.rawQuery("SELECT value FROM sentinel", null).use { assertTrue(it.moveToFirst()); assertEquals("keep", it.getString(0)) }
            db.rawQuery("SELECT fkProfileId FROM shot_timer_sessions WHERE id='timer'", null).use { assertTrue(it.moveToFirst()); assertEquals("a", it.getString(0)) }
        }
    }
    @Test fun duplicateRefused() = rejected("CAFE\u0301", "Duplicate development profile")
    @Test fun blankRefused() = rejected("   ", "Invalid development profile")
    @Test fun longRefused() = rejected("x".repeat(51), "Invalid development profile")
}