package com.eli.testai.ui.favorites.util

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.eli.testai.data.util.TargetImageFileHelper
import com.eli.testai.ui.favorites.AddEditProfileUiAction
import kotlinx.coroutines.launch

class ProfileImageLaunchersHolder(
    val onTakeCameraPhoto: () -> Unit,
    val onPickGalleryPhoto: () -> Unit
)

@Composable
fun rememberProfileImageLaunchers(
    onAction: (AddEditProfileUiAction) -> Unit
): ProfileImageLaunchersHolder {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            tempCameraUri?.let { uri ->
                onAction(AddEditProfileUiAction.ImageUriSelected(uri.toString()))
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { sourceUri: Uri? ->
        sourceUri?.let { uri ->
            scope.launch {
                val cachedUri = with(context) { TargetImageFileHelper.copyUriToCacheFile(uri, "profile_photo_") }
                onAction(AddEditProfileUiAction.ImageUriSelected(cachedUri.toString()))
            }
        }
    }

    val fallbackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { sourceUri: Uri? ->
        sourceUri?.let { uri ->
            scope.launch {
                val cachedUri = with(context) { TargetImageFileHelper.copyUriToCacheFile(uri, "profile_photo_") }
                onAction(AddEditProfileUiAction.ImageUriSelected(cachedUri.toString()))
            }
        }
    }

    val onTakeCameraPhoto: () -> Unit = {
        val tempPair = with(context) { TargetImageFileHelper.createCameraTempUri() }
        if (tempPair != null) {
            val (photoFile, photoUri) = tempPair
            tempCameraUri = Uri.fromFile(photoFile)
            cameraLauncher.launch(photoUri)
        }
    }

    val onPickGalleryPhoto: () -> Unit = {
        try {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Exception) {
            try {
                fallbackGalleryLauncher.launch("image/*")
            } catch (_: Exception) {}
        }
    }

    return remember(cameraLauncher, galleryLauncher, fallbackGalleryLauncher) {
        ProfileImageLaunchersHolder(
            onTakeCameraPhoto = onTakeCameraPhoto,
            onPickGalleryPhoto = onPickGalleryPhoto
        )
    }
}
