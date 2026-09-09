package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.eli.ballisticspec.ui.target.util.TargetZoomMetrics

val CANVAS_SHADOW_COLOR = Color(0xBB000000)
val CANVAS_PILL_BG_COLOR = Color(0xDD12131A)
val CANVAS_PILL_MID_BG_COLOR = Color(0xEE12131A)

/**
 * Renders a standardized, zoom-compensated Material 3 pill badge centered at [center].
 */
fun DrawScope.drawCanvasPillBadge(
    center: Offset,
    text: String,
    textMeasurer: TextMeasurer,
    textColor: Color = Color.White,
    fontSize: TextUnit,
    borderColor: Color,
    metrics: TargetZoomMetrics,
    backgroundColor: Color = CANVAS_PILL_BG_COLOR,
    padH: Float = metrics.screenPxToCanvas(8f),
    padV: Float = metrics.screenPxToCanvas(3f),
    cornerRadius: Float = metrics.screenPxToCanvas(6f).coerceAtLeast(1.5f),
    strokeWidth: Float = metrics.screenPxToCanvas(1.2f).coerceAtLeast(0.6f)
) {
    val textLayout = textMeasurer.measure(
        text = text,
        style = TextStyle(color = textColor, fontSize = fontSize, fontWeight = FontWeight.Bold)
    )
    val pillW = textLayout.size.width + padH * 2f
    val pillH = textLayout.size.height + padV * 2f
    val pillRect = Rect(center.x - pillW / 2f, center.y - pillH / 2f, center.x + pillW / 2f, center.y + pillH / 2f)

    drawRoundRect(
        color = backgroundColor,
        topLeft = pillRect.topLeft,
        size = pillRect.size,
        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
    )
    drawRoundRect(
        color = borderColor,
        topLeft = pillRect.topLeft,
        size = pillRect.size,
        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
        style = Stroke(width = strokeWidth)
    )
    drawText(
        textLayoutResult = textLayout,
        topLeft = Offset(pillRect.left + padH, pillRect.top + padV)
    )
}

/**
 * Renders a standardized, zoom-compensated Material 3 pill badge with its top-left at [topLeft].
 */
fun DrawScope.drawCanvasTopLeftPillBadge(
    topLeft: Offset,
    text: String,
    textMeasurer: TextMeasurer,
    textColor: Color = Color.White,
    fontSize: TextUnit,
    borderColor: Color,
    metrics: TargetZoomMetrics,
    backgroundColor: Color = CANVAS_PILL_BG_COLOR,
    padH: Float = metrics.screenPxToCanvas(8f),
    padV: Float = metrics.screenPxToCanvas(3f),
    cornerRadius: Float = metrics.screenPxToCanvas(6f).coerceAtLeast(1.5f),
    strokeWidth: Float = metrics.screenPxToCanvas(1.2f).coerceAtLeast(0.6f)
) {
    val textLayout = textMeasurer.measure(
        text = text,
        style = TextStyle(color = textColor, fontSize = fontSize, fontWeight = FontWeight.Bold)
    )
    val pillW = textLayout.size.width + padH * 2f
    val pillH = textLayout.size.height + padV * 2f
    val pillRect = Rect(topLeft.x, topLeft.y, topLeft.x + pillW, topLeft.y + pillH)

    drawRoundRect(
        color = backgroundColor,
        topLeft = pillRect.topLeft,
        size = pillRect.size,
        cornerRadius = CornerRadius(cornerRadius, cornerRadius)
    )
    drawRoundRect(
        color = borderColor,
        topLeft = pillRect.topLeft,
        size = pillRect.size,
        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
        style = Stroke(width = strokeWidth)
    )
    drawText(
        textLayoutResult = textLayout,
        topLeft = Offset(pillRect.left + padH, pillRect.top + padV)
    )
}
