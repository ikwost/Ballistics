package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.database.databaseIoDispatcher
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.data.dao.SectorDao
import com.eli.ballisticspec.data.entity.toDomain
import com.eli.ballisticspec.data.entity.toEntity
import com.eli.ballisticspec.domain.repository.SectorRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class OfflineFirstSectorRepository(
    private val sectorDao: SectorDao,
    private val ioDispatcher: CoroutineDispatcher = databaseIoDispatcher
) : SectorRepository {

    override fun getSectors(): Flow<List<Sector>> {
        return sectorDao.getSectorsFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getSectorsWithStages(): Flow<List<SectorWithStages>> {
        return sectorDao.getSectorsWithStagesFlow().map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getSector(id: String): Sector? = withContext(ioDispatcher) {
        sectorDao.getSectorById(id)?.toDomain()
    }

    override suspend fun saveSector(sector: Sector): Unit = withContext(ioDispatcher) {
        sectorDao.insertSector(sector.toEntity())
    }

    override suspend fun deleteSector(id: String): Unit = withContext(ioDispatcher) {
        sectorDao.deleteSectorById(id)
    }

    override fun getStagesForSector(sectorId: String): Flow<List<Stage>> {
        return sectorDao.getStagesForSectorFlow(sectorId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getStage(id: String): Stage? = withContext(ioDispatcher) {
        sectorDao.getStageById(id)?.toDomain()
    }

    override suspend fun saveStage(stage: Stage): Unit = withContext(ioDispatcher) {
        sectorDao.insertStage(stage.toEntity())
    }

    override suspend fun deleteStage(id: String): Unit = withContext(ioDispatcher) {
        sectorDao.deleteStageById(id)
    }

    override fun getTargetCardsForStage(stageId: String): Flow<List<TargetCard>> {
        return sectorDao.getTargetCardsForStageFlow(stageId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getTargetCard(id: String): TargetCard? = withContext(ioDispatcher) {
        sectorDao.getTargetCardById(id)?.toDomain()
    }

    override suspend fun saveTargetCard(card: TargetCard): Unit = withContext(ioDispatcher) {
        sectorDao.insertTargetCard(card.toEntity())
    }

    override suspend fun deleteTargetCard(id: String): Unit = withContext(ioDispatcher) {
        sectorDao.deleteTargetCardById(id)
    }

    override fun getTargetEntriesForCard(cardId: String): Flow<List<TargetEntry>> {
        return sectorDao.getTargetEntriesForCardFlow(cardId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getTargetEntries(cardId: String): List<TargetEntry> = withContext(ioDispatcher) {
        sectorDao.getTargetEntriesForCard(cardId).map { it.toDomain() }
    }

    override suspend fun saveTargetEntry(entry: TargetEntry): Unit = withContext(ioDispatcher) {
        sectorDao.insertTargetEntry(entry.toEntity())
    }

    override suspend fun saveTargetEntries(entries: List<TargetEntry>): Unit = withContext(ioDispatcher) {
        sectorDao.insertTargetEntries(entries.map { it.toEntity() })
    }

    override suspend fun deleteTargetEntry(id: String): Unit = withContext(ioDispatcher) {
        sectorDao.deleteTargetEntryById(id)
    }

    override fun getCardWithEntries(cardId: String): Flow<TargetCardWithEntries?> {
        return sectorDao.getCardWithEntriesFlow(cardId).map { relation ->
            relation?.toDomain()
        }
    }
}
