package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.defaultDistanceUnit
import com.eli.ballisticspec.core.model.defaultScaleUnit
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

fun AddEditProfileViewModel.onTitleChanged(newTitle: String) {
    val filtered = newTitle.take(50)
    updateFormState { state ->
        state.copy(profileTitle = filtered, nameErrorResId = useCases.validateProfileInput.validateTitle(filtered).asStringRes())
    }
}

fun AddEditProfileViewModel.onGunTypeSelected(preset: GunTypePreset) {
    if (dimensionEditor.isInitialized()) dimensionEditor.value.reset()
    if (weightEditor.isInitialized()) weightEditor.value.reset()
    updateFormState { state ->
        val matchingAmmo = AmmoTrajectoryPreset.entries.find { it.defaultCaliber == preset.defaultCaliber }
        val newVelocity = matchingAmmo?.let {
            if (state.isVelocityMps) it.defaultMuzzleVelocityMps.roundToInt().toString()
            else it.defaultMuzzleVelocityFps.roundToInt().toString()
        } ?: state.velocityValue

        val newBc = matchingAmmo?.defaultBCG1?.toString() ?: state.ballisticCoefficient
        val newGrain = matchingAmmo?.defaultGrain?.toString() ?: state.bulletGrain
        val newTwist = preset.defaultCaliber.defaultTwistInches.toString()
        val newLength = preset.defaultCaliber.defaultBulletLengthInches.toString()

        val (sg, classification) = calculateStability(
            bulletGrain = newGrain,
            caliberPreset = preset.defaultCaliber,
            bulletLengthInches = newLength,
            barrelTwistInches = newTwist,
            velocityValue = newVelocity,
            isVelocityMps = state.isVelocityMps
        )

        state.copy(
            selectedGunType = preset,
            selectedCaliber = preset.defaultCaliber,
            selectedTurret = preset.defaultTurret,
            selectedAmmoPreset = matchingAmmo,
            velocityValue = newVelocity,
            ballisticCoefficient = newBc,
            bulletGrain = newGrain,
            barrelTwistInches = newTwist,
            bulletLengthInches = newLength,
            stabilityFactor = sg,
            stabilityClassification = classification,
            showGunTypePicker = false,
            barrelTwistErrorResId = null,
            bulletLengthErrorResId = null,
            velocityErrorResId = useCases.validateProfileInput.validateVelocity(newVelocity, state.isVelocityMps).asStringRes(),
            bcErrorResId = useCases.validateProfileInput.validateBc(newBc).asStringRes(),
            grainErrorResId = useCases.validateProfileInput.validateGrain(newGrain).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onCaliberSelected(caliber: CaliberPreset) {
    if (dimensionEditor.isInitialized()) dimensionEditor.value.reset()
    if (weightEditor.isInitialized()) weightEditor.value.reset()
    updateFormState { state ->
        val matchingAmmo = AmmoTrajectoryPreset.entries.find { it.defaultCaliber == caliber }
        val newVelocity = matchingAmmo?.let {
            if (state.isVelocityMps) it.defaultMuzzleVelocityMps.roundToInt().toString()
            else it.defaultMuzzleVelocityFps.roundToInt().toString()
        } ?: state.velocityValue

        val newBc = matchingAmmo?.defaultBCG1?.toString() ?: state.ballisticCoefficient
        val newGrain = matchingAmmo?.defaultGrain?.toString() ?: state.bulletGrain
        val newTwist = caliber.defaultTwistInches.toString()
        val newLength = caliber.defaultBulletLengthInches.toString()

        val (sg, classification) = calculateStability(
            bulletGrain = newGrain,
            caliberPreset = caliber,
            bulletLengthInches = newLength,
            barrelTwistInches = newTwist,
            velocityValue = newVelocity,
            isVelocityMps = state.isVelocityMps
        )

        state.copy(
            selectedCaliber = caliber,
            selectedAmmoPreset = matchingAmmo,
            velocityValue = newVelocity,
            ballisticCoefficient = newBc,
            bulletGrain = newGrain,
            barrelTwistInches = newTwist,
            bulletLengthInches = newLength,
            stabilityFactor = sg,
            stabilityClassification = classification,
            showCaliberPicker = false,
            barrelTwistErrorResId = null,
            bulletLengthErrorResId = null,
            velocityErrorResId = useCases.validateProfileInput.validateVelocity(newVelocity, state.isVelocityMps).asStringRes(),
            bcErrorResId = useCases.validateProfileInput.validateBc(newBc).asStringRes(),
            grainErrorResId = useCases.validateProfileInput.validateGrain(newGrain).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onTurretSelected(turret: TurretIncrement) = updateFormState { it.copy(selectedTurret = turret, showTurretPicker = false) }

fun AddEditProfileViewModel.onRiserSelected(riser: RiserPreset) = updateFormState { it.copy(selectedRiser = riser, showRiserPicker = false) }

fun AddEditProfileViewModel.onAmmoPresetSelected(preset: AmmoTrajectoryPreset) {
    if (dimensionEditor.isInitialized()) dimensionEditor.value.reset()
    if (weightEditor.isInitialized()) weightEditor.value.reset()
    updateFormState { state ->
        val newVelocity = if (state.isVelocityMps) {
            preset.defaultMuzzleVelocityMps.roundToInt().toString()
        } else {
            preset.defaultMuzzleVelocityFps.roundToInt().toString()
        }
        val newGrain = preset.defaultGrain.toString()
        val newBc = preset.defaultBCG1.toString()
        val newTwist = preset.defaultCaliber.defaultTwistInches.toString()
        val newLength = preset.defaultCaliber.defaultBulletLengthInches.toString()

        val (sg, classification) = calculateStability(
            bulletGrain = newGrain,
            caliberPreset = preset.defaultCaliber,
            bulletLengthInches = newLength,
            barrelTwistInches = newTwist,
            velocityValue = newVelocity,
            isVelocityMps = state.isVelocityMps
        )

        state.copy(
            selectedAmmoPreset = preset,
            selectedCaliber = preset.defaultCaliber,
            bulletGrain = newGrain,
            velocityValue = newVelocity,
            ballisticCoefficient = newBc,
            barrelTwistInches = newTwist,
            bulletLengthInches = newLength,
            stabilityFactor = sg,
            stabilityClassification = classification,
            showAmmoPicker = false,
            barrelTwistErrorResId = null,
            bulletLengthErrorResId = null,
            grainErrorResId = useCases.validateProfileInput.validateGrain(newGrain).asStringRes(),
            velocityErrorResId = useCases.validateProfileInput.validateVelocity(newVelocity, state.isVelocityMps).asStringRes(),
            bcErrorResId = useCases.validateProfileInput.validateBc(newBc).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onGrainChanged(grain: String) = onCanonicalGrainChanged(UnitConverterUtil.filterDecimal(grain, maxDecimals = 1))

internal fun AddEditProfileViewModel.onCanonicalGrainChanged(filtered: String) {
    updateFormState { state ->
        val (sg, classification) = calculateStability(
            bulletGrain = filtered,
            caliberPreset = state.selectedCaliber,
            bulletLengthInches = state.bulletLengthInches,
            barrelTwistInches = state.barrelTwistInches,
            velocityValue = state.velocityValue,
            isVelocityMps = state.isVelocityMps
        )
        state.copy(
            bulletGrain = filtered,
            selectedAmmoPreset = null,
            stabilityFactor = sg,
            stabilityClassification = classification,
            grainErrorResId = useCases.validateProfileInput.validateGrain(filtered).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onBcChanged(bc: String) {
    val filtered = UnitConverterUtil.filterDecimal(bc, maxDecimals = 3)
    updateFormState { state ->
        state.copy(
            ballisticCoefficient = filtered,
            selectedAmmoPreset = null,
            bcErrorResId = useCases.validateProfileInput.validateBc(filtered).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onVelocityChanged(velocity: String) {
    val filtered = velocity.filter { it.isDigit() }.take(5)
    updateFormState { state ->
        val (sg, classification) = calculateStability(
            bulletGrain = state.bulletGrain,
            caliberPreset = state.selectedCaliber,
            bulletLengthInches = state.bulletLengthInches,
            barrelTwistInches = state.barrelTwistInches,
            velocityValue = filtered,
            isVelocityMps = state.isVelocityMps
        )
        state.copy(
            velocityValue = filtered,
            selectedAmmoPreset = null,
            stabilityFactor = sg,
            stabilityClassification = classification,
            velocityErrorResId = useCases.validateProfileInput.validateVelocity(filtered, state.isVelocityMps).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onVelocityUnitToggled(toMps: Boolean) {
    updateFormState { state ->
        if (state.isVelocityMps == toMps) return@updateFormState state
        val convertedVelocity = if (toMps) {
            UnitConverterUtil.fpsToMpsString(state.velocityValue)
        } else {
            UnitConverterUtil.mpsToFpsString(state.velocityValue)
        }
        if (convertedVelocity.isEmpty() && state.velocityValue.toFloatOrNull() != null) return@updateFormState state
        val (sg, classification) = calculateStability(
            bulletGrain = state.bulletGrain,
            caliberPreset = state.selectedCaliber,
            bulletLengthInches = state.bulletLengthInches,
            barrelTwistInches = state.barrelTwistInches,
            velocityValue = convertedVelocity,
            isVelocityMps = toMps
        )
        state.copy(
            isVelocityMps = toMps,
            velocityValue = convertedVelocity,
            stabilityFactor = sg,
            stabilityClassification = classification,
            velocityErrorResId = useCases.validateProfileInput.validateVelocity(convertedVelocity, toMps).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.toggleMetricSystem() {
    updateFormState { state ->
        val targetMetric = !state.isMetric
        val targetSys = if (targetMetric) MeasurementUnitSystem.METRIC else MeasurementUnitSystem.IMPERIAL
        val newDistanceUnit = targetSys.defaultDistanceUnit
        val newUnit = targetSys.defaultScaleUnit

        val dist = normalizeDefaultHundredDistanceText(state.distanceValue)
        val zeroDist = normalizeDefaultHundredDistanceText(state.zeroDistanceValue)
        val convertedVelocity = if (state.isVelocityMps != targetMetric) {
            if (targetMetric) UnitConverterUtil.fpsToMpsString(state.velocityValue)
            else UnitConverterUtil.mpsToFpsString(state.velocityValue)
        } else {
            state.velocityValue
        }
        val conversionFailed = state.isVelocityMps != targetMetric &&
            convertedVelocity.isEmpty() && state.velocityValue.toFloatOrNull() != null
        val velocity = if (conversionFailed) state.velocityValue else convertedVelocity
        val velocityMps = if (conversionFailed) state.isVelocityMps else targetMetric
        val (sg, classification) = calculateStability(
            bulletGrain = state.bulletGrain,
            caliberPreset = state.selectedCaliber,
            bulletLengthInches = state.bulletLengthInches,
            barrelTwistInches = state.barrelTwistInches,
            velocityValue = velocity,
            isVelocityMps = velocityMps
        )

        state.copy(
            isMetric = targetMetric,
            selectedDistanceUnit = newDistanceUnit,
            distanceValue = dist,
            zeroDistanceValue = zeroDist,
            selectedUnit = newUnit,
            isVelocityMps = velocityMps,
            velocityValue = velocity,
            stabilityFactor = sg,
            stabilityClassification = classification,
            distanceErrorResId = useCases.validateProfileInput.validateDistance(dist, newDistanceUnit).asStringRes(),
            zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(zeroDist, newDistanceUnit).asStringRes(),
            velocityErrorResId = if (conversionFailed) state.velocityErrorResId else useCases.validateProfileInput.validateVelocity(velocity, velocityMps).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onDistanceChanged(distance: String) {
    val filtered = UnitConverterUtil.filterDecimal(distance, maxDecimals = 1)
    updateFormState { state ->
        state.copy(
            distanceValue = filtered,
            distanceErrorResId = useCases.validateProfileInput.validateDistance(filtered, state.selectedDistanceUnit).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onZeroDistanceChanged(zeroDistance: String) {
    val filtered = UnitConverterUtil.filterDecimal(zeroDistance, maxDecimals = 1)
    updateFormState { state ->
        state.copy(
            zeroDistanceValue = filtered,
            zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(filtered, state.selectedDistanceUnit).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onDistanceUnitChanged(unit: DistanceUnit) {
    updateFormState { state ->
        if (state.selectedDistanceUnit == unit) return@updateFormState state
        val dist = normalizeDefaultHundredDistanceText(state.distanceValue)
        val zeroDist = normalizeDefaultHundredDistanceText(state.zeroDistanceValue)
        state.copy(
            selectedDistanceUnit = unit,
            distanceValue = dist,
            zeroDistanceValue = zeroDist,
            distanceErrorResId = useCases.validateProfileInput.validateDistance(dist, unit).asStringRes(),
            zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(zeroDist, unit).asStringRes()
        )
    }
}

private fun normalizeDefaultHundredDistanceText(value: String): String {
    val parsed = value.toFloatOrNull() ?: return value
    return if (UnitConverterUtil.isDefaultHundredDistance(parsed)) "100" else value
}

fun AddEditProfileViewModel.onUnitChanged(unit: MeasurementUnit) = updateFormState { it.copy(selectedUnit = unit) }

fun AddEditProfileViewModel.onNotesChanged(notes: String) {
    val filtered = notes.take(300)
    updateFormState { state ->
        state.copy(notes = filtered, notesErrorResId = useCases.validateProfileInput.validateNotes(filtered).asStringRes())
    }
}

fun AddEditProfileViewModel.showSectionInfo(section: ProfileSectionInfo) = updateTransientUiState { it.copy(activeSectionInfo = section) }

fun AddEditProfileViewModel.dismissSectionInfo() = updateTransientUiState { it.copy(activeSectionInfo = null) }

fun AddEditProfileViewModel.onImageUriSelected(uri: String) = updateFormState { it.copy(selectedImageUri = uri, showImagePickerSheet = false) }

fun AddEditProfileViewModel.onRemoveImage() = updateFormState { it.copy(selectedImageUri = null, showImagePickerSheet = false) }

fun AddEditProfileViewModel.setGunTypePickerVisible(visible: Boolean) = updateTransientUiState { it.copy(showGunTypePicker = visible) }

fun AddEditProfileViewModel.setCaliberPickerVisible(visible: Boolean) = updateTransientUiState { it.copy(showCaliberPicker = visible) }

fun AddEditProfileViewModel.setTurretPickerVisible(visible: Boolean) = updateTransientUiState { it.copy(showTurretPicker = visible) }

fun AddEditProfileViewModel.setRiserPickerVisible(visible: Boolean) = updateTransientUiState { it.copy(showRiserPicker = visible) }

fun AddEditProfileViewModel.setAmmoPickerVisible(visible: Boolean) = updateTransientUiState { it.copy(showAmmoPicker = visible) }

fun AddEditProfileViewModel.setImagePickerSheetVisible(visible: Boolean) = updateTransientUiState { it.copy(showImagePickerSheet = visible) }

fun AddEditProfileViewModel.setDiscardDialogVisible(visible: Boolean) = updateTransientUiState { it.copy(showDiscardDialog = visible) }
