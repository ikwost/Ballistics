package com.eli.testai.data.repository

import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.entity.TargetAnalysisEntity
import kotlinx.coroutines.flow.Flow

interface TargetRepository {
    fun getTargetAnalyses(): Flow<List<TargetAnalysisEntity>>
    suspend fun saveTargetAnalysis(analysis: TargetAnalysisEntity)
    suspend fun deleteTargetAnalysis(id: String)
}

class OfflineFirstTargetRepository(
    private val targetDao: TargetDao
) : TargetRepository {

    override fun getTargetAnalyses(): Flow<List<TargetAnalysisEntity>> {
        return targetDao.getTargetAnalysesStream()
    }

    override suspend fun saveTargetAnalysis(analysis: TargetAnalysisEntity) {
        targetDao.upsertTargetAnalysis(analysis)
    }

    override suspend fun deleteTargetAnalysis(id: String) {
        targetDao.deleteTargetAnalysis(id)
    }
}
