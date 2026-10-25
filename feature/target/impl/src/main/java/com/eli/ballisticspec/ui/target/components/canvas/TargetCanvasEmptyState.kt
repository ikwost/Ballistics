package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecEmptyState
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

@Composable
fun TargetCanvasEmptyState(
    onLaunchMlKitScanner: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val galleryText = stringResource(R.string.btn_target_gallery)
    val cameraText = stringResource(R.string.btn_target_camera)
    val primaryText = stringResource(R.string.btn_target_add_photo)

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val buttonTextStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)

    // Accurate text measurement with single-line constraint & tracking
    val maxTextWidthPx = remember(galleryText, cameraText, buttonTextStyle, density) {
        val gWidth = textMeasurer.measure(galleryText, buttonTextStyle, maxLines = 1, softWrap = false).size.width
        val cWidth = textMeasurer.measure(cameraText, buttonTextStyle, maxLines = 1, softWrap = false).size.width
        maxOf(gWidth, cWidth)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val containerWidth = maxWidth
        val minScreenHeight = maxHeight

        // Button overhead: icon (18dp) + gap (8dp) + contentPadding (24dp) + border (2dp) + buffer (4dp) = 56dp
        val buttonOverheadPx = with(density) { 56.dp.roundToPx() }
        val interButtonGapPx = with(density) { 8.dp.roundToPx() }
        val requiredRowWidthPx = ((maxTextWidthPx + buttonOverheadPx) * 2) + interButtonGapPx

        // Account for 24dp empty-state padding on left/right (48dp total) and 0.85f button width factor
        val availableActionWidthPx = with(density) { ((containerWidth - 48.dp).coerceAtLeast(0.dp) * 0.85f).roundToPx() }
        val canFitSideBySide = requiredRowWidthPx <= availableActionWidthPx

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minScreenHeight),
                contentAlignment = Alignment.Center
            ) {
                BallisticSpecEmptyState(
                    icon = BallisticIcons.AddPhoto,
                    title = stringResource(R.string.target_no_photo_selected),
                    subtitle = stringResource(R.string.target_add_photo_instruction),
                    primaryActionText = primaryText,
                    primaryActionIcon = BallisticIcons.DocumentScanner,
                    onPrimaryAction = onLaunchMlKitScanner,
                    secondaryActions = {
                        if (canFitSideBySide) {
                            // STATE A: Gallery & Camera side-by-side on 1 line with identical 50/50 width
                            Row(
                                modifier = Modifier.fillMaxWidth(0.85f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BallisticSpecButton(
                                    onClick = onPickGalleryPhoto,
                                    text = galleryText,
                                    icon = BallisticIcons.PhotoLibrary,
                                    variant = BallisticSpecButtonVariant.OUTLINED,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )

                                BallisticSpecButton(
                                    onClick = onTakeCameraPhoto,
                                    text = cameraText,
                                    icon = BallisticIcons.PhotoCamera,
                                    variant = BallisticSpecButtonVariant.OUTLINED,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )
                            }
                        } else {
                            // STATE B: Gallery & Camera stacked in a column with identical full-width (matching Primary button)
                            Column(
                                modifier = Modifier.fillMaxWidth(0.85f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                BallisticSpecButton(
                                    onClick = onPickGalleryPhoto,
                                    text = galleryText,
                                    icon = BallisticIcons.PhotoLibrary,
                                    variant = BallisticSpecButtonVariant.OUTLINED,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                )

                                BallisticSpecButton(
                                    onClick = onTakeCameraPhoto,
                                    text = cameraText,
                                    icon = BallisticIcons.PhotoCamera,
                                    variant = BallisticSpecButtonVariant.OUTLINED,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TargetCanvasEmptyStatePreview() {
    BallisticSpecTheme {
        TargetCanvasEmptyState(
            onLaunchMlKitScanner = {},
            onPickGalleryPhoto = {},
            onTakeCameraPhoto = {}
        )
    }
}
