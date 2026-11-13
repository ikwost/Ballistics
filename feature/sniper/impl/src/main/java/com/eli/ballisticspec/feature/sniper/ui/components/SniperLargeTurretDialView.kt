package com.eli.ballisticspec.feature.sniper.ui.components

import com.eli.ballisticspec.core.ui.components.turret.BallisticTurretKnobCard

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.HorizontalDirection
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.VerticalDirection
import com.eli.ballisticspec.core.common.R
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-Visibility Tactical Turret Dial View for physical scope adjustments.
 * Responsive knob scaling for middle to large screens, chassis-mounted or benchrest use.
 */
@Composable
fun SniperLargeTurretDialView(
    solution: SniperFiringSolution?,
    isMetric: Boolean,
    modifier: Modifier = Modifier,
    dialedElevationMil: Float = 0f,
    dialedWindageMil: Float = 0f,
    onUpdateDialedTurret: ((Float, Float) -> Unit)? = null
) {
    if (solution == null) {
        BallisticSpecCard(modifier = modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.sniper_solution_unavailable),
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val view = LocalView.current
    val isElevationDialed = abs(dialedElevationMil) > 0.05f
    val isWindageDialed = abs(dialedWindageMil) > 0.05f

    val angularUnit = solution?.angularUnit ?: AngularCorrectionUnit.MIL
    val angularUnitLabel = angularUnit.name

    // Elevation metrics
    val elevClicks = solution?.dialClicksElevation ?: 0
    val elevDir = sniperElevationDirection(solution?.dialDirectionElevation ?: VerticalDirection.UP)
    val elevAngle = solution?.activeElevationAngle ?: 0f

    // Windage metrics
    val windClicks = solution?.dialClicksWindageAvg ?: 0
    val windDir = sniperWindDirection(solution?.dialDirectionWindage ?: HorizontalDirection.RIGHT)
    val windAngle = solution?.activeWindageAvgAngle ?: 0f
    val windGustClicks = solution?.dialClicksWindageGust ?: 0
    val windGustAngle = if (angularUnit == AngularCorrectionUnit.MIL) (solution?.windageMilGust ?: 0f) else (solution?.windageMoaGust ?: 0f)

    val turretLabel = when (solution?.turretIncrement) {
        com.eli.ballisticspec.core.model.TurretIncrement.MOA_QUARTER -> stringResource(R.string.turret_quarter_moa)
        com.eli.ballisticspec.core.model.TurretIncrement.MOA_HALF -> stringResource(R.string.turret_half_moa)
        com.eli.ballisticspec.core.model.TurretIncrement.MOA_EIGHTH -> stringResource(R.string.turret_eighth_moa)
        com.eli.ballisticspec.core.model.TurretIncrement.MIL_TENTH -> stringResource(R.string.turret_tenth_mil)
        com.eli.ballisticspec.core.model.TurretIncrement.MIL_HALF_TENTH -> stringResource(R.string.turret_half_tenth_mil)
        else -> if (angularUnit == AngularCorrectionUnit.MIL) stringResource(R.string.turret_tenth_mil) else stringResource(R.string.turret_quarter_moa)
    }

    BallisticSpecCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.sniper_turret_cockpit_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = sniperHudText(R.string.sniper_turret_increment_clicks_format, turretLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Dual Turret Dials: Elevation (Primary) and Windage (Secondary)
            TurretColumns(
                elevation = { slotModifier ->
                // Elevation Turret Knob
                TurretKnobCard(
                    title = stringResource(R.string.turret_elevation_title),
                    direction = elevDir,
                    clicks = abs(elevClicks),
                    angularValue = abs(elevAngle),
                    angularUnit = angularUnitLabel,
                    revLabel = "",
                    subLabel = if (isMetric) {
                        sniperHudText(R.string.sniper_turret_drop_format, "${"%.1f".format(Locale.US, solution?.linearDropCm ?: 0f)} cm")
                    } else {
                        sniperHudText(R.string.sniper_turret_drop_format, "${"%.1f".format(Locale.US, solution?.linearDropInches ?: 0f)}\"")
                    },
                    isDialed = isElevationDialed,
                    onToggleDialed = {
                        val nextElev = !isElevationDialed
                        onUpdateDialedTurret?.invoke(
                            if (nextElev) solution.elevationMil else 0f,
                            if (isWindageDialed) solution.windageMilAvg else 0f
                        )
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    },
                    modifier = slotModifier
                )
                },
                windage = { slotModifier ->
                // Windage Turret Knob
                TurretKnobCard(
                    title = stringResource(R.string.turret_windage_title),
                    direction = windDir,
                    clicks = abs(windClicks),
                    angularValue = abs(windAngle),
                    angularUnit = angularUnitLabel,
                    revLabel = sniperHudText(R.string.sniper_turret_gust_clicks_format,
                        when {
                            windGustClicks > 0 -> sniperWindDirection(HorizontalDirection.RIGHT)
                            windGustClicks < 0 -> sniperWindDirection(HorizontalDirection.LEFT)
                            else -> ""
                        }, abs(windGustClicks)),
                    subLabel = sniperHudText(R.string.sniper_turret_hold_format, "%.1f".format(Locale.US, abs(windGustAngle)), angularUnitLabel),
                    isDialed = isWindageDialed,
                    onToggleDialed = {
                        val nextWind = !isWindageDialed
                        onUpdateDialedTurret?.invoke(
                            if (isElevationDialed) solution.elevationMil else 0f,
                            if (nextWind) solution.windageMilAvg else 0f
                        )
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    },
                    modifier = slotModifier
                )
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                thickness = 1.dp
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Status Bar & Quick Reset
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val allDialed = isElevationDialed && isWindageDialed
                    val statusIcon = if (allDialed) Icons.Default.CheckCircle else Icons.Default.RestartAlt
                    val statusTint = if (allDialed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (allDialed) R.string.sniper_turrets_all_dialed else R.string.sniper_turrets_ready),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusTint
                    )
                }

                if (isElevationDialed || isWindageDialed) {
                    FilledTonalButton(
                        onClick = {
                            onUpdateDialedTurret?.invoke(0f, 0f)
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(stringResource(R.string.sniper_turrets_reset), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun TurretColumns(
    elevation: @Composable (Modifier) -> Unit,
    windage: @Composable (Modifier) -> Unit
) {
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 280.dp || fontScale >= 1.5f) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                elevation(Modifier.fillMaxWidth())
                windage(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    elevation(Modifier.fillMaxWidth())
                }
                Box(modifier = Modifier.weight(1f)) {
                    windage(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun TurretKnobCard(
    title: String,
    direction: String,
    clicks: Int,
    angularValue: Float,
    angularUnit: String,
    revLabel: String,
    subLabel: String,
    isDialed: Boolean,
    onToggleDialed: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f) {
        FilledTonalButton(onClick = onToggleDialed, modifier = modifier,
            shape = MaterialTheme.shapes.medium,
            contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge)
                Text(sniperHudText(R.string.sniper_dial_clicks_format, direction, clicks),
                    style = MaterialTheme.typography.titleLarge)
                Text("${"%.1f".format(Locale.US, angularValue)} $angularUnit")
                if (revLabel.isNotEmpty()) Text(revLabel)
                Text(subLabel)
                Text(stringResource(if (isDialed) R.string.sniper_turret_dialed else R.string.sniper_turret_tap_dialed))
            }
        }
        return
    }
    BallisticTurretKnobCard(
        title = title,
        direction = direction,
        clicks = clicks,
        angularValueText = "${"%.1f".format(Locale.US, angularValue)} $angularUnit",
        revLabel = revLabel,
        subLabel = subLabel,
        isDialed = isDialed,
        onToggleDialed = onToggleDialed,
        modifier = modifier
    )
}
