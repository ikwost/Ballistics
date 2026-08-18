package com.eli.testai.core.ui.components.picker

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import kotlin.math.abs

/**
 * Authentic iOS-style 3D Wheel Drum Carousel with endless circular looping.
 * Features prominent large typography, endless circular scrolling, central snapping,
 * dynamic 3D scale/alpha/rotation transformations, glass lens selection highlight,
 * item tap selection, and haptic feedback on snap selection change.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> BallisticWheelPicker(
    items: List<T>,
    initialSelectedIndex: Int = 0,
    onSelectedIndexChanged: (Int) -> Unit = {},
    itemLabel: @Composable (T) -> String = { it.toString() },
    modifier: Modifier = Modifier,
    onItemClick: ((Int) -> Unit)? = null,
    isInfinite: Boolean = true,
    itemHeight: Dp = 52.dp,
    visibleItemsCount: Int = 5
) {
    if (items.isEmpty()) return

    val haptic = LocalHapticFeedback.current

    val safeInitialIndex = initialSelectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))

    // Endless circular scroll setup
    val count = if (isInfinite && items.size > 1) items.size * 10_000 else items.size
    val startIndex = if (isInfinite && items.size > 1) {
        (5_000) * items.size + safeInitialIndex
    } else {
        safeInitialIndex
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    // Calculate total picker height so exactly visibleItemsCount items fit
    val pickerHeight = itemHeight * visibleItemsCount
    val verticalPadding = itemHeight * ((visibleItemsCount - 1) / 2)

    // Calculate focused index mapped to the real items list bounds [0, items.size - 1]
    val selectedRealIndex by remember(items, count) {
        derivedStateOf {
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
            ((closestVirtualIndex % items.size) + items.size) % items.size
        }
    }

    // Trigger state callback & haptic feedback on selection change
    LaunchedEffect(selectedRealIndex) {
        onSelectedIndexChanged(selectedRealIndex)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                .clip(RoundedCornerShape(12.dp))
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
            items(count = count) { index ->
                val realIndex = ((index % items.size) + items.size) % items.size
                val item = items[realIndex]

                val itemInfo = remember {
                    derivedStateOf {
                        val layoutInfo = listState.layoutInfo
                        val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                        if (visibleItem != null) {
                            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                            val itemCenter = visibleItem.offset + visibleItem.size / 2f
                            val maxDistance = (itemHeight.value * 2.5f)
                            val distance = (itemCenter - viewportCenter).coerceIn(-maxDistance, maxDistance)
                            val fraction = distance / maxDistance
                            fraction
                        } else {
                            1f
                        }
                    }
                }

                val fraction = itemInfo.value
                val absFraction = abs(fraction)

                // 3D Visual transformations based on distance from viewport center
                val scale = 1.15f - (absFraction * 0.40f)
                val alpha = (1.0f - (absFraction * 0.65f)).coerceIn(0.25f, 1.0f)
                val rotationX = fraction * 40f

                val isSelected = realIndex == selectedRealIndex
                val labelText = itemLabel(item)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clickable {
                            onItemClick?.invoke(realIndex)
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.rotationX = rotationX
                            cameraDistance = 12f * density
                        }
                        .alpha(alpha),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelText,
                        style = if (isSelected) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
    TestAiTheme(darkTheme = false) {
        BallisticWheelPicker(
            items = listOf("100 m", "200 m", "300 m", "400 m", "500 m"),
            initialSelectedIndex = 2
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticWheelPickerDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticWheelPicker(
            items = listOf("100 m", "200 m", "300 m", "400 m", "500 m"),
            initialSelectedIndex = 2
        )
    }
}

