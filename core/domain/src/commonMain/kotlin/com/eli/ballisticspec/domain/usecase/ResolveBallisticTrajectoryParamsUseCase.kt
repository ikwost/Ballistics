package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.isMetric
import com.eli.ballisticspec.core.model.unitSystem
import com.eli.ballisticspec.core.model.velocityMps
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case encapsulating the resolution of effective exterior ballistics trajectory simulation
 * parameters by merging user overrides, active shooting profile, target calibration, and user settings.
 */
@Inject
class ResolveBallisticTrajectoryParamsUseCase {

    operator fun invoke(
        manualParams: BallisticTrajectoryParams,
        overrides: Set<ProfileOverride>,
        activeProfile: ShootingProfile?,
        calibration: TargetCalibration,
        userSettings: UserSettings
    ): BallisticTrajectoryParams {
        val effectiveUnit = if (ProfileOverride.UNIT_SYSTEM in overrides) {
            manualParams.unitSystem
        } else if (activeProfile != null) {
            activeProfile.unitSystem
        } else {
            userSettings.unitSystem
        }

        val baseParams = manualParams.copy(
            unitSystem = effectiveUnit,
            zeroDistance = convertNominalDisplayDistance(manualParams.zeroDistance, manualParams.unitSystem, effectiveUnit),
            customDistances = manualParams.customDistances.map {
                convertDisplayDistance(it, manualParams.unitSystem, effectiveUnit)
            }
        )

        return if (activeProfile != null) {
            mergeProfileIntoParams(baseParams, activeProfile, overrides)
        } else {
            mergeTargetCalibrationIntoParams(baseParams, calibration, overrides)
        }
    }

    private fun mergeProfileIntoParams(
        currentParams: BallisticTrajectoryParams,
        profile: ShootingProfile,
        overrides: Set<ProfileOverride>
    ): BallisticTrajectoryParams {
        val caliber = CaliberPreset.fromValue(profile.caliberName)
        val matchedPreset = AmmoTrajectoryPreset.entries.find {
            it.defaultCaliber == caliber
        } ?: currentParams.ammoPreset

        val gunType = GunTypePreset.fromValue(profile.gunTypeName)
        val totalSightHeight = gunType.baseSightHeightInches

        val profileVelocityMps = profile.velocityMps?.takeIf { it in 30f..1524f }
            ?: matchedPreset.defaultMuzzleVelocityMps

        val zeroDistanceDisplay = convertDistance(
            profile.zeroDistanceYards,
            DistanceUnit.fromValue(profile.distanceUnitName),
            currentParams.unitSystem.isMetric
        )
        val bc = if (profile.ballisticCoefficient > 0.01f) profile.ballisticCoefficient else matchedPreset.defaultBCG1
        val bulletGrain = profile.bulletGrain.toFloatOrNull() ?: matchedPreset.defaultGrain.toFloat()

        return currentParams.copy(
            ammoPreset = if (ProfileOverride.AMMO_PRESET in overrides) currentParams.ammoPreset else matchedPreset,
            zeroDistance = if (ProfileOverride.ZERO_DISTANCE in overrides ||
                !zeroDistanceDisplay.isFinite() || zeroDistanceDisplay <= 0f
            ) currentParams.zeroDistance else zeroDistanceDisplay,
            muzzleVelocityMps = if (ProfileOverride.MUZZLE_VELOCITY in overrides) currentParams.muzzleVelocityMps else profileVelocityMps,
            ballisticCoefficientG1 = if (ProfileOverride.BALLISTIC_COEFFICIENT in overrides) currentParams.ballisticCoefficientG1 else bc,
            sightHeightInches = if (ProfileOverride.SIGHT_HEIGHT in overrides) currentParams.sightHeightInches else totalSightHeight,
            riserHeightInches = if (ProfileOverride.RISER_HEIGHT in overrides) currentParams.riserHeightInches else profile.riserHeightInches,
            bulletWeightGrains = if (ProfileOverride.AMMO_PRESET in overrides) {
                currentParams.ammoPreset.defaultGrain.toFloat()
            } else {
                bulletGrain
            },
            customDistances = currentParams.customDistances
        )
    }

