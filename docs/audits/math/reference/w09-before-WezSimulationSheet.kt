package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.*
import kotlin.math.*

/**
 * 4-View Monte Carlo WEZ (Weapon Employment Zone) statistical hit probability simulation sheet.
 * Features:
 * 1. 2D Dispersion Scatter Plot with 50% and 90% Confidence Dispersion Ellipses
 * 2. Horizontal Uncertainty Pareto Breakdown
 * 3. Vertical Uncertainty Pareto Breakdown
 * 4. Continuous Probability of Hit vs Distance Curve (100y-1500y) with Mach Bands
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WezSimulationSheet(
    simulationResult: WezSimulationResult?,
    onRunSimulation: (TargetDimensions, WezUncertainties) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeViewTab by remember { mutableIntStateOf(0) }
    var selectedSilhouette by remember { mutableStateOf(WezTargetSilhouette.GONG_12_INCH) }
    var selectedPreset by remember { mutableStateOf(WezConfidencePreset.MEDIUM) }

    // Uncertainty parameters
    var mvSdFps by remember { mutableFloatStateOf(15.0f) }
    var rangeSdPercent by remember { mutableFloatStateOf(1.5f) }
    var windSdMps by remember { mutableFloatStateOf(1.12f) }
    var downrangeWindSdMps by remember { mutableFloatStateOf(1.8f) }
    var rifleMoa by remember { mutableFloatStateOf(0.75f) }
    var bcSdPercent by remember { mutableFloatStateOf(1.0f) }
    var powderTempSdF by remember { mutableFloatStateOf(3.0f) }
    var cantSdDeg by remember { mutableFloatStateOf(1.0f) }
    var aspectAngleDeg by remember { mutableFloatStateOf(0.0f) }
    var aimingMethod by remember { mutableStateOf(AimingMethod.TURRET_DIAL) }
    var terrainClutterEnabled by remember { mutableStateOf(false) }
    var lastRequestedTarget by remember { mutableStateOf<TargetDimensions?>(null) }
    var lastRequestedUncertainties by remember { mutableStateOf<WezUncertainties?>(null) }

    // Apply confidence preset helper
    fun applyPreset(preset: WezConfidencePreset) {
        selectedPreset = preset
        when (preset) {
            WezConfidencePreset.HIGH -> {
                rangeSdPercent = 0.3f
                mvSdFps = 6.0f
                windSdMps = 0.45f
                downrangeWindSdMps = 0.89f
                rifleMoa = 0.45f
                bcSdPercent = 0.5f
                powderTempSdF = 1.0f
                cantSdDeg = 0.5f
            }
            WezConfidencePreset.MEDIUM -> {
                rangeSdPercent = 1.5f
                mvSdFps = 15.0f
                windSdMps = 1.12f
                downrangeWindSdMps = 1.80f
                rifleMoa = 0.75f
                bcSdPercent = 1.0f
                powderTempSdF = 3.0f
                cantSdDeg = 1.0f
            }
            WezConfidencePreset.LOW -> {
                rangeSdPercent = 4.0f
                mvSdFps = 30.0f
                windSdMps = 2.24f
                downrangeWindSdMps = 3.50f
                rifleMoa = 1.50f
                bcSdPercent = 3.0f
                powderTempSdF = 6.0f
                cantSdDeg = 2.0f
            }
            WezConfidencePreset.CUSTOM -> {}
        }
    }

    val currentTarget = TargetDimensions.forSilhouette(selectedSilhouette).copy(
        aspectAngleDegrees = aspectAngleDeg
    )
    val currentUncertainties = WezUncertainties(
        muzzleVelocitySdFps = mvSdFps,
        rangeErrorSdPercent = rangeSdPercent,
        windSpeedSdMps = windSdMps,
        downrangeWindSdMps = downrangeWindSdMps,
        riflePrecisionMoa = rifleMoa,
        cantErrorSdDegrees = cantSdDeg,
        ballisticCoefficientSdPercent = bcSdPercent,
        powderTempSdFahrenheit = powderTempSdF,
        aimingMethod = aimingMethod,
        targetAspectAngleDegrees = aspectAngleDeg,
        terrainClutterEnabled = terrainClutterEnabled
    )

    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = "Weapon Employment Zone (WEZ)",
        trailingAction = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "1,000 PASS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 4-VIEW TAB SELECTOR
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activeViewTab == 0,
                    onClick = { activeViewTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4),
                    icon = { Icon(Icons.Default.CenterFocusStrong, contentDescription = null) }
                ) {
                    Text("Scatter", style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(
                    selected = activeViewTab == 1,
                    onClick = { activeViewTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4),
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) }
                ) {
                    Text("H-Pareto", style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(
                    selected = activeViewTab == 2,
                    onClick = { activeViewTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4),
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) }
                ) {
                    Text("V-Pareto", style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(
                    selected = activeViewTab == 3,
                    onClick = { activeViewTab = 3 },
                    shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4),
                    icon = { Icon(Icons.Default.ShowChart, contentDescription = null) }
                ) {
                    Text("Range", style = MaterialTheme.typography.labelSmall)
                }
            }

            // HIT PROBABILITY GAUGE & ACTIVE GRAPH CARD
            if (simulationResult != null &&
                lastRequestedTarget == currentTarget &&
                lastRequestedUncertainties == currentUncertainties
            ) {
                val hitProb = simulationResult.hitProbabilityPercent
                val probColor = when {
                    hitProb >= 75f -> MaterialTheme.colorScheme.primary
                    hitProb >= 50f -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.error
                }

                BallisticSpecCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${"%.1f".format(hitProb)}%",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                color = probColor
                            ).withTabularDigits()
                        )

                        // Wilson Confidence Interval Callout
                        Text(
                            text = "Hit Probability: ${simulationResult.wilsonInterval.displayText}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            thickness = 1.dp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Danger Space",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = "${"%.1f".format(simulationResult.dangerSpaceMeters)} m",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Primary Miss Driver",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = simulationResult.primaryMissFactor,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // ACTIVE GRAPH VIEW CONTENT
                        when (activeViewTab) {
                            0 -> {
                                Text(
                                    text = "2D Dispersion & 50%/90% Confidence Ellipses",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                WezScatterPlotCanvas(
                                    simulationResult = simulationResult,
                                    targetDimensions = currentTarget,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                )
                            }
                            1 -> {
                                Text(
                                    text = "Horizontal Miss Budget (Pareto Attribution)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                WezHorizontalParetoCanvas(
                                    pareto = simulationResult.horizontalPareto,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                )
                            }
                            2 -> {
                                Text(
                                    text = "Vertical Miss Budget (Pareto Attribution)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                WezVerticalParetoCanvas(
                                    pareto = simulationResult.verticalPareto,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                )
                            }
                            3 -> {
                                Text(
                                    text = "Probability of Hit vs Distance (100y - 1500y)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                WezDistanceCurveCanvas(
                                    points = simulationResult.distanceCurve,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                )
                            }
                        }
                    }
                }
            }

            // CONFIDENCE PRESETS ROW
            BallisticSpecCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "FIELD CONFIDENCE PRESET",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WezConfidencePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = selectedPreset == preset,
                                onClick = { applyPreset(preset) },
                                label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // TARGET SILHOUETTE SELECTOR
            BallisticSpecCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "TARGET SILHOUETTE & ANGLE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WezTargetSilhouette.entries.forEach { sil ->
                            FilterChip(
                                selected = selectedSilhouette == sil,
                                onClick = { selectedSilhouette = sil },
                                label = { Text(sil.displayName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Target Aspect Angle", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "${aspectAngleDeg.roundToInt()}° (Yaw)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium.withTabularDigits()
                        )
                    }
                    Slider(
                        value = aspectAngleDeg,
                        onValueChange = {
                            aspectAngleDeg = it
                            selectedPreset = WezConfidencePreset.CUSTOM
                        },
                        valueRange = 0f..60f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // UNCERTAINTY SLIDERS
            BallisticSpecCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "FIELD UNCERTAINTY MARGINS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // MV SD
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Muzzle Velocity SD", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "±${mvSdFps.roundToInt()} fps",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium.withTabularDigits()
                        )
                    }
                    Slider(
                        value = mvSdFps,
                        onValueChange = {
                            mvSdFps = it
                            selectedPreset = WezConfidencePreset.CUSTOM
                        },
                        valueRange = 3f..40f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Range SD
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Range Error SD", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "±${"%.1f".format(rangeSdPercent)}%",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium.withTabularDigits()
                        )
                    }
                    Slider(
                        value = rangeSdPercent,
                        onValueChange = {
                            rangeSdPercent = it
                            selectedPreset = WezConfidencePreset.CUSTOM
                        },
                        valueRange = 0.2f..5.0f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Wind SD
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Wind Speed Uncertainty", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "±${"%.1f".format(windSdMps)} m/s",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium.withTabularDigits()
                        )
                    }
                    Slider(
                        value = windSdMps,
                        onValueChange = {
                            windSdMps = it
                            selectedPreset = WezConfidencePreset.CUSTOM
                        },
                        valueRange = 0.2f..4.0f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Rifle Precision MOA
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Rifle Mechanical Precision", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "${"%.2f".format(rifleMoa)} MOA",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium.withTabularDigits()
                        )
                    }
                    Slider(
                        value = rifleMoa,
                        onValueChange = {
                            rifleMoa = it
                            selectedPreset = WezConfidencePreset.CUSTOM
                        },
                        valueRange = 0.20f..2.0f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Drag Factor / BC SD
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Bullet BC / Drag SD", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = "±${"%.1f".format(bcSdPercent)}%",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium.withTabularDigits()
                        )
                    }
                    Slider(
                        value = bcSdPercent,
                        onValueChange = {
                            bcSdPercent = it
                            selectedPreset = WezConfidencePreset.CUSTOM
                        },
                        valueRange = 0.2f..3.5f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Aiming Method & Terrain Clutter Toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Turret Click Truncation Bias", style = MaterialTheme.typography.labelMedium)
                        Switch(
                            checked = aimingMethod == AimingMethod.TURRET_DIAL,
                            onCheckedChange = {
                                aimingMethod = if (it) AimingMethod.TURRET_DIAL else AimingMethod.RETICLE_HOLD
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("LRF Terrain Clutter (Bimodal)", style = MaterialTheme.typography.labelMedium)
                        Switch(
                            checked = terrainClutterEnabled,
                            onCheckedChange = { terrainClutterEnabled = it }
                        )
                    }
                }
            }

            // RUN SIMULATION ACTION BUTTON
            BallisticSpecButton(
                text = "Run 1,000-Shot Monte Carlo WEZ",
                onClick = {
                    lastRequestedTarget = currentTarget
                    lastRequestedUncertainties = currentUncertainties
                    onRunSimulation(currentTarget, currentUncertainties)
                },
                icon = Icons.Default.Casino,
                variant = BallisticSpecButtonVariant.PRIMARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// -----------------------------------------------------------------------------
// VIEW 1: SCATTER PLOT CANVAS + CONFIDENCE DISPERSION ELLIPSES
// -----------------------------------------------------------------------------
@Composable
private fun WezScatterPlotCanvas(
    simulationResult: WezSimulationResult,
    targetDimensions: TargetDimensions,
    modifier: Modifier = Modifier
) {
    val targetFillColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val targetBorderColor = MaterialTheme.colorScheme.outline
    val hitColor = MaterialTheme.colorScheme.primary
    val missColor = MaterialTheme.colorScheme.error.copy(alpha = 0.40f)
    val centerLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val ellipse50Color = MaterialTheme.colorScheme.tertiary
    val ellipse90Color = MaterialTheme.colorScheme.error.copy(alpha = 0.70f)

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxTargetDimCm = max(targetDimensions.widthCm, targetDimensions.heightCm).coerceAtLeast(40f)
        val viewExtentCm = maxTargetDimCm * 2.2f
        val pixelsPerCm = size.minDimension / viewExtentCm

        // Crosshairs
        drawLine(centerLineColor, Offset(center.x, 0f), Offset(center.x, size.height), 1.dp.toPx())
        drawLine(centerLineColor, Offset(0f, center.y), Offset(size.width, center.y), 1.dp.toPx())

        // Draw Target Silhouette (Polygonal or Circular)
        val halfWCm = targetDimensions.widthCm / 2f
        val halfHCm = targetDimensions.heightCm / 2f
        val cosAspect = cos(Math.toRadians(targetDimensions.aspectAngleDegrees.toDouble())).toFloat().coerceAtLeast(0.05f)
        val targetWidthPx = (targetDimensions.widthCm * cosAspect) * pixelsPerCm
        val targetHeightPx = targetDimensions.heightCm * pixelsPerCm

        if (targetDimensions.isCircular) {
            val radiusXPx = (halfWCm * cosAspect) * pixelsPerCm
            val radiusYPx = halfHCm * pixelsPerCm
            drawOval(
                color = targetFillColor,
                topLeft = Offset(center.x - radiusXPx, center.y - radiusYPx),
                size = Size(radiusXPx * 2f, radiusYPx * 2f)
            )
            drawOval(
                color = targetBorderColor,
                topLeft = Offset(center.x - radiusXPx, center.y - radiusYPx),
                size = Size(radiusXPx * 2f, radiusYPx * 2f),
                style = Stroke(1.5.dp.toPx())
            )
        } else {
            val left = center.x - (targetWidthPx / 2f)
            val top = center.y - (targetHeightPx / 2f)
            drawRoundRect(
                color = targetFillColor,
                topLeft = Offset(left, top),
                size = Size(targetWidthPx, targetHeightPx),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawRoundRect(
                color = targetBorderColor,
                topLeft = Offset(left, top),
                size = Size(targetWidthPx, targetHeightPx),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(1.5.dp.toPx())
            )
        }

        // Draw 50% and 90% Confidence Dispersion Ellipses
        val e50 = simulationResult.ellipse50
        val e90 = simulationResult.ellipse90
        if (e90.semiMajorAxisCm > 0.1f) {
            withTransform({
                rotate(degrees = e90.tiltAngleDegrees, pivot = center)
            }) {
                // 90% Ellipse
                drawOval(
                    color = ellipse90Color,
                    topLeft = Offset(center.x - (e90.semiMajorAxisCm * pixelsPerCm), center.y - (e90.semiMinorAxisCm * pixelsPerCm)),
                    size = Size(e90.semiMajorAxisCm * 2f * pixelsPerCm, e90.semiMinorAxisCm * 2f * pixelsPerCm),
                    style = Stroke(1.5.dp.toPx())
                )
                // 50% Ellipse
                drawOval(
                    color = ellipse50Color,
                    topLeft = Offset(center.x - (e50.semiMajorAxisCm * pixelsPerCm), center.y - (e50.semiMinorAxisCm * pixelsPerCm)),
                    size = Size(e50.semiMajorAxisCm * 2f * pixelsPerCm, e50.semiMinorAxisCm * 2f * pixelsPerCm),
                    style = Stroke(1.5.dp.toPx())
                )
            }
        }

        // Draw Monte Carlo Dispersion Impact Dots
        val packed = simulationResult.impactCoordinatesPacked
        val numPoints = packed.size / 2

        for (i in 0 until numPoints) {
            val xCm = packed[i * 2]
            val yCm = packed[i * 2 + 1]
            val isHit = targetDimensions.isHit(xCm, yCm)

            val px = center.x + (xCm * pixelsPerCm)
            val py = center.y - (yCm * pixelsPerCm)

            if (px in 0f..size.width && py in 0f..size.height) {
                drawCircle(
                    color = if (isHit) hitColor else missColor,
                    radius = if (isHit) 2.2.dp.toPx() else 1.6.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// VIEW 2: HORIZONTAL PARETO CANVAS
// -----------------------------------------------------------------------------
@Composable
private fun WezHorizontalParetoCanvas(
    pareto: HorizontalParetoBreakdown,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val cumLineColor = MaterialTheme.colorScheme.error
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    val items = listOf(
        "Wind Spd" to pareto.windSpeedPercent,
        "Wind Ang" to pareto.windAnglePercent,
        "Cant" to pareto.cantPercent,
        "Rifle" to pareto.riflePrecisionPercent,
        "Azimuth" to pareto.azimuthCoriolisPercent
    )

    Canvas(modifier = modifier) {
        val barWidth = (size.width / items.size) * 0.65f
        val gap = (size.width / items.size) * 0.35f
        val maxBarH = size.height * 0.85f

        // 100% threshold line
        drawLine(outlineColor, Offset(0f, size.height - maxBarH), Offset(size.width, size.height - maxBarH), 1.dp.toPx())

        var cumPercent = 0f
        val cumPath = Path()

        items.forEachIndexed { index, pair ->
            val pct = pair.second
            cumPercent += pct
            val barH = (pct / 100f) * maxBarH
            val x = index * (barWidth + gap) + gap / 2f
            val y = size.height - barH

            // Bar
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Cumulative curve line point
            val cumY = size.height - (min(100f, cumPercent) / 100f) * maxBarH
            val pointX = x + barWidth / 2f
            if (index == 0) cumPath.moveTo(pointX, cumY) else cumPath.lineTo(pointX, cumY)

            drawCircle(cumLineColor, radius = 3.dp.toPx(), center = Offset(pointX, cumY))
        }

        drawPath(cumPath, cumLineColor, style = Stroke(2.dp.toPx()))
    }
}

// -----------------------------------------------------------------------------
// VIEW 3: VERTICAL PARETO CANVAS
// -----------------------------------------------------------------------------
@Composable
private fun WezVerticalParetoCanvas(
    pareto: VerticalParetoBreakdown,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.tertiary
    val cumLineColor = MaterialTheme.colorScheme.error
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    val items = listOf(
        "Range" to pareto.rangeErrorPercent,
        "MV SD" to pareto.muzzleVelocityPercent,
        "AJ" to pareto.aerodynamicJumpPercent,
        "BC SD" to pareto.dragFactorPercent,
        "Temp" to pareto.temperaturePercent,
        "Press" to pareto.pressurePercent,
        "Incline" to pareto.inclinationPercent,
        "Rifle" to pareto.riflePrecisionPercent,
        "Eötvös" to pareto.eotvosAzimuthPercent
    )

    Canvas(modifier = modifier) {
        val barWidth = (size.width / items.size) * 0.65f
        val gap = (size.width / items.size) * 0.35f
        val maxBarH = size.height * 0.85f

        drawLine(outlineColor, Offset(0f, size.height - maxBarH), Offset(size.width, size.height - maxBarH), 1.dp.toPx())

        var cumPercent = 0f
        val cumPath = Path()

        items.forEachIndexed { index, pair ->
            val pct = pair.second
            cumPercent += pct
            val barH = (pct / 100f) * maxBarH
            val x = index * (barWidth + gap) + gap / 2f
            val y = size.height - barH

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            val cumY = size.height - (min(100f, cumPercent) / 100f) * maxBarH
            val pointX = x + barWidth / 2f
            if (index == 0) cumPath.moveTo(pointX, cumY) else cumPath.lineTo(pointX, cumY)

            drawCircle(cumLineColor, radius = 2.5.dp.toPx(), center = Offset(pointX, cumY))
        }

        drawPath(cumPath, cumLineColor, style = Stroke(2.dp.toPx()))
    }
}

// -----------------------------------------------------------------------------
// VIEW 4: DISTANCE CURVE CANVAS WITH MACH BANDS
// -----------------------------------------------------------------------------
@Composable
private fun WezDistanceCurveCanvas(
    points: List<WezDistanceCurvePoint>,
    modifier: Modifier = Modifier
) {
    val curveColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val transonicBandColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
    val subsonicBandColor = MaterialTheme.colorScheme.error.copy(alpha = 0.15f)

    Canvas(modifier = modifier) {
        if (points.isEmpty()) return@Canvas

        val startX = 0f
        val endX = size.width
        val minY = 0f
        val maxY = size.height

        // Background Mach bands
        var transonicStartX = -1f
        var subsonicStartX = -1f

        points.forEachIndexed { i, p ->
            val x = (i.toFloat() / (points.size - 1)) * size.width
            if (p.transonicState == TransonicState.TRANSONIC && transonicStartX < 0f) {
                transonicStartX = x
            }
            if (p.transonicState == TransonicState.SUBSONIC && subsonicStartX < 0f) {
                subsonicStartX = x
            }
        }

        if (transonicStartX >= 0f) {
            val transW = if (subsonicStartX >= 0f) subsonicStartX - transonicStartX else size.width - transonicStartX
            drawRect(
                color = transonicBandColor,
                topLeft = Offset(transonicStartX, 0f),
                size = Size(transW, size.height)
            )
        }
        if (subsonicStartX >= 0f) {
            drawRect(
                color = subsonicBandColor,
                topLeft = Offset(subsonicStartX, 0f),
                size = Size(size.width - subsonicStartX, size.height)
            )
        }

        // Grid lines at 50% and 100%
        drawLine(outlineColor, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1.dp.toPx())
        drawLine(outlineColor, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())

        // P(Hit) Curve Path
        val path = Path()
        points.forEachIndexed { i, p ->
            val x = (i.toFloat() / (points.size - 1)) * size.width
            val y = size.height - (p.hitProbabilityPercent / 100f) * size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(path, curveColor, style = Stroke(2.5.dp.toPx()))
    }
}
