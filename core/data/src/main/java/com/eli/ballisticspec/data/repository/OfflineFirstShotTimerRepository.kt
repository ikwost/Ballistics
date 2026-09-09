package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.data.dao.ShotTimerDao
import com.eli.ballisticspec.data.entity.toEntity
import com.eli.ballisticspec.data.entity.toShotTimerSession
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class OfflineFirstShotTimerRepository(
    private val shotTimerDao: ShotTimerDao,
    private val ioDispatcher: CoroutineDispatcher
) : ShotTimerRepository {

    override fun getSessionsStream(): Flow<List<ShotTimerSession>> {
        return shotTimerDao.getSessionsStream()
            .map { list -> list.map { it.toShotTimerSession() } }
            .flowOn(ioDispatcher)
    }

    override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> {
        return shotTimerDao.getSessionByIdStream(sessionId)
            .map { it?.toShotTimerSession() }
            .flowOn(ioDispatcher)
    }

    override fun getLatestDraftStream(): Flow<ShotTimerSession?> {
        return shotTimerDao.getLatestDraftStream()
            .map { it?.toShotTimerSession() }
            .flowOn(ioDispatcher)
    }

    override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
                shotTimerDao.clearDraftSessions()
                val sessionEntity = session.toEntity().copy(isDraft = true)
                val shotEntities = session.shots.map { it.toEntity() }
                shotTimerDao.upsertSessionWithShots(sessionEntity, shotEntities)
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }

    override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
                val sessionEntity = session.toEntity().copy(isDraft = false)
                val shotEntities = session.shots.map { it.toEntity() }
                shotTimerDao.upsertSessionWithShots(sessionEntity, shotEntities)
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }

    override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
                shotTimerDao.deleteSessionWithShots(sessionId)
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }

    override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> {
        return withContext(ioDispatcher) {
            try {
                shotTimerDao.clearDraftSessions()
                Result.Success(Unit)
            } catch (e: Exception) {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        }
    }
}
