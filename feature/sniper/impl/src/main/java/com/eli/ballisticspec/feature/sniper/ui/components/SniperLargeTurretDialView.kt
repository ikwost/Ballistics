package com.eli.ballisticspec.feature.sniper.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
    var isElevationDialed by remember(dialedElevationMil) { mutableStateOf(abs(dialedElevationMil) > 0.05f) }
    var isWindageDialed by remember(dialedWindageMil) { mutableStateOf(abs(dialedWindageMil) > 0.05f) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                        isElevationDialed = nextElev
                        onUpdateDialedTurret?.invoke(
                            if (nextElev) solution.elevationMil else 0f,
                            if (isWindageDialed) solution.windageMilAvg else 0f
                        )
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    },
                    modifier = Modifier.weight(1f)
                )

                // Windage Turret Knob
                TurretKnobCard(
                    title = stringResource(R.string.turret_windage_title),
                    direction = windDir,
                    clicks = abs(windClicks),
                    angularValue = abs(windAngle),
                    angularUnit = angularUnitLabel,
                    revLabel = sniperHudText(R.string.sniper_turret_gust_clicks_format, windDir, abs(windGustClicks)),
                    subLabel = sniperHudText(R.string.sniper_turret_hold_format, "%.1f".format(Locale.US, abs(windGustAngle)), angularUnitLabel),
                    isDialed = isWindageDialed,
                    onToggleDialed = {
                        val nextWind = !isWindageDialed
                        isWindageDialed = nextWind
                        onUpdateDialedTurret?.invoke(
                            if (isElevationDialed) solution.elevationMil else 0f,
                            if (nextWind) solution.windageMilAvg else 0f
                        )
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                thickness = 1.dp
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Status Bar & Quick Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                            isElevationDialed = false
                            isWindageDialed = false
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
    val borderColor = if (isDialed) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }
    val bgColor = if (isDialed) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Responsive Tactical Knob Ring
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val knobDiameter = (maxWidth * 0.65f).coerceIn(70.dp, 88.dp)
                val outlineColor = MaterialTheme.colorScheme.outlineVariant

                Box(
                    modifier = Modifier.size(knobDiameter),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(knobDiameter)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f - 3.dp.toPx()

                        // Outer dial body
                        drawCircle(
                            color = outlineColor.copy(alpha = 0.35f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 2.5.dp.toPx())
                        )

                        // 12 Knurled Gripping Grooves
                        for (i in 0 until 12) {
                            val angle = (i * 30.0 - 90.0) * (PI / 180.0)
                            val outerX = center.x + radius * cos(angle).toFloat()
                            val outerY = center.y + radius * sin(angle).toFloat()
                            val innerX = center.x + (radius - 4.dp.toPx()) * cos(angle).toFloat()
                            val innerY = center.y + (radius - 4.dp.toPx()) * sin(angle).toFloat()

                            drawLine(
                                color = outlineColor.copy(alpha = 0.7f),
                                start = Offset(innerX, innerY),
                                end = Offset(outerX, outerY),
                                strokeWidth = 1.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = direction,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "$clicks",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.sniper_turret_clicks_short),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Angle representation with tabular digits
            Text(
                text = "${"%.1f".format(Locale.US, angularValue)} $angularUnit",
                style = MaterialTheme.typography.titleSmall.withTabularDigits(),
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )

            if (revLabel.isNotEmpty()) {
                Text(
                    text = revLabel,
                    style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                color = MaterialTheme.colorScheme.outline
            )

            Spacer(modifier = Modifier.height(8.dp))

            // "Dialed" Toggle Button
            BallisticSpecButton(
                text = stringResource(if (isDialed) R.string.sniper_turret_dialed else R.string.sniper_turret_tap_dialed),
                onClick = onToggleDialed,
                variant = if (isDialed) BallisticSpecButtonVariant.PRIMARY else BallisticSpecButtonVariant.TONAL,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = CircleShape
            )
        }
    }
}
