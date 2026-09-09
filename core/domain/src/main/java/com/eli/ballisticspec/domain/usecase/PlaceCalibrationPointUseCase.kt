package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.TargetCalibration
import kotlin.math.hypot

/**
 * Domain Use Case encapsulating Euclidean distance-based placement and selection
 * for calibration reference pins (P1 / P2).
 */
class PlaceCalibrationPointUseCase {

    operator fun invoke(calibration: TargetCalibration, point: PointF): TargetCalibration {
        val p1 = calibration.referenceP1
        val p2 = calibration.referenceP2
        return when {
            p1 == null -> calibration.copy(referenceP1 = point)
            p2 == null -> calibration.copy(referenceP2 = point)
            else -> {
                val distP1 = hypot((point.x - p1.x).toDouble(), (point.y - p1.y).toDouble())
                val distP2 = hypot((point.x - p2.x).toDouble(), (point.y - p2.y).toDouble())
                if (distP1 <= distP2) {
                    calibration.copy(referenceP1 = point)
                } else {
                    calibration.copy(referenceP2 = point)
                }
            }
        }
    }
}
