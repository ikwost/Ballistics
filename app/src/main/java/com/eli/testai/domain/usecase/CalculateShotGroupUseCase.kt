package com.eli.testai.domain.usecase

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import javax.inject.Inject
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Mandatory Domain Use Case enforcing Ballistic-X precision target analysis math.
 * Single responsibility: Computes Extreme Spread MOA/MIL/Inches, MPI, and Turret Clicks.
 */
class CalculateShotGroupUseCase @Inject constructor() {

    operator fun invoke(
        impacts: List<BulletImpact>,
        calibration: TargetCalibration,
        aimPoint: Offset? = null
    ): ShotGroupResult? {
        if (impacts.isEmpty() || calibration.referenceP1 == null || calibration.referenceP2 == null) {
            return null
        }

        // 1. Calculate Pixels-per-Inch Ratio
        val refPixelDistance = hypot(
            (calibration.referenceP2.x - calibration.referenceP1.x).toDouble(),
            (calibration.referenceP2.y - calibration.referenceP1.y).toDouble()
        ).toFloat()

        if (refPixelDistance < 5.0f || calibration.referenceLengthInches <= 0f) {
            return null
        }

        val pixelsPerInch = refPixelDistance / calibration.referenceLengthInches

        // 2. Find Furthest Pair (Extreme Spread)
        var maxDistancePixels = 0f
        var indexA = 0
        var indexB = 0

        for (i in impacts.indices) {
            for (j in i + 1 until impacts.size) {
                val dist = hypot(
                    (impacts[i].offset.x - impacts[j].offset.x).toDouble(),
                    (impacts[i].offset.y - impacts[j].offset.y).toDouble()
                ).toFloat()

                if (dist > maxDistancePixels) {
                    maxDistancePixels = dist
                    indexA = i
                    indexB = j
                }
            }
        }

        val extremeSpreadInches = maxDistancePixels / pixelsPerInch

        // 3. Precision Angular Unit Conversions (Ballistic Standard)
        // 1 True MOA = tan(1/60 deg) * 3600 inches = 1.04719755 inches per 100 yards
        // 1 MIL / MRAD = 3.6 inches per 100 yards = 10 cm per 100 meters
        val hundredYardMultiplier = (calibration.distanceYards / 100.0f).coerceAtLeast(0.001f)
        val inchesPerMOAAtDistance = 1.04719755f * hundredYardMultiplier
        val inchesPerMILAtDistance = 3.6f * hundredYardMultiplier

        val extremeSpreadMOA = extremeSpreadInches / inchesPerMOAAtDistance
        val extremeSpreadMIL = extremeSpreadInches / inchesPerMILAtDistance

        // 4. Mean Point of Impact (MPI)
        val sumX = impacts.sumOf { it.offset.x.toDouble() }.toFloat()
        val sumY = impacts.sumOf { it.offset.y.toDouble() }.toFloat()
        val mpiXPixels = sumX / impacts.size
        val mpiYPixels = sumY / impacts.size

        // 5. Aim Point / Center Offset & Trajectory Height Over Bore (HOB) Analysis
        val p1 = calibration.referenceP1!!
        val p2 = calibration.referenceP2!!
        val defaultCenter = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
        val centerPoint = aimPoint ?: calibration.aimPoint ?: defaultCenter
        val windageOffsetInches = (mpiXPixels - centerPoint.x) / pixelsPerInch
        val elevationOffsetInches = (centerPoint.y - mpiYPixels) / pixelsPerInch // Y axis is inverted in screen coordinates

        // Ballistic Trajectory Offset: Bullet path relative to Line of Sight (LOS)
        // At near target distance dt < dz (zero distance), bullet rises towards LOS from sight height below bore (-Hob)
        val dt = calibration.distanceYards
        val dz = calibration.zeroDistanceYards.coerceAtLeast(1.0f)
        val sightHeight = calibration.sightHeightInches
        val expectedTrajectoryOffsetInches = if (dt < dz) {
            -sightHeight * (1.0f - (dt / dz))
        } else {
            0.0f
        }

        // Net zero deviation (measured POI offset minus expected trajectory offset at target distance)
        val netElevationOffsetInches = elevationOffsetInches - expectedTrajectoryOffsetInches

        val windageMOA = windageOffsetInches / inchesPerMOAAtDistance
        val elevationMOA = netElevationOffsetInches / inchesPerMOAAtDistance

        val turretStepMOA = calibration.turretIncrement.stepMOA.coerceAtLeast(0.001f)
        val windageClicks = (windageMOA / turretStepMOA).roundToInt()
        val elevationClicks = (elevationMOA / turretStepMOA).roundToInt()

        // Military Iron Sight Adjustments (e.g. M16/M4 F-marked vs A2 front sight post: ~1.25 to 1.5 MOA/click)
        val isArIronSights = calibration.gunType == com.eli.testai.domain.model.GunTypePreset.AR15 && calibration.isRiserAbsent
        val frontSightElevationClicks = if (isArIronSights) {
            (elevationMOA / 1.25f).roundToInt()
        } else null

        return ShotGroupResult(
            extremeSpreadInches = extremeSpreadInches,
            extremeSpreadMOA = extremeSpreadMOA,
            extremeSpreadMIL = extremeSpreadMIL,
            meanPointOfImpactXInches = (mpiXPixels - centerPoint.x) / pixelsPerInch,
            meanPointOfImpactYInches = (centerPoint.y - mpiYPixels) / pixelsPerInch,
            elevationOffsetMOA = elevationMOA,
            windageOffsetMOA = windageMOA,
            elevationClicks = elevationClicks,
            windageClicks = windageClicks,
            frontSightElevationClicks = frontSightElevationClicks,
            turretIncrement = calibration.turretIncrement,
            shotCount = impacts.size,
            furthestShotIndexA = indexA,
            furthestShotIndexB = indexB,
            expectedTrajectoryOffsetInches = expectedTrajectoryOffsetInches
        )
    }
}

