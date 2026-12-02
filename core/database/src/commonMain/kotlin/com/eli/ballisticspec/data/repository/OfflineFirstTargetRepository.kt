package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.portableCurrentTimeMillis
import com.eli.ballisticspec.core.model.portableRandomUuid
import com.eli.ballisticspec.data.dao.DuplicateProfileTitleException
import com.eli.ballisticspec.data.dao.TargetDao
import com.eli.ballisticspec.data.entity.TargetAnalysisEntity
import com.eli.ballisticspec.data.mapper.toEntity
import com.eli.ballisticspec.data.mapper.toShootingProfile
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class OfflineFirstTargetRepository(
    private val targetDao: TargetDao,
    private val ioDispatcher: CoroutineDispatcher
) : TargetRepository {

    override val activeProfile: Flow<ShootingProfile?> = targetDao.getActiveProfileStream()
        .map { entity -> entity?.toShootingProfile() }
        .flowOn(ioDispatcher)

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
                targetDao.replaceActiveProfile(profile.toEntity().copy(isActive = true, isSession = false))
                Result.Success(Unit)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: DuplicateProfileTitleException) {
                Result.Error(DataError.LocalDatabase.DUPLICATE_PROFILE_TITLE)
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
                    id = portableRandomUuid(),
                    title = calibration.metadata.rifleName.ifBlank { "Session Analysis" },
                    distanceYards = calibration.distanceYards,
                    caliberName = calibration.caliber.name,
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
                    timestampEpochMillis = portableCurrentTimeMillis(),
                    gunTypeName = calibration.gunType.name,
                    riserHeightInches = calibration.riserHeightInches,
                    zeroDistanceYards = calibration.zeroDistanceYards,
                    ballisticCoefficient = calibration.metadata.ballisticCoefficient,
                    distanceUnitName = calibration.distanceUnit.name,
                    velocityUnitName = calibration.velocityUnit.name,
                    notes = calibration.metadata.weatherNotes,
                    isActive = false,
                    isSession = true
                )
                targetDao.upsertTargetAnalysis(entity)
                Result.Success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
                val currentActive = targetDao.getActiveProfileStream().firstOrNull()
                val isCurrentlyActive = currentActive?.id == id
                targetDao.deleteTargetAnalysis(id)
                if (isCurrentlyActive) {
                    val remaining = targetDao.getTargetAnalysesStream().firstOrNull()?.firstOrNull()
                    if (remaining != null) {
                        targetDao.setActiveProfile(remaining.id)
                    } else {
                        targetDao.clearActiveProfile()
                    }
                }
                Result.Success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }
}
