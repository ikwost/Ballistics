package com.eli.testai.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.eli.testai.data.entity.TargetAnalysisEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TargetDao {
    @Query("SELECT * FROM target_analyses ORDER BY timestampEpochMillis DESC")
    fun getTargetAnalysesStream(): Flow<List<TargetAnalysisEntity>>

    @Upsert
    suspend fun upsertTargetAnalysis(target: TargetAnalysisEntity)

    @Query("DELETE FROM target_analyses WHERE id = :id")
    suspend fun deleteTargetAnalysis(id: String)
}
