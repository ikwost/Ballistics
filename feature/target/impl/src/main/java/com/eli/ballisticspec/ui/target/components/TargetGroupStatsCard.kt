package com.eli.ballisticspec.ui.target.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.semantics.Role
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticAnimatedCounter
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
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
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.ui.mapper.displayName
import java.util.Locale

private fun elevationPrescriptionClicks(result: ShotGroupResult, calibration: TargetCalibration): Int =
    if (calibration.gunType == GunTypePreset.AR15 && calibration.isRiserAbsent) {
        result.frontSightElevationClicks ?: result.elevationClicks
    } else {
        result.elevationClicks
    }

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
    modifier: Modifier = Modifier,
    showGroupRow: Boolean = false,
    onSelectTurretIncrement: ((TurretIncrement) -> Unit)? = null
) {
    var isExpanded by remember { mutableStateOf(false) }
    var isElevationConfirmed by remember { mutableStateOf(false) }
    var isWindageConfirmed by remember { mutableStateOf(false) }
    var showTurretIncrementSheet by remember { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chevronRotation"
    )

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    BallisticSpecCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 12.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClickLabel = if (isExpanded) stringResource(R.string.btn_collapse_details) else stringResource(R.string.btn_expand_details)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isExpanded = !isExpanded
                        },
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
                        if (showGroupRow) {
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
                        }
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
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clickable(
                                    enabled = onSelectTurretIncrement != null,
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showTurretIncrementSheet = true
                                    }
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = calibration.turretIncrement.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (onSelectTurretIncrement != null) {
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = stringResource(R.string.label_turret_clicks),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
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
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = if (isExpanded) stringResource(R.string.btn_collapse_details) else stringResource(R.string.btn_expand_details),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.rotate(chevronRotation)
                            )
                        }
                    }
                }

                // ==========================================
                // COMPACT MINI HUD PILL (WHEN COLLAPSED)
                // ==========================================
                AnimatedVisibility(
                    visible = !isExpanded,
                    enter = expandVertically(
                        animationSpec = spring(
                            stiffness = Spring.StiffnessMedium,
                            dampingRatio = Spring.DampingRatioNoBouncy
                        ),
                        expandFrom = Alignment.Top
                    ) + fadeIn(
                        animationSpec = tween(durationMillis = 120, delayMillis = 40)
                    ),
                    exit = shrinkVertically(
                        animationSpec = spring(
                            stiffness = 1800f,
                            dampingRatio = Spring.DampingRatioNoBouncy
                        ),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 80)
                    )
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        CompactMiniHudRow(
                            result = result,
                            calibration = calibration,
                            onExpand = { isExpanded = true }
                        )
                    }
                }

                // ==========================================
                // FULL TACTICAL ZEROING SHEET (WHEN EXPANDED)
                // ==========================================
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(
                        animationSpec = spring(
                            stiffness = Spring.StiffnessMedium,
                            dampingRatio = Spring.DampingRatioNoBouncy
                        ),
                        expandFrom = Alignment.Top
                    ) + fadeIn(
                        animationSpec = tween(durationMillis = 150)
                    ),
                    exit = shrinkVertically(
                        animationSpec = spring(
                            stiffness = 1800f,
                            dampingRatio = Spring.DampingRatioNoBouncy
                        ),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 100, easing = FastOutLinearInEasing)
                    )
                ) {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp)
                            .verticalScroll(scrollState)
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))

                        // 1. Height-Over-Bore (HOB) Trajectory Arc Notice (If applicable)
                        BallisticArcBanner(
                            distanceValue = calibration.distanceValue,
                            zeroDistanceValue = calibration.zeroDistanceValue,
                            distanceUnit = calibration.distanceUnit,
                            expectedTrajectoryOffsetInches = result.expectedTrajectoryOffsetInches,
                            measurementUnit = calibration.unit
                        )

                        if (kotlin.math.abs(result.expectedTrajectoryOffsetInches) >= 0.1f) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // 2. Hero Adjustments Section: Perfect Zero OR Dual Turret Dial Tiles
                        if (elevationPrescriptionClicks(result, calibration) == 0 && result.windageClicks == 0) {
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

                        Spacer(modifier = Modifier.height(8.dp))

                        // 3. Diagnosis: Mean Point of Impact (MPI) vs Point of Aim (POA) Offset
                        DiagnosticMpiOffsetRow(
                            result = result,
                            unit = calibration.unit
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // 4. Digital Coach: Dispersion Stringing Diagnostics
                        DigitalCoachBanner(
                            horizontalSpreadInches = result.horizontalSpreadInches,
                            verticalSpreadInches = result.verticalSpreadInches,
                            unit = calibration.unit,
                            shotCount = result.shotCount
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // 5. Group Dispersion Metrics Grid (Extreme Spread, Mean Radius, Angular MOA)
                        GroupDispersionMetricsGrid(
                            result = result,
                            unit = calibration.unit
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 6. Quick Action Row: Copy Adjustments & Mark All Dialed
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val turretName = calibration.turretIncrement.displayName
                            val distanceUnitName = calibration.distanceUnit.displayName
                            OutlinedButton(
                                onClick = {
                                    val summary = buildAdjustmentsReport(
                                        result = result,
                                        calibration = calibration,
                                        activeGroup = activeGroup,
                                        turretName = turretName,
                                        distanceUnitName = distanceUnitName,
                                        formatResource = { key, arguments ->
                                            String.format(Locale.US, context.getString(key), *arguments)
                                        }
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
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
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

                        Spacer(modifier = Modifier.height(4.dp))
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

    if (showTurretIncrementSheet && onSelectTurretIncrement != null) {
        TurretIncrementBottomSheet(
            currentIncrement = calibration.turretIncrement,
            onSelectIncrement = { increment ->
                onSelectTurretIncrement(increment)
                showTurretIncrementSheet = false
            },
            onDismiss = { showTurretIncrementSheet = false }
        )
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
    val elevationClicks = elevationPrescriptionClicks(result, calibration)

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
        if (elevationClicks == 0 && result.windageClicks == 0) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.turret_zeroed_title),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Elevation Pill
                val elevColor = if (elevationClicks >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                val elevIcon = if (elevationClicks >= 0) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = elevColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, elevColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = elevIcon,
                            contentDescription = null,
                            tint = elevColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = kotlin.math.abs(elevationClicks).toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            fontWeight = FontWeight.Black,
                            color = elevColor
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (elevationClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = elevColor
                        )
                    }
                }

                // Windage Pill
                val windColor = MaterialTheme.colorScheme.secondary
                val windIcon = if (result.windageClicks >= 0) Icons.Filled.ArrowForward else Icons.Filled.ArrowBack
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = windColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, windColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = windIcon,
                            contentDescription = null,
                            tint = windColor,
                            modifier = Modifier.size(12.dp).testTag("t17-compact-wind")
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = kotlin.math.abs(result.windageClicks).toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            fontWeight = FontWeight.Black,
                            color = windColor
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (result.windageClicks >= 0) stringResource(R.string.direction_right) else stringResource(R.string.direction_left),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = windColor
                        )
                    }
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
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // --- ELEVATION DIAL (LEFT) ---
        val elevClicks = elevationPrescriptionClicks(result, calibration)
        val elevDirection = when {
            elevClicks > 0 -> TurretDirection.UP
            elevClicks < 0 -> TurretDirection.DOWN
            else -> TurretDirection.NONE
        }
        val elevDirLabel = if (elevClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down)

        val elevTitle = if (isArIronSights) stringResource(R.string.turret_front_sight_title) else stringResource(R.string.turret_elevation_title)
        val elevSubtitle = if (isArIronSights) stringResource(R.string.turret_front_sight_subtitle) else stringResource(R.string.turret_elevation_subtitle)

        val (elevRotationalGuide, isElevClockwise) = if (isArIronSights) {
            if (elevClicks >= 0) {
                stringResource(R.string.turn_cw) to true
            } else {
                stringResource(R.string.turn_ccw) to false
            }
        } else {
            if (elevClicks >= 0) {
                stringResource(R.string.turn_ccw) to false
            } else {
                stringResource(R.string.turn_cw) to true
            }
        }

        val elevSubtension = if (calibration.unit == MeasurementUnit.INCHES) {
            "${String.format(java.util.Locale.US, "%+.2f MOA", result.elevationOffsetMOA)} (${String.format(java.util.Locale.US, "%.2f\"", kotlin.math.abs(result.meanPointOfImpactYInches))})"
        } else {
            "${String.format(java.util.Locale.US, "%+.2f MIL", UnitConverterUtil.moaToMil(result.elevationOffsetMOA))} (${String.format(java.util.Locale.US, "%.2f cm", kotlin.math.abs(result.meanPointOfImpactYInches * 2.54f))})"
        }

        TurretDialTile(
            title = elevTitle,
            subtitle = elevSubtitle,
            clicks = elevClicks,
            direction = elevDirection,
            directionLabel = elevDirLabel,
            rotationalGuide = elevRotationalGuide,
            subtensionText = elevSubtension,
            accentColor = MaterialTheme.colorScheme.primary,
            isConfirmed = isElevationConfirmed,
            isClockwise = isElevClockwise,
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

        val (windRotationalGuide, isWindClockwise) = if (windClicks >= 0) {
            stringResource(R.string.turn_ccw) to false
        } else {
            stringResource(R.string.turn_cw) to true
        }

        val windSubtension = if (calibration.unit == MeasurementUnit.INCHES) {
            "${String.format(java.util.Locale.US, "%+.2f MOA", result.windageOffsetMOA)} (${String.format(java.util.Locale.US, "%.2f\"", kotlin.math.abs(result.meanPointOfImpactXInches))})"
        } else {
            "${String.format(java.util.Locale.US, "%+.2f MIL", UnitConverterUtil.moaToMil(result.windageOffsetMOA))} (${String.format(java.util.Locale.US, "%.2f cm", kotlin.math.abs(result.meanPointOfImpactXInches * 2.54f))})"
        }

        TurretDialTile(
            title = windTitle,
            subtitle = windSubtitle,
            clicks = windClicks,
            direction = windDirection,
            directionLabel = windDirLabel,
            rotationalGuide = windRotationalGuide,
            subtensionText = windSubtension,
            accentColor = MaterialTheme.colorScheme.secondary,
            isConfirmed = isWindageConfirmed,
            isClockwise = isWindClockwise,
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

    val yColor = if (mpiY >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    val xColor = MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Icon(
                    imageVector = Icons.Default.TrackChanges,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.label_mpi_offset),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = yColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = yText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        fontWeight = FontWeight.Bold,
                        color = yColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = xColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = xText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        fontWeight = FontWeight.Bold,
                        color = xColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Dispersion metrics grid displaying Extreme Spread, Mean Radius, and Angular Spread (MOA/MIL)
 * along with the prestigious SUB-MOA badge when group size < 1.0 MOA.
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
    turretName: String,
    distanceUnitName: String,
    formatResource: (Int, Array<out Any>) -> String
): String {
    fun text(key: Int, vararg arguments: Any) = formatResource(key, arguments)
    val groupName = activeGroup?.name ?: "A"
    val elevationClicks = elevationPrescriptionClicks(result, calibration)
    val elevDir = text(if (elevationClicks >= 0) R.string.direction_up else R.string.direction_down)
    val windDir = text(if (result.windageClicks >= 0) R.string.direction_right else R.string.direction_left)

    return buildString {
        appendLine(text(R.string.target_zero_report_title_format, text(R.string.label_group_name_format, groupName), result.shotCount))
        appendLine(text(R.string.target_zero_report_range_turret_format, text(R.string.add_distance), calibration.distanceValue.toInt(), distanceUnitName, text(R.string.label_turret, turretName)))
        appendLine("----------------------------------------")
        appendLine(text(R.string.target_zero_report_dial_format, text(R.string.turret_elevation_title), text(R.string.label_clicks_format, kotlin.math.abs(elevationClicks)), elevDir, String.format(Locale.US, "%+.2f MOA", result.elevationOffsetMOA)))
        appendLine(text(R.string.target_zero_report_dial_format, text(R.string.turret_windage_title), text(R.string.label_clicks_format, kotlin.math.abs(result.windageClicks)), windDir, String.format(Locale.US, "%+.2f MOA", result.windageOffsetMOA)))
        appendLine("----------------------------------------")
        appendLine(text(R.string.target_zero_report_spread_format, String.format(Locale.US, "%.2f in", result.extremeSpreadInches), String.format(Locale.US, "%.2f MOA", result.extremeSpreadMOA)))
        if (result.meanRadiusInches > 0.001f) {
            appendLine("${text(R.string.label_mean_radius)}:    ${String.format(Locale.US, "%.3f in", result.meanRadiusInches)}")
        }
    }
}

/**
 * Bottom sheet picker allowing the user to select scope turret click increment.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TurretIncrementBottomSheet(
    currentIncrement: TurretIncrement,
    onSelectIncrement: (TurretIncrement) -> Unit,
    onDismiss: () -> Unit
) {
    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.label_turret_clicks)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TurretIncrement.entries.forEach { option ->
                val isSelected = option == currentIncrement
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f),
                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.RadioButton) {
                            onSelectIncrement(option)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            val technicalValues = when (option) {
                                TurretIncrement.MOA_QUARTER -> Triple("0.25 MOA", "0.26 in", "100 yd")
                                TurretIncrement.MOA_HALF -> Triple("0.50 MOA", "0.52 in", "100 yd")
                                TurretIncrement.MOA_EIGHTH -> Triple("0.125 MOA", "0.13 in", "100 yd")
                                TurretIncrement.MIL_TENTH -> Triple("0.1 MIL", "1.0 cm", "100 m")
                                TurretIncrement.MIL_HALF_TENTH -> Triple("0.05 MIL", "0.5 cm", "100 m")
                            }
                            val subtext = stringResource(R.string.target_turret_increment_explanation_format,
                                technicalValues.first, technicalValues.second, technicalValues.third)
                            Text(
                                text = subtext,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
