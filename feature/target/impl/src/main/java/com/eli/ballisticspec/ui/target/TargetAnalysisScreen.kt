package com.eli.ballisticspec.ui.target

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSnackbarHost
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.ui.ObserveUserMessages
import com.eli.ballisticspec.ui.target.components.BallisticAnalysisModeSegmentedRow
import com.eli.ballisticspec.ui.target.components.BallisticParametersRow
import com.eli.ballisticspec.ui.target.components.ModeInstructionBanner
import com.eli.ballisticspec.ui.target.components.MultiGroupTabBar
import com.eli.ballisticspec.ui.target.components.TargetAnalysisTopBar
import com.eli.ballisticspec.ui.target.components.TargetGroupStatsCard
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasCallbacks
import com.eli.ballisticspec.ui.target.components.canvas.TargetBitmapState
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasOverlay
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasScannerState
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasState
import com.eli.ballisticspec.ui.target.util.rememberTargetImageLaunchers
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun TargetAnalysisRoute(
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToFavorites: (() -> Unit)? = null,
    onNavigateToAddProfile: (() -> Unit)? = null,
    onNavigateToBallisticTable: (() -> Unit)? = null,
    onNavigateToShotTimer: (() -> Unit)? = null,
    viewModel: TargetAnalysisViewModel = metroViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val onAction = viewModel::onAction
    val snackbarHostState = remember { SnackbarHostState() }
    val successState = uiState as? TargetAnalysisUiState.Success
    val hasSavedProfiles = successState?.hasSavedProfiles ?: false

    val launcherHolder = if (successState != null) {
        val launchers = rememberTargetImageLaunchers(
            onAction = onAction,
            snackbarHostState = snackbarHostState
        )

        // Intercept system Back gesture when document scanner editor is active to discard crop mode without exiting app
        BackHandler(enabled = successState.isScannerMode) {
            onAction(TargetAnalysisUiAction.DiscardScanner)
        }

        ObserveUserMessages(
            messages = successState.userMessages,
            snackbarHostState = snackbarHostState,
            onMessageConsumed = { onAction(TargetAnalysisUiAction.MessageConsumed(it)) }
        )

        launchers
    } else null

    TargetAnalysisScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        visibleTopBarActions = successState?.visibleTopBarActions ?: TopBarAction.entries,
        hideInlineMetricButtons = successState?.hideInlineMetricButtons ?: true,
        onAction = onAction,
        onOpenDrawer = onOpenDrawer,
        onNavigateToFavorites = {
            if (hasSavedProfiles) {
                onNavigateToFavorites?.invoke()
            } else {
                onNavigateToAddProfile?.invoke()
            }
        },
        onNavigateToBallisticTable = onNavigateToBallisticTable,
        onNavigateToShotTimer = onNavigateToShotTimer,
        modifier = modifier,
        onPickGalleryPhoto = launcherHolder?.onPickGalleryPhoto ?: {},
        onTakeCameraPhoto = launcherHolder?.onTakeCameraPhoto ?: {},
        onLaunchMlKitScanner = launcherHolder?.onLaunchMlKitScanner ?: {},
        isImportingPhoto = launcherHolder?.isImportingPhoto ?: false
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
    onNavigateToBallisticTable: (() -> Unit)? = null,
    onNavigateToShotTimer: (() -> Unit)? = null,
    onPickGalleryPhoto: () -> Unit = {},
    onTakeCameraPhoto: () -> Unit = {},
    onLaunchMlKitScanner: () -> Unit = {},
    isImportingPhoto: Boolean = false,
    predecodedBitmapState: TargetBitmapState? = null
) {
    BallisticBackground {
        when (uiState) {
            is TargetAnalysisUiState.Loading -> {
                Box(
                    modifier = modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is TargetAnalysisUiState.Error -> {
                Box(
                    modifier = modifier
                        .fillMaxSize()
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
                    onNavigateToShotTimer = onNavigateToShotTimer,
                    modifier = modifier,
                    onPickGalleryPhoto = onPickGalleryPhoto,
                    onTakeCameraPhoto = onTakeCameraPhoto,
                    onLaunchMlKitScanner = onLaunchMlKitScanner,
                    isImportingPhoto = isImportingPhoto,
                    predecodedBitmapState = predecodedBitmapState
                )
            }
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
    modifier: Modifier = Modifier,
    onNavigateToFavorites: (() -> Unit)? = null,
    onNavigateToBallisticTable: (() -> Unit)? = null,
    onNavigateToShotTimer: (() -> Unit)? = null,
    onPickGalleryPhoto: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onLaunchMlKitScanner: () -> Unit,
    isImportingPhoto: Boolean,
    predecodedBitmapState: TargetBitmapState?
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TargetAnalysisTopBar(
                targetImageUri = successState.targetImageUri,
                showTargetGrid = successState.showTargetGrid,
                showGroupRow = successState.showGroupRow,
                visibleTopBarActions = visibleTopBarActions,
                onOpenDrawer = onOpenDrawer,
                onTakeCameraPhoto = onTakeCameraPhoto,
                onPickGalleryPhoto = onPickGalleryPhoto,
                onLaunchMlKitScanner = onLaunchMlKitScanner,
                onAction = onAction,
                onNavigateToBallisticTable = onNavigateToBallisticTable,
                onNavigateToFavorites = onNavigateToFavorites,
                onNavigateToShotTimer = onNavigateToShotTimer
            )
        },

        snackbarHost = { BallisticSnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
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
            ) {
                var isBottomProximityActive by remember { mutableStateOf(false) }

                val canvasState = remember(successState) {
                    TargetCanvasState(
                        mode = successState.mode,
                        calibration = successState.calibration,
                        groups = successState.groups,
                        activeGroupIndex = successState.activeGroupIndex,
                        impacts = successState.impacts,
                        result = successState.result,
                        targetImageUri = successState.targetImageUri,
                        imageRotationDegrees = successState.imageRotationDegrees,
                        showTargetGrid = successState.showTargetGrid,
                        styling = successState.styling
                    )
                }

                val scannerState = remember(successState, isImportingPhoto) {
                    TargetCanvasScannerState(
                        isScannerMode = successState.isScannerMode,
                        scannerQuad = successState.scannerQuad,
                        isMagicColorEnabled = successState.isMagicColorEnabled,
                        isQuadValid = successState.isQuadValid,
                        isScannerProcessing = successState.isScannerProcessing,
                        isImportingPhoto = isImportingPhoto
                    )
                }

                val callbacks = remember(onAction, onPickGalleryPhoto, onTakeCameraPhoto, onLaunchMlKitScanner, isImportingPhoto) {
                    TargetCanvasCallbacks(
                        onImageLoadError = { onAction(TargetAnalysisUiAction.ImageLoadFailed(it)) },
                        onAspectRatioMeasured = { onAction(TargetAnalysisUiAction.SetImageAspectRatio(it)) },
                        onTap = { offset -> onAction(TargetAnalysisUiAction.CanvasTap(PointF(offset.x, offset.y))) },
                        onDragP1 = { offset -> onAction(TargetAnalysisUiAction.SetReferenceP1(PointF(offset.x, offset.y))) },
                        onDragP2 = { offset -> onAction(TargetAnalysisUiAction.SetReferenceP2(PointF(offset.x, offset.y))) },
                        onDragImpact = { idx, offset -> onAction(TargetAnalysisUiAction.UpdateImpactOffset(idx, PointF(offset.x, offset.y))) },
                        onDragAimPoint = { offset -> onAction(TargetAnalysisUiAction.SetAimPoint(PointF(offset.x, offset.y))) },
                        onStartScannerEdit = { w, h, bw, bh -> onAction(TargetAnalysisUiAction.StartScannerEdit(w, h, bw, bh)) },
                        onUpdateScannerCorner = { idx, offset -> onAction(TargetAnalysisUiAction.UpdateScannerCorner(idx, PointF(offset.x, offset.y))) },
                        onToggleMagicColor = { onAction(TargetAnalysisUiAction.ToggleMagicColor) },
                        onApproveScanner = { w, h -> onAction(TargetAnalysisUiAction.ApproveScanner(w, h)) },
                        onDiscardScanner = { onAction(TargetAnalysisUiAction.DiscardScanner) },
                        onToggleGrid = { onAction(TargetAnalysisUiAction.ToggleTargetGrid) },
                        onTakeCameraPhoto = onTakeCameraPhoto,
                        onPickGalleryPhoto = onPickGalleryPhoto,
                        onLaunchMlKitScanner = onLaunchMlKitScanner,
                        onRotatePhoto = { w, h -> onAction(TargetAnalysisUiAction.RotateTargetImage(w, h)) },
                        onBack = { onAction(TargetAnalysisUiAction.UndoImpact) },
                        onToggleStatsCard = { onAction(TargetAnalysisUiAction.ToggleStatsCard) },
                        onBottomProximityChanged = { isBottomProximityActive = it }
                    )
                }

                TargetCanvasOverlay(
                    state = canvasState,
                    scannerState = scannerState,
                    callbacks = callbacks,
                    predecodedBitmapState = predecodedBitmapState
                )

                val hasShots = successState.impacts.isNotEmpty()
                this@Column.AnimatedVisibility(
                    visible = successState.showStatsCard && successState.mode == AnalysisMode.MARK_IMPACTS && hasShots && !isBottomProximityActive,
                    enter = expandVertically(
                        animationSpec = BallisticMotion.fastSpatialSpring(),
                        expandFrom = Alignment.Bottom
                    ) + fadeIn(
                        animationSpec = BallisticMotion.fastEffectsSpring()
                    ),
                    exit = shrinkVertically(
                        animationSpec = spring(
                            stiffness = Spring.StiffnessMedium,
                            dampingRatio = Spring.DampingRatioNoBouncy
                        ),
                        shrinkTowards = Alignment.Bottom
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 100)
                    ),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    TargetGroupStatsCard(
                        calibration = successState.calibration,
                        activeGroup = successState.activeGroup,
                        result = successState.result,
                        showGroupRow = successState.showGroupRow,
                        onSelectTurretIncrement = { onAction(TargetAnalysisUiAction.SelectTurretIncrement(it)) }
                    )
                }
            }
        }
    }
}

@Preview(name = "Target Analysis Screen - Light", showBackground = true)
@Preview(name = "Target Analysis Screen - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TargetAnalysisScreenPreview() {
    BallisticSpecTheme {
        TargetAnalysisScreen(
            uiState = TargetAnalysisUiState.Success(),
            onAction = {},
            onOpenDrawer = {}
        )
    }
}
