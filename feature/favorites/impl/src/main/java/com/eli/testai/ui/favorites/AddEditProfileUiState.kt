package com.eli.testai.ui.favorites

import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TurretIncrement

enum class ProfileSectionInfo {
    PROFILE_IDENTITY,
    OPTICS_MOUNTING,
    DISTANCE_RANGE,
    AMMUNITION_BALLISTICS,
    NOTES
}

/**
 * Immutable State Holder representing complete UI state for Add/Edit Profile form.
 */
data class AddEditProfileUiState(
    val id: String? = null,
    val isEditing: Boolean = false,
    val profileTitle: String = "",
    val selectedGunType: GunTypePreset = GunTypePreset.default(),
    val selectedCaliber: CaliberPreset = CaliberPreset.default(),
    val selectedTurret: TurretIncrement = TurretIncrement.MOA_QUARTER,
    val selectedRiser: RiserPreset = RiserPreset.PRESETS.first(),
    val selectedAmmoPreset: AmmoTrajectoryPreset? = null,
    val bulletGrain: String = "",
    val ballisticCoefficient: String = "0.243",
    val velocityValue: String = "3000",
    val isVelocityMps: Boolean = false,
    val isMetric: Boolean = false,
    val distanceValue: String = "100",
    val selectedDistanceUnit: DistanceUnit = DistanceUnit.YARDS,
    val zeroDistanceValue: String = "100",
    val selectedUnit: MeasurementUnit = MeasurementUnit.INCHES,
    val notes: String = "",
    val selectedImageUri: String? = null,

    val nameErrorResId: Int? = null,
    val velocityErrorResId: Int? = null,
    val bcErrorResId: Int? = null,
    val distanceErrorResId: Int? = null,
    val zeroDistanceErrorResId: Int? = null,
    val grainErrorResId: Int? = null,
    val notesErrorResId: Int? = null,
    val isModified: Boolean = false,

    val activeSectionInfo: ProfileSectionInfo? = null,

    // Modal Visibility States
    val showGunTypePicker: Boolean = false,
    val showCaliberPicker: Boolean = false,
    val showTurretPicker: Boolean = false,
    val showRiserPicker: Boolean = false,
    val showAmmoPicker: Boolean = false,
    val showImagePickerSheet: Boolean = false,
    val showDiscardDialog: Boolean = false
) {
    val totalSightHeightInches: Float
        get() = selectedGunType.baseSightHeightInches + selectedRiser.heightInches

    val isSaveEnabled: Boolean
        get() = profileTitle.isNotBlank() &&
                nameErrorResId == null &&
                velocityErrorResId == null &&
                bcErrorResId == null &&
                distanceErrorResId == null &&
                zeroDistanceErrorResId == null &&
                grainErrorResId == null &&
                notesErrorResId == null
}

