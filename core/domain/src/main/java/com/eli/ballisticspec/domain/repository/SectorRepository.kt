package com.eli.ballisticspec.domain.repository

import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import kotlinx.coroutines.flow.Flow

interface SectorRepository {
    fun getSectors(): Flow<List<Sector>>
    fun getSectorsWithStages(): Flow<List<SectorWithStages>>
    suspend fun getSector(id: String): Sector?
    suspend fun saveSector(sector: Sector)
    suspend fun deleteSector(id: String)

    fun getStagesForSector(sectorId: String): Flow<List<Stage>>
    suspend fun getStage(id: String): Stage?
    suspend fun saveStage(stage: Stage)
    suspend fun deleteStage(id: String)

    fun getTargetCardsForStage(stageId: String): Flow<List<TargetCard>>
    suspend fun getTargetCard(id: String): TargetCard?
    suspend fun saveTargetCard(card: TargetCard)
    suspend fun deleteTargetCard(id: String)

    fun getTargetEntriesForCard(cardId: String): Flow<List<TargetEntry>>
    suspend fun getTargetEntries(cardId: String): List<TargetEntry>
    suspend fun saveTargetEntry(entry: TargetEntry)
    suspend fun saveTargetEntries(entries: List<TargetEntry>)
    suspend fun deleteTargetEntry(id: String)

    fun getCardWithEntries(cardId: String): Flow<TargetCardWithEntries?>
}
