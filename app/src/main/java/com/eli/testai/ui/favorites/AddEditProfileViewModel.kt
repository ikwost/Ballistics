package com.eli.testai.ui.favorites

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.R
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.usecase.SaveFavoriteProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

@HiltViewModel
class AddEditProfileViewModel @Inject constructor(
    private val saveFavoriteProfileUseCase: SaveFavoriteProfileUseCase
) : ViewModel() {

    private data class FormSnapshot(
        val title: String,
        val gunType: GunTypePreset,
        val caliber: CaliberPreset,
        val turret: TurretIncrement,
        val riser: RiserPreset,
        val ammoPreset: AmmoTrajectoryPreset?,
        val grain: String,
        val bc: String,
        val velocity: String,
        val isMps: Boolean,
        val isMetric: Boolean,
        val distance: String,
        val distanceUnit: DistanceUnit,
        val zeroDistance: String,
        val unit: MeasurementUnit,
        val notes: String,
        val imageUri: String?
    )

    private val _uiState = MutableStateFlow(AddEditProfileUiState())
    val uiState: StateFlow<AddEditProfileUiState> = _uiState.asStateFlow()

    private val _saveSuccessEvent = MutableSharedFlow<Unit>()
    val saveSuccessEvent: SharedFlow<Unit> = _saveSuccessEvent.asSharedFlow()

    private var initialSnapshot: FormSnapshot? = null
    private var isInitialized = false
    private val pendingImageDeletions = mutableListOf<String>()

    fun initWithProfile(
        editingProfile: ShootingProfile?,
        activeCalibration: TargetCalibration?
    ) {
        if (isInitialized) return
        isInitialized = true

        val isEditing = editingProfile != null
        val profileTitle = editingProfile?.title ?: activeCalibration?.metadata?.rifleName ?: ""

        val selectedGunType = editingProfile?.let { entity ->
            GunTypePreset.entries.find { it.name == entity.gunTypeName }
        } ?: activeCalibration?.gunType ?: GunTypePreset.default()

        val selectedCaliber = CaliberPreset.entries.find { it.displayName == editingProfile?.caliberName }
            ?: activeCalibration?.caliber
            ?: selectedGunType.defaultCaliber

        val selectedTurret = editingProfile?.let { TurretIncrement.fromString(it.turretIncrementName) }
            ?: activeCalibration?.turretIncrement
            ?: selectedGunType.defaultTurret

        val selectedRiser = editingProfile?.let { entity ->
            RiserPreset.PRESETS.find { abs(it.heightInches - entity.riserHeightInches) < 0.01f }
        } ?: RiserPreset.PRESETS.first()

        val isDefaultMetric = java.util.Locale.getDefault().country != "US"
        val isMetric = editingProfile?.let { it.unitSymbol == "cm" || it.unitSymbol == "CENTIMETERS" }
            ?: activeCalibration?.let { it.unit == MeasurementUnit.CENTIMETERS }
            ?: isDefaultMetric

        val bulletGrain = editingProfile?.bulletGrain ?: activeCalibration?.metadata?.bulletGrain ?: ""
        val velocityValue = editingProfile?.velocityFps ?: activeCalibration?.metadata?.velocityFps ?: "3000"
        val ballisticCoefficient = editingProfile?.ballisticCoefficient?.toString() ?: "0.243"
        val selectedDistanceUnit = if (isMetric) DistanceUnit.METERS else DistanceUnit.YARDS
        val rawDistanceYards = editingProfile?.distanceYards
            ?: activeCalibration?.distanceValue ?: 100f
        val rawZeroDistanceYards = editingProfile?.zeroDistanceYards
            ?: activeCalibration?.zeroDistanceValue ?: 100f

        val distanceValue = if (selectedDistanceUnit == DistanceUnit.METERS) {
            convertYardsToMetersString(rawDistanceYards)
        } else {
            formatWholeOrDecimal(rawDistanceYards)
        }

        val zeroDistanceValue = if (selectedDistanceUnit == DistanceUnit.METERS) {
            convertYardsToMetersString(rawZeroDistanceYards)
        } else {
            formatWholeOrDecimal(rawZeroDistanceYards)
        }

        val selectedUnit = if (isMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
        val notes = editingProfile?.notes ?: activeCalibration?.metadata?.weatherNotes ?: ""
        val selectedImageUri = editingProfile?.imageUri

        initialSnapshot = FormSnapshot(
            title = profileTitle,
            gunType = selectedGunType,
            caliber = selectedCaliber,
            turret = selectedTurret,
            riser = selectedRiser,
            ammoPreset = null,
            grain = bulletGrain,
            bc = ballisticCoefficient,
            velocity = velocityValue,
            isMps = isMetric,
            isMetric = isMetric,
            distance = distanceValue,
            distanceUnit = selectedDistanceUnit,
            zeroDistance = zeroDistanceValue,
            unit = selectedUnit,
            notes = notes,
            imageUri = selectedImageUri
        )

        val initialTitleError = validateTitle(profileTitle)
        val initialGrainError = validateGrain(bulletGrain)
        val initialBcError = validateBc(ballisticCoefficient)
        val initialVelError = validateVelocity(velocityValue, isMetric)
        val initialDistError = validateDistance(distanceValue, selectedDistanceUnit)
        val initialZeroDistError = validateZeroDistance(zeroDistanceValue, selectedDistanceUnit)
        val initialNotesError = validateNotes(notes)

        _uiState.update {
            it.copy(
                id = editingProfile?.id,
                isEditing = isEditing,
                profileTitle = profileTitle,
                selectedGunType = selectedGunType,
                selectedCaliber = selectedCaliber,
                selectedTurret = selectedTurret,
                selectedRiser = selectedRiser,
                bulletGrain = bulletGrain,
                velocityValue = velocityValue,
                isVelocityMps = isMetric,
                isMetric = isMetric,
                ballisticCoefficient = ballisticCoefficient,
                distanceValue = distanceValue,
                selectedDistanceUnit = selectedDistanceUnit,
                zeroDistanceValue = zeroDistanceValue,
                selectedUnit = selectedUnit,
                notes = notes,
                selectedImageUri = selectedImageUri,
                nameErrorResId = initialTitleError,
                grainErrorResId = initialGrainError,
                bcErrorResId = initialBcError,
                velocityErrorResId = initialVelError,
                distanceErrorResId = initialDistError,
                zeroDistanceErrorResId = initialZeroDistError,
                notesErrorResId = initialNotesError,
                isModified = false
            )
        }
    }

    fun onTitleChanged(newTitle: String) {
        val filtered = newTitle.take(50)
        _uiState.update { currentState ->
            val updated = currentState.copy(
                profileTitle = filtered,
                nameErrorResId = validateTitle(filtered)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onGunTypeSelected(preset: GunTypePreset) {
        _uiState.update { currentState ->
            val matchingAmmo = AmmoTrajectoryPreset.entries.find { it.defaultCaliber == preset.defaultCaliber }
            val newVelocity = matchingAmmo?.let {
                if (currentState.isVelocityMps) it.defaultMuzzleVelocityMps.roundToInt().toString()
                else it.defaultMuzzleVelocityFps.roundToInt().toString()
            } ?: currentState.velocityValue

            val newBc = matchingAmmo?.defaultBCG1?.toString() ?: currentState.ballisticCoefficient
            val newGrain = matchingAmmo?.defaultGrain?.toString() ?: currentState.bulletGrain

            val updated = currentState.copy(
                selectedGunType = preset,
                selectedCaliber = preset.defaultCaliber,
                selectedTurret = preset.defaultTurret,
                selectedAmmoPreset = matchingAmmo,
                velocityValue = newVelocity,
                ballisticCoefficient = newBc,
                bulletGrain = newGrain,
                showGunTypePicker = false,
                velocityErrorResId = validateVelocity(newVelocity, currentState.isVelocityMps),
                bcErrorResId = validateBc(newBc),
                grainErrorResId = validateGrain(newGrain)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onCaliberSelected(caliber: CaliberPreset) {
        _uiState.update { currentState ->
            val updated = currentState.copy(
                selectedCaliber = caliber,
                showCaliberPicker = false
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onTurretSelected(turret: TurretIncrement) {
        _uiState.update { currentState ->
            val updated = currentState.copy(
                selectedTurret = turret,
                showTurretPicker = false
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onRiserSelected(riser: RiserPreset) {
        _uiState.update { currentState ->
            val updated = currentState.copy(
                selectedRiser = riser,
                showRiserPicker = false
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onAmmoPresetSelected(preset: AmmoTrajectoryPreset) {
        _uiState.update { currentState ->
            val newVelocity = if (currentState.isVelocityMps) {
                preset.defaultMuzzleVelocityMps.roundToInt().toString()
            } else {
                preset.defaultMuzzleVelocityFps.roundToInt().toString()
            }
            val newGrain = preset.defaultGrain.toString()
            val newBc = preset.defaultBCG1.toString()

            val updated = currentState.copy(
                selectedAmmoPreset = preset,
                selectedCaliber = preset.defaultCaliber,
                bulletGrain = newGrain,
                velocityValue = newVelocity,
                ballisticCoefficient = newBc,
                showAmmoPicker = false,
                grainErrorResId = validateGrain(newGrain),
                velocityErrorResId = validateVelocity(newVelocity, currentState.isVelocityMps),
                bcErrorResId = validateBc(newBc)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onGrainChanged(grain: String) {
        val filtered = filterDecimal(grain, maxDecimals = 1)
        _uiState.update { currentState ->
            val updated = currentState.copy(
                bulletGrain = filtered,
                selectedAmmoPreset = null,
                grainErrorResId = validateGrain(filtered)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onBcChanged(bc: String) {
        val filtered = filterDecimal(bc, maxDecimals = 3)
        _uiState.update { currentState ->
            val updated = currentState.copy(
                ballisticCoefficient = filtered,
                selectedAmmoPreset = null,
                bcErrorResId = validateBc(filtered)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onVelocityChanged(velocity: String) {
        val filtered = velocity.filter { it.isDigit() }.take(5)
        _uiState.update { currentState ->
            val updated = currentState.copy(
                velocityValue = filtered,
                selectedAmmoPreset = null,
                velocityErrorResId = validateVelocity(filtered, currentState.isVelocityMps)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onVelocityUnitToggled(toMps: Boolean) {
        _uiState.update { currentState ->
            if (currentState.isVelocityMps == toMps) return@update currentState

            val velNum = currentState.velocityValue.toFloatOrNull()
            val convertedVel = if (velNum != null) {
                if (toMps) {
                    convertFpsToMpsString(velNum)
                } else {
                    convertMpsToFpsString(velNum)
                }
            } else {
                currentState.velocityValue
            }

            val updated = currentState.copy(
                isVelocityMps = toMps,
                velocityValue = convertedVel,
                velocityErrorResId = validateVelocity(convertedVel, toMps)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun toggleMetricSystem() {
        _uiState.update { currentState ->
            val targetMetric = !currentState.isMetric
            val newDistanceUnit = if (targetMetric) DistanceUnit.METERS else DistanceUnit.YARDS
            val newUnit = if (targetMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES

            val distNum = currentState.distanceValue.toDoubleOrNull()
            val zeroDistNum = currentState.zeroDistanceValue.toDoubleOrNull()
            val velNum = currentState.velocityValue.toDoubleOrNull()

            val newDist = if (distNum != null) {
                if (targetMetric) formatTwoDecimals(distNum * 0.9144) else formatTwoDecimals(distNum / 0.9144)
            } else currentState.distanceValue

            val newZeroDist = if (zeroDistNum != null) {
                if (targetMetric) formatTwoDecimals(zeroDistNum * 0.9144) else formatTwoDecimals(zeroDistNum / 0.9144)
            } else currentState.zeroDistanceValue

            val newVel = if (velNum != null) {
                if (targetMetric) formatTwoDecimals(velNum * 0.3048) else formatTwoDecimals(velNum / 0.3048)
            } else currentState.velocityValue

            val updated = currentState.copy(
                isMetric = targetMetric,
                selectedDistanceUnit = newDistanceUnit,
                selectedUnit = newUnit,
                isVelocityMps = targetMetric,
                distanceValue = newDist,
                zeroDistanceValue = newZeroDist,
                velocityValue = newVel,
                distanceErrorResId = validateDistance(newDist, newDistanceUnit),
                zeroDistanceErrorResId = validateZeroDistance(newZeroDist, newDistanceUnit),
                velocityErrorResId = validateVelocity(newVel, targetMetric)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    private fun formatTwoDecimals(value: Double): String {
        val rounded = round(value)
        return if (abs(value - rounded) < 0.005) {
            rounded.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", value)
        }
    }

    fun onDistanceChanged(distance: String) {
        val filtered = filterDecimal(distance, maxDecimals = 1)
        _uiState.update { currentState ->
            val updated = currentState.copy(
                distanceValue = filtered,
                distanceErrorResId = validateDistance(filtered, currentState.selectedDistanceUnit)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onZeroDistanceChanged(zeroDistance: String) {
        val filtered = filterDecimal(zeroDistance, maxDecimals = 1)
        _uiState.update { currentState ->
            val updated = currentState.copy(
                zeroDistanceValue = filtered,
                zeroDistanceErrorResId = validateZeroDistance(filtered, currentState.selectedDistanceUnit)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onDistanceUnitChanged(unit: DistanceUnit) {
        _uiState.update { currentState ->
            if (currentState.selectedDistanceUnit == unit) return@update currentState

            val distNum = currentState.distanceValue.toFloatOrNull()
            val zeroDistNum = currentState.zeroDistanceValue.toFloatOrNull()

            val newDist = if (distNum != null) {
                if (unit == DistanceUnit.METERS) {
                    convertYardsToMetersString(distNum)
                } else {
                    convertMetersToYardsString(distNum)
                }
            } else currentState.distanceValue

            val newZeroDist = if (zeroDistNum != null) {
                if (unit == DistanceUnit.METERS) {
                    convertYardsToMetersString(zeroDistNum)
                } else {
                    convertMetersToYardsString(zeroDistNum)
                }
            } else currentState.zeroDistanceValue

            val updated = currentState.copy(
                selectedDistanceUnit = unit,
                distanceValue = newDist,
                zeroDistanceValue = newZeroDist,
                distanceErrorResId = validateDistance(newDist, unit),
                zeroDistanceErrorResId = validateZeroDistance(newZeroDist, unit)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onUnitChanged(unit: MeasurementUnit) {
        _uiState.update { currentState ->
            val updated = currentState.copy(selectedUnit = unit)
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onNotesChanged(notes: String) {
        val filtered = notes.take(300)
        _uiState.update { currentState ->
            val updated = currentState.copy(
                notes = filtered,
                notesErrorResId = validateNotes(filtered)
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun showSectionInfo(section: ProfileSectionInfo) {
        _uiState.update { it.copy(activeSectionInfo = section) }
    }

    fun dismissSectionInfo() {
        _uiState.update { it.copy(activeSectionInfo = null) }
    }

    fun onImageUriSelected(uri: String) {
        val oldUri = _uiState.value.selectedImageUri
        if (oldUri != null && oldUri != uri) {
            pendingImageDeletions.add(oldUri)
        }
        _uiState.update { currentState ->
            val updated = currentState.copy(
                selectedImageUri = uri,
                showImagePickerSheet = false
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun onRemoveImage() {
        val oldUri = _uiState.value.selectedImageUri
        if (oldUri != null) {
            pendingImageDeletions.add(oldUri)
        }
        _uiState.update { currentState ->
            val updated = currentState.copy(
                selectedImageUri = null,
                showImagePickerSheet = false
            )
            updated.copy(isModified = checkIsModified(updated))
        }
    }

    fun setGunTypePickerVisible(visible: Boolean) {
        _uiState.update { it.copy(showGunTypePicker = visible) }
    }

    fun setCaliberPickerVisible(visible: Boolean) {
        _uiState.update { it.copy(showCaliberPicker = visible) }
    }

    fun setTurretPickerVisible(visible: Boolean) {
        _uiState.update { it.copy(showTurretPicker = visible) }
    }

    fun setRiserPickerVisible(visible: Boolean) {
        _uiState.update { it.copy(showRiserPicker = visible) }
    }

    fun setAmmoPickerVisible(visible: Boolean) {
        _uiState.update { it.copy(showAmmoPicker = visible) }
    }

    fun setImagePickerSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showImagePickerSheet = visible) }
    }

    fun setDiscardDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showDiscardDialog = visible) }
    }

    fun saveProfile() {
        viewModelScope.launch {
            val currentState = _uiState.value
            val rawDist = currentState.distanceValue.toFloatOrNull() ?: 100f
            val rawZeroDist = currentState.zeroDistanceValue.toFloatOrNull() ?: rawDist

            val finalDistanceYards = if (currentState.selectedDistanceUnit == DistanceUnit.METERS) {
                rawDist * 1.09361f
            } else {
                rawDist
            }

            val finalZeroDistanceYards = if (currentState.selectedDistanceUnit == DistanceUnit.METERS) {
                rawZeroDist * 1.09361f
            } else {
                rawZeroDist
            }

            val bc = currentState.ballisticCoefficient.toFloatOrNull() ?: 0.243f

            val rawVel = currentState.velocityValue.toFloatOrNull() ?: 0f
            val finalVelocityFps = if (currentState.isVelocityMps && rawVel > 0f) {
                (rawVel * 3.28084f).roundToInt().toString()
            } else {
                currentState.velocityValue
            }

            val input = ProfileInput(
                id = currentState.id,
                title = currentState.profileTitle,
                distanceYards = finalDistanceYards,
                caliberName = currentState.selectedCaliber.displayName,
                unitSymbol = currentState.selectedUnit.name,
                turretIncrementName = currentState.selectedTurret.name,
                rifleName = currentState.profileTitle,
                bulletGrain = currentState.bulletGrain,
                velocityFps = finalVelocityFps,
                gunTypeName = currentState.selectedGunType.name,
                riserHeightInches = currentState.selectedRiser.heightInches,
                zeroDistanceYards = finalZeroDistanceYards,
                ballisticCoefficient = bc,
                notes = currentState.notes,
                imageUri = currentState.selectedImageUri
            )

            val saveResult = saveFavoriteProfileUseCase(input)

            when (saveResult) {
                is Result.Success -> {
                    pendingImageDeletions.forEach { cleanUpTempFile(it) }
                    pendingImageDeletions.clear()
                    _uiState.update {
                        it.copy(
                            nameErrorResId = null,
                            velocityErrorResId = null,
                            bcErrorResId = null,
                            distanceErrorResId = null,
                            zeroDistanceErrorResId = null,
                            grainErrorResId = null,
                            isModified = false
                        )
                    }
                    _saveSuccessEvent.emit(Unit)
                }
                is Result.Error -> {
                    val err = saveResult.error
                    _uiState.update { state ->
                        when (err) {
                            is ProfileSaveError.EmptyTitle, is ProfileSaveError.DuplicateTitle -> {
                                state.copy(nameErrorResId = err.messageResId)
                            }
                            is ProfileSaveError.InvalidVelocity -> {
                                state.copy(velocityErrorResId = err.messageResId)
                            }
                            is ProfileSaveError.InvalidBallisticCoefficient -> {
                                state.copy(bcErrorResId = err.messageResId)
                            }
                            is ProfileSaveError.InvalidDistance -> {
                                state.copy(distanceErrorResId = err.messageResId)
                            }
                            is ProfileSaveError.InvalidZeroDistance -> {
                                state.copy(zeroDistanceErrorResId = err.messageResId)
                            }
                            is ProfileSaveError.InvalidGrain -> {
                                state.copy(grainErrorResId = err.messageResId)
                            }
                            is ProfileSaveError.DatabaseError -> {
                                state.copy(nameErrorResId = err.messageResId)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun checkIsModified(state: AddEditProfileUiState): Boolean {
        val snapshot = initialSnapshot ?: return state.profileTitle.isNotBlank() ||
                state.bulletGrain.isNotBlank() ||
                state.notes.isNotBlank() ||
                state.selectedImageUri != null
        return state.profileTitle != snapshot.title ||
                state.selectedGunType != snapshot.gunType ||
                state.selectedCaliber != snapshot.caliber ||
                state.selectedTurret != snapshot.turret ||
                state.selectedRiser != snapshot.riser ||
                state.bulletGrain != snapshot.grain ||
                state.ballisticCoefficient != snapshot.bc ||
                state.velocityValue != snapshot.velocity ||
                state.isVelocityMps != snapshot.isMps ||
                state.distanceValue != snapshot.distance ||
                state.selectedDistanceUnit != snapshot.distanceUnit ||
                state.zeroDistanceValue != snapshot.zeroDistance ||
                state.selectedUnit != snapshot.unit ||
                state.notes != snapshot.notes ||
                state.selectedImageUri != snapshot.imageUri
    }

    private fun validateTitle(title: String): Int? {
        return if (title.isBlank()) R.string.err_profile_name_empty else null
    }

    private fun validateGrain(grain: String): Int? {
        if (grain.isBlank()) return null
        val g = grain.toFloatOrNull()
        return if (g == null || g < 1f || g > 1000f) R.string.err_invalid_grain else null
    }

    private fun validateBc(bc: String): Int? {
        val b = bc.toFloatOrNull()
        return if (b == null || b < 0.001f || b > 1.500f) R.string.err_invalid_bc else null
    }

    private fun validateVelocity(velocity: String, isMps: Boolean): Int? {
        val v = velocity.toFloatOrNull()
        return if (isMps) {
            if (v == null || v < 30f || v > 1524f) R.string.err_invalid_velocity_mps else null
        } else {
            if (v == null || v < 100f || v > 5000f) R.string.err_invalid_velocity else null
        }
    }

    private fun validateDistance(distance: String, unit: DistanceUnit): Int? {
        val d = distance.toFloatOrNull()
        return if (unit == DistanceUnit.METERS) {
            if (d == null || d < 1f || d > 2743f) R.string.err_invalid_distance_meters else null
        } else {
            if (d == null || d < 1f || d > 3000f) R.string.err_invalid_distance else null
        }
    }

    private fun validateZeroDistance(zeroDistance: String, unit: DistanceUnit): Int? {
        val zd = zeroDistance.toFloatOrNull()
        return if (unit == DistanceUnit.METERS) {
            if (zd == null || zd < 1f || zd > 2743f) R.string.err_invalid_zero_distance_meters else null
        } else {
            if (zd == null || zd < 1f || zd > 3000f) R.string.err_invalid_zero_distance_yards else null
        }
    }

    private fun validateNotes(notes: String): Int? {
        return if (notes.length > 300) R.string.err_notes_too_long else null
    }

    private fun filterDecimal(input: String, maxDecimals: Int): String {
        val clean = input.filter { it.isDigit() || it == '.' }
        val firstDotIndex = clean.indexOf('.')
        if (firstDotIndex == -1) return clean.take(6)
        val intPart = clean.substring(0, firstDotIndex)
        val decPart = clean.substring(firstDotIndex + 1).replace(".", "").take(maxDecimals)
        return "$intPart.$decPart"
    }

    private fun formatWholeOrDecimal(value: Float): String {
        return if (abs(value - round(value)) < 0.05f) {
            round(value).toInt().toString()
        } else {
            "%.1f".format(value)
        }
    }

    private fun convertYardsToMetersString(yards: Float): String {
        val meters = yards * 0.9144f
        return if (abs(meters - round(meters)) < 0.05f) {
            round(meters).toInt().toString()
        } else {
            "%.1f".format(meters)
        }
    }

    private fun convertMetersToYardsString(meters: Float): String {
        val yards = meters / 0.9144f
        val roundedYards = round(yards)
        return if (abs(yards - roundedYards) < 0.05f) {
            roundedYards.toInt().toString()
        } else {
            "%.1f".format(yards)
        }
    }

    private fun convertFpsToMpsString(fps: Float): String {
        return (fps * 0.3048f).roundToInt().toString()
    }

    private fun convertMpsToFpsString(mps: Float): String {
        val fps = mps / 0.3048f
        val roundedFps = round(fps)
        val tensRounded = round(fps / 10f) * 10f
        return if (abs(fps - tensRounded) < 2.5f) {
            tensRounded.toInt().toString()
        } else {
            roundedFps.toInt().toString()
        }
    }

    private fun cleanUpTempFile(uriString: String?) {
        if (uriString == null) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file") {
                    val file = uri.path?.let { File(it) }
                    if (file != null && file.exists() && file.name.startsWith("profile_photo_")) {
                        file.delete()
                    }
                }
            } catch (_: Exception) {}
        }
    }
}
