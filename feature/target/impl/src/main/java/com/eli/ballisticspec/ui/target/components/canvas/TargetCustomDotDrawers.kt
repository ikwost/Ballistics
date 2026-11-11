package com.eli.ballisticspec.ui.target.components.canvas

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
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.MoaDotStyle
import com.eli.ballisticspec.core.model.ShotDotStyle

private val PILL_BG_COLOR = com.eli.ballisticspec.core.designsystem.ui.theme.CanvasPillBackground
private val BADGE_BG_COLOR = com.eli.ballisticspec.core.designsystem.ui.theme.CanvasBadgeBackground

fun DrawScope.drawCalibrationDotPoint(
    pos: Offset,
    style: CalibrationDotStyle,
    color: Color,
    shadowColor: Color,
    scale: Float = 1.0f,
    direction: Offset = Offset(1f, 0f)
) {
    val s = scale.coerceIn(0.05f, 2.0f)
    when (style) {
        CalibrationDotStyle.CALIPER_ARROW -> {
            val dirLen = kotlin.math.hypot(direction.x.toDouble(), direction.y.toDouble()).toFloat()
            val dir = if (dirLen > 0.001f) {
                Offset(direction.x / dirLen, direction.y / dirLen)
            } else {
                Offset(1f, 0f)
            }
            val perp = Offset(-dir.y, dir.x)

            val datumLen = 44f * s
            val gap = 5f * s
            val arrowLen = 26f * s
            val arrowHalfW = 18f * s
            val tailLen = 20f * s
            val rCenter = (2.5f * s).coerceAtLeast(1.2f)
            val rCenterShadow = (4.5f * s).coerceAtLeast(1.8f)

            val sw = (3.5f * s).coerceAtLeast(0.8f)
            val swShadow = (5.5f * s).coerceAtLeast(1.2f)
            val swLine = (2.5f * s).coerceAtLeast(0.8f)
            val swLineShadow = (4.5f * s).coerceAtLeast(1.0f)

            val apex = pos - dir * (gap * 0.8f)
            val wing1 = apex - dir * arrowLen + perp * arrowHalfW
            val wing2 = apex - dir * arrowLen - perp * arrowHalfW
            val tailStart = apex - dir * (arrowLen + tailLen)
            val arrowBaseCenter = apex - dir * arrowLen

            val arrowPath = Path().apply {
                moveTo(wing1.x, wing1.y)
                lineTo(apex.x, apex.y)
                lineTo(wing2.x, wing2.y)
                close()
            }

            // Shadow pass
            drawLine(color = shadowColor, start = pos - perp * datumLen, end = pos - perp * gap, strokeWidth = swShadow)
            drawLine(color = shadowColor, start = pos + perp * gap, end = pos + perp * datumLen, strokeWidth = swShadow)
            drawLine(color = shadowColor, start = tailStart, end = arrowBaseCenter, strokeWidth = swLineShadow)
            drawPath(path = arrowPath, color = shadowColor, style = Stroke(width = swShadow))
            drawPath(path = arrowPath, color = shadowColor)
            drawCircle(color = shadowColor, radius = rCenterShadow, center = pos)

            // Color pass
            drawLine(color = color, start = pos - perp * datumLen, end = pos - perp * gap, strokeWidth = sw)
            drawLine(color = color, start = pos + perp * gap, end = pos + perp * datumLen, strokeWidth = sw)
            drawLine(color = color, start = tailStart, end = arrowBaseCenter, strokeWidth = swLine)
            drawPath(path = arrowPath, color = color)
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        CalibrationDotStyle.PRECISION_RETICULE -> {
            val r1 = 42f * s
            val r2 = 18f * s
            val rCenterShadow = (7.5f * s).coerceAtLeast(1.8f)
            val rCenter = (6f * s).coerceAtLeast(1.2f)
            val swOuterShadow = (6f * s).coerceAtLeast(1.2f)
            val swOuter = (3.5f * s).coerceAtLeast(0.8f)
            val swInnerShadow = (4f * s).coerceAtLeast(1.0f)
            val swInner = (2f * s).coerceAtLeast(0.8f)
            val swCrossShadow = (4.5f * s).coerceAtLeast(1.0f)
            val swCross = (2.5f * s).coerceAtLeast(0.8f)
            val crossExt = 66f * s
            val crossGap = 12f * s

            drawCircle(color = shadowColor, radius = r1, center = pos, style = Stroke(width = swOuterShadow))
            drawCircle(color = shadowColor, radius = r2, center = pos, style = Stroke(width = swInnerShadow))
            drawCircle(color = shadowColor, radius = rCenterShadow, center = pos)
            drawLine(color = shadowColor, start = Offset(pos.x - crossExt, pos.y), end = Offset(pos.x - crossGap, pos.y), strokeWidth = swCrossShadow)
            drawLine(color = shadowColor, start = Offset(pos.x + crossGap, pos.y), end = Offset(pos.x + crossExt, pos.y), strokeWidth = swCrossShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - crossExt), end = Offset(pos.x, pos.y - crossGap), strokeWidth = swCrossShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + crossGap), end = Offset(pos.x, pos.y + crossExt), strokeWidth = swCrossShadow)

            drawCircle(color = color, radius = r1, center = pos, style = Stroke(width = swOuter))
            drawCircle(color = color.copy(alpha = 0.6f), radius = r2, center = pos, style = Stroke(width = swInner))
            drawCircle(color = color, radius = rCenter, center = pos)
            drawLine(color = color, start = Offset(pos.x - crossExt, pos.y), end = Offset(pos.x - crossGap, pos.y), strokeWidth = swCross)
            drawLine(color = color, start = Offset(pos.x + crossGap, pos.y), end = Offset(pos.x + crossExt, pos.y), strokeWidth = swCross)
            drawLine(color = color, start = Offset(pos.x, pos.y - crossExt), end = Offset(pos.x, pos.y - crossGap), strokeWidth = swCross)
            drawLine(color = color, start = Offset(pos.x, pos.y + crossGap), end = Offset(pos.x, pos.y + crossExt), strokeWidth = swCross)
        }
        CalibrationDotStyle.MINIMALIST_PIN -> {
            val r = 36f * s
            val rCenterShadow = (7.5f * s).coerceAtLeast(1.8f)
            val rCenter = (5f * s).coerceAtLeast(1.2f)
            val swShadow = (5.5f * s).coerceAtLeast(1.2f)
            val sw = (3.5f * s).coerceAtLeast(0.8f)

            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = swShadow))
            drawCircle(color = shadowColor, radius = rCenterShadow, center = pos)

            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = sw))
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        CalibrationDotStyle.CORNER_BRACKETS -> {
            val b = 38f * s
            val arm = 18f * s
            val rCenterShadow = (7.5f * s).coerceAtLeast(1.8f)
            val rCenter = (5f * s).coerceAtLeast(1.2f)
            val swShadow = (5.5f * s).coerceAtLeast(1.2f)
            val sw = (3.5f * s).coerceAtLeast(0.8f)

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
            drawPath(path = bPath, color = shadowColor, style = Stroke(width = swShadow))
            drawCircle(color = shadowColor, radius = rCenterShadow, center = pos)

            drawPath(path = bPath, color = color, style = Stroke(width = sw))
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        CalibrationDotStyle.DIAMOND_CROSSHAIR -> {
            val r = 40f * s
            val arm = 24f * s
            val rCenterShadow = (7.5f * s).coerceAtLeast(1.8f)
            val rCenter = (5f * s).coerceAtLeast(1.2f)
            val swShadow = (5.5f * s).coerceAtLeast(1.2f)
            val sw = (3.5f * s).coerceAtLeast(0.8f)
            val swLineShadow = (4.5f * s).coerceAtLeast(1.0f)
            val swLine = (2.5f * s).coerceAtLeast(0.8f)

            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor, style = Stroke(width = swShadow))
            drawCircle(color = shadowColor, radius = rCenterShadow, center = pos)
            drawLine(color = shadowColor, start = Offset(pos.x - arm, pos.y), end = Offset(pos.x + arm, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - arm), end = Offset(pos.x, pos.y + arm), strokeWidth = swLineShadow)

            drawPath(path = dPath, color = color, style = Stroke(width = sw))
            drawCircle(color = color, radius = rCenter, center = pos)
            drawLine(color = color, start = Offset(pos.x - arm, pos.y), end = Offset(pos.x + arm, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y - arm), end = Offset(pos.x, pos.y + arm), strokeWidth = swLine)
        }
        CalibrationDotStyle.BULLSEYE_RING -> {
            val r1 = 44f * s
            val r2 = 22f * s
            val rCenterShadow = (9f * s).coerceAtLeast(2.0f)
            val rCenter = (6f * s).coerceAtLeast(1.4f)
            val swOuterShadow = (5.5f * s).coerceAtLeast(1.2f)
            val swOuter = (3.5f * s).coerceAtLeast(0.8f)
            val swInnerShadow = (4.5f * s).coerceAtLeast(1.0f)
            val swInner = (2.5f * s).coerceAtLeast(0.8f)

            drawCircle(color = shadowColor, radius = r1, center = pos, style = Stroke(width = swOuterShadow))
            drawCircle(color = shadowColor, radius = r2, center = pos, style = Stroke(width = swInnerShadow))
            drawCircle(color = shadowColor, radius = rCenterShadow, center = pos)

            drawCircle(color = color, radius = r1, center = pos, style = Stroke(width = swOuter))
            drawCircle(color = color, radius = r2, center = pos, style = Stroke(width = swInner))
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        CalibrationDotStyle.OCTAGON_GRID -> {
            val r = 40f * s
            val a = r * 0.414f
            val rCenter = (5f * s).coerceAtLeast(1.2f)
            val swShadow = (5.5f * s).coerceAtLeast(1.2f)
            val sw = (3.5f * s).coerceAtLeast(0.8f)
            val swLineShadow = (4.5f * s).coerceAtLeast(1.0f)
            val swLine = (2.5f * s).coerceAtLeast(0.8f)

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
            drawPath(path = octPath, color = shadowColor, style = Stroke(width = swShadow))
            drawLine(color = shadowColor, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = swLineShadow)

            drawPath(path = octPath, color = color, style = Stroke(width = sw))
            drawLine(color = color, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = swLine)
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        CalibrationDotStyle.CROSS_HAIR_BOX -> {
            val b = 32f * s
            val ext = 52f * s
            val rCenter = (5f * s).coerceAtLeast(1.2f)
            val swShadow = (5.5f * s).coerceAtLeast(1.2f)
            val sw = (3.5f * s).coerceAtLeast(0.8f)
            val swLineShadow = (4.5f * s).coerceAtLeast(1.0f)
            val swLine = (2.5f * s).coerceAtLeast(0.8f)
            val boxCorner = (6f * s).coerceAtLeast(2f)

            val boxRect = Rect(pos.x - b, pos.y - b, pos.x + b, pos.y + b)
            drawRoundRect(color = shadowColor, topLeft = boxRect.topLeft, size = boxRect.size, cornerRadius = CornerRadius(boxCorner, boxCorner), style = Stroke(width = swShadow))
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = swLineShadow)

            drawRoundRect(color = color, topLeft = boxRect.topLeft, size = boxRect.size, cornerRadius = CornerRadius(boxCorner, boxCorner), style = Stroke(width = sw))
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = swLine)
            drawCircle(color = color, radius = rCenter, center = pos)
        }
    }
}

