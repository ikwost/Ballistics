package com.eli.testai.ui.target.components.canvas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecButton
import com.eli.testai.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.testai.core.designsystem.ui.components.BallisticSpecEmptyState
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme

@Composable
fun TargetCanvasEmptyState(
    onLaunchMlKitScanner: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    BallisticSpecEmptyState(
        icon = BallisticIcons.AddPhoto,
        title = stringResource(R.string.target_no_photo_selected),
        subtitle = stringResource(R.string.target_add_photo_instruction),
        primaryActionText = stringResource(R.string.btn_target_add_photo),
        onPrimaryAction = onLaunchMlKitScanner,
        primaryActionIcon = BallisticIcons.DocumentScanner,
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        secondaryActions = {
            Row(
                modifier = Modifier.fillMaxWidth(0.85f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BallisticSpecButton(
                    onClick = onPickGalleryPhoto,
                    text = stringResource(R.string.btn_target_gallery),
                    icon = BallisticIcons.PhotoLibrary,
                    variant = BallisticSpecButtonVariant.OUTLINED,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                )

                BallisticSpecButton(
                    onClick = onTakeCameraPhoto,
                    text = stringResource(R.string.btn_target_camera),
                    icon = BallisticIcons.PhotoCamera,
                    variant = BallisticSpecButtonVariant.OUTLINED,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                )
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun TargetCanvasEmptyStatePreview() {
    TestAiTheme {
        TargetCanvasEmptyState(
            onLaunchMlKitScanner = {},
            onPickGalleryPhoto = {},
            onTakeCameraPhoto = {}
        )
    }
}
