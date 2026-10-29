package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecEmptyState
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.ShotRecord
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.util.Locale

@Composable
fun ShotSplitTable(
    splits: ImmutableList<ShotRecord>,
    modifier: Modifier = Modifier,
    emptyMessage: String = stringResource(R.string.shot_timer_no_shots)
) {
    val subsequentSplits = remember(splits) {
        if (splits.size >= 2) splits.drop(1).map { it.splitTimeMillis } else emptyList()
    }
    val minSplit = remember(subsequentSplits) { subsequentSplits.minOrNull() }
    val maxSplit = remember(subsequentSplits) { subsequentSplits.maxOrNull() }
    val hasDistinctSplits = minSplit != null && maxSplit != null && minSplit != maxSplit && splits.size >= 3

    BallisticSpecCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
        ) {
            // Visual Cadence Sparkline (when at least 2 shots are recorded)
            if (splits.size >= 2) {
                SplitCadenceSparkline(
                    splits = splits,
                    minSplit = minSplit ?: 0L,
                    maxSplit = maxSplit ?: 1L,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }

            ShotSplitHeader()

            if (splits.isEmpty()) {
                BallisticSpecEmptyState(
                    title = emptyMessage,
                    subtitle = "",
                    icon = BallisticIcons.Analytics,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                )
            } else {
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()

                androidx.compose.runtime.LaunchedEffect(splits.size) {
                    if (splits.isNotEmpty()) {
                        listState.scrollToItem(splits.size - 1)
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(
                        items = splits,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "shot_split_row" }
                    ) { index, shot ->
                        ShotSplitRow(shot, index, minSplit, maxSplit, hasDistinctSplits)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SplitCadenceSparkline(
    splits: List<ShotRecord>,
    minSplit: Long,
    maxSplit: Long,
    modifier: Modifier = Modifier
) {
    val spread = (maxSplit - minSplit).coerceAtLeast(1L).toFloat()
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val neutralColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        if (splits.isEmpty()) return@Canvas
        val slotWidth = size.width / splits.size
        val gap = minOf(4.dp.toPx(), slotWidth * 0.25f)
        splits.forEachIndexed { index, shot ->
            val isFirst = shot.shotNumber == 1
            val fraction = if (isFirst) {
                0.5f
            } else if (minSplit == maxSplit) {
                0.6f
            } else {
                ((shot.splitTimeMillis - minSplit).toFloat() / spread).coerceIn(0.2f, 1.0f)
            }

            val barColor = when {
                shot.isLate -> errorColor
                isFirst -> neutralColor
                shot.splitTimeMillis == minSplit && minSplit != maxSplit -> primaryColor
                else -> tertiaryColor
            }

            drawRect(barColor, Offset(index * slotWidth, size.height * (1f - fraction)),
                Size((slotWidth - gap).coerceAtLeast(0f), size.height * fraction))
        }
    }
}


/** Reused in the stopped review without a nested scrolling container. */
@Composable
internal fun ShotSplitHeader() {
            // Header Row
            AdaptiveSplitRow(
                isHeader = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.shot_timer_col_shot_num),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier,
                    textAlign = TextAlign.Start
                )
                Text(
                    text = stringResource(R.string.shot_timer_split),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.shot_timer_col_total_time),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )

}

@Composable
internal fun ShotSplitRow(shot: ShotRecord, index: Int, minSplit: Long?, maxSplit: Long?, hasDistinctSplits: Boolean) {
                        val isEven = index % 2 == 0
                        val rowBg = if (isEven) {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f)
                        } else {
                            Color.Transparent
                        }

                        AdaptiveSplitRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shot_split_${shot.id}")
                            .semantics(mergeDescendants = true) {}
                                .clip(MaterialTheme.shapes.small)
                                .background(rowBg)
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "#${shot.shotNumber}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier,
                                textAlign = TextAlign.Start
                            )

                            Box(
                                modifier = Modifier,
                                contentAlignment = Alignment.Center
                            ) {
                                if (shot.shotNumber == 1) {
                                    FlowRow(
                                        itemVerticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.2fs", shot.splitTimeMillis / 1000.0),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(5.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.shot_timer_badge_first),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                } else {
                                    val isBest = hasDistinctSplits && shot.splitTimeMillis == minSplit
                                    val isSlow = hasDistinctSplits && shot.splitTimeMillis == maxSplit

                                    FlowRow(
                                        itemVerticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "+%.2fs", shot.splitTimeMillis / 1000.0),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (isBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                            textAlign = TextAlign.Center
                                        )
                                        if (isBest) {
                                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(5.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.shot_timer_badge_best),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Black,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        } else if (isSlow) {
                                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(5.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.shot_timer_badge_slow),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Black,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val deltaToPar = shot.deltaToParMillis
                            val lateLabel = stringResource(R.string.shot_timer_badge_late)
                            val totalTimeText = when {
                                shot.isOvertimePenalty && deltaToPar != null -> {
                                    String.format(Locale.US, stringResource(R.string.shot_timer_total_overtime_format), shot.absoluteTimeMillis / 1000.0, deltaToPar / 1000.0)
                                }
                                shot.isWithinGraceWindow && deltaToPar != null -> {
                                    String.format(Locale.US, stringResource(R.string.shot_timer_total_grace_format), shot.absoluteTimeMillis / 1000.0, deltaToPar / 1000.0)
                                }
                                shot.isLate && deltaToPar != null -> {
                                    String.format(Locale.US, "%.2fs (+%.2fs)", shot.absoluteTimeMillis / 1000.0, deltaToPar / 1000.0)
                                }
                                shot.isLate -> {
                                    String.format(Locale.US, "%.2fs (%s)", shot.absoluteTimeMillis / 1000.0, lateLabel)
                                }
                                else -> {
                                    String.format(Locale.US, "%.2fs", shot.absoluteTimeMillis / 1000.0)
                                }
                            }

                            val totalTimeColor = when {
                                shot.isOvertimePenalty -> MaterialTheme.colorScheme.error
                                shot.isWithinGraceWindow -> MaterialTheme.colorScheme.tertiary
                                shot.isLate -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Text(
                                text = totalTimeText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.End,
                                color = totalTimeColor,
                                modifier = Modifier
                            )
                        }
}

@Composable
private fun AdaptiveSplitRow(
    modifier: Modifier,
    isHeader: Boolean = false,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    Layout(content = {
        content()
        if (!isHeader) {
            listOf(R.string.shot_timer_col_shot_num, R.string.shot_timer_split, R.string.shot_timer_col_total_time)
                .forEachIndexed { index, label ->
                    Text(
                        stringResource(label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = when (index) {
                            0 -> TextAlign.Start
                            1 -> TextAlign.Center
                            else -> TextAlign.End
                        }
                    )
                }
        }
    }, modifier = modifier) { measurables, constraints ->
        // Ordinary phone widths retain the same column relationships as wide windows.
        // Large text and very narrow windows label each field inside its own row.
        val stacked = constraints.maxWidth < 280.dp.roundToPx() || density.fontScale > 1.3f
        if (stacked && isHeader) {
            layout(constraints.maxWidth, 0) {}
        } else {
            val numberWidth = constraints.maxWidth * 14 / 100
            val splitWidth = (constraints.maxWidth - numberWidth) / 2
            val labelWidth = constraints.maxWidth / 3
            val widths = if (stacked) List(3) { constraints.maxWidth - labelWidth } else listOf(
                numberWidth, splitWidth, constraints.maxWidth - numberWidth - splitWidth)
            val children = measurables.take(3).mapIndexed { index, measurable ->
                measurable.measure(Constraints.fixedWidth(widths[index]))
            }
            val labels = if (stacked) measurables.drop(3).map {
                it.measure(Constraints.fixedWidth(labelWidth))
            } else emptyList()
            val gap = 4.dp.roundToPx()
            val rowHeights = children.mapIndexed { index, child ->
                if (stacked) maxOf(child.height, labels[index].height) else child.height
            }
            val height = if (stacked) rowHeights.sum() + gap * 2 else children.maxOf { it.height }
            layout(constraints.maxWidth, height) {
                var cursor = 0
                children.forEachIndexed { index, child ->
                    if (stacked) {
                        labels[index].placeRelative(0, cursor + (rowHeights[index] - labels[index].height) / 2)
                        child.placeRelative(labelWidth, cursor + (rowHeights[index] - child.height) / 2)
                        cursor += rowHeights[index] + gap
                    } else {
                        child.placeRelative(cursor, (height - child.height) / 2)
                        cursor += child.width
                    }
                }
            }
        }
    }
}

@Preview(name = "Light Mode - Empty", showBackground = true)
@Composable
private fun ShotSplitTableEmptyLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        ShotSplitTable(
            splits = persistentListOf()
        )
    }
}

@Preview(name = "Dark Mode - Populated Splits", showBackground = true)
@Composable
private fun ShotSplitTablePopulatedDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ShotSplitTable(
            splits = persistentListOf(
                ShotRecord(id = "1", sessionId = "1", shotNumber = 1, absoluteTimeMillis = 1200L, splitTimeMillis = 1200L),
                ShotRecord(id = "2", sessionId = "1", shotNumber = 2, absoluteTimeMillis = 1750L, splitTimeMillis = 550L),
                ShotRecord(id = "3", sessionId = "1", shotNumber = 3, absoluteTimeMillis = 2300L, splitTimeMillis = 550L),
                ShotRecord(id = "4", sessionId = "1", shotNumber = 4, absoluteTimeMillis = 3100L, splitTimeMillis = 800L, isLate = true, deltaToParMillis = 100L)
            )
        )
    }
}

