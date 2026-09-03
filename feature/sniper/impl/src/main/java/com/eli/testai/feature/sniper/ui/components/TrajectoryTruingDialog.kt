package com.eli.testai.feature.sniper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.domain.usecase.TruingInput
import com.eli.testai.domain.usecase.TruingMode
import com.eli.testai.domain.usecase.TruingResult
import com.eli.testai.domain.usecase.ValidateTrajectoryTruingUseCase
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

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = "Trajectory Validation (Truing)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mode Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = mode == TruingMode.MUZZLE_VELOCITY,
                        onClick = { mode = TruingMode.MUZZLE_VELOCITY; truingResult = null },
                        label = { Text("True Velocity (V0)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = mode == TruingMode.BALLISTIC_COEFFICIENT,
                        onClick = { mode = TruingMode.BALLISTIC_COEFFICIENT; truingResult = null },
                        label = { Text("True BC (Drag)") },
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
                            observedClicks = (observedClicks - 1).coerceAtLeast(1)
                            truingResult = null
                        }
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease Clicks")
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    val clickMil = turretIncrement.stepMOA / 3.43775f
                    val dialMil = observedClicks * clickMil
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$observedClicks clk",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "(${ "%.2f".format(dialMil) } MIL / ${ "%.2f".format(dialMil * 3.43775f) } MOA)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    FilledTonalIconButton(
                        onClick = {
                            observedClicks = observedClicks + 1
                            truingResult = null
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase Clicks")
                    }
                }

                // Calculate Action
                Button(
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
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isCalculating
                ) {
                    if (isCalculating) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Text("Calculate Trued Calibration")
                    }
                }

                // Comparison Result Card
                truingResult?.let { result ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                Icon(Icons.Default.CheckCircle, contentDescription = "Converged", tint = MaterialTheme.colorScheme.primary)
                            }

                            if (mode == TruingMode.MUZZLE_VELOCITY) {
                                Text(
                                    text = "${result.truedVelocityFps.roundToInt()} FPS (${result.truedVelocityMps.roundToInt()} m/s)",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val deltaSign = if (result.deltaVelocityFps >= 0f) "+" else ""
                                Text(
                                    text = "Baseline: ${result.originalVelocityFps.roundToInt()} FPS ($deltaSign${result.deltaVelocityFps.roundToInt()} FPS adjustment)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "G1/G7 BC: ${"%.3f".format(result.truedBc)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val deltaSign = if (result.deltaBc >= 0f) "+" else ""
                                Text(
                                    text = "Baseline BC: ${"%.3f".format(result.originalBc)} ($deltaSign${"%.3f".format(result.deltaBc)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (mode == TruingMode.MUZZLE_VELOCITY) {
                                            onApplyTruedVelocity(result.truedVelocityFps, false)
                                        } else {
                                            onApplyTruedBc(result.truedBc, false)
                                        }
                                        onDismissRequest()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Session Only", fontSize = 11.sp)
                                }

                                Button(
                                    onClick = {
                                        if (mode == TruingMode.MUZZLE_VELOCITY) {
                                            onApplyTruedVelocity(result.truedVelocityFps, true)
                                        } else {
                                            onApplyTruedBc(result.truedBc, true)
                                        }
                                        onDismissRequest()
                                    },
                                    modifier = Modifier.weight(1.2f)
                                ) {
                                    Text("Apply to Profile", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Close")
            }
        }
    )
}
