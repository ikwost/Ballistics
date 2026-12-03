package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.isMetric
import com.eli.ballisticspec.core.model.unitSystem
import com.eli.ballisticspec.core.model.velocityUnit
import com.eli.ballisticspec.domain.mapper.applyToCalibration
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlin.math.abs
import kotlin.math.roundToInt
import dev.zacsweers.metro.Inject

data class ProfileDraftData(
    val profileTitle: String = "",
    val gunTypeName: String = "",
    val caliberName: String = "",
    val turretName: String = "",
    val riserHeightInches: Float = 0f,
    val bulletGrain: String = "",
    val ballisticCoefficient: String = "",
    val velocityValue: String = "",
    val isVelocityMps: Boolean = false,
    val isMetric: Boolean = false,
    val distanceValue: String = "",
    val distanceUnitName: String = "",
    val zeroDistanceValue: String = "",
    val unitSymbol: String = "",
    val notes: String = "",
    val selectedImageUri: String? = null
)

data class ResolvedProfileForm(
    val profileTitle: String,
    val selectedGunType: GunTypePreset,
    val selectedCaliber: CaliberPreset,
    val selectedTurret: TurretIncrement,
    val selectedRiser: RiserPreset,
    val selectedAmmoPreset: AmmoTrajectoryPreset?,
    val isMetric: Boolean,
    val selectedDistanceUnit: DistanceUnit,
    val selectedUnit: MeasurementUnit,
    val isVelocityMps: Boolean,
    val bulletGrain: String,
    val ballisticCoefficient: String,
    val velocityValue: String,
    val distanceValue: String,
    val zeroDistanceValue: String,
    val notes: String,
    val selectedImageUri: String?
)

/**
 * Domain Use Case encapsulating the resolution and initialization of profile form inputs
 * given optional saved draft data, an existing editing profile, active target calibration, and user settings.
 */
@Inject
class PrepareProfileDraftUseCase {

