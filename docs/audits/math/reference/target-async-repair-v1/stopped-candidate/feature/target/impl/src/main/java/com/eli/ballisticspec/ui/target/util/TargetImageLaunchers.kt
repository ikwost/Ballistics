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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.core.ui.UiSnackbar
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction
import com.eli.ballisticspec.ui.target.TargetImageLease
import com.eli.ballisticspec.ui.target.TargetImageAuthorization
import com.eli.ballisticspec.ui.target.RegisterTargetImageLease
import com.eli.ballisticspec.ui.target.ReleaseTargetImageLease
import com.eli.ballisticspec.ui.target.BeginTargetImageAcquisition
import com.eli.ballisticspec.ui.target.RunAuthorizedTargetImageEffect
import com.eli.ballisticspec.ui.target.SelectAuthorizedTargetImage
import com.eli.ballisticspec.ui.target.PromoteAuthorizedTargetImageCopy
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val lease = remember { TargetImageLease() }
    DisposableEffect(lease) {
        onAction(RegisterTargetImageLease(lease))
        onDispose { onAction(ReleaseTargetImageLease(lease)) }
    }
    fun authorized(token: TargetImageAuthorization, effect: () -> Unit) {
        onAction(RunAuthorizedTargetImageEffect(token, effect))
    }
    fun acquire(effect: (TargetImageAuthorization) -> Unit) {
        onAction(BeginTargetImageAcquisition(lease, effect))
    }
    fun notifyUser(snackbar: UiSnackbar) {
        if (appSnackbarManager != null) appSnackbarManager.showMessage(snackbar)
        else if (snackbarHostState != null) scope.launch {
            snackbarHostState.showSnackbar(snackbar.text.asString(context))
        }
    }
    fun copyImage(token: TargetImageAuthorization, uri: Uri, prefix: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val cachedUri = TargetImageFileHelper(context, Dispatchers.IO).copyUriToCacheFile(uri, prefix)
                withContext(Dispatchers.Main.immediate) {
                    if (cachedUri != uri) onAction(PromoteAuthorizedTargetImageCopy(token, cachedUri.toString()))
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    // Managed results contain no launch occurrence ID. Immutable slots cover one
    // outstanding result per contract; concurrent same-contract association and
    // configuration/process-death ownership remain unverified.
    val pending = remember { TargetImagePendingRequests() }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val request = pending.gallery.also { pending.gallery = null }
        if (request != null && uri != null) authorized(request.authorization) {
            onAction(SelectAuthorizedTargetImage(request.authorization, uri.toString()))
            copyImage(request.authorization, uri, "target_photo_")
        }
    }
    val mlKitScannerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val request = pending.scanner.also { pending.scanner = null }
        if (request != null) authorized(request.authorization) {
            if (result.resultCode == Activity.RESULT_OK) {
                val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                val scannedUri = scanResult?.pages?.firstOrNull()?.imageUri
                    ?: result.data?.data
                    ?: result.data?.clipData?.let { clip -> if (clip.itemCount > 0) clip.getItemAt(0).uri else null }
                if (scannedUri != null) {
                    onAction(SelectAuthorizedTargetImage(request.authorization, scannedUri.toString(), resetCalibration = true))
                    notifyUser(AppSnackbar.Target.ScannedSuccessfully)
                    copyImage(request.authorization, scannedUri, "scanned_target_")
                } else notifyUser(AppSnackbar.Target.ImageLoadFailed)
            }
        }
    }
    val onLaunchMlKitScanner: () -> Unit = {
        acquire { token ->
            try {
                val options = GmsDocumentScannerOptions.Builder()
                    .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_BASE_WITH_FILTER)
                    .setGalleryImportAllowed(true).setPageLimit(1)
                    .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG).build()
                val scanner = GmsDocumentScanning.getClient(options)
                val activity = context as? Activity
                if (activity != null) scanner.getStartScanIntent(activity)
                    .addOnSuccessListener { intentSender ->
                        authorized(token) {
                            pending.scanner = TargetImageRequest(token)
                            mlKitScannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                        }
                    }
                    .addOnFailureListener { e ->
                        authorized(token) {
                            e.printStackTrace()
                            notifyUser(AppSnackbar.Target.DocumentScannerError(e.localizedMessage ?: "Scanner launch failed"))
                        }
                    }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success: Boolean ->
        val request = pending.camera.also { pending.camera = null }
        if (request != null) authorized(request.authorization) {
            if (success) request.cameraUri?.let { onAction(SelectAuthorizedTargetImage(request.authorization, it.toString())) }
            else request.cameraUri?.path?.let { path -> try { File(path).delete() } catch (_: Exception) { } }
        }
    }
    val launchCamera: (TargetImageAuthorization) -> Unit = { token ->
        authorized(token) {
            try {
                with(context) { TargetImageFileHelper.createCameraTempUri() }?.let { (photoFile, photoUri) ->
                    pending.camera = TargetImageRequest(token, Uri.fromFile(photoFile))
                    cameraLauncher.launch(photoUri)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                notifyUser(AppSnackbar.Target.CameraPermissionRequired)
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
        val request = pending.permission.also { pending.permission = null }
        if (request != null) authorized(request.authorization) {
            if (isGranted) launchCamera(request.authorization)
            else notifyUser(AppSnackbar.Target.CameraPermissionRequired)
        }
    }
    val onTakeCameraPhoto: () -> Unit = {
        acquire { token ->
            val hasCameraPermission = context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (hasCameraPermission) launchCamera(token)
            else {
                pending.permission = TargetImageRequest(token)
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
    val fallbackGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val request = pending.fallback.also { pending.fallback = null }
        if (request != null && uri != null) authorized(request.authorization) {
            onAction(SelectAuthorizedTargetImage(request.authorization, uri.toString()))
            copyImage(request.authorization, uri, "target_photo_")
        }
    }
    val onPickGalleryPhoto: () -> Unit = {
        acquire { token ->
            try {
                pending.gallery = TargetImageRequest(token)
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } catch (e: Exception) {
                pending.gallery = null
                e.printStackTrace()
                try {
                    pending.fallback = TargetImageRequest(token)
                    fallbackGalleryLauncher.launch("image/*")
                } catch (fallbackEx: Exception) { pending.fallback = null; fallbackEx.printStackTrace() }
            }
        }
    }
    return remember(onPickGalleryPhoto, onTakeCameraPhoto, onLaunchMlKitScanner) {
        TargetImageLaunchersHolder(onPickGalleryPhoto, onTakeCameraPhoto, onLaunchMlKitScanner)
    }
}

private data class TargetImageRequest(val authorization: TargetImageAuthorization, val cameraUri: Uri? = null)
private class TargetImagePendingRequests {
    var gallery: TargetImageRequest? = null
    var fallback: TargetImageRequest? = null
    var scanner: TargetImageRequest? = null
    var camera: TargetImageRequest? = null
    var permission: TargetImageRequest? = null
}
