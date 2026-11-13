package com.eli.ballisticspec.feature.sniper.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.ReticleElement
import com.eli.ballisticspec.core.model.ReticleIlluminationMode
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.StageTarget
import com.eli.ballisticspec.core.model.TargetContour
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.isMoaFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Resolution-Independent Jetpack Compose Canvas Vector Reticle Renderer.
 * Supports:
 * - Direct pinch-to-zoom and pan gestures with double-tap-to-reset (chained pointerInput).
 * - MIL and MOA optical subtensions.
 * - Turret Dial Interlock (re-indexes reticle origin when elevation/windage is dialed).
 * - Angular stadia marks; unsupported inferred range labels are omitted.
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
    reticleColor: Color = MaterialTheme.colorScheme.onSurface,
    isSubtensionRangeMode: Boolean = false,
    dialedElevationMil: Float = 0.0f,
    dialedWindageMil: Float = 0.0f,
    stageTargets: List<StageTarget> = emptyList(),
    activeStageTargetId: String? = null,
    staleSolution: SniperFiringSolution? = null
) {
    val offsetSaver = Saver<Offset, List<Float>>(
        save = { listOf(it.x, it.y) },
        restore = { Offset(it[0], it[1]) }
    )
    var zoomScale by rememberSaveable { mutableFloatStateOf(1.0f) }
    var panOffset by rememberSaveable(stateSaver = offsetSaver) { mutableStateOf(Offset.Zero) }

    val effectiveReticleColor = when (illuminationMode) {
        ReticleIlluminationMode.OFF -> reticleColor
        ReticleIlluminationMode.RED -> MaterialTheme.colorScheme.error
        ReticleIlluminationMode.GREEN -> MaterialTheme.colorScheme.primary
    }

    val silhouetteColor = MaterialTheme.colorScheme.tertiary
    val holdoverColor = MaterialTheme.colorScheme.primary
    val leadColor = MaterialTheme.colorScheme.secondary
    val density = LocalDensity.current

    val dialOverlayFormat = stringResource(R.string.sniper_reticle_dial_overlay_format)
    val dialText = remember(dialedElevationMil, dialedWindageMil, reticle.unit, dialOverlayFormat) {
        val factor = if (reticle.unit.isMoaFamily) 3.43775f else 1f
        val unitLabel = if (reticle.unit.isMoaFamily) {
            AngularCorrectionUnit.MOA.symbol
        } else {
            AngularCorrectionUnit.MIL.symbol
        }
        String.format(
            Locale.US,
            dialOverlayFormat,
            "%.1f".format(Locale.US, dialedElevationMil * factor),
            "%.1f".format(Locale.US, dialedWindageMil * factor),
            unitLabel
        )
    }

    val textPaint = remember(effectiveReticleColor, density) {
        Paint().apply {
            color = effectiveReticleColor.copy(alpha = 0.85f).toArgb()
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
            textSize = with(density) { 9.dp.toPx() }
        }
    }
    val silhouettePath = remember { Path() }

    val resetZoom = {
        zoomScale = 1.0f
        panOffset = Offset.Zero
    }
    val adjustTransform = { zoomChange: Float, panChange: Offset ->
        zoomScale = (zoomScale * zoomChange).coerceIn(0.5f, 5.0f)
        val newPan = panOffset + panChange
        val dist = hypot(newPan.x, newPan.y)
        val maxPan = with(density) { 90.dp.toPx() * zoomScale.coerceAtLeast(1f) }
        panOffset = if (dist > maxPan && dist > 0f) {
            Offset(newPan.x / dist * maxPan, newPan.y / dist * maxPan)
        } else {
            newPan
        }
    }
    val isTransformed = abs(zoomScale - 1f) > 0.05f || panOffset != Offset.Zero
    val resetCd = stringResource(R.string.sniper_reticle_reset_view_cd)
    val zoomInActionLabel = stringResource(R.string.sniper_reticle_zoom_in_action)
    val zoomOutActionLabel = stringResource(R.string.sniper_reticle_zoom_out_action)

    Surface(
        modifier = modifier
            .clip(CircleShape),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .reticlePinchPanAndReset(
                        onResetZoom = resetZoom,
                        onTransform = adjustTransform,
                        isPanEnabled = { zoomScale > 1.05f || panOffset != Offset.Zero }
                    )
                    .semantics {
                        contentDescription = "${reticle.name} (${"%.1f".format(Locale.US, zoomScale)}x)"
                        customActions = listOf(
                            CustomAccessibilityAction(zoomInActionLabel) {
                                adjustTransform(1.25f, Offset.Zero)
                                true
                            },
                            CustomAccessibilityAction(zoomOutActionLabel) {
                                adjustTransform(0.8f, Offset.Zero)
                                true
                            },
                            CustomAccessibilityAction(resetCd) {
                                resetZoom()
                                true
                            }
                        )
                    }
            ) {
                val center = Offset(size.width / 2f + panOffset.x, size.height / 2f + panOffset.y)
                val ocularRadius = size.minDimension / 2f

                // Outer Optical Scope Tube Ring (Fixed ocular boundary)
                drawCircle(
                    color = effectiveReticleColor.copy(alpha = 0.9f),
                    radius = ocularRadius - 2.dp.toPx(),
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 3.dp.toPx())
                )

                // Scale factor: MOA reticles span ~80 MOA across lens; MIL reticles span 26 MILs
                val geometry = ReticleCanvasGeometry.create(reticle, size.minDimension, zoomScale, center) ?: return@Canvas

                // Render Vector Elements centered at optical axis with pan offset
                for (element in reticle.elements) {
                    when (element) {
                        is ReticleElement.Line -> {
                            val start = geometry.mark(element.startXMil, element.startYMil)
                            val end = geometry.mark(element.endXMil, element.endYMil)

                            drawLine(
                                color = effectiveReticleColor,
                                start = start,
                                end = end,
                                strokeWidth = element.strokeWidthDp.dp.toPx()
                            )
                        }
                        is ReticleElement.Dot -> {
                            val dot = geometry.mark(element.xMil, element.yMil)

                            drawCircle(
                                color = effectiveReticleColor,
                                radius = element.radiusDp.dp.toPx(),
                                center = dot
                            )
                        }
                        is ReticleElement.Label -> {
                            val label = geometry.mark(element.xMil, element.yMil)

                            drawContext.canvas.nativeCanvas.drawText(
                                element.text,
                                label.x,
                                label.y + 3.dp.toPx(),
                                textPaint
                            )
                        }
                    }
                }

                // isSubtensionRangeMode is retained for API compatibility. Angular
                // marks cannot imply range without a supported target/trajectory inverse.

                // Turret Dial Interlock Readout at Center

                if (abs(dialedElevationMil) > 0.05f || abs(dialedWindageMil) > 0.05f) {
                    drawContext.canvas.nativeCanvas.drawText(
                        dialText,
                        center.x + 8.dp.toPx(),
                        center.y - 8.dp.toPx(),
                        textPaint
                    )
                }

                // Stage props remain for API compatibility. Stage records have no
                // computed solution; they cannot supply a physical reticle hold.

                // Render Dynamic Point-of-Aim (POA) Holdover Dot & Scaled Target Silhouette
                val activeSolution = solution ?: staleSolution
                if (activeSolution != null) {
                    val hold = geometry.hold(activeSolution, dialedElevationMil, dialedWindageMil)
                    val holdX = hold.x
                    val holdY = hold.y

                    val distFromOcularCenter = hypot(holdX - size.width / 2f, holdY - size.height / 2f)
                    val isInOcular = distFromOcularCenter < ocularRadius - 6.dp.toPx()

                    // 1. Proportional Scaled Target Silhouette at Holdover Point
                    if (showTargetSilhouette && isInOcular && targetDistanceMeters.isFinite() && targetDistanceMeters > 10f) {
                        val contour = TargetContour.prepare(targetDimensions)
                        if (contour != null) {
                            // Double physical projection precedes the existing artistic size bounds.
                            val pixelsPerCm = 10.0 / targetDistanceMeters.toDouble() *
                                geometry.milUnits(1f).toDouble() * geometry.physicalPixelsPerUnit.toDouble()
                            val minSize = 4.dp.toPx().toDouble()
                            val maxSize = ocularRadius.toDouble() * 1.5
                            val targetW = (contour.projectedHalfWidthCm * 2.0 * pixelsPerCm).coerceIn(minSize, maxSize).toFloat()
                            val targetH = (contour.halfHeightCm * 2.0 * pixelsPerCm).coerceIn(minSize, maxSize).toFloat()
                            if (contour.isEllipse) {
                                val topLeft = Offset(holdX - targetW / 2f, holdY - targetH / 2f)
                                val targetSize = Size(targetW, targetH)
                                drawOval(silhouetteColor.copy(alpha = .22f), topLeft, targetSize)
                                drawOval(silhouetteColor.copy(alpha = .75f), topLeft, targetSize, style = Stroke(1.2.dp.toPx()))
                            } else {
                                silhouettePath.rewind()
                                for (i in 0 until contour.vertexCount) {
                                    val x = holdX + (contour.vertexX(i) * targetW / 2.0).toFloat()
                                    val y = holdY - (contour.vertexY(i) * targetH / 2.0).toFloat()
                                    if (i == 0) silhouettePath.moveTo(x, y) else silhouettePath.lineTo(x, y)
                                }
                                silhouettePath.close()
                                drawPath(silhouettePath, silhouetteColor.copy(alpha = .22f))
                                drawPath(silhouettePath, silhouetteColor.copy(alpha = .75f), style = Stroke(1.2.dp.toPx()))
                            }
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
                    val lead = geometry.lead(activeSolution.movingTargetLeadMil)
                    if (lead != null) {
                        val leadX = lead.x
                        if (abs(leadX - size.width / 2f) < ocularRadius - 10.dp.toPx()) {
                            drawCircle(
                                color = leadColor,
                                radius = 3.5.dp.toPx(),
                                center = Offset(leadX, center.y)
                            )
                        }
                    }
                }
            }

            if (isTransformed) {
                FilledTonalIconButton(
                    onClick = resetZoom,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = resetCd
                    )
                }
            }
        }
    }
}
