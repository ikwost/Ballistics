package com.eli.testai.data.repository

import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.di.IoDispatcher
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface TargetRepository {
    fun getTargetAnalyses(): Flow<List<TargetAnalysisEntity>>
    suspend fun saveTargetAnalysis(analysis: TargetAnalysisEntity)
    suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    )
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

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ) {
        withContext(ioDispatcher) {
            val entity = TargetAnalysisEntity(
                id = UUID.randomUUID().toString(),
                title = calibration.metadata.rifleName.ifBlank { "Session Analysis" },
                distanceYards = calibration.distanceValue,
                caliberName = calibration.caliber.displayName,
                unitSymbol = calibration.unit.name,
                turretIncrementName = calibration.turretIncrement.displayName,
                rifleName = calibration.metadata.rifleName,
                bulletGrain = calibration.metadata.bulletGrain,
                velocityFps = calibration.metadata.velocityFps,
                groupCount = groups.size,
                totalShotCount = groups.sumOf { it.impacts.size },
                extremeSpreadInches = activeResult?.extremeSpreadInches ?: 0f,
                extremeSpreadMOA = activeResult?.extremeSpreadMOA ?: 0f,
                extremeSpreadMIL = activeResult?.extremeSpreadMIL ?: 0f,
                timestampEpochMillis = System.currentTimeMillis()
            )
            targetDao.upsertTargetAnalysis(entity)
        }
    }

    override suspend fun deleteTargetAnalysis(id: String) {
        withContext(ioDispatcher) {
            targetDao.deleteTargetAnalysis(id)
        }
    }
}
