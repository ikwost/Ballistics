package com.eli.ballisticspec.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Insert
import androidx.room.Update
import androidx.room.OnConflictStrategy
import com.eli.ballisticspec.core.model.ProfileTitlePolicy
import com.eli.ballisticspec.data.entity.TargetAnalysisEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TargetDao {
    @Query("SELECT * FROM target_analyses WHERE isSession = 0 ORDER BY timestampEpochMillis DESC")
    fun getTargetAnalysesStream(): Flow<List<TargetAnalysisEntity>>

    @Query("SELECT * FROM target_analyses WHERE isSession = 0 AND isActive = 1 LIMIT 1")
    fun getActiveProfileStream(): Flow<TargetAnalysisEntity?>

    @Query("SELECT * FROM target_analyses WHERE isSession = 1 ORDER BY timestampEpochMillis DESC")
    fun getTargetSessionsStream(): Flow<List<TargetAnalysisEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTargetAnalysis(target: TargetAnalysisEntity)

    @Update(onConflict = OnConflictStrategy.ABORT)
    suspend fun updateTargetAnalysis(target: TargetAnalysisEntity): Int

    @Query("SELECT EXISTS(SELECT 1 FROM target_analyses WHERE id = :id)")
    suspend fun containsId(id: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM target_analyses WHERE normalizedProfileTitle = :key AND id != :id)")
    suspend fun containsOtherTitle(key: String, id: String): Boolean

    @Transaction
    suspend fun upsertTargetAnalysis(target: TargetAnalysisEntity) {
        require(target.isSession || ProfileTitlePolicy.isValid(target.title)) { "Invalid profile title" }
        val key = if (target.isSession) null else ProfileTitlePolicy.key(target.title)
        if (key != null && containsOtherTitle(key, target.id)) throw DuplicateProfileTitleException()
        val canonical = target.copy(normalizedProfileTitle = key)
        // Room @Upsert may swallow a secondary UNIQUE violation. Use explicit ABORT writes.
        if (containsId(target.id)) check(updateTargetAnalysis(canonical) == 1)
        else insertTargetAnalysis(canonical)
    }

    @Query("DELETE FROM target_analyses WHERE id = :id")
    suspend fun deleteTargetAnalysis(id: String)

    @Query("UPDATE target_analyses SET isActive = 0 WHERE isSession = 0")
    suspend fun clearAllActiveProfiles()

    @Query("UPDATE target_analyses SET isActive = 1 WHERE id = :id AND isSession = 0")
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
        upsertTargetAnalysis(target)
        if (!target.isSession) {
            clearAllActiveProfiles()
            setActiveProfileById(target.id)
        }
    }
}

/** Known transaction preflight failure; unrelated constraints retain generic failure handling. */
internal class DuplicateProfileTitleException : IllegalArgumentException("Duplicate profile title")
