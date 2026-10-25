package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor
import androidx.compose.runtime.Immutable
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.TurretIncrement
import kotlin.math.roundToInt

enum class ProfileSectionInfo {
    PROFILE_IDENTITY,
    OPTICS_MOUNTING,
    DISTANCE_RANGE,
    AMMUNITION_BALLISTICS,
    SNIPER_ZERO,
    NOTES
}

/**
 * Immutable State Holder representing complete UI state for Add/Edit Profile form.
 */
@Immutable
data class AddEditProfileUiState(
    val id: String? = null,
    val isEditing: Boolean = false,
    val profileTitle: String = "",
    val selectedGunType: GunTypePreset = GunTypePreset.default(),
    val selectedCaliber: CaliberPreset = CaliberPreset.default(),
    val selectedTurret: TurretIncrement = TurretIncrement.MOA_QUARTER,
    val selectedRiser: RiserPreset = RiserPreset.PRESETS.first(),
    val selectedAmmoPreset: AmmoTrajectoryPreset? = AmmoTrajectoryPreset.default(),
    val bulletGrain: String = AmmoTrajectoryPreset.default().defaultGrain.toString(),
    val ballisticCoefficient: String = AmmoTrajectoryPreset.default().defaultBCG1.toString(),
    val velocityValue: String = AmmoTrajectoryPreset.default().defaultMuzzleVelocityFps.roundToInt().toString(),
    val isVelocityMps: Boolean = false,
    val isMetric: Boolean = false,
    val distanceValue: String = "100",
    val selectedDistanceUnit: DistanceUnit = DistanceUnit.YARDS,
    val zeroDistanceValue: String = "100",
    val selectedUnit: MeasurementUnit = MeasurementUnit.INCHES,
    val notes: String = "",
    val selectedImageUri: String? = null,

    // Two-Level Zeroing Parameters (Level 2: Sniper Precision)
    val zeroingLevel: com.eli.ballisticspec.core.model.ZeroingLevel = com.eli.ballisticspec.core.model.ZeroingLevel.SIMPLE,
    val zeroTemperatureCelsius: String = "15.0",
    val zeroPressureHpa: String = "1013.25",
    val zeroRelativeHumidityPercent: String = "50",
    val zeroPowderTempCelsius: String = "15.0",
    val zeroLookAngleDegrees: String = "0.0",
    val zeroAzimuthDegrees: String = "0.0",
    val zeroLatitudeDegrees: String = "0.0",
    val zeroCrosswindMps: String = "0.0",
    val zeroOffsetElevationCm: String = "0.0",
    val zeroOffsetWindageCm: String = "0.0",

    // Advanced Rifle Platform & Ammunition Dynamics
    val mvTempTable: List<com.eli.ballisticspec.core.model.MvTempNode> = emptyList(),
    val isMvTempTableEnabled: Boolean = false,
    val twistDirection: com.eli.ballisticspec.core.model.TwistDirection = com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND,
    val barrelTwistInches: String = "8.0",
    val bulletLengthInches: String = "0.85",
    val zeroHeightInches: String = "0.0",
    val zeroHeightDirection: com.eli.ballisticspec.core.model.VerticalDirection = com.eli.ballisticspec.core.model.VerticalDirection.UP,
    val zeroOffsetInches: String = "0.0",
    val zeroOffsetDirection: com.eli.ballisticspec.core.model.HorizontalDirection = com.eli.ballisticspec.core.model.HorizontalDirection.RIGHT,
    val ssfElevation: String = "1.0000",
    val ssfWindage: String = "1.0000",
    val stabilityFactor: Float? = null,
    val stabilityClassification: com.eli.ballisticspec.core.model.StabilityClassification? = null,

    val nameErrorResId: Int? = null,
    val velocityErrorResId: Int? = null,
    val bcErrorResId: Int? = null,
    val distanceErrorResId: Int? = null,
    val zeroDistanceErrorResId: Int? = null,
    val grainErrorResId: Int? = null,
    val notesErrorResId: Int? = null,
    val zeroTemperatureErrorResId: Int? = null,
    val zeroPressureErrorResId: Int? = null,
    val zeroHumidityErrorResId: Int? = null,
    val zeroPowderTempErrorResId: Int? = null,
    val zeroLookAngleErrorResId: Int? = null,
    val zeroAzimuthErrorResId: Int? = null,
    val zeroCrosswindErrorResId: Int? = null,
    val zeroOffsetElevationErrorResId: Int? = null,
    val zeroOffsetWindageErrorResId: Int? = null,
    val barrelTwistErrorResId: Int? = null,
    val bulletLengthErrorResId: Int? = null,
    val ssfElevationErrorResId: Int? = null,
    val ssfWindageErrorResId: Int? = null,
    val zeroHeightErrorResId: Int? = null,
    val zeroOffsetErrorResId: Int? = null,
    val isModified: Boolean = false,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,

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
        get() = !isSaving &&
                profileTitle.isNotBlank() &&
                (nameErrorResId == null || nameErrorResId == com.eli.ballisticspec.core.common.R.string.err_profile_save_failed) &&
                velocityErrorResId == null &&
                bcErrorResId == null &&
                distanceErrorResId == null &&
                zeroDistanceErrorResId == null &&
                grainErrorResId == null &&
                notesErrorResId == null &&
                zeroTemperatureErrorResId == null &&
                zeroPressureErrorResId == null &&
                zeroHumidityErrorResId == null &&
                zeroPowderTempErrorResId == null &&
                zeroLookAngleErrorResId == null &&
                zeroAzimuthErrorResId == null &&
                zeroCrosswindErrorResId == null &&
                zeroOffsetElevationErrorResId == null &&
                zeroOffsetWindageErrorResId == null &&
                barrelTwistErrorResId == null &&
                bulletLengthErrorResId == null &&
                ssfElevationErrorResId == null &&
                ssfWindageErrorResId == null &&
                zeroHeightErrorResId == null &&
                zeroOffsetErrorResId == null
}

