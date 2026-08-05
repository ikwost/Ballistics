package com.eli.testai.data.repository

import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.di.IoDispatcher
import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.Result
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
    suspend fun saveTargetAnalysis(analysis: TargetAnalysisEntity): Result<Unit, DataError.LocalDatabase>
    suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase>
    suspend fun deleteTargetAnalysis(id: String): Result<Unit, DataError.LocalDatabase>
}

@Singleton
class OfflineFirstTargetRepository @Inject constructor(
    private val targetDao: TargetDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : TargetRepository {

    override fun getTargetAnalyses(): Flow<List<TargetAnalysisEntity>> {
        return targetDao.getTargetAnalysesStream().flowOn(ioDispatcher)
    }

    override suspend fun saveTargetAnalysis(analysis: TargetAnalysisEntity): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
                targetDao.upsertTargetAnalysis(analysis)
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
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
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }

    override suspend fun deleteTargetAnalysis(id: String): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
                targetDao.deleteTargetAnalysis(id)
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }
}
