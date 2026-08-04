package com.eli.testai.ui.target.components

import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.exifinterface.media.ExifInterface
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.ui.target.AnalysisMode
import java.util.Locale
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
    val context = LocalContext.current

    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }

    var activeTouchPos by remember { mutableStateOf<Offset?>(null) }

    androidx.compose.runtime.LaunchedEffect(targetImageUri, isScannerMode) {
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

    val targetBitmap: ImageBitmap? = remember(targetImageUri, imageRotationDegrees) {
        if (targetImageUri == null) null
        else {
            try {
                val uri = Uri.parse(targetImageUri)
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                if (uri.scheme == "file") {
                    BitmapFactory.decodeFile(uri.path, options)
                } else {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                }

                var sampleSize = 1
                val reqWidth = 2048
                val reqHeight = 2048
                if (options.outHeight > reqHeight || options.outWidth > reqWidth) {
                    val halfHeight = options.outHeight / 2
                    val halfWidth = options.outWidth / 2
                    while (halfHeight / sampleSize >= reqHeight && halfWidth / sampleSize >= reqWidth) {
                        sampleSize *= 2
                    }
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val rawBitmap = if (uri.scheme == "file") {
                    BitmapFactory.decodeFile(uri.path, decodeOptions)
                } else {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOptions) }
                }

                if (rawBitmap == null) null
                else {
                    val exifOrientation = try {
                        val exif = if (uri.scheme == "file") {
                            ExifInterface(uri.path ?: "")
                        } else {
                            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                                ExifInterface(pfd.fileDescriptor)
                            }
                        }
                        exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                            ?: ExifInterface.ORIENTATION_NORMAL
                    } catch (e: Exception) {
                        ExifInterface.ORIENTATION_NORMAL
                    }

                    val baseDegrees = when (exifOrientation) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }

                    val totalRotation = (baseDegrees + imageRotationDegrees) % 360f

                    if (totalRotation != 0f) {
                        val matrix = Matrix().apply { postRotate(totalRotation) }
                        val rotatedBitmap = android.graphics.Bitmap.createBitmap(
                            rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
                        )
                        if (rotatedBitmap != rawBitmap) {
                            rawBitmap.recycle()
                        }
                        rotatedBitmap.asImageBitmap()
                    } else {
                        rawBitmap.asImageBitmap()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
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

    val boxModifier = modifier
        .fillMaxSize()
        .clipToBounds()

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center
    ) {
        val handleRadius = 45.0f

        // M3 Dynamic Accent Colors for Canvas drawing
        val gridPrimaryColor = MaterialTheme.colorScheme.primary
        val gridTertiaryColor = MaterialTheme.colorScheme.tertiary
        val calibrationAccentColor = MaterialTheme.colorScheme.primary
        val secondaryAccentColor = MaterialTheme.colorScheme.secondary
        val onSurfaceColor = MaterialTheme.colorScheme.onSurface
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
                                if (hitIdx != -1) {
                                    dragScannerCornerIndex = hitIdx
                                } else {
                                    val closestCorner = corners.indices.minByOrNull { idx ->
                                        hypot((currentPos.x - corners[idx].x).toDouble(), (currentPos.y - corners[idx].y).toDouble())
                                    } ?: 0
                                    dragScannerCornerIndex = closestCorner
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

            val canvasWidth = size.width
            val canvasHeight = size.height
            if (canvasSize != size) {
                canvasSize = size
            }

            // 1. Draw Target Image (Live 60fps Perspective Warp Matrix preview during drag when in Perspective Mode)
            if (targetBitmap != null) {
                val imageWidth = targetBitmap.width.toFloat()
                val imageHeight = targetBitmap.height.toFloat()
                val scale = minOf(canvasWidth / imageWidth, canvasHeight / imageHeight)

                val drawWidth = (imageWidth * scale).toInt()
                val drawHeight = (imageHeight * scale).toInt()
                val left = ((canvasWidth - drawWidth) / 2f).toInt()
                val top = 0

                drawImage(
                    image = targetBitmap,
                    dstOffset = IntOffset(left, top),
                    dstSize = IntSize(drawWidth, drawHeight)
                )

            }

            // Draw Calibrated Physical Precision Grid Overlay if Enabled
            if (showTargetGrid) {
                val p1Dot = if (targetImageUri != null) calibration.referenceP1 else null
                val p2Dot = if (targetImageUri != null) calibration.referenceP2 else null

                val (gridSpacing, startX, startY) = if (p1Dot != null && p2Dot != null && calibration.referenceLength > 0f) {
                    val dist = hypot((p2Dot.x - p1Dot.x).toDouble(), (p2Dot.y - p1Dot.y).toDouble()).toFloat()
                    val spacing = (dist / calibration.referenceLength).coerceAtLeast(10f)
                    val offsetX = ((p1Dot.x % spacing) + spacing) % spacing
                    val offsetY = ((p1Dot.y % spacing) + spacing) % spacing
                    Triple(spacing, offsetX, offsetY)
                } else if (p1Dot != null) {
                    val spacing = 100f
                    val offsetX = ((p1Dot.x % spacing) + spacing) % spacing
                    val offsetY = ((p1Dot.y % spacing) + spacing) % spacing
                    Triple(spacing, offsetX, offsetY)
                } else {
                    Triple(100f, 0f, 0f)
                }

                val shadowColor = Color(0x44000000) // Subtle dark drop shadow line
                val minorGridColor = gridTertiaryColor.copy(alpha = 0.47f) // Dynamic M3 tertiary grid line
                val majorGridColor = gridTertiaryColor.copy(alpha = 0.80f) // Dynamic M3 tertiary major grid

                // Draw Vertical Grid Lines aligned with Dot 1 (P1)
                var stepX = 0
                var x = startX
                while (x <= canvasWidth) {
                    val isMajor = stepX % 5 == 0
                    val strokeW = if (isMajor) 1.8f else 1.0f
                    val lineColor = if (isMajor) majorGridColor else minorGridColor

                    drawLine(color = shadowColor, start = Offset(x + 1f, 0f), end = Offset(x + 1f, canvasHeight), strokeWidth = strokeW)
                    drawLine(color = lineColor, start = Offset(x, 0f), end = Offset(x, canvasHeight), strokeWidth = strokeW)

                    x += gridSpacing
                    stepX++
                }

                // Draw Horizontal Grid Lines aligned with Dot 1 (P1)
                var stepY = 0
                var y = startY
                while (y <= canvasHeight) {
                    val isMajor = stepY % 5 == 0
                    val strokeW = if (isMajor) 1.8f else 1.0f
                    val lineColor = if (isMajor) majorGridColor else minorGridColor

                    drawLine(color = shadowColor, start = Offset(0f, y + 1f), end = Offset(canvasWidth, y + 1f), strokeWidth = strokeW)
                    drawLine(color = lineColor, start = Offset(0f, y), end = Offset(canvasWidth, y), strokeWidth = strokeW)

                    y += gridSpacing
                    stepY++
                }
            }

            val p1 = if (targetImageUri != null) calibration.referenceP1 else null
            val p2 = if (targetImageUri != null) calibration.referenceP2 else null

            // 2. Draw Manual Reference Scale Dots (Dot 1 & Dot 2) & Connecting Line (Only in Calibrate Mode)
            if (mode == AnalysisMode.CALIBRATE_SCALE) {
                if (p1 != null) {
                    drawCircle(color = calibrationAccentColor, radius = 24f, center = p1)
                    drawCircle(color = Color.Black, radius = 12f, center = p1)
                    drawLine(color = calibrationAccentColor, start = Offset(p1.x - 36f, p1.y), end = Offset(p1.x + 36f, p1.y), strokeWidth = 3.25f)
                    drawLine(color = calibrationAccentColor, start = Offset(p1.x, p1.y - 36f), end = Offset(p1.x, p1.y + 36f), strokeWidth = 3.25f)

                    val p1Text = textMeasurer.measure("Dot 1", TextStyle(color = calibrationAccentColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold))
                    val badgePos1 = Offset(p1.x + 64f, p1.y - 44f)
                    val bw1 = p1Text.size.width + 20f
                    val bh1 = p1Text.size.height + 12f
                    val rect1 = androidx.compose.ui.geometry.Rect(badgePos1.x - bw1 / 2f, badgePos1.y - bh1 / 2f, badgePos1.x + bw1 / 2f, badgePos1.y + bh1 / 2f)

                    drawRoundRect(color = Color(0xEE000000), topLeft = rect1.topLeft, size = rect1.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f))
                    drawRoundRect(color = calibrationAccentColor, topLeft = rect1.topLeft, size = rect1.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f), style = Stroke(width = 1.8f))
                    drawText(p1Text, topLeft = Offset(rect1.left + 10f, rect1.top + 6f))
                }

                if (p2 != null) {
                    drawCircle(color = calibrationAccentColor, radius = 24f, center = p2)
                    drawCircle(color = Color.Black, radius = 12f, center = p2)
                    drawLine(color = calibrationAccentColor, start = Offset(p2.x - 36f, p2.y), end = Offset(p2.x + 36f, p2.y), strokeWidth = 3.25f)
                    drawLine(color = calibrationAccentColor, start = Offset(p2.x, p2.y - 36f), end = Offset(p2.x, p2.y + 36f), strokeWidth = 3.25f)

                    val p2Text = textMeasurer.measure("Dot 2", TextStyle(color = calibrationAccentColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold))
                    val badgePos2 = Offset(p2.x + 64f, p2.y - 44f)
                    val bw2 = p2Text.size.width + 20f
                    val bh2 = p2Text.size.height + 12f
                    val rect2 = androidx.compose.ui.geometry.Rect(badgePos2.x - bw2 / 2f, badgePos2.y - bh2 / 2f, badgePos2.x + bw2 / 2f, badgePos2.y + bh2 / 2f)

                    drawRoundRect(color = Color(0xEE000000), topLeft = rect2.topLeft, size = rect2.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f))
                    drawRoundRect(color = calibrationAccentColor, topLeft = rect2.topLeft, size = rect2.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f), style = Stroke(width = 1.8f))
                    drawText(p2Text, topLeft = Offset(rect2.left + 10f, rect2.top + 6f))
                }

                if (p1 != null && p2 != null) {
                    drawLine(
                        color = calibrationAccentColor,
                        start = p1,
                        end = p2,
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )

                    val scaleMid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f - 48f)
                    val scaleUnitSymbol = if (calibration.unit == MeasurementUnit.INCHES) "in" else "cm"
                    val formattedLength = if (calibration.referenceLength % 1f == 0f) {
                        String.format(Locale.US, "%.0f", calibration.referenceLength)
                    } else {
                        String.format(Locale.US, "%.1f", calibration.referenceLength)
                    }
                    val scaleText = "$formattedLength $scaleUnitSymbol"
                    val textLayout = textMeasurer.measure(
                        text = scaleText,
                        style = TextStyle(color = calibrationAccentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )

                    val bwMid = textLayout.size.width + 24f
                    val bhMid = textLayout.size.height + 12f
                    val rectMid = androidx.compose.ui.geometry.Rect(scaleMid.x - bwMid / 2f, scaleMid.y - bhMid / 2f, scaleMid.x + bwMid / 2f, scaleMid.y + bhMid / 2f)

                    drawRoundRect(color = Color(0xEE000000), topLeft = rectMid.topLeft, size = rectMid.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f))
                    drawRoundRect(color = calibrationAccentColor, topLeft = rectMid.topLeft, size = rectMid.size, cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f), style = Stroke(width = 2.0f))
                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(rectMid.left + 12f, rectMid.top + 6f)
                    )
                }
            }

            val pixelsPerInch = if (p1 != null && p2 != null && calibration.referenceLengthInches > 0f) {
                hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble()).toFloat() / calibration.referenceLengthInches
            } else {
                100f
            }

            val bulletRadiusPixels = (calibration.caliber.diameterInches * pixelsPerInch / 2f).coerceAtLeast(12f)

            if (targetBitmap != null && !isScannerMode) {
                groups.forEachIndexed { groupIdx, group ->
                    val groupColor = Color(group.colorHex)

                    val isActiveGroup = groupIdx == activeGroupIndex

                    group.aimPoint?.let { poa ->
                        drawCircle(color = groupColor, radius = 24f, center = poa, style = Stroke(width = if (isActiveGroup) 4f else 2f))
                        drawCircle(color = groupColor, radius = 6f, center = poa)
                        drawLine(color = groupColor, start = Offset(poa.x - 36f, poa.y), end = Offset(poa.x + 36f, poa.y), strokeWidth = 2f)
                        drawLine(color = groupColor, start = Offset(poa.x, poa.y - 36f), end = Offset(poa.x, poa.y + 36f), strokeWidth = 2f)

                        val poaTextLayout = textMeasurer.measure(
                            text = "POA ${group.name}",
                            style = TextStyle(color = groupColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        )
                        drawText(textLayoutResult = poaTextLayout, topLeft = Offset(poa.x + 28f, poa.y - 12f))
                    }

                    group.result?.let { groupRes ->
                        if (group.impacts.size >= 2) {
                            val shotA = group.impacts.getOrNull(groupRes.furthestShotIndexA)?.offset
                            val shotB = group.impacts.getOrNull(groupRes.furthestShotIndexB)?.offset

                            if (shotA != null && shotB != null) {
                                drawLine(
                                    color = groupColor,
                                    start = shotA,
                                    end = shotB,
                                    strokeWidth = if (isActiveGroup) 3f else 1.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                )

                                val midX = (shotA.x + shotB.x) / 2f
                                val midY = (shotA.y + shotB.y) / 2f - 20f
                                val spreadText = String.format(Locale.US, "[%s] ES: %.2f MOA", group.name, groupRes.extremeSpreadMOA)
                                val spreadLayout = textMeasurer.measure(
                                    text = spreadText,
                                    style = TextStyle(color = groupColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                                drawText(textLayoutResult = spreadLayout, topLeft = Offset(midX - spreadLayout.size.width / 2f, midY))
                            }
                        }
                    }

                    group.impacts.forEachIndexed { index, impact ->
                        drawCircle(
                            color = groupColor,
                            radius = bulletRadiusPixels,
                            center = impact.offset,
                            style = Stroke(width = if (isActiveGroup) 3f else 1.5f)
                        )
                        drawCircle(color = Color.Yellow, radius = 4f, center = impact.offset)

                        val numberText = "${group.name}${index + 1}"
                        val labelLayout = textMeasurer.measure(
                            text = numberText,
                            style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                        drawText(
                            textLayoutResult = labelLayout,
                            topLeft = Offset(impact.offset.x + bulletRadiusPixels + 4f, impact.offset.y - bulletRadiusPixels - 4f)
                        )
                    }

                    if (group.result != null && group.impacts.isNotEmpty()) {
                        val mpiX = group.impacts.map { it.offset.x }.average().toFloat()
                        val mpiY = group.impacts.map { it.offset.y }.average().toFloat()
                        val mpiOffset = Offset(mpiX, mpiY)

                        group.aimPoint?.let { poa ->
                            drawLine(
                                color = secondaryAccentColor,
                                start = poa,
                                end = mpiOffset,
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        }

                        drawCircle(color = secondaryAccentColor, radius = 20f, center = mpiOffset, style = Stroke(width = 2f))
                        drawLine(color = secondaryAccentColor, start = Offset(mpiX - 30f, mpiY), end = Offset(mpiX + 30f, mpiY), strokeWidth = 1.5f)
                        drawLine(color = secondaryAccentColor, start = Offset(mpiX, mpiY - 30f), end = Offset(mpiX, mpiY + 30f), strokeWidth = 1.5f)
                    }
                }
            }

            // 4. Draw Perspective Quad Overlay when in Scanner Mode
            if (isScannerMode && scannerQuad != null) {
                val pTL = scannerQuad.topLeft
                val pTR = scannerQuad.topRight
                val pBR = scannerQuad.bottomRight
                val pBL = scannerQuad.bottomLeft

                val quadColor = if (isQuadValid) gridTertiaryColor else errorColor

                // 1. Outer Dark Mask (inverted clip)
                val maskPath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    moveTo(0f, 0f)
                    lineTo(canvasWidth, 0f)
                    lineTo(canvasWidth, canvasHeight)
                    lineTo(0f, canvasHeight)
                    close()
                    moveTo(pTL.x, pTL.y)
                    lineTo(pTR.x, pTR.y)
                    lineTo(pBR.x, pBR.y)
                    lineTo(pBL.x, pBL.y)
                    close()
                }
                drawPath(path = maskPath, color = Color(0x99000000))

                // 2. Quad Boundary Lines (Dual Stroke)
                val borderPath = Path().apply {
                    moveTo(pTL.x, pTL.y)
                    lineTo(pTR.x, pTR.y)
                    lineTo(pBR.x, pBR.y)
                    lineTo(pBL.x, pBL.y)
                    close()
                }
                drawPath(path = borderPath, color = Color(0x66000000), style = Stroke(width = 4f))
                drawPath(path = borderPath, color = quadColor, style = Stroke(width = 2.5f))

                // 3. Draggable Corner Handles with High-Contrast Dual Stroke
                val corners = listOf(pTL, pTR, pBR, pBL)
                corners.forEach { pos ->
                    drawCircle(color = Color.Black, radius = 24f, center = pos)
                    drawCircle(color = quadColor, radius = 20f, center = pos)
                    drawCircle(color = Color.Black, radius = 8f, center = pos)
                    drawCircle(color = quadColor, radius = 4f, center = pos)
                }
            }

            // 5. Draw Live Touch Press-and-Drag Preview Indicator under Finger
            activeTouchPos?.let { pos ->
                if (!isScannerMode) {
                    if (mode == AnalysisMode.MARK_IMPACTS) {
                        drawCircle(color = Color.Yellow, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 3.5f))
                        drawCircle(color = Color.Yellow, radius = 4f, center = pos)
                        drawLine(color = Color.Yellow, start = Offset(pos.x - 36f, pos.y), end = Offset(pos.x + 36f, pos.y), strokeWidth = 2f)
                        drawLine(color = Color.Yellow, start = Offset(pos.x, pos.y - 36f), end = Offset(pos.x, pos.y + 36f), strokeWidth = 2f)
                    } else if (mode == AnalysisMode.SET_AIM_POINT) {
                        drawCircle(color = gridTertiaryColor, radius = 30f, center = pos, style = Stroke(width = 3.5f))
                        drawCircle(color = gridTertiaryColor, radius = 6f, center = pos)
                        drawLine(color = gridTertiaryColor, start = Offset(pos.x - 45f, pos.y), end = Offset(pos.x + 45f, pos.y), strokeWidth = 2.5f)
                        drawLine(color = gridTertiaryColor, start = Offset(pos.x, pos.y - 45f), end = Offset(pos.x, pos.y + 45f), strokeWidth = 2.5f)
                    }
                }
            }
        }

        // Bottom Action Bar (Document Scanner Mode)
        if (targetBitmap != null && isScannerMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isScannerProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(8.dp)
                                .size(28.dp),
                            strokeWidth = 3.dp
                        )
                    } else {
                        IconButton(
                            onClick = onDiscardScanner,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Discard Scan",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        IconButton(
                            onClick = { onApproveScanner(canvasSize.width, canvasSize.height) },
                            enabled = isQuadValid,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Approve Scan & Crop",
                                tint = if (isQuadValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            )
                        }
                    }
                }
            }
        }


        // Floating M3 Action Column Sidebar
        if (targetBitmap != null && !isScannerMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (mode == AnalysisMode.SET_AIM_POINT) {
                        // Aim point stage: ONLY Back (undo) button
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo / Back",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (mode == AnalysisMode.MARK_IMPACTS) {
                        // Mark shots stage: Back (undo ctrl+z style) & Toggle bottom info view
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo / Back",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onToggleStatsCard,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.Analytics,
                                contentDescription = "Toggle Bottom Info View",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        // Calibrate stage: Full Zoom & Scanner controls
                        IconButton(
                            onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(5.0f) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { zoomScale = (zoomScale - 0.5f).coerceAtLeast(1.0f) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { onRotatePhoto(canvasSize.width, canvasSize.height) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate Photo 90°", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { onStartScannerEdit(canvasSize.width, canvasSize.height, targetBitmap.width, targetBitmap.height) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AspectRatio,
                                contentDescription = "Manual Crop & Perspective",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (zoomScale > 1.0f || panOffset != Offset.Zero) {
                            IconButton(
                                onClick = {
                                    zoomScale = 1.0f
                                    panOffset = Offset.Zero
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.ZoomOutMap, contentDescription = "Reset Zoom", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Empty Target Image State (Center Graphic + Primary Photo Picker Action Buttons)
        if (targetBitmap == null && !isScannerMode) {
            var sharedFontSize by remember { mutableStateOf(14.sp) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.size(100.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "No Target Photo Selected",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Add a target photo to calibrate scale & measure shot groups:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onLaunchMlKitScanner,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(54.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DocumentScanner,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Add Target Photo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(0.85f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickGalleryPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Gallery",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = sharedFontSize),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            onTextLayout = { textLayoutResult ->
                                if (textLayoutResult.didOverflowWidth && sharedFontSize > 10.sp) {
                                    sharedFontSize = (sharedFontSize.value - 1f).sp
                                }
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = onTakeCameraPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Camera",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = sharedFontSize),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            onTextLayout = { textLayoutResult ->
                                if (textLayoutResult.didOverflowWidth && sharedFontSize > 10.sp) {
                                    sharedFontSize = (sharedFontSize.value - 1f).sp
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun createDefaultTargetBitmap(): ImageBitmap {
    val bitmap = android.graphics.Bitmap.createBitmap(1000, 1000, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.DKGRAY
        style = android.graphics.Paint.Style.FILL
    }
    canvas.drawRect(0f, 0f, 1000f, 1000f, paint)

    paint.color = android.graphics.Color.LTGRAY
    paint.style = android.graphics.Paint.Style.STROKE
    paint.strokeWidth = 4f
    canvas.drawCircle(500f, 500f, 400f, paint)
    canvas.drawCircle(500f, 500f, 300f, paint)
    canvas.drawCircle(500f, 500f, 200f, paint)

    paint.style = android.graphics.Paint.Style.FILL
    paint.color = android.graphics.Color.RED
    canvas.drawCircle(500f, 500f, 40f, paint)

    return bitmap.asImageBitmap()
}
