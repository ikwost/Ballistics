package com.eli.testai.data.repository

import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.di.IoDispatcher
import com.eli.testai.domain.mapper.toEntity
import com.eli.testai.domain.mapper.toShootingProfile
import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface TargetRepository {
    val activeProfile: StateFlow<ShootingProfile?>
    suspend fun setActiveShootingProfile(profile: ShootingProfile?)
    fun getShootingProfiles(): Flow<List<ShootingProfile>>
    suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase>
    suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase>
    suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase>
}

@Singleton
class OfflineFirstTargetRepository @Inject constructor(
    private val targetDao: TargetDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : TargetRepository {

    private val repositoryScope = CoroutineScope(ioDispatcher + SupervisorJob())

    override val activeProfile: StateFlow<ShootingProfile?> = targetDao.getActiveProfileStream()
        .map { entity -> entity?.toShootingProfile() }
        .flowOn(ioDispatcher)
        .stateIn(
            scope = repositoryScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        withContext(ioDispatcher) {
            if (profile == null) {
                targetDao.clearActiveProfile()
            } else {
                targetDao.setActiveProfile(profile.id)
            }
        }
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> {
        return targetDao.getTargetAnalysesStream()
            .map { list -> list.map { it.toShootingProfile() } }
            .flowOn(ioDispatcher)
    }

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
                targetDao.clearAllActiveProfiles()
                targetDao.upsertTargetAnalysis(profile.toEntity().copy(isActive = true))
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
                    turretIncrementName = calibration.turretIncrement.name,
                    rifleName = calibration.metadata.rifleName,
                    bulletGrain = calibration.metadata.bulletGrain,
                    velocityFps = calibration.metadata.velocityFps,
                    groupCount = groups.size,
                    totalShotCount = groups.sumOf { it.impacts.size },
                    extremeSpreadInches = activeResult?.extremeSpreadInches ?: 0f,
                    extremeSpreadMOA = activeResult?.extremeSpreadMOA ?: 0f,
                    extremeSpreadMIL = activeResult?.extremeSpreadMIL ?: 0f,
                    timestampEpochMillis = System.currentTimeMillis(),
                    gunTypeName = calibration.gunType.name,
                    riserHeightInches = calibration.riserHeightInches,
                    zeroDistanceYards = calibration.zeroDistanceValue,
                    ballisticCoefficient = calibration.metadata.ballisticCoefficient,
                    notes = calibration.metadata.weatherNotes,
                    isActive = true
                )
                targetDao.clearAllActiveProfiles()
                targetDao.upsertTargetAnalysis(entity)
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
                val isCurrentlyActive = activeProfile.value?.id == id
                targetDao.deleteTargetAnalysis(id)
                if (isCurrentlyActive) {
                    targetDao.clearActiveProfile()
                }
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }
}
