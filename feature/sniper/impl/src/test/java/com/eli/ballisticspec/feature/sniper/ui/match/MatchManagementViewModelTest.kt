package com.eli.ballisticspec.feature.sniper.ui.match

import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.domain.match.MatchExchangeManager
import com.eli.ballisticspec.domain.repository.SectorRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MatchManagementViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val sectorRepository: SectorRepository = mockk(relaxed = true)
    private lateinit var viewModel: MatchManagementViewModel

    private val sampleSector = Sector(id = "sec-1", name = "PRS Regional 2026", sortOrder = 0)
    private val sampleStage = Stage(id = "st-1", sectorId = "sec-1", name = "Stage 1", timeLimitSeconds = 90, description = "Props", sortOrder = 0)
    private val sampleCard = TargetCard(id = "c-1", stageId = "st-1", cardName = "DOPE Card")
    private val sampleEntry = TargetEntry(id = "e-1", cardId = "c-1", label = "Target A", distanceMeters = 500f, sortOrder = 0)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        val fullSector = SectorWithStages(
            sector = sampleSector,
            stages = listOf(
                StageWithCards(
                    stage = sampleStage,
                    cards = listOf(
                        TargetCardWithEntries(
                            card = sampleCard,
                            entries = listOf(sampleEntry)
                        )
                    )
                )
            )
        )
        every { sectorRepository.getSectorsWithStages() } returns flowOf(listOf(fullSector))

        viewModel = MatchManagementViewModel(
            sectorRepository = sectorRepository,
            ioDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init loads sectors with full hierarchy`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.sectors.size)
        val sec = state.sectors[0]
        assertEquals("sec-1", sec.sector.id)
        assertEquals(1, sec.stages.size)
        assertEquals("st-1", sec.stages[0].stage.id)
        assertEquals(1, sec.stages[0].cards.size)
        assertEquals(1, sec.stages[0].cards[0].entries.size)
        assertEquals("Target A", sec.stages[0].cards[0].entries[0].label)
    }

    @Test
    fun `createSector delegates to repository`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(MatchManagementUiAction.CreateSector(name = "New Match"))
        advanceUntilIdle()

        coVerify(atLeast = 1) {
            sectorRepository.saveSector(match { it.name == "New Match" })
        }
    }

    @Test
    fun `createStage creates stage and default card`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(
            MatchManagementUiAction.CreateStage(
                sectorId = "sec-1",
                name = "Stage 2",
                timeLimitSeconds = 120,
                description = "Prone"
            )
        )
        advanceUntilIdle()

        coVerify(atLeast = 1) {
            sectorRepository.saveStage(match { it.name == "Stage 2" && it.timeLimitSeconds == 120 })
            sectorRepository.saveTargetCard(match { it.cardName == "DOPE Card" })
        }
    }

    @Test
    fun `importSector imports and saves full match hierarchy`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val match = SectorWithStages(
            sector = sampleSector,
            stages = listOf(
                StageWithCards(
                    stage = sampleStage,
                    cards = listOf(
                        TargetCardWithEntries(
                            card = sampleCard,
                            entries = listOf(sampleEntry)
                        )
                    )
                )
            )
        )
        val payload = MatchExchangeManager.exportToCompressedBase64(match)

        viewModel.onAction(MatchManagementUiAction.ImportSector(payload))
        advanceUntilIdle()

        coVerify(atLeast = 1) {
            sectorRepository.saveSector(match { it.id == "sec-1" })
            sectorRepository.saveStage(match { it.id == "st-1" })
            sectorRepository.saveTargetCard(match { it.id == "c-1" })
            sectorRepository.saveTargetEntries(match { it.size == 1 && it[0].id == "e-1" })
        }
        assertNotNull(viewModel.uiState.value.successMessage)
    }
}
