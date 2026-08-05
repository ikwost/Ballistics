package com.eli.testai.domain.scanner

import android.content.Context
import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.domain.util.PerspectiveWarpUtil
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TargetScannerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val _isScannerMode = MutableStateFlow(false)
    val isScannerMode: StateFlow<Boolean> = _isScannerMode.asStateFlow()

    private val _scannerQuad = MutableStateFlow<PerspectiveQuad?>(null)
    val scannerQuad: StateFlow<PerspectiveQuad?> = _scannerQuad.asStateFlow()

    private val _isMagicColorEnabled = MutableStateFlow(false)
    val isMagicColorEnabled: StateFlow<Boolean> = _isMagicColorEnabled.asStateFlow()

    private val _originalTargetImageUri = MutableStateFlow<String?>(null)
    val originalTargetImageUri: StateFlow<String?> = _originalTargetImageUri.asStateFlow()

    private val _isScannerProcessing = MutableStateFlow(false)
    val isScannerProcessing: StateFlow<Boolean> = _isScannerProcessing.asStateFlow()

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
        _scannerQuad.value = quad
        _isScannerMode.value = true
        if (_originalTargetImageUri.value == null) {
            _originalTargetImageUri.value = currentImageUri
        }
    }

    fun updateCorner(cornerIndex: Int, offset: Offset) {
        val currentQuad = _scannerQuad.value ?: return
        val newQuad = when (cornerIndex) {
            0 -> currentQuad.copy(topLeft = offset)
            1 -> currentQuad.copy(topRight = offset)
            2 -> currentQuad.copy(bottomRight = offset)
            3 -> currentQuad.copy(bottomLeft = offset)
            else -> currentQuad
        }
        _scannerQuad.value = newQuad
    }

    fun toggleMagicColor() {
        _isMagicColorEnabled.value = !_isMagicColorEnabled.value
    }

    suspend fun applyScannerCrop(
        canvasWidth: Float,
        canvasHeight: Float,
        activeImageUri: String?
    ): Result<String> {
        val quad = _scannerQuad.value
            ?: return Result.failure(IllegalStateException("No valid scanner quad defined"))
        val sourceUri = _originalTargetImageUri.value ?: activeImageUri
            ?: return Result.failure(IllegalStateException("No image URI available for document scanning"))

        _isScannerProcessing.value = true
        return try {
            val scannedUri = PerspectiveWarpUtil.applyDocumentScan(
                context = context,
                sourceImageUri = sourceUri,
                quad = quad,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                applyMagicColor = _isMagicColorEnabled.value
            )
            val newUriString = scannedUri.toString()
            _originalTargetImageUri.value = newUriString
            _isScannerMode.value = false
            _scannerQuad.value = null
            _isScannerProcessing.value = false
            Result.success(newUriString)
        } catch (e: Exception) {
            _isScannerProcessing.value = false
            Result.failure(e)
        }
    }

    fun discardScannerState() {
        _isScannerMode.value = false
        _scannerQuad.value = null
        _isScannerProcessing.value = false
        _originalTargetImageUri.value = null
    }
}
