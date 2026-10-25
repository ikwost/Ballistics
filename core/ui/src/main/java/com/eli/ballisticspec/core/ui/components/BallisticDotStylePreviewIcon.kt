package com.eli.ballisticspec.core.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.MoaDotStyle
import com.eli.ballisticspec.core.model.ShotDotStyle

@Composable
fun BallisticCalibrationDotStyleIcon(
    style: CalibrationDotStyle,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF00E5FF),
    size: Dp = 36.dp
) {
    Spacer(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = style.name
                role = Role.Image
            }
            .drawWithCache {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val w = this.size.width
                val shadowColor = Color(0xAA000000)

                val customPath = when (style) {
                    CalibrationDotStyle.CORNER_BRACKETS -> {
                        val b = w * 0.38f
                        val arm = w * 0.16f
                        Path().apply {
                            moveTo(center.x - b, center.y - b + arm)
                            lineTo(center.x - b, center.y - b)
                            lineTo(center.x - b + arm, center.y - b)
                            moveTo(center.x + b - arm, center.y - b)
                            lineTo(center.x + b, center.y - b)
                            lineTo(center.x + b, center.y - b + arm)
                            moveTo(center.x + b, center.y + b - arm)
                            lineTo(center.x + b, center.y + b)
                            lineTo(center.x + b - arm, center.y + b)
                            moveTo(center.x - b + arm, center.y + b)
                            lineTo(center.x - b, center.y + b)
                            lineTo(center.x - b, center.y + b - arm)
                        }
                    }
                    CalibrationDotStyle.DIAMOND_CROSSHAIR -> {
                        val r = w * 0.38f
                        Path().apply {
                            moveTo(center.x, center.y - r)
                            lineTo(center.x + r, center.y)
                            lineTo(center.x, center.y + r)
                            lineTo(center.x - r, center.y)
                            close()
                        }
                    }
                    CalibrationDotStyle.OCTAGON_GRID -> {
                        val r = w * 0.38f
                        val a = r * 0.414f
                        Path().apply {
                            moveTo(center.x - a, center.y - r)
                            lineTo(center.x + a, center.y - r)
                            lineTo(center.x + r, center.y - a)
                            lineTo(center.x + r, center.y + a)
                            lineTo(center.x + a, center.y + r)
                            lineTo(center.x - a, center.y + r)
                            lineTo(center.x - r, center.y + a)
                            lineTo(center.x - r, center.y - a)
                            close()
                        }
                    }
                    else -> null
                }

                onDrawBehind {
                    when (style) {
                        CalibrationDotStyle.CALIPER_ARROW -> {
                            val datumX = center.x + w * 0.08f
                            val datumTop = center.y - w * 0.42f
                            val datumBottom = center.y + w * 0.42f
                            val gap = w * 0.08f
                            val apexX = datumX - w * 0.03f
                            val wingX = apexX - w * 0.24f
                            val wingYDelta = w * 0.20f
                            val tailStartX = apexX - w * 0.42f

                            val arrowPath = Path().apply {
                                moveTo(wingX, center.y - wingYDelta)
                                lineTo(apexX, center.y)
                                lineTo(wingX, center.y + wingYDelta)
                                close()
                            }

                            // Shadow
                            drawLine(shadowColor, start = Offset(datumX, datumTop), end = Offset(datumX, center.y - gap), strokeWidth = 3.5f)
                            drawLine(shadowColor, start = Offset(datumX, center.y + gap), end = Offset(datumX, datumBottom), strokeWidth = 3.5f)
                            drawLine(shadowColor, start = Offset(tailStartX, center.y), end = Offset(wingX, center.y), strokeWidth = 3f)
                            drawPath(arrowPath, shadowColor, style = Stroke(width = 3.5f))
                            drawPath(arrowPath, shadowColor)
                            drawCircle(shadowColor, radius = 4f, center = Offset(datumX, center.y))

                            // Color
                            drawLine(color, start = Offset(datumX, datumTop), end = Offset(datumX, center.y - gap), strokeWidth = 2f)
                            drawLine(color, start = Offset(datumX, center.y + gap), end = Offset(datumX, datumBottom), strokeWidth = 2f)
                            drawLine(color, start = Offset(tailStartX, center.y), end = Offset(wingX, center.y), strokeWidth = 1.5f)
                            drawPath(arrowPath, color)
                            drawCircle(color, radius = 2.5f, center = Offset(datumX, center.y))
                        }
                        CalibrationDotStyle.PRECISION_RETICULE -> {
                            val r1 = w * 0.42f
                            val r2 = w * 0.20f
                            drawCircle(shadowColor, radius = r1, center = center, style = Stroke(width = 3.5f))
                            drawCircle(shadowColor, radius = r2, center = center, style = Stroke(width = 2.5f))
                            drawCircle(shadowColor, radius = 4f, center = center)
                            drawLine(shadowColor, start = Offset(center.x - w * 0.48f, center.y), end = Offset(center.x - r2, center.y), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x + r2, center.y), end = Offset(center.x + w * 0.48f, center.y), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x, center.y - w * 0.48f), end = Offset(center.x, center.y - r2), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x, center.y + r2), end = Offset(center.x, center.y + w * 0.48f), strokeWidth = 3f)

                            drawCircle(color, radius = r1, center = center, style = Stroke(width = 2f))
                            drawCircle(color.copy(alpha = 0.6f), radius = r2, center = center, style = Stroke(width = 1.5f))
                            drawCircle(color, radius = 2.5f, center = center)
                            drawLine(color, start = Offset(center.x - w * 0.48f, center.y), end = Offset(center.x - r2, center.y), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x + r2, center.y), end = Offset(center.x + w * 0.48f, center.y), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x, center.y - w * 0.48f), end = Offset(center.x, center.y - r2), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x, center.y + r2), end = Offset(center.x, center.y + w * 0.48f), strokeWidth = 1.5f)
                        }
                        CalibrationDotStyle.MINIMALIST_PIN -> {
                            val r = w * 0.36f
                            drawCircle(shadowColor, radius = r, center = center, style = Stroke(width = 3.5f))
                            drawCircle(shadowColor, radius = 4f, center = center)

                            drawCircle(color, radius = r, center = center, style = Stroke(width = 2f))
                            drawCircle(color, radius = 2.5f, center = center)
                        }
                        CalibrationDotStyle.CORNER_BRACKETS -> {
                            if (customPath != null) {
                                drawPath(customPath, shadowColor, style = Stroke(width = 3.5f))
                                drawCircle(shadowColor, radius = 4f, center = center)
                                drawPath(customPath, color, style = Stroke(width = 2f))
                                drawCircle(color, radius = 2.5f, center = center)
                            }
                        }
                        CalibrationDotStyle.DIAMOND_CROSSHAIR -> {
                            val r = w * 0.38f
                            if (customPath != null) {
                                drawPath(customPath, shadowColor, style = Stroke(width = 3.5f))
                                drawCircle(shadowColor, radius = 4f, center = center)
                                drawLine(shadowColor, start = Offset(center.x - r * 0.6f, center.y), end = Offset(center.x + r * 0.6f, center.y), strokeWidth = 3f)
                                drawLine(shadowColor, start = Offset(center.x, center.y - r * 0.6f), end = Offset(center.x, center.y + r * 0.6f), strokeWidth = 3f)

                                drawPath(customPath, color, style = Stroke(width = 2f))
                                drawCircle(color, radius = 2.5f, center = center)
                                drawLine(color, start = Offset(center.x - r * 0.6f, center.y), end = Offset(center.x + r * 0.6f, center.y), strokeWidth = 1.5f)
                                drawLine(color, start = Offset(center.x, center.y - r * 0.6f), end = Offset(center.x, center.y + r * 0.6f), strokeWidth = 1.5f)
                            }
                        }
                        CalibrationDotStyle.BULLSEYE_RING -> {
                            val r1 = w * 0.40f
                            val r2 = w * 0.22f
                            drawCircle(shadowColor, radius = r1, center = center, style = Stroke(width = 3.5f))
                            drawCircle(shadowColor, radius = r2, center = center, style = Stroke(width = 2.5f))
                            drawCircle(shadowColor, radius = 5f, center = center)

                            drawCircle(color, radius = r1, center = center, style = Stroke(width = 2f))
                            drawCircle(color, radius = r2, center = center, style = Stroke(width = 1.5f))
                            drawCircle(color, radius = 3f, center = center)
                        }
                        CalibrationDotStyle.OCTAGON_GRID -> {
                            val r = w * 0.38f
                            if (customPath != null) {
                                drawPath(customPath, shadowColor, style = Stroke(width = 3.5f))
                                drawLine(shadowColor, start = Offset(center.x - r, center.y), end = Offset(center.x + r, center.y), strokeWidth = 3f)
                                drawLine(shadowColor, start = Offset(center.x, center.y - r), end = Offset(center.x, center.y + r), strokeWidth = 3f)

                                drawPath(customPath, color, style = Stroke(width = 2f))
                                drawLine(color, start = Offset(center.x - r, center.y), end = Offset(center.x + r, center.y), strokeWidth = 1.5f)
                                drawLine(color, start = Offset(center.x, center.y - r), end = Offset(center.x, center.y + r), strokeWidth = 1.5f)
                                drawCircle(color, radius = 2.5f, center = center)
                            }
                        }
                        CalibrationDotStyle.CROSS_HAIR_BOX -> {
                            val b = w * 0.30f
                            val ext = w * 0.46f
                            val boxRect = Rect(center.x - b, center.y - b, center.x + b, center.y + b)
                            drawRoundRect(shadowColor, topLeft = boxRect.topLeft, size = boxRect.size, cornerRadius = CornerRadius(4f, 4f), style = Stroke(width = 3.5f))
                            drawLine(shadowColor, start = Offset(center.x - ext, center.y), end = Offset(center.x + ext, center.y), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x, center.y - ext), end = Offset(center.x, center.y + ext), strokeWidth = 3f)

                            drawRoundRect(color, topLeft = boxRect.topLeft, size = boxRect.size, cornerRadius = CornerRadius(4f, 4f), style = Stroke(width = 2f))
                            drawLine(color, start = Offset(center.x - ext, center.y), end = Offset(center.x + ext, center.y), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x, center.y - ext), end = Offset(center.x, center.y + ext), strokeWidth = 1.5f)
                            drawCircle(color, radius = 2.5f, center = center)
                        }
                    }
                }
            }
    )
}

