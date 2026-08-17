package com.eli.testai.ui.target.components.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.eli.testai.domain.model.AimDotStyle
import com.eli.testai.domain.model.CalibrationDotStyle
import com.eli.testai.domain.model.MoaDotStyle
import com.eli.testai.domain.model.ShotDotStyle

private val LABEL_TEXT_STYLE = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
private val BADGE_TEXT_STYLE = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
private val PILL_BG_COLOR = Color(0xDD12131A)
private val BADGE_BG_COLOR = Color(0xEE12131A)

fun DrawScope.drawCalibrationDotPoint(
    pos: Offset,
    style: CalibrationDotStyle,
    color: Color,
    shadowColor: Color
) {
    when (style) {
        CalibrationDotStyle.PRECISION_RETICLE -> {
            drawCircle(color = shadowColor, radius = 42f, center = pos, style = Stroke(width = 6f))
            drawCircle(color = shadowColor, radius = 18f, center = pos, style = Stroke(width = 4f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)
            drawLine(color = shadowColor, start = Offset(pos.x - 66f, pos.y), end = Offset(pos.x - 12f, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x + 12f, pos.y), end = Offset(pos.x + 66f, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - 66f), end = Offset(pos.x, pos.y - 12f), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + 12f), end = Offset(pos.x, pos.y + 66f), strokeWidth = 4.5f)

            drawCircle(color = color, radius = 42f, center = pos, style = Stroke(width = 3.5f))
            drawCircle(color = color.copy(alpha = 0.6f), radius = 18f, center = pos, style = Stroke(width = 2f))
            drawCircle(color = color, radius = 6f, center = pos)
            drawLine(color = color, start = Offset(pos.x - 66f, pos.y), end = Offset(pos.x - 12f, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x + 12f, pos.y), end = Offset(pos.x + 66f, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - 66f), end = Offset(pos.x, pos.y - 12f), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y + 12f), end = Offset(pos.x, pos.y + 66f), strokeWidth = 2.5f)
        }
        CalibrationDotStyle.MINIMALIST_PIN -> {
            drawCircle(color = shadowColor, radius = 36f, center = pos, style = Stroke(width = 5.5f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)

            drawCircle(color = color, radius = 36f, center = pos, style = Stroke(width = 3.5f))
            drawCircle(color = color, radius = 5f, center = pos)
        }
        CalibrationDotStyle.CORNER_BRACKETS -> {
            val b = 38f
            val arm = 18f
            val bPath = Path().apply {
                moveTo(pos.x - b, pos.y - b + arm)
                lineTo(pos.x - b, pos.y - b)
                lineTo(pos.x - b + arm, pos.y - b)

                moveTo(pos.x + b - arm, pos.y - b)
                lineTo(pos.x + b, pos.y - b)
                lineTo(pos.x + b, pos.y - b + arm)

                moveTo(pos.x + b, pos.y + b - arm)
                lineTo(pos.x + b, pos.y + b)
                lineTo(pos.x + b - arm, pos.y + b)

                moveTo(pos.x - b + arm, pos.y + b)
                lineTo(pos.x - b, pos.y + b)
                lineTo(pos.x - b, pos.y + b - arm)
            }
            drawPath(path = bPath, color = shadowColor, style = Stroke(width = 5.5f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)

            drawPath(path = bPath, color = color, style = Stroke(width = 3.5f))
            drawCircle(color = color, radius = 5f, center = pos)
        }
        CalibrationDotStyle.DIAMOND_CROSSHAIR -> {
            val r = 40f
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor, style = Stroke(width = 5.5f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)
            drawLine(color = shadowColor, start = Offset(pos.x - 24f, pos.y), end = Offset(pos.x + 24f, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - 24f), end = Offset(pos.x, pos.y + 24f), strokeWidth = 4.5f)

            drawPath(path = dPath, color = color, style = Stroke(width = 3.5f))
            drawCircle(color = color, radius = 5f, center = pos)
            drawLine(color = color, start = Offset(pos.x - 24f, pos.y), end = Offset(pos.x + 24f, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - 24f), end = Offset(pos.x, pos.y + 24f), strokeWidth = 2.5f)
        }
        CalibrationDotStyle.BULLSEYE_RING -> {
            drawCircle(color = shadowColor, radius = 44f, center = pos, style = Stroke(width = 5.5f))
            drawCircle(color = shadowColor, radius = 22f, center = pos, style = Stroke(width = 4.5f))
            drawCircle(color = shadowColor, radius = 9f, center = pos)

            drawCircle(color = color, radius = 44f, center = pos, style = Stroke(width = 3.5f))
            drawCircle(color = color, radius = 22f, center = pos, style = Stroke(width = 2.5f))
            drawCircle(color = color, radius = 6f, center = pos)
        }
        CalibrationDotStyle.OCTAGON_GRID -> {
            val r = 40f
            val a = r * 0.414f
            val octPath = Path().apply {
                moveTo(pos.x - a, pos.y - r)
                lineTo(pos.x + a, pos.y - r)
                lineTo(pos.x + r, pos.y - a)
                lineTo(pos.x + r, pos.y + a)
                lineTo(pos.x + a, pos.y + r)
                lineTo(pos.x - a, pos.y + r)
                lineTo(pos.x - r, pos.y + a)
                lineTo(pos.x - r, pos.y - a)
                close()
            }
            drawPath(path = octPath, color = shadowColor, style = Stroke(width = 5.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 4.5f)

            drawPath(path = octPath, color = color, style = Stroke(width = 3.5f))
            drawLine(color = color, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 2.5f)
            drawCircle(color = color, radius = 5f, center = pos)
        }
        CalibrationDotStyle.CROSS_HAIR_BOX -> {
            val b = 32f
            val ext = 52f
            val boxRect = Rect(pos.x - b, pos.y - b, pos.x + b, pos.y + b)
            drawRoundRect(color = shadowColor, topLeft = boxRect.topLeft, size = boxRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 5.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = 4.5f)

            drawRoundRect(color = color, topLeft = boxRect.topLeft, size = boxRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 3.5f))
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = 2.5f)
            drawCircle(color = color, radius = 5f, center = pos)
        }
    }
}

