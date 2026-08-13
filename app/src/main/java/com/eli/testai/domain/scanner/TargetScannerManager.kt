package com.eli.testai.domain.scanner

import android.content.Context
import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.domain.util.PerspectiveWarpUtil
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

data class TargetScannerState(
    val isScannerMode: Boolean = false,
    val scannerQuad: PerspectiveQuad? = null,
    val isMagicColorEnabled: Boolean = false,
    val originalTargetImageUri: String? = null,
    val isScannerProcessing: Boolean = false
)

@Singleton
class TargetScannerManager @Inject constructor(
    @ApplicationContext private val context: Context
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
        val quad = PerspectiveWarpUtil.createDefaultQuad(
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
            if (PerspectiveWarpUtil.isConvexQuad(newQuad)) {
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
            val scannedUri = PerspectiveWarpUtil.applyDocumentScan(
                context = context,
                sourceImageUri = sourceUri,
                quad = quad,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                applyMagicColor = currentState.isMagicColorEnabled
            )
            val newUriString = scannedUri.toString()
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
