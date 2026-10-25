package com.eli.ballisticspec.core.ui.components.picker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

/**
 * 3D wheel with bounded repeated virtual cycles; very large option lists use one cycle.
 * Fully phase-deferred graphics layer transformations for jitter-free 120Hz scrolling.
 */
@Composable
fun <T> BallisticWheelPicker(
    items: ImmutableList<T>,
    modifier: Modifier = Modifier,
    initialSelectedIndex: Int = 0,
    onSelectedIndexChanged: (Int) -> Unit = {},
    itemLabel: @Composable (T) -> String = { it.toString() },
    onItemClick: ((Int) -> Unit)? = null,
    isInfinite: Boolean = true,
    itemHeight: Dp = 52.dp,
    visibleItemsCount: Int = 5
) {
    if (items.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    val safeInitialIndex = initialSelectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))

    // Complete virtual cycles bounded by the framework's Int item count.
    val count = WheelPickerIndexMath.virtualCount(items.size, isInfinite)
    val startIndex = WheelPickerIndexMath.initialVirtualIndex(items.size, isInfinite, safeInitialIndex)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val pickerHeight = itemHeight * visibleItemsCount
    val verticalPadding = itemHeight * ((visibleItemsCount - 1) / 2)

    var isInitialMount by remember { mutableStateOf(true) }
    val latestOnSelectedIndexChanged by rememberUpdatedState(onSelectedIndexChanged)

    // Decoupled snapshotFlow selection listener (Zero composition churn during scrolls)
    LaunchedEffect(listState, items.size) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            var closestVirtualIndex = listState.firstVisibleItemIndex
            var minDistance = Float.MAX_VALUE

            layoutInfo.visibleItemsInfo.forEach { itemInfo ->
                val itemCenter = itemInfo.offset + itemInfo.size / 2
                val distance = abs(itemCenter - viewportCenter).toFloat()
                if (distance < minDistance) {
                    minDistance = distance
                    closestVirtualIndex = itemInfo.index
                }
            }
            WheelPickerIndexMath.realIndex(closestVirtualIndex, items.size)
        }
            .distinctUntilChanged()
            .collect { newIndex ->
                if (isInitialMount) {
                    isInitialMount = false
                } else {
                    latestOnSelectedIndexChanged(newIndex)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(pickerHeight),
        contentAlignment = Alignment.Center
    ) {
        // Central glass lens highlight box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
        ) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.TopCenter),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                thickness = 1.dp
            )
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                thickness = 1.dp
            )
        }

        // Scrollable Endless 3D Wheel Drum
        LazyColumn(
            state = listState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(vertical = verticalPadding),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                count = count,
                key = { it },
                contentType = { "wheel_item" }
            ) { index ->
                val realIndex = WheelPickerIndexMath.realIndex(index, items.size)
                val item = items[realIndex]
                val labelText = itemLabel(item)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clickable {
                            onItemClick?.invoke(realIndex)
                        }
                        .graphicsLayer {
                            val layoutInfo = listState.layoutInfo
                            val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                            if (visibleItem != null) {
                                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                                val itemCenter = visibleItem.offset + visibleItem.size / 2f
                                val maxDistance = itemHeight.toPx() * 2.5f
                                val distance = (itemCenter - viewportCenter).coerceIn(-maxDistance, maxDistance)
                                val fraction = distance / maxDistance
                                val absFraction = abs(fraction)

                                val s = 1.15f - (absFraction * 0.40f)
                                scaleX = s
                                scaleY = s
                                alpha = (1.0f - (absFraction * 0.65f)).coerceIn(0.25f, 1.0f)
                                this.rotationX = fraction * 40f
                                cameraDistance = 12f * density
                            } else {
                                alpha = 0.25f
                                scaleX = 0.75f
                                scaleY = 0.75f
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticWheelPickerLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticWheelPicker(
            items = persistentListOf("100 m", "200 m", "300 m", "400 m", "500 m"),
            initialSelectedIndex = 2
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticWheelPickerDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticWheelPicker(
            items = persistentListOf("100 m", "200 m", "300 m", "400 m", "500 m"),
            initialSelectedIndex = 2
        )
    }
}
