package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.toSize
import com.eli.ballisticspec.core.common.R

@Composable
internal fun TargetCanvasActiveBitmapLayer(
    targetBitmap: ImageBitmap,
    state: TargetCanvasState,
    scannerState: TargetCanvasScannerState,
    callbacks: TargetCanvasCallbacks,
    zoomScale: Float,
    panOffset: Offset,
    canvasSize: Size,
    activeTouchPos: Offset?,
    isTouching: Boolean,
    isDebouncedTouching: Boolean,
    animatedLoupeX: Float,
    sidebarAlpha: Float,
    bottomOverlayAlpha: Float,
    textMeasurer: TextMeasurer,
    haptic: HapticFeedback,
    onCanvasSizeChanged: (Size) -> Unit,
    onPanOffsetChanged: (Offset) -> Unit,
    onUpdateCanvasZoom: (Float) -> Unit,
    onResetZoom: () -> Unit,
    onActiveTouchPosChanged: (Offset?) -> Unit
) {
    // Keep the State references in the same scope as pointerInput. Passing their
    // values through composable parameters freezes them for this gesture loop.
    val currentState by rememberUpdatedState(state)
    val currentScannerState by rememberUpdatedState(scannerState)
    val currentCallbacks by rememberUpdatedState(callbacks)
    val currentZoomScale by rememberUpdatedState(zoomScale)
    val currentPanOffset by rememberUpdatedState(panOffset)
    val currentOnUpdateCanvasZoom by rememberUpdatedState(onUpdateCanvasZoom)
    val currentOnPanOffsetChanged by rememberUpdatedState(onPanOffsetChanged)
    val currentOnActiveTouchPosChanged by rememberUpdatedState(onActiveTouchPosChanged)

    val gridTertiaryColor = MaterialTheme.colorScheme.tertiary
    val calibrationAccentColor = MaterialTheme.colorScheme.primary
    val secondaryAccentColor = MaterialTheme.colorScheme.secondary
    val errorColor = MaterialTheme.colorScheme.error

    val badgeLocale = LocalConfiguration.current.locales[0]
    val poaTemplate = stringResource(R.string.poa_group_format)
    val esTemplate = stringResource(R.string.es_group_format)
    val groupBadgeLabels = remember(state.groups, badgeLocale, poaTemplate, esTemplate) {
        state.groups.map { group ->
            ShotGroupBadgeLabels(
                pointOfAim = { String.format(badgeLocale, poaTemplate, group.name) },
                extremeSpread = { roundedMoa -> String.format(badgeLocale, esTemplate, group.name, roundedMoa) }
            )
        }
    }
    val dot1Label = stringResource(R.string.cd_dot_1)
    val dot2Label = stringResource(R.string.cd_dot_2)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged {
                    val size = it.toSize()
                    onCanvasSizeChanged(size)
                    onPanOffsetChanged(clampTargetCanvasPan(panOffset, size, zoomScale))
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
                        getCalibration = { currentState.calibration },
                        getImpacts = { currentState.impacts },
                        getGroups = { currentState.groups },
                        getActiveGroupIndex = { currentState.activeGroupIndex },
                        getScannerQuad = { currentScannerState.scannerQuad },
                        getZoomScale = { currentZoomScale },
                        getPanOffset = { currentPanOffset },
                        onZoomChange = { currentOnUpdateCanvasZoom(it) },
                        // The gesture handler clamps using this event's zoom and size.
                        onPanChange = { currentOnPanOffsetChanged(it) },
                        onActiveTouchPosChange = { currentOnActiveTouchPosChanged(it) },
                        onTap = {
                            if (currentState.styling.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentCallbacks.onTap(it)
                        },
                        onDragP1 = {
                            if (currentState.styling.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            currentCallbacks.onDragP1?.invoke(it)
                        },
                        onDragP2 = {
                            if (currentState.styling.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            currentCallbacks.onDragP2?.invoke(it)
                        },
                        onDragImpact = { idx, offset ->
                            if (currentState.styling.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            currentCallbacks.onDragImpact?.invoke(idx, offset)
                        },
                        onDragAimPoint = {
                            if (currentState.styling.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            currentCallbacks.onDragAimPoint?.invoke(it)
                        },
                        onUpdateScannerCorner = { idx, offset -> currentCallbacks.onUpdateScannerCorner(idx, offset) }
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
            Canvas(modifier = Modifier.fillMaxSize()) {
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
                onZoomIn = { onUpdateCanvasZoom((zoomScale + 0.5f).coerceAtMost(5.0f)) },
                onZoomOut = { onUpdateCanvasZoom((zoomScale - 0.5f).coerceAtLeast(1.0f)) },
                onRotatePhoto = { callbacks.onRotatePhoto(canvasSize.width, canvasSize.height) },
                onStartScannerEdit = { callbacks.onStartScannerEdit(canvasSize.width, canvasSize.height, targetBitmap.width, targetBitmap.height) },
                onResetZoom = onResetZoom,
                onBack = callbacks.onBack,
                onToggleStatsCard = callbacks.onToggleStatsCard,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer { alpha = sidebarAlpha }
            )
        }
    }
}
