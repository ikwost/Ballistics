package com.eli.testai.ui.target

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.core.common.R
import com.eli.testai.core.model.TopBarAction
import com.eli.testai.ui.target.components.BallisticAnalysisModeSegmentedRow
import com.eli.testai.ui.target.components.BallisticParametersRow
import com.eli.testai.ui.target.components.ModeInstructionBanner
import com.eli.testai.ui.target.components.MultiGroupTabBar
import com.eli.testai.ui.target.components.TargetAnalysisTopBar
import com.eli.testai.ui.target.components.TargetGroupStatsCard
import com.eli.testai.ui.target.components.canvas.TargetCanvasOverlay
import com.eli.testai.ui.target.components.canvas.TargetCanvasStyling
import com.eli.testai.ui.target.util.rememberTargetImageLaunchers
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import kotlin.math.hypot

@Composable
fun TargetAnalysisRoute(
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    visibleTopBarActions: List<TopBarAction> = TopBarAction.entries,
    hideInlineMetricButtons: Boolean = false,
    onNavigateToFavorites: (() -> Unit)? = null,
    onNavigateToAddProfile: (() -> Unit)? = null,
    onNavigateToBallisticTable: (() -> Unit)? = null,
    viewModel: TargetAnalysisViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val hasSavedProfiles = (uiState as? TargetAnalysisUiState.Success)?.hasSavedProfiles ?: false

    TargetAnalysisScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        visibleTopBarActions = visibleTopBarActions,
        hideInlineMetricButtons = hideInlineMetricButtons,
        onAction = viewModel::onAction,
        onOpenDrawer = onOpenDrawer,
        onNavigateToFavorites = {
            if (hasSavedProfiles) {
                onNavigateToFavorites?.invoke()
            } else {
                onNavigateToAddProfile?.invoke()
            }
        },
        onNavigateToBallisticTable = onNavigateToBallisticTable,
        modifier = modifier
    )
}

/**
 * Top-Level Screen Orchestrator consuming sealed TargetAnalysisUiState
 */
@Composable
fun TargetAnalysisScreen(
    uiState: TargetAnalysisUiState,
    onAction: (TargetAnalysisUiAction) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    visibleTopBarActions: List<TopBarAction> = TopBarAction.entries,
    hideInlineMetricButtons: Boolean = false,
    onNavigateToFavorites: (() -> Unit)? = null,
    onNavigateToBallisticTable: (() -> Unit)? = null
) {
    when (uiState) {
        is TargetAnalysisUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is TargetAnalysisUiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = uiState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        is TargetAnalysisUiState.Success -> {
            TargetAnalysisSuccessContent(
                successState = uiState,
                snackbarHostState = snackbarHostState,
                visibleTopBarActions = visibleTopBarActions,
                hideInlineMetricButtons = hideInlineMetricButtons,
                onAction = onAction,
                onOpenDrawer = onOpenDrawer,
                onNavigateToFavorites = onNavigateToFavorites,
                onNavigateToBallisticTable = onNavigateToBallisticTable,
                modifier = modifier
            )
        }
    }
}


