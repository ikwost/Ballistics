package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.domain.util.ImageTransformUtil
import dev.zacsweers.metro.Inject
data class RotatedTargetResult(
    val newRotationDegrees: Float,
    val calibration: TargetCalibration,
    val groups: List<ShotGroup>
)

/**
 * Domain Use Case encapsulating 90-degree clockwise image rotation transformation.
 * Rotates target calibration reference points, aim points, and shot group impact offsets.
 */
@Inject
class RotateTargetImageUseCase () {

    operator fun invoke(
        currentRotationDegrees: Float,
        calibration: TargetCalibration,
        groups: List<ShotGroup>,
        canvasWidth: Float,
        canvasHeight: Float
    ): RotatedTargetResult {
        val newRotation = (currentRotationDegrees + 90f) % 360f
        return if (canvasWidth > 0f && canvasHeight > 0f) {
            val rotatedCal = ImageTransformUtil.rotateCalibration(calibration, canvasWidth, canvasHeight)
            val rotatedGroups = ImageTransformUtil.rotateGroups(groups, canvasWidth, canvasHeight)
            RotatedTargetResult(
                newRotationDegrees = newRotation,
                calibration = rotatedCal,
                groups = rotatedGroups
            )
        } else {
            RotatedTargetResult(
                newRotationDegrees = newRotation,
                calibration = calibration,
                groups = groups
            )
        }
    }
}
