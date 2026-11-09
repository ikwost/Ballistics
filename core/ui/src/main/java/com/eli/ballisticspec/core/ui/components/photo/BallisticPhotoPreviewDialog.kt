package com.eli.ballisticspec.core.ui.components.photo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialogContent
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons

/**
 * Visual lifecycle state for photo preview and attachment rendering.
 * Mandatory C08 contract states: Absent, Loading, Error, and Ready.
 */
sealed interface BallisticPhotoUiState {
    data object Absent : BallisticPhotoUiState
    data object Loading : BallisticPhotoUiState
    data class Error(val message: String? = null) : BallisticPhotoUiState
    data class Ready(val imageUri: String? = null, val painter: Painter? = null) : BallisticPhotoUiState
}

/**
 * Visual body rendering for the 4 mandatory photo states (C08).
 */
@Composable
fun BallisticPhotoPreviewBody(
    photoState: BallisticPhotoUiState,
    title: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        when (photoState) {
            is BallisticPhotoUiState.Absent -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = BallisticIcons.AddPhoto,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.no_target_photo_selected),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is BallisticPhotoUiState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(40.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            is BallisticPhotoUiState.Error -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = BallisticIcons.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = photoState.message ?: stringResource(R.string.err_target_image_load_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            is BallisticPhotoUiState.Ready -> {
                if (photoState.painter != null) {
                    Image(
                        painter = photoState.painter,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (photoState.imageUri != null) {
                    AsyncImage(
                        model = photoState.imageUri,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Public dialog content composable suitable for inline preview rendering and modal embedding.
 */
@Composable
fun BallisticPhotoPreviewDialogContent(
    photoState: BallisticPhotoUiState,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.target_photo_cd)
) {
    BallisticSpecDialogContent(
        title = title,
        confirmText = stringResource(R.string.btn_done),
        onConfirm = onDismissRequest,
        modifier = modifier
    ) {
        BallisticPhotoPreviewBody(photoState = photoState, title = title)
    }
}

/**
 * Standard photo inspection dialog displaying the 4 mandatory states (C08).
 */
@Composable
fun BallisticPhotoPreviewDialog(
    photoState: BallisticPhotoUiState,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.target_photo_cd)
) {
    BallisticSpecDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        confirmText = stringResource(R.string.btn_done),
        onConfirm = onDismissRequest,
        modifier = modifier
    ) {
        BallisticPhotoPreviewBody(photoState = photoState, title = title)
    }
}
