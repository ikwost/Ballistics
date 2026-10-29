package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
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
import androidx.compose.ui.draw.drawBehind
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
    emptyMessage: String = stringResource(R.string.shot_timer_no_shots),
    showSparkline: Boolean = false,
    liveRmsFlow: StateFlow<Float>? = null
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
            // Visual Cadence Sparkline: only rendered when explicitly requested (e.g. review) to prevent layout shifts during live capture
            if (showSparkline && splits.size >= 2) {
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
                val listeningSubtitle = when {
                    emptyMessage == stringResource(R.string.shot_timer_no_shots_recording) -> stringResource(R.string.shot_timer_recording)
                    emptyMessage == stringResource(R.string.shot_timer_no_shots_countdown) -> stringResource(R.string.shot_timer_standby)
                    else -> null
                }
                AcousticListeningRadar(
                    liveRmsFlow = liveRmsFlow,
                    message = emptyMessage,
                    subtitle = listeningSubtitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                )
            } else {
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()

                androidx.compose.runtime.LaunchedEffect(splits.size) {
                    if (splits.isNotEmpty()) {
                        listState.animateScrollToItem(splits.size - 1)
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

/**
 * Tactical Acoustic Listening Radar.
 * Provides active audio feedback during countdown and live recording before shots arrive.
 */
@Composable
internal fun AcousticListeningRadar(
    liveRmsFlow: StateFlow<Float>?,
    message: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val infiniteTransition = rememberInfiniteTransition(label = "listening_radar_pulse")
    val ambientPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_pulse"
    )
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_alpha"
    )

    val currentRms by (liveRmsFlow?.collectAsStateWithLifecycle() ?: remember { mutableFloatStateOf(0f) })
    val volumeScale = (currentRms * 1.5f).coerceIn(0f, 0.6f)
    val effectiveScale = ambientPulse + volumeScale

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(96.dp)
                .clearAndSetSemantics {}
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension / 3.4f

                // Outer expanding radar pulse ring
                drawCircle(
                    color = primaryColor.copy(alpha = (ringAlpha * (1f + currentRms * 0.8f)).coerceIn(0f, 0.6f)),
                    radius = baseRadius * effectiveScale,
                    center = center
                )

                // Secondary tactical ring
                drawCircle(
                    color = tertiaryColor.copy(alpha = 0.25f),
                    radius = baseRadius * 1.35f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Inner core circle
                drawCircle(
                    color = primaryColor.copy(alpha = 0.2f),
                    radius = baseRadius,
                    center = center
                )
            }

            Icon(
                imageVector = BallisticIcons.Target,
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

/**
 * Tactical Acoustic Listening Radar.
 * Provides active audio feedback during countdown and live recording before shots arrive.
 */
@Composable
internal fun AcousticListeningRadar(
    liveRmsFlow: StateFlow<Float>?,
    message: String,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val infiniteTransition = rememberInfiniteTransition(label = "listening_radar_pulse")
    val ambientPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_pulse"
    )
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_alpha"
    )

    val currentRms by (liveRmsFlow?.collectAsStateWithLifecycle() ?: remember { mutableFloatStateOf(0f) })
    val volumeScale = (currentRms * 1.5f).coerceIn(0f, 0.6f)
    val effectiveScale = ambientPulse + volumeScale

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(96.dp)
                .clearAndSetSemantics {}
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension / 3.4f

                // Outer expanding radar pulse ring
                drawCircle(
                    color = primaryColor.copy(alpha = (ringAlpha * (1f + currentRms * 0.8f)).coerceIn(0f, 0.6f)),
                    radius = baseRadius * effectiveScale,
                    center = center
                )

                // Secondary tactical ring
                drawCircle(
                    color = tertiaryColor.copy(alpha = 0.25f),
                    radius = baseRadius * 1.35f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Inner core circle
                drawCircle(
                    color = primaryColor.copy(alpha = 0.2f),
                    radius = baseRadius,
                    center = center
                )
            }

            Icon(
                imageVector = BallisticIcons.Target,
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(primaryColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.shot_timer_recording),
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            )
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
internal fun ShotSplitRow(
    shot: ShotRecord,
    index: Int,
    minSplit: Long?,
    maxSplit: Long?,
    hasDistinctSplits: Boolean
) {
    val isEven = index % 2 == 0
    val rowBg = if (isEven) {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f)
    } else {
        Color.Transparent
    }
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)

    AdaptiveSplitRow(
        isHeader = false,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shot_split_${shot.id}")
            .semantics(mergeDescendants = true) {}
            .background(rowBg)
            .drawBehind {
                drawLine(
                    color = dividerColor,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = "#${shot.shotNumber}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier,
            textAlign = TextAlign.Start
        )

        Box(
            modifier = Modifier,
            contentAlignment = Alignment.CenterStart
        ) {
            if (shot.shotNumber == 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "%.2fs", shot.splitTimeMillis / 1000.0),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(52.dp),
                        textAlign = TextAlign.End
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = stringResource(R.string.shot_timer_badge_first),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            } else {
                val isBest = hasDistinctSplits && shot.splitTimeMillis == minSplit
                val isSlow = hasDistinctSplits && shot.splitTimeMillis == maxSplit

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.US, "+%.2fs", shot.splitTimeMillis / 1000.0),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isBest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(52.dp),
                        textAlign = TextAlign.End
                    )
                    if (isBest) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.shot_timer_badge_best),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    } else if (isSlow) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = stringResource(R.string.shot_timer_badge_slow),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        val deltaToPar = shot.deltaToParMillis
        val lateLabel = stringResource(R.string.shot_timer_badge_late)
        val hasDelta = deltaToPar != null || shot.isLate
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
            style = if (hasDelta) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.End,
            color = totalTimeColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        // Standard phone widths (300dp - 412dp) retain clean 3-column table relationships.
        // Extreme accessibility font scaling (> 1.3f) or ultra-narrow windows (< 280dp) stack fields.
        val stacked = constraints.maxWidth < 280.dp.roundToPx() || density.fontScale > 1.3f
        if (stacked && isHeader) {
            layout(constraints.maxWidth, 0) {}
        } else {
            val numberWidth = (constraints.maxWidth * 13 / 100).coerceAtLeast(34.dp.roundToPx())
            val splitWidth = ((constraints.maxWidth - numberWidth) * 40 / 100).coerceAtLeast(84.dp.roundToPx())
            val remainingWidth = constraints.maxWidth - numberWidth - splitWidth

            val widths = if (stacked) {
                List(measurables.size) { constraints.maxWidth }
            } else {
                listOf(numberWidth, splitWidth, remainingWidth)
            }

            val children = measurables.mapIndexed { index, measurable ->
                measurable.measure(Constraints.fixedWidth(widths.getOrElse(index) { constraints.maxWidth }))
            }
            val gap = 4.dp.roundToPx()
            val height = if (stacked) {
                children.sumOf { it.height } + gap * (children.size - 1).coerceAtLeast(0)
            } else {
                children.maxOfOrNull { it.height } ?: 0
            }
            layout(constraints.maxWidth, height) {
                var cursor = 0
                children.forEach { child ->
                    child.placeRelative(
                        if (stacked) 0 else cursor,
                        if (stacked) cursor else (height - child.height) / 2
                    )
                    cursor += if (stacked) child.height + gap else child.width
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

