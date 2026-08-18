package com.eli.testai.ui.target.util

import android.app.Activity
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
import com.eli.testai.data.util.TargetImageFileHelper
import com.eli.testai.ui.target.TargetAnalysisUiAction
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.launch
import java.io.File

class TargetImageLaunchersHolder(
    val onPickGalleryPhoto: () -> Unit,
    val onTakeCameraPhoto: () -> Unit,
    val onLaunchMlKitScanner: () -> Unit
)

@Composable
fun rememberTargetImageLaunchers(
    onAction: (TargetAnalysisUiAction) -> Unit,
    snackbarHostState: SnackbarHostState
): TargetImageLaunchersHolder {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { sourceUri ->
            scope.launch {
                val cachedUri = with(context) { TargetImageFileHelper.copyUriToCacheFile(sourceUri, "target_photo_") }
                onAction(TargetAnalysisUiAction.SetTargetImageUri(cachedUri.toString()))
            }
        }
    }

    val mlKitScannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            scanResult?.pages?.firstOrNull()?.imageUri?.let { scannedUri ->
                scope.launch {
                    val cachedUri = with(context) { TargetImageFileHelper.copyUriToCacheFile(scannedUri, "scanned_target_") }
                    onAction(TargetAnalysisUiAction.SetTargetImageUri(cachedUri.toString()))
                    onAction(TargetAnalysisUiAction.ResetCalibration)
                    snackbarHostState.showSnackbar("Target scanned & cropped with Google ML Kit Document Scanner")
                }
            }
        }
    }

    val onLaunchMlKitScanner: () -> Unit = {
        try {
            val options = GmsDocumentScannerOptions.Builder()
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_BASE)
                .setGalleryImportAllowed(true)
                .setPageLimit(1)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .build()

            val scanner = GmsDocumentScanning.getClient(options)
            scanner.getStartScanIntent(context as Activity)
                .addOnSuccessListener { intentSender ->
                    mlKitScannerLauncher.launch(
                        IntentSenderRequest.Builder(intentSender).build()
                    )
                }
                .addOnFailureListener { e ->
                    e.printStackTrace()
                    scope.launch {
                        snackbarHostState.showSnackbar("Unable to launch Document Scanner: ${e.localizedMessage}")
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

    val onTakeCameraPhoto: () -> Unit = {
        with(context) { TargetImageFileHelper.createCameraTempUri() }?.let { (photoFile, photoUri) ->
            tempCameraUri = Uri.fromFile(photoFile)
            cameraLauncher.launch(photoUri)
        }
    }

    val fallbackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { sourceUri: Uri? ->
        if (sourceUri != null) {
            scope.launch {
                val cachedUri = with(context) { TargetImageFileHelper.copyUriToCacheFile(sourceUri, "target_photo_") }
                onAction(TargetAnalysisUiAction.SetTargetImageUri(cachedUri.toString()))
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

    return remember(onPickGalleryPhoto, onTakeCameraPhoto, onLaunchMlKitScanner) {
        TargetImageLaunchersHolder(
            onPickGalleryPhoto = onPickGalleryPhoto,
            onTakeCameraPhoto = onTakeCameraPhoto,
            onLaunchMlKitScanner = onLaunchMlKitScanner
        )
    }
}


