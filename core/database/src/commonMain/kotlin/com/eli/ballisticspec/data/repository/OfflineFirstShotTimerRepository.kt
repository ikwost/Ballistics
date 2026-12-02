package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.database.DatabaseReentrantLock
import com.eli.ballisticspec.core.database.withDatabaseLock
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.data.dao.ShotTimerDao
import com.eli.ballisticspec.data.entity.toEntity
import com.eli.ballisticspec.data.entity.toShotTimerSession
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class OfflineFirstShotTimerRepository(
    private val shotTimerDao: ShotTimerDao,
    private val ioDispatcher: CoroutineDispatcher
) : ShotTimerRepository {
    private val mutations = Mutex()
    private val admissions = DatabaseReentrantLock()
    private var nextAdmission = 0L
    private var appliedDraftMutation = 0L
    private val pendingDrafts = mutableMapOf<Long, String>()
    private val promotions = mutableMapOf<String, Long>()

    private fun admit(): Long = admissions.withDatabaseLock { ++nextAdmission }
    private fun validIdentity(session: ShotTimerSession) = session.shots.isEmpty() ||
        (session.id.isNotBlank() && session.shots.all { it.sessionId == session.id })

    /** Admission precedes IO; locking starts inside IO so a held dispatch does not own storage. */
    private suspend fun mutate(block: suspend () -> Result<Unit, DataError.LocalDatabase>): Result<Unit, DataError.LocalDatabase> =
        withContext(ioDispatcher + NonCancellable) {
            mutations.withLock {
                try { block() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { Result.Error(DataError.LocalDatabase.WRITE_FAILED) }
            }
        }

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
        val snapshot = session.copy(shots = session.shots.toList())
        if (!validIdentity(snapshot)) return Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        val ticket = admissions.withDatabaseLock { (++nextAdmission).also { pendingDrafts[it] = snapshot.id } }
        try {
            return mutate {
                val promoted = admissions.withDatabaseLock { (promotions[snapshot.id] ?: 0L) > ticket }
                if (ticket < appliedDraftMutation || promoted) return@mutate Result.Success(Unit)
                val sessionEntity = snapshot.toEntity().copy(isDraft = true)
                val shotEntities = snapshot.shots.map { it.toEntity() }
                shotTimerDao.upsertSessionWithShots(sessionEntity, shotEntities)
                appliedDraftMutation = ticket
                Result.Success(Unit)
            }
        } finally {
            admissions.withDatabaseLock {
                pendingDrafts.remove(ticket)
                promotions.entries.removeAll { (id, stamp) -> pendingDrafts.none { it.value == id && it.key < stamp } }
            }
        }
    }

    override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> {
        val snapshot = session.copy(shots = session.shots.toList())
        if (!validIdentity(snapshot)) return Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        val ticket = admit()
        return mutate {
            shotTimerDao.upsertSessionWithShots(snapshot.toEntity().copy(isDraft = false), snapshot.shots.map { it.toEntity() })
            admissions.withDatabaseLock {
                if (pendingDrafts.any { it.value == snapshot.id && it.key < ticket }) promotions[snapshot.id] = ticket
            }
            Result.Success(Unit)
        }
    }

    override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> {
        return mutate {
            shotTimerDao.deleteSessionWithShots(sessionId)
            Result.Success(Unit)
        }
    }

    override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> {
        val ticket = admit()
        return mutate {
            if (ticket < appliedDraftMutation) return@mutate Result.Success(Unit)
            shotTimerDao.clearDraftSessions()
            appliedDraftMutation = ticket
            Result.Success(Unit)
        }
    }
}
