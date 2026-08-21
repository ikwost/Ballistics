package com.eli.testai.ui.target.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.core.model.TopBarAction
import com.eli.testai.core.ui.mapper.title
import com.eli.testai.ui.target.TargetAnalysisUiAction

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
    onNavigateToBallisticTable: (() -> Unit)? = null,
    onNavigateToFavorites: (() -> Unit)? = null
) {
    var showPhotoDropdown by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val primaryActions = visibleTopBarActions.take(3)
    val overflowActions = visibleTopBarActions.drop(3)

    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.app_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = stringResource(R.string.more_options)
                )
            }
        },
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
                    onNavigateToFavorites = onNavigateToFavorites
                )
            }

            if (overflowActions.isNotEmpty()) {
                Box {
                    IconButton(onClick = { showOverflowMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.more_options)
                        )
                    }

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                        shape = RoundedCornerShape(16.dp),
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
        )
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
    onNavigateToFavorites: (() -> Unit)? = null
) {
    when (action) {
        TopBarAction.PHOTO_DROPDOWN -> {
            Box {
                IconButton(onClick = { onTogglePhotoDropdown(true) }) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = stringResource(R.string.target_photo_cd),
                        tint = if (targetImageUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }

                DropdownMenu(
                    expanded = showPhotoDropdown,
                    onDismissRequest = { onTogglePhotoDropdown(false) },
                    shape = RoundedCornerShape(16.dp),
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
                                imageVector = Icons.Default.DocumentScanner,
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
                                imageVector = Icons.Default.PhotoCamera,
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
                                imageVector = Icons.Default.PhotoLibrary,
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
                                    imageVector = Icons.Default.RemoveCircleOutline,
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
            IconButton(onClick = { onAction(TargetAnalysisUiAction.ToggleGroupRow) }) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = stringResource(R.string.toggle_group_row_cd),
                    tint = if (showGroupRow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
        }
        TopBarAction.GRID_TOGGLE -> {
            IconButton(onClick = { onAction(TargetAnalysisUiAction.ToggleTargetGrid) }) {
                Icon(
                    imageVector = Icons.Default.GridOn,
                    contentDescription = stringResource(R.string.toggle_grid_cd),
                    tint = if (showTargetGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
        }
        TopBarAction.BALLISTIC_TABLE -> {
            if (onNavigateToBallisticTable != null) {
                IconButton(onClick = onNavigateToBallisticTable) {
                    Icon(
                        imageVector = Icons.Default.TableChart,
                        contentDescription = stringResource(R.string.ballistic_table_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        TopBarAction.FAVORITES -> {
            if (onNavigateToFavorites != null) {
                IconButton(onClick = onNavigateToFavorites) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = action.title,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

