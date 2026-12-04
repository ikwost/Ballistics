package com.eli.ballisticspec.ui.target.components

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTag
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTagVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.LocalAppSnackbarManager
import com.eli.ballisticspec.core.ui.mapper.displayName
import java.util.Locale

internal fun elevationPrescriptionClicks(result: ShotGroupResult, calibration: TargetCalibration): Int =
    if (calibration.gunType == GunTypePreset.AR15 && calibration.isRiserAbsent) {
        result.frontSightElevationClicks ?: result.elevationClicks
    } else {
        result.elevationClicks
    }

/**
 * Tactical target analysis shot group calculation statistics card & HUD.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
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
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "chevronRotation"
    )

    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val appSnackbarManager = LocalAppSnackbarManager.current
    val clipboardManager = LocalClipboardManager.current

    BallisticSpecCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 12.dp)
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        if (result != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                // Top Header Row: Group Name & Shot Count & Mode Toggle
                FlowRow(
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val groupTitle = activeGroup?.let {
                        stringResource(R.string.label_group_name_format, it.name)
                    } ?: stringResource(R.string.default_shot_group)
                    val groupColor = activeGroup?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary

                    if (showGroupRow) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(groupColor))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = groupTitle,
                                modifier = Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = groupColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    BallisticSpecTag(
                        label = stringResource(R.string.label_shots_count, result.shotCount),
                        variant = BallisticSpecTagVariant.TONAL
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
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

                // COMPACT MINI HUD PILL (WHEN COLLAPSED)
                AnimatedVisibility(
                    visible = !isExpanded,
                    enter = expandVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy), expandFrom = Alignment.Top) + fadeIn(tween(120, delayMillis = 40)),
                    exit = shrinkVertically(spring(stiffness = 1800f, dampingRatio = Spring.DampingRatioNoBouncy), shrinkTowards = Alignment.Top) + fadeOut(tween(80))
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        CompactMiniHudRow(result = result, calibration = calibration, onExpand = { isExpanded = true })
                    }
                }

                // FULL TACTICAL ZEROING SHEET (WHEN EXPANDED)
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy), expandFrom = Alignment.Top) + fadeIn(tween(150)),
                    exit = shrinkVertically(spring(stiffness = 1800f, dampingRatio = Spring.DampingRatioNoBouncy), shrinkTowards = Alignment.Top) + fadeOut(tween(100, easing = FastOutLinearInEasing))
                ) {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp).verticalScroll(scrollState)
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))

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

                        DiagnosticMpiOffsetRow(result = result, unit = calibration.unit)

                        Spacer(modifier = Modifier.height(8.dp))

                        DigitalCoachBanner(
                            horizontalSpreadInches = result.horizontalSpreadInches,
                            verticalSpreadInches = result.verticalSpreadInches,
                            unit = calibration.unit,
                            shotCount = result.shotCount
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        GroupDispersionMetricsGrid(result = result, unit = calibration.unit)

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    appSnackbarManager.showMessage(AppSnackbar.Target.AdjustmentsCopied)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.btn_copy_adjustments), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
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
                                    ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    ButtonDefaults.filledTonalButtonColors()
                                }
                            ) {
                                Icon(imageVector = if (allDialed) Icons.Default.Check else Icons.Default.TrackChanges, contentDescription = null, modifier = Modifier.size(16.dp))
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
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                Icon(imageVector = BallisticIcons.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.empty_impacts_prompt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