    private fun mergeTargetCalibrationIntoParams(
        currentParams: BallisticTrajectoryParams,
        calibration: TargetCalibration,
        overrides: Set<ProfileOverride>
    ): BallisticTrajectoryParams {
        val matchedPreset = AmmoTrajectoryPreset.entries.find {
            it.defaultCaliber == calibration.caliber
        } ?: currentParams.ammoPreset

        val totalSightHeight = calibration.gunType.baseSightHeightInches
        val velNum = calibration.metadata.velocityFps.toFloatOrNull()
        val muzzleVelMps = if (velNum != null && velNum > 0f) {
            val mps = if (calibration.velocityUnit == VelocityUnit.METERS_PER_SECOND) {
                velNum
            } else {
                UnitConverterUtil.fpsToMps(velNum)
            }
            if (mps in 30f..1524f) mps else matchedPreset.defaultMuzzleVelocityMps
        } else {
            matchedPreset.defaultMuzzleVelocityMps
        }

        val zeroDistanceDisplay = convertDistance(
            calibration.zeroDistanceValue,
            calibration.distanceUnit,
            currentParams.unitSystem.isMetric
        )
        val bc = if (calibration.metadata.ballisticCoefficient > 0.01f) {
            calibration.metadata.ballisticCoefficient
        } else {
            matchedPreset.defaultBCG1
        }
        val bulletGrain = calibration.metadata.bulletGrain.toFloatOrNull() ?: matchedPreset.defaultGrain.toFloat()

        return currentParams.copy(
            ammoPreset = if (ProfileOverride.AMMO_PRESET in overrides) currentParams.ammoPreset else matchedPreset,
            zeroDistance = if (ProfileOverride.ZERO_DISTANCE in overrides ||
                !zeroDistanceDisplay.isFinite() || zeroDistanceDisplay <= 0f
            ) currentParams.zeroDistance else zeroDistanceDisplay,
            muzzleVelocityMps = if (ProfileOverride.MUZZLE_VELOCITY in overrides) currentParams.muzzleVelocityMps else muzzleVelMps,
            ballisticCoefficientG1 = if (ProfileOverride.BALLISTIC_COEFFICIENT in overrides) currentParams.ballisticCoefficientG1 else bc,
            sightHeightInches = if (ProfileOverride.SIGHT_HEIGHT in overrides) currentParams.sightHeightInches else totalSightHeight,
            riserHeightInches = if (ProfileOverride.RISER_HEIGHT in overrides) currentParams.riserHeightInches else calibration.riserHeightInches,
            bulletWeightGrains = if (ProfileOverride.AMMO_PRESET in overrides) {
                currentParams.ammoPreset.defaultGrain.toFloat()
            } else {
                bulletGrain
            },
            customDistances = currentParams.customDistances
        )
    }

    private fun convertDistance(value: Float, source: DistanceUnit, targetMetric: Boolean): Float =
        when {
            source == DistanceUnit.YARDS && targetMetric -> UnitConverterUtil.convertNominalDistanceYardsToMeters(value)
            source == DistanceUnit.METERS && !targetMetric -> UnitConverterUtil.convertNominalDistanceMetersToYards(value)
            else -> value
        }

    private fun convertNominalDisplayDistance(
        value: Float,
        fromSystem: MeasurementUnitSystem,
        toSystem: MeasurementUnitSystem
    ): Float = when {
        fromSystem == toSystem -> value
        fromSystem == MeasurementUnitSystem.METRIC -> UnitConverterUtil.convertNominalDistanceMetersToYards(value)
        else -> UnitConverterUtil.convertNominalDistanceYardsToMeters(value)
    }

    private fun convertDisplayDistance(
        value: Float,
        fromSystem: MeasurementUnitSystem,
        toSystem: MeasurementUnitSystem
    ): Float = when {
        fromSystem == toSystem -> value
        fromSystem == MeasurementUnitSystem.METRIC -> UnitConverterUtil.metersToYards(value)
        else -> UnitConverterUtil.yardsToMeters(value)
    }
}