fun DrawScope.drawAimDotPoint(
    pos: Offset,
    style: AimDotStyle,
    color: Color,
    shadowColor: Color,
    isActiveGroup: Boolean,
    scale: Float = 1.0f
) {
    val s = scale.coerceIn(0.05f, 2.0f)
    val swActive = if (isActiveGroup) 2f * s else 1f * s
    when (style) {
        AimDotStyle.SCOPE_DIAMOND -> {
            val r = 48f * s
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            val swShadow = (4f * s + swActive * 2f).coerceAtLeast(1.2f)
            val swColor = (2f * s + swActive).coerceAtLeast(0.8f)
            val swLineShadow = (4.5f * s + swActive).coerceAtLeast(1.0f)
            val swLine = (2.5f * s + swActive * 0.5f).coerceAtLeast(0.8f)
            val ext = 72f * s
            val gap = 18f * s
            val rCenterShadow = (7.5f * s).coerceAtLeast(1.8f)
            val rCenter = (6f * s).coerceAtLeast(1.2f)

            drawPath(path = dPath, color = shadowColor, style = Stroke(width = swShadow))
            drawCircle(color = shadowColor, radius = rCenterShadow, center = pos)
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y - gap), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + ext), strokeWidth = swLineShadow)

            drawPath(path = dPath, color = color, style = Stroke(width = swColor))
            drawCircle(color = color, radius = rCenter, center = pos)
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y - gap), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + ext), strokeWidth = swLine)
        }
        AimDotStyle.MIL_DOT_CROSSHAIR -> {
            val gap = 16f * s
            val outer = 64f * s
            val swShadow = (6f * s + swActive).coerceAtLeast(1.2f)
            val swColor = (3.5f * s + swActive).coerceAtLeast(0.8f)
            val rCenterShadow = (7.5f * s).coerceAtLeast(1.8f)
            val rCenter = (4f * s).coerceAtLeast(1.2f)

            drawLine(color = shadowColor, start = Offset(pos.x - outer, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = swShadow)
            drawLine(color = shadowColor, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + outer, pos.y), strokeWidth = swShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - outer), end = Offset(pos.x, pos.y - gap), strokeWidth = swShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + outer), strokeWidth = swShadow)
            drawCircle(color = shadowColor, radius = rCenterShadow, center = pos)

            drawLine(color = color, start = Offset(pos.x - outer, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = swColor)
            drawLine(color = color, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + outer, pos.y), strokeWidth = swColor)
            drawLine(color = color, start = Offset(pos.x, pos.y - outer), end = Offset(pos.x, pos.y - gap), strokeWidth = swColor)
            drawLine(color = color, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + outer), strokeWidth = swColor)
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        AimDotStyle.TACTICAL_CHEVRON -> {
            val h = 48f * s
            val halfW = 36f * s
            val rShadow = (6f * s).coerceAtLeast(1.5f)
            val rWhite = (3.5f * s).coerceAtLeast(1.0f)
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
            drawCircle(color = shadowColor, radius = rShadow, center = Offset(pos.x, pos.y - h * 0.7f))

            drawPath(path = chevPath, color = color)
            drawCircle(color = Color.White, radius = rWhite, center = Offset(pos.x, pos.y - h * 0.7f))
        }
        AimDotStyle.OPEN_CIRCLE -> {
            val r = 44f * s
            val swShadow = (6f * s + swActive).coerceAtLeast(1.2f)
            val swColor = (3.5f * s + swActive).coerceAtLeast(0.8f)
            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = swShadow))
            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = swColor))
        }
        AimDotStyle.REFLEX_DOT -> {
            val rOuter = 46f * s
            val swShadow = (5f * s).coerceAtLeast(1.2f)
            val swColor = (3f * s).coerceAtLeast(0.8f)
            val rShadow = (9f * s).coerceAtLeast(2.0f)
            val rRed = (6.5f * s).coerceAtLeast(1.5f)
            val rWhite = (2.5f * s).coerceAtLeast(0.8f)

            drawCircle(color = shadowColor, radius = rOuter, center = pos, style = Stroke(width = swShadow))
            drawCircle(color = color.copy(alpha = 0.3f), radius = rOuter, center = pos)
            drawCircle(color = color, radius = rOuter, center = pos, style = Stroke(width = swColor))

            drawCircle(color = shadowColor, radius = rShadow, center = pos)
            drawCircle(color = com.eli.ballisticspec.core.designsystem.ui.theme.CanvasReflexDotRed, radius = rRed, center = pos)
            drawCircle(color = Color.White, radius = rWhite, center = pos)
        }
        AimDotStyle.HOLO_RING_CROSS -> {
            val rOuter = 48f * s
            val tickExt = 66f * s
            val swShadow = (5f * s + swActive).coerceAtLeast(1.2f)
            val swLineShadow = (4.5f * s + swActive).coerceAtLeast(1.0f)
            val swColor = (3f * s + swActive).coerceAtLeast(0.8f)
            val swLine = (2.5f * s + swActive).coerceAtLeast(0.8f)
            val rShadow = (6f * s).coerceAtLeast(1.5f)
            val rColor = (3.5f * s).coerceAtLeast(1.0f)

            drawCircle(color = shadowColor, radius = rOuter, center = pos, style = Stroke(width = swShadow))
            drawLine(color = shadowColor, start = Offset(pos.x - tickExt, pos.y), end = Offset(pos.x - rOuter, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x + rOuter, pos.y), end = Offset(pos.x + tickExt, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - tickExt), end = Offset(pos.x, pos.y - rOuter), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + rOuter), end = Offset(pos.x, pos.y + tickExt), strokeWidth = swLineShadow)
            drawCircle(color = shadowColor, radius = rShadow, center = pos)

            drawCircle(color = color, radius = rOuter, center = pos, style = Stroke(width = swColor))
            drawLine(color = color, start = Offset(pos.x - tickExt, pos.y), end = Offset(pos.x - rOuter, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x + rOuter, pos.y), end = Offset(pos.x + tickExt, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y - tickExt), end = Offset(pos.x, pos.y - rOuter), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y + rOuter), end = Offset(pos.x, pos.y + tickExt), strokeWidth = swLine)
            drawCircle(color = color, radius = rColor, center = pos)
        }
        AimDotStyle.DUAL_CHEVRON -> {
            val h = 36f * s
            val halfW = 30f * s
            val swShadow = (5f * s + swActive).coerceAtLeast(1.2f)
            val swColor = (3f * s + swActive).coerceAtLeast(0.8f)
            val rCenter = (4f * s).coerceAtLeast(1.0f)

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
            drawPath(path = pathTop, color = shadowColor, style = Stroke(width = swShadow))
            drawPath(path = pathBot, color = shadowColor, style = Stroke(width = swShadow))

            drawPath(path = pathTop, color = color, style = Stroke(width = swColor))
            drawPath(path = pathBot, color = color, style = Stroke(width = swColor))
            drawCircle(color = color, radius = rCenter, center = Offset(pos.x, pos.y - h * 1.3f))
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
    showImpactNumbers: Boolean = true,
    scale: Float = 1.0f
) {
    val r = bulletRadiusPixels.coerceAtLeast(4f)
    val s = scale.coerceIn(0.05f, 2.0f)
    val swActive = if (isActiveGroup) 1.5f * s else 0.8f * s
    val swColor = (1.5f * s + swActive).coerceAtLeast(0.8f)
    val swShadow = swColor + 1.2f * s

    val labelTextStyle = com.eli.ballisticspec.core.designsystem.ui.theme.CanvasImpactLabelBaseStyle.copy(fontSize = (11f * s).sp)
    val badgeTextStyle = com.eli.ballisticspec.core.designsystem.ui.theme.CanvasImpactLabelBaseStyle.copy(fontSize = (10f * s).sp)

    val pillClearance = r + 8f * s
    val pillPadH = 6f * s
    val pillPadV = 2f * s
    val corner = (5f * s).coerceAtLeast(1.5f)
    val swPill = (1.0f * s).coerceAtLeast(0.6f)

    val drawImpactNumberPill: (Offset) -> Unit = { pillTopLeft ->
        if (showImpactNumbers) {
            val numberText = "$groupName${index + 1}"
            val labelLayout = textMeasurer.measure(text = numberText, style = labelTextStyle)
            val pillW = labelLayout.size.width + pillPadH * 2f
            val pillH = labelLayout.size.height + pillPadV * 2f
            val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)

            drawRoundRect(color = PILL_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(corner, corner))
            drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(corner, corner), style = Stroke(width = swPill))
            drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + pillPadH, pillRect.top + pillPadV))
        }
    }

    when (style) {
        ShotDotStyle.RING_WITH_DOT -> {
            val rYellow = (r * 0.25f).coerceIn(2f * s, 4f * s)
            val rCenterShadow = (rYellow * 0.5f).coerceAtLeast(0.6f)

            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = swShadow))
            drawCircle(color = groupColor, radius = r, center = pos, style = Stroke(width = swColor))
            drawCircle(color = Color.Yellow, radius = rYellow, center = pos)
            drawCircle(color = shadowColor, radius = rCenterShadow, center = pos)

            drawImpactNumberPill(Offset(pos.x + pillClearance, pos.y - pillClearance))
        }
        ShotDotStyle.TACTICAL_CROSSHAIR -> {
            val arm = r * 1.3f
            val rCenter = (2.5f * s).coerceAtLeast(0.8f)

            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = swShadow))
            drawLine(color = shadowColor, start = Offset(pos.x - arm, pos.y), end = Offset(pos.x + arm, pos.y), strokeWidth = swShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - arm), end = Offset(pos.x, pos.y + arm), strokeWidth = swShadow)

            drawCircle(color = groupColor, radius = r, center = pos, style = Stroke(width = swColor))
            drawLine(color = groupColor, start = Offset(pos.x - arm, pos.y), end = Offset(pos.x + arm, pos.y), strokeWidth = swColor)
            drawLine(color = groupColor, start = Offset(pos.x, pos.y - arm), end = Offset(pos.x, pos.y + arm), strokeWidth = swColor)
            drawCircle(color = Color.White, radius = rCenter, center = pos)

            drawImpactNumberPill(Offset(pos.x + pillClearance, pos.y - pillClearance))
        }
        ShotDotStyle.SOLID_BULLET_HOLE -> {
            drawCircle(color = shadowColor, radius = r + 1.5f * s, center = pos)
            drawCircle(color = com.eli.ballisticspec.core.designsystem.ui.theme.CanvasBulletHoleFill, radius = r, center = pos)
            drawCircle(color = groupColor, radius = r, center = pos, style = Stroke(width = swColor))

            drawImpactNumberPill(Offset(pos.x + r + 8f * s, pos.y - r - 8f * s))
        }
        ShotDotStyle.TRIANGLE_POINTER -> {
            val h = r * 1.4f
            val halfW = r * 0.9f
            val rShadow = (3.5f * s).coerceAtLeast(1.0f)
            val rYellow = (2.0f * s).coerceAtLeast(0.8f)

            val triPath = Path().apply {
                moveTo(pos.x, pos.y - h * 0.6f)
                lineTo(pos.x + halfW, pos.y + h * 0.6f)
                lineTo(pos.x - halfW, pos.y + h * 0.6f)
                close()
            }
            drawPath(path = triPath, color = shadowColor, style = Stroke(width = swShadow))
            drawCircle(color = shadowColor, radius = rShadow, center = pos)

            drawPath(path = triPath, color = groupColor, style = Stroke(width = swColor))
            drawCircle(color = Color.Yellow, radius = rYellow, center = pos)

            drawImpactNumberPill(Offset(pos.x + pillClearance, pos.y - pillClearance))
        }
        ShotDotStyle.NUMBERED_BADGE -> {
            val bw = (r * 1.8f).coerceAtLeast(16f * s)
            val bh = bw
            val badgeRect = Rect(pos.x - bw / 2f, pos.y - bh / 2f, pos.x + bw / 2f, pos.y + bh / 2f)

            drawRoundRect(color = shadowColor, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(corner, corner))
            drawRoundRect(color = BADGE_BG_COLOR, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(corner, corner))
            drawRoundRect(color = groupColor, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(corner, corner), style = Stroke(width = swColor))

            if (showImpactNumbers) {
                val numberText = "${index + 1}"
                val labelLayout = textMeasurer.measure(text = numberText, style = badgeTextStyle)
                val textX = pos.x - labelLayout.size.width / 2f
                val textY = pos.y - labelLayout.size.height / 2f
                drawText(textLayoutResult = labelLayout, topLeft = Offset(textX, textY))
            }
        }
        ShotDotStyle.DIAMOND_BADGE -> {
            val rDiam = r * 1.2f
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - rDiam)
                lineTo(pos.x + rDiam, pos.y)
                lineTo(pos.x, pos.y + rDiam)
                lineTo(pos.x - rDiam, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor)
            drawPath(path = dPath, color = BADGE_BG_COLOR)
            drawPath(path = dPath, color = groupColor, style = Stroke(width = swColor))

            if (showImpactNumbers) {
                val numberText = "${index + 1}"
                val labelLayout = textMeasurer.measure(text = numberText, style = badgeTextStyle)
                val textX = pos.x - labelLayout.size.width / 2f
                val textY = pos.y - labelLayout.size.height / 2f
                drawText(textLayoutResult = labelLayout, topLeft = Offset(textX, textY))
            }
        }
        ShotDotStyle.HEXAGON_MARKER -> {
            val rHex = r * 1.1f
            val dx = rHex * 0.866f
            val dy = rHex * 0.5f
            val rShadow = (3.5f * s).coerceAtLeast(1.0f)
            val rYellow = (2.0f * s).coerceAtLeast(0.8f)

            val hexPath = Path().apply {
                moveTo(pos.x, pos.y - rHex)
                lineTo(pos.x + dx, pos.y - dy)
                lineTo(pos.x + dx, pos.y + dy)
                lineTo(pos.x, pos.y + rHex)
                lineTo(pos.x - dx, pos.y + dy)
                lineTo(pos.x - dx, pos.y - dy)
                close()
            }
            drawPath(path = hexPath, color = shadowColor, style = Stroke(width = swShadow))
            drawCircle(color = shadowColor, radius = rShadow, center = pos)

            drawPath(path = hexPath, color = groupColor, style = Stroke(width = swColor))
            drawCircle(color = Color.Yellow, radius = rYellow, center = pos)

            drawImpactNumberPill(Offset(pos.x + pillClearance, pos.y - pillClearance))
        }
    }
}

