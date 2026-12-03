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
import com.eli.ballisticspec.domain.favorites.ProfileFormCalculator
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlinx.coroutines.flow.update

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
        val defaults = ProfileFormCalculator.defaultsForGunType(
            preset = preset,
            isVelocityMps = state.isVelocityMps,
            currentVelocity = state.velocityValue,
            currentBc = state.ballisticCoefficient,
            currentGrain = state.bulletGrain
        )
        state.copy(
            selectedGunType = preset,
            selectedCaliber = defaults.selectedCaliber,
            selectedTurret = defaults.selectedTurret ?: state.selectedTurret,
            selectedAmmoPreset = defaults.selectedAmmoPreset,
            velocityValue = defaults.velocityValue,
            ballisticCoefficient = defaults.ballisticCoefficient,
            bulletGrain = defaults.bulletGrain,
            barrelTwistInches = defaults.barrelTwistInches,
            bulletLengthInches = defaults.bulletLengthInches,
            stabilityFactor = defaults.stability.factor,
            stabilityClassification = defaults.stability.classification,
            showGunTypePicker = false,
            barrelTwistErrorResId = null,
            bulletLengthErrorResId = null,
            velocityErrorResId = useCases.validateProfileInput.validateVelocity(defaults.velocityValue, state.isVelocityMps).asStringRes(),
            bcErrorResId = useCases.validateProfileInput.validateBc(defaults.ballisticCoefficient).asStringRes(),
            grainErrorResId = useCases.validateProfileInput.validateGrain(defaults.bulletGrain).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onCaliberSelected(caliber: CaliberPreset) {
    if (dimensionEditor.isInitialized()) dimensionEditor.value.reset()
    if (weightEditor.isInitialized()) weightEditor.value.reset()
    updateFormState { state ->
        val defaults = ProfileFormCalculator.defaultsForCaliber(
            caliber = caliber,
            isVelocityMps = state.isVelocityMps,
            currentVelocity = state.velocityValue,
            currentBc = state.ballisticCoefficient,
            currentGrain = state.bulletGrain
        )
        state.copy(
            selectedCaliber = defaults.selectedCaliber,
            selectedAmmoPreset = defaults.selectedAmmoPreset,
            velocityValue = defaults.velocityValue,
            ballisticCoefficient = defaults.ballisticCoefficient,
            bulletGrain = defaults.bulletGrain,
            barrelTwistInches = defaults.barrelTwistInches,
            bulletLengthInches = defaults.bulletLengthInches,
            stabilityFactor = defaults.stability.factor,
            stabilityClassification = defaults.stability.classification,
            showCaliberPicker = false,
            barrelTwistErrorResId = null,
            bulletLengthErrorResId = null,
            velocityErrorResId = useCases.validateProfileInput.validateVelocity(defaults.velocityValue, state.isVelocityMps).asStringRes(),
            bcErrorResId = useCases.validateProfileInput.validateBc(defaults.ballisticCoefficient).asStringRes(),
            grainErrorResId = useCases.validateProfileInput.validateGrain(defaults.bulletGrain).asStringRes()
        )
    }
}

fun AddEditProfileViewModel.onTurretSelected(turret: TurretIncrement) = updateFormState { it.copy(selectedTurret = turret, showTurretPicker = false) }

fun AddEditProfileViewModel.onRiserSelected(riser: RiserPreset) = updateFormState { it.copy(selectedRiser = riser, showRiserPicker = false) }

fun AddEditProfileViewModel.onAmmoPresetSelected(preset: AmmoTrajectoryPreset) {
    if (dimensionEditor.isInitialized()) dimensionEditor.value.reset()
    if (weightEditor.isInitialized()) weightEditor.value.reset()
    updateFormState { state ->
        val defaults = ProfileFormCalculator.defaultsForAmmoPreset(
            preset = preset,
            isVelocityMps = state.isVelocityMps
        )
        state.copy(
            selectedAmmoPreset = defaults.selectedAmmoPreset,
            selectedCaliber = defaults.selectedCaliber,
            bulletGrain = defaults.bulletGrain,
            velocityValue = defaults.velocityValue,
            ballisticCoefficient = defaults.ballisticCoefficient,
            barrelTwistInches = defaults.barrelTwistInches,
            bulletLengthInches = defaults.bulletLengthInches,
            stabilityFactor = defaults.stability.factor,
            stabilityClassification = defaults.stability.classification,
            showAmmoPicker = false,
            barrelTwistErrorResId = null,
            bulletLengthErrorResId = null,
            grainErrorResId = useCases.validateProfileInput.validateGrain(defaults.bulletGrain).asStringRes(),
            velocityErrorResId = useCases.validateProfileInput.validateVelocity(defaults.velocityValue, state.isVelocityMps).asStringRes(),
            bcErrorResId = useCases.validateProfileInput.validateBc(defaults.ballisticCoefficient).asStringRes()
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
        val toggled = ProfileFormCalculator.convertVelocityUnit(
            rawVelocity = state.velocityValue,
            currentIsMps = state.isVelocityMps,
            targetIsMps = toMps
        )
        if (toggled.conversionFailed) return@updateFormState state
        val stability = ProfileFormCalculator.calculateStability(
            bulletGrain = state.bulletGrain,
            caliberPreset = state.selectedCaliber,
            bulletLengthInches = state.bulletLengthInches,
            barrelTwistInches = state.barrelTwistInches,
            velocityValue = toggled.velocityValue,
            isVelocityMps = toggled.isVelocityMps
        )
        state.copy(
            isVelocityMps = toggled.isVelocityMps,
            velocityValue = toggled.velocityValue,
            stabilityFactor = stability.factor,
            stabilityClassification = stability.classification,
            velocityErrorResId = useCases.validateProfileInput.validateVelocity(
                toggled.velocityValue,
                toggled.isVelocityMps
            ).asStringRes()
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
        val toggledVelocity = ProfileFormCalculator.convertVelocityUnit(
            rawVelocity = state.velocityValue,
            currentIsMps = state.isVelocityMps,
            targetIsMps = targetMetric
        )
        val stability = ProfileFormCalculator.calculateStability(
            bulletGrain = state.bulletGrain,
            caliberPreset = state.selectedCaliber,
            bulletLengthInches = state.bulletLengthInches,
            barrelTwistInches = state.barrelTwistInches,
            velocityValue = toggledVelocity.velocityValue,
            isVelocityMps = toggledVelocity.isVelocityMps
        )

        state.copy(
            isMetric = targetMetric,
            selectedDistanceUnit = newDistanceUnit,
            distanceValue = dist,
            zeroDistanceValue = zeroDist,
            selectedUnit = newUnit,
            isVelocityMps = toggledVelocity.isVelocityMps,
            velocityValue = toggledVelocity.velocityValue,
            stabilityFactor = stability.factor,
            stabilityClassification = stability.classification,
            distanceErrorResId = useCases.validateProfileInput.validateDistance(dist, newDistanceUnit).asStringRes(),
            zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(zeroDist, newDistanceUnit).asStringRes(),
            velocityErrorResId = if (toggledVelocity.conversionFailed) {
                state.velocityErrorResId
            } else {
                useCases.validateProfileInput.validateVelocity(
                    toggledVelocity.velocityValue,
                    toggledVelocity.isVelocityMps
                ).asStringRes()
            }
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

private fun normalizeDefaultHundredDistanceText(value: String): String =
    ProfileFormCalculator.normalizeDefaultHundredDistanceText(value)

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
