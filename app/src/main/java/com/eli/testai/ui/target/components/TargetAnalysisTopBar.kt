package com.eli.testai.ui.target.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.eli.testai.ui.target.TargetAnalysisUiAction

/**
 * Top App Bar Composable for Target Analysis Screen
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
    var photoMenuExpanded by remember { mutableStateOf(false) }
    var overflowMenuExpanded by remember { mutableStateOf(false) }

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
                IconButton(onClick = { photoMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = stringResource(R.string.target_photo_cd),
                        tint = if (targetImageUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                DropdownMenu(
                    expanded = photoMenuExpanded,
                    onDismissRequest = { photoMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Scan Target (Google ML Kit)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            photoMenuExpanded = false
                            onLaunchMlKitScanner()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.take_photo_camera)) },
                        onClick = {
                            photoMenuExpanded = false
                            onTakeCameraPhoto()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.pick_photo_gallery)) },
                        onClick = {
                            photoMenuExpanded = false
                            onPickGalleryPhoto()
                        }
                    )
                    if (targetImageUri != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.remove_target_photo)) },
                            onClick = {
                                photoMenuExpanded = false
                                onAction(TargetAnalysisUiAction.ClearTargetImage)
                            }
                        )
                    }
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
                IconButton(onClick = { overflowMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More Options"
                    )
                }
                DropdownMenu(
                    expanded = overflowMenuExpanded,
                    onDismissRequest = { overflowMenuExpanded = false }
                ) {
                    if (onSaveSession != null) {
                        DropdownMenuItem(
                            text = { Text("Save Target Session") },
                            leadingIcon = {
                                Icon(Icons.Default.Save, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                overflowMenuExpanded = false
                                onSaveSession()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Session Notes") },
                        leadingIcon = {
                            Icon(Icons.Default.EditNote, contentDescription = null)
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            onAction(TargetAnalysisUiAction.ToggleMetadataDialog(true))
                        }
                    )
                    if (onNavigateToBallisticTable != null) {
                        DropdownMenuItem(
                            text = { Text("Ballistic Trajectory Table") },
                            leadingIcon = {
                                Icon(Icons.Default.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            },
                            onClick = {
                                overflowMenuExpanded = false
                                onNavigateToBallisticTable()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Reverse / Reset Calibration") },
                        leadingIcon = {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            onAction(TargetAnalysisUiAction.ResetCalibration)
                        }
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
