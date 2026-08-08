package com.eli.testai.ui.target.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.eli.testai.R
import com.eli.testai.ui.components.picker.ActionListBottomSheet
import com.eli.testai.ui.components.picker.BottomSheetActionItem
import com.eli.testai.ui.target.TargetAnalysisUiAction

/**
 * Top App Bar Composable for Target Analysis Screen using iOS-style Action Sheets for popups
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetAnalysisTopBar(
    targetImageUri: String?,
    showTargetGrid: Boolean,
    showGroupRow: Boolean,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onLaunchMlKitScanner: () -> Unit,
    onAction: (TargetAnalysisUiAction) -> Unit,
    onSaveSession: (() -> Unit)? = null,
    onNavigateToBallisticTable: (() -> Unit)? = null
) {
    var showPhotoSheet by remember { mutableStateOf(false) }
    var showOverflowSheet by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.app_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        actions = {
            Box {
                IconButton(onClick = { showPhotoSheet = true }) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = stringResource(R.string.target_photo_cd),
                        tint = if (targetImageUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }

                if (showPhotoSheet) {
                    val photoActions = buildList {
                        add(
                            BottomSheetActionItem(
                                title = "Scan Target (Google ML Kit)",
                                icon = Icons.Default.DocumentScanner,
                                iconTint = MaterialTheme.colorScheme.primary,
                                onClick = onLaunchMlKitScanner
                            )
                        )
                        add(
                            BottomSheetActionItem(
                                title = stringResource(R.string.take_photo_camera),
                                icon = Icons.Default.PhotoCamera,
                                onClick = onTakeCameraPhoto
                            )
                        )
                        add(
                            BottomSheetActionItem(
                                title = stringResource(R.string.pick_photo_gallery),
                                icon = Icons.Default.PhotoLibrary,
                                onClick = onPickGalleryPhoto
                            )
                        )
                        if (targetImageUri != null) {
                            add(
                                BottomSheetActionItem(
                                    title = stringResource(R.string.remove_target_photo),
                                    icon = Icons.Default.RemoveCircleOutline,
                                    isDestructive = true,
                                    onClick = { onAction(TargetAnalysisUiAction.ClearTargetImage) }
                                )
                            )
                        }
                    }

                    ActionListBottomSheet(
                        title = "Target Photo Options",
                        actions = photoActions,
                        onDismiss = { showPhotoSheet = false }
                    )
                }
            }

            IconButton(onClick = { onAction(TargetAnalysisUiAction.ToggleGroupRow) }) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = stringResource(R.string.toggle_group_row_cd),
                    tint = if (showGroupRow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
            IconButton(onClick = { onAction(TargetAnalysisUiAction.ToggleTargetGrid) }) {
                Icon(
                    imageVector = Icons.Default.GridOn,
                    contentDescription = stringResource(R.string.toggle_grid_cd),
                    tint = if (showTargetGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }

            if (onNavigateToBallisticTable != null) {
                IconButton(onClick = onNavigateToBallisticTable) {
                    Icon(
                        imageVector = Icons.Default.TableChart,
                        contentDescription = stringResource(R.string.ballistic_table_title),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Box {
                IconButton(onClick = { showOverflowSheet = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More Options"
                    )
                }

                if (showOverflowSheet) {
                    val overflowActions = buildList {
                        if (onSaveSession != null) {
                            add(
                                BottomSheetActionItem(
                                    title = "Save Target Session",
                                    icon = Icons.Default.Save,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    onClick = onSaveSession
                                )
                            )
                        }
                        add(
                            BottomSheetActionItem(
                                title = "Session Notes & Rifle Metadata",
                                icon = Icons.Default.EditNote,
                                onClick = { onAction(TargetAnalysisUiAction.ToggleMetadataDialog(true)) }
                            )
                        )
                        if (onNavigateToBallisticTable != null) {
                            add(
                                BottomSheetActionItem(
                                    title = "Ballistic Trajectory Table",
                                    icon = Icons.Default.TableChart,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    onClick = onNavigateToBallisticTable
                                )
                            )
                        }
                        add(
                            BottomSheetActionItem(
                                title = "Reverse / Reset Calibration",
                                icon = Icons.Default.Refresh,
                                onClick = { onAction(TargetAnalysisUiAction.ResetCalibration) }
                            )
                        )
                    }

                    ActionListBottomSheet(
                        title = "Options",
                        actions = overflowActions,
                        onDismiss = { showOverflowSheet = false }
                    )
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
