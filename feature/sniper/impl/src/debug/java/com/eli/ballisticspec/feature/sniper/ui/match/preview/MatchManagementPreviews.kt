package com.eli.ballisticspec.feature.sniper.ui.match.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementContent
import com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementUiState

/** Fixed model snapshots; no repository, ViewModel, export generation or solver invocation. */
internal object MatchManagementPreviewFixtures {
    val empty = MatchManagementUiState()

    private val sector = Sector(
        id = "preview-sector-1",
        name = "Training match",
        createdAtEpochMillis = 1_700_000_000_000L
    )
    private val stage = Stage(
        id = "preview-stage-1",
        sectorId = sector.id,
        name = "Stage 1",
        timeLimitSeconds = 90,
        description = "Two targets from the barricade"
    )
    private val card = TargetCard(
        id = "preview-card-1",
        stageId = stage.id,
        cardName = "DOPE Card"
    )
    private val entries = listOf(
        TargetEntry(
            id = "preview-target-1",
            cardId = card.id,
            label = "Target A",
            distanceMeters = 300f,
            windSpeedMps = 3f,
            windDirectionClock = 3f
        ),
        TargetEntry(
            id = "preview-target-2",
            cardId = card.id,
            label = "Target B",
            distanceMeters = 500f,
            inclinationDegrees = 5f,
            sortOrder = 1
        )
    )
    val populated = MatchManagementUiState(
        sectors = listOf(
            SectorWithStages(
                sector = sector,
                stages = listOf(
                    StageWithCards(
                        stage = stage,
                        cards = listOf(TargetCardWithEntries(card = card, entries = entries))
                    )
                )
            )
        ),
        selectedSectorId = sector.id,
        expandedStageIds = setOf(stage.id),
        isMetric = true,
        windSpeedUnit = WindSpeedUnit.METERS_PER_SECOND
    )
}

@Composable
internal fun MatchManagementPreview(state: MatchManagementUiState) {
    BallisticPreviewEnvironment(darkTheme = false) {
        MatchManagementContent(
            state = state,
            onAction = {},
            onNavigateBack = {},
            onLoadStageIntoSniperHud = {},
            onCopyExportPayload = {}
        )
    }
}

@Preview(name = "Match Empty", widthDp = 360, heightDp = 800)
@Composable
fun MatchManagementEmptyPreview() = MatchManagementPreview(MatchManagementPreviewFixtures.empty)

@Preview(name = "Match Populated", widthDp = 360, heightDp = 800)
@Composable
fun MatchManagementPopulatedPreview() = MatchManagementPreview(MatchManagementPreviewFixtures.populated)