/**
 * Sealed MVI User Actions for Add/Edit Profile Screen.
 */
sealed interface AddEditProfileUiAction {
    data class InitWithProfile(val profileId: String?) : AddEditProfileUiAction
    data class TitleChanged(val title: String) : AddEditProfileUiAction
    data class GunTypeSelected(val preset: GunTypePreset) : AddEditProfileUiAction
    data class CaliberSelected(val caliber: CaliberPreset) : AddEditProfileUiAction
    data class TurretSelected(val turret: TurretIncrement) : AddEditProfileUiAction
    data class RiserSelected(val riser: RiserPreset) : AddEditProfileUiAction
    data class AmmoPresetSelected(val preset: AmmoTrajectoryPreset) : AddEditProfileUiAction
    data class GrainChanged(val grain: String) : AddEditProfileUiAction
    data class BulletWeightTextChanged(val text: String, val unit: com.eli.ballisticspec.core.model.BulletWeightUnit, val generation: Long) : AddEditProfileUiAction
    data class BcChanged(val bc: String) : AddEditProfileUiAction
    data class VelocityChanged(val velocity: String) : AddEditProfileUiAction
    data class VelocityUnitToggled(val toMps: Boolean) : AddEditProfileUiAction
    data object ToggleMetricSystem : AddEditProfileUiAction
    data class DistanceChanged(val distance: String) : AddEditProfileUiAction
    data class ZeroDistanceChanged(val zeroDistance: String) : AddEditProfileUiAction
    data class DistanceUnitChanged(val unit: DistanceUnit) : AddEditProfileUiAction
    data class UnitChanged(val unit: MeasurementUnit) : AddEditProfileUiAction
    data class NotesChanged(val notes: String) : AddEditProfileUiAction

