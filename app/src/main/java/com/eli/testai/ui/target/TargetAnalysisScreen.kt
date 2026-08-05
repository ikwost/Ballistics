package com.eli.testai.ui.target

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.ui.target.components.AnalysisModeSegmentedRow
import com.eli.testai.ui.target.components.BallisticParametersRow
import com.eli.testai.ui.target.components.BallisticStatsCard
import com.eli.testai.ui.target.components.ModeInstructionBanner
import com.eli.testai.ui.target.components.MultiGroupTabBar
import com.eli.testai.ui.target.components.TargetAnalysisTopBar
import com.eli.testai.ui.target.components.canvas.TargetCanvasOverlay
import com.eli.testai.ui.target.dialogs.MetadataEditDialog
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@Composable
fun TargetAnalysisRoute(
    viewModel: TargetAnalysisViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    TargetAnalysisScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onSaveSession = {
            scope.launch {
                viewModel.saveCurrentSession()
            }
        }
    )
}

/**
 * Top-Level Screen Orchestrator consuming sealed TargetAnalysisUiState
 */
@Composable
fun TargetAnalysisScreen(
    uiState: TargetAnalysisUiState,
    onAction: (TargetAnalysisUiAction) -> Unit,
    onSaveSession: (() -> Unit)? = null
) {
    when (uiState) {
        is TargetAnalysisUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is TargetAnalysisUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Error: ${uiState.message}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        is TargetAnalysisUiState.Success -> {
            TargetAnalysisSuccessContent(
                successState = uiState,
                onAction = onAction,
                onSaveSession = onSaveSession
            )
        }
    }
}