@Composable
private fun TargetAnalysisSuccessContent(
    successState: TargetAnalysisUiState.Success,
    snackbarHostState: SnackbarHostState,
    visibleTopBarActions: List<TopBarAction>,
    hideInlineMetricButtons: Boolean,
    onAction: (TargetAnalysisUiAction) -> Unit,
    onOpenDrawer: () -> Unit,
    onNavigateToFavorites: (() -> Unit)? = null,
    onNavigateToBallisticTable: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val msgSelectPhotoFirst = stringResource(R.string.msg_select_photo_first)
    val context = LocalContext.current

    val launcherHolder = rememberTargetImageLaunchers(
        onAction = onAction,
        snackbarHostState = snackbarHostState
    )

    // Intercept system Back gesture when document scanner editor is active to discard crop mode without exiting app
    BackHandler(enabled = successState.isScannerMode) {
        onAction(TargetAnalysisUiAction.DiscardScanner)
    }

    if (successState.userMessages.isNotEmpty()) {
        val message = successState.userMessages.first()
        
        val text = message.message ?: message.messageResId?.let { res ->
            if (message.formatArgs.isNotEmpty()) {
                context.getString(res, *message.formatArgs.toTypedArray())
            } else {
                context.getString(res)
            }
        } ?: "Unknown error"

        LaunchedEffect(message, snackbarHostState) {
            snackbarHostState.showSnackbar(text)
            onAction(TargetAnalysisUiAction.MessageConsumed(message.id))
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TargetAnalysisTopBar(
                targetImageUri = successState.targetImageUri,
                showTargetGrid = successState.showTargetGrid,
                showGroupRow = successState.showGroupRow,
                visibleTopBarActions = visibleTopBarActions,
                onOpenDrawer = onOpenDrawer,
                onTakeCameraPhoto = launcherHolder.onTakeCameraPhoto,
                onPickGalleryPhoto = launcherHolder.onPickGalleryPhoto,
                onLaunchMlKitScanner = launcherHolder.onLaunchMlKitScanner,
                onAction = onAction,
                onNavigateToBallisticTable = onNavigateToBallisticTable,
                onNavigateToFavorites = onNavigateToFavorites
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
            BallisticAnalysisModeSegmentedRow(
                currentMode = successState.mode,
                onModeSelected = { newMode ->
                    onAction(TargetAnalysisUiAction.SetMode(newMode))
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
                hideInlineMetricButtons = hideInlineMetricButtons,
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
                var isBottomProximityActive by remember { mutableStateOf(false) }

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
                    isImportingPhoto = launcherHolder.isImportingPhoto,
                    onImageLoadError = { errorMsg ->
                        scope.launch {
                            snackbarHostState.showSnackbar(errorMsg)
                        }
                    },
                    onStartScannerEdit = { w, h, bw, bh -> onAction(TargetAnalysisUiAction.StartScannerEdit(w, h, bw, bh)) },
                    onUpdateScannerCorner = { idx, offset -> onAction(TargetAnalysisUiAction.UpdateScannerCorner(idx, com.eli.testai.core.model.PointF(offset.x, offset.y))) },
                    onToggleMagicColor = { onAction(TargetAnalysisUiAction.ToggleMagicColor) },
                    onApproveScanner = { w, h ->
                        onAction(TargetAnalysisUiAction.ApproveScanner(w, h))
                    },
                    onDiscardScanner = { onAction(TargetAnalysisUiAction.DiscardScanner) },
                    onToggleGrid = { onAction(TargetAnalysisUiAction.ToggleTargetGrid) },
                    onTakeCameraPhoto = launcherHolder.onTakeCameraPhoto,
                    onPickGalleryPhoto = launcherHolder.onPickGalleryPhoto,
                    onLaunchMlKitScanner = launcherHolder.onLaunchMlKitScanner,
                    onRotatePhoto = { w, h -> onAction(TargetAnalysisUiAction.RotateTargetImage(w, h)) },
                    onBack = { onAction(TargetAnalysisUiAction.UndoImpact) },
                    onToggleStatsCard = { onAction(TargetAnalysisUiAction.ToggleStatsCard) },
                    onBottomProximityChanged = { isBottomProximityActive = it },
                    styling = TargetCanvasStyling(
                        calibrationDotStyle = successState.calibrationDotStyle,
                        calibrationDotColor = Color(successState.calibrationDotColor.hex),
                        aimDotStyle = successState.aimDotStyle,
                        aimDotColor = Color(successState.aimDotColor.hex),
                        shotDotStyle = successState.shotDotStyle,
                        shotDotColor = Color(successState.shotDotColor.hex),
                        moaDotStyle = successState.moaDotStyle,
                        moaDotColor = Color(successState.moaDotColor.hex),
                        showImpactNumbersOnCanvas = successState.showImpactNumbersOnCanvas
                    ),

                    onDragP1 = { offset ->
                        if (successState.targetImageUri != null) {
                            onAction(TargetAnalysisUiAction.SetReferenceP1(com.eli.testai.core.model.PointF(offset.x, offset.y)))
                        }
                    },
                    onDragP2 = { offset ->
                        if (successState.targetImageUri != null) {
                            onAction(TargetAnalysisUiAction.SetReferenceP2(com.eli.testai.core.model.PointF(offset.x, offset.y)))
                        }
                    },
                    onDragImpact = { idx, offset ->
                        if (successState.targetImageUri != null) {
                            onAction(TargetAnalysisUiAction.UpdateImpactOffset(idx, com.eli.testai.core.model.PointF(offset.x, offset.y)))
                        }
                    },
                    onTap = { offset ->
                        if (!successState.isScannerMode) {
                            if (successState.targetImageUri == null) {
                                if (snackbarHostState.currentSnackbarData == null) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(msgSelectPhotoFirst)
                                    }
                                }
                            } else {
                                val point = com.eli.testai.core.model.PointF(offset.x, offset.y)
                                when (successState.mode) {
                                    AnalysisMode.CALIBRATE_SCALE -> {
                                        val p1 = successState.calibration.referenceP1
                                        val p2 = successState.calibration.referenceP2
                                        if (p1 == null) {
                                            onAction(TargetAnalysisUiAction.SetReferenceP1(point))
                                        } else if (p2 == null) {
                                            onAction(TargetAnalysisUiAction.SetReferenceP2(point))
                                        } else if (successState.zoomScale <= 1.05f) {
                                            val distP1 = hypot((offset.x - p1.x).toDouble(), (offset.y - p1.y).toDouble())
                                            val distP2 = hypot((offset.x - p2.x).toDouble(), (offset.y - p2.y).toDouble())
                                            if (distP1 <= distP2) {
                                                onAction(TargetAnalysisUiAction.SetReferenceP1(point))
                                            } else {
                                                onAction(TargetAnalysisUiAction.SetReferenceP2(point))
                                            }
                                        }
                                    }
                                    AnalysisMode.MARK_IMPACTS -> {
                                        onAction(TargetAnalysisUiAction.AddImpact(point))
                                    }
                                    AnalysisMode.SET_AIM_POINT -> {
                                        if (successState.activeGroup?.aimPoint == null || successState.zoomScale <= 1.05f) {
                                            onAction(TargetAnalysisUiAction.SetAimPoint(point))
                                        }
                                    }
                                }
                            }
                        }
                    }
                )

                val hasShots = (successState.impacts.isNotEmpty())
                androidx.compose.animation.AnimatedVisibility(
                    visible = successState.showStatsCard && successState.mode == AnalysisMode.MARK_IMPACTS && hasShots && !isBottomProximityActive,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    TargetGroupStatsCard(
                        calibration = successState.calibration,
                        activeGroup = successState.activeGroup,
                        result = successState.result
                    )
                }
            }
        }
    }
}


