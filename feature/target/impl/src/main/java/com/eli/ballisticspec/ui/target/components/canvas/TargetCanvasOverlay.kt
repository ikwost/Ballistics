package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.toSize
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.ui.target.util.UiPerspectiveQuad
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import kotlin.math.hypot
import androidx.compose.ui.platform.LocalConfiguration

internal val TargetCanvasZoomKey = SemanticsPropertyKey<Float>("TargetCanvasZoom")
internal val TargetCanvasPanXKey = SemanticsPropertyKey<Float>("TargetCanvasPanX")
internal val TargetCanvasPanYKey = SemanticsPropertyKey<Float>("TargetCanvasPanY")
internal val TargetCanvasWidthKey = SemanticsPropertyKey<Float>("TargetCanvasWidth")
internal val TargetCanvasHeightKey = SemanticsPropertyKey<Float>("TargetCanvasHeight")

@Immutable
data class TargetCanvasState(
    val mode: AnalysisMode = AnalysisMode.CALIBRATE_SCALE,
    val calibration: TargetCalibration,
    val groups: ImmutableList<ShotGroup>,
    val activeGroupIndex: Int,
    val impacts: ImmutableList<BulletImpact>,
    val result: ShotGroupResult?,
    val targetImageUri: String? = null,
    val imageRotationDegrees: Float = 0f,
    val showTargetGrid: Boolean = true,
    val styling: TargetCanvasStyling = TargetCanvasStyling()
)

@Immutable
data class TargetCanvasScannerState(
    val isScannerMode: Boolean = false,
    val scannerQuad: UiPerspectiveQuad? = null,
    val isMagicColorEnabled: Boolean = false,
    val isQuadValid: Boolean = true,
    val isScannerProcessing: Boolean = false,
    val isImportingPhoto: Boolean = false
)

@Immutable
data class TargetCanvasCallbacks(
    val onImageLoadError: (String) -> Unit = {},
    val onAspectRatioMeasured: (Float) -> Unit = {},
    val onTap: (Offset) -> Unit = {},
    val onDragP1: ((Offset) -> Unit)? = null,
    val onDragP2: ((Offset) -> Unit)? = null,
    val onDragImpact: ((index: Int, offset: Offset) -> Unit)? = null,
    val onDragAimPoint: ((Offset) -> Unit)? = null,
    val onStartScannerEdit: (canvasWidth: Float, canvasHeight: Float, bitmapWidth: Int, bitmapHeight: Int) -> Unit = { _, _, _, _ -> },
    val onUpdateScannerCorner: (cornerIndex: Int, offset: Offset) -> Unit = { _, _ -> },
    val onToggleMagicColor: () -> Unit = {},
    val onApproveScanner: (canvasWidth: Float, canvasHeight: Float) -> Unit = { _, _ -> },
    val onDiscardScanner: () -> Unit = {},
    val onToggleGrid: () -> Unit = {},
    val onTakeCameraPhoto: () -> Unit = {},
    val onPickGalleryPhoto: () -> Unit = {},
    val onLaunchMlKitScanner: () -> Unit = {},
    val onRotatePhoto: (canvasWidth: Float, canvasHeight: Float) -> Unit = { _, _ -> },
    val onBack: () -> Unit = {},
    val onToggleStatsCard: () -> Unit = {},
    val onBottomProximityChanged: (Boolean) -> Unit = {}
)

