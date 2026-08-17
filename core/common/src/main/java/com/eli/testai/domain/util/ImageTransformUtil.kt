package com.eli.testai.domain.util

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration

object ImageTransformUtil {

    /**
     * Rotates a normalized point (0.0 .. 1.0) 90 degrees clockwise.
     */
    fun rotatePoint(point: Offset?): Offset? {
        if (point == null) return null
        return Offset(1.0f - point.y, point.x)
    }

    /**
     * Overload preserving backward-compatibility signature.
     */
    fun rotatePoint(point: Offset?, canvasWidth: Float, canvasHeight: Float): Offset? {
        return rotatePoint(point)
    }

    /**
     * Rotates calibration reference points and active aim point by 90 degrees clockwise.
     */
    fun rotateCalibration(calibration: TargetCalibration, canvasWidth: Float = 0f, canvasHeight: Float = 0f): TargetCalibration {
        return calibration.copy(
            referenceP1 = rotatePoint(calibration.referenceP1),
            referenceP2 = rotatePoint(calibration.referenceP2),
            aimPoint = rotatePoint(calibration.aimPoint)
        )
    }

    /**
     * Rotates all shot group aim points and impact offsets by 90 degrees clockwise.
     */
    fun rotateGroups(groups: List<ShotGroup>, canvasWidth: Float = 0f, canvasHeight: Float = 0f): List<ShotGroup> {
        return groups.map { g ->
            g.copy(
                aimPoint = rotatePoint(g.aimPoint),
                impacts = g.impacts.map { imp ->
                    imp.copy(offset = rotatePoint(imp.offset) ?: imp.offset)
                }
            )
        }
    }
}
