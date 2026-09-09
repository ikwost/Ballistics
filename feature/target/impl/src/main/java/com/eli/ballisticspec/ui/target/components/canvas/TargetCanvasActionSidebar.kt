package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.modifier.bounceClick
import com.eli.ballisticspec.core.designsystem.ui.theme.TestAiTheme
import com.eli.ballisticspec.core.model.AnalysisMode

@Composable
fun TargetCanvasActionSidebar(
    mode: AnalysisMode,
    targetBitmap: ImageBitmap?,
    zoomScale: Float,
    panOffset: Offset,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRotatePhoto: () -> Unit,
    onStartScannerEdit: () -> Unit,
    onResetZoom: () -> Unit,
    onBack: () -> Unit,
    onToggleStatsCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (targetBitmap == null) return

    val undoBackStr = stringResource(com.eli.ballisticspec.core.common.R.string.cd_target_undo_back)
    val toggleInfoStr = stringResource(com.eli.ballisticspec.core.common.R.string.cd_target_toggle_info)
    val zoomInStr = stringResource(com.eli.ballisticspec.core.common.R.string.cd_target_zoom_in)
    val zoomOutStr = stringResource(com.eli.ballisticspec.core.common.R.string.cd_target_zoom_out)
    val rotate90Str = stringResource(com.eli.ballisticspec.core.common.R.string.cd_target_rotate_90)
    val manualCropStr = stringResource(com.eli.ballisticspec.core.common.R.string.cd_target_manual_crop)
    val resetZoomStr = stringResource(com.eli.ballisticspec.core.common.R.string.cd_target_reset_zoom)

    Surface(
        modifier = modifier.padding(12.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (mode == AnalysisMode.SET_AIM_POINT) {
                SidebarIconButton(
                    onClick = onBack,
                    contentDescription = undoBackStr
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (mode == AnalysisMode.MARK_IMPACTS) {
                SidebarIconButton(
                    onClick = onBack,
                    contentDescription = undoBackStr
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SidebarIconButton(
                    onClick = onToggleStatsCard,
                    contentDescription = toggleInfoStr
                ) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                SidebarIconButton(
                    onClick = onZoomIn,
                    contentDescription = zoomInStr
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SidebarIconButton(
                    onClick = onZoomOut,
                    contentDescription = zoomOutStr
                ) {
                    Icon(Icons.Default.Remove, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SidebarIconButton(
                    onClick = onRotatePhoto,
                    contentDescription = rotate90Str
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                SidebarIconButton(
                    onClick = onStartScannerEdit,
                    contentDescription = manualCropStr
                ) {
                    Icon(
                        imageVector = Icons.Default.AspectRatio,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (zoomScale > 1.0f || panOffset != Offset.Zero) {
                    SidebarIconButton(
                        onClick = onResetZoom,
                        contentDescription = resetZoomStr
                    ) {
                        Icon(Icons.Default.ZoomOutMap, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .size(48.dp)
            .semantics { this.contentDescription = contentDescription }
            .bounceClick(interactionSource = interactionSource, enabled = true)
    ) {
        content()
    }
}

@Preview(showBackground = true)
@Composable
private fun TargetCanvasActionSidebarPreview() {
    TestAiTheme {
        TargetCanvasActionSidebar(
            mode = AnalysisMode.CALIBRATE_SCALE,
            targetBitmap = ImageBitmap(1, 1),
            zoomScale = 1.0f,
            panOffset = Offset.Zero,
            onZoomIn = {},
            onZoomOut = {},
            onRotatePhoto = {},
            onStartScannerEdit = {},
            onResetZoom = {},
            onBack = {},
            onToggleStatsCard = {}
        )
    }
}







