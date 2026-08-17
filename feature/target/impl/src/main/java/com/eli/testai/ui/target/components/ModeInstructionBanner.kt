package com.eli.testai.ui.target.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.ui.target.AnalysisMode
import com.eli.testai.ui.target.TargetAnalysisUiAction

private sealed interface BannerState {
    data class Calibrated(val lengthText: String) : BannerState
    data object AimPointSet : BannerState
    data class Instruction(val mode: AnalysisMode) : BannerState
}

/**
 * Contextual Instruction Banner Sub-Composable with Material 3 Card Layout and Motion Animations
 */
@Composable
fun ModeInstructionBanner(
    mode: AnalysisMode,
    calibration: TargetCalibration,
    activeGroup: ShotGroup?,
    onAction: (TargetAnalysisUiAction) -> Unit
) {
    val isCalibrated = mode == AnalysisMode.CALIBRATE_SCALE &&
            calibration.referenceP1 != null && calibration.referenceP2 != null
    val hasAimPoint = mode == AnalysisMode.SET_AIM_POINT &&
            (activeGroup?.aimPoint != null || calibration.aimPoint != null)

    val currentState: BannerState = when {
        isCalibrated -> {
            val calLengthText = if (calibration.unit == MeasurementUnit.INCHES) {
                "${calibration.referenceLength} in"
            } else {
                "${calibration.referenceLength} cm"
            }
            BannerState.Calibrated(calLengthText)
        }
        hasAimPoint -> BannerState.AimPointSet
        else -> BannerState.Instruction(mode)
    }

    AnimatedContent(
        targetState = currentState,
        transitionSpec = {
            (fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
             slideInVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { height -> height / 2 })
                .togetherWith(
                    fadeOut(animationSpec = tween(120)) +
                    slideOutVertically { height -> -height / 2 }
                )
        },
        label = "mode_instruction_banner_animation",
        modifier = Modifier.fillMaxWidth()
    ) { state ->
        when (state) {
            is BannerState.Calibrated -> {
                CompletedBannerCard(
                    title = stringResource(R.string.calibrated_success_title, state.lengthText),
                    subtitle = stringResource(R.string.calibrated_success_subtitle),
                    buttonText = stringResource(R.string.btn_next_aim_point),
                    onClick = { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT)) }
                )
            }
            is BannerState.AimPointSet -> {
                CompletedBannerCard(
                    title = stringResource(R.string.aim_point_success_title),
                    subtitle = stringResource(R.string.aim_point_success_subtitle),
                    buttonText = stringResource(R.string.btn_next_mark_shots),
                    onClick = { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS)) }
                )
            }
            is BannerState.Instruction -> {
                val modeInstruction = when (state.mode) {
                    AnalysisMode.CALIBRATE_SCALE -> stringResource(R.string.instruction_calibrate)
                    AnalysisMode.MARK_IMPACTS -> stringResource(R.string.instruction_mark_impacts)
                    AnalysisMode.SET_AIM_POINT -> stringResource(R.string.instruction_set_aim_point)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = modeInstruction,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedBannerCard(
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit
) {
    val iconScale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        iconScale.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(24.dp)
                        .scale(iconScale.value)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
            Button(
                onClick = onClick,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .height(36.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = buttonText,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(start = 4.dp)
                )
            }
        }
    }
}

