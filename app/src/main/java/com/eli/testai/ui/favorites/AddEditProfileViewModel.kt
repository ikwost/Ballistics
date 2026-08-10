package com.eli.testai.ui.favorites

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

@HiltViewModel
class AddEditProfileViewModel @Inject constructor(
    private val saveFavoriteProfileUseCase: SaveFavoriteProfileUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditProfileUiState())
    val uiState: StateFlow<AddEditProfileUiState> = _uiState.asStateFlow()

    private val _saveSuccessEvent = MutableSharedFlow<Unit>()
    val saveSuccessEvent: SharedFlow<Unit> = _saveSuccessEvent.asSharedFlow()

    private var isInitialized = false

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
            RiserPreset.PRESETS.find { kotlin.math.abs(it.heightInches - entity.riserHeightInches) < 0.01f }
        } ?: RiserPreset.PRESETS.first()

        val bulletGrain = editingProfile?.bulletGrain ?: activeCalibration?.metadata?.bulletGrain ?: ""
        val velocityValue = editingProfile?.velocityFps ?: activeCalibration?.metadata?.velocityFps ?: ""
        val ballisticCoefficient = editingProfile?.ballisticCoefficient?.toString() ?: "0.243"
        val distanceValue = editingProfile?.distanceYards?.toInt()?.toString()
            ?: activeCalibration?.distanceValue?.toInt()?.toString() ?: "100"
        val selectedDistanceUnit = activeCalibration?.distanceUnit ?: DistanceUnit.YARDS
        val zeroDistanceValue = editingProfile?.zeroDistanceYards?.toInt()?.toString()
            ?: activeCalibration?.zeroDistanceValue?.toInt()?.toString() ?: "100"
        val selectedUnit = MeasurementUnit.entries.find { it.name == editingProfile?.unitSymbol }
            ?: activeCalibration?.unit
            ?: MeasurementUnit.INCHES
        val notes = editingProfile?.notes ?: activeCalibration?.metadata?.weatherNotes ?: ""
        val selectedImageUri = editingProfile?.imageUri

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
                ballisticCoefficient = ballisticCoefficient,
                distanceValue = distanceValue,
                selectedDistanceUnit = selectedDistanceUnit,
                zeroDistanceValue = zeroDistanceValue,
                selectedUnit = selectedUnit,
                notes = notes,
                selectedImageUri = selectedImageUri,
                isModified = false
            )
        }
    }

    fun onTitleChanged(newTitle: String) {
        _uiState.update {
            it.copy(
                profileTitle = newTitle,
                nameErrorResId = null,
                isModified = true
            )
        }
    }

    fun onGunTypeSelected(preset: GunTypePreset) {
        _uiState.update { currentState ->
            val updatedCaliber = if (currentState.selectedCaliber == CaliberPreset.default()) preset.defaultCaliber else currentState.selectedCaliber
            val updatedTurret = if (currentState.selectedTurret == TurretIncrement.MOA_QUARTER) preset.defaultTurret else currentState.selectedTurret
            currentState.copy(
                selectedGunType = preset,
                selectedCaliber = updatedCaliber,
                selectedTurret = updatedTurret,
                showGunTypePicker = false,
                isModified = true
            )
        }
    }

    fun onCaliberSelected(caliber: CaliberPreset) {
        _uiState.update {
            it.copy(
                selectedCaliber = caliber,
                showCaliberPicker = false,
                isModified = true
            )
        }
    }

    fun onTurretSelected(turret: TurretIncrement) {
        _uiState.update {
            it.copy(
                selectedTurret = turret,
                showTurretPicker = false,
                isModified = true
            )
        }
    }

    fun onRiserSelected(riser: RiserPreset) {
        _uiState.update {
            it.copy(
                selectedRiser = riser,
                showRiserPicker = false,
                isModified = true
            )
        }
    }

    fun onAmmoPresetSelected(preset: AmmoTrajectoryPreset) {
        _uiState.update { currentState ->
            val newVelocity = if (currentState.isVelocityMps) {
                preset.defaultMuzzleVelocityMps.toInt().toString()
            } else {
                preset.defaultMuzzleVelocityFps.toInt().toString()
            }
            currentState.copy(
                selectedAmmoPreset = preset,
                selectedCaliber = preset.defaultCaliber,
                velocityValue = newVelocity,
                ballisticCoefficient = preset.defaultBCG1.toString(),
                showAmmoPicker = false,
                isModified = true
            )
        }
    }

    fun onGrainChanged(grain: String) {
        _uiState.update { it.copy(bulletGrain = grain, isModified = true) }
    }

    fun onBcChanged(bc: String) {
        _uiState.update { it.copy(ballisticCoefficient = bc, isModified = true) }
    }

    fun onVelocityChanged(velocity: String) {
        _uiState.update { it.copy(velocityValue = velocity, isModified = true) }
    }

    fun onVelocityUnitToggled(toMps: Boolean) {
        _uiState.update { currentState ->
            if (currentState.isVelocityMps == toMps) return@update currentState

            val velNum = currentState.velocityValue.toFloatOrNull()
            val convertedVel = if (velNum != null) {
                if (toMps) {
                    (velNum / 3.28084f).toInt().toString()
                } else {
                    (velNum * 3.28084f).toInt().toString()
                }
            } else {
                currentState.velocityValue
            }

            currentState.copy(
                isVelocityMps = toMps,
                velocityValue = convertedVel,
                isModified = true
            )
        }
    }

    fun onDistanceChanged(distance: String) {
        _uiState.update { it.copy(distanceValue = distance, isModified = true) }
    }

    fun onZeroDistanceChanged(zeroDistance: String) {
        _uiState.update { it.copy(zeroDistanceValue = zeroDistance, isModified = true) }
    }

    fun onDistanceUnitChanged(unit: DistanceUnit) {
        _uiState.update { it.copy(selectedDistanceUnit = unit, isModified = true) }
    }

    fun onUnitChanged(unit: MeasurementUnit) {
        _uiState.update { it.copy(selectedUnit = unit, isModified = true) }
    }

    fun onNotesChanged(notes: String) {
        _uiState.update { it.copy(notes = notes, isModified = true) }
    }

    fun onImageUriSelected(uri: String) {
        val oldUri = _uiState.value.selectedImageUri
        cleanUpTempFile(oldUri)
        _uiState.update {
            it.copy(
                selectedImageUri = uri,
                showImagePickerSheet = false,
                isModified = true
            )
        }
    }

    fun onRemoveImage() {
        val oldUri = _uiState.value.selectedImageUri
        cleanUpTempFile(oldUri)
        _uiState.update {
            it.copy(
                selectedImageUri = null,
                showImagePickerSheet = false,
                isModified = true
            )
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
            val dist = currentState.distanceValue.toFloatOrNull() ?: 100f
            val zeroDist = currentState.zeroDistanceValue.toFloatOrNull() ?: dist
            val bc = currentState.ballisticCoefficient.toFloatOrNull() ?: 0.243f

            val rawVel = currentState.velocityValue.toFloatOrNull() ?: 0f
            val finalVelocityFps = if (currentState.isVelocityMps && rawVel > 0f) {
                (rawVel * 3.28084f).toInt().toString()
            } else {
                currentState.velocityValue
            }

            val input = ProfileInput(
                id = currentState.id,
                title = currentState.profileTitle,
                distanceYards = dist,
                caliberName = currentState.selectedCaliber.displayName,
                unitSymbol = currentState.selectedUnit.name,
                turretIncrementName = currentState.selectedTurret.name,
                rifleName = currentState.profileTitle,
                bulletGrain = currentState.bulletGrain,
                velocityFps = finalVelocityFps,
                gunTypeName = currentState.selectedGunType.name,
                riserHeightInches = currentState.selectedRiser.heightInches,
                zeroDistanceYards = zeroDist,
                ballisticCoefficient = bc,
                notes = currentState.notes,
                imageUri = currentState.selectedImageUri
            )

            val saveResult = saveFavoriteProfileUseCase(input)

            when (saveResult) {
                is Result.Success -> {
                    _uiState.update { it.copy(nameErrorResId = null, isModified = false) }
                    _saveSuccessEvent.emit(Unit)
                }
                is Result.Error -> {
                    _uiState.update { it.copy(nameErrorResId = saveResult.error.messageResId) }
                }
            }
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
