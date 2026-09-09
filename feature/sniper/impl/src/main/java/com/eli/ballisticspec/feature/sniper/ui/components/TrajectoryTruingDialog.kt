package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.usecase.TruingInput
import com.eli.ballisticspec.domain.usecase.TruingMode
import com.eli.ballisticspec.domain.usecase.TruingResult
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun TrajectoryTruingDialog(
    profile: ShootingProfile,
    currentDistanceMeters: Float,
    turretIncrement: TurretIncrement,
    validateTruingUseCase: ValidateTrajectoryTruingUseCase,
    onDismissRequest: () -> Unit,
    onApplyTruedVelocity: (truedVelocityFps: Float, saveToProfile: Boolean) -> Unit,
    onApplyTruedBc: (truedBc: Float, saveToProfile: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(TruingMode.MUZZLE_VELOCITY) }
    var distanceText by remember { mutableStateOf(currentDistanceMeters.roundToInt().toString()) }
    var observedClicks by remember { mutableIntStateOf(40) }
    var isCalculating by remember { mutableStateOf(false) }
    var truingResult by remember { mutableStateOf<TruingResult?>(null) }

    BallisticSpecDialog(
        onDismissRequest = onDismissRequest,
        title = "Trajectory Validation (Truing)",
        icon = BallisticIcons.Target,
        confirmText = "Close",
        onConfirm = onDismissRequest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mode Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = mode == TruingMode.MUZZLE_VELOCITY,
                    onClick = { mode = TruingMode.MUZZLE_VELOCITY; truingResult = null },
                    label = { Text("True Velocity (V0)", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = mode == TruingMode.BALLISTIC_COEFFICIENT,
                    onClick = { mode = TruingMode.BALLISTIC_COEFFICIENT; truingResult = null },
                    label = { Text("True BC (Drag)", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = if (mode == TruingMode.MUZZLE_VELOCITY) {
                    "Calibrates actual muzzle velocity based on observed target drop at supersonic mid-range (300 - 600m)."
                } else {
                    "Calibrates aerodynamic ballistic coefficient based on observed drop at extended transonic range (700m+)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Target Distance Input
            OutlinedTextField(
                value = distanceText,
                onValueChange = { distanceText = it; truingResult = null },
                label = { Text("Target Distance (Meters)") },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Observed Elevation Clicks
            Text(
                text = "Actual Dialed Elevation to Hit Center:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                FilledTonalIconButton(
                    onClick = {
                        observedClicks = (observedClicks - 10).coerceAtLeast(1)
                        truingResult = null
                    }
                ) {
                    Text("-10", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(6.dp))

                FilledTonalIconButton(
                    onClick = {
                        observedClicks = (observedClicks - 1).coerceAtLeast(1)
                        truingResult = null
                    }
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease Clicks")
                }

                Spacer(modifier = Modifier.width(12.dp))

                val clickMil = turretIncrement.stepMOA / 3.43775f
                val dialMil = observedClicks * clickMil
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$observedClicks clk",
                        style = MaterialTheme.typography.headlineSmall.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "(${ "%.2f".format(dialMil) } MIL / ${ "%.2f".format(dialMil * 3.43775f) } MOA)",
                        style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                FilledTonalIconButton(
                    onClick = {
                        observedClicks = observedClicks + 1
                        truingResult = null
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase Clicks")
                }

                Spacer(modifier = Modifier.width(6.dp))

                FilledTonalIconButton(
                    onClick = {
                        observedClicks = observedClicks + 10
                        truingResult = null
                    }
                ) {
                    Text("+10", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }

            // Calculate Action
            BallisticSpecButton(
                text = if (isCalculating) "Calculating Calibration..." else "Calculate Trued Calibration",
                onClick = {
                    val distM = distanceText.toFloatOrNull() ?: currentDistanceMeters
                    isCalculating = true
                    scope.launch {
                        val result = validateTruingUseCase(
                            TruingInput(
                                profile = profile,
                                targetDistanceMeters = distM,
                                observedElevationClicks = observedClicks,
                                turretIncrement = turretIncrement,
                                mode = mode
                            )
                        )
                        truingResult = result
                        isCalculating = false
                    }
                },
                enabled = !isCalculating,
                variant = BallisticSpecButtonVariant.PRIMARY,
                modifier = Modifier.fillMaxWidth()
            )

            // Comparison Result Card
            truingResult?.let { result ->
                BallisticSpecCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (mode == TruingMode.MUZZLE_VELOCITY) "CALIBRATED VELOCITY" else "CALIBRATED BC",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Converged",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(2.dp)
                            )
                        }

                        if (mode == TruingMode.MUZZLE_VELOCITY) {
                            Text(
                                text = "${result.truedVelocityFps.roundToInt()} FPS (${result.truedVelocityMps.roundToInt()} m/s)",
                                style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val deltaSign = if (result.deltaVelocityFps >= 0f) "+" else ""
                            Text(
                                text = "Baseline: ${result.originalVelocityFps.roundToInt()} FPS ($deltaSign${result.deltaVelocityFps.roundToInt()} FPS adjustment)",
                                style = MaterialTheme.typography.bodySmall.withTabularDigits(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "G1/G7 BC: ${"%.3f".format(result.truedBc)}",
                                style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val deltaSign = if (result.deltaBc >= 0f) "+" else ""
                            Text(
                                text = "Baseline BC: ${"%.3f".format(result.originalBc)} ($deltaSign${"%.3f".format(result.deltaBc)})",
                                style = MaterialTheme.typography.bodySmall.withTabularDigits(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "Simulated Elevation at Target: ${"%.2f".format(result.simulatedElevationMil)} MIL",
                            style = MaterialTheme.typography.bodySmall.withTabularDigits(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BallisticSpecButton(
                                text = "Apply to Session",
                                onClick = {
                                    if (mode == TruingMode.MUZZLE_VELOCITY) {
                                        onApplyTruedVelocity(result.truedVelocityFps, false)
                                    } else {
                                        onApplyTruedBc(result.truedBc, false)
                                    }
                                    onDismissRequest()
                                },
                                variant = BallisticSpecButtonVariant.OUTLINED,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            )

                            BallisticSpecButton(
                                text = "Apply to Profile",
                                onClick = {
                                    if (mode == TruingMode.MUZZLE_VELOCITY) {
                                        onApplyTruedVelocity(result.truedVelocityFps, true)
                                    } else {
                                        onApplyTruedBc(result.truedBc, true)
                                    }
                                    onDismissRequest()
                                },
                                variant = BallisticSpecButtonVariant.PRIMARY,
                                modifier = Modifier.weight(1.2f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

