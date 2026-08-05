package com.eli.testai.domain.util

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration

object ImageTransformUtil {

    /**
     * Rotates a point 90 degrees clockwise around the canvas center.
     */
    fun rotatePoint(point: Offset?, canvasWidth: Float, canvasHeight: Float): Offset? {
        if (point == null || canvasWidth <= 0f || canvasHeight <= 0f) return null
        val cx = canvasWidth / 2f
        val cy = canvasHeight / 2f
        val dx = point.x - cx
        val dy = point.y - cy
        return Offset(cx - dy, cy + dx)
    }

    /**
     * Rotates calibration reference points and active aim point by 90 degrees clockwise.
     */
    fun rotateCalibration(calibration: TargetCalibration, canvasWidth: Float, canvasHeight: Float): TargetCalibration {
        return calibration.copy(
            referenceP1 = rotatePoint(calibration.referenceP1, canvasWidth, canvasHeight),
            referenceP2 = rotatePoint(calibration.referenceP2, canvasWidth, canvasHeight),
            aimPoint = rotatePoint(calibration.aimPoint, canvasWidth, canvasHeight)
        )
    }

    /**
     * Rotates all shot group aim points and impact offsets by 90 degrees clockwise.
     */
    fun rotateGroups(groups: List<ShotGroup>, canvasWidth: Float, canvasHeight: Float): List<ShotGroup> {
        return groups.map { g ->
            g.copy(
                aimPoint = rotatePoint(g.aimPoint, canvasWidth, canvasHeight),
                impacts = g.impacts.map { imp ->
                    imp.copy(offset = rotatePoint(imp.offset, canvasWidth, canvasHeight) ?: imp.offset)
                }
            )
        }
    }
}
