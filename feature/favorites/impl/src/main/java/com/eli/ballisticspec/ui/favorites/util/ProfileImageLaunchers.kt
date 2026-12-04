package com.eli.ballisticspec.ui.favorites.util

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.net.toUri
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
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.LocalAppSnackbarManager
import com.eli.ballisticspec.core.ui.rememberImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.ui.favorites.AddEditProfileUiAction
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
    val appSnackbarManager = LocalAppSnackbarManager.current
    val scope = rememberCoroutineScope()
    val imageAcquisitionRepository = rememberImageAcquisitionRepository()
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
                val cachedUri = imageAcquisitionRepository.copyUriToCache(uri.toString(), "profile_photo_")
                onAction(AddEditProfileUiAction.ImageUriSelected(cachedUri))
            }
        }
    }

    val fallbackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { sourceUri: Uri? ->
        sourceUri?.let { uri ->
            scope.launch {
                val cachedUri = imageAcquisitionRepository.copyUriToCache(uri.toString(), "profile_photo_")
                onAction(AddEditProfileUiAction.ImageUriSelected(cachedUri))
            }
        }
    }

    val launchCamera: () -> Unit = {
        try {
            val tempPair = imageAcquisitionRepository.createCameraTempImage()
            if (tempPair != null) {
                val (fileUriString, captureUriString) = tempPair
                tempCameraUri = fileUriString.toUri()
                cameraLauncher.launch(captureUriString.toUri())
            }
        } catch (_: Exception) {
            appSnackbarManager.showMessage(AppSnackbar.Favorites.CameraPermissionRequired)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            launchCamera()
        } else {
            appSnackbarManager.showMessage(AppSnackbar.Favorites.CameraPermissionRequired)
        }
    }

    val onTakeCameraPhoto: () -> Unit = {
        val hasCameraPermission = context.checkSelfPermission(
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCameraPermission) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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

    return remember(cameraLauncher, galleryLauncher, fallbackGalleryLauncher, appSnackbarManager) {
        ProfileImageLaunchersHolder(
            onTakeCameraPhoto = onTakeCameraPhoto,
            onPickGalleryPhoto = onPickGalleryPhoto
        )
    }
}
