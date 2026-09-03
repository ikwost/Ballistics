package com.eli.testai.feature.sniper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import kotlin.math.roundToInt
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.core.model.TargetDimensions
import com.eli.testai.core.model.TargetGeometryType
import com.eli.testai.core.model.WezSimulationResult
import com.eli.testai.core.model.WezUncertainties
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Monte Carlo WEZ (Weapon Employment Zone) statistical hit probability simulation sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WezSimulationSheet(
    simulationResult: WezSimulationResult?,
    onRunSimulation: (TargetDimensions, WezUncertainties) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember { mutableStateOf(TargetGeometryType.CIRCULAR_GONG) }
    var mvSdFps by remember { mutableStateOf(15.0f) }
    var rangeSdPercent by remember { mutableStateOf(2.0f) }
    var windSdMps by remember { mutableStateOf(1.2f) }
    var rifleMoa by remember { mutableStateOf(0.75f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monte Carlo WEZ Simulation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "1,000-pass Weapon Employment Zone probability",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                Icon(
                    imageVector = Icons.Default.Casino,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hit Probability Gauge Card
            if (simulationResult != null) {
                val hitProb = simulationResult.hitProbabilityPercent
                val probColor = when {
                    hitProb >= 75f -> Color(0xFF4CAF50)
                    hitProb >= 50f -> Color(0xFFFF9800)
                    else -> Color(0xFFFF5252)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${"%.1f".format(hitProb)}%",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 44.sp,
                            color = probColor
                        )
                        Text(
                            text = "Probability of Hit (1,000 Passes)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        Spacer(modifier = Modifier.height(12.dp))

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
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Primary Miss Factor",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = simulationResult.primaryMissFactor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        if (simulationResult.impactCoordinatesPacked.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "2D Dispersion Scatter Plot (Target Silhouette)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            WezScatterPlotCanvas(
                                simulationResult = simulationResult,
                                targetDimensions = TargetDimensions.forType(selectedType),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                            )

                            // Error Budget Sensitivity Attribution Breakdown
                            val attr = simulationResult.sensitivityAttribution
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Error Budget Sensitivity",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Miss Driver Attribution",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            // Multi-segment progress bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (attr.windPercent > 0.5f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(attr.windPercent.coerceAtLeast(1f))
                                            .fillMaxHeight()
                                            .background(Color(0xFF29B6F6))
                                    )
                                }
                                if (attr.velocityPercent > 0.5f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(attr.velocityPercent.coerceAtLeast(1f))
                                            .fillMaxHeight()
                                            .background(Color(0xFFFF9800))
                                    )
                                }
                                if (attr.rangePercent > 0.5f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(attr.rangePercent.coerceAtLeast(1f))
                                            .fillMaxHeight()
                                            .background(Color(0xFFAB47BC))
                                    )
                                }
                                if (attr.precisionPercent > 0.5f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(attr.precisionPercent.coerceAtLeast(1f))
                                            .fillMaxHeight()
                                            .background(Color(0xFF66BB6A))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            // Legend with percentages
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Wind: ${attr.windPercent.roundToInt()}%", fontSize = 11.sp, color = Color(0xFF29B6F6), fontWeight = FontWeight.Bold)
                                Text("MV SD: ${attr.velocityPercent.roundToInt()}%", fontSize = 11.sp, color = Color(0xFFFF9800), fontWeight = FontWeight.Bold)
                                Text("Range: ${attr.rangePercent.roundToInt()}%", fontSize = 11.sp, color = Color(0xFFAB47BC), fontWeight = FontWeight.Bold)
                                Text("Rifle: ${attr.precisionPercent.roundToInt()}%", fontSize = 11.sp, color = Color(0xFF66BB6A), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Target Geometry Filter Chips
            Text(
                text = "Target Silhouette",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedType == TargetGeometryType.CIRCULAR_GONG,
                    onClick = { selectedType = TargetGeometryType.CIRCULAR_GONG },
                    label = { Text("12\" Gong") }
                )
                FilterChip(
                    selected = selectedType == TargetGeometryType.IPSC_A_ZONE,
                    onClick = { selectedType = TargetGeometryType.IPSC_A_ZONE },
                    label = { Text("IPSC A") }
                )
                FilterChip(
                    selected = selectedType == TargetGeometryType.IPSC_FULL_SILHOUETTE,
                    onClick = { selectedType = TargetGeometryType.IPSC_FULL_SILHOUETTE },
                    label = { Text("IPSC Full") }
                )
                FilterChip(
                    selected = selectedType == TargetGeometryType.NATO_E_TYPE,
                    onClick = { selectedType = TargetGeometryType.NATO_E_TYPE },
                    label = { Text("NATO E") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Field Uncertainties Sliders
            Text(
                text = "Field Uncertainty Margins",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            // MV SD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Muzzle Velocity SD", style = MaterialTheme.typography.labelMedium)
                Text(text = "±${mvSdFps.roundToInt()} fps", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = mvSdFps,
                onValueChange = { mvSdFps = it },
                valueRange = 5f..35f,
                modifier = Modifier.fillMaxWidth()
            )

            // Range SD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Range Error SD", style = MaterialTheme.typography.labelMedium)
                Text(text = "±${"%.1f".format(rangeSdPercent)}%", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = rangeSdPercent,
                onValueChange = { rangeSdPercent = it },
                valueRange = 0.5f..5.0f,
                modifier = Modifier.fillMaxWidth()
            )

            // Wind SD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Wind Speed Uncertainty", style = MaterialTheme.typography.labelMedium)
                Text(text = "±${"%.1f".format(windSdMps)} m/s", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = windSdMps,
                onValueChange = { windSdMps = it },
                valueRange = 0.3f..3.0f,
                modifier = Modifier.fillMaxWidth()
            )

            // Rifle Precision MOA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Rifle Mechanical Precision", style = MaterialTheme.typography.labelMedium)
                Text(text = "${"%.2f".format(rifleMoa)} MOA", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = rifleMoa,
                onValueChange = { rifleMoa = it },
                valueRange = 0.25f..2.0f,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val targetDims = TargetDimensions.forType(selectedType)
                    val uncertainties = WezUncertainties(
                        muzzleVelocitySdFps = mvSdFps,
                        rangeErrorSdPercent = rangeSdPercent,
                        windSpeedSdMps = windSdMps,
                        riflePrecisionMoa = rifleMoa
                    )
                    onRunSimulation(targetDims, uncertainties)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(imageVector = Icons.Default.Casino, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Run 1,000-Shot Monte Carlo WEZ")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WezScatterPlotCanvas(
    simulationResult: WezSimulationResult,
    targetDimensions: TargetDimensions,
    modifier: Modifier = Modifier
) {
    val targetFillColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val targetBorderColor = MaterialTheme.colorScheme.outline
    val hitColor = Color(0xFF00E676)
    val missColor = Color(0xFFFF5252).copy(alpha = 0.5f)
    val centerLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)

        // Fit maximum dimension of target plus margin (1.8x)
        val maxTargetDimCm = max(targetDimensions.widthCm, targetDimensions.heightCm).coerceAtLeast(40f)
        val viewExtentCm = maxTargetDimCm * 1.8f
        val pixelsPerCm = (size.minDimension / viewExtentCm)

        // Draw crosshair axes
        drawLine(
            color = centerLineColor,
            start = Offset(center.x, 0f),
            end = Offset(center.x, size.height),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = centerLineColor,
            start = Offset(0f, center.y),
            end = Offset(size.width, center.y),
            strokeWidth = 1.dp.toPx()
        )

        // Draw Target Silhouette
        val halfWCm = targetDimensions.widthCm / 2f
        val halfHCm = targetDimensions.heightCm / 2f
        val targetWidthPx = targetDimensions.widthCm * pixelsPerCm
        val targetHeightPx = targetDimensions.heightCm * pixelsPerCm

        if (targetDimensions.isCircular) {
            val radiusPx = halfWCm * pixelsPerCm
            drawCircle(
                color = targetFillColor,
                radius = radiusPx,
                center = center
            )
            drawCircle(
                color = targetBorderColor,
                radius = radiusPx,
                center = center,
                style = Stroke(width = 2.dp.toPx())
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
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Draw Monte Carlo Dispersion Impact Dots
        val packed = simulationResult.impactCoordinatesPacked
        val numPoints = packed.size / 2

        for (i in 0 until numPoints) {
            val xCm = packed[i * 2]
            val yCm = packed[i * 2 + 1]

            val isHit = if (targetDimensions.isCircular) {
                hypot(xCm.toDouble(), yCm.toDouble()) <= halfWCm.toDouble()
            } else {
                abs(xCm) <= halfWCm && abs(yCm) <= halfHCm
            }

            // Invert y so positive elevation offset is plotted above center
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
