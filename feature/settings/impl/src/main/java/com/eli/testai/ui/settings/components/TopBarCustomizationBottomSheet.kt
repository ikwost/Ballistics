package com.eli.testai.ui.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.testai.domain.model.TopBarAction

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarCustomizationBottomSheet(
    visibleActions: List<TopBarAction>,
    onSaveActions: (List<TopBarAction>) -> Unit,
    onDismiss: () -> Unit
) {
    var currentOrderedList by remember(visibleActions) {
        val allEntries = TopBarAction.entries
        val active = visibleActions
        val inactive = allEntries.filter { it !in active }
        mutableStateOf(active + inactive)
    }
    var activeSet by remember(visibleActions) {
        mutableStateOf(visibleActions.toSet())
    }

    var selectedSwapAction by remember { mutableStateOf<TopBarAction?>(null) }
    val currentListState = rememberUpdatedState(currentOrderedList)

    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val itemHeightPx = with(LocalDensity.current) { 56.dp.toPx() }

    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.customize_top_bar_dialog_title),
        trailingAction = {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cancel)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.top_bar_reorder_instruction),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (selectedSwapAction != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.top_bar_swap_hint, selectedSwapAction?.title ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        TextButton(onClick = { selectedSwapAction = null }) {
                            Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    currentOrderedList.forEachIndexed { index, action ->
                        val isActive = action in activeSet
                        val isBeingDragged = draggedIndex == index
                        val isSelectedForSwap = selectedSwapAction == action
                        val offsetY = if (isBeingDragged) dragOffsetY else 0f
                        val zIndex = if (isBeingDragged) 10f else 0f
                        val shadow = if (isBeingDragged) 8.dp else 0.dp

                        val actionIcon = when (action) {
                            TopBarAction.PHOTO_DROPDOWN -> Icons.Default.PhotoCamera
                            TopBarAction.BALLISTIC_TABLE -> Icons.Default.TableChart
                            TopBarAction.GRID_TOGGLE -> Icons.Default.GridOn
                            TopBarAction.GROUP_ROW_TOGGLE -> Icons.Default.Layers
                            TopBarAction.FAVORITES -> Icons.Default.Favorite
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = when {
                                isBeingDragged -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f)
                                isSelectedForSwap -> MaterialTheme.colorScheme.tertiaryContainer
                                isActive -> MaterialTheme.colorScheme.surfaceContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.5f)
                            },
                            border = BorderStroke(
                                width = if (isBeingDragged || isSelectedForSwap) 2.dp else 1.dp,
                                color = if (isBeingDragged) MaterialTheme.colorScheme.primary else if (isSelectedForSwap) MaterialTheme.colorScheme.tertiary else if (isActive) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            ),
                            shadowElevation = shadow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(zIndex)
                                .graphicsLayer { translationY = offsetY }
                                .clickable {
                                    if (selectedSwapAction != null) {
                                        if (selectedSwapAction != action) {
                                            val list = currentOrderedList.toMutableList()
                                            val idx1 = list.indexOf(selectedSwapAction)
                                            val idx2 = list.indexOf(action)
                                            if (idx1 != -1 && idx2 != -1) {
                                                val temp = list[idx1]
                                                list[idx1] = list[idx2]
                                                list[idx2] = temp
                                                currentOrderedList = list
                                            }
                                        }
                                        selectedSwapAction = null
                                    } else {
                                        selectedSwapAction = action
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Checkbox(
                                        checked = isActive,
                                        onCheckedChange = { checked ->
                                            activeSet = if (checked) activeSet + action else activeSet - action
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = actionIcon,
                                        contentDescription = null,
                                        tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = action.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val activeIndex = currentOrderedList.filter { it in activeSet }.indexOf(action)
                                        if (isActive && activeIndex >= 0) {
                                            Text(
                                                text = if (activeIndex < 3) stringResource(R.string.top_bar_badge_main, activeIndex + 1) else stringResource(R.string.top_bar_badge_overflow, activeIndex + 1),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (activeIndex < 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        IconButton(
                                            onClick = {
                                                val list = currentOrderedList.toMutableList()
                                                val idx = list.indexOfFirst { it.id == action.id }
                                                if (idx > 0) {
                                                    val temp = list[idx]
                                                    list[idx] = list[idx - 1]
                                                    list[idx - 1] = temp
                                                    currentOrderedList = list
                                                }
                                            },
                                            enabled = index > 0,
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowUp,
                                                contentDescription = stringResource(com.eli.testai.core.common.R.string.cd_settings_move_up),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val list = currentOrderedList.toMutableList()
                                                val idx = list.indexOfFirst { it.id == action.id }
                                                if (idx >= 0 && idx < list.lastIndex) {
                                                    val temp = list[idx]
                                                    list[idx] = list[idx + 1]
                                                    list[idx + 1] = temp
                                                    currentOrderedList = list
                                                }
                                            },
                                            enabled = index < currentOrderedList.lastIndex,
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = stringResource(com.eli.testai.core.common.R.string.cd_settings_move_down),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    Box(
                                        modifier = Modifier
                                            .clip(MaterialTheme.shapes.small)
                                            .pointerInput(Unit) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        val idx = currentListState.value.indexOfFirst { it.id == action.id }
                                                        if (idx != -1) {
                                                            draggedIndex = idx
                                                            dragOffsetY = 0f
                                                        }
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetY += dragAmount.y
                                                        val list = currentListState.value
                                                        val idx = list.indexOfFirst { it.id == action.id }
                                                        if (idx != -1) {
                                                            val threshold = itemHeightPx * 0.6f
                                                            if (dragOffsetY > threshold && idx < list.lastIndex) {
                                                                val newList = list.toMutableList()
                                                                val temp = newList[idx]
                                                                newList[idx] = newList[idx + 1]
                                                                newList[idx + 1] = temp
                                                                currentOrderedList = newList
                                                                draggedIndex = idx + 1
                                                                dragOffsetY -= itemHeightPx
                                                            } else if (dragOffsetY < -threshold && idx > 0) {
                                                                val newList = list.toMutableList()
                                                                val temp = newList[idx]
                                                                newList[idx] = newList[idx - 1]
                                                                newList[idx - 1] = temp
                                                                currentOrderedList = newList
                                                                draggedIndex = idx - 1
                                                                dragOffsetY += itemHeightPx
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        draggedIndex = null
                                                        dragOffsetY = 0f
                                                    },
                                                    onDragCancel = {
                                                        draggedIndex = null
                                                        dragOffsetY = 0f
                                                    }
                                                )
                                            }
                                            .padding(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DragHandle,
                                            contentDescription = stringResource(com.eli.testai.core.common.R.string.cd_settings_long_press_reorder),
                                            tint = if (isBeingDragged) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    val finalActiveOrdered = currentOrderedList.filter { it in activeSet }
                    onSaveActions(finalActiveOrdered)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = stringResource(R.string.btn_save),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}





