package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.BallisticError
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.domain.util.BallisticMath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import dev.zacsweers.metro.Inject
import com.eli.ballisticspec.domain.di.DefaultDispatcher

/**
 * Mandatory Domain Use Case enforcing Ballistic-X precision target analysis math.
 * Single responsibility: Orchestrates Extreme Spread MOA/MIL/Inches, MPI, and Turret Clicks calculation via BallisticMath.
 * Main-safe execution guaranteed via DefaultDispatcher.
 */
@Inject
class CalculateShotGroupUseCase (
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) {

    suspend operator fun invoke(
        impacts: List<BulletImpact>,
        calibration: TargetCalibration,
        aimPoint: com.eli.ballisticspec.core.model.PointF? = null,
        aspectRatio: Float = 1.0f
    ): Result<ShotGroupResult, BallisticError> = withContext(defaultDispatcher) {
        if (calibration.referenceP1 == null || calibration.referenceP2 == null) {
            return@withContext Result.Error(BallisticError.ReferencePointsMissing)
        }

        if (impacts.isEmpty()) {
            return@withContext Result.Error(BallisticError.ZeroImpactsProvided)
        }

        if (calibration.referenceLengthInches <= 0f) {
            return@withContext Result.Error(BallisticError.InvalidPixelsPerInch)
        }

        val safeAspect = if (aspectRatio > 0.01f && !aspectRatio.isNaN() && !aspectRatio.isInfinite()) aspectRatio else 1.0f
        val bmpW = 1000f * safeAspect
        val bmpH = 1000f

        val normP1 = calibration.referenceP1 ?: return@withContext Result.Error(BallisticError.ReferencePointsMissing)
        val normP2 = calibration.referenceP2 ?: return@withContext Result.Error(BallisticError.ReferencePointsMissing)

        val p1 = com.eli.ballisticspec.core.model.PointF(normP1.x * bmpW, normP1.y * bmpH)
        val p2 = com.eli.ballisticspec.core.model.PointF(normP2.x * bmpW, normP2.y * bmpH)

        val bitmapImpacts = impacts.map { imp ->
            imp.copy(offset = com.eli.ballisticspec.core.model.PointF(imp.offset.x * bmpW, imp.offset.y * bmpH))
        }

        // 1. Calculate Pixels-per-Inch Ratio
        val pixelsPerInch = BallisticMath.calculateRefPixelsPerInch(p1, p2, calibration.referenceLengthInches)
        if (pixelsPerInch <= 0f || pixelsPerInch.isNaN() || pixelsPerInch.isInfinite()) {
            return@withContext Result.Error(BallisticError.InvalidPixelsPerInch)
        }

        // 2. Find Furthest Pair & Extreme Spread
        val spreadResult = BallisticMath.calculateExtremeSpread(
            impacts = bitmapImpacts,
            pixelsPerInch = pixelsPerInch,
            distanceYards = calibration.distanceYards
        )

        // 3. Precision Angular Unit Conversions
        val inchesPerMOAAtDistance = BallisticMath.inchesPerMOAAtDistance(calibration.distanceYards)

        // 4. Mean Point of Impact (MPI)
        val defaultCenter = com.eli.ballisticspec.core.model.PointF((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
        val rawAimPoint = aimPoint ?: calibration.aimPoint
        val centerPoint = if (rawAimPoint != null) {
            com.eli.ballisticspec.core.model.PointF(rawAimPoint.x * bmpW, rawAimPoint.y * bmpH)
        } else {
            defaultCenter
        }
        val mpiOffsetInches = BallisticMath.calculateMeanPointOfImpact(
            impacts = bitmapImpacts,
            centerPoint = centerPoint,
            pixelsPerInch = pixelsPerInch
        )

        // 5. Trajectory Height Overbore (HOB) Analysis
        val enteredVelocity = calibration.metadata.velocityFps.toFloatOrNull()
        val velocityFps = enteredVelocity?.let { value ->
            if (calibration.velocityUnit == VelocityUnit.METERS_PER_SECOND) {
                UnitConverterUtil.mpsToFps(value)
            } else value
        }
        val expectedTrajectoryOffsetInches = try {
            BallisticMath.calculateExpectedTrajectoryOffset(
                distanceYards = calibration.distanceYards,
                zeroDistanceYards = calibration.zeroDistanceYards,
                sightHeightInches = calibration.sightHeightInches,
                velocityFps = velocityFps,
                ballisticCoefficient = calibration.metadata.ballisticCoefficient
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext Result.Error(BallisticError.CalculationFailed)
        }

        val netElevationOffsetInches = mpiOffsetInches.yInches - expectedTrajectoryOffsetInches
        val windageMOA = mpiOffsetInches.xInches / inchesPerMOAAtDistance
        val elevationMOA = netElevationOffsetInches / inchesPerMOAAtDistance

        // Turret arrows describe movement of the point of impact, opposite the measured error.
        val windageClicks = BallisticMath.calculateTurretClicks(-windageMOA, calibration.turretIncrement.stepMOA)
        val elevationClicks = BallisticMath.calculateTurretClicks(-elevationMOA, calibration.turretIncrement.stepMOA)

        // Military Iron Sight Adjustments
        val isArIronSights = calibration.gunType == com.eli.ballisticspec.core.model.GunTypePreset.AR15 && calibration.isRiserAbsent
        val frontSightElevationClicks = if (isArIronSights) {
            (-elevationMOA / 1.25f).roundToInt()
        } else null

        val meanRadiusInches = BallisticMath.calculateMeanRadius(bitmapImpacts, pixelsPerInch)
        val (horizontalSpreadInches, verticalSpreadInches) = BallisticMath.calculateSpreadDimensions(bitmapImpacts, pixelsPerInch)

        val result = ShotGroupResult(
            extremeSpreadInches = spreadResult.extremeSpreadInches,
            extremeSpreadMOA = spreadResult.extremeSpreadMOA,
            extremeSpreadMIL = spreadResult.extremeSpreadMIL,
            meanPointOfImpactXInches = mpiOffsetInches.xInches,
            meanPointOfImpactYInches = mpiOffsetInches.yInches,
            elevationOffsetMOA = elevationMOA,
            windageOffsetMOA = windageMOA,
            elevationClicks = elevationClicks,
            windageClicks = windageClicks,
            frontSightElevationClicks = frontSightElevationClicks,
            turretIncrement = calibration.turretIncrement,
            shotCount = impacts.size,
            furthestShotIndexA = spreadResult.indexA,
            furthestShotIndexB = spreadResult.indexB,
            expectedTrajectoryOffsetInches = expectedTrajectoryOffsetInches,
            meanRadiusInches = meanRadiusInches,
            horizontalSpreadInches = horizontalSpreadInches,
            verticalSpreadInches = verticalSpreadInches
        )

        Result.Success(result)
    }
}
