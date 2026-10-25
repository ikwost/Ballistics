package com.eli.ballisticspec.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.eli.ballisticspec.data.entity.ShotRecordEntity
import com.eli.ballisticspec.data.entity.ShotTimerSessionEntity
import com.eli.ballisticspec.data.entity.ShotTimerSessionWithShots
import kotlinx.coroutines.flow.Flow

@Dao
interface ShotTimerDao {
    @Transaction
    @Query("SELECT * FROM shot_timer_sessions WHERE isDraft = 0 ORDER BY timestampEpochMillis DESC")
    fun getSessionsStream(): Flow<List<ShotTimerSessionWithShots>>

    @Transaction
    @Query("SELECT * FROM shot_timer_sessions WHERE id = :id LIMIT 1")
    fun getSessionByIdStream(id: String): Flow<ShotTimerSessionWithShots?>

    @Transaction
    @Query("SELECT * FROM shot_timer_sessions WHERE isDraft = 1 ORDER BY timestampEpochMillis DESC LIMIT 1")
    fun getLatestDraftStream(): Flow<ShotTimerSessionWithShots?>

    @Query("DELETE FROM shot_records WHERE sessionId = :sessionId")
    suspend fun deleteShotsBySessionId(sessionId: String)

    @Upsert
    suspend fun upsertSession(session: ShotTimerSessionEntity)

    @Upsert
    suspend fun upsertShots(shots: List<ShotRecordEntity>)

    @Transaction
    suspend fun upsertSessionWithShots(session: ShotTimerSessionEntity, shots: List<ShotRecordEntity>) {
        if (session.isDraft) clearDraftSessions()
        upsertSession(session)
        deleteShotsBySessionId(session.id)
        upsertShots(shots)
    }

    @Query("DELETE FROM shot_timer_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: String)

    @Transaction
    suspend fun deleteSessionWithShots(id: String) {
        deleteShotsBySessionId(id)
        deleteSessionById(id)
    }

    @Query("DELETE FROM shot_timer_sessions WHERE isDraft = 1")
    suspend fun clearDraftSessions()
}