@Composable
fun BallisticAimDotStyleIcon(
    style: AimDotStyle,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFFFD600),
    size: Dp = 36.dp
) {
    Spacer(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = style.name
                role = Role.Image
            }
            .drawWithCache {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val w = this.size.width
                val shadowColor = Color(0xAA000000)

                val cachedPath = when (style) {
                    AimDotStyle.SCOPE_DIAMOND -> {
                        val r = w * 0.32f
                        Path().apply {
                            moveTo(center.x, center.y - r)
                            lineTo(center.x + r, center.y)
                            lineTo(center.x, center.y + r)
                            lineTo(center.x - r, center.y)
                            close()
                        }
                    }
                    AimDotStyle.TACTICAL_CHEVRON -> {
                        val h = w * 0.36f
                        val halfW = w * 0.28f
                        Path().apply {
                            moveTo(center.x, center.y - h * 0.7f)
                            lineTo(center.x + halfW, center.y + h * 0.7f)
                            lineTo(center.x + halfW * 0.5f, center.y + h * 0.7f)
                            lineTo(center.x, center.y - h * 0.2f)
                            lineTo(center.x - halfW * 0.5f, center.y + h * 0.7f)
                            lineTo(center.x - halfW, center.y + h * 0.7f)
                            close()
                        }
                    }
                    AimDotStyle.DUAL_CHEVRON -> {
                        val h = w * 0.28f
                        val halfW = w * 0.24f
                        Path().apply {
                            moveTo(center.x, center.y - h * 1.3f)
                            lineTo(center.x + halfW, center.y - h * 0.2f)
                            lineTo(center.x - halfW, center.y - h * 0.2f)
                            close()
                            moveTo(center.x, center.y + h * 0.1f)
                            lineTo(center.x + halfW, center.y + h * 1.2f)
                            lineTo(center.x - halfW, center.y + h * 1.2f)
                            close()
                        }
                    }
                    else -> null
                }

                onDrawBehind {
                    when (style) {
                        AimDotStyle.SCOPE_DIAMOND -> {
                            val r = w * 0.32f
                            if (cachedPath != null) {
                                drawPath(cachedPath, shadowColor, style = Stroke(width = 3.5f))
                                drawCircle(shadowColor, radius = 4f, center = center)
                                drawLine(shadowColor, start = Offset(center.x - w * 0.46f, center.y), end = Offset(center.x - r * 0.6f, center.y), strokeWidth = 3f)
                                drawLine(shadowColor, start = Offset(center.x + r * 0.6f, center.y), end = Offset(center.x + w * 0.46f, center.y), strokeWidth = 3f)
                                drawLine(shadowColor, start = Offset(center.x, center.y - w * 0.46f), end = Offset(center.x, center.y - r * 0.6f), strokeWidth = 3f)
                                drawLine(shadowColor, start = Offset(center.x, center.y + r * 0.6f), end = Offset(center.x, center.y + w * 0.46f), strokeWidth = 3f)

                                drawPath(cachedPath, color, style = Stroke(width = 2f))
                                drawCircle(color, radius = 2.5f, center = center)
                                drawLine(color, start = Offset(center.x - w * 0.46f, center.y), end = Offset(center.x - r * 0.6f, center.y), strokeWidth = 1.5f)
                                drawLine(color, start = Offset(center.x + r * 0.6f, center.y), end = Offset(center.x + w * 0.46f, center.y), strokeWidth = 1.5f)
                                drawLine(color, start = Offset(center.x, center.y - w * 0.46f), end = Offset(center.x, center.y - r * 0.6f), strokeWidth = 1.5f)
                                drawLine(color, start = Offset(center.x, center.y + r * 0.6f), end = Offset(center.x, center.y + w * 0.46f), strokeWidth = 1.5f)
                            }
                        }
                        AimDotStyle.MIL_DOT_CROSSHAIR -> {
                            val gap = w * 0.12f
                            val outer = w * 0.44f
                            drawLine(shadowColor, start = Offset(center.x - outer, center.y), end = Offset(center.x - gap, center.y), strokeWidth = 4.5f)
                            drawLine(shadowColor, start = Offset(center.x + gap, center.y), end = Offset(center.x + outer, center.y), strokeWidth = 4.5f)
                            drawLine(shadowColor, start = Offset(center.x, center.y - outer), end = Offset(center.x, center.y - gap), strokeWidth = 4.5f)
                            drawLine(shadowColor, start = Offset(center.x, center.y + gap), end = Offset(center.x, center.y + outer), strokeWidth = 4.5f)
                            drawCircle(shadowColor, radius = 4f, center = center)

                            drawLine(color, start = Offset(center.x - outer, center.y), end = Offset(center.x - gap, center.y), strokeWidth = 2.5f)
                            drawLine(color, start = Offset(center.x + gap, center.y), end = Offset(center.x + outer, center.y), strokeWidth = 2.5f)
                            drawLine(color, start = Offset(center.x, center.y - outer), end = Offset(center.x, center.y - gap), strokeWidth = 2.5f)
                            drawLine(color, start = Offset(center.x, center.y + gap), end = Offset(center.x, center.y + outer), strokeWidth = 2.5f)
                            drawCircle(color, radius = 2.5f, center = center)
                        }
                        AimDotStyle.TACTICAL_CHEVRON -> {
                            val h = w * 0.36f
                            if (cachedPath != null) {
                                drawPath(cachedPath, shadowColor)
                                drawCircle(shadowColor, radius = 3.5f, center = Offset(center.x, center.y - h * 0.7f))
                                drawPath(cachedPath, color)
                                drawCircle(Color.White, radius = 2f, center = Offset(center.x, center.y - h * 0.7f))
                            }
                        }
                        AimDotStyle.OPEN_CIRCLE -> {
                            val r = w * 0.38f
                            drawCircle(shadowColor, radius = r, center = center, style = Stroke(width = 4.5f))
                            drawCircle(color, radius = r, center = center, style = Stroke(width = 2.5f))
                        }
                        AimDotStyle.REFLEX_DOT -> {
                            val rOuter = w * 0.38f
                            drawCircle(shadowColor, radius = rOuter, center = center, style = Stroke(width = 3.5f))
                            drawCircle(color.copy(alpha = 0.3f), radius = rOuter, center = center)
                            drawCircle(color, radius = rOuter, center = center, style = Stroke(width = 2f))
                            drawCircle(shadowColor, radius = 6f, center = center)
                            drawCircle(Color(0xFFFF1744), radius = 4.5f, center = center)
                            drawCircle(Color.White, radius = 2f, center = center)
                        }
                        AimDotStyle.HOLO_RING_CROSS -> {
                            val rOuter = w * 0.40f
                            val tickExt = w * 0.48f
                            drawCircle(shadowColor, radius = rOuter, center = center, style = Stroke(width = 3.5f))
                            drawLine(shadowColor, start = Offset(center.x - tickExt, center.y), end = Offset(center.x - rOuter, center.y), strokeWidth = 3.5f)
                            drawLine(shadowColor, start = Offset(center.x + rOuter, center.y), end = Offset(center.x + tickExt, center.y), strokeWidth = 3.5f)
                            drawLine(shadowColor, start = Offset(center.x, center.y - tickExt), end = Offset(center.x, center.y - rOuter), strokeWidth = 3.5f)
                            drawLine(shadowColor, start = Offset(center.x, center.y + rOuter), end = Offset(center.x, center.y + tickExt), strokeWidth = 3.5f)
                            drawCircle(shadowColor, radius = 4f, center = center)

                            drawCircle(color, radius = rOuter, center = center, style = Stroke(width = 2f))
                            drawLine(color, start = Offset(center.x - tickExt, center.y), end = Offset(center.x - rOuter, center.y), strokeWidth = 2f)
                            drawLine(color, start = Offset(center.x + rOuter, center.y), end = Offset(center.x + tickExt, center.y), strokeWidth = 2f)
                            drawLine(color, start = Offset(center.x, center.y - tickExt), end = Offset(center.x, center.y - rOuter), strokeWidth = 2f)
                            drawLine(color, start = Offset(center.x, center.y + rOuter), end = Offset(center.x, center.y + tickExt), strokeWidth = 2f)
                            drawCircle(color, radius = 2.5f, center = center)
                        }
                        AimDotStyle.DUAL_CHEVRON -> {
                            val h = w * 0.28f
                            if (cachedPath != null) {
                                drawPath(cachedPath, shadowColor, style = Stroke(width = 3.5f))
                                drawPath(cachedPath, color, style = Stroke(width = 2f))
                                drawCircle(color, radius = 2.5f, center = Offset(center.x, center.y - h * 1.3f))
                            }
                        }
                    }
                }
            }
    )
}