@Composable
private fun TargetAnalysisSuccessContent(
    successState: TargetAnalysisUiState.Success,
    onAction: (TargetAnalysisUiAction) -> Unit,
    onSaveSession: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { sourceUri ->
            try {
                val file = File(context.cacheDir, "target_photo_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
                onAction(TargetAnalysisUiAction.SetTargetImageUri(Uri.fromFile(file).toString()))
            } catch (e: Exception) {
                e.printStackTrace()
                onAction(TargetAnalysisUiAction.SetTargetImageUri(sourceUri.toString()))
            }
        }
    }

    // Google ML Kit Document Scanner Launcher setup
    val mlKitScannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val scanResult = com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            scanResult?.pages?.firstOrNull()?.imageUri?.let { scannedUri ->
                try {
                    val file = File(context.cacheDir, "scanned_target_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(scannedUri)?.use { input ->
                        FileOutputStream(file).use { output ->
                            input.copyTo(output)
                        }
                    }
                    onAction(TargetAnalysisUiAction.SetTargetImageUri(Uri.fromFile(file).toString()))
                    onAction(TargetAnalysisUiAction.ResetCalibration)
                    scope.launch {
                        snackbarHostState.showSnackbar("Target scanned & cropped with Google ML Kit Document Scanner")
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    onAction(TargetAnalysisUiAction.SetTargetImageUri(scannedUri.toString()))
                }
            }
        }
    }

    val onLaunchMlKitScanner: () -> Unit = {
        try {
            val options = com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.Builder()
                .setScannerMode(com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.SCANNER_MODE_BASE)
                .setGalleryImportAllowed(true)
                .setPageLimit(1)
                .setResultFormats(com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .build()

            val scanner = com.google.mlkit.vision.documentscanner.GmsDocumentScanning.getClient(options)
            scanner.getStartScanIntent(context as android.app.Activity)
                .addOnSuccessListener { intentSender ->
                    mlKitScannerLauncher.launch(
                        androidx.activity.result.IntentSenderRequest.Builder(intentSender).build()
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
        try {
            val photoFile = File(context.cacheDir, "camera_target_${System.currentTimeMillis()}.jpg")
            val photoUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            tempCameraUri = Uri.fromFile(photoFile)
            cameraLauncher.launch(photoUri)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    val fallbackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { sourceUri: Uri? ->
        if (sourceUri != null) {
            try {
                val file = File(context.cacheDir, "target_photo_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
                onAction(TargetAnalysisUiAction.SetTargetImageUri(Uri.fromFile(file).toString()))
            } catch (e: Exception) {
                e.printStackTrace()
                onAction(TargetAnalysisUiAction.SetTargetImageUri(sourceUri.toString()))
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

    val handleSaveSession: () -> Unit = {
        onSaveSession?.invoke()
        scope.launch {
            snackbarHostState.showSnackbar("Target session analysis saved to database")
        }
    }

    Scaffold(
        topBar = {
            TargetAnalysisTopBar(
                targetImageUri = successState.targetImageUri,
                showTargetGrid = successState.showTargetGrid,
                showGroupRow = successState.showGroupRow,
                onTakeCameraPhoto = onTakeCameraPhoto,
                onPickGalleryPhoto = onPickGalleryPhoto,
                onLaunchMlKitScanner = onLaunchMlKitScanner,
                onAction = onAction,
                onSaveSession = handleSaveSession
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnalysisModeSegmentedRow(
                currentMode = successState.mode,
                onModeSelected = { newMode ->
                    val isCalibrated = successState.targetImageUri != null && successState.calibration.referenceP1 != null && successState.calibration.referenceP2 != null
                    val hasAimPoint = successState.activeGroup?.aimPoint != null || successState.calibration.aimPoint != null

                    if (newMode != AnalysisMode.CALIBRATE_SCALE && !isCalibrated) {
                        if (snackbarHostState.currentSnackbarData == null) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Please calibrate scale first by tapping 2 points on reference line")
                            }
                        }
                    } else if (newMode == AnalysisMode.MARK_IMPACTS && !hasAimPoint) {
                        if (snackbarHostState.currentSnackbarData == null) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Please set aim point first by tapping the target center")
                            }
                        }
                    } else {
                        onAction(TargetAnalysisUiAction.SetMode(newMode))
                    }
                }
            )

            if (successState.showGroupRow) {
                MultiGroupTabBar(
                    groups = successState.groups,
                    activeGroupIndex = successState.activeGroupIndex,
                    onAction = onAction
                )
            }

            BallisticParametersRow(
                mode = successState.mode,
                calibration = successState.calibration,
                onAction = onAction
            )

            AnimatedVisibility(
                visible = true,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                ModeInstructionBanner(
                    mode = successState.mode,
                    calibration = successState.calibration,
                    activeGroup = successState.activeGroup,
                    onAction = onAction
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                TargetCanvasOverlay(
                    mode = successState.mode,
                    calibration = successState.calibration,
                    groups = successState.groups,
                    activeGroupIndex = successState.activeGroupIndex,
                    impacts = successState.impacts,
                    result = successState.result,
                    targetImageUri = successState.targetImageUri,
                    imageRotationDegrees = successState.imageRotationDegrees,
                    showTargetGrid = successState.showTargetGrid,
                    isScannerMode = successState.isScannerMode,
                    scannerQuad = successState.scannerQuad,
                    isMagicColorEnabled = successState.isMagicColorEnabled,
                    isQuadValid = successState.isQuadValid,
                    isScannerProcessing = successState.isScannerProcessing,
                    onStartScannerEdit = { w, h, bw, bh -> onAction(TargetAnalysisUiAction.StartScannerEdit(w, h, bw, bh)) },
                    onUpdateScannerCorner = { idx, offset -> onAction(TargetAnalysisUiAction.UpdateScannerCorner(idx, offset)) },
                    onToggleMagicColor = { onAction(TargetAnalysisUiAction.ToggleMagicColor) },
                    onApproveScanner = { w, h ->
                        onAction(TargetAnalysisUiAction.ApproveScanner(w, h))
                        scope.launch {
                            snackbarHostState.showSnackbar("Document scanned & cropped. Calibration reset for processed image.")
                        }
                    },
                    onDiscardScanner = { onAction(TargetAnalysisUiAction.DiscardScanner) },
                    onToggleGrid = { onAction(TargetAnalysisUiAction.ToggleTargetGrid) },
                    onTakeCameraPhoto = onTakeCameraPhoto,
                    onPickGalleryPhoto = onPickGalleryPhoto,
                    onLaunchMlKitScanner = onLaunchMlKitScanner,
                    onRotatePhoto = { w, h -> onAction(TargetAnalysisUiAction.RotateTargetImage(w, h)) },
                    onBack = { onAction(TargetAnalysisUiAction.UndoImpact) },
                    onToggleStatsCard = { onAction(TargetAnalysisUiAction.ToggleStatsCard) },

                    onDragP1 = { offset ->
                        if (successState.targetImageUri != null) {
                            onAction(TargetAnalysisUiAction.SetReferenceP1(offset))
                        }
                    },
                    onDragP2 = { offset ->
                        if (successState.targetImageUri != null) {
                            onAction(TargetAnalysisUiAction.SetReferenceP2(offset))
                        }
                    },
                    onDragImpact = { idx, offset ->
                        if (successState.targetImageUri != null) {
                            onAction(TargetAnalysisUiAction.UpdateImpactOffset(idx, offset))
                        }
                    },
                    onTap = { offset ->
                        if (!successState.isScannerMode) {
                            if (successState.targetImageUri == null) {
                                if (snackbarHostState.currentSnackbarData == null) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Please select or take a target photo first")
                                    }
                                }
                            } else {
                                when (successState.mode) {
                                    AnalysisMode.CALIBRATE_SCALE -> {
                                        if (successState.calibration.referenceP1 == null || successState.calibration.referenceP2 != null) {
                                            onAction(TargetAnalysisUiAction.SetReferenceP1(offset))
                                        } else {
                                            onAction(TargetAnalysisUiAction.SetReferenceP2(offset))
                                        }
                                    }
                                    AnalysisMode.MARK_IMPACTS -> {
                                        onAction(TargetAnalysisUiAction.AddImpact(offset))
                                    }
                                    AnalysisMode.SET_AIM_POINT -> {
                                        onAction(TargetAnalysisUiAction.SetAimPoint(offset))
                                    }
                                }
                            }
                        }
                    }

                )

                val hasShots = (successState.impacts.isNotEmpty())
                androidx.compose.animation.AnimatedVisibility(
                    visible = successState.showStatsCard && successState.mode == AnalysisMode.MARK_IMPACTS && hasShots,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    BallisticStatsCard(
                        calibration = successState.calibration,
                        activeGroup = successState.activeGroup,
                        result = successState.result
                    )
                }
            }

            if (successState.showMetadataDialog) {
                MetadataEditDialog(
                    initialMetadata = successState.calibration.metadata,
                    onSave = { onAction(TargetAnalysisUiAction.UpdateMetadata(it)) },
                    onDismiss = { onAction(TargetAnalysisUiAction.ToggleMetadataDialog(false)) }
                )
            }
        }
    }
}
