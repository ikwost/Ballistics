package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import com.eli.testai.core.model.PointF
import com.eli.testai.domain.scanner.DocumentScannerEngine
import com.eli.testai.domain.scanner.PerspectiveQuad
import com.eli.testai.ui.target.util.TargetScannerQuadUtil
import com.eli.testai.ui.target.util.UiPerspectiveQuad
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TargetScannerState(
    val isScannerMode: Boolean = false,
    val scannerQuad: UiPerspectiveQuad? = null,
    val isMagicColorEnabled: Boolean = false,
    val originalTargetImageUri: String? = null,
    val isScannerProcessing: Boolean = false
)

class TargetScannerManager(
    private val scannerEngine: DocumentScannerEngine
) {

    private val _scannerState = MutableStateFlow(TargetScannerState())
    val scannerState: StateFlow<TargetScannerState> = _scannerState.asStateFlow()

    fun startScannerEdit(
        canvasWidth: Float,
        canvasHeight: Float,
        bitmapWidth: Int,
        bitmapHeight: Int,
        currentImageUri: String?
    ) {
        val quad = TargetScannerQuadUtil.createDefaultQuad(
            canvasWidth,
            canvasHeight,
            bitmapWidth,
            bitmapHeight
        )
        _scannerState.update { current ->
            current.copy(
                isScannerMode = true,
                scannerQuad = quad,
                originalTargetImageUri = current.originalTargetImageUri ?: currentImageUri
            )
        }
    }

    fun updateCorner(cornerIndex: Int, offset: Offset) {
        _scannerState.update { current ->
            val currentQuad = current.scannerQuad ?: return@update current
            val newQuad = when (cornerIndex) {
                0 -> currentQuad.copy(topLeft = offset)
                1 -> currentQuad.copy(topRight = offset)
                2 -> currentQuad.copy(bottomRight = offset)
                3 -> currentQuad.copy(bottomLeft = offset)
                else -> currentQuad
            }
            if (TargetScannerQuadUtil.isConvexQuad(newQuad)) {
                current.copy(scannerQuad = newQuad)
            } else {
                current
            }
        }
    }

    fun toggleMagicColor() {
        _scannerState.update { it.copy(isMagicColorEnabled = !it.isMagicColorEnabled) }
    }

    suspend fun applyScannerCrop(
        canvasWidth: Float,
        canvasHeight: Float,
        activeImageUri: String?
    ): kotlin.Result<String> {
        val currentState = _scannerState.value
        val quad = currentState.scannerQuad
            ?: return kotlin.Result.failure(IllegalStateException("No valid scanner quad defined"))
        val sourceUri = currentState.originalTargetImageUri ?: activeImageUri
            ?: return kotlin.Result.failure(IllegalStateException("No image URI available for document scanning"))

        _scannerState.update { it.copy(isScannerProcessing = true) }
        return try {
            val domainQuad = PerspectiveQuad(
                topLeft = PointF(quad.topLeft.x, quad.topLeft.y),
                topRight = PointF(quad.topRight.x, quad.topRight.y),
                bottomRight = PointF(quad.bottomRight.x, quad.bottomRight.y),
                bottomLeft = PointF(quad.bottomLeft.x, quad.bottomLeft.y)
            )
            val newUriString = scannerEngine.applyDocumentScan(
                sourceImageUri = sourceUri,
                quad = domainQuad,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                applyMagicColor = currentState.isMagicColorEnabled
            )
            _scannerState.update {
                TargetScannerState(
                    originalTargetImageUri = newUriString,
                    isScannerMode = false,
                    scannerQuad = null,
                    isScannerProcessing = false
                )
            }
            kotlin.Result.success(newUriString)
        } catch (e: Exception) {
            _scannerState.update { it.copy(isScannerProcessing = false) }
            kotlin.Result.failure(e)
        }
    }

    fun discardScannerState() {
        _scannerState.value = TargetScannerState()
    }
}
