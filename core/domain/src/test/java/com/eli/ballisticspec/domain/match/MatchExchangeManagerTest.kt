package com.eli.ballisticspec.domain.match

import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchExchangeManagerTest {

    @Test
    fun `export and import match preserves full hierarchy and values`() {
        val entry1 = TargetEntry(
            id = "e1",
            cardId = "c1",
            label = "Target A (Gong)",
            distanceMeters = 450f,
            inclinationDegrees = 3.5f,
            azimuthDegrees = 120f,
            windSpeedMps = 4.2f,
            windDirectionClock = 9f,
            targetWidthCm = 30f,
            targetHeightCm = 30f,
            targetShape = "CIRCLE",
            sortOrder = 0
        )
        val entry2 = TargetEntry(
            id = "e2",
            cardId = "c1",
            label = "Target B (IPSC)",
            distanceMeters = 680f,
            inclinationDegrees = 1.0f,
            azimuthDegrees = 125f,
            windSpeedMps = 5.0f,
            windDirectionClock = 10f,
            targetWidthCm = 45f,
            targetHeightCm = 75f,
            targetShape = "IPSC",
            sortOrder = 1
        )

        val card = TargetCard(id = "c1", stageId = "s1", profileId = "p1", cardName = "6.5 CM DOPE")
        val stage = Stage(id = "s1", sectorId = "sec1", name = "Stage 1 - Rooftop", timeLimitSeconds = 90, description = "5 positions, 2 shots each", sortOrder = 0)
        val sector = Sector(id = "sec1", name = "PRS Regional Championship 2026", sortOrder = 0, createdAtEpochMillis = 1700000000000L)

        val match = SectorWithStages(
            sector = sector,
            stages = listOf(
                StageWithCards(
                    stage = stage,
                    cards = listOf(
                        TargetCardWithEntries(
                            card = card,
                            entries = listOf(entry1, entry2)
                        )
                    )
                )
            )
        )

        // Export to compressed Base64
        val exportedString = MatchExchangeManager.exportToCompressedBase64(match)

        assertNotNull(exportedString)
        assertTrue(exportedString.startsWith(MatchExchangeManager.FORMAT_PREFIX))

        // Import back
        val importedMatch = MatchExchangeManager.importFromCompressedBase64(exportedString)

        assertEquals(match.sector.id, importedMatch.sector.id)
        assertEquals(match.sector.name, importedMatch.sector.name)
        assertEquals(1, importedMatch.stages.size)

        val importedStage = importedMatch.stages[0]
        assertEquals("s1", importedStage.stage.id)
        assertEquals("Stage 1 - Rooftop", importedStage.stage.name)
        assertEquals(90, importedStage.stage.timeLimitSeconds)
        assertEquals(1, importedStage.cards.size)

        val importedCard = importedStage.cards[0]
        assertEquals("c1", importedCard.card.id)
        assertEquals(2, importedCard.entries.size)

        assertEquals("Target A (Gong)", importedCard.entries[0].label)
        assertEquals(450f, importedCard.entries[0].distanceMeters)
        assertEquals(3.5f, importedCard.entries[0].inclinationDegrees)

        assertEquals("Target B (IPSC)", importedCard.entries[1].label)
        assertEquals(680f, importedCard.entries[1].distanceMeters)
    }
}
