package com.eli.ballisticspec.domain.repository

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotTimerSession
import kotlinx.coroutines.flow.Flow

interface ShotTimerRepository {
    fun getSessionsStream(): Flow<List<ShotTimerSession>>
    fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?>
    fun getLatestDraftStream(): Flow<ShotTimerSession?>
    suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase>
    suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase>
    suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase>
    suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase>
}

