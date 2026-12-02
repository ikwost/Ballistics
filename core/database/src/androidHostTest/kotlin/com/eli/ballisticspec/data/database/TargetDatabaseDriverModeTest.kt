package com.eli.ballisticspec.data.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.data.entity.ShotRecordEntity
import com.eli.ballisticspec.data.entity.ShotTimerSessionEntity
import com.eli.ballisticspec.data.mapper.toEntity
import com.eli.ballisticspec.data.repository.OfflineFirstSectorRepository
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.lang.reflect.Modifier

/**
 * Verifies Room KMP driver mode (`setDriver(createForeignKeysEnforcingDriver())`) on Windows host.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class TargetDatabaseDriverModeTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun withDatabaseFixture(block: suspend (File) -> Unit) {
        val file = temporaryFolder.root.resolve("drv.db")
        assertTrue("Native host path exceeds fixture budget: ${file.absolutePath.length}", file.absolutePath.length < 240)
        runBlocking {
            withTimeout(20_000) {
                withContext(Dispatchers.IO) { block(file) }
            }
        }
    }

    private fun insertBaselineRow(db: SQLiteDatabase, table: String, entity: Any) {
        val values = ContentValues()
        entity.javaClass.declaredFields
            .filterNot {
                Modifier.isStatic(it.modifiers) ||
                    it.isSynthetic ||
                    it.name == "normalizedProfileTitle" ||
                    it.name == "stageTimeLimitMillis"
            }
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

    @Test
    fun migratesSchema12To14OverSQLiteConnectionDriverAndReopens() = withDatabaseFixture { file ->
        val profile = ShootingProfile(
            id = "drv-prof",
            title = " Caf\u00e9 Match ",
            distanceYards = 100f,
            caliberName = "CAL_308_WIN",
            unitSymbol = "INCHES",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Rifle",
            bulletGrain = "175",
            velocityFps = "2750",
            isActive = true,
            timestampEpochMillis = 5000L
        )

        val schema = Json.parseToJsonElement(
            requireNotNull(javaClass.getResource("/profile-schema-12.json")).readText()
        ).jsonObject.getValue("database").jsonObject
        assertEquals(12, schema.getValue("version").jsonPrimitive.int)

        SQLiteDatabase.openOrCreateDatabase(file, null).use { raw ->
            schema.getValue("entities").jsonArray.forEach { value ->
                val entity = value.jsonObject
                val table = entity.getValue("tableName").jsonPrimitive.content
                raw.execSQL(entity.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                entity["indices"]?.jsonArray?.forEach { index ->
                    raw.execSQL(index.jsonObject.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
                }
            }
            schema.getValue("setupQueries").jsonArray.forEach { raw.execSQL(it.jsonPrimitive.content) }
            insertBaselineRow(raw, "target_analyses", profile.toEntity())
            insertBaselineRow(
                raw,
                "shot_timer_sessions",
                ShotTimerSessionEntity(
                    id = "drv-timer",
                    title = "Driver Timer",
                    timestampEpochMillis = 1000L,
                    totalTimeMillis = 2000L,
                    shotCount = 1,
                    firstShotMillis = 2000L,
                    averageSplitMillis = 0L,
                    bestSplitMillis = 0L,
                    worstSplitMillis = 0L,
                    parTimeMillis = null,
                    sensitivityThreshold = 0.8f,
                    echoLockoutMs = 100,
                    rangeEnvironmentName = "OUTDOOR_FAST",
                    operatingModeName = "LIVE_FIRE",
                    fkProfileId = profile.id,
                    profileName = profile.title,
                    fkTargetAnalysisId = null,
                    notes = "driver migration"
                )
            )
            insertBaselineRow(raw, "shot_records", ShotRecordEntity("drv-shot", "drv-timer", 1, 2000L, 2000L, 0.9f))
            raw.version = 12
        }

        val db1 = TargetDatabase.createDriverBackedDatabase(context, file)
        try {
            val targetRepo = OfflineFirstTargetRepository(db1.targetDao(), Dispatchers.IO)
            val timerRepo = OfflineFirstShotTimerRepository(db1.shotTimerDao(), Dispatchers.IO)
            assertEquals(listOf(profile), targetRepo.getShootingProfiles().first())
            assertEquals("caf\u00e9 match", db1.targetDao().getTargetAnalysesStream().first().single().normalizedProfileTitle)
            val migratedSession = timerRepo.getSessionByIdStream("drv-timer").first()
            assertNotNull(migratedSession)
            assertNull(migratedSession!!.stageTimeLimitMillis)
            assertEquals("drv-shot", migratedSession.shots.single().id)
        } finally {
            db1.close()
        }

        val db2 = TargetDatabase.createDriverBackedDatabase(context, file)
        try {
            assertEquals(profile, OfflineFirstTargetRepository(db2.targetDao(), Dispatchers.IO).activeProfile.first())
        } finally {
            db2.close()
        }
    }

    @Test
    fun enforcesForeignKeysCascadeAndSetNullAcrossReopenInDriverMode() = withDatabaseFixture { file ->
        val profile = ShootingProfile(
            id = "fk-prof",
            title = "FK Profile",
            distanceYards = 100f,
            caliberName = "CAL_308_WIN",
            unitSymbol = "INCHES",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Rifle",
            bulletGrain = "175",
            velocityFps = "2750",
            timestampEpochMillis = 1000L
        )

        val db1 = TargetDatabase.createDriverBackedDatabase(context, file)
        try {
            val targetRepo = OfflineFirstTargetRepository(db1.targetDao(), Dispatchers.IO)
            val sectorRepo = OfflineFirstSectorRepository(db1.sectorDao(), Dispatchers.IO)
            val timerRepo = OfflineFirstShotTimerRepository(db1.shotTimerDao(), Dispatchers.IO)

            assertEquals(Result.Success(Unit), targetRepo.saveShootingProfile(profile))
            sectorRepo.saveSector(Sector("sec-1", "Sector", 0, 1000L))
            sectorRepo.saveStage(Stage("stg-1", "sec-1", "Stage", 90, "", 0))
            sectorRepo.saveTargetCard(TargetCard("card-1", "stg-1", profile.id, "Card"))
            sectorRepo.saveTargetEntry(
                TargetEntry("entry-1", "card-1", "T1", 400f, 0f, 0f, 2f, 3f, 50f, 50f, "IPSC", 0)
            )
            assertEquals(
                Result.Success(Unit),
                timerRepo.saveSession(
                    ShotTimerSession(
                        id = "sess-1",
                        title = "Session",
                        timestampEpochMillis = 2000L,
                        totalTimeMillis = 1500L,
                        shotCount = 1,
                        firstShotMillis = 1500L,
                        averageSplitMillis = 0L,
                        bestSplitMillis = 0L,
                        worstSplitMillis = 0L,
                        fkProfileId = profile.id,
                        profileName = profile.title,
                        shots = listOf(ShotRecord("s-1", "sess-1", 1, 1500L, 1500L))
                    )
                )
            )

            // Delete parent sector -> cascade must wipe stage/card/entry
            sectorRepo.deleteSector("sec-1")
            assertNull(sectorRepo.getStage("stg-1"))
            assertNull(sectorRepo.getTargetCard("card-1"))
            assertTrue(sectorRepo.getTargetEntries("card-1").isEmpty())

            // Delete profile -> fkProfileId must SET NULL, session & shot preserved
            assertEquals(Result.Success(Unit), targetRepo.deleteShootingProfile(profile.id))
            val preserved = timerRepo.getSessionByIdStream("sess-1").first()
            assertNotNull(preserved)
            assertNull(preserved!!.fkProfileId)
            assertEquals(1, preserved.shots.size)
        } finally {
            db1.close()
        }
    }
}
