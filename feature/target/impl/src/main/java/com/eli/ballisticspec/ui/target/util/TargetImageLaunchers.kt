package com.eli.ballisticspec.ui.target.util

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import kotlinx.coroutines.CancellationException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import com.eli.ballisticspec.ui.target.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.core.ui.UiSnackbar
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import org.koin.compose.koinInject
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
    val imageAcquisitionRepository = koinInject<ImageAcquisitionRepository>()
    val registrationId = rememberSaveable { java.util.UUID.randomUUID().toString() }
    val lease = remember { TargetImageLease(registrationId) }
    val submitAction = rememberUpdatedState(onAction)
    fun authorized(token: TargetImageAuthorization, effect: () -> Unit) {
        submitAction.value(RunAuthorizedTargetImageEffect(token, effect))
    }
    fun acquire(effect: (TargetImageAuthorization) -> Unit) {
        submitAction.value(BeginTargetImageAcquisition(lease, effect))
    }
    fun pending(contract: TargetImageContract, token: TargetImageAuthorization?, uri: String? = null) {
        submitAction.value(SetTargetImagePending(lease, contract, token?.let { TargetImageRequest(it, uri) }))
    }
    fun result(contract: TargetImageContract, payload: TargetImagePayload) {
        submitAction.value(SubmitTargetImageResult(lease, contract, payload))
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
                val cachedUri = Uri.parse(imageAcquisitionRepository.copyUriToCache(uri.toString(), prefix))
                withContext(Dispatchers.Main.immediate) {
                    if (cachedUri != uri) submitAction.value(PromoteAuthorizedTargetImageCopy(token, cachedUri.toString(), lease))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) { e.printStackTrace() }
        }
    }
    // This effect is declared before every managed registration effect. Binding
    // neither acquires authority nor launches; register may synchronously deliver results.
    DisposableEffect(lease) {
        submitAction.value(RegisterTargetImageLease(lease))
        onDispose {
            submitAction.value(ReleaseTargetImageLease(lease, (context as? Activity)?.isChangingConfigurations == true))
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        result(TargetImageContract.GALLERY, TargetImagePayload.Image(uri?.toString()))
    }
    val mlKitScannerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { outcome ->
        val uri = if (outcome.resultCode == Activity.RESULT_OK) {
            GmsDocumentScanningResult.fromActivityResultIntent(outcome.data)?.pages?.firstOrNull()?.imageUri
                ?: outcome.data?.data
                ?: outcome.data?.clipData?.let { if (it.itemCount > 0) it.getItemAt(0).uri else null }
        } else null
        // Cancellation has no notice; a successful but unreadable scan retains its failure notice.
        if (outcome.resultCode == Activity.RESULT_OK)
            result(TargetImageContract.SCANNER, TargetImagePayload.Image(uri?.toString(), scanner = true))
        else result(TargetImageContract.SCANNER, TargetImagePayload.Image(null))
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success: Boolean ->
        result(TargetImageContract.CAMERA, TargetImagePayload.Camera(success, null))
    }
    val launchCamera: (TargetImageAuthorization) -> Unit = { token ->
        authorized(token) {
            try {
                imageAcquisitionRepository.createCameraTempImage()?.let { image ->
                    pending(TargetImageContract.CAMERA, token, image.fileUriString)
                    cameraLauncher.launch(Uri.parse(image.captureUriString))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                notifyUser(AppSnackbar.Target.CameraPermissionRequired)
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted: Boolean ->
        result(TargetImageContract.PERMISSION, TargetImagePayload.Permission(granted))
    }
    val fallbackGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        result(TargetImageContract.FALLBACK, TargetImagePayload.Image(uri?.toString()))
    }
    // AndroidX assigns each wrapper only AFTER register returns. All five must
    // return before any buffered permission/SDK payload can use a launcher.
    SideEffect {
        lease.deliver = { token, payload ->
            authorized(token) {
                when (payload) {
                    is TargetImagePayload.Image -> {
                        val uri = payload.uri?.let(Uri::parse)
                        if (uri != null) {
                            submitAction.value(SelectAuthorizedTargetImage(token, uri.toString(), payload.scanner))
                            if (payload.scanner) notifyUser(AppSnackbar.Target.ScannedSuccessfully)
                            copyImage(token, uri, if (payload.scanner) "scanned_target_" else "target_photo_")
                        } else if (payload.scanner) notifyUser(AppSnackbar.Target.ImageLoadFailed)
                    }
                    is TargetImagePayload.Camera -> {
                        if (payload.success) payload.uri?.let { submitAction.value(SelectAuthorizedTargetImage(token, it)) }
                        else payload.uri?.let(Uri::parse)?.path?.let { path -> try { File(path).delete() } catch (_: Exception) { } }
                    }
                    is TargetImagePayload.Permission -> {
                        if (payload.granted) launchCamera(token)
                        else notifyUser(AppSnackbar.Target.CameraPermissionRequired)
                    }
                    is TargetImagePayload.ReadyIntentSender -> {
                        pending(TargetImageContract.SCANNER, token)
                        mlKitScannerLauncher.launch(IntentSenderRequest.Builder(payload.sender).build())
                    }
                    is TargetImagePayload.Failure -> notifyUser(AppSnackbar.Target.DocumentScannerError(payload.message))
                }
            }
        }
        submitAction.value(ReadyTargetImageBinding(lease))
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
                // Listener captures only submission access, registration ID and original authority.
                val submit = submitAction.value
                if (activity != null) scanner.getStartScanIntent(activity)
                    .addOnSuccessListener { sender ->
                        submit(SubmitTargetImageSdk(registrationId, token, TargetImagePayload.ReadyIntentSender(sender)))
                    }
                    .addOnFailureListener { e ->
                        submit(SubmitTargetImageSdk(registrationId, token, TargetImagePayload.Failure(e.localizedMessage ?: "Scanner launch failed")))
                    }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }
    val onTakeCameraPhoto: () -> Unit = {
        acquire { token ->
            val hasPermission = context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) launchCamera(token)
            else {
                pending(TargetImageContract.PERMISSION, token)
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
    val onPickGalleryPhoto: () -> Unit = {
        acquire { token ->
            try {
                pending(TargetImageContract.GALLERY, token)
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } catch (e: Exception) {
                pending(TargetImageContract.GALLERY, null)
                e.printStackTrace()
                try {
                    pending(TargetImageContract.FALLBACK, token)
                    fallbackGalleryLauncher.launch("image/*")
                } catch (fallbackEx: Exception) { pending(TargetImageContract.FALLBACK, null); fallbackEx.printStackTrace() }
            }
        }
    }
    return remember(onPickGalleryPhoto, onTakeCameraPhoto, onLaunchMlKitScanner) {
        TargetImageLaunchersHolder(onPickGalleryPhoto, onTakeCameraPhoto, onLaunchMlKitScanner)
    }
}
