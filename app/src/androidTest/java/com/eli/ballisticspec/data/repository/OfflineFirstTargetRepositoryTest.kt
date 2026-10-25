package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.data.dao.TargetDao
import com.eli.ballisticspec.data.entity.TargetAnalysisEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeTargetDao : TargetDao {
    val items = mutableListOf<TargetAnalysisEntity>()
    private val flow = MutableStateFlow<List<TargetAnalysisEntity>>(emptyList())
    private val activeProfileFlow = MutableStateFlow<TargetAnalysisEntity?>(null)

    override fun getTargetAnalysesStream(): Flow<List<TargetAnalysisEntity>> = flow
    override fun getTargetSessionsStream(): Flow<List<TargetAnalysisEntity>> =
        flow.map { entities -> entities.filter { it.isSession }.sortedByDescending { it.timestampEpochMillis } }
    override fun getActiveProfileStream(): Flow<TargetAnalysisEntity?> = activeProfileFlow

    override suspend fun insertTargetAnalysis(target: TargetAnalysisEntity) = upsertTargetAnalysis(target)
    override suspend fun updateTargetAnalysis(target: TargetAnalysisEntity): Int {
        val exists = items.any { it.id == target.id }
        if (exists) upsertTargetAnalysis(target)
        return if (exists) 1 else 0
    }
    override suspend fun containsId(id: String): Boolean = items.any { it.id == id }
    override suspend fun containsOtherTitle(key: String, id: String): Boolean =
        items.any { it.id != id && it.normalizedProfileTitle == key }

    override suspend fun upsertTargetAnalysis(target: TargetAnalysisEntity) {
        items.removeAll { it.id == target.id }
        items.add(target)
        flow.value = items.toList()
    }

    override suspend fun replaceActiveProfile(target: TargetAnalysisEntity) {
        items.removeAll { it.id == target.id }
        for (i in items.indices) {
            items[i] = items[i].copy(isActive = false)
        }
        val activeTarget = target.copy(isActive = true)
        items.add(activeTarget)
        flow.value = items.toList()
        activeProfileFlow.value = activeTarget
    }

    override suspend fun setActiveProfile(id: String) {
        setActiveProfileById(id)
    }

    override suspend fun setActiveProfileById(id: String) {
        for (i in items.indices) {
            items[i] = items[i].copy(isActive = (items[i].id == id))
        }
        flow.value = items.toList()
        activeProfileFlow.value = items.find { it.id == id }
    }

    override suspend fun clearActiveProfile() {
        clearAllActiveProfiles()
    }

    override suspend fun clearAllActiveProfiles() {
        for (i in items.indices) {
            items[i] = items[i].copy(isActive = false)
        }
        flow.value = items.toList()
        activeProfileFlow.value = null
    }

    override suspend fun deleteTargetAnalysis(id: String) {
        items.removeAll { it.id == id }
        flow.value = items.toList()
        if (activeProfileFlow.value?.id == id) {
            activeProfileFlow.value = null
        }
    }
}

class OfflineFirstTargetRepositoryTest {

    private lateinit var dao: FakeTargetDao
    private lateinit var repository: OfflineFirstTargetRepository

    @Before
    fun setUp() {
        dao = FakeTargetDao()
        repository = OfflineFirstTargetRepository(
            targetDao = dao,
            ioDispatcher = Dispatchers.Unconfined
        )
    }

    @Test
    fun getShootingProfiles_emits_stream_from_dao() = runBlocking {
        val profile = ShootingProfile(
            id = "rep-1", title = "Repository Test", distanceYards = 100f, caliberName = ".223", unitSymbol = "IN",
            turretIncrementName = "1/4 MOA", rifleName = "AR-15", bulletGrain = "55", velocityFps = "3200",
            isActive = false
        )
        repository.saveShootingProfile(profile)

        val result = repository.getShootingProfiles().first()
        assertEquals(1, result.size)
        assertEquals("rep-1", result[0].id)
    }

    @Test
    fun deleteShootingProfile_delegates_to_dao() = runBlocking {
        val profile = ShootingProfile(
            id = "rep-2", title = "To Delete", distanceYards = 100f, caliberName = ".223", unitSymbol = "IN",
            turretIncrementName = "1/4 MOA", rifleName = "AR-15", bulletGrain = "55", velocityFps = "3200",
            isActive = false
        )
        repository.saveShootingProfile(profile)
        assertEquals(1, repository.getShootingProfiles().first().size)

        repository.deleteShootingProfile("rep-2")
        assertTrue(repository.getShootingProfiles().first().isEmpty())
    }
}
