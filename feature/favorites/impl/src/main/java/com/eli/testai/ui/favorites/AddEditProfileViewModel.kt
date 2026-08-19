package com.eli.testai.ui.favorites

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.data.util.TargetImageFileHelper
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.repository.TargetRepository
import com.eli.testai.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.testai.domain.usecase.validation.ValidateProfileInputUseCase
import com.eli.testai.domain.util.UnitConverterUtil
import com.eli.testai.ui.favorites.util.ProfileFormSnapshot
import com.eli.testai.ui.favorites.util.ProfileFormSnapshotMapper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Collections
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class AddEditProfileViewModel(
    private val saveFavoriteProfileUseCase: SaveFavoriteProfileUseCase,
    private val validateProfileInputUseCase: ValidateProfileInputUseCase,
    private val imageFileHelper: TargetImageFileHelper,
    private val repository: TargetRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditProfileUiState())
    val uiState: StateFlow<AddEditProfileUiState> = _uiState.asStateFlow()

    private var initialSnapshot: ProfileFormSnapshot? = null
    private var isInitialized = false
    private val pendingImageDeletions = Collections.synchronizedList(mutableListOf<String>())

    fun onAction(action: AddEditProfileUiAction) {
        when (action) {
            is AddEditProfileUiAction.InitWithProfile -> initWithProfile(action.profileId, action.activeCalibration)
            is AddEditProfileUiAction.TitleChanged -> onTitleChanged(action.title)
            is AddEditProfileUiAction.GunTypeSelected -> onGunTypeSelected(action.preset)
            is AddEditProfileUiAction.CaliberSelected -> onCaliberSelected(action.caliber)
            is AddEditProfileUiAction.TurretSelected -> onTurretSelected(action.turret)
            is AddEditProfileUiAction.RiserSelected -> onRiserSelected(action.riser)
            is AddEditProfileUiAction.AmmoPresetSelected -> onAmmoPresetSelected(action.preset)
            is AddEditProfileUiAction.GrainChanged -> onGrainChanged(action.grain)
            is AddEditProfileUiAction.BcChanged -> onBcChanged(action.bc)
            is AddEditProfileUiAction.VelocityChanged -> onVelocityChanged(action.velocity)
            is AddEditProfileUiAction.VelocityUnitToggled -> onVelocityUnitToggled(action.toMps)
            is AddEditProfileUiAction.ToggleMetricSystem -> toggleMetricSystem()
            is AddEditProfileUiAction.DistanceChanged -> onDistanceChanged(action.distance)
            is AddEditProfileUiAction.ZeroDistanceChanged -> onZeroDistanceChanged(action.zeroDistance)
            is AddEditProfileUiAction.DistanceUnitChanged -> onDistanceUnitChanged(action.unit)
            is AddEditProfileUiAction.UnitChanged -> onUnitChanged(action.unit)
            is AddEditProfileUiAction.NotesChanged -> onNotesChanged(action.notes)
            is AddEditProfileUiAction.ImageUriSelected -> onImageUriSelected(action.uri)
            is AddEditProfileUiAction.RemoveImage -> onRemoveImage()
            is AddEditProfileUiAction.SetGunTypePickerVisible -> setGunTypePickerVisible(action.visible)
            is AddEditProfileUiAction.SetCaliberPickerVisible -> setCaliberPickerVisible(action.visible)
            is AddEditProfileUiAction.SetTurretPickerVisible -> setTurretPickerVisible(action.visible)
            is AddEditProfileUiAction.SetRiserPickerVisible -> setRiserPickerVisible(action.visible)
            is AddEditProfileUiAction.SetAmmoPickerVisible -> setAmmoPickerVisible(action.visible)
            is AddEditProfileUiAction.SetImagePickerSheetVisible -> setImagePickerSheetVisible(action.visible)
            is AddEditProfileUiAction.SetDiscardDialogVisible -> setDiscardDialogVisible(action.visible)
            is AddEditProfileUiAction.ShowSectionInfo -> showSectionInfo(action.section)
            is AddEditProfileUiAction.DismissSectionInfo -> dismissSectionInfo()
            is AddEditProfileUiAction.SaveProfile -> saveProfile()
            is AddEditProfileUiAction.SaveSuccessConsumed -> {
                _uiState.update { it.copy(saveSuccess = false) }
            }
        }
    }

    fun initWithProfile(
        profileId: String?,
        activeCalibration: TargetCalibration?
    ) {
        if (isInitialized) return
        isInitialized = true

        viewModelScope.launch {
            try {
                val editingProfile = profileId?.let { id ->
                    repository.getShootingProfiles().first().find { it.id == id }
                }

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

                val isDefaultMetric = Locale.getDefault().country != "US"
                val isMetric = editingProfile?.let { it.unitSymbol == "cm" || it.unitSymbol == MeasurementUnit.CENTIMETERS.name }
                    ?: activeCalibration?.let { it.unit == MeasurementUnit.CENTIMETERS }
                    ?: isDefaultMetric

                val bulletGrain = editingProfile?.bulletGrain ?: activeCalibration?.metadata?.bulletGrain ?: ""
                val velocityValue = editingProfile?.velocityFps ?: activeCalibration?.metadata?.velocityFps ?: "3000"
                val ballisticCoefficient = editingProfile?.ballisticCoefficient?.toString() ?: "0.243"
                val selectedDistanceUnit = if (isMetric) DistanceUnit.METERS else DistanceUnit.YARDS
                val rawDistanceYards = editingProfile?.distanceYards ?: activeCalibration?.distanceValue ?: 100f
                val rawZeroDistanceYards = editingProfile?.zeroDistanceYards ?: activeCalibration?.zeroDistanceValue ?: 100f

                val distanceValue = UnitConverterUtil.formatDistanceValue(rawDistanceYards, selectedDistanceUnit)
                val zeroDistanceValue = UnitConverterUtil.formatDistanceValue(rawZeroDistanceYards, selectedDistanceUnit)
                val selectedUnit = if (isMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
                val notes = editingProfile?.notes ?: activeCalibration?.metadata?.weatherNotes ?: ""
                val selectedImageUri = editingProfile?.imageUri

                val initialState = AddEditProfileUiState(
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
                    nameErrorResId = validateProfileInputUseCase.validateTitle(profileTitle),
                    grainErrorResId = if (bulletGrain.isBlank()) null else validateProfileInputUseCase.validateGrain(bulletGrain),
                    bcErrorResId = validateProfileInputUseCase.validateBc(ballisticCoefficient),
                    velocityErrorResId = validateProfileInputUseCase.validateVelocity(velocityValue, isMetric),
                    distanceErrorResId = validateProfileInputUseCase.validateDistance(distanceValue, selectedDistanceUnit),
                    zeroDistanceErrorResId = validateProfileInputUseCase.validateZeroDistance(zeroDistanceValue, selectedDistanceUnit),
                    notesErrorResId = validateProfileInputUseCase.validateNotes(notes),
                    isModified = false
                )

                initialSnapshot = ProfileFormSnapshotMapper.fromState(initialState)
                _uiState.update { initialState }
            } catch (e: Exception) {
                // Fallback state on error
                val fallbackState = AddEditProfileUiState()
                initialSnapshot = ProfileFormSnapshotMapper.fromState(fallbackState)
                _uiState.update { fallbackState }
            }
        }
    }

    private inline fun updateFormState(crossinline block: (AddEditProfileUiState) -> AddEditProfileUiState) {
        _uiState.update { currentState ->
            val updated = block(currentState)
            updated.copy(isModified = ProfileFormSnapshotMapper.isModified(initialSnapshot, updated))
        }
    }

    fun onTitleChanged(newTitle: String) {
        val filtered = newTitle.take(50)
        updateFormState { state ->
            state.copy(
                profileTitle = filtered,
                nameErrorResId = validateProfileInputUseCase.validateTitle(filtered)
            )
        }
    }

    fun onGunTypeSelected(preset: GunTypePreset) {
        updateFormState { state ->
            val matchingAmmo = AmmoTrajectoryPreset.entries.find { it.defaultCaliber == preset.defaultCaliber }
            val newVelocity = matchingAmmo?.let {
                if (state.isVelocityMps) it.defaultMuzzleVelocityMps.roundToInt().toString()
                else it.defaultMuzzleVelocityFps.roundToInt().toString()
            } ?: state.velocityValue

            val newBc = matchingAmmo?.defaultBCG1?.toString() ?: state.ballisticCoefficient
            val newGrain = matchingAmmo?.defaultGrain?.toString() ?: state.bulletGrain

            state.copy(
                selectedGunType = preset,
                selectedCaliber = preset.defaultCaliber,
                selectedTurret = preset.defaultTurret,
                selectedAmmoPreset = matchingAmmo,
                velocityValue = newVelocity,
                ballisticCoefficient = newBc,
                bulletGrain = newGrain,
                showGunTypePicker = false,
                velocityErrorResId = validateProfileInputUseCase.validateVelocity(newVelocity, state.isVelocityMps),
                bcErrorResId = validateProfileInputUseCase.validateBc(newBc),
                grainErrorResId = validateProfileInputUseCase.validateGrain(newGrain)
            )
        }
    }

    fun onCaliberSelected(caliber: CaliberPreset) {
        updateFormState { it.copy(selectedCaliber = caliber, showCaliberPicker = false) }
    }

    fun onTurretSelected(turret: TurretIncrement) {
        updateFormState { it.copy(selectedTurret = turret, showTurretPicker = false) }
    }

    fun onRiserSelected(riser: RiserPreset) {
        updateFormState { it.copy(selectedRiser = riser, showRiserPicker = false) }
    }

    fun onAmmoPresetSelected(preset: AmmoTrajectoryPreset) {
        updateFormState { state ->
            val newVelocity = if (state.isVelocityMps) {
                preset.defaultMuzzleVelocityMps.roundToInt().toString()
            } else {
                preset.defaultMuzzleVelocityFps.roundToInt().toString()
            }
            val newGrain = preset.defaultGrain.toString()
            val newBc = preset.defaultBCG1.toString()

            state.copy(
                selectedAmmoPreset = preset,
                selectedCaliber = preset.defaultCaliber,
                bulletGrain = newGrain,
                velocityValue = newVelocity,
                ballisticCoefficient = newBc,
                showAmmoPicker = false,
                grainErrorResId = validateProfileInputUseCase.validateGrain(newGrain),
                velocityErrorResId = validateProfileInputUseCase.validateVelocity(newVelocity, state.isVelocityMps),
                bcErrorResId = validateProfileInputUseCase.validateBc(newBc)
            )
        }
    }

    fun onGrainChanged(grain: String) {
        val filtered = UnitConverterUtil.filterDecimal(grain, maxDecimals = 1)
        updateFormState { state ->
            state.copy(
                bulletGrain = filtered,
                selectedAmmoPreset = null,
                grainErrorResId = validateProfileInputUseCase.validateGrain(filtered)
            )
        }
    }

    fun onBcChanged(bc: String) {
        val filtered = UnitConverterUtil.filterDecimal(bc, maxDecimals = 3)
        updateFormState { state ->
            state.copy(
                ballisticCoefficient = filtered,
                selectedAmmoPreset = null,
                bcErrorResId = validateProfileInputUseCase.validateBc(filtered)
            )
        }
    }

    fun onVelocityChanged(velocity: String) {
        val filtered = velocity.filter { it.isDigit() }.take(5)
        updateFormState { state ->
            state.copy(
                velocityValue = filtered,
                selectedAmmoPreset = null,
                velocityErrorResId = validateProfileInputUseCase.validateVelocity(filtered, state.isVelocityMps)
            )
        }
    }

    fun onVelocityUnitToggled(toMps: Boolean) {
        updateFormState { state ->
            if (state.isVelocityMps == toMps) return@updateFormState state
            val convertedVel = if (toMps) {
                UnitConverterUtil.fpsToMpsString(state.velocityValue)
            } else {
                UnitConverterUtil.mpsToFpsString(state.velocityValue)
            }
            state.copy(
                isVelocityMps = toMps,
                velocityValue = convertedVel.ifEmpty { state.velocityValue },
                velocityErrorResId = validateProfileInputUseCase.validateVelocity(convertedVel, toMps)
            )
        }
    }

    fun toggleMetricSystem() {
        updateFormState { state ->
            val targetMetric = !state.isMetric
            val newDistanceUnit = if (targetMetric) DistanceUnit.METERS else DistanceUnit.YARDS
            val newUnit = if (targetMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES

            val distNum = state.distanceValue.toFloatOrNull()
            val zeroDistNum = state.zeroDistanceValue.toFloatOrNull()

            val newDist = if (distNum != null) UnitConverterUtil.formatDistanceValue(distNum, newDistanceUnit) else state.distanceValue
            val newZeroDist = if (zeroDistNum != null) UnitConverterUtil.formatDistanceValue(zeroDistNum, newDistanceUnit) else state.zeroDistanceValue
            val newVel = if (targetMetric) UnitConverterUtil.fpsToMpsString(state.velocityValue) else UnitConverterUtil.mpsToFpsString(state.velocityValue)

            state.copy(
                isMetric = targetMetric,
                selectedDistanceUnit = newDistanceUnit,
                selectedUnit = newUnit,
                isVelocityMps = targetMetric,
                distanceValue = newDist.ifEmpty { state.distanceValue },
                zeroDistanceValue = newZeroDist.ifEmpty { state.zeroDistanceValue },
                velocityValue = newVel.ifEmpty { state.velocityValue },
                distanceErrorResId = validateProfileInputUseCase.validateDistance(newDist, newDistanceUnit),
                zeroDistanceErrorResId = validateProfileInputUseCase.validateZeroDistance(newZeroDist, newDistanceUnit),
                velocityErrorResId = validateProfileInputUseCase.validateVelocity(newVel, targetMetric)
            )
        }
    }

    fun onDistanceChanged(distance: String) {
        val filtered = UnitConverterUtil.filterDecimal(distance, maxDecimals = 1)
        updateFormState { state ->
            state.copy(
                distanceValue = filtered,
                distanceErrorResId = validateProfileInputUseCase.validateDistance(filtered, state.selectedDistanceUnit)
            )
        }
    }

    fun onZeroDistanceChanged(zeroDistance: String) {
        val filtered = UnitConverterUtil.filterDecimal(zeroDistance, maxDecimals = 1)
        updateFormState { state ->
            state.copy(
                zeroDistanceValue = filtered,
                zeroDistanceErrorResId = validateProfileInputUseCase.validateZeroDistance(filtered, state.selectedDistanceUnit)
            )
        }
    }

    fun onDistanceUnitChanged(unit: DistanceUnit) {
        updateFormState { state ->
            if (state.selectedDistanceUnit == unit) return@updateFormState state
            val distNum = state.distanceValue.toFloatOrNull()
            val zeroDistNum = state.zeroDistanceValue.toFloatOrNull()

            val newDist = if (distNum != null) {
                if (unit == DistanceUnit.METERS) UnitConverterUtil.convertYardsToMetersString(distNum)
                else UnitConverterUtil.convertMetersToYardsString(distNum)
            } else state.distanceValue

            val newZeroDist = if (zeroDistNum != null) {
                if (unit == DistanceUnit.METERS) UnitConverterUtil.convertYardsToMetersString(zeroDistNum)
                else UnitConverterUtil.convertMetersToYardsString(zeroDistNum)
            } else state.zeroDistanceValue

            state.copy(
                selectedDistanceUnit = unit,
                distanceValue = newDist,
                zeroDistanceValue = newZeroDist,
                distanceErrorResId = validateProfileInputUseCase.validateDistance(newDist, unit),
                zeroDistanceErrorResId = validateProfileInputUseCase.validateZeroDistance(newZeroDist, unit)
            )
        }
    }

    fun onUnitChanged(unit: MeasurementUnit) {
        updateFormState { it.copy(selectedUnit = unit) }
    }

    fun onNotesChanged(notes: String) {
        val filtered = notes.take(300)
        updateFormState { state ->
            state.copy(
                notes = filtered,
                notesErrorResId = validateProfileInputUseCase.validateNotes(filtered)
            )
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
        updateFormState { state ->
            state.copy(selectedImageUri = uri, showImagePickerSheet = false)
        }
    }

    fun onRemoveImage() {
        val oldUri = _uiState.value.selectedImageUri
        if (oldUri != null) {
            pendingImageDeletions.add(oldUri)
        }
        updateFormState { state ->
            state.copy(selectedImageUri = null, showImagePickerSheet = false)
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
            try {
                val currentState = _uiState.value
                val finalDistanceYards = UnitConverterUtil.parseDistanceToYards(currentState.distanceValue, currentState.selectedDistanceUnit) ?: 100f
                val finalZeroDistanceYards = UnitConverterUtil.parseDistanceToYards(currentState.zeroDistanceValue, currentState.selectedDistanceUnit) ?: finalDistanceYards
                val bc = currentState.ballisticCoefficient.toFloatOrNull() ?: 0.243f

                val rawVel = currentState.velocityValue.toFloatOrNull() ?: 0f
                val finalVelocityFps = if (currentState.isVelocityMps && rawVel > 0f) {
                    UnitConverterUtil.mpsToFpsString(currentState.velocityValue)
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
                        val toDelete = synchronized(pendingImageDeletions) {
                            val list = pendingImageDeletions.toList()
                            pendingImageDeletions.clear()
                            list
                        }
                        toDelete.forEach { cleanUpTempFile(it) }
                        _uiState.update {
                            it.copy(
                                nameErrorResId = null,
                                velocityErrorResId = null,
                                bcErrorResId = null,
                                distanceErrorResId = null,
                                zeroDistanceErrorResId = null,
                                grainErrorResId = null,
                                isModified = false,
                                saveSuccess = true
                            )
                        }
                    }
                    is Result.Error -> {
                        val err = saveResult.error
                        _uiState.update { state ->
                            when (err) {
                                is ProfileSaveError.EmptyTitle, is ProfileSaveError.DuplicateTitle -> state.copy(nameErrorResId = err.messageResId)
                                is ProfileSaveError.InvalidVelocity -> state.copy(velocityErrorResId = err.messageResId)
                                is ProfileSaveError.InvalidBallisticCoefficient -> state.copy(bcErrorResId = err.messageResId)
                                is ProfileSaveError.InvalidDistance -> state.copy(distanceErrorResId = err.messageResId)
                                is ProfileSaveError.InvalidZeroDistance -> state.copy(zeroDistanceErrorResId = err.messageResId)
                                is ProfileSaveError.InvalidGrain -> state.copy(grainErrorResId = err.messageResId)
                                is ProfileSaveError.DatabaseError -> state.copy(nameErrorResId = err.messageResId)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(nameErrorResId = com.eli.testai.core.common.R.string.err_profile_save_failed)
                }
            }
        }
    }

    private fun cleanUpTempFile(uriString: String?) {
        if (uriString == null) return
        viewModelScope.launch(ioDispatcher) {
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