fun DrawScope.drawMoaDotPoint(
    pos: Offset,
    style: MoaDotStyle,
    color: Color,
    shadowColor: Color,
    scale: Float = 1.0f
) {
    val s = scale.coerceIn(0.05f, 2.0f)
    when (style) {
        MoaDotStyle.MPI_CROSSHAIR_RING -> {
            val r = 24f * s
            val ext = 36f * s
            val swShadow = (4.5f * s).coerceAtLeast(1.2f)
            val swLineShadow = (3.5f * s).coerceAtLeast(1.0f)
            val swColor = (2.5f * s).coerceAtLeast(0.8f)
            val swLine = (1.8f * s).coerceAtLeast(0.6f)
            val rCenter = (4f * s).coerceAtLeast(1.0f)

            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = swShadow))
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = swLineShadow)

            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = swColor))
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = swLine)
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        MoaDotStyle.TARGET_BULLSEYE -> {
            val r1 = 26f * s
            val r2 = 12f * s
            val swShadow = (4.5f * s).coerceAtLeast(1.2f)
            val swColor = (2.5f * s).coerceAtLeast(0.8f)
            val rWhite = (3f * s).coerceAtLeast(1.0f)

            drawCircle(color = shadowColor, radius = r1, center = pos, style = Stroke(width = swShadow))
            drawCircle(color = shadowColor, radius = r2, center = pos)

            drawCircle(color = color, radius = r1, center = pos, style = Stroke(width = swColor))
            drawCircle(color = color, radius = r2, center = pos)
            drawCircle(color = Color.White, radius = rWhite, center = pos)
        }
        MoaDotStyle.CONCENTRIC_CIRCLES -> {
            val r1 = 28f * s
            val r2 = 16f * s
            val r3 = 6f * s
            val sw1Shadow = (4.5f * s).coerceAtLeast(1.2f)
            val sw2Shadow = (3.5f * s).coerceAtLeast(1.0f)
            val sw1 = (2.5f * s).coerceAtLeast(0.8f)
            val sw2 = (1.8f * s).coerceAtLeast(0.6f)

            drawCircle(color = shadowColor, radius = r1, center = pos, style = Stroke(width = sw1Shadow))
            drawCircle(color = shadowColor, radius = r2, center = pos, style = Stroke(width = sw2Shadow))
            drawCircle(color = shadowColor, radius = r3, center = pos)

            drawCircle(color = color, radius = r1, center = pos, style = Stroke(width = sw1))
            drawCircle(color = color, radius = r2, center = pos, style = Stroke(width = sw2))
            drawCircle(color = color, radius = r3, center = pos)
        }
        MoaDotStyle.TACTICAL_DIAMOND -> {
            val r = 26f * s
            val swShadow = (4.5f * s).coerceAtLeast(1.2f)
            val swLineShadow = (3.5f * s).coerceAtLeast(1.0f)
            val swColor = (2.5f * s).coerceAtLeast(0.8f)
            val swLine = (1.8f * s).coerceAtLeast(0.6f)
            val rCenter = (3.5f * s).coerceAtLeast(1.0f)

            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor, style = Stroke(width = swShadow))
            drawLine(color = shadowColor, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = swLineShadow)

            drawPath(path = dPath, color = color, style = Stroke(width = swColor))
            drawLine(color = color, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = swLine)
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        MoaDotStyle.STAR_RETICULE -> {
            val r = 28f * s
            val rInner = 10f * s
            val swShadow = (3.5f * s).coerceAtLeast(1.0f)
            val swLineShadow = (3f * s).coerceAtLeast(1.0f)
            val swLineDiagShadow = (3f * s).coerceAtLeast(1.0f)
            val swInner = (2f * s).coerceAtLeast(0.8f)
            val swLine = (1.8f * s).coerceAtLeast(0.6f)
            val swLineDiag = (1.5f * s).coerceAtLeast(0.6f)
            val rCenter = (3.5f * s).coerceAtLeast(1.0f)

            drawCircle(color = shadowColor, radius = rInner, center = pos, style = Stroke(width = swShadow))
            drawLine(color = shadowColor, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x - r * 0.707f, pos.y - r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y + r * 0.707f), strokeWidth = swLineDiagShadow)
            drawLine(color = shadowColor, start = Offset(pos.x - r * 0.707f, pos.y + r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y - r * 0.707f), strokeWidth = swLineDiagShadow)

            drawCircle(color = color, radius = rInner, center = pos, style = Stroke(width = swInner))
            drawLine(color = color, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x - r * 0.707f, pos.y - r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y + r * 0.707f), strokeWidth = swLineDiag)
            drawLine(color = color, start = Offset(pos.x - r * 0.707f, pos.y + r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y - r * 0.707f), strokeWidth = swLineDiag)
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        MoaDotStyle.QUAD_TICK_CIRCLE -> {
            val r = 24f * s
            val ext = 36f * s
            val gap = 14f * s
            val swShadow = (4.5f * s).coerceAtLeast(1.2f)
            val swLineShadow = (3.5f * s).coerceAtLeast(1.0f)
            val swColor = (2.5f * s).coerceAtLeast(0.8f)
            val swLine = (1.8f * s).coerceAtLeast(0.6f)
            val rCenter = (3.5f * s).coerceAtLeast(1.0f)

            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = swShadow))
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y - gap), strokeWidth = swLineShadow)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + ext), strokeWidth = swLineShadow)

            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = swColor))
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y - gap), strokeWidth = swLine)
            drawLine(color = color, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + ext), strokeWidth = swLine)
            drawCircle(color = color, radius = rCenter, center = pos)
        }
        MoaDotStyle.DELTA_CENTER -> {
            val h = 28f * s
            val halfW = 22f * s
            val swShadow = (4.5f * s).coerceAtLeast(1.2f)
            val swColor = (2.5f * s).coerceAtLeast(0.8f)
            val rShadow = (4f * s).coerceAtLeast(1.2f)
            val rColor = (3.5f * s).coerceAtLeast(1.0f)

            val deltaPath = Path().apply {
                moveTo(pos.x, pos.y + h * 0.6f)
                lineTo(pos.x + halfW, pos.y - h * 0.5f)
                lineTo(pos.x - halfW, pos.y - h * 0.5f)
                close()
            }
            drawPath(path = deltaPath, color = shadowColor, style = Stroke(width = swShadow))
            drawCircle(color = shadowColor, radius = rShadow, center = pos)

            drawPath(path = deltaPath, color = color, style = Stroke(width = swColor))
            drawCircle(color = color, radius = rColor, center = pos)
        }
    }
}
