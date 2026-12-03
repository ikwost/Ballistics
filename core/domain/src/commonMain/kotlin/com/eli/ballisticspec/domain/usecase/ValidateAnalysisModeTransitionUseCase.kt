package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import dev.zacsweers.metro.Inject

sealed interface ModeTransitionValidationResult {
    data object Valid : ModeTransitionValidationResult
    data object RequiresScaleCalibration : ModeTransitionValidationResult
    data object RequiresAimPoint : ModeTransitionValidationResult
}

/**
 * Validates whether the target analysis workflow can transition into the requested target mode.
 * - CALIBRATE_SCALE: Always permitted.
 * - SET_AIM_POINT / MARK_IMPACTS: Requires target image and reference scale points (P1 & P2).
 * - MARK_IMPACTS: Additionally requires a defined Aim Point (POA).
 */
@Inject
class ValidateAnalysisModeTransitionUseCase {
    operator fun invoke(
        targetMode: AnalysisMode,
        targetImageUri: String?,
        calibration: TargetCalibration,
        activeGroup: ShotGroup?
    ): ModeTransitionValidationResult {
        if (targetMode == AnalysisMode.CALIBRATE_SCALE) {
            return ModeTransitionValidationResult.Valid
        }

        val isCalibrated = targetImageUri != null &&
                calibration.referenceP1 != null &&
                calibration.referenceP2 != null

        if (!isCalibrated) {
            return ModeTransitionValidationResult.RequiresScaleCalibration
        }

        if (targetMode == AnalysisMode.MARK_IMPACTS) {
            val hasAimPoint = activeGroup?.aimPoint != null || calibration.aimPoint != null
            if (!hasAimPoint) {
                return ModeTransitionValidationResult.RequiresAimPoint
            }
        }

        return ModeTransitionValidationResult.Valid
    }
}
