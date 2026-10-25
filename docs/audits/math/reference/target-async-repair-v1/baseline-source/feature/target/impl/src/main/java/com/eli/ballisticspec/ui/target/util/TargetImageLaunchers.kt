package com.eli.ballisticspec.ui.target.util

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.core.ui.UiSnackbar
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.launch
import java.io.File

class TargetImageLaunchersHolder(
    val onPickGalleryPhoto: () -> Unit,
    val onTakeCameraPhoto: () -> Unit,
    val onLaunchMlKitScanner: () -> Unit,
    val isImportingPhoto: Boolean = false
)

@Composable
fun rememberTargetImageLaunchers(
    onAction: (TargetAnalysisUiAction) -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    appSnackbarManager: AppSnackbarManager? = null
): TargetImageLaunchersHolder {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isImportingPhoto by remember { mutableStateOf(false) }

    fun notifyUser(snackbar: UiSnackbar) {
        if (appSnackbarManager != null) {
            appSnackbarManager.showMessage(snackbar)
        } else if (snackbarHostState != null) {
            scope.launch {
                snackbarHostState.showSnackbar(snackbar.text.asString(context))
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onAction(TargetAnalysisUiAction.SetTargetImageUri(uri.toString()))
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val cachedUri = TargetImageFileHelper(context, kotlinx.coroutines.Dispatchers.IO)
                        .copyUriToCacheFile(uri, "target_photo_")
                    if (cachedUri != uri) {
                        onAction(TargetAnalysisUiAction.SetTargetImageUri(cachedUri.toString()))
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    val mlKitScannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val scannedUri = scanResult?.pages?.firstOrNull()?.imageUri
                ?: result.data?.data
                ?: result.data?.clipData?.let { clip ->
                    if (clip.itemCount > 0) clip.getItemAt(0).uri else null
                }

            if (scannedUri != null) {
                // Immediate display on canvas without blocking on disk copy
                onAction(TargetAnalysisUiAction.SetTargetImageUri(scannedUri.toString()))
                onAction(TargetAnalysisUiAction.ResetCalibration)
                notifyUser(AppSnackbar.Target.ScannedSuccessfully)

                // Asynchronous background cache persist
                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        val cachedUri = TargetImageFileHelper(context, kotlinx.coroutines.Dispatchers.IO)
                            .copyUriToCacheFile(scannedUri, "scanned_target_")
                        if (cachedUri != scannedUri) {
                            onAction(TargetAnalysisUiAction.SetTargetImageUri(cachedUri.toString()))
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } else {
                notifyUser(AppSnackbar.Target.ImageLoadFailed)
            }
        }
    }

    val onLaunchMlKitScanner: () -> Unit = {
        try {
            val options = GmsDocumentScannerOptions.Builder()
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_BASE_WITH_FILTER)
                .setGalleryImportAllowed(true)
                .setPageLimit(1)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .build()

            val scanner = GmsDocumentScanning.getClient(options)
            val activity = context as? Activity
            if (activity != null) {
                scanner.getStartScanIntent(activity)
                    .addOnSuccessListener { intentSender ->
                        mlKitScannerLauncher.launch(
                            IntentSenderRequest.Builder(intentSender).build()
                        )
                    }
                    .addOnFailureListener { e ->
                        e.printStackTrace()
                        val errorDetail = e.localizedMessage ?: "Scanner launch failed"
                        notifyUser(AppSnackbar.Target.DocumentScannerError(errorDetail))
                    }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            tempCameraUri?.let { uri ->
                onAction(TargetAnalysisUiAction.SetTargetImageUri(uri.toString()))
            }
        } else {
            tempCameraUri?.path?.let { path ->
                try {
                    File(path).delete()
                } catch (_: Exception) {
                }
            }
            tempCameraUri = null
        }
    }

    val launchCamera: () -> Unit = {
        try {
            with(context) { TargetImageFileHelper.createCameraTempUri() }?.let { (photoFile, photoUri) ->
                tempCameraUri = Uri.fromFile(photoFile)
                cameraLauncher.launch(photoUri)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            notifyUser(AppSnackbar.Target.CameraPermissionRequired)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            launchCamera()
        } else {
            notifyUser(AppSnackbar.Target.CameraPermissionRequired)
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

    val fallbackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { sourceUri: Uri? ->
        if (sourceUri != null) {
            onAction(TargetAnalysisUiAction.SetTargetImageUri(sourceUri.toString()))
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val cachedUri = TargetImageFileHelper(context, kotlinx.coroutines.Dispatchers.IO)
                        .copyUriToCacheFile(sourceUri, "target_photo_")
                    if (cachedUri != sourceUri) {
                        onAction(TargetAnalysisUiAction.SetTargetImageUri(cachedUri.toString()))
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    val onPickGalleryPhoto: () -> Unit = {
        try {
            galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (e: Exception) {
            e.printStackTrace()
            try {
                fallbackGalleryLauncher.launch("image/*")
            } catch (fallbackEx: Exception) {
                fallbackEx.printStackTrace()
            }
        }
    }

    return remember(onPickGalleryPhoto, onTakeCameraPhoto, onLaunchMlKitScanner, isImportingPhoto) {
        TargetImageLaunchersHolder(
            onPickGalleryPhoto = onPickGalleryPhoto,
            onTakeCameraPhoto = onTakeCameraPhoto,
            onLaunchMlKitScanner = onLaunchMlKitScanner,
            isImportingPhoto = isImportingPhoto
        )
    }
}
