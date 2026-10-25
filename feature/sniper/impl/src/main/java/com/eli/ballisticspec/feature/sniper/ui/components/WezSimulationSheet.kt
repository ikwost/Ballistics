package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import androidx.compose.ui.platform.testTag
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
 * 3-View Monte Carlo WEZ (Weapon Employment Zone) statistical hit probability simulation sheet.
 * Features:
 * 1. 2D Dispersion Scatter Plot with 50% and 90% Confidence Dispersion Ellipses
 * 2. Horizontal Uncertainty Pareto Breakdown
 * 3. Vertical Uncertainty Pareto Breakdown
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
        title = stringResource(R.string.wez_sheet_title),
        trailingAction = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = stringResource(R.string.wez_pass_count),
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
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    icon = { Icon(Icons.Default.CenterFocusStrong, contentDescription = null) }
                ) {
                    Text(stringResource(R.string.wez_scatter_tab), style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(
                    selected = activeViewTab == 1,
                    onClick = { activeViewTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) }
                ) {
                    Text(stringResource(R.string.wez_horizontal_pareto_tab), style = MaterialTheme.typography.labelSmall)
                }
                SegmentedButton(
                    selected = activeViewTab == 2,
                    onClick = { activeViewTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) }
                ) {
                    Text(stringResource(R.string.wez_vertical_pareto_tab), style = MaterialTheme.typography.labelSmall)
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
                            text = stringResource(R.string.wez_hit_probability_format, simulationResult.wilsonInterval.displayText),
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
                                    text = stringResource(R.string.col_danger_space),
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
                                    text = stringResource(R.string.wez_variance_primary_caption),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = wezVarianceDriverLabel(simulationResult.primaryMissFactor),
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
                                    text = stringResource(R.string.wez_ellipses_title_format, "50%/90%"),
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
                                    text = stringResource(R.string.wez_variance_horizontal_caption),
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
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.wez_variance_wind_angle_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            2 -> {
                                Text(
                                    text = stringResource(R.string.wez_variance_vertical_caption),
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
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.wez_variance_vertical_cant_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.wez_variance_fixed_bias_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                        text = stringResource(R.string.wez_confidence_title),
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
                            val presetLabel = when (preset) {
                                WezConfidencePreset.HIGH -> stringResource(R.string.wez_confidence_high)
                                WezConfidencePreset.MEDIUM -> stringResource(R.string.wez_confidence_medium)
                                WezConfidencePreset.LOW -> stringResource(R.string.wez_confidence_low)
                                WezConfidencePreset.CUSTOM -> stringResource(R.string.wez_confidence_custom)
                            }
                            FilterChip(
                                selected = selectedPreset == preset,
                                onClick = { applyPreset(preset) },
                                label = { Text(presetLabel, style = MaterialTheme.typography.labelSmall) }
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
                        text = stringResource(R.string.wez_silhouette_title),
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
                            val silLabel = when (sil) {
                                WezTargetSilhouette.GONG_12_INCH -> stringResource(R.string.wez_silhouette_gong_12)
                                WezTargetSilhouette.IPSC_A_ZONE -> stringResource(R.string.wez_silhouette_ipsc_a)
                                WezTargetSilhouette.IPSC_FULL -> stringResource(R.string.wez_silhouette_ipsc_full)
                                WezTargetSilhouette.NATO_E_TYPE -> stringResource(R.string.wez_silhouette_nato_e)
                                WezTargetSilhouette.COYOTE_VITALS -> stringResource(R.string.wez_silhouette_coyote)
                                WezTargetSilhouette.WHITETAIL_DEER_VITALS -> stringResource(R.string.wez_silhouette_whitetail)
                                WezTargetSilhouette.ELK_VITALS -> stringResource(R.string.wez_silhouette_elk)
                            }
                            FilterChip(
                                selected = selectedSilhouette == sil,
                                onClick = { selectedSilhouette = sil },
                                label = { Text(silLabel, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.wez_aspect_angle), style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = stringResource(R.string.wez_yaw_format, aspectAngleDeg.roundToInt()),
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
                        text = stringResource(R.string.wez_uncertainty_title),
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
                        Text(text = stringResource(R.string.wez_muzzle_velocity_sd), style = MaterialTheme.typography.labelMedium)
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
                        Text(text = stringResource(R.string.wez_range_error_sd), style = MaterialTheme.typography.labelMedium)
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
                        Text(text = stringResource(R.string.wez_wind_speed_uncertainty), style = MaterialTheme.typography.labelMedium)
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
                        Text(text = stringResource(R.string.wez_rifle_precision), style = MaterialTheme.typography.labelMedium)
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
                        Text(text = stringResource(R.string.wez_bc_sd), style = MaterialTheme.typography.labelMedium)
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
                        Text(stringResource(R.string.wez_click_bias), style = MaterialTheme.typography.labelMedium)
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
                        Text(stringResource(R.string.wez_terrain_clutter), style = MaterialTheme.typography.labelMedium)
                        Switch(
                            checked = terrainClutterEnabled,
                            onCheckedChange = { terrainClutterEnabled = it }
                        )
                    }
                }
            }

            // RUN SIMULATION ACTION BUTTON
            BallisticSpecButton(
                text = stringResource(R.string.wez_run_simulation),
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
    val packed = simulationResult.impactCoordinatesPacked
    val centroid = remember(packed) { validatedWezCentroid(packed) }

    Canvas(modifier = modifier.testTag("wez_target_plot")) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val targetContour = TargetContour.prepare(targetDimensions)
        val maxTargetDimCm = max(targetDimensions.widthCm.toDouble(), targetDimensions.heightCm.toDouble()).coerceAtLeast(40.0)
        val viewExtentCm = maxTargetDimCm * 2.2
        val pixelsPerCm = size.minDimension.toDouble() / viewExtentCm

        // Crosshairs
        drawLine(centerLineColor, Offset(center.x, 0f), Offset(center.x, size.height), 1.dp.toPx())
        drawLine(centerLineColor, Offset(0f, center.y), Offset(size.width, center.y), 1.dp.toPx())

        // Shared projected app template; unsupported geometry suppresses only the target.
        if (targetContour != null) {
            val halfW = (targetContour.projectedHalfWidthCm * pixelsPerCm).toFloat()
            val halfH = (targetContour.halfHeightCm * pixelsPerCm).toFloat()
            if (targetContour.isEllipse) {
                val topLeft = Offset(center.x - halfW, center.y - halfH)
                val targetSize = Size(halfW * 2f, halfH * 2f)
                drawOval(targetFillColor, topLeft, targetSize)
                drawOval(targetBorderColor, topLeft, targetSize, style = Stroke(1.5.dp.toPx()))
            } else {
                val path = Path()
                for (i in 0 until targetContour.vertexCount) {
                    val x = center.x + (targetContour.vertexX(i) * halfW).toFloat()
                    val y = center.y - (targetContour.vertexY(i) * halfH).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, targetFillColor)
                drawPath(path, targetBorderColor, style = Stroke(1.5.dp.toPx()))
            }
        }

        // Each ellipse has its own validated geometry and signed local-frame rotation.
        fun drawEllipse(ellipse: WezConfidenceEllipse, color: Color) {
            val mean = centroid ?: return
            val projected = projectWezEllipse(mean, ellipse, center.x.toDouble(), center.y.toDouble(), pixelsPerCm) ?: return
            if (projected.isLine) {
                drawLine(color, Offset(projected.lineStartX, projected.lineStartY),
                    Offset(projected.lineEndX, projected.lineEndY), 1.5.dp.toPx())
            } else {
                withTransform({
                    translate(projected.centerX, projected.centerY)
                    rotate(projected.canvasAngleDeg, pivot = Offset.Zero)
                }) {
                    drawOval(color, Offset(projected.localLeft, projected.localTop),
                        Size(projected.fullWidthPx, projected.fullHeightPx), style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        drawEllipse(simulationResult.ellipse90, ellipse90Color)
        drawEllipse(simulationResult.ellipse50, ellipse50Color)

        // Draw Monte Carlo Dispersion Impact Dots
        val numPoints = packed.size / 2

        for (i in 0 until numPoints) {
            val xCm = packed[i * 2]
            val yCm = packed[i * 2 + 1]
            val isHit = targetContour?.contains(xCm, yCm) ?: false

            val px = center.x + (xCm * pixelsPerCm).toFloat()
            val py = center.y - (yCm * pixelsPerCm).toFloat()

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

/** Stable summary tokens plus historical labels; preserve unknown stored text. */
@Composable
private fun wezVarianceDriverLabel(value: String): String {
    val resource = when (value) {
        "wez_variance_wind", "Wind Speed & Direction Estimation" -> R.string.wez_variance_wind
        "wez_variance_cant" -> R.string.wez_variance_cant
        "wez_variance_precision", "Rifle Mechanical Cone of Fire" -> R.string.wez_variance_precision
        "wez_variance_azimuth" -> R.string.wez_variance_azimuth
        "wez_variance_range", "Target Distance Uncertainty" -> R.string.wez_variance_range
        "wez_variance_muzzle_velocity", "Muzzle Velocity Variation (ES/SD)" -> R.string.wez_variance_muzzle_velocity
        "wez_variance_drag" -> R.string.wez_variance_drag
        "wez_variance_temperature" -> R.string.wez_variance_temperature
        "wez_variance_pressure" -> R.string.wez_variance_pressure
        "wez_variance_inclination" -> R.string.wez_variance_inclination
        "wez_variance_none" -> R.string.wez_variance_none
        else -> null
    }
    return resource?.let { stringResource(it) } ?: value
}
