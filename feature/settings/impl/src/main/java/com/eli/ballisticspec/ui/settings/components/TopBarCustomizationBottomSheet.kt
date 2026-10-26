package com.eli.ballisticspec.ui.settings.components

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.ui.mapper.titleRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarCustomizationBottomSheet(
    visibleActions: List<TopBarAction>,
    onSaveActions: (List<TopBarAction>) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val actionListSaver = remember {
        listSaver<List<TopBarAction>, String>(
            save = { list -> list.map { it.name } },
            restore = { saved -> saved.mapNotNull { name -> runCatching { TopBarAction.valueOf(name) }.getOrNull() } }
        )
    }

    val actionSetSaver = remember {
        listSaver<Set<TopBarAction>, String>(
            save = { set -> set.map { it.name } },
            restore = { saved -> saved.mapNotNull { name -> runCatching { TopBarAction.valueOf(name) }.getOrNull() }.toSet() }
        )
    }

    var currentOrderedList by rememberSaveable(visibleActions, stateSaver = actionListSaver) {
        val allEntries = TopBarAction.entries
        val active = visibleActions
        val inactive = allEntries.filter { it !in active }
        mutableStateOf(active + inactive)
    }

    var activeSet by rememberSaveable(visibleActions, stateSaver = actionSetSaver) {
        mutableStateOf(visibleActions.toSet())
    }

    val currentListState = rememberUpdatedState(currentOrderedList)

    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val spacingPx = with(LocalDensity.current) { 6.dp.toPx() }
    val initialItemHeightPx = with(LocalDensity.current) { 62.dp.toPx() }
    var itemHeightPx by remember { mutableFloatStateOf(initialItemHeightPx) }

    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.customize_top_bar_dialog_title),
        trailingAction = {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = BallisticIcons.Close,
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
                        key(action) {
                        val isActive = action in activeSet
                        val isBeingDragged = draggedIndex == index
                        val offsetY = if (isBeingDragged) dragOffsetY else 0f
                        val zIndex = if (isBeingDragged) 10f else 0f
                        val shadow = if (isBeingDragged) 8.dp else 0.dp

                        val actionIcon = when (action) {
                            TopBarAction.PHOTO_DROPDOWN -> BallisticIcons.PhotoCamera
                            TopBarAction.BALLISTIC_TABLE -> BallisticIcons.TableChart
                            TopBarAction.GRID_TOGGLE -> BallisticIcons.GridOn
                            TopBarAction.GROUP_ROW_TOGGLE -> BallisticIcons.Layers
                            TopBarAction.FAVORITES -> BallisticIcons.Favorite
                            TopBarAction.SHOT_TIMER -> BallisticIcons.Analytics
                        }


                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = when {
                                isBeingDragged -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f)
                                isActive -> MaterialTheme.colorScheme.surfaceContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.5f)
                            },
                            border = BorderStroke(
                                width = if (isBeingDragged) 2.dp else 1.dp,
                                color = if (isBeingDragged) MaterialTheme.colorScheme.primary else if (isActive) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            ),
                            shadowElevation = shadow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(zIndex)
                                .graphicsLayer { translationY = offsetY }
                                .onSizeChanged { size ->
                                    if (size.height > 0) {
                                        itemHeightPx = size.height.toFloat() + spacingPx
                                    }
                                }
                                .clickable {
                                    activeSet = if (isActive) activeSet - action else activeSet + action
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
                                            text = stringResource(action.titleRes),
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
                                                val idx = list.indexOf(action)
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
                                                imageVector = BallisticIcons.ExpandUp,
                                                contentDescription = stringResource(R.string.cd_settings_move_up),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val list = currentOrderedList.toMutableList()
                                                val idx = list.indexOf(action)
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
                                                imageVector = BallisticIcons.ExpandDown,
                                                contentDescription = stringResource(R.string.cd_settings_move_down),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .pointerInput(action.id) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        val dynamicIdx = currentListState.value.indexOf(action)
                                                        draggedIndex = if (dynamicIdx != -1) dynamicIdx else index
                                                        dragOffsetY = 0f
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetY += dragAmount.y
                                                        val currentIdx = currentListState.value.indexOf(action)
                                                        if (currentIdx != -1) {
                                                            val deltaIndex = (dragOffsetY / itemHeightPx).toInt()
                                                            val targetIndex = (currentIdx + deltaIndex).coerceIn(0, currentListState.value.lastIndex)
                                                            if (targetIndex != currentIdx) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                val list = currentListState.value.toMutableList()
                                                                val item = list.removeAt(currentIdx)
                                                                list.add(targetIndex, item)
                                                                currentOrderedList = list
                                                                draggedIndex = targetIndex
                                                                dragOffsetY -= (targetIndex - currentIdx) * itemHeightPx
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
                                            imageVector = BallisticIcons.DragHandle,
                                            contentDescription = stringResource(R.string.cd_settings_long_press_reorder),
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
            }

            Spacer(modifier = Modifier.height(8.dp))

            BallisticSpecButton(
                onClick = {
                    val finalActiveOrdered = currentOrderedList.filter { it in activeSet }
                    onSaveActions(finalActiveOrdered)
                },
                text = stringResource(R.string.btn_save),
                variant = BallisticSpecButtonVariant.PRIMARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
