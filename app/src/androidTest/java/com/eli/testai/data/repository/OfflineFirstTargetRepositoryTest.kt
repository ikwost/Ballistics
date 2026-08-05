package com.eli.testai.data.repository

import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.entity.TargetAnalysisEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeTargetDao : TargetDao {
    val items = mutableListOf<TargetAnalysisEntity>()
    private val flow = MutableStateFlow<List<TargetAnalysisEntity>>(emptyList())

    override fun getTargetAnalysesStream(): Flow<List<TargetAnalysisEntity>> = flow

    override suspend fun upsertTargetAnalysis(target: TargetAnalysisEntity) {
        items.removeAll { it.id == target.id }
        items.add(target)
        flow.value = items.toList()
    }

    override suspend fun deleteTargetAnalysis(id: String) {
        items.removeAll { it.id == id }
        flow.value = items.toList()
    }
}

class OfflineFirstTargetRepositoryTest {

    private lateinit var dao: FakeTargetDao
    private lateinit var repository: OfflineFirstTargetRepository

    @Before
    fun setUp() {
        dao = FakeTargetDao()
        repository = OfflineFirstTargetRepository(dao, kotlinx.coroutines.Dispatchers.Unconfined)
    }

    @Test
    fun getTargetAnalyses_emits_stream_from_dao() = runBlocking {
        val entity = TargetAnalysisEntity(
            id = "rep-1", title = "Repository Test", distanceYards = 100f, caliberName = ".223", unitSymbol = "IN",
            turretIncrementName = "1/4 MOA", rifleName = "AR-15", bulletGrain = "55", velocityFps = "3200",
            groupCount = 1, totalShotCount = 5, extremeSpreadInches = 1.0f, extremeSpreadMOA = 1.0f, extremeSpreadMIL = 0.3f,
            timestampEpochMillis = 5000L
        )
        repository.saveTargetAnalysis(entity)

        val result = repository.getTargetAnalyses().first()
        assertEquals(1, result.size)
        assertEquals("rep-1", result[0].id)
    }

    @Test
    fun deleteTargetAnalysis_delegates_to_dao() = runBlocking {
        val entity = TargetAnalysisEntity(
            id = "rep-2", title = "To Delete", distanceYards = 100f, caliberName = ".223", unitSymbol = "IN",
            turretIncrementName = "1/4 MOA", rifleName = "AR-15", bulletGrain = "55", velocityFps = "3200",
            groupCount = 1, totalShotCount = 5, extremeSpreadInches = 1.0f, extremeSpreadMOA = 1.0f, extremeSpreadMIL = 0.3f,
            timestampEpochMillis = 5000L
        )
        repository.saveTargetAnalysis(entity)
        assertEquals(1, repository.getTargetAnalyses().first().size)

        repository.deleteTargetAnalysis("rep-2")
        assertTrue(repository.getTargetAnalyses().first().isEmpty())
    }
}
