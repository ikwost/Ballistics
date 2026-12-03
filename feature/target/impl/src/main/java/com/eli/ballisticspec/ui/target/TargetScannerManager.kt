package com.eli.ballisticspec.ui.target

import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import com.eli.ballisticspec.ui.target.util.TargetScannerQuadUtil
import com.eli.ballisticspec.ui.target.util.UiPerspectiveQuad
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class TargetScannerState(
    val isScannerMode: Boolean = false,
    val scannerQuad: UiPerspectiveQuad? = null,
    val isMagicColorEnabled: Boolean = false,
    val originalTargetImageUri: String? = null,
    val isScannerProcessing: Boolean = false
)

/**
 * Pure Tier 1 UI StateHolder managing target document scanning touch handles,
 * perspective quad coordinates, and interactive crop state (100% pure Kotlin, zero Compose dependencies).
 */
@Inject
class TargetScannerManager {

    val scannerState: StateFlow<TargetScannerState>
        field = MutableStateFlow(TargetScannerState())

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
        scannerState.update { current ->
            current.copy(
                isScannerMode = true,
                scannerQuad = quad,
                originalTargetImageUri = current.originalTargetImageUri ?: currentImageUri
            )
        }
    }

    fun updateCorner(cornerIndex: Int, point: PointF) {
        scannerState.update { current ->
            val currentQuad = current.scannerQuad ?: return@update current
            val newQuad = when (cornerIndex) {
                0 -> currentQuad.copy(topLeft = point)
                1 -> currentQuad.copy(topRight = point)
                2 -> currentQuad.copy(bottomRight = point)
                3 -> currentQuad.copy(bottomLeft = point)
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
        scannerState.update { it.copy(isMagicColorEnabled = !it.isMagicColorEnabled) }
    }

    fun setProcessing(isProcessing: Boolean) {
        scannerState.update { it.copy(isScannerProcessing = isProcessing) }
    }

    fun toDomainPerspectiveQuad(): PerspectiveQuad? {
        val quad = scannerState.value.scannerQuad ?: return null
        return PerspectiveQuad(
            topLeft = quad.topLeft,
            topRight = quad.topRight,
            bottomRight = quad.bottomRight,
            bottomLeft = quad.bottomLeft
        )
    }

    fun onScanSuccess(newUri: String) {
        scannerState.update {
            TargetScannerState(
                originalTargetImageUri = newUri,
                isScannerMode = false,
                scannerQuad = null,
                isScannerProcessing = false
            )
        }
    }

    fun discardScannerState() {
        scannerState.value = TargetScannerState()
    }
}
