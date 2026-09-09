package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.modifier.bounceClick
import kotlinx.collections.immutable.ImmutableList

private val ItemPlacementSpec = spring<IntOffset>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
    visibilityThreshold = IntOffset.VisibilityThreshold
)

/**
 * Universal single-selection list bottom sheet with key/contentType optimization for smooth scrolling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> BallisticSpecSelectionListBottomSheet(
    title: String,
    items: ImmutableList<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    itemLabel: (T) -> String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    subtitle: String? = null,
    itemSupportingText: ((T) -> String)? = null,
    itemLeadingIcon: (@Composable (T) -> Unit)? = null,
    headerContent: (@Composable () -> Unit)? = null,
    emptyContent: (@Composable () -> Unit)? = null
) {
    LaunchedEffect(items) {
        if (items.isNotEmpty() && (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0)) {
            listState.scrollToItem(0)
        }
    }

    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = title,
        modifier = modifier,
        trailingAction = {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = BallisticIcons.Close,
                    contentDescription = null
                )
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (headerContent != null) {
                headerContent()
                Spacer(modifier = Modifier.height(12.dp))
            }

            Crossfade(
                targetState = items.isEmpty(),
                animationSpec = tween(durationMillis = 150),
                label = "SelectionListEmptyCrossfade"
            ) { isEmpty ->
                if (isEmpty) {
                    if (emptyContent != null) {
                        emptyContent()
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                    ) {
                        items(
                            items = items,
                            key = { itemLabel(it) },
                            contentType = { "selection_list_item" }
                        ) { item ->
                            val isSelected = selectedItem == item
                            ListItem(
                                headlineContent = {
                                    Text(
                                        text = itemLabel(item),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                supportingContent = if (itemSupportingText != null) {
                                    {
                                        Text(
                                            text = itemSupportingText(item),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else null,
                                leadingContent = if (itemLeadingIcon != null) {
                                    { itemLeadingIcon(item) }
                                } else null,
                                trailingContent = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = BallisticIcons.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                } else null,
                                colors = ListItemDefaults.colors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    } else {
                                        Color.Transparent
                                    }
                                ),
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = null,
                                        fadeOutSpec = null,
                                        placementSpec = ItemPlacementSpec
                                    )
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .bounceClick(enabled = true) { onItemSelected(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}
