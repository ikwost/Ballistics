package com.eli.ballisticspec.ui.target.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticAnimatedCounter
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTag
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTagVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.ui.mapper.displayName

/**
 * Tactical target analysis shot group calculation statistics card & HUD.
 * Supports dual display states:
 * 1. Compact Mini HUD Pill (default): Non-intrusive bottom pill with high-contrast click previews.
 * 2. Full Tactical Zeroing Sheet (expanded): Complete Dual Turret Dial visualizer, HOB trajectory notice,
 *    Diagnosis vs. Prescription breakdown, Digital Coach diagnostics, and laboratory-grade dispersion metrics.
 */
@Composable
fun TargetGroupStatsCard(
    calibration: TargetCalibration,
    activeGroup: ShotGroup?,
    result: ShotGroupResult?,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(true) }
    var isElevationConfirmed by remember { mutableStateOf(false) }
    var isWindageConfirmed by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    BallisticSpecCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .animateContentSize(animationSpec = BallisticMotion.telegramSpatialSpring()),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        if (result != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // Top Header Row: Group Name & Shot Count & Mode Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val groupTitle = activeGroup?.let {
                        stringResource(R.string.label_group_name_format, it.name)
                    } ?: stringResource(R.string.default_shot_group)
                    val groupColor = activeGroup?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(groupColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = groupTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = groupColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BallisticSpecTag(
                            label = stringResource(R.string.label_shots_count, result.shotCount),
                            variant = BallisticSpecTagVariant.TONAL
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Turret Increment Pill
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(
                                text = calibration.turretIncrement.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        // Collapse / Expand Toggle Button
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isExpanded = !isExpanded
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                contentDescription = if (isExpanded) stringResource(R.string.btn_collapse_details) else stringResource(R.string.btn_expand_details),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // ==========================================
                // COMPACT MINI HUD PILL (WHEN COLLAPSED)
                // ==========================================
                if (!isExpanded) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CompactMiniHudRow(
                        result = result,
                        calibration = calibration,
                        onExpand = { isExpanded = true }
                    )
                }

                // ==========================================
                // FULL TACTICAL ZEROING SHEET (WHEN EXPANDED)
                // ==========================================
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(10.dp))

                        // 1. Height-Over-Bore (HOB) Trajectory Arc Notice (If applicable)
                        BallisticArcBanner(
                            distanceValue = calibration.distanceValue,
                            zeroDistanceValue = calibration.zeroDistanceValue,
                            distanceUnit = calibration.distanceUnit,
                            expectedTrajectoryOffsetInches = result.expectedTrajectoryOffsetInches,
                            measurementUnit = calibration.unit
                        )

                        if (kotlin.math.abs(result.expectedTrajectoryOffsetInches) >= 0.1f) {
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // 2. Hero Adjustments Section: Perfect Zero OR Dual Turret Dial Tiles
                        if (result.elevationClicks == 0 && result.windageClicks == 0) {
                            TurretZeroedBanner()
                        } else {
                            TacticalTurretDialsSection(
                                result = result,
                                calibration = calibration,
                                isElevationConfirmed = isElevationConfirmed,
                                isWindageConfirmed = isWindageConfirmed,
                                onToggleElevationConfirm = { isElevationConfirmed = !isElevationConfirmed },
                                onToggleWindageConfirm = { isWindageConfirmed = !isWindageConfirmed }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3. Diagnosis: Mean Point of Impact (MPI) vs Point of Aim (POA) Offset
                        DiagnosticMpiOffsetRow(
                            result = result,
                            unit = calibration.unit
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 4. Digital Coach: Dispersion Stringing Diagnostics
                        DigitalCoachBanner(
                            horizontalSpreadInches = result.horizontalSpreadInches,
                            verticalSpreadInches = result.verticalSpreadInches,
                            unit = calibration.unit,
                            shotCount = result.shotCount
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // 5. Group Dispersion Metrics Grid (Extreme Spread, Mean Radius, Angular MOA)
                        GroupDispersionMetricsGrid(
                            result = result,
                            unit = calibration.unit
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // 6. Quick Action Row: Copy Adjustments & Mark All Dialed
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val turretName = calibration.turretIncrement.displayName
                            OutlinedButton(
                                onClick = {
                                    val summary = buildAdjustmentsReport(
                                        result = result,
                                        calibration = calibration,
                                        activeGroup = activeGroup,
                                        turretName = turretName
                                    )
                                    clipboardManager.setText(AnnotatedString(summary))
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.msg_adjustments_copied),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_copy_adjustments),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            val allDialed = isElevationConfirmed && isWindageConfirmed
                            FilledTonalButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val targetState = !allDialed
                                    isElevationConfirmed = targetState
                                    isWindageConfirmed = targetState
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = if (allDialed) {
                                    ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color(0xFF2E7D32),
                                        contentColor = Color.White
                                    )
                                } else {
                                    ButtonDefaults.filledTonalButtonColors()
                                }
                            ) {
                                Icon(
                                    imageVector = if (allDialed) Icons.Default.Check else Icons.Default.TrackChanges,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (allDialed) stringResource(R.string.btn_dialed_confirmed) else stringResource(R.string.btn_mark_dialed),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Empty State: Tap at least 2 bullet holes
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                Icon(
                    imageVector = BallisticIcons.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.empty_impacts_prompt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Compact Mini HUD row shown when the stats card is collapsed.
 * Displays glanceable click pills without obstructing the target image.
 */
@Composable
private fun CompactMiniHudRow(
    result: ShotGroupResult,
    calibration: TargetCalibration,
    onExpand: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onExpand
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Elevation Pill
            val elevDir = if (result.elevationClicks >= 0) "â–²" else "â–¼"
            val elevColor = if (result.elevationClicks >= 0) Color(0xFF81C784) else Color(0xFFFFB74D)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = elevColor.copy(alpha = 0.18f),
                border = androidx.compose.foundation.BorderStroke(1.dp, elevColor.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$elevDir ${kotlin.math.abs(result.elevationClicks)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Black,
                        color = elevColor
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (result.elevationClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = elevColor
                    )
                }
            }

            // Windage Pill
            val windDir = if (result.windageClicks >= 0) "â–º" else "â—„"
            val windColor = Color(0xFF64B5F6)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = windColor.copy(alpha = 0.18f),
                border = androidx.compose.foundation.BorderStroke(1.dp, windColor.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$windDir ${kotlin.math.abs(result.windageClicks)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Black,
                        color = windColor
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (result.windageClicks >= 0) stringResource(R.string.direction_right) else stringResource(R.string.direction_left),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = windColor
                    )
                }
            }
        }

        // Group Size + MOA Glance Text
        val spreadText = if (calibration.unit == MeasurementUnit.INCHES) {
            stringResource(R.string.scale_inches_format, result.extremeSpreadInches)
        } else {
            stringResource(R.string.scale_cm_format, result.extremeSpreadCm)
        }

        Text(
            text = "$spreadText (${stringResource(R.string.format_moa_val, result.extremeSpreadMOA)})",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Dual Turret Dials Section displaying Elevation (Top) and Windage (Side) side-by-side.
 * Adapts dynamically for AR-15 A2 iron sights.
 */
@Composable
private fun TacticalTurretDialsSection(
    result: ShotGroupResult,
    calibration: TargetCalibration,
    isElevationConfirmed: Boolean,
    isWindageConfirmed: Boolean,
    onToggleElevationConfirm: () -> Unit,
    onToggleWindageConfirm: () -> Unit
) {
    val isArIronSights = calibration.gunType == GunTypePreset.AR15 && calibration.isRiserAbsent
    val frontClicks = result.frontSightElevationClicks

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // --- ELEVATION DIAL (LEFT) ---
        val elevClicks = frontClicks ?: result.elevationClicks
        val elevDirection = when {
            elevClicks > 0 -> TurretDirection.UP
            elevClicks < 0 -> TurretDirection.DOWN
            else -> TurretDirection.NONE
        }
        val elevDirLabel = if (elevClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down)

        val elevTitle = if (isArIronSights) stringResource(R.string.turret_front_sight_title) else stringResource(R.string.turret_elevation_title)
        val elevSubtitle = if (isArIronSights) stringResource(R.string.turret_front_sight_subtitle) else stringResource(R.string.turret_elevation_subtitle)

        val elevRotationalGuide = if (isArIronSights) {
            if (elevClicks >= 0) "â†» CW (${stringResource(R.string.a2_front_sight_hint)})" else "â†º CCW (Raise post)"
        } else {
            if (elevClicks >= 0) "â†º ${stringResource(R.string.turn_ccw)}" else "â†» ${stringResource(R.string.turn_cw)}"
        }

        val elevSubtension = if (calibration.unit == MeasurementUnit.INCHES) {
            "${String.format(java.util.Locale.US, "%+.2f MOA", result.elevationOffsetMOA)} (${String.format(java.util.Locale.US, "%.2f\"", kotlin.math.abs(result.meanPointOfImpactYInches))})"
        } else {
            "${String.format(java.util.Locale.US, "%+.2f MIL", result.extremeSpreadMIL)} (${String.format(java.util.Locale.US, "%.2f cm", kotlin.math.abs(result.meanPointOfImpactYInches * 2.54f))})"
        }

        TurretDialTile(
            title = elevTitle,
            subtitle = elevSubtitle,
            clicks = elevClicks,
            direction = elevDirection,
            directionLabel = elevDirLabel,
            rotationalGuide = elevRotationalGuide,
            subtensionText = elevSubtension,
            accentColor = Color(0xFF81C784), // Emerald
            isConfirmed = isElevationConfirmed,
            onToggleConfirm = onToggleElevationConfirm,
            modifier = Modifier.weight(1f)
        )

        // --- WINDAGE DIAL (RIGHT) ---
        val windClicks = result.windageClicks
        val windDirection = when {
            windClicks > 0 -> TurretDirection.RIGHT
            windClicks < 0 -> TurretDirection.LEFT
            else -> TurretDirection.NONE
        }
        val windDirLabel = if (windClicks >= 0) stringResource(R.string.direction_right) else stringResource(R.string.direction_left)

        val windTitle = if (isArIronSights) stringResource(R.string.turret_rear_sight_title) else stringResource(R.string.turret_windage_title)
        val windSubtitle = if (isArIronSights) stringResource(R.string.turret_rear_sight_subtitle) else stringResource(R.string.turret_windage_subtitle)

        val windRotationalGuide = if (windClicks >= 0) "â†º ${stringResource(R.string.turn_ccw)}" else "â†» ${stringResource(R.string.turn_cw)}"

        val windSubtension = if (calibration.unit == MeasurementUnit.INCHES) {
            "${String.format(java.util.Locale.US, "%+.2f MOA", result.windageOffsetMOA)} (${String.format(java.util.Locale.US, "%.2f\"", kotlin.math.abs(result.meanPointOfImpactXInches))})"
        } else {
            "${String.format(java.util.Locale.US, "%+.2f MIL", result.windageOffsetMOA * 0.2909f)} (${String.format(java.util.Locale.US, "%.2f cm", kotlin.math.abs(result.meanPointOfImpactXInches * 2.54f))})"
        }

        TurretDialTile(
            title = windTitle,
            subtitle = windSubtitle,
            clicks = windClicks,
            direction = windDirection,
            directionLabel = windDirLabel,
            rotationalGuide = windRotationalGuide,
            subtensionText = windSubtension,
            accentColor = Color(0xFF64B5F6), // Sky Cyan
            isConfirmed = isWindageConfirmed,
            onToggleConfirm = onToggleWindageConfirm,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Diagnostic row showing Mean Point of Impact (MPI) offset from Point of Aim (POA).
 * Clearly separates "Where the shots hit" from "What to dial".
 */
@Composable
private fun DiagnosticMpiOffsetRow(
    result: ShotGroupResult,
    unit: MeasurementUnit
) {
    val mpiY = result.meanPointOfImpactYInches
    val mpiX = result.meanPointOfImpactXInches

    val yText = if (unit == MeasurementUnit.INCHES) {
        val absVal = String.format(java.util.Locale.US, "%.2f\"", kotlin.math.abs(mpiY))
        if (mpiY >= 0) stringResource(R.string.offset_high, absVal) else stringResource(R.string.offset_low, absVal)
    } else {
        val absVal = String.format(java.util.Locale.US, "%.2f cm", kotlin.math.abs(mpiY * 2.54f))
        if (mpiY >= 0) stringResource(R.string.offset_high, absVal) else stringResource(R.string.offset_low, absVal)
    }

    val xText = if (unit == MeasurementUnit.INCHES) {
        val absVal = String.format(java.util.Locale.US, "%.2f\"", kotlin.math.abs(mpiX))
        if (mpiX >= 0) stringResource(R.string.offset_right, absVal) else stringResource(R.string.offset_left, absVal)
    } else {
        val absVal = String.format(java.util.Locale.US, "%.2f cm", kotlin.math.abs(mpiX * 2.54f))
        if (mpiX >= 0) stringResource(R.string.offset_right, absVal) else stringResource(R.string.offset_left, absVal)
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_mpi_offset),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "$yText  â€¢  $xText",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Dispersion metrics grid displaying Extreme Spread, Mean Radius, and Angular Spread (MOA/MIL)
 * along with the prestigious â˜… SUB-MOA badge when group size < 1.0 MOA.
 */
@Composable
private fun GroupDispersionMetricsGrid(
    result: ShotGroupResult,
    unit: MeasurementUnit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Extreme Spread (ES)
        Column {
            Text(
                text = stringResource(R.string.label_group_size),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val spreadText = if (result.shotCount == 1) {
                stringResource(R.string.one_shot_zero)
            } else if (unit == MeasurementUnit.INCHES) {
                stringResource(R.string.format_inches_val, result.extremeSpreadInches)
            } else {
                stringResource(R.string.format_cm_val, result.extremeSpreadCm)
            }
            BallisticAnimatedCounter(
                value = spreadText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Mean Radius (MR)
        if (result.meanRadiusInches > 0.001f) {
            Column {
                Text(
                    text = stringResource(R.string.label_mean_radius),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val mrText = if (unit == MeasurementUnit.INCHES) {
                    String.format(java.util.Locale.US, "%.3f in", result.meanRadiusInches)
                } else {
                    String.format(java.util.Locale.US, "%.2f cm", result.meanRadiusCm)
                }
                BallisticAnimatedCounter(
                    value = mrText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Angular Dispersion (MOA & Sub-MOA Badge)
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.label_angular_moa),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (result.extremeSpreadMOA in 0.01f..1.0f && result.shotCount >= 3) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFFFF8E1),
                        contentColor = Color(0xFFFF8F00)
                    ) {
                        Text(
                            text = stringResource(R.string.badge_sub_moa),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            val moaText = if (result.shotCount == 1) {
                stringResource(R.string.one_shot)
            } else {
                stringResource(R.string.format_moa_val, result.extremeSpreadMOA)
            }
            BallisticAnimatedCounter(
                value = moaText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

/**
 * Builds a clean, formatted text report of the zeroing solution suitable for sharing
 * or clipboard export.
 */
private fun buildAdjustmentsReport(
    result: ShotGroupResult,
    calibration: TargetCalibration,
    activeGroup: ShotGroup?,
    turretName: String
): String {
    val groupName = activeGroup?.name ?: "A"
    val elevDir = if (result.elevationClicks >= 0) "UP" else "DOWN"
    val windDir = if (result.windageClicks >= 0) "RIGHT" else "LEFT"

    return buildString {
        appendLine("ðŸŽ¯ BallisticSpec ATZ Zero Report: Group $groupName (${result.shotCount} shots)")
        appendLine("Range: ${calibration.distanceValue.toInt()} ${calibration.distanceUnit.name.lowercase()} â€¢ Turret: $turretName")
        appendLine("â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€")
        appendLine("â–² ELEVATION: ${kotlin.math.abs(result.elevationClicks)} CLICKS $elevDir (${String.format(java.util.Locale.US, "%+.2f MOA", result.elevationOffsetMOA)})")
        appendLine("â–º WINDAGE:   ${kotlin.math.abs(result.windageClicks)} CLICKS $windDir (${String.format(java.util.Locale.US, "%+.2f MOA", result.windageOffsetMOA)})")
        appendLine("â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€")
        appendLine("Extreme Spread: ${String.format(java.util.Locale.US, "%.2f in", result.extremeSpreadInches)} (${String.format(java.util.Locale.US, "%.2f MOA", result.extremeSpreadMOA)})")
        if (result.meanRadiusInches > 0.001f) {
            appendLine("Mean Radius:    ${String.format(java.util.Locale.US, "%.3f in", result.meanRadiusInches)}")
        }
    }
}
