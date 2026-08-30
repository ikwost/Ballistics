package com.eli.testai.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.eli.testai.data.entity.ShotRecordEntity
import com.eli.testai.data.entity.ShotTimerSessionEntity
import com.eli.testai.data.entity.ShotTimerSessionWithShots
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

    @Upsert
    suspend fun upsertSession(session: ShotTimerSessionEntity)

    @Upsert
    suspend fun upsertShots(shots: List<ShotRecordEntity>)

    @Transaction
    suspend fun upsertSessionWithShots(session: ShotTimerSessionEntity, shots: List<ShotRecordEntity>) {
        upsertSession(session)
        upsertShots(shots)
    }

    @Query("DELETE FROM shot_timer_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: String)

    @Query("DELETE FROM shot_timer_sessions WHERE isDraft = 1")
    suspend fun clearDraftSessions()
}
