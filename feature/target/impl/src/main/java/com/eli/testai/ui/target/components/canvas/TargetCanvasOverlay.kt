package com.eli.testai.ui.target.components.canvas

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.toSize
import com.eli.testai.core.model.AimDotStyle
import com.eli.testai.core.model.BulletImpact
import com.eli.testai.core.model.CalibrationDotStyle
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.MoaDotStyle
import com.eli.testai.core.model.ShotDotStyle
import com.eli.testai.core.model.ShotGroup
import com.eli.testai.core.model.ShotGroupResult
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.ui.target.AnalysisMode
import com.eli.testai.ui.target.util.UiPerspectiveQuad
import kotlinx.coroutines.delay
import kotlin.math.hypot

@Composable
fun TargetCanvasOverlay(
    mode: AnalysisMode,
    calibration: TargetCalibration,
    groups: List<ShotGroup>,
    activeGroupIndex: Int,
    impacts: List<BulletImpact>,
    result: ShotGroupResult?,
    targetImageUri: String? = null,
    imageRotationDegrees: Float = 0f,
    showTargetGrid: Boolean = true,
    isScannerMode: Boolean = false,
    scannerQuad: UiPerspectiveQuad? = null,
    isMagicColorEnabled: Boolean = false,
    isQuadValid: Boolean = true,
    isScannerProcessing: Boolean = false,
    isImportingPhoto: Boolean = false,
    onImageLoadError: (String) -> Unit = {},
    onTap: (Offset) -> Unit,
    onDragP1: ((Offset) -> Unit)? = null,
    onDragP2: ((Offset) -> Unit)? = null,
    onDragImpact: ((index: Int, offset: Offset) -> Unit)? = null,
    onStartScannerEdit: (canvasWidth: Float, canvasHeight: Float, bitmapWidth: Int, bitmapHeight: Int) -> Unit = { _, _, _, _ -> },
    onUpdateScannerCorner: (cornerIndex: Int, offset: Offset) -> Unit = { _, _ -> },
    onToggleMagicColor: () -> Unit = {},
    onApproveScanner: (canvasWidth: Float, canvasHeight: Float) -> Unit = { _, _ -> },
    onDiscardScanner: () -> Unit = {},
    onToggleGrid: () -> Unit = {},
    onTakeCameraPhoto: () -> Unit = {},
    onPickGalleryPhoto: () -> Unit = {},
    onLaunchMlKitScanner: () -> Unit = {},
    onRotatePhoto: (canvasWidth: Float, canvasHeight: Float) -> Unit = { _, _ -> },
    onBack: () -> Unit = {},
    onToggleStatsCard: () -> Unit = {},
    onBottomProximityChanged: (Boolean) -> Unit = {},
    calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.PRECISION_RETICLE,
    calibrationDotColor: Color? = null,
    aimDotStyle: AimDotStyle = AimDotStyle.SCOPE_DIAMOND,
    aimDotColor: Color? = null,
    shotDotStyle: ShotDotStyle = ShotDotStyle.RING_WITH_DOT,
    shotDotColor: Color? = null,
    moaDotStyle: MoaDotStyle = MoaDotStyle.MPI_CROSSHAIR_RING,
    moaDotColor: Color? = null,
    showImpactNumbersOnCanvas: Boolean = true,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var activeTouchPos by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(targetImageUri, isScannerMode) {
        zoomScale = 1.0f
        panOffset = Offset.Zero
    }

    val isTouching = activeTouchPos != null
    var isDebouncedTouching by remember { mutableStateOf(false) }

    LaunchedEffect(isTouching) {
        if (isTouching) {
            isDebouncedTouching = true
        } else {
            delay(150L)
            isDebouncedTouching = false
        }
    }

    val density = LocalDensity.current.density
    val isTouchNearSidebar = remember(activeTouchPos, canvasSize, density) {
        activeTouchPos?.let { pos ->
            val rightEdge = canvasSize.width
            val thresholdPx = 160f * density
            (pos.x >= rightEdge - thresholdPx) && (pos.y <= thresholdPx)
        } ?: false
    }

    val isTouchNearBottom = remember(activeTouchPos, canvasSize, density) {
        activeTouchPos?.let { pos ->
            val bottomEdge = canvasSize.height
            val thresholdPx = 120f * density
            pos.y >= (bottomEdge - thresholdPx)
        } ?: false
    }

    val shouldHideSidebar = isTouching || isDebouncedTouching || isTouchNearSidebar
    val sidebarAlpha by animateFloatAsState(
        targetValue = if (shouldHideSidebar) 0f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "sidebarAlpha"
    )

    val shouldHideBottomOverlays = isTouching || isDebouncedTouching || isTouchNearBottom
    val bottomOverlayAlpha by animateFloatAsState(
        targetValue = if (shouldHideBottomOverlays) 0f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "bottomOverlayAlpha"
    )

    val currentOnBottomProximityChanged by rememberUpdatedState(onBottomProximityChanged)
    LaunchedEffect(shouldHideBottomOverlays) {
        currentOnBottomProximityChanged(shouldHideBottomOverlays)
    }

    val currentCalibration by rememberUpdatedState(calibration)
    val currentImpacts by rememberUpdatedState(impacts)
    val currentGroups by rememberUpdatedState(groups)
    val currentActiveGroupIndex by rememberUpdatedState(activeGroupIndex)
    val currentOnDragP1 by rememberUpdatedState(onDragP1)
    val currentOnDragP2 by rememberUpdatedState(onDragP2)
    val currentOnDragImpact by rememberUpdatedState(onDragImpact)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentScannerQuad by rememberUpdatedState(scannerQuad)
    val currentOnUpdateScannerCorner by rememberUpdatedState(onUpdateScannerCorner)
    val currentZoomScale by rememberUpdatedState(zoomScale)
    val currentPanOffset by rememberUpdatedState(panOffset)

    val bitmapState = rememberTargetBitmapState(
        targetImageUri = targetImageUri,
        imageRotationDegrees = imageRotationDegrees,
        isExternalProcessing = isScannerProcessing || isImportingPhoto
    )

    val currentOnImageLoadError by rememberUpdatedState(onImageLoadError)
    LaunchedEffect(bitmapState) {
        if (bitmapState is TargetBitmapState.Error) {
            currentOnImageLoadError(bitmapState.message)
        }
    }

    val bulletRadiusPixels = remember(currentCalibration) {
        val cal = currentCalibration
        val calP1 = cal.referenceP1
        val calP2 = cal.referenceP2
        if (calP1 != null && calP2 != null && cal.referenceLength > 0f) {
            val distPixels = hypot((calP2.x - calP1.x).toDouble(), (calP2.y - calP1.y).toDouble()).toFloat()
            val pixelsPerInch = if (cal.unit == MeasurementUnit.CENTIMETERS) {
                (distPixels / cal.referenceLength) * 2.54f
            } else {
                distPixels / cal.referenceLength
            }
            (cal.caliber.diameterInches * pixelsPerInch / 2f).coerceIn(4f, 60f)
        } else {
            14f
        }
    }

    var isLoupeOnLeft by remember { mutableStateOf(false) }

    val loupeRadius = 130f
    val loupeMargin = 24f
    val proximityThreshold = loupeRadius * 2.5f

    activeTouchPos?.let { pos ->
        if (canvasSize.width > 0f) {
            val topRightCenter = Offset(canvasSize.width - loupeRadius - loupeMargin, loupeRadius + loupeMargin)
            val topLeftCenter = Offset(loupeRadius + loupeMargin, loupeRadius + loupeMargin)

            if (!isLoupeOnLeft) {
                val distToRight = hypot((pos.x - topRightCenter.x).toDouble(), (pos.y - topRightCenter.y).toDouble()).toFloat()
                if (distToRight < proximityThreshold || (pos.x > canvasSize.width - proximityThreshold && pos.y < proximityThreshold)) {
                    isLoupeOnLeft = true
                }
            } else {
                val distToLeft = hypot((pos.x - topLeftCenter.x).toDouble(), (pos.y - topLeftCenter.y).toDouble()).toFloat()
                if (distToLeft < proximityThreshold || (pos.x < proximityThreshold && pos.y < proximityThreshold)) {
                    isLoupeOnLeft = false
                }
            }
        }
    }

    val targetLoupeX = if (isLoupeOnLeft) {
        loupeRadius + loupeMargin
    } else {
        (canvasSize.width - loupeRadius - loupeMargin).coerceAtLeast(loupeRadius + loupeMargin)
    }

    val animatedLoupeX by animateFloatAsState(
        targetValue = if (canvasSize.width > 0f) targetLoupeX else (loupeRadius + loupeMargin),
        animationSpec = androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
        label = "animatedLoupeX"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = bitmapState,
            animationSpec = tween(durationMillis = 180),
            label = "targetBitmapCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { state ->
            when (state) {
                is TargetBitmapState.Loading -> {
                    TargetCanvasLoadingOverlay()
                }
                is TargetBitmapState.Empty, is TargetBitmapState.Error -> {
                    if (!isScannerMode) {
                        TargetCanvasEmptyState(
                            onLaunchMlKitScanner = onLaunchMlKitScanner,
                            onPickGalleryPhoto = onPickGalleryPhoto,
                            onTakeCameraPhoto = onTakeCameraPhoto
                        )
                    }
                }
                is TargetBitmapState.Success -> {
                    val targetBitmap = state.bitmap
                    val gridTertiaryColor = MaterialTheme.colorScheme.tertiary
                    val calibrationAccentColor = MaterialTheme.colorScheme.primary
                    val secondaryAccentColor = MaterialTheme.colorScheme.secondary
                    val errorColor = MaterialTheme.colorScheme.error
                    val dot1Label = androidx.compose.ui.res.stringResource(com.eli.testai.core.common.R.string.cd_dot_1)
                    val dot2Label = androidx.compose.ui.res.stringResource(com.eli.testai.core.common.R.string.cd_dot_2)

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { canvasSize = it.toSize() }
                                .graphicsLayer(
                                    scaleX = zoomScale,
                                    scaleY = zoomScale,
                                    translationX = panOffset.x,
                                    translationY = panOffset.y
                                )
                                .pointerInput(isScannerMode, mode, targetBitmap) {
                                    detectTargetCanvasGestures(
                                        isScannerMode = isScannerMode,
                                        mode = mode,
                                        bitmapWidth = targetBitmap.width,
                                        bitmapHeight = targetBitmap.height,
                                        getCalibration = { currentCalibration },
                                        getImpacts = { currentImpacts },
                                        getGroups = { currentGroups },
                                        getActiveGroupIndex = { currentActiveGroupIndex },
                                        getScannerQuad = { currentScannerQuad },
                                        getZoomScale = { currentZoomScale },
                                        getPanOffset = { currentPanOffset },
                                        onZoomChange = { zoomScale = it },
                                        onPanChange = { panOffset = it },
                                        onActiveTouchPosChange = { activeTouchPos = it },
                                        onTap = { currentOnTap(it) },
                                        onDragP1 = currentOnDragP1,
                                        onDragP2 = currentOnDragP2,
                                        onDragImpact = currentOnDragImpact,
                                        onUpdateScannerCorner = { idx, offset -> currentOnUpdateScannerCorner(idx, offset) }
                                    )
                                }
                        ) {
                            drawTargetImage(targetBitmap)

                            drawPhysicalTargetGrid(
                                targetBitmap = targetBitmap,
                                calibration = calibration,
                                showTargetGrid = showTargetGrid,
                                gridTertiaryColor = gridTertiaryColor,
                                zoomScale = zoomScale
                            )

                            val isDraggingCanvas = isTouching || isDebouncedTouching

                            drawCalibrationOverlay(
                                mode = mode,
                                targetBitmap = targetBitmap,
                                calibration = calibration,
                                calibrationAccentColor = calibrationDotColor ?: calibrationAccentColor,
                                textMeasurer = textMeasurer,
                                dot1Label = dot1Label,
                                dot2Label = dot2Label,
                                calibrationDotStyle = calibrationDotStyle,
                                showImpactNumbers = showImpactNumbersOnCanvas,
                                isDragging = isDraggingCanvas,
                                zoomScale = zoomScale
                            )

                            drawShotGroupsOverlay(
                                targetBitmap = targetBitmap,
                                isScannerMode = isScannerMode,
                                groups = groups,
                                activeGroupIndex = activeGroupIndex,
                                calibration = calibration,
                                secondaryAccentColor = secondaryAccentColor,
                                textMeasurer = textMeasurer,
                                aimDotStyle = aimDotStyle,
                                shotDotStyle = shotDotStyle,
                                aimDotColorOverride = aimDotColor,
                                shotDotColorOverride = shotDotColor,
                                moaDotStyle = moaDotStyle,
                                moaDotColorOverride = moaDotColor,
                                showImpactNumbers = showImpactNumbersOnCanvas,
                                isDragging = isDraggingCanvas,
                                zoomScale = zoomScale
                            )

                            drawScannerQuadOverlay(
                                isScannerMode = isScannerMode,
                                scannerQuad = scannerQuad,
                                isQuadValid = isQuadValid,
                                gridTertiaryColor = gridTertiaryColor,
                                errorColor = errorColor
                            )
                        }

                        if (activeTouchPos != null) {
                            Canvas(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                drawTouchPreviewIndicator(
                                    activeTouchPos = activeTouchPos,
                                    targetBitmap = targetBitmap,
                                    isScannerMode = isScannerMode,
                                    mode = mode,
                                    calibration = calibration,
                                    groups = groups,
                                    activeGroupIndex = activeGroupIndex,
                                    calibrationAccentColor = calibrationDotColor ?: calibrationAccentColor,
                                    gridTertiaryColor = gridTertiaryColor,
                                    textMeasurer = textMeasurer,
                                    loupeCenterXOverride = animatedLoupeX,
                                    zoomScale = currentZoomScale,
                                    calibrationDotStyle = calibrationDotStyle,
                                    aimDotStyle = aimDotStyle,
                                    shotDotStyle = shotDotStyle,
                                    aimDotColorOverride = aimDotColor,
                                    shotDotColorOverride = shotDotColor,
                                    showImpactNumbers = showImpactNumbersOnCanvas
                                )
                            }
                        }

                        if (isScannerMode && bottomOverlayAlpha > 0.01f) {
                            TargetCanvasScannerControls(
                                isScannerProcessing = isScannerProcessing,
                                isQuadValid = isQuadValid,
                                onDiscardScanner = onDiscardScanner,
                                onApproveScanner = { onApproveScanner(canvasSize.width, canvasSize.height) },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .graphicsLayer { alpha = bottomOverlayAlpha }
                            )
                        }

                        if (!isScannerMode && sidebarAlpha > 0.01f) {
                            TargetCanvasActionSidebar(
                                mode = mode,
                                targetBitmap = targetBitmap,
                                zoomScale = zoomScale,
                                panOffset = panOffset,
                                onZoomIn = { zoomScale = (zoomScale + 0.5f).coerceAtMost(5.0f) },
                                onZoomOut = { zoomScale = (zoomScale - 0.5f).coerceAtLeast(1.0f) },
                                onRotatePhoto = { onRotatePhoto(canvasSize.width, canvasSize.height) },
                                onStartScannerEdit = { onStartScannerEdit(canvasSize.width, canvasSize.height, targetBitmap.width, targetBitmap.height) },
                                onResetZoom = {
                                    zoomScale = 1.0f
                                    panOffset = Offset.Zero
                                },
                                onBack = onBack,
                                onToggleStatsCard = onToggleStatsCard,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .graphicsLayer { alpha = sidebarAlpha }
                            )
                        }
                    }
                }
            }
        }
    }
}


