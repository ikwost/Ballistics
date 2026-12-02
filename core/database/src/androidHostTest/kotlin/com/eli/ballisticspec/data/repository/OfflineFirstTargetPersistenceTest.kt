package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.data.database.TargetDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.util.UUID

/** Current-schema host persistence across actual DB close/reopen, not process death/migration. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class OfflineFirstTargetPersistenceTest {
    private fun profile(id: String, metric: Boolean, timestamp: Long) = ShootingProfile(
        id = id, title = "Profile $id", distanceYards = if (metric) 457.25f else 612.5f,
        caliberName = CaliberPreset.CAL_308_WIN.name,
        unitSymbol = if (metric) MeasurementUnit.CENTIMETERS.name else MeasurementUnit.INCHES.name,
        turretIncrementName = if (metric) TurretIncrement.MIL_TENTH.name else TurretIncrement.MOA_QUARTER.name,
        rifleName = "Rifle $id", bulletGrain = "175.50",
        velocityFps = if (metric) "00812.750" else "02800.125",
        gunTypeName = GunTypePreset.AR10.name, riserHeightInches = 0.625f,
        zeroDistanceYards = if (metric) 91.25f else 103.5f, ballisticCoefficient = 0.537f,
        distanceUnitName = if (metric) DistanceUnit.METERS.name else DistanceUnit.YARDS.name,
        velocityUnitName = if (metric) VelocityUnit.METERS_PER_SECOND.name else VelocityUnit.FEET_PER_SECOND.name,
        notes = "raw notes $id\nsecond line", imageUri = "content://persisted.example/photos/$id?raw=1",
        timestampEpochMillis = timestamp, dragModelName = "G7", powderTempSensitivityFpsPerF = 1.35f,
        zeroTemperatureCelsius = 11.5f, zeroPressureHpa = 987.75f, barrelTwistInches = 8.25f,
        bulletLengthInches = 1.375f, trueClickValueRatio = 1.025f, defaultReticleId = "reticle-$id",
        zeroRelativeHumidityPercent = 62.5f, zeroPowderTempCelsius = 19.75f, zeroLookAngleDegrees = -3.5f,
        zeroAzimuthDegrees = 123.25f, zeroLatitudeDegrees = -32.75f, zeroCrosswindMps = -2.25f,
        zeroOffsetElevationMeters = 0.0125f, zeroOffsetWindageMeters = -0.025f,
        zeroingLevelName = "ADVANCED", mvTempTable = listOf(MvTempNode(25f, 2890f), MvTempNode(-5f, 2700f)),
        isMvTempTableEnabled = true, twistDirectionName = "LEFT_HAND", zeroHeightInches = 0.875f,
        zeroHeightDirectionName = "DOWN", zeroOffsetInches = 0.375f, zeroOffsetDirectionName = "LEFT",
        ssfElevation = 1.0125f, ssfWindage = 0.9875f
    )

    private fun fileDatabase(block: suspend (File) -> Unit) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "p-${UUID.randomUUID()}.db"
        val file = context.getDatabasePath(name)
        assertFalse(file.exists())
        // Native Windows SQLite needs room for its journal/WAL sidecars below MAX_PATH.
        assertTrue("Room test path too long for native host: ${file.absolutePath.length}", file.absolutePath.length < 240)
        val parent = requireNotNull(file.parentFile)
        val existed = parent.isDirectory
        parent.mkdirs()
        val probe = File.createTempFile("target-persistence-probe-", ".tmp", parent)
        try {
            probe.writeText("actual filesystem write", Charsets.UTF_8)
            println("ROOM_FILE_PROBE path=${file.absolutePath} path_chars=${file.absolutePath.length} parent_existed=$existed parent_directory=${parent.isDirectory} parent_writable=${parent.canWrite()} probe_bytes=${probe.length()}")
        } finally { assertTrue(probe.delete()) }
        try { runBlocking { withTimeout(20_000) { block(file) } } }
        finally { context.deleteDatabase(name) }
    }

    private suspend fun open(file: File, block: suspend (OfflineFirstTargetRepository, TargetDatabase) -> Unit) {
        val database = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), TargetDatabase::class.java, file.name).build()
        try {
            withContext(Dispatchers.IO) { println("ROOM_OPENED path=${database.openHelper.writableDatabase.path}") }
            block(OfflineFirstTargetRepository(database.targetDao(), Dispatchers.IO), database)
        }
        finally { database.close() }
    }

    private suspend fun save(repo: OfflineFirstTargetRepository, profile: ShootingProfile) {
        assertEquals(Result.Success(Unit), repo.saveShootingProfile(profile))
    }

    private suspend fun assertRows(repo: OfflineFirstTargetRepository, db: TargetDatabase, expected: List<ShootingProfile>) {
        assertEquals(expected, repo.getShootingProfiles().first())
        val raw = db.targetDao().getTargetAnalysesStream().first()
        assertEquals(expected.size, raw.size)
        assertEquals(expected.count { it.isActive }, raw.count { it.isActive })
        expected.zip(raw).forEach { (profile, entity) ->
            assertEquals(profile.id, entity.id)
            assertFalse(entity.isSession)
            assertEquals(profile.distanceYards, entity.distanceYards, 0f)
            assertEquals(profile.zeroDistanceYards, entity.zeroDistanceYards, 0f)
            assertEquals(profile.distanceUnitName, entity.distanceUnitName)
            assertEquals(profile.velocityFps, entity.velocityFps)
            assertEquals(profile.velocityUnitName, entity.velocityUnitName)
            assertEquals(profile.imageUri, entity.imageUri)
            assertEquals(profile.mvTempTable, Json.decodeFromString<List<MvTempNode>>(requireNotNull(entity.mvTempTableJson)))
        }
        assertEquals(expected.singleOrNull { it.isActive }, repo.activeProfile.first())
    }

    @Test fun profileFieldsReopen() = fileDatabase { file ->
        val imperial = profile("imperial", false, 1000)
        val metric = profile("metric", true, 2000)
        val oldSession = DefaultActiveSessionRepository()
        oldSession.updateCalibration { it.copy(distanceValue = 999f, referenceP1 = PointF(1f, 2f)) }
        open(file) { repo, _ ->
            save(repo, imperial)
            save(repo, metric)
        }
        assertTrue(file.isFile); assertTrue(file.length() > 0)
        open(file) { repo, db ->
            assertRows(repo, db, listOf(metric.copy(isActive = true), imperial))
            val recreatedSession = DefaultActiveSessionRepository()
            assertEquals(TargetCalibration(referenceP1 = null, referenceP2 = null), recreatedSession.activeCalibration.value)
            assertNotEquals(oldSession.activeCalibration.value, recreatedSession.activeCalibration.value)
            assertEquals(metric.copy(isActive = true), repo.activeProfile.first())
        }
    }

    @Test fun editReselectReopen() = fileDatabase { file ->
        val a = profile("A", false, 1000); val b = profile("B", true, 2000)
        open(file) { repo, _ -> save(repo, a); save(repo, b) }
        val edited = a.copy(title = "Edited A", notes = "edited raw notes", velocityFps = "02775.50", imageUri = "file:///cache/profile_photo_edited.jpg", timestampEpochMillis = 3000)
        open(file) { repo, _ ->
            save(repo, edited)
            repo.setActiveShootingProfile(b)
            assertEquals(b.copy(isActive = true), repo.activeProfile.first())
            repo.setActiveShootingProfile(edited)
        }
        open(file) { repo, db -> assertRows(repo, db, listOf(edited.copy(isActive = true), b)) }
    }

    @Test fun clearSelectionReopen() = fileDatabase { file ->
        val a = profile("A", false, 1000); val b = profile("B", true, 2000)
        open(file) { repo, _ -> save(repo, a); save(repo, b) }
        open(file) { repo, _ -> repo.setActiveShootingProfile(null) }
        open(file) { repo, db -> assertRows(repo, db, listOf(b, a)) }
    }

    @Test fun deleteFallbackReopen() = fileDatabase { file ->
        val oldest = profile("oldest", false, 1000)
        val newestRemaining = profile("remaining", true, 3000)
        val deleted = profile("deleted", false, 2000)
        open(file) { repo, _ ->
            save(repo, oldest); save(repo, newestRemaining); save(repo, deleted)
        }
        open(file) { repo, _ -> assertEquals(Result.Success(Unit), repo.deleteShootingProfile(deleted.id)) }
        open(file) { repo, db -> assertRows(repo, db, listOf(newestRemaining.copy(isActive = true), oldest)) }
    }
}
