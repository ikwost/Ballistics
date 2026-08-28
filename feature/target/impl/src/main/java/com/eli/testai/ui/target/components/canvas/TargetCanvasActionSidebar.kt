package com.eli.testai.ui.target.components.canvas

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.testai.core.designsystem.ui.modifier.bounceClick
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.core.model.AnalysisMode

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

    val undoBackStr = stringResource(com.eli.testai.core.common.R.string.cd_target_undo_back)
    val toggleInfoStr = stringResource(com.eli.testai.core.common.R.string.cd_target_toggle_info)
    val zoomInStr = stringResource(com.eli.testai.core.common.R.string.cd_target_zoom_in)
    val zoomOutStr = stringResource(com.eli.testai.core.common.R.string.cd_target_zoom_out)
    val rotate90Str = stringResource(com.eli.testai.core.common.R.string.cd_target_rotate_90)
    val manualCropStr = stringResource(com.eli.testai.core.common.R.string.cd_target_manual_crop)
    val resetZoomStr = stringResource(com.eli.testai.core.common.R.string.cd_target_reset_zoom)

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
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = undoBackStr }
                        .bounceClick(enabled = true, onClick = onBack)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (mode == AnalysisMode.MARK_IMPACTS) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = undoBackStr }
                        .bounceClick(enabled = true, onClick = onBack)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleStatsCard,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = toggleInfoStr }
                        .bounceClick(enabled = true, onClick = onToggleStatsCard)
                ) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                IconButton(
                    onClick = onZoomIn,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = zoomInStr }
                        .bounceClick(enabled = true, onClick = onZoomIn)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(
                    onClick = onZoomOut,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = zoomOutStr }
                        .bounceClick(enabled = true, onClick = onZoomOut)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(
                    onClick = onRotatePhoto,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = rotate90Str }
                        .bounceClick(enabled = true, onClick = onRotatePhoto)
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(
                    onClick = onStartScannerEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = manualCropStr }
                        .bounceClick(enabled = true, onClick = onStartScannerEdit)
                ) {
                    Icon(
                        imageVector = Icons.Default.AspectRatio,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (zoomScale > 1.0f || panOffset != Offset.Zero) {
                    IconButton(
                        onClick = onResetZoom,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = resetZoomStr }
                            .bounceClick(enabled = true, onClick = onResetZoom)
                    ) {
                        Icon(Icons.Default.ZoomOutMap, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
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







