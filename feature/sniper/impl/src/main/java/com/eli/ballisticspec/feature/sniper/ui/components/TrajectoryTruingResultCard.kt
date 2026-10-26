package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.usecase.TruingInput
import com.eli.ballisticspec.domain.usecase.TruingMode
import com.eli.ballisticspec.domain.usecase.TruingResult
import kotlin.math.abs
import kotlin.math.roundToInt
import java.util.Locale

@Composable
internal fun TrajectoryTruingResultCard(
    result: TruingResult,
    mode: TruingMode,
    distanceText: String,
    observedClicks: Int,
    profile: ShootingProfile,
    turretIncrement: TurretIncrement,
    acceptedInput: TruingInput?,
    onApplyTruedVelocity: (truedVelocityFps: Float, saveToProfile: Boolean) -> Unit,
    onApplyTruedBc: (truedBc: Float, saveToProfile: Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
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
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        !canApply -> stringResource(R.string.sniper_solution_unavailable)
                        mode == TruingMode.MUZZLE_VELOCITY -> stringResource(R.string.truing_calibrated_velocity)
                        else -> stringResource(R.string.truing_calibrated_bc)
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
                    text = stringResource(
                        R.string.truing_velocity_dual_unit_format,
                        result.truedVelocityFps.roundToInt(),
                        result.truedVelocityMps.roundToInt()
                    ),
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
                    text = stringResource(R.string.truing_bc_header_format, result.truedBc),
                    style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )
                val deltaSign = if (result.deltaBc >= 0f) "+" else ""
                Text(
                    text = stringResource(
                        R.string.truing_baseline_bc_format,
                        String.format(Locale.US, "%.3f", result.originalBc),
                        "$deltaSign${String.format(Locale.US, "%.3f", result.deltaBc)}"
                    ),
                    style = MaterialTheme.typography.bodySmall.withTabularDigits(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = stringResource(
                    R.string.truing_simulated_elevation_format,
                    String.format(Locale.US, "%.2f", result.simulatedElevationMil)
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
                            if (mode == TruingMode.MUZZLE_VELOCITY) onApplyTruedVelocity(result.truedVelocityFps, false)
                            else onApplyTruedBc(result.truedBc, false)
                            onDismiss()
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
                            if (mode == TruingMode.MUZZLE_VELOCITY) onApplyTruedVelocity(result.truedVelocityFps, true)
                            else onApplyTruedBc(result.truedBc, true)
                            onDismiss()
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
