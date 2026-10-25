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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.usecase.TruingInput
import com.eli.ballisticspec.domain.usecase.TruingMode
import com.eli.ballisticspec.domain.usecase.TruingResult
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import java.util.Locale
import kotlin.math.abs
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
    var mode by remember(profile, currentDistanceMeters, turretIncrement) { mutableStateOf(TruingMode.MUZZLE_VELOCITY) }
    var distanceText by remember(profile, currentDistanceMeters, turretIncrement) {
        mutableStateOf(if (currentDistanceMeters.isFinite()) currentDistanceMeters.toString() else "")
    }
    var observedClicks by remember(profile, currentDistanceMeters, turretIncrement) { mutableIntStateOf(40) }
    var isCalculating by remember(profile, currentDistanceMeters, turretIncrement) { mutableStateOf(false) }
    var truingResult by remember(profile, currentDistanceMeters, turretIncrement) { mutableStateOf<TruingResult?>(null) }
    var acceptedInput by remember(profile, currentDistanceMeters, turretIncrement) { mutableStateOf<TruingInput?>(null) }
    var calculationError by remember(profile, currentDistanceMeters, turretIncrement) { mutableStateOf(false) }
    var requestGeneration by remember(profile, currentDistanceMeters, turretIncrement) { mutableLongStateOf(0L) }
    var requestJob by remember(profile, currentDistanceMeters, turretIncrement) { mutableStateOf<Job?>(null) }

    fun invalidateCalculation() {
        requestGeneration++
        requestJob?.cancel()
        requestJob = null
        isCalculating = false
        truingResult = null
        acceptedInput = null
        calculationError = false
    }

    fun dismiss() {
        invalidateCalculation()
        onDismissRequest()
    }

    DisposableEffect(profile, currentDistanceMeters, turretIncrement) {
        onDispose {
            requestGeneration++
            requestJob?.cancel()
        }
    }

    BallisticSpecDialog(
        onDismissRequest = ::dismiss,
        title = stringResource(R.string.tools_truing_title),
        icon = BallisticIcons.Target,
        confirmText = stringResource(R.string.shot_timer_close),
        onConfirm = ::dismiss,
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
                    onClick = { invalidateCalculation(); mode = TruingMode.MUZZLE_VELOCITY },
                    label = { Text(stringResource(R.string.truing_velocity_mode), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = mode == TruingMode.BALLISTIC_COEFFICIENT,
                    onClick = { invalidateCalculation(); mode = TruingMode.BALLISTIC_COEFFICIENT },
                    label = { Text(stringResource(R.string.truing_bc_mode), style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = if (mode == TruingMode.MUZZLE_VELOCITY) {
                    stringResource(R.string.truing_velocity_description)
                } else {
                    stringResource(R.string.truing_bc_description)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Target Distance Input
            OutlinedTextField(
                value = distanceText,
                onValueChange = { invalidateCalculation(); distanceText = it },
                label = { Text(stringResource(R.string.truing_target_distance)) },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Observed Elevation Clicks
            Text(
                text = stringResource(R.string.truing_actual_elevation),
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
                        invalidateCalculation()
                    }
                ) {
                    Text("-10", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(6.dp))

                FilledTonalIconButton(
                    onClick = {
                        observedClicks = (observedClicks - 1).coerceAtLeast(1)
                        invalidateCalculation()
                    }
                ) {
                    Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.truing_decrease_clicks_cd))
                }

                Spacer(modifier = Modifier.width(12.dp))

                val clickMil = turretIncrement.stepMOA / 3.43775f * profile.trueClickValueRatio
                val dialMil = observedClicks * clickMil
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.truing_clicks_format, observedClicks),
                        style = MaterialTheme.typography.headlineSmall.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "(${ "%.2f".format(Locale.US, dialMil) } MIL / ${ "%.2f".format(Locale.US, dialMil * 3.43775f) } MOA)",
                        style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                FilledTonalIconButton(
                    onClick = {
                        observedClicks = observedClicks + 1
                        invalidateCalculation()
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.truing_increase_clicks_cd))
                }

                Spacer(modifier = Modifier.width(6.dp))

                FilledTonalIconButton(
                    onClick = {
                        observedClicks = observedClicks + 10
                        invalidateCalculation()
                    }
                ) {
                    Text("+10", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }

            // Calculate Action
            BallisticSpecButton(
                text = if (isCalculating) stringResource(R.string.truing_calculating) else stringResource(R.string.truing_calculate),
                onClick = {
                    invalidateCalculation()
                    val distM = distanceText.toFloatOrNull()
                    if (distM == null || !distM.isFinite() || distM <= 0f) {
                        calculationError = true
                    } else {
                        val requestInput = TruingInput(
                            profile = profile,
                            targetDistanceMeters = distM,
                            observedElevationClicks = observedClicks,
                            turretIncrement = turretIncrement,
                            mode = mode
                        )
                        val requestId = requestGeneration
                        isCalculating = true
                        val job = scope.launch(start = CoroutineStart.LAZY) {
                            try {
                                val result = validateTruingUseCase(requestInput)
                                if (requestId == requestGeneration) {
                                    acceptedInput = requestInput
                                    truingResult = result
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                if (requestId == requestGeneration) calculationError = true
                            } finally {
                                if (requestId == requestGeneration) {
                                    isCalculating = false
                                    requestJob = null
                                }
                            }
                        }
                        requestJob = job
                        job.start()
                    }
                },
                enabled = !isCalculating,
                variant = BallisticSpecButtonVariant.PRIMARY,
                modifier = Modifier.fillMaxWidth()
            )

            if (calculationError) {
                Text(
                    text = stringResource(R.string.err_failed_calculate_trajectory),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Comparison Result Card
            truingResult?.let { result ->
                val currentInput = distanceText.toFloatOrNull()?.let { currentDistance ->
                    TruingInput(
                        profile = profile,
                        targetDistanceMeters = currentDistance,
                        observedElevationClicks = observedClicks,
                        turretIncrement = turretIncrement,
                        mode = mode
                    )
                }
                val calibratedValueValid = if (mode == TruingMode.MUZZLE_VELOCITY) {
                    result.truedVelocityFps.isFinite() && result.truedVelocityFps > 0f
                } else {
                    result.truedBc.isFinite() && result.truedBc > 0f
                }
                val canApply = result.isConverged && acceptedInput == currentInput &&
                    calibratedValueValid && result.simulatedElevationMil.isFinite() &&
                    result.targetElevationMil.isFinite() &&
                    abs(result.simulatedElevationMil - result.targetElevationMil) < 0.005f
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
                                text = if (!canApply) {
                                    stringResource(R.string.sniper_solution_unavailable)
                                } else if (mode == TruingMode.MUZZLE_VELOCITY) {
                                    stringResource(R.string.truing_calibrated_velocity)
                                } else {
                                    stringResource(R.string.truing_calibrated_bc)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (canApply) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = stringResource(R.string.truing_converged_cd),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(2.dp)
                                )
                            }
                        }

                        if (canApply && mode == TruingMode.MUZZLE_VELOCITY) {
                            Text(
                                text = "${result.truedVelocityFps.roundToInt()} FPS (${result.truedVelocityMps.roundToInt()} m/s)",
                                style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val deltaSign = if (result.deltaVelocityFps >= 0f) "+" else ""
                            Text(
                                text = stringResource(
                                    R.string.truing_baseline_velocity_format,
                                    result.originalVelocityFps.roundToInt().toString(),
                                    "$deltaSign${result.deltaVelocityFps.roundToInt()}"
                                ),
                                style = MaterialTheme.typography.bodySmall.withTabularDigits(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (canApply) {
                            Text(
                                text = "G1/G7 BC: ${"%.3f".format(result.truedBc)}",
                                style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val deltaSign = if (result.deltaBc >= 0f) "+" else ""
                            Text(
                                text = stringResource(
                                    R.string.truing_baseline_bc_format,
                                    "%.3f".format(result.originalBc),
                                    "$deltaSign${"%.3f".format(result.deltaBc)}"
                                ),
                                style = MaterialTheme.typography.bodySmall.withTabularDigits(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = stringResource(
                                R.string.truing_simulated_elevation_format,
                                "%.2f".format(result.simulatedElevationMil)
                            ),
                            style = MaterialTheme.typography.bodySmall.withTabularDigits(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BallisticSpecButton(
                                text = stringResource(R.string.truing_apply_session),
                                onClick = {
                                    if (canApply) {
                                        if (mode == TruingMode.MUZZLE_VELOCITY) {
                                            onApplyTruedVelocity(result.truedVelocityFps, false)
                                        } else {
                                            onApplyTruedBc(result.truedBc, false)
                                        }
                                        dismiss()
                                    }
                                },
                                enabled = canApply,
                                variant = BallisticSpecButtonVariant.OUTLINED,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            )

                            BallisticSpecButton(
                                text = stringResource(R.string.truing_apply_profile),
                                onClick = {
                                    if (canApply) {
                                        if (mode == TruingMode.MUZZLE_VELOCITY) {
                                            onApplyTruedVelocity(result.truedVelocityFps, true)
                                        } else {
                                            onApplyTruedBc(result.truedBc, true)
                                        }
                                        dismiss()
                                    }
                                },
                                enabled = canApply,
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
