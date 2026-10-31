package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.AimingMethod
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.WezConfidencePreset
import com.eli.ballisticspec.core.model.WezSimulationResult
import com.eli.ballisticspec.core.model.WezTargetSilhouette
import com.eli.ballisticspec.core.model.WezUncertainties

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
                rangeSdPercent = 0.3f; mvSdFps = 6.0f; windSdMps = 0.45f; downrangeWindSdMps = 0.89f
                rifleMoa = 0.45f; bcSdPercent = 0.5f; powderTempSdF = 1.0f; cantSdDeg = 0.5f
            }
            WezConfidencePreset.MEDIUM -> {
                rangeSdPercent = 1.5f; mvSdFps = 15.0f; windSdMps = 1.12f; downrangeWindSdMps = 1.80f
                rifleMoa = 0.75f; bcSdPercent = 1.0f; powderTempSdF = 3.0f; cantSdDeg = 1.0f
            }
            WezConfidencePreset.LOW -> {
                rangeSdPercent = 4.0f; mvSdFps = 30.0f; windSdMps = 2.24f; downrangeWindSdMps = 3.50f
                rifleMoa = 1.50f; bcSdPercent = 3.0f; powderTempSdF = 6.0f; cantSdDeg = 2.0f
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
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 32.dp).verticalScroll(rememberScrollState()),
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
            WezSimulationResultContent(simulationResult, activeViewTab, targetDimensions = currentTarget)
        }

            WezSimulationControlsSection(
                selectedPreset = selectedPreset,
                onSelectPreset = { applyPreset(it) },
                selectedSilhouette = selectedSilhouette,
                onSelectSilhouette = { selectedSilhouette = it },
                aspectAngleDeg = aspectAngleDeg,
                onAspectAngleChange = { aspectAngleDeg = it; selectedPreset = WezConfidencePreset.CUSTOM },
                mvSdFps = mvSdFps,
                onMvSdFpsChange = { mvSdFps = it; selectedPreset = WezConfidencePreset.CUSTOM },
                rangeSdPercent = rangeSdPercent,
                onRangeSdPercentChange = { rangeSdPercent = it; selectedPreset = WezConfidencePreset.CUSTOM },
                windSdMps = windSdMps,
                onWindSdMpsChange = { windSdMps = it; selectedPreset = WezConfidencePreset.CUSTOM },
                rifleMoa = rifleMoa,
                onRifleMoaChange = { rifleMoa = it; selectedPreset = WezConfidencePreset.CUSTOM },
                bcSdPercent = bcSdPercent,
                onBcSdPercentChange = { bcSdPercent = it; selectedPreset = WezConfidencePreset.CUSTOM },
                aimingMethod = aimingMethod,
                onAimingMethodChange = { aimingMethod = it },
                terrainClutterEnabled = terrainClutterEnabled,
                onTerrainClutterEnabledChange = { terrainClutterEnabled = it },
                onRunSimulation = {
                    lastRequestedTarget = currentTarget
                    lastRequestedUncertainties = currentUncertainties
                    onRunSimulation(currentTarget, currentUncertainties)
                }
            )
        }
    }
}

/** Already accepted result visuals; request identity remains owned by WezSimulationSheet. */
@Composable
internal fun WezSimulationResultContent(
    simulationResult: WezSimulationResult,
    activeViewTab: Int = 0,
    modifier: Modifier = Modifier,
    targetDimensions: TargetDimensions = TargetDimensions.GONG_12_INCH
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {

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
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.wez_hit_probability_percent_format, hitProb),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                color = probColor
                            ).withTabularDigits()
                        )

                        Text(
                            text = stringResource(R.string.wez_hit_probability_format, simulationResult.wilsonInterval.displayText),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), thickness = 1.dp)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(text = stringResource(R.string.col_danger_space), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    text = stringResource(R.string.wez_danger_space_meters_format, simulationResult.dangerSpaceMeters),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = stringResource(R.string.wez_variance_primary_caption), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text(
                                    text = wezVarianceDriverLabel(simulationResult.primaryMissFactor),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        when (activeViewTab) {
                            0 -> {
                                Text(text = stringResource(R.string.wez_ellipses_title_format, "50%/90%"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(modifier = Modifier.height(6.dp))
                        WezScatterPlotCanvas(simulationResult = simulationResult, targetDimensions = targetDimensions, modifier = Modifier.fillMaxWidth().height(220.dp))
                            }
                            1 -> {
                                Text(text = stringResource(R.string.wez_variance_horizontal_caption), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(modifier = Modifier.height(6.dp))
                                WezHorizontalParetoCanvas(pareto = simulationResult.horizontalPareto, modifier = Modifier.fillMaxWidth().height(180.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = stringResource(R.string.wez_variance_wind_angle_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            2 -> {
                                Text(text = stringResource(R.string.wez_variance_vertical_caption), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(modifier = Modifier.height(6.dp))
                                WezVerticalParetoCanvas(pareto = simulationResult.verticalPareto, modifier = Modifier.fillMaxWidth().height(200.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = stringResource(R.string.wez_variance_vertical_cant_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = stringResource(R.string.wez_variance_fixed_bias_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

    }
}
