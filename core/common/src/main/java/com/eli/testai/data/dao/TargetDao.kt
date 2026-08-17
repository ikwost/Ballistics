package com.eli.testai.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.eli.testai.data.entity.TargetAnalysisEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TargetDao {
    @Query("SELECT * FROM target_analyses ORDER BY timestampEpochMillis DESC")
    fun getTargetAnalysesStream(): Flow<List<TargetAnalysisEntity>>

    @Query("SELECT * FROM target_analyses WHERE isActive = 1 LIMIT 1")
    fun getActiveProfileStream(): Flow<TargetAnalysisEntity?>

    @Upsert
    suspend fun upsertTargetAnalysis(target: TargetAnalysisEntity)

    @Query("DELETE FROM target_analyses WHERE id = :id")
    suspend fun deleteTargetAnalysis(id: String)

    @Query("UPDATE target_analyses SET isActive = 0")
    suspend fun clearAllActiveProfiles()

    @Query("UPDATE target_analyses SET isActive = 1 WHERE id = :id")
    suspend fun setActiveProfileById(id: String)

    @Transaction
    suspend fun setActiveProfile(id: String) {
        clearAllActiveProfiles()
        setActiveProfileById(id)
    }

    @Transaction
    suspend fun clearActiveProfile() {
        clearAllActiveProfiles()
    }

    @Transaction
    suspend fun replaceActiveProfile(target: TargetAnalysisEntity) {
        clearAllActiveProfiles()
        upsertTargetAnalysis(target)
    }
}
