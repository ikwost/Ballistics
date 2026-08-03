package com.eli.testai.ui.target

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.eli.testai.R
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TargetMetadata
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.ui.target.components.BallisticStatsCard
import com.eli.testai.ui.target.components.TargetCanvasOverlay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@Composable
fun TargetAnalysisRoute(
    viewModel: TargetAnalysisViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TargetAnalysisScreen(
        uiState = uiState,
        onAction = viewModel::onAction
    )
}

/**
 * Top-Level Screen Orchestrator consuming sealed TargetAnalysisUiState
 */
@Composable
fun TargetAnalysisScreen(
    uiState: TargetAnalysisUiState,
    onAction: (TargetAnalysisUiAction) -> Unit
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
                onAction = onAction
            )
        }
    }
}

@Composable
private fun TargetAnalysisSuccessContent(
    successState: TargetAnalysisUiState.Success,
    onAction: (TargetAnalysisUiAction) -> Unit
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

    Scaffold(
        topBar = {
            TargetAnalysisTopBar(
                targetImageUri = successState.targetImageUri,
                showTargetGrid = successState.showTargetGrid,
                showGroupRow = successState.showGroupRow,
                onTakeCameraPhoto = onTakeCameraPhoto,
                onPickGalleryPhoto = onPickGalleryPhoto,
                onLaunchMlKitScanner = onLaunchMlKitScanner,
                onAction = onAction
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

            ModeInstructionBanner(mode = successState.mode)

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
                        onAction(TargetAnalysisUiAction.ApproveScanner(w, h, context))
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

                if (successState.mode == AnalysisMode.CALIBRATE_SCALE && successState.calibration.referenceP1 != null && successState.calibration.referenceP2 != null) {
                    val calLengthText = if (successState.calibration.unit == MeasurementUnit.INCHES) {
                        "${successState.calibration.referenceLength} in"
                    } else {
                        "${successState.calibration.referenceLength} cm"
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Calibrated",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Calibrated ($calLengthText)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Button(
                                onClick = { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT)) },
                                modifier = Modifier.height(32.dp),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = "Continue",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Continue to Mark Shots",
                                    modifier = Modifier.size(14.dp).padding(start = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (successState.mode == AnalysisMode.SET_AIM_POINT && (successState.activeGroup?.aimPoint != null || successState.calibration.aimPoint != null)) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Aim Point Set",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Aim Point Set",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Button(
                                onClick = { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS)) },
                                modifier = Modifier.height(32.dp),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = "Continue",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Continue to Mark Shots",
                                    modifier = Modifier.size(14.dp).padding(start = 4.dp)
                                )
                            }
                        }
                    }
                }

                val hasShots = (successState.impacts.isNotEmpty())
                if (successState.showStatsCard && successState.mode == AnalysisMode.MARK_IMPACTS && hasShots) {
                    BallisticStatsCard(
                        calibration = successState.calibration,
                        activeGroup = successState.activeGroup,
                        result = successState.result,
                        modifier = Modifier.align(Alignment.BottomCenter)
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

/**
 * M3 Top App Bar Sub-Composable
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TargetAnalysisTopBar(
    targetImageUri: String?,
    showTargetGrid: Boolean,
    showGroupRow: Boolean,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onLaunchMlKitScanner: () -> Unit,
    onAction: (TargetAnalysisUiAction) -> Unit
) {
    var photoMenuExpanded by remember { mutableStateOf(false) }
    var overflowMenuExpanded by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.app_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        actions = {
            Box {
                IconButton(onClick = { photoMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = stringResource(R.string.target_photo_cd),
                        tint = if (targetImageUri != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                DropdownMenu(
                    expanded = photoMenuExpanded,
                    onDismissRequest = { photoMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Scan Target (Google ML Kit)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = {
                            photoMenuExpanded = false
                            onLaunchMlKitScanner()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.take_photo_camera)) },
                        onClick = {
                            photoMenuExpanded = false
                            onTakeCameraPhoto()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.pick_photo_gallery)) },
                        onClick = {
                            photoMenuExpanded = false
                            onPickGalleryPhoto()
                        }
                    )
                    if (targetImageUri != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.remove_target_photo)) },
                            onClick = {
                                photoMenuExpanded = false
                                onAction(TargetAnalysisUiAction.ClearTargetImage)
                            }
                        )
                    }
                }
            }

            IconButton(onClick = { onAction(TargetAnalysisUiAction.ToggleGroupRow) }) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = stringResource(R.string.toggle_group_row_cd),
                    tint = if (showGroupRow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
            IconButton(onClick = { onAction(TargetAnalysisUiAction.ToggleTargetGrid) }) {
                Icon(
                    imageVector = Icons.Default.GridOn,
                    contentDescription = stringResource(R.string.toggle_grid_cd),
                    tint = if (showTargetGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }

            Box {
                IconButton(onClick = { overflowMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More Options"
                    )
                }
                DropdownMenu(
                    expanded = overflowMenuExpanded,
                    onDismissRequest = { overflowMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Session Notes") },
                        leadingIcon = {
                            Icon(Icons.Default.EditNote, contentDescription = null)
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            onAction(TargetAnalysisUiAction.ToggleMetadataDialog(true))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Reverse / Reset Calibration") },
                        leadingIcon = {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                        },
                        onClick = {
                            overflowMenuExpanded = false
                            onAction(TargetAnalysisUiAction.ResetCalibration)
                        }
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

/**
 * M3 Multi-Group Filter Chip Tab Selector Bar
 */
@Composable
private fun MultiGroupTabBar(
    groups: List<com.eli.testai.domain.model.ShotGroup>,
    activeGroupIndex: Int,
    onAction: (TargetAnalysisUiAction) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(groups) { index, group ->
            val isActive = index == activeGroupIndex
            FilterChip(
                selected = isActive,
                onClick = { onAction(TargetAnalysisUiAction.SelectGroup(index)) },
                label = {
                    val countText = if (group.impacts.isNotEmpty()) " (${group.impacts.size})" else ""
                    Text(
                        text = stringResource(R.string.label_group_name_format, group.name) + countText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.padding(end = 6.dp),
                shape = MaterialTheme.shapes.small,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(group.colorHex),
                    selectedLabelColor = Color.Black,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    labelColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
        item {
            OutlinedButton(
                onClick = { onAction(TargetAnalysisUiAction.AddGroup) },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.height(32.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Group", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 2.dp))
                Text(stringResource(R.string.label_add_group), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/**
 * M3 Analysis Mode Segmented Buttons Sub-Composable
 */
@Composable
private fun AnalysisModeSegmentedRow(
    currentMode: AnalysisMode,
    onModeSelected: (AnalysisMode) -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        SegmentedButton(
            selected = currentMode == AnalysisMode.CALIBRATE_SCALE,
            onClick = { onModeSelected(AnalysisMode.CALIBRATE_SCALE) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(stringResource(R.string.mode_calibrate), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }

        SegmentedButton(
            selected = currentMode == AnalysisMode.SET_AIM_POINT,
            onClick = { onModeSelected(AnalysisMode.SET_AIM_POINT) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(stringResource(R.string.mode_aim_point), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }

        SegmentedButton(
            selected = currentMode == AnalysisMode.MARK_IMPACTS,
            onClick = { onModeSelected(AnalysisMode.MARK_IMPACTS) },
            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.error,
                activeContentColor = MaterialTheme.colorScheme.onError,
                inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(stringResource(R.string.mode_mark_shots), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * M3 Ballistic Parameters Row Sub-Composable (Horizontally Scrollable)
 */
@Composable
private fun BallisticParametersRow(
    mode: AnalysisMode,
    calibration: TargetCalibration,
    onAction: (TargetAnalysisUiAction) -> Unit
) {
    var gunTypeMenuExpanded by remember { mutableStateOf(false) }
    var caliberMenuExpanded by remember { mutableStateOf(false) }
    var distanceMenuExpanded by remember { mutableStateOf(false) }
    var zeroDistanceMenuExpanded by remember { mutableStateOf(false) }
    var riserMenuExpanded by remember { mutableStateOf(false) }
    var turretMenuExpanded by remember { mutableStateOf(false) }
    var scaleLengthMenuExpanded by remember { mutableStateOf(false) }

    val presetDistances = listOf(10f, 25f, 50f, 100f, 200f, 300f, 500f)
    val presetZeroDistances = listOf(25f, 50f, 100f, 200f, 300f, 500f)
    val presetRiserHeights = listOf(1.5f, 2.0f, 2.5f, 2.9f, 3.2f)
    val presetScaleLengthsInches = listOf(0.5f, 1.0f, 2.0f, 3.0f, 4.0f)
    val presetScaleLengthsCm = listOf(1.0f, 2.0f, 2.5f, 5.0f, 10.0f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (mode) {
            AnalysisMode.CALIBRATE_SCALE -> {
                // Gun Type Selector (AR-15, Bolt Action, AK-47, etc.)
                Box {
                    OutlinedButton(
                        onClick = { gunTypeMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = calibration.gunType.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    DropdownMenu(
                        expanded = gunTypeMenuExpanded,
                        onDismissRequest = { gunTypeMenuExpanded = false }
                    ) {
                        com.eli.testai.domain.model.GunTypePreset.entries.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.displayName) },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.SelectGunType(preset))
                                    gunTypeMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Unit Toggle (IN / CM)
                OutlinedButton(
                    onClick = {
                        val nextUnit = if (calibration.unit == MeasurementUnit.INCHES) {
                            MeasurementUnit.CENTIMETERS
                        } else {
                            MeasurementUnit.INCHES
                        }
                        onAction(TargetAnalysisUiAction.SelectUnit(nextUnit))
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = if (calibration.unit == MeasurementUnit.INCHES) stringResource(R.string.unit_in) else stringResource(R.string.unit_cm),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Scale Length Selector
                Box {
                    OutlinedButton(
                        onClick = { scaleLengthMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        val scaleText = if (calibration.unit == MeasurementUnit.INCHES) {
                            stringResource(R.string.scale_inches_format, calibration.referenceLength)
                        } else {
                            stringResource(R.string.scale_cm_format, calibration.referenceLength)
                        }
                        Text(scaleText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    DropdownMenu(
                        expanded = scaleLengthMenuExpanded,
                        onDismissRequest = { scaleLengthMenuExpanded = false }
                    ) {
                        val currentPresets = if (calibration.unit == MeasurementUnit.INCHES) {
                            presetScaleLengthsInches
                        } else {
                            presetScaleLengthsCm
                        }
                        currentPresets.forEach { len ->
                            DropdownMenuItem(
                                text = {
                                    val itemText = if (calibration.unit == MeasurementUnit.INCHES) {
                                        stringResource(R.string.inches_format, len)
                                    } else {
                                        stringResource(R.string.cm_format, len)
                                    }
                                    Text(itemText)
                                },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.UpdateReferenceLength(len))
                                    scaleLengthMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            AnalysisMode.MARK_IMPACTS -> {
                // Riser Selector (Riser: Absent vs +0.5" etc.)
                Box {
                    OutlinedButton(
                        onClick = { riserMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        val riserText = if (calibration.isRiserAbsent) "Riser: Absent" else "Riser: +${calibration.riserHeightInches}\""
                        Text(
                            text = riserText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    DropdownMenu(
                        expanded = riserMenuExpanded,
                        onDismissRequest = { riserMenuExpanded = false }
                    ) {
                        val riserPresets = listOf(
                            0.00f to "Riser: Absent (0.0\")",
                            0.20f to "Absolute Cowitness (+0.20\")",
                            0.36f to "Lower 1/3 Cowitness (+0.36\")",
                            0.49f to "1.70\" Badger C1 (+0.49\")",
                            0.72f to "1.93\" Tall Mount (+0.72\")",
                            1.05f to "2.26\" Unity FAST (+1.05\")"
                        )
                        riserPresets.forEach { (h, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.UpdateRiserHeight(h))
                                    riserMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Caliber Selector
                Box {
                    OutlinedButton(
                        onClick = { caliberMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(calibration.caliber.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    DropdownMenu(
                        expanded = caliberMenuExpanded,
                        onDismissRequest = { caliberMenuExpanded = false }
                    ) {
                        CaliberPreset.entries.forEach { cal ->
                            DropdownMenuItem(
                                text = { Text(cal.displayName) },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.SelectCaliber(cal))
                                    caliberMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Turret Increment Selector (1/4 MOA, 0.1 MIL, etc.)
                Box {
                    OutlinedButton(
                        onClick = { turretMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(calibration.turretIncrement.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = turretMenuExpanded,
                        onDismissRequest = { turretMenuExpanded = false }
                    ) {
                        TurretIncrement.entries.forEach { inc ->
                            DropdownMenuItem(
                                text = { Text(inc.displayName) },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.SelectTurretIncrement(inc))
                                    turretMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            AnalysisMode.SET_AIM_POINT -> {
                // 1. Distance Unit Toggle (YDS / M)
                OutlinedButton(
                    onClick = {
                        val nextUnit = if (calibration.distanceUnit == com.eli.testai.domain.model.DistanceUnit.YARDS) {
                            com.eli.testai.domain.model.DistanceUnit.METERS
                        } else {
                            com.eli.testai.domain.model.DistanceUnit.YARDS
                        }
                        onAction(TargetAnalysisUiAction.SelectDistanceUnit(nextUnit))
                    },
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = calibration.distanceUnit.symbol,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 2. Target Distance Selector (Target: 25 M)
                Box {
                    OutlinedButton(
                        onClick = { distanceMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        val distLabel = "Target: ${calibration.distanceValue.toInt()} ${calibration.distanceUnit.symbol}"
                        Text(distLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = distanceMenuExpanded,
                        onDismissRequest = { distanceMenuExpanded = false }
                    ) {
                        presetDistances.forEach { dist ->
                            DropdownMenuItem(
                                text = { Text("Target @ ${dist.toInt()} ${calibration.distanceUnit.symbol}") },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.UpdateDistance(dist))
                                    distanceMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // 3. Desired Zero Distance Selector (Zero: 100 M)
                Box {
                    OutlinedButton(
                        onClick = { zeroDistanceMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        val zeroLabel = "Zero: ${calibration.zeroDistanceValue.toInt()} ${calibration.distanceUnit.symbol}"
                        Text(zeroLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = zeroDistanceMenuExpanded,
                        onDismissRequest = { zeroDistanceMenuExpanded = false }
                    ) {
                        presetZeroDistances.forEach { zeroDist ->
                            DropdownMenuItem(
                                text = { Text("Zero @ ${zeroDist.toInt()} ${calibration.distanceUnit.symbol}") },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.UpdateZeroDistance(zeroDist))
                                    zeroDistanceMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Contextual Instruction Banner Sub-Composable
 */
@Composable
private fun ModeInstructionBanner(mode: AnalysisMode) {
    val modeInstruction = when (mode) {
        AnalysisMode.CALIBRATE_SCALE -> stringResource(R.string.instruction_calibrate)
        AnalysisMode.MARK_IMPACTS -> stringResource(R.string.instruction_mark_impacts)
        AnalysisMode.SET_AIM_POINT -> stringResource(R.string.instruction_set_aim_point)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = modeInstruction,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * M3 Session Notes & Rifle Metadata Modal Bottom Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetadataEditDialog(
    initialMetadata: TargetMetadata,
    onSave: (TargetMetadata) -> Unit,
    onDismiss: () -> Unit
) {
    var rifle by remember { mutableStateOf(initialMetadata.rifleName) }
    var grain by remember { mutableStateOf(initialMetadata.bulletGrain) }
    var velocity by remember { mutableStateOf(initialMetadata.velocityFps) }
    var weather by remember { mutableStateOf(initialMetadata.weatherNotes) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.label_metadata),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = rifle,
                onValueChange = { rifle = it },
                label = { Text(stringResource(R.string.label_rifle_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = grain,
                onValueChange = { grain = it },
                label = { Text(stringResource(R.string.label_bullet_grain)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = velocity,
                onValueChange = { velocity = it },
                label = { Text(stringResource(R.string.label_velocity_fps)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = weather,
                onValueChange = { weather = it },
                label = { Text(stringResource(R.string.label_weather_notes)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        stringResource(R.string.btn_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onSave(
                            TargetMetadata(
                                rifleName = rifle,
                                bulletGrain = grain,
                                velocityFps = velocity,
                                weatherNotes = weather
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        stringResource(R.string.btn_save),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
