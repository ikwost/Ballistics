package com.eli.ballisticspec.shottimer.ui

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalSpacing
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.shottimer.ui.components.ShotSplitHeader
import com.eli.ballisticspec.shottimer.ui.components.ShotSplitRow
import com.eli.ballisticspec.shottimer.ui.components.SplitCadenceSparkline
import java.util.Locale
import kotlin.math.roundToInt

private class ReviewLayoutMode {
    var twoPane by mutableStateOf(false)
    var summaryInList by mutableStateOf(false)
    var entireSummaryInList by mutableStateOf(false)
}

/** Stopped-only review. Keep this call in the stopped branch so a new run gets fresh UI state. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShotTimerStoppedReview(
    state: ShotTimerUiState.Ready,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
    profileContent: @Composable () -> Unit = {},
    setupContent: @Composable () -> Unit = {},
    controls: @Composable () -> Unit = {}
) {
    require(state.timerState is TimerState.Stopped)
    // These saveable states live above the adaptive layout, never keyed to changing Ready data.
    val listState = rememberLazyListState()
    val headerState = rememberTopAppBarState()
    val mode = remember { ReviewLayoutMode() }
    val behavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = headerState, canScroll = { !mode.twoPane && !mode.summaryInList }
    )
    val spacing = LocalSpacing.current
    val subsequent = remember(state.splits) { state.splits.drop(1).map { it.splitTimeMillis } }
    val min = subsequent.minOrNull()
    val max = subsequent.maxOrNull()
    val distinct = min != null && max != null && min != max && state.splits.size >= 3

    SubcomposeLayout(modifier.nestedScroll(behavior.nestedScrollConnection).clipToBounds()) { constraints ->
        val gap = spacing.medium.roundToPx()
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val candidatePaneWidth = ((width - gap) * 0.42f).roundToInt()
        val candidate = isLandscape && width >= 840.dp.roundToPx()
        val summaryWidth = if (candidate) candidatePaneWidth else width
        val measureConstraints = Constraints.fixedWidth(summaryWidth)
        val expanded = subcompose("expanded") {
            ReviewSummary(state, compact = false, active = { false }, alpha = { 1f })
        }.single().measure(measureConstraints)
        val buttons = subcompose("controls") {
            Column(Modifier.testTag("stopped_review_controls")) { controls() }
        }.single().measure(measureConstraints)
        mode.twoPane = candidate && expanded.height + buttons.height + gap <= height
        // Re-measure at full width if a candidate pane cannot fit its measured content.
        val effectiveExpanded = if (candidate && !mode.twoPane) subcompose("expanded_full") {
            ReviewSummary(state, false, active = { false }, alpha = { 1f })
        }.single().measure(Constraints.fixedWidth(width)) else expanded
        val effectiveButtons = if (candidate && !mode.twoPane) subcompose("controls_full") {
            Column(Modifier.testTag("stopped_review_controls")) { controls() }
        }.single().measure(Constraints.fixedWidth(width)) else buttons
        val listWidth = if (mode.twoPane) width - summaryWidth - gap else width
        val compact = subcompose("compact") {
            ReviewSummary(state, true, active = { false }, alpha = { 1f })
        }.single().measure(Constraints.fixedWidth(listWidth))
        // Short/large-text windows move supplemental metrics into the same list.
        // If compact summary and controls cannot leave 48dp, the compact summary scrolls too.
        val shortLandscape = isLandscape && !mode.twoPane && height < 480.dp.roundToPx()
        mode.summaryInList = !mode.twoPane && (shortLandscape || effectiveExpanded.height + effectiveButtons.height + gap + 48.dp.roundToPx() > height)
        mode.entireSummaryInList = mode.summaryInList && compact.height + effectiveButtons.height + gap + 48.dp.roundToPx() > height
        val resultsFirst = shortLandscape && !mode.entireSummaryInList
        if (!mode.twoPane && !mode.summaryInList) {
            val limit = (compact.height - effectiveExpanded.height).coerceAtMost(0).toFloat()
            if (headerState.heightOffsetLimit != limit) {
                val fraction = headerState.collapsedFraction
                headerState.heightOffsetLimit = limit
                headerState.heightOffset = limit * fraction
            }
        }
        val headerHeight = when {
            mode.twoPane -> effectiveExpanded.height
            mode.entireSummaryInList -> 0
            mode.summaryInList -> compact.height
            else -> (effectiveExpanded.height + headerState.heightOffset).roundToInt()
        }
        val listHeight = if (mode.twoPane) height else (height - headerHeight - effectiveButtons.height - gap).coerceAtLeast(0)
        val list = subcompose("list") {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = spacing.regular),
                verticalArrangement = Arrangement.spacedBy(spacing.small),
                modifier = Modifier.testTag("stopped_review_list")
            ) {
                item(key = "compact_summary", contentType = "summary") {
                    if (mode.entireSummaryInList) ReviewSummary(state, true, active = { true }, alpha = { 1f })
                }
                fun androidx.compose.foundation.lazy.LazyListScope.reviewDetails() {
                    item(key = "supplemental_metrics", contentType = "metrics") {
                        if (mode.summaryInList) ReviewSupplementalMetrics(state)
                    }
                    item(key = "profile", contentType = "profile") { profileContent() }
                    item(key = "setup", contentType = "setup") { setupContent() }
                }
                if (!resultsFirst) reviewDetails()
                if (state.splits.size >= 2) item(key = "cadence", contentType = "chart") {
                    SplitCadenceSparkline(state.splits, min ?: 0L, max ?: 1L,
                        Modifier.fillMaxWidth().height(spacing.extraLarge).padding(vertical = spacing.extraSmall))
                }
                item(key = "headings", contentType = "heading") { ShotSplitHeader() }
                if (state.splits.isEmpty()) item(key = "empty", contentType = "empty") {
                        Text(stringResource(R.string.shot_timer_no_shots_stopped), Modifier.padding(spacing.regular),
                        style = MaterialTheme.typography.bodyLarge)
                }
                itemsIndexed(state.splits, key = { _, shot -> shot.id }, contentType = { _, _ -> "shot" }) { index, shot ->
                    ShotSplitRow(shot, index, min, max, distinct)
                }
                if (resultsFirst) reviewDetails()
            }
        }.single().measure(Constraints.fixed(listWidth, listHeight))
        val header = subcompose("header") {
            // Clip at the changing viewport extent, including semantics and pointer bounds.
            Layout(
                modifier = Modifier.testTag("stopped_review_header").clipToBounds()
                    .scrollable(listState, Orientation.Vertical, reverseDirection = true),
                content = {
                    if (!mode.summaryInList && !mode.entireSummaryInList) ReviewSummary(state, false,
                        active = { mode.twoPane || headerState.collapsedFraction < 0.5f },
                        alpha = { if (mode.twoPane) 1f else 1f - headerState.collapsedFraction })
                    if (!mode.twoPane && !mode.entireSummaryInList) ReviewSummary(state, true,
                        active = { mode.summaryInList || headerState.collapsedFraction >= 0.5f },
                        alpha = { if (mode.summaryInList) 1f else headerState.collapsedFraction })
                }
            ) { measurables, headerConstraints ->
                val children = measurables.map { it.measure(Constraints.fixedWidth(headerConstraints.maxWidth)) }
                layout(headerConstraints.maxWidth, headerConstraints.maxHeight) {
                    children.forEach { it.placeRelative(0, 0) }
                }
            }
        }.single().measure(Constraints.fixed(if (mode.twoPane) summaryWidth else width, headerHeight.coerceAtMost(height)))
        layout(width, height) {
            if (mode.twoPane) {
                header.placeRelative(0, 0)
                effectiveButtons.placeRelative(0, height - effectiveButtons.height)
                list.placeRelative(summaryWidth + gap, 0)
            } else {
                header.placeRelative(0, 0)
                list.placeRelative(0, headerHeight)
                effectiveButtons.placeRelative(0, height - effectiveButtons.height)
            }
        }
    }
}

@Composable
private fun ReviewSummary(
    state: ShotTimerUiState.Ready,
    compact: Boolean,
    active: () -> Boolean,
    alpha: () -> Float,
    summaryTag: Boolean = true
) {
    val spacing = LocalSpacing.current
    val stopped = state.timerState as TimerState.Stopped
    val overPar = stopped.isParExceeded || (state.parTimeMillis != null && stopped.totalTimeMillis > state.parTimeMillis)
    val color = if (overPar) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Column(Modifier.fillMaxWidth().graphicsLayer { this.alpha = alpha() }
        .then(if (active()) Modifier.semantics(mergeDescendants = true) {} else Modifier.clearAndSetSemantics {})
        .then(if (summaryTag && active()) Modifier.testTag("stopped_review_summary") else Modifier)
        .padding(spacing.small), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        Text(stringResource(if (overPar) R.string.shot_timer_over_par else R.string.shot_timer_finished),
            color = color, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
            ReviewMetric(stringResource(R.string.shot_timer_col_total_time), String.format(Locale.US, "%.2fs", stopped.totalTimeMillis / 1000.0), color, prominent = !compact, inline = compact)
            ReviewMetric(stringResource(R.string.shot_timer_shots), state.splits.size.toString(), color, inline = compact)
        }
        if (!compact) ReviewSupplementalMetrics(state)
    }
}

private fun metricTime(millis: Long) = if (millis > 0) String.format(Locale.US, "%.2fs", millis / 1000.0) else "--"

@Composable
private fun ReviewMetric(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    prominent: Boolean = false,
    inline: Boolean = false
) {
    if (inline) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.extraSmall),
            itemVerticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace, color = color)
        }
    } else {
        Column(Modifier.widthIn(max = if (prominent) 320.dp else 180.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = if (prominent) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace, color = color)
        }
    }
}

@Composable
private fun ReviewSupplementalMetrics(state: ShotTimerUiState.Ready) {
    val spacing = LocalSpacing.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        ReviewMetric(stringResource(R.string.shot_timer_first_shot), metricTime(state.metrics.firstShotMs), MaterialTheme.colorScheme.onSurface)
        ReviewMetric(stringResource(R.string.shot_timer_best_split), metricTime(state.metrics.bestSplitMs), MaterialTheme.colorScheme.primary)
        ReviewMetric(stringResource(R.string.shot_timer_avg_split), metricTime(state.metrics.avgSplitMs), MaterialTheme.colorScheme.onSurface)
    }
}
