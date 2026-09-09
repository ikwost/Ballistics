package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.ui.toOffset
import com.eli.ballisticspec.ui.target.util.TargetZoomMetrics
import com.eli.ballisticspec.ui.target.util.UiPerspectiveQuad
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
    getScannerQuad: () -> UiPerspectiveQuad?,
    getZoomScale: () -> Float,
    getPanOffset: () -> Offset,
    onZoomChange: (Float) -> Unit,
    onPanChange: (Offset) -> Unit,
    onActiveTouchPosChange: (Offset?) -> Unit,
    onTap: (Offset) -> Unit,
    onDragP1: ((Offset) -> Unit)?,
    onDragP2: ((Offset) -> Unit)?,
    onDragImpact: ((index: Int, offset: Offset) -> Unit)?,
    onDragAimPoint: ((Offset) -> Unit)? = null,
    onUpdateScannerCorner: (cornerIndex: Int, offset: Offset) -> Unit
) {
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
            return com.eli.ballisticspec.ui.target.util.TargetImageCoordinateUtil.canvasToNormalized(
                canvasOffset, bmpW, bmpH, canvasWidth, canvasHeight
            )
        }

        fun toScreen(normOffset: Offset?): Offset? {
            return com.eli.ballisticspec.ui.target.util.TargetImageCoordinateUtil.normalizedToCanvasOrNull(
                normOffset, bmpW, bmpH, canvasWidth, canvasHeight
            )
        }

        var currentPos = clampPos(down.position)
        var currentZoom = getZoomScale()
        var currentPan = getPanOffset()
        val metrics = TargetZoomMetrics.of(currentZoom)
        val handleRadius = metrics.handleHitRadius

        var isPinching = false
        var totalDragDistance = 0f

        var dragCalibrationHandle: Int? = null
        var dragImpactIndex: Int? = null
        var dragScannerCornerIndex: Int? = null
        var isDraggingAimPoint = false

        val currentCalibration = getCalibration()
        val currentImpacts = getImpacts()
        val currentGroups = getGroups()
        val currentActiveGroupIndex = getActiveGroupIndex()
        val currentScannerQuad = getScannerQuad()

        val p1Dot = toScreen(currentCalibration.referenceP1?.toOffset())
        val p2Dot = toScreen(currentCalibration.referenceP2?.toOffset())
        val activeAimPoint = toScreen(currentGroups.getOrNull(currentActiveGroupIndex)?.aimPoint?.toOffset())
        val screenImpacts = currentImpacts.map { toScreen(it.offset.toOffset()) }

        if (isScannerMode) {
            val quad = currentScannerQuad
            if (quad != null) {
                val corners = listOf(quad.topLeft.toOffset(), quad.topRight.toOffset(), quad.bottomRight.toOffset(), quad.bottomLeft.toOffset())
                val hitIdx = corners.indexOfFirst { corner ->
                    hypot((currentPos.x - corner.x).toDouble(), (currentPos.y - corner.y).toDouble()) <= handleRadius
                }
                if (hitIdx != -1) {
                    dragScannerCornerIndex = hitIdx
                    onUpdateScannerCorner(hitIdx, currentPos)
                }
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
                        val dragFn = onDragAimPoint ?: onTap
                        dragFn(toNorm(currentPos))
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

        if (isDraggingHandle) {
            onActiveTouchPosChange(currentPos)
        } else {
            onActiveTouchPosChange(null)
        }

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
                val dragDelta = change.position - change.previousPosition
                totalDragDistance += hypot(dragDelta.x.toDouble(), dragDelta.y.toDouble()).toFloat()
                currentPos = clampPos(change.position)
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
                        val dragFn = onDragAimPoint ?: onTap
                        dragFn(toNorm(currentPos))
                    }
                } else {
                    onActiveTouchPosChange(null)
                    if (currentZoom > 1.0f || totalDragDistance > 8f) {
                        val panChange = dragDelta * panSpeedMultiplier
                        if (currentZoom > 1.0f) {
                            val maxPanX = (canvasWidth * (currentZoom - 1f)) / 2f
                            val maxPanY = (canvasHeight * (currentZoom - 1f)) / 2f
                            val newPan = currentPan + panChange
                            val clampedPan = Offset(
                                newPan.x.coerceIn(-maxPanX, maxPanX),
                                newPan.y.coerceIn(-maxPanY, maxPanY)
                            )
                            currentPan = clampedPan
                            onPanChange(clampedPan)
                        }
                    }
                }
            }
        } while (event.changes.any { it.pressed })

        val finalPos = currentPos
        onActiveTouchPosChange(null)

        if (!isPinching) {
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
            } else if (!isDraggingAimPoint && !isScannerMode && totalDragDistance <= 8f) {
                onTap(toNorm(finalPos))
            }
        }
    }
}

