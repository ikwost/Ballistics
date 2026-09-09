package com.eli.ballisticspec.ui.target.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.ui.mapper.title
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction

/**
 * Top App Bar Composable for Target Analysis Screen with dynamic shortcut configuration and overflow menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetAnalysisTopBar(
    targetImageUri: String?,
    showTargetGrid: Boolean,
    showGroupRow: Boolean,
    visibleTopBarActions: List<TopBarAction> = TopBarAction.entries,
    onOpenDrawer: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onLaunchMlKitScanner: () -> Unit,
    onAction: (TargetAnalysisUiAction) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToBallisticTable: (() -> Unit)? = null,
    onNavigateToFavorites: (() -> Unit)? = null,
    onNavigateToShotTimer: (() -> Unit)? = null
) {
    var showPhotoDropdown by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val primaryActions = visibleTopBarActions.take(3)
    val overflowActions = visibleTopBarActions.drop(3)

    BallisticSpecTopAppBar(
        title = stringResource(R.string.app_title),
        onOpenDrawer = onOpenDrawer,
        actions = {
            primaryActions.forEach { action ->
                RenderTopBarActionIcon(
                    action = action,
                    targetImageUri = targetImageUri,
                    showTargetGrid = showTargetGrid,
                    showGroupRow = showGroupRow,
                    showPhotoDropdown = showPhotoDropdown,
                    onTogglePhotoDropdown = { showPhotoDropdown = it },
                    onTakeCameraPhoto = onTakeCameraPhoto,
                    onPickGalleryPhoto = onPickGalleryPhoto,
                    onLaunchMlKitScanner = onLaunchMlKitScanner,
                    onAction = onAction,
                    onNavigateToBallisticTable = onNavigateToBallisticTable,
                    onNavigateToFavorites = onNavigateToFavorites,
                    onNavigateToShotTimer = onNavigateToShotTimer
                )
            }

            if (overflowActions.isNotEmpty()) {
                Box {
                    BallisticSpecIconButton(
                        icon = BallisticIcons.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        onClick = { showOverflowMenu = true }
                    )

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        shape = MaterialTheme.shapes.medium,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        overflowActions.forEach { action ->
                            DropdownMenuItem(
                                text = { Text(action.title) },
                                onClick = {
                                    showOverflowMenu = false
                                    when (action) {
                                        TopBarAction.PHOTO_DROPDOWN -> showPhotoDropdown = true
                                        TopBarAction.GRID_TOGGLE -> onAction(TargetAnalysisUiAction.ToggleTargetGrid)
                                        TopBarAction.GROUP_ROW_TOGGLE -> onAction(TargetAnalysisUiAction.ToggleGroupRow)
                                        TopBarAction.BALLISTIC_TABLE -> onNavigateToBallisticTable?.invoke()
                                        TopBarAction.FAVORITES -> onNavigateToFavorites?.invoke()
                                        TopBarAction.SHOT_TIMER -> onNavigateToShotTimer?.invoke()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },

        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
    )
}

@Composable
private fun RenderTopBarActionIcon(
    action: TopBarAction,
    targetImageUri: String?,
    showTargetGrid: Boolean,
    showGroupRow: Boolean,
    showPhotoDropdown: Boolean,
    onTogglePhotoDropdown: (Boolean) -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onLaunchMlKitScanner: () -> Unit,
    onAction: (TargetAnalysisUiAction) -> Unit,
    onNavigateToBallisticTable: (() -> Unit)?,
    onNavigateToFavorites: (() -> Unit)? = null,
    onNavigateToShotTimer: (() -> Unit)? = null
) {
    when (action) {
        TopBarAction.PHOTO_DROPDOWN -> {
            Box {
                BallisticSpecIconButton(
                    icon = BallisticIcons.PhotoCamera,
                    contentDescription = stringResource(R.string.target_photo_cd),
                    tint = if (targetImageUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    onClick = { onTogglePhotoDropdown(true) }
                )

                DropdownMenu(
                    expanded = showPhotoDropdown,
                    onDismissRequest = { onTogglePhotoDropdown(false) },
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.scan_target_mlkit),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = BallisticIcons.DocumentScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            onTogglePhotoDropdown(false)
                            onLaunchMlKitScanner()
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.take_photo_camera),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = BallisticIcons.PhotoCamera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            onTogglePhotoDropdown(false)
                            onTakeCameraPhoto()
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.pick_photo_gallery),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = BallisticIcons.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            onTogglePhotoDropdown(false)
                            onPickGalleryPhoto()
                        }
                    )

                    if (targetImageUri != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.remove_target_photo),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = BallisticIcons.RemoveCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                onTogglePhotoDropdown(false)
                                onAction(TargetAnalysisUiAction.ClearTargetImage)
                            }
                        )
                    }
                }
            }
        }
        TopBarAction.GROUP_ROW_TOGGLE -> {
            BallisticSpecIconButton(
                icon = BallisticIcons.Layers,
                contentDescription = stringResource(R.string.toggle_group_row_cd),
                tint = if (showGroupRow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                onClick = { onAction(TargetAnalysisUiAction.ToggleGroupRow) }
            )
        }
        TopBarAction.GRID_TOGGLE -> {
            BallisticSpecIconButton(
                icon = BallisticIcons.GridOn,
                contentDescription = stringResource(R.string.toggle_grid_cd),
                tint = if (showTargetGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                onClick = { onAction(TargetAnalysisUiAction.ToggleTargetGrid) }
            )
        }
        TopBarAction.BALLISTIC_TABLE -> {
            if (onNavigateToBallisticTable != null) {
                BallisticSpecIconButton(
                    icon = BallisticIcons.TableChart,
                    contentDescription = stringResource(R.string.ballistic_table_title),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateToBallisticTable
                )
            }
        }
        TopBarAction.FAVORITES -> {
            if (onNavigateToFavorites != null) {
                BallisticSpecIconButton(
                    icon = BallisticIcons.Favorite,
                    contentDescription = action.title,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateToFavorites
                )
            }
        }
        TopBarAction.SHOT_TIMER -> {
            if (onNavigateToShotTimer != null) {
                BallisticSpecIconButton(
                    icon = BallisticIcons.Analytics,
                    contentDescription = action.title,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateToShotTimer
                )
            }
        }
    }
}


