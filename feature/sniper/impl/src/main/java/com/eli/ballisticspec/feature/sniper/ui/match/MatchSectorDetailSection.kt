package com.eli.ballisticspec.feature.sniper.ui.match

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlin.math.roundToInt

@Composable
internal fun SectorDetailView(
    sectorWithStages: SectorWithStages,
    expandedStageIds: Set<String>,
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    onToggleStageExpanded: (String) -> Unit,
    onDeleteSector: (String) -> Unit,
    onExportSector: (SectorWithStages) -> Unit,
    onAddStage: (String) -> Unit,
    onDeleteStage: (String) -> Unit,
    onAddTarget: (String) -> Unit,
    onDeleteTarget: (String) -> Unit,
    onLoadStage: (List<TargetEntry>) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BallisticSpecCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sectorWithStages.sector.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.match_stages_programmed_format, sectorWithStages.stages.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            BallisticSpecButton(
                                text = stringResource(R.string.match_export_qr_button),
                                onClick = { onExportSector(sectorWithStages) },
                                icon = Icons.Default.QrCode,
                                variant = BallisticSpecButtonVariant.TONAL,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            )
                            IconButton(onClick = { onDeleteSector(sectorWithStages.sector.id) }) {
                                Icon(Icons.Default.Delete, stringResource(R.string.match_delete_match_cd), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    BallisticSpecButton(
                        text = stringResource(R.string.match_add_stage_button),
                        onClick = { onAddStage(sectorWithStages.sector.id) },
                        icon = Icons.Default.Add,
                        variant = BallisticSpecButtonVariant.OUTLINED,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        items(sectorWithStages.stages, key = { it.stage.id }) { stageWithCards ->
            val isExpanded = expandedStageIds.contains(stageWithCards.stage.id)
            StageCardItem(
                stageWithCards = stageWithCards,
                isExpanded = isExpanded,
                isMetric = isMetric,
                windSpeedUnit = windSpeedUnit,
                onToggleExpand = { onToggleStageExpanded(stageWithCards.stage.id) },
                onDeleteStage = { onDeleteStage(stageWithCards.stage.id) },
                onAddTarget = { cardId -> onAddTarget(cardId) },
                onDeleteTarget = onDeleteTarget,
                onLoadStage = { onLoadStage(stageWithCards.cards.flatMap { it.entries }) }
            )
        }
    }
}

@Composable
private fun StageCardItem(
    stageWithCards: StageWithCards,
    isExpanded: Boolean,
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    onToggleExpand: () -> Unit,
    onDeleteStage: () -> Unit,
    onAddTarget: (String) -> Unit,
    onDeleteTarget: (String) -> Unit,
    onLoadStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stage = stageWithCards.stage
    val totalTargets = stageWithCards.cards.sumOf { it.entries.size }

    BallisticSpecCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stage.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.match_stage_time_targets_format, stage.timeLimitSeconds, totalTargets),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (stage.description.isNotBlank()) {
                        Text(text = stage.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (totalTargets > 0) {
                        BallisticSpecButton(
                            text = stringResource(R.string.match_stage_engage_button),
                            onClick = onLoadStage,
                            icon = Icons.Default.PlayArrow,
                            variant = BallisticSpecButtonVariant.TONAL,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(onClick = onDeleteStage) {
                        Icon(Icons.Default.Delete, stringResource(R.string.match_delete_stage_cd), tint = MaterialTheme.colorScheme.outline)
                    }
                    IconButton(onClick = onToggleExpand) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) stringResource(R.string.match_stage_collapse_cd) else stringResource(R.string.match_stage_expand_cd)
                        )
                    }
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                stageWithCards.cards.forEach { cardWithEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cardWithEntries.card.cardName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        BallisticSpecButton(
                            text = stringResource(R.string.match_add_target_button),
                            onClick = { onAddTarget(cardWithEntries.card.id) },
                            icon = Icons.Default.Add,
                            variant = BallisticSpecButtonVariant.TONAL,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (cardWithEntries.entries.isEmpty()) {
                        Text(
                            text = stringResource(R.string.match_no_targets_in_card),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            cardWithEntries.entries.forEach { entry ->
                                TargetEntryRow(
                                    entry = entry,
                                    isMetric = isMetric,
                                    windSpeedUnit = windSpeedUnit,
                                    onDelete = { onDeleteTarget(entry.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TargetEntryRow(
    entry: TargetEntry,
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val distLabel = if (isMetric) "${entry.distanceMeters.roundToInt()}m" else "${UnitConverterUtil.convertMetersToYards(entry.distanceMeters).roundToInt()}yd"
    val windLabel = stringResource(R.string.unit_wind_speed)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val angleInfo = buildString {
                    append(distLabel)
                    if (entry.inclinationDegrees != 0f) append(" • ${entry.inclinationDegrees.toInt()}°")
                    if (entry.azimuthDegrees != 0f) append(" • Az ${entry.azimuthDegrees.toInt()}°")
                    entry.windSpeedMps?.let { wind -> append(" \u2022 $windLabel ${formatMatchWind(wind, windSpeedUnit)} ${windSpeedUnit.symbol}") }
                }
                Text(
                    text = angleInfo,
                    style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, stringResource(R.string.match_delete_target_cd), tint = MaterialTheme.colorScheme.outline)
            }
        }
    }
}
