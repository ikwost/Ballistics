package com.eli.ballisticspec.ui.target.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBanner
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBannerVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction

private sealed interface BannerState {
    data class Calibrated(val lengthText: String) : BannerState
    data object AimPointSet : BannerState
    data class Instruction(val mode: AnalysisMode) : BannerState
}

/**
 * Contextual Instruction Banner Sub-Composable with Material 3 Notice Banner Layout and Motion Animations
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
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) { state ->
        when (state) {
            is BannerState.Calibrated -> {
                BallisticSpecNoticeBanner(
                    title = stringResource(R.string.calibrated_success_title, state.lengthText),
                    subtitle = stringResource(R.string.calibrated_success_subtitle),
                    icon = BallisticIcons.CheckCircle,
                    buttonText = stringResource(R.string.btn_next_aim_point),
                    onButtonClick = { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT)) }
                )
            }
            is BannerState.AimPointSet -> {
                BallisticSpecNoticeBanner(
                    title = stringResource(R.string.aim_point_success_title),
                    subtitle = stringResource(R.string.aim_point_success_subtitle),
                    icon = BallisticIcons.CheckCircle,
                    buttonText = stringResource(R.string.btn_next_mark_shots),
                    onButtonClick = { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS)) }
                )
            }
            is BannerState.Instruction -> {
                val modeInstruction = when (state.mode) {
                    AnalysisMode.CALIBRATE_SCALE -> stringResource(R.string.instruction_calibrate)
                    AnalysisMode.MARK_IMPACTS -> stringResource(R.string.instruction_mark_impacts)
                    AnalysisMode.SET_AIM_POINT -> stringResource(R.string.instruction_set_aim_point)
                }
                BallisticSpecNoticeBanner(
                    title = modeInstruction,
                    icon = BallisticIcons.Info,
                    variant = BallisticSpecNoticeBannerVariant.SURFACE
                )
            }
        }
    }
}
