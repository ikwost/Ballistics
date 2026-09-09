package com.eli.ballisticspec.data.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.entity.TargetAnalysisEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetDaoTest {

    private lateinit var database: TargetDatabase
    private lateinit var dao: TargetDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TargetDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.targetDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertTargetAnalysis_inserts_and_retrieves_entity() = runBlocking {
        val entity = TargetAnalysisEntity(
            id = "test-id-1",
            title = "AR-15 100Yd",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "1/4 MOA",
            rifleName = "AR-15",
            bulletGrain = "55",
            velocityFps = "3200",
            groupCount = 2,
            totalShotCount = 10,
            extremeSpreadInches = 1.2f,
            extremeSpreadMOA = 1.15f,
            extremeSpreadMIL = 0.33f,
            timestampEpochMillis = 1000L
        )

        dao.upsertTargetAnalysis(entity)

        val list = dao.getTargetAnalysesStream().first()
        assertEquals(1, list.size)
        assertEquals("test-id-1", list[0].id)
        assertEquals("AR-15 100Yd", list[0].title)
    }

    @Test
    fun getTargetAnalysesStream_returns_entities_ordered_by_timestamp_descending() = runBlocking {
        val entity1 = TargetAnalysisEntity(
            id = "id-1", title = "First", distanceYards = 100f, caliberName = ".223", unitSymbol = "IN",
            turretIncrementName = "1/4 MOA", rifleName = "Rifle 1", bulletGrain = "55", velocityFps = "3000",
            groupCount = 1, totalShotCount = 5, extremeSpreadInches = 1f, extremeSpreadMOA = 1f, extremeSpreadMIL = 0.3f,
            timestampEpochMillis = 1000L
        )
        val entity2 = TargetAnalysisEntity(
            id = "id-2", title = "Second", distanceYards = 200f, caliberName = ".308", unitSymbol = "IN",
            turretIncrementName = "1/4 MOA", rifleName = "Rifle 2", bulletGrain = "175", velocityFps = "2600",
            groupCount = 1, totalShotCount = 5, extremeSpreadInches = 0.8f, extremeSpreadMOA = 0.4f, extremeSpreadMIL = 0.1f,
            timestampEpochMillis = 2000L
        )

        dao.upsertTargetAnalysis(entity1)
        dao.upsertTargetAnalysis(entity2)

        val list = dao.getTargetAnalysesStream().first()
        assertEquals(2, list.size)
        assertEquals("id-2", list[0].id)
        assertEquals("id-1", list[1].id)
    }

    @Test
    fun deleteTargetAnalysis_removes_entity_by_id() = runBlocking {
        val entity = TargetAnalysisEntity(
            id = "id-to-delete", title = "Delete Me", distanceYards = 100f, caliberName = ".223", unitSymbol = "IN",
            turretIncrementName = "1/4 MOA", rifleName = "Rifle", bulletGrain = "55", velocityFps = "3000",
            groupCount = 1, totalShotCount = 5, extremeSpreadInches = 1f, extremeSpreadMOA = 1f, extremeSpreadMIL = 0.3f,
            timestampEpochMillis = 1000L
        )
        dao.upsertTargetAnalysis(entity)
        assertEquals(1, dao.getTargetAnalysesStream().first().size)

        dao.deleteTargetAnalysis("id-to-delete")
        assertTrue(dao.getTargetAnalysesStream().first().isEmpty())
    }
}