    data class BulletDimensionTextChanged(
        val field: com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor.Field,
        val text: String,
        val unit: com.eli.ballisticspec.core.model.BulletDimensionUnit,
        val generation: Long
    ) : AddEditProfileUiAction

    data class EnvironmentTextChanged(
        val field: ProfileEnvironmentUnitEditor.Field,
        val text: String,
        val unit: Enum<*>,
        val generation: Long
    ) : AddEditProfileUiAction

    // Zeroing Actions
    data class ZeroingLevelChanged(val level: com.eli.ballisticspec.core.model.ZeroingLevel) : AddEditProfileUiAction
    data class ZeroTempChanged(val temp: String) : AddEditProfileUiAction
    data class ZeroPressureChanged(val pressure: String) : AddEditProfileUiAction
    data class ZeroHumidityChanged(val humidity: String) : AddEditProfileUiAction
    data class ZeroPowderTempChanged(val powderTemp: String) : AddEditProfileUiAction
    data class ZeroLookAngleChanged(val angle: String) : AddEditProfileUiAction
    data class ZeroAzimuthChanged(val azimuth: String) : AddEditProfileUiAction
    data class ZeroCrosswindChanged(val crosswind: String) : AddEditProfileUiAction
    data class ZeroOffsetElevationChanged(val offset: String) : AddEditProfileUiAction
    data class ZeroOffsetWindageChanged(val offset: String) : AddEditProfileUiAction

    // Advanced Dynamics Actions
    data class ToggleMvTempTable(val enabled: Boolean) : AddEditProfileUiAction
    data class AddMvTempNode(val node: com.eli.ballisticspec.core.model.MvTempNode) : AddEditProfileUiAction
    data class RemoveMvTempNode(val index: Int) : AddEditProfileUiAction
    data class TwistDirectionSelected(val direction: com.eli.ballisticspec.core.model.TwistDirection) : AddEditProfileUiAction
    data class BarrelTwistChanged(val twist: String) : AddEditProfileUiAction
    data class BulletLengthChanged(val length: String) : AddEditProfileUiAction
    data class ZeroHeightChanged(val height: String) : AddEditProfileUiAction
    data class ZeroHeightDirectionChanged(val direction: com.eli.ballisticspec.core.model.VerticalDirection) : AddEditProfileUiAction
    data class ZeroOffsetChanged(val offset: String) : AddEditProfileUiAction
    data class ZeroOffsetDirectionChanged(val direction: com.eli.ballisticspec.core.model.HorizontalDirection) : AddEditProfileUiAction
    data class SsfElevationChanged(val ssf: String) : AddEditProfileUiAction
    data class SsfWindageChanged(val ssf: String) : AddEditProfileUiAction

    data class ImageUriSelected(val uri: String) : AddEditProfileUiAction
    data object RemoveImage : AddEditProfileUiAction

    data class SetGunTypePickerVisible(val visible: Boolean) : AddEditProfileUiAction
    data class SetCaliberPickerVisible(val visible: Boolean) : AddEditProfileUiAction
    data class SetTurretPickerVisible(val visible: Boolean) : AddEditProfileUiAction
    data class SetRiserPickerVisible(val visible: Boolean) : AddEditProfileUiAction
    data class SetAmmoPickerVisible(val visible: Boolean) : AddEditProfileUiAction
    data class SetImagePickerSheetVisible(val visible: Boolean) : AddEditProfileUiAction
    data class SetDiscardDialogVisible(val visible: Boolean) : AddEditProfileUiAction

    data class ShowSectionInfo(val section: ProfileSectionInfo) : AddEditProfileUiAction
    data object DismissSectionInfo : AddEditProfileUiAction

    data object SaveProfile : AddEditProfileUiAction
    data object SaveSuccessConsumed : AddEditProfileUiAction
    data object DiscardDraft : AddEditProfileUiAction
    data object ResetForm : AddEditProfileUiAction
}

