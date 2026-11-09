package com.eli.ballisticspec.core.ui.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheetContent
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.DotColorPreset
import com.eli.ballisticspec.core.ui.components.BallisticDotColorGradientSlider
import com.eli.ballisticspec.core.ui.components.photo.BallisticPhotoPreviewDialogContent
import com.eli.ballisticspec.core.ui.components.photo.BallisticPhotoUiState
import com.eli.ballisticspec.core.ui.components.turret.BallisticTurretDialTile
import com.eli.ballisticspec.core.ui.components.turret.BallisticTurretKnobCard

@Preview(name = "Turret Tile Elevation Up Light", widthDp = 200, showBackground = true)
@Composable
fun TurretTileElevationUpLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            BallisticTurretDialTile(
                title = "ELEVATION",
                subtitle = "TOP TURRET",
                clicks = 12,
                directionIcon = Icons.Default.ArrowUpward,
                directionLabel = "UP 12 CLK",
                rotationalGuide = "TURN CCW",
                subtensionText = "+1.2 MIL / 4.3 in",
                accentColor = Color(0xFFD32F2F),
                isClockwise = false,
                isConfirmed = false,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Preview(name = "Turret Tile Zeroed Confirmed Dark", widthDp = 200, showBackground = true)
@Composable
fun TurretTileZeroedConfirmedDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            BallisticTurretDialTile(
                title = "WINDAGE",
                subtitle = "SIDE TURRET",
                clicks = 0,
                directionIcon = null,
                directionLabel = "",
                accentColor = Color(0xFF1976D2),
                isConfirmed = true,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Preview(name = "Turret Knob Card Responsive 160dp", widthDp = 180, showBackground = true)
@Composable
fun TurretKnobCardResponsiveLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            BallisticTurretKnobCard(
                title = "ELEVATION",
                direction = "UP",
                clicks = 14,
                angularValueText = "1.4 MIL",
                revLabel = "",
                subLabel = "14.2 cm drop",
                isDialed = false,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Preview(name = "Turret Knob Card Dialed Dark", widthDp = 180, showBackground = true)
@Composable
fun TurretKnobCardDialedDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            BallisticTurretKnobCard(
                title = "WINDAGE",
                direction = "RIGHT",
                clicks = 6,
                angularValueText = "0.6 MIL",
                revLabel = "GUST: R 8 clk",
                subLabel = "Hold: 0.8 MIL",
                isDialed = true,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Preview(name = "Photo Picker Sheet Content With Remove", widthDp = 360, showBackground = true)
@Composable
fun PhotoPickerSheetContentPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticSpecBottomSheetContent(
            title = "Add Target Photo",
            onDismissRequest = {}
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BallisticSpecButton(
                        onClick = {},
                        text = "Camera",
                        icon = BallisticIcons.PhotoCamera,
                        variant = BallisticSpecButtonVariant.PRIMARY,
                        modifier = Modifier.weight(1f)
                    )
                    BallisticSpecButton(
                        onClick = {},
                        text = "Gallery",
                        icon = BallisticIcons.PhotoLibrary,
                        variant = BallisticSpecButtonVariant.SECONDARY,
                        modifier = Modifier.weight(1f)
                    )
                }
                BallisticSpecButton(
                    onClick = {},
                    text = "Remove Photo",
                    icon = BallisticIcons.RemoveCircle,
                    variant = BallisticSpecButtonVariant.OUTLINED,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Preview(name = "Photo Preview Dialog Ready State", widthDp = 340, showBackground = true)
@Composable
fun PhotoPreviewDialogReadyPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticPhotoPreviewDialogContent(
            photoState = BallisticPhotoUiState.Ready(
                painter = ColorPainter(Color(0xFF37474F))
            ),
            onDismissRequest = {}
        )
    }
}

@Preview(name = "Gradient Slider 320dp Compact", widthDp = 320, showBackground = true)
@Composable
fun GradientSliderCompactPreview() {
    BallisticSpecTheme(darkTheme = false) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.padding(16.dp)
        ) {
            BallisticDotColorGradientSlider(
                title = "Target Dot Color",
                selectedColor = DotColorPreset.CRIMSON_RED,
                onColorSelected = {}
            )
        }
    }
}
