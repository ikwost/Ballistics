package com.eli.ballisticspec.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.eli.ballisticspec.data.entity.SectorEntity
import com.eli.ballisticspec.data.entity.SectorWithStagesRelation
import com.eli.ballisticspec.data.entity.StageEntity
import com.eli.ballisticspec.data.entity.TargetCardEntity
import com.eli.ballisticspec.data.entity.TargetCardWithEntriesRelation
import com.eli.ballisticspec.data.entity.TargetEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SectorDao {

    // --- Sectors ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSector(sector: SectorEntity)

    @Delete
    suspend fun deleteSector(sector: SectorEntity)

    @Query("DELETE FROM sectors WHERE id = :id")
    suspend fun deleteSectorById(id: String)

    @Query("SELECT * FROM sectors ORDER BY sortOrder ASC, createdAtEpochMillis DESC")
    fun getSectorsFlow(): Flow<List<SectorEntity>>

    @Query("SELECT * FROM sectors WHERE id = :id")
    suspend fun getSectorById(id: String): SectorEntity?

    // --- Stages ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStage(stage: StageEntity)

    @Update
    suspend fun updateStage(stage: StageEntity)

    @Query("DELETE FROM stages WHERE id = :id")
    suspend fun deleteStageById(id: String)

    @Query("SELECT * FROM stages WHERE sectorId = :sectorId ORDER BY sortOrder ASC")
    fun getStagesForSectorFlow(sectorId: String): Flow<List<StageEntity>>

    @Query("SELECT * FROM stages WHERE id = :id")
    suspend fun getStageById(id: String): StageEntity?

    // --- Target Cards ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTargetCard(card: TargetCardEntity)

    @Query("DELETE FROM target_cards WHERE id = :id")
    suspend fun deleteTargetCardById(id: String)

    @Query("SELECT * FROM target_cards WHERE stageId = :stageId")
    fun getTargetCardsForStageFlow(stageId: String): Flow<List<TargetCardEntity>>

    @Query("SELECT * FROM target_cards WHERE id = :id")
    suspend fun getTargetCardById(id: String): TargetCardEntity?

    // --- Target Entries ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTargetEntry(entry: TargetEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTargetEntries(entries: List<TargetEntryEntity>)

    @Update
    suspend fun updateTargetEntry(entry: TargetEntryEntity)

    @Query("DELETE FROM target_entries WHERE id = :id")
    suspend fun deleteTargetEntryById(id: String)

    @Query("SELECT * FROM target_entries WHERE cardId = :cardId ORDER BY sortOrder ASC")
    fun getTargetEntriesForCardFlow(cardId: String): Flow<List<TargetEntryEntity>>

    @Query("SELECT * FROM target_entries WHERE cardId = :cardId ORDER BY sortOrder ASC")
    suspend fun getTargetEntriesForCard(cardId: String): List<TargetEntryEntity>

    // --- Relational Queries ---
    @Transaction
    @Query("SELECT * FROM target_cards WHERE id = :cardId")
    fun getCardWithEntriesFlow(cardId: String): Flow<TargetCardWithEntriesRelation?>

    @Transaction
    @Query("SELECT * FROM sectors ORDER BY sortOrder ASC, createdAtEpochMillis DESC")
    fun getSectorsWithStagesFlow(): Flow<List<SectorWithStagesRelation>>
}
