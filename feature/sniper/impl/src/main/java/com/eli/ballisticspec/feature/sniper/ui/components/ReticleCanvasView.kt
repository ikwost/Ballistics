package com.eli.ballisticspec.feature.sniper.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.ReticleElement
import com.eli.ballisticspec.core.model.ReticleIlluminationMode
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.TargetDimensions
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Resolution-Independent Jetpack Compose Canvas Vector Reticle Renderer.
 * Supports:
 * - Direct pinch-to-zoom and pan gestures with double-tap-to-reset.
 * - MIL and MOA optical subtensions.
 * - Variable tactical reticle illumination (Off/Red/Green) mapped to theme tokens.
 * - Proportional scaled target silhouettes and dynamic Point of Aim (POA) holdover dots.
 * - 100% semantic Material 3 colors with zero Night Vision leakage.
 */
@Composable
fun ReticleCanvasView(
    reticle: ReticleDefinition,
    solution: SniperFiringSolution?,
    modifier: Modifier = Modifier,
    illuminationMode: ReticleIlluminationMode = ReticleIlluminationMode.OFF,
    showImpactMarker: Boolean = true,
    showTargetSilhouette: Boolean = true,
    targetDistanceMeters: Float = 500f,
    targetDimensions: TargetDimensions = TargetDimensions.GONG_12_INCH,
    reticleColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val effectiveReticleColor = when (illuminationMode) {
        ReticleIlluminationMode.OFF -> reticleColor
        ReticleIlluminationMode.RED -> MaterialTheme.colorScheme.error
        ReticleIlluminationMode.GREEN -> MaterialTheme.colorScheme.primary
    }

    val silhouetteColor = MaterialTheme.colorScheme.tertiary
    val holdoverColor = MaterialTheme.colorScheme.primary
    val leadColor = MaterialTheme.colorScheme.secondary

    var userZoom by remember { mutableFloatStateOf(1.0f) }
    var userPan by remember { mutableStateOf(Offset.Zero) }

    val textPaint = remember(effectiveReticleColor) {
        Paint().apply {
            color = effectiveReticleColor.copy(alpha = 0.85f).toArgb()
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
    }

    Surface(
        modifier = modifier
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        userZoom = 1.0f
                        userPan = Offset.Zero
                    }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    userZoom = (userZoom * zoom).coerceIn(0.75f, 5.0f)
                    val maxPan = 300f * userZoom
                    userPan = Offset(
                        x = (userPan.x + pan.x).coerceIn(-maxPan, maxPan),
                        y = (userPan.y + pan.y).coerceIn(-maxPan, maxPan)
                    )
                }
            },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val ocularRadius = size.minDimension / 2f
                textPaint.textSize = 9.dp.toPx()

                // Outer Optical Scope Tube Ring (Fixed ocular boundary)
                drawCircle(
                    color = effectiveReticleColor.copy(alpha = 0.9f),
                    radius = ocularRadius - 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )

                // Scale factor: MOA reticles span ~80 MOA across lens; MIL reticles span 26 MILs
                val isMoa = reticle.unit == AngularCorrectionUnit.MOA
                val totalLensUnits = if (isMoa) 80f else 26f
                val pixelsPerUnit = (size.minDimension / totalLensUnits) * reticle.zoomStadiaScale

                // Apply interactive pinch zoom and pan to the internal scope elements
                translate(userPan.x, userPan.y) {
                    scale(userZoom, center) {
                        // Render Vector Elements
                        for (element in reticle.elements) {
                            when (element) {
                                is ReticleElement.Line -> {
                                    val startX = center.x + element.startXMil * pixelsPerUnit
                                    val startY = center.y + element.startYMil * pixelsPerUnit
                                    val endX = center.x + element.endXMil * pixelsPerUnit
                                    val endY = center.y + element.endYMil * pixelsPerUnit

                                    drawLine(
                                        color = effectiveReticleColor,
                                        start = Offset(startX, startY),
                                        end = Offset(endX, endY),
                                        strokeWidth = element.strokeWidthDp.dp.toPx()
                                    )
                                }
                                is ReticleElement.Dot -> {
                                    val dotX = center.x + element.xMil * pixelsPerUnit
                                    val dotY = center.y + element.yMil * pixelsPerUnit

                                    drawCircle(
                                        color = effectiveReticleColor,
                                        radius = element.radiusDp.dp.toPx(),
                                        center = Offset(dotX, dotY)
                                    )
                                }
                                is ReticleElement.Label -> {
                                    val textX = center.x + element.xMil * pixelsPerUnit
                                    val textY = center.y + element.yMil * pixelsPerUnit + 3.dp.toPx()

                                    drawContext.canvas.nativeCanvas.drawText(
                                        element.text,
                                        textX,
                                        textY,
                                        textPaint
                                    )
                                }
                            }
                        }

                        // Render Dynamic Point-of-Aim (POA) Holdover Dot & Scaled Target Silhouette
                        if (solution != null) {
                            val holdElevation = if (isMoa) solution.elevationMoa else solution.elevationMil
                            val holdWindage = if (isMoa) -solution.windageMoaAvg else -solution.windageMilAvg

                            val holdX = center.x + holdWindage * pixelsPerUnit
                            val holdY = center.y + holdElevation * pixelsPerUnit

                            val distFromCenter = hypot(holdX - center.x, holdY - center.y)
                            val isInOcular = distFromCenter < ocularRadius - 6.dp.toPx()

                            // 1. Proportional Scaled Target Silhouette at Holdover Point
                            if (showTargetSilhouette && isInOcular && targetDistanceMeters > 10f) {
                                val targetHeightMil = (targetDimensions.heightCm * 10f) / targetDistanceMeters
                                val targetWidthMil = (targetDimensions.widthCm * 10f) / targetDistanceMeters
                                val targetUnitsH = if (isMoa) targetHeightMil * 3.43775f else targetHeightMil
                                val targetUnitsW = if (isMoa) targetWidthMil * 3.43775f else targetWidthMil

                                val targetH = (targetUnitsH * pixelsPerUnit).coerceIn(4.dp.toPx(), ocularRadius * 1.5f)
                                val targetW = (targetUnitsW * pixelsPerUnit).coerceIn(4.dp.toPx(), ocularRadius * 1.5f)

                                if (targetDimensions.isCircular) {
                                    drawCircle(
                                        color = silhouetteColor.copy(alpha = 0.22f),
                                        radius = targetW / 2f,
                                        center = Offset(holdX, holdY)
                                    )
                                    drawCircle(
                                        color = silhouetteColor.copy(alpha = 0.75f),
                                        radius = targetW / 2f,
                                        center = Offset(holdX, holdY),
                                        style = Stroke(width = 1.2.dp.toPx())
                                    )
                                } else {
                                    drawRoundRect(
                                        color = silhouetteColor.copy(alpha = 0.22f),
                                        topLeft = Offset(holdX - targetW / 2f, holdY - targetH / 2f),
                                        size = Size(targetW, targetH),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                    )
                                    drawRoundRect(
                                        color = silhouetteColor.copy(alpha = 0.75f),
                                        topLeft = Offset(holdX - targetW / 2f, holdY - targetH / 2f),
                                        size = Size(targetW, targetH),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                        style = Stroke(width = 1.2.dp.toPx())
                                    )
                                }
                            }

                            // 2. Dynamic Impact Holdover Marker
                            if (showImpactMarker && isInOcular) {
                                drawCircle(
                                    color = holdoverColor.copy(alpha = 0.35f),
                                    radius = 6.dp.toPx(),
                                    center = Offset(holdX, holdY)
                                )
                                drawCircle(
                                    color = holdoverColor,
                                    radius = 2.8.dp.toPx(),
                                    center = Offset(holdX, holdY)
                                )
                            }

                            // 3. Render Moving Target Lead Indicator along horizontal stadia
                            if (solution.movingTargetLeadMil > 0.05f) {
                                val leadUnits = if (isMoa) solution.movingTargetLeadMil * 3.43775f else solution.movingTargetLeadMil
                                val leadX = center.x + leadUnits * pixelsPerUnit
                                if (abs(leadX - center.x) < ocularRadius - 10.dp.toPx()) {
                                    drawCircle(
                                        color = leadColor,
                                        radius = 3.5.dp.toPx(),
                                        center = Offset(leadX, center.y)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