@Composable
fun BallisticShotDotStyleIcon(
    style: ShotDotStyle,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF00FF66),
    size: Dp = 36.dp
) {
    val textMeasurer = rememberTextMeasurer()

    Spacer(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = style.name
                role = Role.Image
            }
            .drawWithCache {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val w = this.size.width
                val shadowColor = Color(0xAA000000)

                val customPath = when (style) {
                    ShotDotStyle.TRIANGLE_POINTER -> {
                        val h = w * 0.40f
                        val halfW = w * 0.34f
                        Path().apply {
                            moveTo(center.x, center.y - h * 0.6f)
                            lineTo(center.x + halfW, center.y + h * 0.6f)
                            lineTo(center.x - halfW, center.y + h * 0.6f)
                            close()
                        }
                    }
                    ShotDotStyle.DIAMOND_BADGE -> {
                        val r = w * 0.40f
                        Path().apply {
                            moveTo(center.x, center.y - r)
                            lineTo(center.x + r, center.y)
                            lineTo(center.x, center.y + r)
                            lineTo(center.x - r, center.y)
                            close()
                        }
                    }
                    ShotDotStyle.HEXAGON_MARKER -> {
                        val r = w * 0.40f
                        val dx = r * 0.866f
                        val dy = r * 0.5f
                        Path().apply {
                            moveTo(center.x, center.y - r)
                            lineTo(center.x + dx, center.y - dy)
                            lineTo(center.x + dx, center.y + dy)
                            lineTo(center.x, center.y + r)
                            lineTo(center.x - dx, center.y + dy)
                            lineTo(center.x - dx, center.y - dy)
                            close()
                        }
                    }
                    else -> null
                }

                val textLayout = if (style == ShotDotStyle.NUMBERED_BADGE || style == ShotDotStyle.DIAMOND_BADGE) {
                    textMeasurer.measure(
                        text = "1",
                        style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                } else null

                onDrawBehind {
                    when (style) {
                        ShotDotStyle.RING_WITH_DOT -> {
                            val r = w * 0.38f
                            drawCircle(shadowColor, radius = r, center = center, style = Stroke(width = 3.5f))
                            drawCircle(shadowColor, radius = 4f, center = center)

                            drawCircle(color, radius = r, center = center, style = Stroke(width = 2f))
                            drawCircle(Color.Yellow, radius = 3f, center = center)
                            drawCircle(shadowColor, radius = 1.5f, center = center)
                        }
                        ShotDotStyle.TACTICAL_CROSSHAIR -> {
                            val r = w * 0.38f
                            val arm = w * 0.36f
                            drawCircle(shadowColor, radius = r, center = center, style = Stroke(width = 3.5f))
                            drawLine(shadowColor, start = Offset(center.x - arm, center.y), end = Offset(center.x + arm, center.y), strokeWidth = 3.5f)
                            drawLine(shadowColor, start = Offset(center.x, center.y - arm), end = Offset(center.x, center.y + arm), strokeWidth = 3.5f)

                            drawCircle(color, radius = r, center = center, style = Stroke(width = 2f))
                            drawLine(color, start = Offset(center.x - arm, center.y), end = Offset(center.x + arm, center.y), strokeWidth = 1.8f)
                            drawLine(color, start = Offset(center.x, center.y - arm), end = Offset(center.x, center.y + arm), strokeWidth = 1.8f)
                            drawCircle(Color.White, radius = 2.5f, center = center)
                        }
                        ShotDotStyle.SOLID_BULLET_HOLE -> {
                            val r = w * 0.38f
                            drawCircle(shadowColor, radius = r + 1f, center = center)
                            drawCircle(Color(0xFF1E212B), radius = r, center = center)
                            drawCircle(color, radius = r, center = center, style = Stroke(width = 2f))
                            drawCircle(Color.White.copy(alpha = 0.8f), radius = r * 0.4f, center = Offset(center.x - r * 0.3f, center.y - r * 0.3f))
                        }
                        ShotDotStyle.TRIANGLE_POINTER -> {
                            if (customPath != null) {
                                drawPath(customPath, shadowColor, style = Stroke(width = 3.5f))
                                drawCircle(shadowColor, radius = 4f, center = center)
                                drawPath(customPath, color, style = Stroke(width = 2f))
                                drawCircle(Color.Yellow, radius = 2.5f, center = center)
                            }
                        }
                        ShotDotStyle.NUMBERED_BADGE -> {
                            val bw = w * 0.72f
                            val bh = w * 0.72f
                            val badgeRect = Rect(center.x - bw / 2f, center.y - bh / 2f, center.x + bw / 2f, center.y + bh / 2f)

                            drawRoundRect(shadowColor, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(6f, 6f))
                            drawRoundRect(Color(0xDD12131A), topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(6f, 6f))
                            drawRoundRect(color, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.8f))

                            if (textLayout != null) {
                                val textX = center.x - textLayout.size.width / 2f
                                val textY = center.y - textLayout.size.height / 2f
                                drawText(textLayoutResult = textLayout, topLeft = Offset(textX, textY))
                            }
                        }
                        ShotDotStyle.DIAMOND_BADGE -> {
                            if (customPath != null) {
                                drawPath(customPath, shadowColor)
                                drawPath(customPath, Color(0xDD12131A))
                                drawPath(customPath, color, style = Stroke(width = 1.8f))
                            }
                            if (textLayout != null) {
                                val textX = center.x - textLayout.size.width / 2f
                                val textY = center.y - textLayout.size.height / 2f
                                drawText(textLayoutResult = textLayout, topLeft = Offset(textX, textY))
                            }
                        }
                        ShotDotStyle.HEXAGON_MARKER -> {
                            if (customPath != null) {
                                drawPath(customPath, shadowColor, style = Stroke(width = 3.5f))
                                drawCircle(shadowColor, radius = 4f, center = center)
                                drawPath(customPath, color, style = Stroke(width = 2f))
                                drawCircle(Color.Yellow, radius = 2.5f, center = center)
                            }
                        }
                    }
                }
            }
    )
}

