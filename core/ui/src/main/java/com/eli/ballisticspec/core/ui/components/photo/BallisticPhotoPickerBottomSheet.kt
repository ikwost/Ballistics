package com.eli.ballisticspec.core.ui.components.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant

/**
 * Standardized photo acquisition bottom sheet offering Camera, Gallery, and optional Remove actions.
 * Guarantees close-before-action ordering (C08) and pure callback ownership (no Android permissions or URIs).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticPhotoPickerBottomSheet(
    onDismissRequest: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    modifier: Modifier = Modifier,
    onRemovePhoto: (() -> Unit)? = null,
    hasExistingPhoto: Boolean = false,
    title: String = stringResource(R.string.add_picture)
) {
    BallisticSpecBottomSheet(
        onDismissRequest = onDismissRequest,
        title = title,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BallisticSpecButton(
                    onClick = {
                        onDismissRequest()
                        onTakeCameraPhoto()
                    },
                    text = stringResource(R.string.take_photo_camera),
                    icon = BallisticIcons.PhotoCamera,
                    variant = BallisticSpecButtonVariant.PRIMARY,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                )

                BallisticSpecButton(
                    onClick = {
                        onDismissRequest()
                        onPickGalleryPhoto()
                    },
                    text = stringResource(R.string.pick_photo_gallery),
                    icon = BallisticIcons.PhotoLibrary,
                    variant = BallisticSpecButtonVariant.SECONDARY,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                )
            }

            if (hasExistingPhoto && onRemovePhoto != null) {
                BallisticSpecButton(
                    onClick = {
                        onDismissRequest()
                        onRemovePhoto()
                    },
                    text = stringResource(R.string.remove_target_photo),
                    icon = BallisticIcons.RemoveCircle,
                    variant = BallisticSpecButtonVariant.OUTLINED,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