fun DrawScope.drawAimDotPoint(
    pos: Offset,
    style: AimDotStyle,
    color: Color,
    shadowColor: Color,
    isActiveGroup: Boolean
) {
    val swActive = if (isActiveGroup) 2f else 1f
    when (style) {
        AimDotStyle.SCOPE_DIAMOND -> {
            val r = 48f
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor, style = Stroke(width = 4f + swActive * 2f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)
            drawLine(color = shadowColor, start = Offset(pos.x - 72f, pos.y), end = Offset(pos.x - 18f, pos.y), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x + 18f, pos.y), end = Offset(pos.x + 72f, pos.y), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - 72f), end = Offset(pos.x, pos.y - 18f), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + 18f), end = Offset(pos.x, pos.y + 72f), strokeWidth = 4.5f + swActive)

            drawPath(path = dPath, color = color, style = Stroke(width = 2f + swActive))
            drawCircle(color = color, radius = 6f, center = pos)
            drawLine(color = color, start = Offset(pos.x - 72f, pos.y), end = Offset(pos.x - 18f, pos.y), strokeWidth = 2.5f + swActive * 0.5f)
            drawLine(color = color, start = Offset(pos.x + 18f, pos.y), end = Offset(pos.x + 72f, pos.y), strokeWidth = 2.5f + swActive * 0.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - 72f), end = Offset(pos.x, pos.y - 18f), strokeWidth = 2.5f + swActive * 0.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y + 18f), end = Offset(pos.x, pos.y + 72f), strokeWidth = 2.5f + swActive * 0.5f)
        }
        AimDotStyle.MIL_DOT_CROSSHAIR -> {
            val gap = 16f
            val outer = 64f
            drawLine(color = shadowColor, start = Offset(pos.x - outer, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = 6f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + outer, pos.y), strokeWidth = 6f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - outer), end = Offset(pos.x, pos.y - gap), strokeWidth = 6f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + outer), strokeWidth = 6f + swActive)
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)

            drawLine(color = color, start = Offset(pos.x - outer, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = 3.5f + swActive)
            drawLine(color = color, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + outer, pos.y), strokeWidth = 3.5f + swActive)
            drawLine(color = color, start = Offset(pos.x, pos.y - outer), end = Offset(pos.x, pos.y - gap), strokeWidth = 3.5f + swActive)
            drawLine(color = color, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + outer), strokeWidth = 3.5f + swActive)
            drawCircle(color = color, radius = 4f, center = pos)
        }
        AimDotStyle.TACTICAL_CHEVRON -> {
            val h = 48f
            val halfW = 36f
            val chevPath = Path().apply {
                moveTo(pos.x, pos.y - h * 0.7f)
                lineTo(pos.x + halfW, pos.y + h * 0.7f)
                lineTo(pos.x + halfW * 0.5f, pos.y + h * 0.7f)
                lineTo(pos.x, pos.y - h * 0.2f)
                lineTo(pos.x - halfW * 0.5f, pos.y + h * 0.7f)
                lineTo(pos.x - halfW, pos.y + h * 0.7f)
                close()
            }
            drawPath(path = chevPath, color = shadowColor)
            drawCircle(color = shadowColor, radius = 6f, center = Offset(pos.x, pos.y - h * 0.7f))

            drawPath(path = chevPath, color = color)
            drawCircle(color = Color.White, radius = 3.5f, center = Offset(pos.x, pos.y - h * 0.7f))
        }
        AimDotStyle.OPEN_CIRCLE -> {
            val r = 44f
            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = 6f + swActive))
            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = 3.5f + swActive))
        }
        AimDotStyle.REFLEX_DOT -> {
            val rOuter = 46f
            drawCircle(color = shadowColor, radius = rOuter, center = pos, style = Stroke(width = 5f))
            drawCircle(color = color.copy(alpha = 0.3f), radius = rOuter, center = pos)
            drawCircle(color = color, radius = rOuter, center = pos, style = Stroke(width = 3f))

            drawCircle(color = shadowColor, radius = 9f, center = pos)
            drawCircle(color = Color(0xFFFF1744), radius = 6.5f, center = pos)
            drawCircle(color = Color.White, radius = 2.5f, center = pos)
        }
        AimDotStyle.HOLO_RING_CROSS -> {
            val rOuter = 48f
            val tickExt = 66f
            drawCircle(color = shadowColor, radius = rOuter, center = pos, style = Stroke(width = 5f + swActive))
            drawLine(color = shadowColor, start = Offset(pos.x - tickExt, pos.y), end = Offset(pos.x - rOuter, pos.y), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x + rOuter, pos.y), end = Offset(pos.x + tickExt, pos.y), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - tickExt), end = Offset(pos.x, pos.y - rOuter), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + rOuter), end = Offset(pos.x, pos.y + tickExt), strokeWidth = 4.5f + swActive)
            drawCircle(color = shadowColor, radius = 6f, center = pos)

            drawCircle(color = color, radius = rOuter, center = pos, style = Stroke(width = 3f + swActive))
            drawLine(color = color, start = Offset(pos.x - tickExt, pos.y), end = Offset(pos.x - rOuter, pos.y), strokeWidth = 2.5f + swActive)
            drawLine(color = color, start = Offset(pos.x + rOuter, pos.y), end = Offset(pos.x + tickExt, pos.y), strokeWidth = 2.5f + swActive)
            drawLine(color = color, start = Offset(pos.x, pos.y - tickExt), end = Offset(pos.x, pos.y - rOuter), strokeWidth = 2.5f + swActive)
            drawLine(color = color, start = Offset(pos.x, pos.y + rOuter), end = Offset(pos.x, pos.y + tickExt), strokeWidth = 2.5f + swActive)
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
        AimDotStyle.DUAL_CHEVRON -> {
            val h = 36f
            val halfW = 30f
            val pathTop = Path().apply {
                moveTo(pos.x, pos.y - h * 1.3f)
                lineTo(pos.x + halfW, pos.y - h * 0.2f)
                lineTo(pos.x - halfW, pos.y - h * 0.2f)
                close()
            }
            val pathBot = Path().apply {
                moveTo(pos.x, pos.y + h * 0.1f)
                lineTo(pos.x + halfW, pos.y + h * 1.2f)
                lineTo(pos.x - halfW, pos.y + h * 1.2f)
                close()
            }
            drawPath(path = pathTop, color = shadowColor, style = Stroke(width = 5f + swActive))
            drawPath(path = pathBot, color = shadowColor, style = Stroke(width = 5f + swActive))

            drawPath(path = pathTop, color = color, style = Stroke(width = 3f + swActive))
            drawPath(path = pathBot, color = color, style = Stroke(width = 3f + swActive))
            drawCircle(color = color, radius = 4f, center = Offset(pos.x, pos.y - h * 1.3f))
        }
    }
}