@Composable
fun BallisticMoaDotStyleIcon(
    style: MoaDotStyle,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFFF1744),
    size: Dp = 36.dp
) {
    Spacer(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = style.name
                role = Role.Image
            }
            .drawWithCache {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val w = this.size.width
                val shadowColor = Color(0xAA000000)

                val customPath = when (style) {
                    MoaDotStyle.TACTICAL_DIAMOND -> {
                        val r = w * 0.38f
                        Path().apply {
                            moveTo(center.x, center.y - r)
                            lineTo(center.x + r, center.y)
                            lineTo(center.x, center.y + r)
                            lineTo(center.x - r, center.y)
                            close()
                        }
                    }
                    MoaDotStyle.DELTA_CENTER -> {
                        val h = w * 0.38f
                        val halfW = w * 0.30f
                        Path().apply {
                            moveTo(center.x, center.y + h * 0.6f)
                            lineTo(center.x + halfW, center.y - h * 0.5f)
                            lineTo(center.x - halfW, center.y - h * 0.5f)
                            close()
                        }
                    }
                    else -> null
                }

                onDrawBehind {
                    when (style) {
                        MoaDotStyle.MPI_CROSSHAIR_RING -> {
                            val r = w * 0.36f
                            val ext = w * 0.46f
                            drawCircle(shadowColor, radius = r, center = center, style = Stroke(width = 3.5f))
                            drawLine(shadowColor, start = Offset(center.x - ext, center.y), end = Offset(center.x + ext, center.y), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x, center.y - ext), end = Offset(center.x, center.y + ext), strokeWidth = 3f)

                            drawCircle(color, radius = r, center = center, style = Stroke(width = 2f))
                            drawLine(color, start = Offset(center.x - ext, center.y), end = Offset(center.x + ext, center.y), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x, center.y - ext), end = Offset(center.x, center.y + ext), strokeWidth = 1.5f)
                            drawCircle(color, radius = 2.5f, center = center)
                        }
                        MoaDotStyle.TARGET_BULLSEYE -> {
                            val r1 = w * 0.40f
                            val r2 = w * 0.20f
                            drawCircle(shadowColor, radius = r1, center = center, style = Stroke(width = 3.5f))
                            drawCircle(shadowColor, radius = r2, center = center)

                            drawCircle(color, radius = r1, center = center, style = Stroke(width = 2f))
                            drawCircle(color, radius = r2, center = center)
                            drawCircle(Color.White, radius = 2f, center = center)
                        }
                        MoaDotStyle.CONCENTRIC_CIRCLES -> {
                            val r1 = w * 0.42f
                            val r2 = w * 0.24f
                            val r3 = w * 0.10f
                            drawCircle(shadowColor, radius = r1, center = center, style = Stroke(width = 3.5f))
                            drawCircle(shadowColor, radius = r2, center = center, style = Stroke(width = 2.5f))
                            drawCircle(shadowColor, radius = r3, center = center)

                            drawCircle(color, radius = r1, center = center, style = Stroke(width = 2f))
                            drawCircle(color, radius = r2, center = center, style = Stroke(width = 1.5f))
                            drawCircle(color, radius = r3, center = center)
                        }
                        MoaDotStyle.TACTICAL_DIAMOND -> {
                            val r = w * 0.38f
                            if (customPath != null) {
                                drawPath(customPath, shadowColor, style = Stroke(width = 3.5f))
                                drawLine(shadowColor, start = Offset(center.x - r, center.y), end = Offset(center.x + r, center.y), strokeWidth = 3f)
                                drawLine(shadowColor, start = Offset(center.x, center.y - r), end = Offset(center.x, center.y + r), strokeWidth = 3f)

                                drawPath(customPath, color, style = Stroke(width = 2f))
                                drawLine(color, start = Offset(center.x - r, center.y), end = Offset(center.x + r, center.y), strokeWidth = 1.5f)
                                drawLine(color, start = Offset(center.x, center.y - r), end = Offset(center.x, center.y + r), strokeWidth = 1.5f)
                                drawCircle(color, radius = 2.5f, center = center)
                            }
                        }
                        MoaDotStyle.STAR_RETICULE -> {
                            val r = w * 0.40f
                            val rInner = w * 0.16f
                            drawCircle(shadowColor, radius = rInner, center = center, style = Stroke(width = 2.5f))
                            drawLine(shadowColor, start = Offset(center.x - r, center.y), end = Offset(center.x + r, center.y), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x, center.y - r), end = Offset(center.x, center.y + r), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x - r * 0.707f, center.y - r * 0.707f), end = Offset(center.x + r * 0.707f, center.y + r * 0.707f), strokeWidth = 2.5f)
                            drawLine(shadowColor, start = Offset(center.x - r * 0.707f, center.y + r * 0.707f), end = Offset(center.x + r * 0.707f, center.y - r * 0.707f), strokeWidth = 2.5f)

                            drawCircle(color, radius = rInner, center = center, style = Stroke(width = 1.5f))
                            drawLine(color, start = Offset(center.x - r, center.y), end = Offset(center.x + r, center.y), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x, center.y - r), end = Offset(center.x, center.y + r), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x - r * 0.707f, center.y - r * 0.707f), end = Offset(center.x + r * 0.707f, center.y + r * 0.707f), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x - r * 0.707f, center.y + r * 0.707f), end = Offset(center.x + r * 0.707f, center.y - r * 0.707f), strokeWidth = 1.5f)
                            drawCircle(color, radius = 2.5f, center = center)
                        }
                        MoaDotStyle.QUAD_TICK_CIRCLE -> {
                            val r = w * 0.36f
                            val ext = w * 0.46f
                            val gap = w * 0.22f
                            drawCircle(shadowColor, radius = r, center = center, style = Stroke(width = 3.5f))
                            drawLine(shadowColor, start = Offset(center.x - ext, center.y), end = Offset(center.x - gap, center.y), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x + gap, center.y), end = Offset(center.x + ext, center.y), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x, center.y - ext), end = Offset(center.x, center.y - gap), strokeWidth = 3f)
                            drawLine(shadowColor, start = Offset(center.x, center.y + gap), end = Offset(center.x, center.y + ext), strokeWidth = 3f)

                            drawCircle(color, radius = r, center = center, style = Stroke(width = 2f))
                            drawLine(color, start = Offset(center.x - ext, center.y), end = Offset(center.x - gap, center.y), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x + gap, center.y), end = Offset(center.x + ext, center.y), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x, center.y - ext), end = Offset(center.x, center.y - gap), strokeWidth = 1.5f)
                            drawLine(color, start = Offset(center.x, center.y + gap), end = Offset(center.x, center.y + ext), strokeWidth = 1.5f)
                            drawCircle(color, radius = 2.5f, center = center)
                        }
                        MoaDotStyle.DELTA_CENTER -> {
                            if (customPath != null) {
                                drawPath(customPath, shadowColor, style = Stroke(width = 3.5f))
                                drawCircle(shadowColor, radius = 4f, center = center)
                                drawPath(customPath, color, style = Stroke(width = 2f))
                                drawCircle(color, radius = 2.5f, center = center)
                            }
                        }
                    }
                }
            }
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticDotStylePreviewIconLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticCalibrationDotStyleIcon(style = CalibrationDotStyle.PRECISION_RETICULE)
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticDotStylePreviewIconDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticCalibrationDotStyleIcon(style = CalibrationDotStyle.PRECISION_RETICULE)
    }
}
