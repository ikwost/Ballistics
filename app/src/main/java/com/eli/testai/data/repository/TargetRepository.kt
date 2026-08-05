package com.eli.testai.data.repository

import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

interface TargetRepository {
    fun getTargetAnalyses(): Flow<List<TargetAnalysisEntity>>
    suspend fun saveTargetAnalysis(analysis: TargetAnalysisEntity)
    suspend fun deleteTargetAnalysis(id: String)
}

@Singleton
class OfflineFirstTargetRepository @Inject constructor(
    private val targetDao: TargetDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : TargetRepository {

    override fun getTargetAnalyses(): Flow<List<TargetAnalysisEntity>> {
        return targetDao.getTargetAnalysesStream().flowOn(ioDispatcher)
    }

    override suspend fun saveTargetAnalysis(analysis: TargetAnalysisEntity) {
        withContext(ioDispatcher) {
            targetDao.upsertTargetAnalysis(analysis)
        }
    }

    override suspend fun deleteTargetAnalysis(id: String) {
        withContext(ioDispatcher) {
            targetDao.deleteTargetAnalysis(id)
        }
    }
}
