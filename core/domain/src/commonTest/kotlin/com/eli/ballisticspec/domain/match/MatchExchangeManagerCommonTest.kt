package com.eli.ballisticspec.domain.match

import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MatchExchangeManagerCommonTest {

    @Test
    fun roundTripsMatchHierarchyAndUnprefixedTrimmedPayload() {
        val sample = SectorWithStages(
            sector = Sector(
                id = "sec1",
                name = "PRS Match",
                sortOrder = 0,
                createdAtEpochMillis = 1_700_000_000_000L
            ),
            stages = listOf(
                StageWithCards(
                    stage = Stage(
                        id = "st1",
                        sectorId = "sec1",
                        name = "Stage 1",
                        timeLimitSeconds = 90,
                        description = "Prone",
                        sortOrder = 0
                    ),
                    cards = listOf(
                        TargetCardWithEntries(
                            card = TargetCard(
                                id = "c1",
                                stageId = "st1",
                                profileId = "p1",
                                cardName = "6.5 CM"
                            ),
                            entries = listOf(
                                TargetEntry(
                                    id = "e1",
                                    cardId = "c1",
                                    label = "Steel",
                                    distanceMeters = 500f,
                                    inclinationDegrees = 0f,
                                    azimuthDegrees = 90f,
                                    windSpeedMps = 4f,
                                    windDirectionClock = 3f,
                                    targetWidthCm = 30f,
                                    targetHeightCm = 30f,
                                    targetShape = "CIRCLE",
                                    sortOrder = 0
                                )
                            )
                        )
                    )
                )
            )
        )

        val encoded = MatchExchangeManager.exportToCompressedBase64(sample)
        assertTrue(encoded.startsWith(MatchExchangeManager.FORMAT_PREFIX))
        assertEquals(sample, MatchExchangeManager.importFromCompressedBase64(encoded))

        val unprefixedWithWhitespace = "  ${encoded.removePrefix(MatchExchangeManager.FORMAT_PREFIX)}\n"
        assertEquals(sample, MatchExchangeManager.importFromCompressedBase64(unprefixedWithWhitespace))
    }

    @Test
    fun decodesPinnedWireFixtureFromRfc1952GzipBase64() {
        val pinnedWirePayload =
            "BSPEC1:H4sIAAAAAAAC/2WQQUvEMBCF/8qS87J00VW2N+kuWNiqbA8exENMxnYwTUI6Ilj8705St4XaHJp8mXnvTQbRgyIXRD4I1CKPx61YCys74NPTuV5VklTLqHeBHoMGrs3WQgWQBPqOjt6ptkJjsBf59jabvx/uIdkA85dh3M42FF1G7/K/bx2LVxEQdnDCDqkG5axmrT27a+hVQE/obEwZnIVFQjZXMujRO+4m6+ST0pRzEh/cO5qR+Ahiy8MY5mazWxWVYEWwFPBvnqQFl9JyUjbyDUwaAfjPUZG9rIIKCAK37rJswxOgVQatjBMcoAkQVdOF/Mbuk9oJ7hP9QqtrD6Arz+z6gg4Y+AlZozBOfYj8Kl6QDA3QM2pqi45ZNsN7wKalJa1b6eOgRXkuTsflQ76m9Qt+M7jAKQIAAA=="
        val decoded = MatchExchangeManager.importFromCompressedBase64(pinnedWirePayload)
        assertEquals("sec1", decoded.sector.id)
        assertEquals("PRS Match", decoded.sector.name)
        assertEquals("st1", decoded.stages.single().stage.id)
        assertEquals("Steel", decoded.stages.single().cards.single().entries.single().label)
        assertEquals(500f, decoded.stages.single().cards.single().entries.single().distanceMeters)
    }

    @Test
    fun enforcesBoundedGzipAndRejectsCorruptOrInvalidBase64Payloads() {
        val raw = "match-exchange-limit-check-0123456789".repeat(20).encodeToByteArray()
        val compressed = MatchExchangeGzipCodec.compress(raw)
        assertContentEquals(raw, MatchExchangeGzipCodec.decompress(compressed, raw.size))

        assertFailsWith<IllegalArgumentException> {
            MatchExchangeGzipCodec.decompress(compressed, raw.size - 1)
        }
        assertFailsWith<IllegalArgumentException> {
            MatchExchangeManager.importFromCompressedBase64("BSPEC1:!!!not-valid-base64!!!")
        }
        assertFailsWith<IllegalArgumentException> {
            MatchExchangeManager.importFromCompressedBase64("BSPEC1:AQIDBA==")
        }
    }
}
