package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.eli.ballisticspec.core.ui.toOffset
import com.eli.ballisticspec.ui.target.util.UiPerspectiveQuad

private val MASK_COLOR = Color(0x99000000)
private val SHADOW_BORDER_COLOR = Color(0x66000000)

/**
 * Draws perspective crop quad handles, border lines, and semi-transparent dimming mask in Scanner Mode.
 */
fun DrawScope.drawScannerQuadOverlay(
    isScannerMode: Boolean,
    scannerQuad: UiPerspectiveQuad?,
    isQuadValid: Boolean,
    gridTertiaryColor: Color,
    errorColor: Color
) {
    if (!isScannerMode || scannerQuad == null) return

    val canvasWidth = size.width
    val canvasHeight = size.height

    val pTL = scannerQuad.topLeft.toOffset()
    val pTR = scannerQuad.topRight.toOffset()
    val pBR = scannerQuad.bottomRight.toOffset()
    val pBL = scannerQuad.bottomLeft.toOffset()

    val quadColor = if (isQuadValid) gridTertiaryColor else errorColor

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
    drawPath(path = maskPath, color = MASK_COLOR)

    val borderPath = Path().apply {
        moveTo(pTL.x, pTL.y)
        lineTo(pTR.x, pTR.y)
        lineTo(pBR.x, pBR.y)
        lineTo(pBL.x, pBL.y)
        close()
    }
    drawPath(path = borderPath, color = SHADOW_BORDER_COLOR, style = Stroke(width = 4f))
    drawPath(path = borderPath, color = quadColor, style = Stroke(width = 2.5f))

    val corners = listOf(pTL, pTR, pBR, pBL)
    corners.forEach { pos ->
        drawCircle(color = Color.Black, radius = 24f, center = pos)
        drawCircle(color = quadColor, radius = 20f, center = pos)
        drawCircle(color = Color.Black, radius = 8f, center = pos)
        drawCircle(color = quadColor, radius = 4f, center = pos)
    }
}

