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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.SniperFiringSolution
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
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var isElevationDialed by remember { mutableStateOf(false) }
    var isWindageDialed by remember { mutableStateOf(false) }

    val isMil = solution?.isMilOptic ?: true
    val angularUnit = if (isMil) "MIL" else "MOA"

    // Elevation metrics
    val elevClicks = solution?.dialClicksElevation ?: 0
    val elevDir = solution?.dialDirectionElevation ?: "UP"
    val elevAngle = if (isMil) (solution?.elevationMil ?: 0f) else (solution?.elevationMoa ?: 0f)
    val clicksPerRev = if (isMil) 100 else 60 // 10 MIL/rev (0.1 MIL clicks) or 15 MOA/rev (1/4 MOA clicks)
    val elevRevs = abs(elevClicks) / clicksPerRev
    val elevRemainder = abs(elevClicks) % clicksPerRev

    // Windage metrics
    val windClicks = solution?.dialClicksWindageAvg ?: 0
    val windDir = solution?.dialDirectionWindage ?: "R"
    val windAngle = if (isMil) (solution?.windageMilAvg ?: 0f) else (solution?.windageMoaAvg ?: 0f)
    val windGustClicks = solution?.dialClicksWindageGust ?: 0
    val windGustAngle = if (isMil) (solution?.windageMilGust ?: 0f) else (solution?.windageMoaGust ?: 0f)

    val turretLabel = when (solution?.turretIncrement) {
        com.eli.ballisticspec.core.model.TurretIncrement.MOA_QUARTER -> "1/4 MOA"
        com.eli.ballisticspec.core.model.TurretIncrement.MOA_HALF -> "1/2 MOA"
        com.eli.ballisticspec.core.model.TurretIncrement.MOA_EIGHTH -> "1/8 MOA"
        com.eli.ballisticspec.core.model.TurretIncrement.MIL_TENTH -> "0.1 MIL"
        com.eli.ballisticspec.core.model.TurretIncrement.MIL_HALF_TENTH -> "0.05 MIL"
        else -> if (isMil) "0.1 MIL" else "1/4 MOA"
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
                    text = "OPTIC TURRET COCKPIT",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "$turretLabel Clicks",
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
                    title = "ELEVATION",
                    direction = elevDir,
                    clicks = abs(elevClicks),
                    angularValue = abs(elevAngle),
                    angularUnit = angularUnit,
                    revLabel = if (elevRevs > 0) "REV $elevRevs + $elevRemainder clk" else "REV 0 ($elevRemainder clk)",
                    subLabel = if (isMetric) {
                        "${"%.1f".format(solution?.linearDropCm ?: 0f)} cm drop"
                    } else {
                        "${"%.1f".format(solution?.linearDropInches ?: 0f)}\" drop"
                    },
                    isDialed = isElevationDialed,
                    onToggleDialed = {
                        isElevationDialed = !isElevationDialed
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    },
                    modifier = Modifier.weight(1f)
                )

                // Windage Turret Knob
                TurretKnobCard(
                    title = "WINDAGE",
                    direction = windDir,
                    clicks = abs(windClicks),
                    angularValue = abs(windAngle),
                    angularUnit = angularUnit,
                    revLabel = "GUST: $windDir ${abs(windGustClicks)} clk",
                    subLabel = "Hold: ${"%.1f".format(abs(windGustAngle))} $angularUnit",
                    isDialed = isWindageDialed,
                    onToggleDialed = {
                        isWindageDialed = !isWindageDialed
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
                        text = if (allDialed) "All Turrets Dialed" else "Ready to Dial",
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
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Reset Turrets", style = MaterialTheme.typography.labelSmall)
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
                val primaryColor = MaterialTheme.colorScheme.primary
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

                        // Progress arc indicating fraction of revolution
                        val fraction = (clicks % 100) / 100f
                        drawArc(
                            color = primaryColor,
                            startAngle = -90f,
                            sweepAngle = fraction * 360f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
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
                            text = "CLK",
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
                text = "${"%.1f".format(angularValue)} $angularUnit",
                style = MaterialTheme.typography.titleSmall.withTabularDigits(),
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = revLabel,
                style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                color = MaterialTheme.colorScheme.outline
            )

            Spacer(modifier = Modifier.height(8.dp))

            // "Dialed" Toggle Button
            BallisticSpecButton(
                text = if (isDialed) "DIALED âœ“" else "TAP DIALED",
                onClick = onToggleDialed,
                variant = if (isDialed) BallisticSpecButtonVariant.PRIMARY else BallisticSpecButtonVariant.TONAL,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = CircleShape
            )
        }
    }
}