    operator fun invoke(
        editingProfile: ShootingProfile?,
        activeCalibration: TargetCalibration?,
        userSettings: UserSettings?,
        draft: ProfileDraftData?
    ): ResolvedProfileForm {
        val effectiveCalibration = if (editingProfile == null && activeCalibration != null && userSettings != null && activeCalibration == TargetCalibration()) {
            userSettings.applyToCalibration(activeCalibration)
        } else {
            activeCalibration
        }
        val isEditing = editingProfile != null
        val profileTitle = draft?.profileTitle ?: editingProfile?.title ?: ""

        val selectedGunType = when {
            draft != null && draft.gunTypeName.isNotBlank() -> GunTypePreset.fromValue(draft.gunTypeName)
            editingProfile != null -> GunTypePreset.fromValue(editingProfile.gunTypeName)
            effectiveCalibration != null -> effectiveCalibration.gunType
            else -> GunTypePreset.default()
        }

        val selectedCaliber = when {
            draft != null && draft.caliberName.isNotBlank() -> CaliberPreset.fromValue(draft.caliberName)
            editingProfile != null -> CaliberPreset.fromValue(editingProfile.caliberName)
            effectiveCalibration != null -> effectiveCalibration.caliber
            else -> selectedGunType.defaultCaliber
        }

        val selectedTurret = when {
            draft != null && draft.turretName.isNotBlank() -> TurretIncrement.fromString(draft.turretName)
            editingProfile != null -> TurretIncrement.fromString(editingProfile.turretIncrementName)
            effectiveCalibration != null -> effectiveCalibration.turretIncrement
            else -> selectedGunType.defaultTurret
        }

        val selectedRiser = when {
            draft != null -> {
                RiserPreset.PRESETS.find { abs(it.heightInches - draft.riserHeightInches) < 0.01f }
                    ?: RiserPreset(draft.riserHeightInches)
            }
            editingProfile != null -> {
                RiserPreset.PRESETS.find { abs(it.heightInches - editingProfile.riserHeightInches) < 0.01f }
                    ?: RiserPreset(editingProfile.riserHeightInches)
            }
            effectiveCalibration != null -> {
                RiserPreset.PRESETS.find { abs(it.heightInches - effectiveCalibration.riserHeightInches) < 0.01f }
                    ?: RiserPreset(effectiveCalibration.riserHeightInches)
            }
            else -> RiserPreset.PRESETS.first()
        }

        val isMetric = when {
            draft != null -> draft.isMetric
            editingProfile != null -> editingProfile.unitSystem.isMetric
            effectiveCalibration != null -> effectiveCalibration.distanceUnit == DistanceUnit.METERS ||
                effectiveCalibration.unit == MeasurementUnit.CENTIMETERS
            else -> userSettings?.unitSystem == MeasurementUnitSystem.METRIC
        }

        val selectedDistanceUnit = when {
            draft != null && draft.distanceUnitName.isNotBlank() -> DistanceUnit.fromValue(draft.distanceUnitName)
            editingProfile != null -> DistanceUnit.fromValue(editingProfile.distanceUnitName)
            effectiveCalibration != null -> effectiveCalibration.distanceUnit
            else -> userSettings?.distanceUnit ?: if (isMetric) DistanceUnit.METERS else DistanceUnit.YARDS
        }

        val selectedUnit = when {
            draft != null && draft.unitSymbol.isNotBlank() -> MeasurementUnit.fromValue(draft.unitSymbol)
            editingProfile != null -> MeasurementUnit.fromValue(editingProfile.unitSymbol)
            effectiveCalibration != null -> effectiveCalibration.unit
            else -> userSettings?.scaleUnit ?: if (isMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
        }

        val isVelocityMps = when {
            draft != null -> draft.isVelocityMps
            editingProfile != null -> editingProfile.velocityUnit == VelocityUnit.METERS_PER_SECOND
            effectiveCalibration != null -> effectiveCalibration.velocityUnit == VelocityUnit.METERS_PER_SECOND
            else -> userSettings?.velocityUnit == VelocityUnit.METERS_PER_SECOND || isMetric
        }

        val matchingAmmoPreset = AmmoTrajectoryPreset.entries.find { it.defaultCaliber == selectedCaliber }
            ?: AmmoTrajectoryPreset.default()

        val rawVelocityFps = when {
            draft != null -> draft.velocityValue.takeIf { it.isNotBlank() }
            editingProfile != null -> editingProfile.velocityFps.takeIf { it.isNotBlank() }
            effectiveCalibration != null -> effectiveCalibration.metadata.velocityFps.takeIf { it.isNotBlank() }
            else -> null
        }
        val rawGrain = when {
            draft != null -> draft.bulletGrain.takeIf { it.isNotBlank() }
            editingProfile != null -> editingProfile.bulletGrain.takeIf { it.isNotBlank() }
            effectiveCalibration != null -> effectiveCalibration.metadata.bulletGrain.takeIf { it.isNotBlank() }
            else -> null
        }

        val bulletGrain = rawGrain ?: matchingAmmoPreset.defaultGrain.toString()
        val rawBc = when {
            draft != null -> draft.ballisticCoefficient.takeIf { it.isNotBlank() }
            editingProfile != null -> editingProfile.ballisticCoefficient.toString().takeIf { it.isNotBlank() }
            effectiveCalibration != null && (effectiveCalibration.metadata.bulletGrain.isNotBlank() || effectiveCalibration.metadata.velocityFps.isNotBlank()) && effectiveCalibration.metadata.ballisticCoefficient > 0.01f -> effectiveCalibration.metadata.ballisticCoefficient.toString()
            else -> null
        }
        val ballisticCoefficient = rawBc ?: matchingAmmoPreset.defaultBCG1.toString()

        val velocityValue = if (rawVelocityFps != null) {
            rawVelocityFps
        } else {
            if (isVelocityMps) matchingAmmoPreset.defaultMuzzleVelocityMps.roundToInt().toString()
            else matchingAmmoPreset.defaultMuzzleVelocityFps.roundToInt().toString()
        }

        val rawDistanceYards = when {
            editingProfile != null -> editingProfile.distanceYards
            effectiveCalibration != null -> effectiveCalibration.distanceValue.let {
                if (UnitConverterUtil.isDefaultHundredDistance(it)) UnitConverterUtil.DEFAULT_DISTANCE_VALUE else it
            }
            else -> UnitConverterUtil.DEFAULT_DISTANCE_VALUE
        }
        val rawZeroDistanceYards = when {
            editingProfile != null -> editingProfile.zeroDistanceYards
            effectiveCalibration != null -> effectiveCalibration.zeroDistanceValue.let {
                if (UnitConverterUtil.isDefaultHundredDistance(it)) UnitConverterUtil.DEFAULT_DISTANCE_VALUE else it
            }
            else -> UnitConverterUtil.DEFAULT_DISTANCE_VALUE
        }

        val distanceValue = draft?.distanceValue ?: UnitConverterUtil.formatDistanceValue(rawDistanceYards, selectedDistanceUnit)
        val zeroDistanceValue = draft?.zeroDistanceValue ?: UnitConverterUtil.formatDistanceValue(rawZeroDistanceYards, selectedDistanceUnit)
        val notes = draft?.notes ?: editingProfile?.notes ?: effectiveCalibration?.metadata?.weatherNotes ?: ""
        val selectedImageUri = draft?.selectedImageUri ?: editingProfile?.imageUri

        val selectedAmmoPreset = if (isEditing || draft != null) {
            AmmoTrajectoryPreset.entries.find {
                it.defaultCaliber == selectedCaliber &&
                it.defaultGrain.toString() == bulletGrain &&
                abs(it.defaultBCG1 - (ballisticCoefficient.toFloatOrNull() ?: 0f)) < 0.001f
            }
        } else {
            matchingAmmoPreset
        }

        return ResolvedProfileForm(
            profileTitle = profileTitle,
            selectedGunType = selectedGunType,
            selectedCaliber = selectedCaliber,
            selectedTurret = selectedTurret,
            selectedRiser = selectedRiser,
            selectedAmmoPreset = selectedAmmoPreset,
            isMetric = isMetric,
            selectedDistanceUnit = selectedDistanceUnit,
            selectedUnit = selectedUnit,
            isVelocityMps = isVelocityMps,
            bulletGrain = bulletGrain,
            ballisticCoefficient = ballisticCoefficient,
            velocityValue = velocityValue,
            distanceValue = distanceValue,
            zeroDistanceValue = zeroDistanceValue,
            notes = notes,
            selectedImageUri = selectedImageUri
        )
    }
}
