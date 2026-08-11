package com.eli.testai.ui.target.components.canvas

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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.toSize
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
    val currentZoomScale by rememberUpdatedState(zoomScale)
    val currentPanOffset by rememberUpdatedState(panOffset)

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
                .onSizeChanged { canvasSize = it.toSize() }
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
                .pointerInput(isScannerMode, mode) {
                    detectTargetCanvasGestures(
                        isScannerMode = isScannerMode,
                        mode = mode,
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
                targetBitmap = targetBitmap,
                isScannerMode = isScannerMode,
                mode = mode,
                calibration = calibration,
                groups = groups,
                activeGroupIndex = activeGroupIndex,
                calibrationAccentColor = calibrationAccentColor,
                gridTertiaryColor = gridTertiaryColor,
                textMeasurer = textMeasurer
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
