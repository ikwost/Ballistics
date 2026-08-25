package com.eli.testai.ui.favorites

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.model.AmmoTrajectoryPreset
import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.DistanceUnit
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.MeasurementUnitSystem
import com.eli.testai.core.model.ProfileInput
import com.eli.testai.core.model.ProfileSaveError
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.RiserPreset
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.core.model.defaultDistanceUnit
import com.eli.testai.core.model.defaultScaleUnit
import com.eli.testai.core.model.isMetric
import com.eli.testai.core.model.unitSystem
import com.eli.testai.core.model.velocityUnit
import com.eli.testai.domain.util.UnitConverterUtil
import com.eli.testai.ui.favorites.util.ProfileFormSnapshot
import com.eli.testai.ui.favorites.util.ProfileFormSnapshotMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Collections
import kotlin.math.abs
import kotlin.math.roundToInt

class AddEditProfileViewModel(
    private val useCases: AddEditProfileUseCases,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val uiState: StateFlow<AddEditProfileUiState>
        field = MutableStateFlow(AddEditProfileUiState())

    private var initialSnapshot: ProfileFormSnapshot? = null
    private var isInitialized = false
    private var currentLoadedProfileId: String? = null
    private val pendingImageDeletions = Collections.synchronizedList(mutableListOf<String>())

    fun onAction(action: AddEditProfileUiAction) {
        when (action) {
            is AddEditProfileUiAction.InitWithProfile -> initWithProfile(action.profileId)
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
                uiState.update { it.copy(saveSuccess = false) }
                resetForm()
            }
            is AddEditProfileUiAction.ResetForm -> resetForm()
        }
    }

    fun resetForm() {
        isInitialized = false
        currentLoadedProfileId = null
        initialSnapshot = null
        uiState.update { AddEditProfileUiState() }
    }

    fun initWithProfile(
        profileId: String?
    ) {
        if (isInitialized && currentLoadedProfileId == profileId && profileId != null) return
        isInitialized = true
        currentLoadedProfileId = profileId

        viewModelScope.launch {
            try {
                val editingProfile = profileId?.let { id ->
                    useCases.getProfileById(id)
                }
                val activeCalibration = if (editingProfile == null) {
                    useCases.observeActiveCalibration().value
                } else null

                val isEditing = editingProfile != null
                val profileTitle = editingProfile?.title ?: ""

                val selectedGunType = when {
                    editingProfile != null -> GunTypePreset.fromValue(editingProfile.gunTypeName)
                    activeCalibration != null -> activeCalibration.gunType
                    else -> GunTypePreset.default()
                }

                val selectedCaliber = when {
                    editingProfile != null -> CaliberPreset.fromValue(editingProfile.caliberName)
                    activeCalibration != null -> activeCalibration.caliber
                    else -> selectedGunType.defaultCaliber
                }

                val selectedTurret = when {
                    editingProfile != null -> TurretIncrement.fromString(editingProfile.turretIncrementName)
                    activeCalibration != null -> activeCalibration.turretIncrement
                    else -> selectedGunType.defaultTurret
                }

                val selectedRiser = when {
                    editingProfile != null -> {
                        RiserPreset.PRESETS.find { abs(it.heightInches - editingProfile.riserHeightInches) < 0.01f }
                            ?: RiserPreset(editingProfile.riserHeightInches)
                    }
                    activeCalibration != null -> {
                        RiserPreset.PRESETS.find { abs(it.heightInches - activeCalibration.riserHeightInches) < 0.01f }
                            ?: RiserPreset(activeCalibration.riserHeightInches)
                    }
                    else -> RiserPreset.PRESETS.first()
                }

                val userSettings = useCases.observeUserSettings().firstOrNull()
                val isMetric = when {
                    editingProfile != null -> editingProfile.unitSystem.isMetric
                    activeCalibration != null -> activeCalibration.distanceUnit == DistanceUnit.METERS ||
                        activeCalibration.unit == MeasurementUnit.CENTIMETERS
                    else -> userSettings?.unitSystem == MeasurementUnitSystem.METRIC
                }

                val selectedDistanceUnit = when {
                    editingProfile != null -> DistanceUnit.fromValue(editingProfile.distanceUnitName)
                    activeCalibration != null -> activeCalibration.distanceUnit
                    else -> userSettings?.distanceUnit ?: if (isMetric) DistanceUnit.METERS else DistanceUnit.YARDS
                }

                val selectedUnit = when {
                    editingProfile != null -> MeasurementUnit.fromValue(editingProfile.unitSymbol)
                    activeCalibration != null -> activeCalibration.unit
                    else -> userSettings?.scaleUnit ?: if (isMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
                }

                val isVelocityMps = when {
                    editingProfile != null -> editingProfile.velocityUnit == com.eli.testai.core.model.VelocityUnit.METERS_PER_SECOND
                    activeCalibration != null -> activeCalibration.velocityUnit == com.eli.testai.core.model.VelocityUnit.METERS_PER_SECOND
                    else -> userSettings?.velocityUnit == com.eli.testai.core.model.VelocityUnit.METERS_PER_SECOND || isMetric
                }

                val matchingAmmoPreset = AmmoTrajectoryPreset.entries.find { it.defaultCaliber == selectedCaliber }
                    ?: AmmoTrajectoryPreset.default()

                val rawVelocityFps = when {
                    editingProfile != null -> editingProfile.velocityFps.takeIf { it.isNotBlank() }
                    activeCalibration != null -> activeCalibration.metadata.velocityFps.takeIf { it.isNotBlank() }
                    else -> null
                }
                val rawGrain = when {
                    editingProfile != null -> editingProfile.bulletGrain.takeIf { it.isNotBlank() }
                    activeCalibration != null -> activeCalibration.metadata.bulletGrain.takeIf { it.isNotBlank() }
                    else -> null
                }

                val bulletGrain = rawGrain ?: matchingAmmoPreset.defaultGrain.toString()
                val rawBc = when {
                    editingProfile != null -> editingProfile.ballisticCoefficient.toString().takeIf { it.isNotBlank() }
                    activeCalibration != null && (activeCalibration.metadata.bulletGrain.isNotBlank() || activeCalibration.metadata.velocityFps.isNotBlank()) && activeCalibration.metadata.ballisticCoefficient > 0.01f -> activeCalibration.metadata.ballisticCoefficient.toString()
                    else -> null
                }
                val ballisticCoefficient = rawBc ?: matchingAmmoPreset.defaultBCG1.toString()

                val velocityValue = if (rawVelocityFps != null) {
                    if (isVelocityMps) UnitConverterUtil.fpsToMpsString(rawVelocityFps) else rawVelocityFps
                } else {
                    if (isVelocityMps) matchingAmmoPreset.defaultMuzzleVelocityMps.roundToInt().toString()
                    else matchingAmmoPreset.defaultMuzzleVelocityFps.roundToInt().toString()
                }

                val rawDistanceYards = when {
                    editingProfile != null -> editingProfile.distanceYards
                    activeCalibration != null -> activeCalibration.distanceYards
                    else -> 100f
                }
                val rawZeroDistanceYards = when {
                    editingProfile != null -> editingProfile.zeroDistanceYards
                    activeCalibration != null -> activeCalibration.zeroDistanceYards
                    else -> 100f
                }

                val distanceValue = UnitConverterUtil.formatDistanceValue(rawDistanceYards, selectedDistanceUnit)
                val zeroDistanceValue = UnitConverterUtil.formatDistanceValue(rawZeroDistanceYards, selectedDistanceUnit)
                val notes = editingProfile?.notes ?: activeCalibration?.metadata?.weatherNotes ?: ""
                val selectedImageUri = editingProfile?.imageUri

                val selectedAmmoPreset = if (isEditing) {
                    AmmoTrajectoryPreset.entries.find {
                        it.defaultCaliber == selectedCaliber &&
                        it.defaultGrain.toString() == bulletGrain &&
                        abs(it.defaultBCG1 - (ballisticCoefficient.toFloatOrNull() ?: 0f)) < 0.001f
                    }
                } else {
                    matchingAmmoPreset
                }

                val initialState = AddEditProfileUiState(
                    id = editingProfile?.id,
                    isEditing = isEditing,
                    profileTitle = profileTitle,
                    selectedGunType = selectedGunType,
                    selectedCaliber = selectedCaliber,
                    selectedTurret = selectedTurret,
                    selectedRiser = selectedRiser,
                    selectedAmmoPreset = selectedAmmoPreset,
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
                    nameErrorResId = if (profileTitle.isBlank()) null else useCases.validateProfileInput.validateTitle(profileTitle).asStringRes(),
                    grainErrorResId = if (bulletGrain.isBlank()) null else useCases.validateProfileInput.validateGrain(bulletGrain).asStringRes(),
                    bcErrorResId = useCases.validateProfileInput.validateBc(ballisticCoefficient).asStringRes(),
                    velocityErrorResId = useCases.validateProfileInput.validateVelocity(velocityValue, isMetric).asStringRes(),
                    distanceErrorResId = useCases.validateProfileInput.validateDistance(distanceValue, selectedDistanceUnit).asStringRes(),
                    zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(zeroDistanceValue, selectedDistanceUnit).asStringRes(),
                    notesErrorResId = useCases.validateProfileInput.validateNotes(notes).asStringRes(),
                    isModified = false
                )

                initialSnapshot = ProfileFormSnapshotMapper.fromState(initialState)
                uiState.update { initialState }
            } catch (e: Exception) {
                // Fallback state on error
                val fallbackState = AddEditProfileUiState()
                initialSnapshot = ProfileFormSnapshotMapper.fromState(fallbackState)
                uiState.update { fallbackState }
            }
        }
    }

    private inline fun updateFormState(crossinline block: (AddEditProfileUiState) -> AddEditProfileUiState) {
        uiState.update { currentState ->
            val updated = block(currentState)
            updated.copy(isModified = ProfileFormSnapshotMapper.isModified(initialSnapshot, updated))
        }
    }

    fun onTitleChanged(newTitle: String) {
        val filtered = newTitle.take(50)
        updateFormState { state ->
            state.copy(
                profileTitle = filtered,
                nameErrorResId = useCases.validateProfileInput.validateTitle(filtered).asStringRes()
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
                velocityErrorResId = useCases.validateProfileInput.validateVelocity(newVelocity, state.isVelocityMps).asStringRes(),
                bcErrorResId = useCases.validateProfileInput.validateBc(newBc).asStringRes(),
                grainErrorResId = useCases.validateProfileInput.validateGrain(newGrain).asStringRes()
            )
        }
    }

    fun onCaliberSelected(caliber: CaliberPreset) {
        updateFormState { state ->
            val matchingAmmo = AmmoTrajectoryPreset.entries.find { it.defaultCaliber == caliber }
            val newVelocity = matchingAmmo?.let {
                if (state.isVelocityMps) it.defaultMuzzleVelocityMps.roundToInt().toString()
                else it.defaultMuzzleVelocityFps.roundToInt().toString()
            } ?: state.velocityValue

            val newBc = matchingAmmo?.defaultBCG1?.toString() ?: state.ballisticCoefficient
            val newGrain = matchingAmmo?.defaultGrain?.toString() ?: state.bulletGrain

            state.copy(
                selectedCaliber = caliber,
                selectedAmmoPreset = matchingAmmo,
                velocityValue = newVelocity,
                ballisticCoefficient = newBc,
                bulletGrain = newGrain,
                showCaliberPicker = false,
                velocityErrorResId = useCases.validateProfileInput.validateVelocity(newVelocity, state.isVelocityMps).asStringRes(),
                bcErrorResId = useCases.validateProfileInput.validateBc(newBc).asStringRes(),
                grainErrorResId = useCases.validateProfileInput.validateGrain(newGrain).asStringRes()
            )
        }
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
                grainErrorResId = useCases.validateProfileInput.validateGrain(newGrain).asStringRes(),
                velocityErrorResId = useCases.validateProfileInput.validateVelocity(newVelocity, state.isVelocityMps).asStringRes(),
                bcErrorResId = useCases.validateProfileInput.validateBc(newBc).asStringRes()
            )
        }
    }

    fun onGrainChanged(grain: String) {
        val filtered = UnitConverterUtil.filterDecimal(grain, maxDecimals = 1)
        updateFormState { state ->
            state.copy(
                bulletGrain = filtered,
                selectedAmmoPreset = null,
                grainErrorResId = useCases.validateProfileInput.validateGrain(filtered).asStringRes()
            )
        }
    }

    fun onBcChanged(bc: String) {
        val filtered = UnitConverterUtil.filterDecimal(bc, maxDecimals = 3)
        updateFormState { state ->
            state.copy(
                ballisticCoefficient = filtered,
                selectedAmmoPreset = null,
                bcErrorResId = useCases.validateProfileInput.validateBc(filtered).asStringRes()
            )
        }
    }

    fun onVelocityChanged(velocity: String) {
        val filtered = velocity.filter { it.isDigit() }.take(5)
        updateFormState { state ->
            state.copy(
                velocityValue = filtered,
                selectedAmmoPreset = null,
                velocityErrorResId = useCases.validateProfileInput.validateVelocity(filtered, state.isVelocityMps).asStringRes()
            )
        }
    }

    fun onVelocityUnitToggled(toMps: Boolean) {
        updateFormState { state ->
            if (state.isVelocityMps == toMps) return@updateFormState state
            val converted = if (toMps) {
                UnitConverterUtil.fpsToMpsString(state.velocityValue)
            } else {
                UnitConverterUtil.mpsToFpsString(state.velocityValue)
            }
            state.copy(
                velocityValue = converted,
                isVelocityMps = toMps,
                velocityErrorResId = useCases.validateProfileInput.validateVelocity(converted, toMps).asStringRes()
            )
        }
    }

    fun toggleMetricSystem() {
        updateFormState { state ->
            val targetMetric = !state.isMetric
            val targetSys = if (targetMetric) MeasurementUnitSystem.METRIC else MeasurementUnitSystem.IMPERIAL
            val newDistanceUnit = targetSys.defaultDistanceUnit
            val newUnit = targetSys.defaultScaleUnit

            val dist = state.distanceValue
            val zeroDist = state.zeroDistanceValue

            val convertedVelocity = if (targetMetric) {
                UnitConverterUtil.fpsToMpsString(state.velocityValue)
            } else {
                UnitConverterUtil.mpsToFpsString(state.velocityValue)
            }

            state.copy(
                isMetric = targetMetric,
                selectedDistanceUnit = newDistanceUnit,
                distanceValue = dist,
                zeroDistanceValue = zeroDist,
                selectedUnit = newUnit,
                isVelocityMps = targetMetric,
                velocityValue = convertedVelocity,
                distanceErrorResId = useCases.validateProfileInput.validateDistance(dist, newDistanceUnit).asStringRes(),
                zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(zeroDist, newDistanceUnit).asStringRes(),
                velocityErrorResId = useCases.validateProfileInput.validateVelocity(convertedVelocity, targetMetric).asStringRes()
            )
        }
    }

    fun onDistanceChanged(distance: String) {
        val filtered = UnitConverterUtil.filterDecimal(distance, maxDecimals = 1)
        updateFormState { state ->
            state.copy(
                distanceValue = filtered,
                distanceErrorResId = useCases.validateProfileInput.validateDistance(filtered, state.selectedDistanceUnit).asStringRes()
            )
        }
    }

    fun onZeroDistanceChanged(zeroDistance: String) {
        val filtered = UnitConverterUtil.filterDecimal(zeroDistance, maxDecimals = 1)
        updateFormState { state ->
            state.copy(
                zeroDistanceValue = filtered,
                zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(filtered, state.selectedDistanceUnit).asStringRes()
            )
        }
    }

    fun onDistanceUnitChanged(unit: DistanceUnit) {
        updateFormState { state ->
            if (state.selectedDistanceUnit == unit) return@updateFormState state
            state.copy(
                selectedDistanceUnit = unit,
                distanceErrorResId = useCases.validateProfileInput.validateDistance(state.distanceValue, unit).asStringRes(),
                zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(state.zeroDistanceValue, unit).asStringRes()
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
                notesErrorResId = useCases.validateProfileInput.validateNotes(filtered).asStringRes()
            )
        }
    }

    fun showSectionInfo(section: ProfileSectionInfo) {
        uiState.update { it.copy(activeSectionInfo = section) }
    }

    fun dismissSectionInfo() {
        uiState.update { it.copy(activeSectionInfo = null) }
    }

    fun onImageUriSelected(uri: String) {
        val oldUri = uiState.value.selectedImageUri
        if (oldUri != null && oldUri != uri) {
            pendingImageDeletions.add(oldUri)
        }
        updateFormState { state ->
            state.copy(selectedImageUri = uri, showImagePickerSheet = false)
        }
    }

    fun onRemoveImage() {
        val oldUri = uiState.value.selectedImageUri
        if (oldUri != null) {
            pendingImageDeletions.add(oldUri)
        }
        updateFormState { state ->
            state.copy(selectedImageUri = null, showImagePickerSheet = false)
        }
    }

    fun setGunTypePickerVisible(visible: Boolean) {
        uiState.update { it.copy(showGunTypePicker = visible) }
    }

    fun setCaliberPickerVisible(visible: Boolean) {
        uiState.update { it.copy(showCaliberPicker = visible) }
    }

    fun setTurretPickerVisible(visible: Boolean) {
        uiState.update { it.copy(showTurretPicker = visible) }
    }

    fun setRiserPickerVisible(visible: Boolean) {
        uiState.update { it.copy(showRiserPicker = visible) }
    }

    fun setAmmoPickerVisible(visible: Boolean) {
        uiState.update { it.copy(showAmmoPicker = visible) }
    }

    fun setImagePickerSheetVisible(visible: Boolean) {
        uiState.update { it.copy(showImagePickerSheet = visible) }
    }

    fun setDiscardDialogVisible(visible: Boolean) {
        uiState.update { it.copy(showDiscardDialog = visible) }
    }

    fun saveProfile() {
        viewModelScope.launch {
            try {
                val currentState = uiState.value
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
                    caliberName = currentState.selectedCaliber.name,
                    unitSymbol = currentState.selectedUnit.name,
                    turretIncrementName = currentState.selectedTurret.name,
                    rifleName = currentState.profileTitle,
                    bulletGrain = currentState.bulletGrain,
                    velocityFps = finalVelocityFps,
                    gunTypeName = currentState.selectedGunType.name,
                    riserHeightInches = currentState.selectedRiser.heightInches,
                    zeroDistanceYards = finalZeroDistanceYards,
                    ballisticCoefficient = bc,
                    distanceUnitName = currentState.selectedDistanceUnit.name,
                    velocityUnitName = if (currentState.isVelocityMps) com.eli.testai.core.model.VelocityUnit.METERS_PER_SECOND.name else com.eli.testai.core.model.VelocityUnit.FEET_PER_SECOND.name,
                    notes = currentState.notes,
                    imageUri = currentState.selectedImageUri
                )

                val saveResult = useCases.saveFavoriteProfile(input)

                when (saveResult) {
                    is Result.Success -> {
                        val toDelete = synchronized(pendingImageDeletions) {
                            val list = pendingImageDeletions.toList()
                            pendingImageDeletions.clear()
                            list
                        }
                        toDelete.forEach { uri ->
                            viewModelScope.launch { useCases.cleanUpTempImage(uri) }
                        }
                        uiState.update {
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
                        uiState.update { state ->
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
                uiState.update { state ->
                    state.copy(nameErrorResId = com.eli.testai.core.common.R.string.err_profile_save_failed)
                }
            }
        }
    }
}
