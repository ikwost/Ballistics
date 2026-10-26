package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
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
    val sidebarAlpha by animateFloatAsState(if (shouldHideSidebar) 0f else 1f, tween(150), label = "sidebarAlpha")

    val shouldHideBottomOverlays = isTouching || isDebouncedTouching || isTouchNearBottom
    val bottomOverlayAlpha by animateFloatAsState(if (shouldHideBottomOverlays) 0f else 1f, tween(150), label = "bottomOverlayAlpha")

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
        if (canvasSize.width > 0f) targetLoupeX else (loupeRadius + loupeMargin),
        androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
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
                    TargetCanvasActiveBitmapLayer(
                        targetBitmap = bState.bitmap,
                        state = state,
                        scannerState = scannerState,
                        callbacks = callbacks,
                        zoomScale = zoomScale,
                        panOffset = panOffset,
                        canvasSize = canvasSize,
                        activeTouchPos = activeTouchPos,
                        isTouching = isTouching,
                        isDebouncedTouching = isDebouncedTouching,
                        animatedLoupeX = animatedLoupeX,
                        sidebarAlpha = sidebarAlpha,
                        bottomOverlayAlpha = bottomOverlayAlpha,
                        textMeasurer = textMeasurer,
                        haptic = haptic,
                        onCanvasSizeChanged = { canvasSize = it },
                        onPanOffsetChanged = { panOffset = it },
                        onUpdateCanvasZoom = { updateCanvasZoom(it) },
                        onResetZoom = {
                            zoomScale = 1.0f
                            panOffset = Offset.Zero
                        },
                        onActiveTouchPosChanged = { activeTouchPos = it },
                        currentCalibration = currentCalibration,
                        currentImpacts = currentImpacts,
                        currentGroups = currentGroups,
                        currentActiveGroupIndex = currentActiveGroupIndex,
                        currentScannerQuad = currentScannerQuad,
                        currentZoomScale = currentZoomScale,
                        currentPanOffset = currentPanOffset,
                        currentOnTap = currentOnTap,
                        currentOnDragP1 = currentOnDragP1,
                        currentOnDragP2 = currentOnDragP2,
                        currentOnDragImpact = currentOnDragImpact,
                        currentOnDragAimPoint = currentOnDragAimPoint,
                        currentOnUpdateScannerCorner = currentOnUpdateScannerCorner
                    )
                }
            }
        }
    }
}
