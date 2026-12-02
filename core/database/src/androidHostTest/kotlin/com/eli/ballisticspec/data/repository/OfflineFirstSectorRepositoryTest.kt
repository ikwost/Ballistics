package com.eli.ballisticspec.data.repository

import app.cash.turbine.test
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.data.dao.SectorDao
import com.eli.ballisticspec.data.entity.SectorEntity
import com.eli.ballisticspec.data.entity.StageEntity
import com.eli.ballisticspec.data.entity.TargetCardEntity
import com.eli.ballisticspec.data.entity.TargetCardWithEntriesRelation
import com.eli.ballisticspec.data.entity.TargetEntryEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstSectorRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val dao: SectorDao = mockk(relaxed = true)
    private lateinit var repository: OfflineFirstSectorRepository

    @Before
    fun setup() {
        repository = OfflineFirstSectorRepository(
            sectorDao = dao,
            ioDispatcher = testDispatcher
        )
    }

    @Test
    fun `getSectors maps entities to domain models`() = runTest(testDispatcher) {
        val entity = SectorEntity(
            id = "sec-1",
            name = "Alpha Sector",
            sortOrder = 0,
            createdAtEpochMillis = 1000L
        )
        every { dao.getSectorsFlow() } returns flowOf(listOf(entity))

        repository.getSectors().test {
            val list = awaitItem()
            assertEquals(1, list.size)
            assertEquals("sec-1", list[0].id)
            assertEquals("Alpha Sector", list[0].name)
            awaitComplete()
        }
    }

    @Test
    fun `saveSector delegates to dao`() = runTest(testDispatcher) {
        val sector = Sector(id = "sec-1", name = "Alpha Sector", sortOrder = 0)
        repository.saveSector(sector)

        coVerify(exactly = 1) {
            dao.insertSector(match { it.id == "sec-1" && it.name == "Alpha Sector" })
        }
    }

    @Test
    fun `deleteSector delegates to dao`() = runTest(testDispatcher) {
        repository.deleteSector("sec-1")

        coVerify(exactly = 1) {
            dao.deleteSectorById("sec-1")
        }
    }

    @Test
    fun `getCardWithEntries maps relations correctly`() = runTest(testDispatcher) {
        val card = TargetCardEntity(id = "c1", stageId = "s1", profileId = "p1", cardName = "Card 1")
        val entry = TargetEntryEntity(
            id = "e1",
            cardId = "c1",
            label = "T1",
            distanceMeters = 500f,
            inclinationDegrees = 2f,
            azimuthDegrees = 180f,
            windSpeedMps = 3f,
            windDirectionClock = 9f,
            targetWidthCm = 40f,
            targetHeightCm = 40f,
            targetShape = "CIRCLE",
            sortOrder = 0
        )
        val relation = TargetCardWithEntriesRelation(card = card, entries = listOf(entry))

        every { dao.getCardWithEntriesFlow("c1") } returns flowOf(relation)

        repository.getCardWithEntries("c1").test {
            val result = awaitItem()
            assertNotNull(result)
            assertEquals("c1", result!!.card.id)
            assertEquals("Card 1", result.card.cardName)
            assertEquals(1, result.entries.size)
            assertEquals(500f, result.entries[0].distanceMeters)
            awaitComplete()
        }
    }

    @Test
    fun `getSectorsWithStages maps nested relations correctly`() = runTest(testDispatcher) {
        val sector = SectorEntity(id = "sec1", name = "Sector 1", sortOrder = 0, createdAtEpochMillis = 100L)
        val stage = StageEntity(id = "st1", sectorId = "sec1", name = "Stage 1", timeLimitSeconds = 90, description = "Props", sortOrder = 0)
        val card = TargetCardEntity(id = "c1", stageId = "st1", profileId = "p1", cardName = "Card 1")
        val entry = TargetEntryEntity(
            id = "e1",
            cardId = "c1",
            label = "T1",
            distanceMeters = 500f,
            inclinationDegrees = 0f,
            azimuthDegrees = 0f,
            windSpeedMps = null,
            windDirectionClock = null,
            targetWidthCm = 30f,
            targetHeightCm = 30f,
            targetShape = "CIRCLE",
            sortOrder = 0
        )
        val cardRelation = TargetCardWithEntriesRelation(card = card, entries = listOf(entry))
        val stageRelation = com.eli.ballisticspec.data.entity.StageWithCardsRelation(stage = stage, cards = listOf(cardRelation))
        val sectorRelation = com.eli.ballisticspec.data.entity.SectorWithStagesRelation(sector = sector, stages = listOf(stageRelation))

        every { dao.getSectorsWithStagesFlow() } returns flowOf(listOf(sectorRelation))

        repository.getSectorsWithStages().test {
            val list = awaitItem()
            assertEquals(1, list.size)
            val sec = list[0]
            assertEquals("sec1", sec.sector.id)
            assertEquals(1, sec.stages.size)
            assertEquals("st1", sec.stages[0].stage.id)
            assertEquals(1, sec.stages[0].cards.size)
            assertEquals(1, sec.stages[0].cards[0].entries.size)
            awaitComplete()
        }
    }
}