fun DrawScope.drawShotDotPoint(
    pos: Offset,
    style: ShotDotStyle,
    groupColor: Color,
    shadowColor: Color,
    bulletRadiusPixels: Float,
    isActiveGroup: Boolean,
    index: Int,
    groupName: String,
    textMeasurer: TextMeasurer,
    showImpactNumbers: Boolean = true
) {
    val swActive = if (isActiveGroup) 2f else 1f

    when (style) {
        ShotDotStyle.RING_WITH_DOT -> {
            drawCircle(color = shadowColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 3.5f + swActive))
            drawCircle(color = groupColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 2.0f + swActive))
            drawCircle(color = Color.Yellow, radius = 5f, center = pos)
            drawCircle(color = shadowColor, radius = 2f, center = pos)

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(text = numberText, style = LABEL_TEXT_STYLE)
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = PILL_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
        ShotDotStyle.TACTICAL_CROSSHAIR -> {
            val arm = bulletRadiusPixels * 1.4f
            drawCircle(color = shadowColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 3.5f + swActive))
            drawLine(color = shadowColor, start = Offset(pos.x - arm, pos.y), end = Offset(pos.x + arm, pos.y), strokeWidth = 3.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - arm), end = Offset(pos.x, pos.y + arm), strokeWidth = 3.5f + swActive)

            drawCircle(color = groupColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 2.0f + swActive))
            drawLine(color = groupColor, start = Offset(pos.x - arm, pos.y), end = Offset(pos.x + arm, pos.y), strokeWidth = 2.0f + swActive)
            drawLine(color = groupColor, start = Offset(pos.x, pos.y - arm), end = Offset(pos.x, pos.y + arm), strokeWidth = 2.0f + swActive)
            drawCircle(color = Color.White, radius = 3f, center = pos)

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(text = numberText, style = LABEL_TEXT_STYLE)
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = PILL_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
        ShotDotStyle.SOLID_BULLET_HOLE -> {
            drawCircle(color = shadowColor, radius = bulletRadiusPixels + 2f, center = pos)
            drawCircle(color = Color(0xFF1B1E28), radius = bulletRadiusPixels, center = pos)
            drawCircle(color = groupColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 2.0f + swActive))

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(text = numberText, style = LABEL_TEXT_STYLE)
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = PILL_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
        ShotDotStyle.TRIANGLE_POINTER -> {
            val h = bulletRadiusPixels * 1.5f
            val halfW = bulletRadiusPixels * 1.2f
            val triPath = Path().apply {
                moveTo(pos.x, pos.y - h * 0.6f)
                lineTo(pos.x + halfW, pos.y + h * 0.6f)
                lineTo(pos.x - halfW, pos.y + h * 0.6f)
                close()
            }
            drawPath(path = triPath, color = shadowColor, style = Stroke(width = 4f + swActive))
            drawCircle(color = shadowColor, radius = 5f, center = pos)

            drawPath(path = triPath, color = groupColor, style = Stroke(width = 2.5f + swActive))
            drawCircle(color = Color.Yellow, radius = 3f, center = pos)

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(text = numberText, style = LABEL_TEXT_STYLE)
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = PILL_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
        ShotDotStyle.NUMBERED_BADGE -> {
            val bw = (32f).coerceAtLeast(32f)
            val bh = (32f).coerceAtLeast(32f)
            val badgeRect = Rect(pos.x - bw / 2f, pos.y - bh / 2f, pos.x + bw / 2f, pos.y + bh / 2f)

            drawRoundRect(color = shadowColor, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = BADGE_BG_COLOR, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = groupColor, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 2.0f + swActive))

            if (showImpactNumbers) {
                val numberText = "${index + 1}"
                val labelLayout = textMeasurer.measure(text = numberText, style = BADGE_TEXT_STYLE)
                val textX = pos.x - labelLayout.size.width / 2f
                val textY = pos.y - labelLayout.size.height / 2f
                drawText(textLayoutResult = labelLayout, topLeft = Offset(textX, textY))
            }
        }
        ShotDotStyle.DIAMOND_BADGE -> {
            val r = bulletRadiusPixels * 1.4f
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor)
            drawPath(path = dPath, color = BADGE_BG_COLOR)
            drawPath(path = dPath, color = groupColor, style = Stroke(width = 2.0f + swActive))

            if (showImpactNumbers) {
                val numberText = "${index + 1}"
                val labelLayout = textMeasurer.measure(text = numberText, style = LABEL_TEXT_STYLE)
                val textX = pos.x - labelLayout.size.width / 2f
                val textY = pos.y - labelLayout.size.height / 2f
                drawText(textLayoutResult = labelLayout, topLeft = Offset(textX, textY))
            }
        }
        ShotDotStyle.HEXAGON_MARKER -> {
            val r = bulletRadiusPixels * 1.3f
            val dx = r * 0.866f
            val dy = r * 0.5f
            val hexPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + dx, pos.y - dy)
                lineTo(pos.x + dx, pos.y + dy)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - dx, pos.y + dy)
                lineTo(pos.x - dx, pos.y - dy)
                close()
            }
            drawPath(path = hexPath, color = shadowColor, style = Stroke(width = 4f + swActive))
            drawCircle(color = shadowColor, radius = 5f, center = pos)

            drawPath(path = hexPath, color = groupColor, style = Stroke(width = 2.5f + swActive))
            drawCircle(color = Color.Yellow, radius = 3f, center = pos)

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(text = numberText, style = LABEL_TEXT_STYLE)
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = PILL_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
    }
}

