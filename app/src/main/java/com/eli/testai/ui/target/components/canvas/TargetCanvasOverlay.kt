package com.eli.testai.ui.target.components.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.rememberTextMeasurer
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.ui.target.AnalysisMode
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
    scannerQuad: PerspectiveQuad? = null,
    isMagicColorEnabled: Boolean = false,
    isQuadValid: Boolean = true,
    isScannerProcessing: Boolean = false,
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

    val targetBitmap = rememberTargetBitmap(
        targetImageUri = targetImageUri,
        imageRotationDegrees = imageRotationDegrees
    )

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        val gridTertiaryColor = MaterialTheme.colorScheme.tertiary
        val calibrationAccentColor = MaterialTheme.colorScheme.primary
        val secondaryAccentColor = MaterialTheme.colorScheme.secondary
        val errorColor = MaterialTheme.colorScheme.error

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
                .pointerInput(isScannerMode, mode) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val canvasWidth = size.width.toFloat()
                        val canvasHeight = size.height.toFloat()

                        fun clampPos(raw: Offset) = Offset(
                            raw.x.coerceIn(0f, canvasWidth),
                            raw.y.coerceIn(0f, canvasHeight)
                        )

                        var currentPos = clampPos(down.position)
                        val handleRadius = 52f

                        var isPinching = false
                        var isPanningImage = false
                        var totalPanDelta = Offset.Zero

                        var dragCalibrationHandle: Int? = null
                        var dragImpactIndex: Int? = null
                        var dragScannerCornerIndex: Int? = null
                        var isDraggingAimPoint = false

                        val p1Dot = currentCalibration.referenceP1
                        val p2Dot = currentCalibration.referenceP2
                        val activeAimPoint = currentGroups.getOrNull(currentActiveGroupIndex)?.aimPoint

                        if (isScannerMode) {
                            val quad = currentScannerQuad
                            if (quad != null) {
                                val corners = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
                                val hitIdx = corners.indexOfFirst { corner ->
                                    hypot((currentPos.x - corner.x).toDouble(), (currentPos.y - corner.y).toDouble()) <= handleRadius
                                }
                                dragScannerCornerIndex = if (hitIdx != -1) {
                                    hitIdx
                                } else {
                                    corners.indices.minByOrNull { idx ->
                                        hypot((currentPos.x - corners[idx].x).toDouble(), (currentPos.y - corners[idx].y).toDouble())
                                    } ?: 0
                                }
                                dragScannerCornerIndex?.let { idx ->
                                    currentOnUpdateScannerCorner(idx, currentPos)
                                }
                            }
                        } else {
                            when (mode) {
                                AnalysisMode.CALIBRATE_SCALE -> {
                                    if (p1Dot != null && hypot((currentPos.x - p1Dot.x).toDouble(), (currentPos.y - p1Dot.y).toDouble()) <= handleRadius) {
                                        dragCalibrationHandle = 1
                                        currentOnDragP1?.invoke(currentPos)
                                    } else if (p2Dot != null && hypot((currentPos.x - p2Dot.x).toDouble(), (currentPos.y - p2Dot.y).toDouble()) <= handleRadius) {
                                        dragCalibrationHandle = 2
                                        currentOnDragP2?.invoke(currentPos)
                                    }
                                }
                                AnalysisMode.SET_AIM_POINT -> {
                                    if (activeAimPoint != null && hypot((currentPos.x - activeAimPoint.x).toDouble(), (currentPos.y - activeAimPoint.y).toDouble()) <= handleRadius) {
                                        isDraggingAimPoint = true
                                        currentOnTap(currentPos)
                                    }
                                }
                                AnalysisMode.MARK_IMPACTS -> {
                                    val hitIdx = currentImpacts.indexOfFirst { impact ->
                                        hypot((currentPos.x - impact.offset.x).toDouble(), (currentPos.y - impact.offset.y).toDouble()) <= handleRadius
                                    }
                                    if (hitIdx != -1) {
                                        dragImpactIndex = hitIdx
                                        currentOnDragImpact?.invoke(hitIdx, currentPos)
                                    }
                                }
                            }
                        }

                        val isDraggingHandle = dragScannerCornerIndex != null ||
                                dragCalibrationHandle != null ||
                                dragImpactIndex != null ||
                                isDraggingAimPoint

                        if (isDraggingHandle) {
                            activeTouchPos = currentPos
                        }

                        do {
                            val event = awaitPointerEvent()
                            val pointerCount = event.changes.size

                            if (pointerCount > 1) {
                                isPinching = true
                                activeTouchPos = null
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()

                                val newZoom = (zoomScale * zoomChange).coerceIn(1.0f, 5.0f)
                                zoomScale = newZoom
                                if (newZoom > 1.0f) {
                                    val maxPanX = (canvasWidth * (newZoom - 1f)) / 2f
                                    val maxPanY = (canvasHeight * (newZoom - 1f)) / 2f
                                    val newPan = panOffset + panChange
                                    panOffset = Offset(
                                        newPan.x.coerceIn(-maxPanX, maxPanX),
                                        newPan.y.coerceIn(-maxPanY, maxPanY)
                                    )
                                } else {
                                    panOffset = Offset.Zero
                                }
                                event.changes.forEach { it.consume() }
                            } else if (pointerCount == 1 && !isPinching) {
                                val change = event.changes.first()
                                val panChange = change.position - change.previousPosition
                                currentPos = clampPos(change.position)
                                totalPanDelta += panChange
                                change.consume()

                                if (isDraggingHandle) {
                                    activeTouchPos = currentPos
                                    if (isScannerMode) {
                                        dragScannerCornerIndex?.let { cornerIdx ->
                                            currentOnUpdateScannerCorner(cornerIdx, currentPos)
                                        }
                                    } else if (dragCalibrationHandle != null) {
                                        when (dragCalibrationHandle) {
                                            1 -> currentOnDragP1?.invoke(currentPos)
                                            2 -> currentOnDragP2?.invoke(currentPos)
                                        }
                                    } else if (dragImpactIndex != null) {
                                        currentOnDragImpact?.invoke(dragImpactIndex, currentPos)
                                    } else if (isDraggingAimPoint) {
                                        currentOnTap(currentPos)
                                    }
                                } else {
                                    if (totalPanDelta.getDistance() > touchSlop && zoomScale > 1.0f) {
                                        isPanningImage = true
                                        activeTouchPos = null
                                    }

                                    if (isPanningImage && zoomScale > 1.0f) {
                                        val maxPanX = (canvasWidth * (zoomScale - 1f)) / 2f
                                        val maxPanY = (canvasHeight * (zoomScale - 1f)) / 2f
                                        val panSpeedMultiplier = 1.5f
                                        val newPan = panOffset + (panChange * panSpeedMultiplier)
                                        panOffset = Offset(
                                            newPan.x.coerceIn(-maxPanX, maxPanX),
                                            newPan.y.coerceIn(-maxPanY, maxPanY)
                                        )
                                    } else {
                                        if (zoomScale == 1.0f) {
                                            panOffset = Offset.Zero
                                        }
                                        activeTouchPos = currentPos
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        val finalPos = currentPos
                        activeTouchPos = null

                        if (!isPinching && !isPanningImage) {
                            if (isScannerMode) {
                                dragScannerCornerIndex?.let { cornerIdx ->
                                    currentOnUpdateScannerCorner(cornerIdx, finalPos)
                                }
                            } else if (dragCalibrationHandle != null) {
                                when (dragCalibrationHandle) {
                                    1 -> currentOnDragP1?.invoke(finalPos)
                                    2 -> currentOnDragP2?.invoke(finalPos)
                                }
                            } else if (dragImpactIndex != null) {
                                currentOnDragImpact?.invoke(dragImpactIndex, finalPos)
                            } else if (!isDraggingAimPoint && !isScannerMode) {
                                currentOnTap(finalPos)
                            }
                        }
                    }
                }
        ) {
            if (canvasSize != size) {
                canvasSize = size
            }

            if (targetBitmap != null) {
                drawTargetImage(targetBitmap)
            }

            drawPhysicalTargetGrid(
                targetImageUri = targetImageUri,
                calibration = calibration,
                showTargetGrid = showTargetGrid,
                gridTertiaryColor = gridTertiaryColor
            )

            drawCalibrationOverlay(
                mode = mode,
                targetImageUri = targetImageUri,
                calibration = calibration,
                calibrationAccentColor = calibrationAccentColor,
                textMeasurer = textMeasurer
            )

            drawShotGroupsOverlay(
                targetBitmap = targetBitmap,
                isScannerMode = isScannerMode,
                groups = groups,
                activeGroupIndex = activeGroupIndex,
                calibration = calibration,
                secondaryAccentColor = secondaryAccentColor,
                textMeasurer = textMeasurer
            )

            drawScannerQuadOverlay(
                isScannerMode = isScannerMode,
                scannerQuad = scannerQuad,
                isQuadValid = isQuadValid,
                gridTertiaryColor = gridTertiaryColor,
                errorColor = errorColor
            )

            drawTouchPreviewIndicator(
                activeTouchPos = activeTouchPos,
                isScannerMode = isScannerMode,
                mode = mode,
                bulletRadiusPixels = bulletRadiusPixels,
                gridTertiaryColor = gridTertiaryColor
            )
        }

        if (targetBitmap != null && isScannerMode) {
            TargetCanvasScannerControls(
                isScannerProcessing = isScannerProcessing,
                isQuadValid = isQuadValid,
                onDiscardScanner = onDiscardScanner,
                onApproveScanner = { onApproveScanner(canvasSize.width, canvasSize.height) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        if (targetBitmap != null && !isScannerMode) {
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
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }

        if (targetBitmap == null && !isScannerMode) {
            TargetCanvasEmptyState(
                onLaunchMlKitScanner = onLaunchMlKitScanner,
                onPickGalleryPhoto = onPickGalleryPhoto,
                onTakeCameraPhoto = onTakeCameraPhoto
            )
        }
    }
}
