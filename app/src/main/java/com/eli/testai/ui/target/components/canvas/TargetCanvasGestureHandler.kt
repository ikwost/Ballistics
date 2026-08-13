package com.eli.testai.ui.target.components.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.ui.target.AnalysisMode
import kotlin.math.hypot

suspend fun PointerInputScope.detectTargetCanvasGestures(
    isScannerMode: Boolean,
    mode: AnalysisMode,
    bitmapWidth: Int = 1000,
    bitmapHeight: Int = 1000,
    getCalibration: () -> TargetCalibration,
    getImpacts: () -> List<BulletImpact>,
    getGroups: () -> List<ShotGroup>,
    getActiveGroupIndex: () -> Int,
    getScannerQuad: () -> PerspectiveQuad?,
    getZoomScale: () -> Float,
    getPanOffset: () -> Offset,
    onZoomChange: (Float) -> Unit,
    onPanChange: (Offset) -> Unit,
    onActiveTouchPosChange: (Offset?) -> Unit,
    onTap: (Offset) -> Unit,
    onDragP1: ((Offset) -> Unit)?,
    onDragP2: ((Offset) -> Unit)?,
    onDragImpact: ((index: Int, offset: Offset) -> Unit)?,
    onUpdateScannerCorner: (cornerIndex: Int, offset: Offset) -> Unit
) {
    val touchSlop = viewConfiguration.touchSlop
    val panSpeedMultiplier = 2.0f

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val canvasWidth = size.width.toFloat()
        val canvasHeight = size.height.toFloat()
        val bmpW = bitmapWidth.toFloat().coerceAtLeast(1f)
        val bmpH = bitmapHeight.toFloat().coerceAtLeast(1f)

        fun clampPos(raw: Offset) = Offset(
            raw.x.coerceIn(0f, canvasWidth),
            raw.y.coerceIn(0f, canvasHeight)
        )

        fun toNorm(canvasOffset: Offset): Offset {
            return com.eli.testai.domain.util.TargetImageCoordinateUtil.canvasToNormalized(
                canvasOffset, bmpW, bmpH, canvasWidth, canvasHeight
            )
        }

        fun toScreen(normOffset: Offset?): Offset? {
            return com.eli.testai.domain.util.TargetImageCoordinateUtil.normalizedToCanvasOrNull(
                normOffset, bmpW, bmpH, canvasWidth, canvasHeight
            )
        }

        var currentPos = clampPos(down.position)
        val handleRadius = 96f

        var isPinching = false
        var isPanningImage = false
        var totalPanDelta = Offset.Zero

        var dragCalibrationHandle: Int? = null
        var dragImpactIndex: Int? = null
        var dragScannerCornerIndex: Int? = null
        var isDraggingAimPoint = false

        val currentCalibration = getCalibration()
        val currentImpacts = getImpacts()
        val currentGroups = getGroups()
        val currentActiveGroupIndex = getActiveGroupIndex()
        val currentScannerQuad = getScannerQuad()

        val p1Dot = toScreen(currentCalibration.referenceP1)
        val p2Dot = toScreen(currentCalibration.referenceP2)
        val activeAimPoint = toScreen(currentGroups.getOrNull(currentActiveGroupIndex)?.aimPoint)
        val screenImpacts = currentImpacts.map { toScreen(it.offset) }

        if (isScannerMode) {
            val quad = currentScannerQuad
            if (quad != null) {
                val corners = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
                val hitIdx = corners.indexOfFirst { corner ->
                    hypot((currentPos.x - corner.x).toDouble(), (currentPos.y - corner.y).toDouble()) <= handleRadius
                }
                val cornerIdx = if (hitIdx != -1) {
                    hitIdx
                } else {
                    corners.indices.minByOrNull { idx ->
                        hypot((currentPos.x - corners[idx].x).toDouble(), (currentPos.y - corners[idx].y).toDouble())
                    } ?: 0
                }
                dragScannerCornerIndex = cornerIdx
                onUpdateScannerCorner(cornerIdx, currentPos)
            }
        } else {
            when (mode) {
                AnalysisMode.CALIBRATE_SCALE -> {
                    if (p1Dot != null && hypot((currentPos.x - p1Dot.x).toDouble(), (currentPos.y - p1Dot.y).toDouble()) <= handleRadius) {
                        dragCalibrationHandle = 1
                        onDragP1?.invoke(toNorm(currentPos))
                    } else if (p2Dot != null && hypot((currentPos.x - p2Dot.x).toDouble(), (currentPos.y - p2Dot.y).toDouble()) <= handleRadius) {
                        dragCalibrationHandle = 2
                        onDragP2?.invoke(toNorm(currentPos))
                    }
                }
                AnalysisMode.SET_AIM_POINT -> {
                    if (activeAimPoint != null && hypot((currentPos.x - activeAimPoint.x).toDouble(), (currentPos.y - activeAimPoint.y).toDouble()) <= handleRadius) {
                        isDraggingAimPoint = true
                        onTap(toNorm(currentPos))
                    }
                }
                AnalysisMode.MARK_IMPACTS -> {
                    val hitIdx = screenImpacts.indexOfFirst { screenOffset ->
                        screenOffset != null && hypot((currentPos.x - screenOffset.x).toDouble(), (currentPos.y - screenOffset.y).toDouble()) <= handleRadius
                    }
                    if (hitIdx != -1) {
                        dragImpactIndex = hitIdx
                        onDragImpact?.invoke(hitIdx, toNorm(currentPos))
                    }
                }
            }
        }

        val isDraggingHandle = dragScannerCornerIndex != null ||
                dragCalibrationHandle != null ||
                dragImpactIndex != null ||
                isDraggingAimPoint

        onActiveTouchPosChange(currentPos)

        var currentZoom = getZoomScale()
        var currentPan = getPanOffset()

        do {
            val event = awaitPointerEvent()
            val pointerCount = event.changes.size

            if (pointerCount > 1) {
                isPinching = true
                onActiveTouchPosChange(null)
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan() * panSpeedMultiplier

                val newZoom = (currentZoom * zoomChange).coerceIn(1.0f, 5.0f)
                currentZoom = newZoom
                onZoomChange(newZoom)
                if (newZoom > 1.0f) {
                    val maxPanX = (canvasWidth * (newZoom - 1f)) / 2f
                    val maxPanY = (canvasHeight * (newZoom - 1f)) / 2f
                    val newPan = currentPan + panChange
                    val clampedPan = Offset(
                        newPan.x.coerceIn(-maxPanX, maxPanX),
                        newPan.y.coerceIn(-maxPanY, maxPanY)
                    )
                    currentPan = clampedPan
                    onPanChange(clampedPan)
                } else {
                    currentPan = Offset.Zero
                    onPanChange(Offset.Zero)
                }
                event.changes.forEach { it.consume() }
            } else if (pointerCount == 1 && !isPinching) {
                val change = event.changes.first()
                val panChange = (change.position - change.previousPosition) * panSpeedMultiplier
                currentPos = clampPos(change.position)
                totalPanDelta += panChange
                change.consume()

                if (isDraggingHandle) {
                    onActiveTouchPosChange(currentPos)
                    if (isScannerMode) {
                        dragScannerCornerIndex?.let { cornerIdx ->
                            onUpdateScannerCorner(cornerIdx, currentPos)
                        }
                    } else if (dragCalibrationHandle != null) {
                        when (dragCalibrationHandle) {
                            1 -> onDragP1?.invoke(toNorm(currentPos))
                            2 -> onDragP2?.invoke(toNorm(currentPos))
                        }
                    } else if (dragImpactIndex != null) {
                        onDragImpact?.invoke(dragImpactIndex, toNorm(currentPos))
                    } else if (isDraggingAimPoint) {
                        onTap(toNorm(currentPos))
                    }
                } else {
                    if (totalPanDelta.getDistance() > touchSlop && currentZoom > 1.0f) {
                        isPanningImage = true
                        onActiveTouchPosChange(null)
                    }

                    if (isPanningImage && currentZoom > 1.0f) {
                        val maxPanX = (canvasWidth * (currentZoom - 1f)) / 2f
                        val maxPanY = (canvasHeight * (currentZoom - 1f)) / 2f
                        val newPan = currentPan + panChange
                        val clampedPan = Offset(
                            newPan.x.coerceIn(-maxPanX, maxPanX),
                            newPan.y.coerceIn(-maxPanY, maxPanY)
                        )
                        currentPan = clampedPan
                        onPanChange(clampedPan)
                    } else {
                        if (currentZoom == 1.0f) {
                            currentPan = Offset.Zero
                            onPanChange(Offset.Zero)
                        }
                        onActiveTouchPosChange(currentPos)
                    }
                }
            }
        } while (event.changes.any { it.pressed })

        val finalPos = currentPos
        onActiveTouchPosChange(null)

        if (!isPinching && !isPanningImage) {
            if (isScannerMode) {
                dragScannerCornerIndex?.let { cornerIdx ->
                    onUpdateScannerCorner(cornerIdx, finalPos)
                }
            } else if (dragCalibrationHandle != null) {
                when (dragCalibrationHandle) {
                    1 -> onDragP1?.invoke(toNorm(finalPos))
                    2 -> onDragP2?.invoke(toNorm(finalPos))
                }
            } else if (dragImpactIndex != null) {
                onDragImpact?.invoke(dragImpactIndex, toNorm(finalPos))
            } else if (!isDraggingAimPoint && !isScannerMode) {
                onTap(toNorm(finalPos))
            }
        }
    }
}