fun DrawScope.drawMoaDotPoint(
    pos: Offset,
    style: MoaDotStyle,
    color: Color,
    shadowColor: Color
) {
    when (style) {
        MoaDotStyle.MPI_CROSSHAIR_RING -> {
            val r = 24f
            val ext = 36f
            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = 4.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = 3.5f)

            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = 2.5f))
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = 1.8f)
            drawCircle(color = color, radius = 4f, center = pos)
        }
        MoaDotStyle.TARGET_BULLSEYE -> {
            val r1 = 26f
            val r2 = 12f
            drawCircle(color = shadowColor, radius = r1, center = pos, style = Stroke(width = 4.5f))
            drawCircle(color = shadowColor, radius = r2, center = pos)

            drawCircle(color = color, radius = r1, center = pos, style = Stroke(width = 2.5f))
            drawCircle(color = color, radius = r2, center = pos)
            drawCircle(color = Color.White, radius = 3f, center = pos)
        }
        MoaDotStyle.CONCENTRIC_CIRCLES -> {
            val r1 = 28f
            val r2 = 16f
            val r3 = 6f
            drawCircle(color = shadowColor, radius = r1, center = pos, style = Stroke(width = 4.5f))
            drawCircle(color = shadowColor, radius = r2, center = pos, style = Stroke(width = 3.5f))
            drawCircle(color = shadowColor, radius = r3, center = pos)

            drawCircle(color = color, radius = r1, center = pos, style = Stroke(width = 2.5f))
            drawCircle(color = color, radius = r2, center = pos, style = Stroke(width = 1.8f))
            drawCircle(color = color, radius = r3, center = pos)
        }
        MoaDotStyle.TACTICAL_DIAMOND -> {
            val r = 26f
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor, style = Stroke(width = 4.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 3.5f)

            drawPath(path = dPath, color = color, style = Stroke(width = 2.5f))
            drawLine(color = color, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 1.8f)
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
        MoaDotStyle.STAR_RETICLE -> {
            val r = 28f
            val rInner = 10f
            drawCircle(color = shadowColor, radius = rInner, center = pos, style = Stroke(width = 3.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x - r * 0.707f, pos.y - r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y + r * 0.707f), strokeWidth = 3f)
            drawLine(color = shadowColor, start = Offset(pos.x - r * 0.707f, pos.y + r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y - r * 0.707f), strokeWidth = 3f)

            drawCircle(color = color, radius = rInner, center = pos, style = Stroke(width = 2f))
            drawLine(color = color, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x - r * 0.707f, pos.y - r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y + r * 0.707f), strokeWidth = 1.5f)
            drawLine(color = color, start = Offset(pos.x - r * 0.707f, pos.y + r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y - r * 0.707f), strokeWidth = 1.5f)
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
        MoaDotStyle.QUAD_TICK_CIRCLE -> {
            val r = 24f
            val ext = 36f
            val gap = 14f
            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = 4.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y - gap), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + ext), strokeWidth = 3.5f)

            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = 2.5f))
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y - gap), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + ext), strokeWidth = 1.8f)
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
        MoaDotStyle.DELTA_CENTER -> {
            val h = 28f
            val halfW = 22f
            val deltaPath = Path().apply {
                moveTo(pos.x, pos.y + h * 0.6f)
                lineTo(pos.x + halfW, pos.y - h * 0.5f)
                lineTo(pos.x - halfW, pos.y - h * 0.5f)
                close()
            }
            drawPath(path = deltaPath, color = shadowColor, style = Stroke(width = 4.5f))
            drawCircle(color = shadowColor, radius = 4f, center = pos)

            drawPath(path = deltaPath, color = color, style = Stroke(width = 2.5f))
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
    }
}