@Composable
fun TargetCanvasOverlay(
    state: TargetCanvasState,
    scannerState: TargetCanvasScannerState,
    callbacks: TargetCanvasCallbacks,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()

    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    var activeTouchPos by remember { mutableStateOf<Offset?>(null) }

    fun updateCanvasZoom(newZoom: Float) {
        zoomScale = newZoom
        panOffset = clampTargetCanvasPan(panOffset, canvasSize, newZoom)
    }

    LaunchedEffect(state.targetImageUri, scannerState.isScannerMode) {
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
    val sidebarMarginPx = 64f * density

    val isTouchNearSidebar = remember(activeTouchPos, canvasSize) {
        activeTouchPos?.let { pos ->
            pos.x <= sidebarMarginPx || pos.x >= (canvasSize.width - sidebarMarginPx)
        } ?: false
    }

    val isTouchNearBottom = remember(activeTouchPos, canvasSize) {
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

    val currentOnBottomProximityChanged by rememberUpdatedState(callbacks.onBottomProximityChanged)
    LaunchedEffect(shouldHideBottomOverlays) {
        currentOnBottomProximityChanged(shouldHideBottomOverlays)
    }

    val currentCalibration by rememberUpdatedState(state.calibration)
    val currentImpacts by rememberUpdatedState(state.impacts)
    val currentGroups by rememberUpdatedState(state.groups)
    val currentActiveGroupIndex by rememberUpdatedState(state.activeGroupIndex)
    val currentOnDragP1 by rememberUpdatedState(callbacks.onDragP1)
    val currentOnDragP2 by rememberUpdatedState(callbacks.onDragP2)
    val currentOnDragImpact by rememberUpdatedState(callbacks.onDragImpact)
    val currentOnDragAimPoint by rememberUpdatedState(callbacks.onDragAimPoint)
    val currentOnTap by rememberUpdatedState(callbacks.onTap)
    val currentScannerQuad by rememberUpdatedState(scannerState.scannerQuad)
    val currentOnUpdateScannerCorner by rememberUpdatedState(callbacks.onUpdateScannerCorner)
    val currentZoomScale by rememberUpdatedState(zoomScale)
    val currentPanOffset by rememberUpdatedState(panOffset)

    val bitmapState = rememberTargetBitmapState(
        targetImageUri = state.targetImageUri,
        imageRotationDegrees = state.imageRotationDegrees,
        isExternalProcessing = scannerState.isScannerProcessing || scannerState.isImportingPhoto
    )

    val currentOnImageLoadError by rememberUpdatedState(callbacks.onImageLoadError)
    val currentOnAspectRatioMeasured by rememberUpdatedState(callbacks.onAspectRatioMeasured)
    LaunchedEffect(bitmapState) {
        when (bitmapState) {
            is TargetBitmapState.Success -> {
                val bm = bitmapState.bitmap
                if (bm.height > 0) {
                    currentOnAspectRatioMeasured(bm.width.toFloat() / bm.height.toFloat())
                }
            }
            is TargetBitmapState.Error -> {
                currentOnImageLoadError(bitmapState.message)
            }
            else -> {}
        }
    }

    val bulletRadiusPixels = remember(currentCalibration) {
        val cal = currentCalibration
        val calP1 = cal.referenceP1
        val calP2 = cal.referenceP2
        if (calP1 != null && calP2 != null && cal.referenceLength > 0f) {
            val distPixels = hypot((calP2.x - calP1.x).toDouble(), (calP2.y - calP1.y).toDouble()).toFloat()
            if (distPixels > 0.001f && !distPixels.isNaN() && !distPixels.isInfinite()) {
                val pixelsPerInch = if (cal.unit == MeasurementUnit.CENTIMETERS) {
                    (distPixels / cal.referenceLength) * 2.54f
                } else {
                    distPixels / cal.referenceLength
                }
                (cal.caliber.diameterInches * pixelsPerInch / 2f).coerceIn(4f, 60f)
            } else {
                14f
            }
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
            .testTag("target-canvas-transform-state")
            .semantics {
                this[TargetCanvasZoomKey] = zoomScale
                this[TargetCanvasPanXKey] = panOffset.x
                this[TargetCanvasPanYKey] = panOffset.y
                this[TargetCanvasWidthKey] = canvasSize.width
                this[TargetCanvasHeightKey] = canvasSize.height
            }
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = bitmapState,
            animationSpec = tween(durationMillis = 180),
            label = "targetBitmapCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { bState ->
            when (bState) {
                is TargetBitmapState.Loading -> {
                    TargetCanvasLoadingOverlay()
                }
                is TargetBitmapState.Empty, is TargetBitmapState.Error -> {
                    if (!scannerState.isScannerMode) {
                        TargetCanvasEmptyState(
                            onLaunchMlKitScanner = callbacks.onLaunchMlKitScanner,
                            onPickGalleryPhoto = callbacks.onPickGalleryPhoto,
                            onTakeCameraPhoto = callbacks.onTakeCameraPhoto
                        )
                    }
                }
                is TargetBitmapState.Success -> {
                    val targetBitmap = bState.bitmap
                    val gridTertiaryColor = MaterialTheme.colorScheme.tertiary
                    val calibrationAccentColor = MaterialTheme.colorScheme.primary
                    val secondaryAccentColor = MaterialTheme.colorScheme.secondary
                    val errorColor = MaterialTheme.colorScheme.error
                    // Capture current localized templates; format only when the drawer paints a badge.
                    val badgeLocale = LocalConfiguration.current.locales[0]
                    val poaTemplate = androidx.compose.ui.res.stringResource(com.eli.ballisticspec.core.common.R.string.poa_group_format)
                    val esTemplate = androidx.compose.ui.res.stringResource(com.eli.ballisticspec.core.common.R.string.es_group_format)
                    val groupBadgeLabels = state.groups.map { group ->
                        ShotGroupBadgeLabels(
                            pointOfAim = { String.format(badgeLocale, poaTemplate, group.name) },
                            extremeSpread = { roundedMoa -> String.format(badgeLocale, esTemplate, group.name, roundedMoa) }
                        )
                    }
                    val dot1Label = androidx.compose.ui.res.stringResource(com.eli.ballisticspec.core.common.R.string.cd_dot_1)
                    val dot2Label = androidx.compose.ui.res.stringResource(com.eli.ballisticspec.core.common.R.string.cd_dot_2)

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged {
                                    canvasSize = it.toSize()
                                    panOffset = clampTargetCanvasPan(panOffset, canvasSize, zoomScale)
                                }
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                }
                                .pointerInput(scannerState.isScannerMode, state.mode, targetBitmap) {
                                    detectTargetCanvasGestures(
                                        isScannerMode = scannerState.isScannerMode,
                                        mode = state.mode,
                                        bitmapWidth = targetBitmap.width,
                                        bitmapHeight = targetBitmap.height,
                                        getCalibration = { currentCalibration },
                                        getImpacts = { currentImpacts },
                                        getGroups = { currentGroups },
                                        getActiveGroupIndex = { currentActiveGroupIndex },
                                        getScannerQuad = { currentScannerQuad },
                                        getZoomScale = { currentZoomScale },
                                        getPanOffset = { currentPanOffset },
                                        onZoomChange = { updateCanvasZoom(it) },
                                        onPanChange = { panOffset = clampTargetCanvasPan(it, canvasSize, zoomScale) },
                                        onActiveTouchPosChange = { activeTouchPos = it },
                                        onTap = {
                                            if (state.styling.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            currentOnTap(it)
                                        },
                                        onDragP1 = {
                                            if (state.styling.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                            }
                                            currentOnDragP1?.invoke(it)
                                        },
                                        onDragP2 = {
                                            if (state.styling.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                            }
                                            currentOnDragP2?.invoke(it)
                                        },
                                        onDragImpact = { idx, offset ->
                                            if (state.styling.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                            }
                                            currentOnDragImpact?.invoke(idx, offset)
                                        },
                                        onDragAimPoint = {
                                            if (state.styling.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                            }
                                            currentOnDragAimPoint?.invoke(it)
                                        },
                                        onUpdateScannerCorner = { idx, offset -> currentOnUpdateScannerCorner(idx, offset) }
                                    )
                                }
                        ) {
                            drawTargetImage(targetBitmap)

                            drawPhysicalTargetGrid(
                                targetBitmap = targetBitmap,
                                calibration = state.calibration,
                                showTargetGrid = state.showTargetGrid,
                                gridTertiaryColor = gridTertiaryColor,
                                zoomScale = zoomScale
                            )

                            val isDraggingCanvas = isTouching || isDebouncedTouching

                            val customCalColor = state.styling.calibrationDotColorHex?.let { Color(it) }
                            val customAimColor = state.styling.aimDotColorHex?.let { Color(it) }
                            val customShotColor = state.styling.shotDotColorHex?.let { Color(it) }
                            val customMoaColor = state.styling.moaDotColorHex?.let { Color(it) }

                            drawCalibrationOverlay(
                                mode = state.mode,
                                targetBitmap = targetBitmap,
                                calibration = state.calibration,
                                calibrationAccentColor = customCalColor ?: calibrationAccentColor,
                                textMeasurer = textMeasurer,
                                dot1Label = dot1Label,
                                dot2Label = dot2Label,
                                calibrationDotStyle = state.styling.calibrationDotStyle,
                                showImpactNumbers = state.styling.showImpactNumbersOnCanvas,
                                isDragging = isDraggingCanvas,
                                zoomScale = zoomScale
                            )

                            drawShotGroupsOverlay(
                                targetBitmap = targetBitmap,
                                isScannerMode = scannerState.isScannerMode,
                                groups = state.groups,
                                groupBadgeLabels = groupBadgeLabels,
                                activeGroupIndex = state.activeGroupIndex,
                                calibration = state.calibration,
                                secondaryAccentColor = secondaryAccentColor,
                                textMeasurer = textMeasurer,
                                aimDotStyle = state.styling.aimDotStyle,
                                shotDotStyle = state.styling.shotDotStyle,
                                aimDotColorOverride = customAimColor,
                                shotDotColorOverride = customShotColor,
                                moaDotStyle = state.styling.moaDotStyle,
                                moaDotColorOverride = customMoaColor,
                                showImpactNumbers = state.styling.showImpactNumbersOnCanvas,
                                isDragging = isDraggingCanvas,
                                zoomScale = zoomScale
                            )

                            drawScannerQuadOverlay(
                                isScannerMode = scannerState.isScannerMode,
                                scannerQuad = scannerState.scannerQuad,
                                isQuadValid = scannerState.isQuadValid,
                                gridTertiaryColor = gridTertiaryColor,
                                errorColor = errorColor
                            )
                        }

                        if (activeTouchPos != null && state.styling.autoMagnifierEnabled) {
                            Canvas(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                val customCalColor = state.styling.calibrationDotColorHex?.let { Color(it) }
                                val customAimColor = state.styling.aimDotColorHex?.let { Color(it) }
                                val customShotColor = state.styling.shotDotColorHex?.let { Color(it) }

                                drawTouchPreviewIndicator(
                                    activeTouchPos = activeTouchPos,
                                    targetBitmap = targetBitmap,
                                    isScannerMode = scannerState.isScannerMode,
                                    mode = state.mode,
                                    calibration = state.calibration,
                                    groups = state.groups,
                                    activeGroupIndex = state.activeGroupIndex,
                                    calibrationAccentColor = customCalColor ?: calibrationAccentColor,
                                    gridTertiaryColor = gridTertiaryColor,
                                    textMeasurer = textMeasurer,
                                    loupeCenterXOverride = animatedLoupeX,
                                    zoomScale = currentZoomScale,
                                    calibrationDotStyle = state.styling.calibrationDotStyle,
                                    aimDotStyle = state.styling.aimDotStyle,
                                    shotDotStyle = state.styling.shotDotStyle,
                                    aimDotColorOverride = customAimColor,
                                    shotDotColorOverride = customShotColor,
                                    showImpactNumbers = state.styling.showImpactNumbersOnCanvas
                                )
                            }
                        }

                        if (scannerState.isScannerMode && bottomOverlayAlpha > 0.01f) {
                            TargetCanvasScannerControls(
                                isScannerProcessing = scannerState.isScannerProcessing,
                                isQuadValid = scannerState.isQuadValid,
                                onDiscardScanner = callbacks.onDiscardScanner,
                                onApproveScanner = { callbacks.onApproveScanner(canvasSize.width, canvasSize.height) },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .graphicsLayer { alpha = bottomOverlayAlpha }
                            )
                        }

                        if (!scannerState.isScannerMode && sidebarAlpha > 0.01f) {
                            TargetCanvasActionSidebar(
                                mode = state.mode,
                                targetBitmap = targetBitmap,
                                zoomScale = zoomScale,
                                panOffset = panOffset,
                                onZoomIn = { updateCanvasZoom((zoomScale + 0.5f).coerceAtMost(5.0f)) },
                                onZoomOut = { updateCanvasZoom((zoomScale - 0.5f).coerceAtLeast(1.0f)) },
                                onRotatePhoto = { callbacks.onRotatePhoto(canvasSize.width, canvasSize.height) },
                                onStartScannerEdit = { callbacks.onStartScannerEdit(canvasSize.width, canvasSize.height, targetBitmap.width, targetBitmap.height) },
                                onResetZoom = {
                                    zoomScale = 1.0f
                                    panOffset = Offset.Zero
                                },
                                onBack = callbacks.onBack,
                                onToggleStatsCard = callbacks.onToggleStatsCard,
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

