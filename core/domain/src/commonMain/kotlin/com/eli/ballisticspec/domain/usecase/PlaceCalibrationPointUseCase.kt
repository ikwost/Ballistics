package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.TargetCalibration
import kotlin.math.hypot
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case encapsulating Euclidean distance-based placement and selection
 * for calibration reference pins (P1 / P2).
 */
@Inject
class PlaceCalibrationPointUseCase {

    /** Uses image-space distances for normalized coordinates and a positive finite image aspect ratio. */
    operator fun invoke(calibration: TargetCalibration, point: PointF, imageAspectRatio: Float): TargetCalibration {
        val p1 = calibration.referenceP1
        val p2 = calibration.referenceP2
        return when {
            p1 == null -> calibration.copy(referenceP1 = point)
            p2 == null -> calibration.copy(referenceP2 = point)
            else -> {
                val dxP1 = (point.x.toDouble() - p1.x.toDouble()) * imageAspectRatio.toDouble()
                val dyP1 = point.y.toDouble() - p1.y.toDouble()
                val dxP2 = (point.x.toDouble() - p2.x.toDouble()) * imageAspectRatio.toDouble()
                val dyP2 = point.y.toDouble() - p2.y.toDouble()
                val distP1Squared = dxP1 * dxP1 + dyP1 * dyP1
                val distP2Squared = dxP2 * dxP2 + dyP2 * dyP2
                if (distP1Squared <= distP2Squared) {
                    calibration.copy(referenceP1 = point)
                } else {
                    calibration.copy(referenceP2 = point)
                }
            }
        }
    }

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
