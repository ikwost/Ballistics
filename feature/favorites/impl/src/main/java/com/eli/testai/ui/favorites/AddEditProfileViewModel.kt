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
import com.eli.testai.core.model.VelocityUnit
import com.eli.testai.core.model.defaultDistanceUnit
import com.eli.testai.core.model.defaultScaleUnit
import com.eli.testai.core.model.isMetric
import com.eli.testai.core.model.unitSystem
import com.eli.testai.core.model.velocityUnit
import com.eli.testai.core.ui.savedStateJson
import com.eli.testai.domain.util.UnitConverterUtil
import com.eli.testai.ui.favorites.util.ProfileFormSnapshot
import com.eli.testai.ui.favorites.util.ProfileFormSnapshotMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.util.Collections
import kotlin.math.abs
import kotlin.math.roundToInt

@Serializable
data class ProfileFormDraft(
    val profileId: String? = null,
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
    val selectedImageUri: String? = null,
    val isModified: Boolean = false
)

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
            is AddEditProfileUiAction.DiscardDraft -> discardDraft()
            is AddEditProfileUiAction.ResetForm -> resetForm()
        }
    }

    fun resetForm() {
        isInitialized = false
        currentLoadedProfileId = null
        initialSnapshot = null
        clearSavedDraft()
        uiState.update { AddEditProfileUiState() }
    }

    fun discardDraft() {
        clearSavedDraft()
        val imageToDelete = uiState.value.selectedImageUri
        if (imageToDelete != null && initialSnapshot?.imageUri != imageToDelete) {
            viewModelScope.launch { useCases.cleanUpTempImage(imageToDelete) }
        }
        val toDelete = synchronized(pendingImageDeletions) {
            val list = pendingImageDeletions.toList()
            pendingImageDeletions.clear()
            list
        }
        toDelete.forEach { uri ->
            viewModelScope.launch { useCases.cleanUpTempImage(uri) }
        }
        resetForm()
    }

    fun initWithProfile(
        profileId: String?
    ) {
        if (isInitialized && currentLoadedProfileId == profileId) return
        isInitialized = true
        currentLoadedProfileId = profileId

        viewModelScope.launch {
            try {
                val savedDraftJson = savedStateHandle.get<String>(DRAFT_KEY)
                val savedDraft = if (savedDraftJson != null) {
                    try {
                        savedStateJson.decodeFromString<ProfileFormDraft>(savedDraftJson).takeIf { it.profileId == profileId }
                    } catch (_: Exception) {
                        null
                    }
                } else null

                val editingProfile = profileId?.let { id ->
                    useCases.getProfileById(id)
                }
                val activeCalibration = if (editingProfile == null) {
                    useCases.observeActiveCalibration().value
                } else null

                val isEditing = editingProfile != null
                val profileTitle = savedDraft?.profileTitle ?: editingProfile?.title ?: ""

                val selectedGunType = when {
                    savedDraft != null && savedDraft.gunTypeName.isNotBlank() -> GunTypePreset.fromValue(savedDraft.gunTypeName)
                    editingProfile != null -> GunTypePreset.fromValue(editingProfile.gunTypeName)
                    activeCalibration != null -> activeCalibration.gunType
                    else -> GunTypePreset.default()
                }

                val selectedCaliber = when {
                    savedDraft != null && savedDraft.caliberName.isNotBlank() -> CaliberPreset.fromValue(savedDraft.caliberName)
                    editingProfile != null -> CaliberPreset.fromValue(editingProfile.caliberName)
                    activeCalibration != null -> activeCalibration.caliber
                    else -> selectedGunType.defaultCaliber
                }

                val selectedTurret = when {
                    savedDraft != null && savedDraft.turretName.isNotBlank() -> TurretIncrement.fromString(savedDraft.turretName)
                    editingProfile != null -> TurretIncrement.fromString(editingProfile.turretIncrementName)
                    activeCalibration != null -> activeCalibration.turretIncrement
                    else -> selectedGunType.defaultTurret
                }

                val selectedRiser = when {
                    savedDraft != null -> {
                        RiserPreset.PRESETS.find { abs(it.heightInches - savedDraft.riserHeightInches) < 0.01f }
                            ?: RiserPreset(savedDraft.riserHeightInches)
                    }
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
                    savedDraft != null -> savedDraft.isMetric
                    editingProfile != null -> editingProfile.unitSystem.isMetric
                    activeCalibration != null -> activeCalibration.distanceUnit == DistanceUnit.METERS ||
                        activeCalibration.unit == MeasurementUnit.CENTIMETERS
                    else -> userSettings?.unitSystem == MeasurementUnitSystem.METRIC
                }

                val selectedDistanceUnit = when {
                    savedDraft != null && savedDraft.distanceUnitName.isNotBlank() -> DistanceUnit.fromValue(savedDraft.distanceUnitName)
                    editingProfile != null -> DistanceUnit.fromValue(editingProfile.distanceUnitName)
                    activeCalibration != null -> activeCalibration.distanceUnit
                    else -> userSettings?.distanceUnit ?: if (isMetric) DistanceUnit.METERS else DistanceUnit.YARDS
                }

                val selectedUnit = when {
                    savedDraft != null && savedDraft.unitSymbol.isNotBlank() -> MeasurementUnit.fromValue(savedDraft.unitSymbol)
                    editingProfile != null -> MeasurementUnit.fromValue(editingProfile.unitSymbol)
                    activeCalibration != null -> activeCalibration.unit
                    else -> userSettings?.scaleUnit ?: if (isMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
                }

                val isVelocityMps = when {
                    savedDraft != null -> savedDraft.isVelocityMps
                    editingProfile != null -> editingProfile.velocityUnit == VelocityUnit.METERS_PER_SECOND
                    activeCalibration != null -> activeCalibration.velocityUnit == VelocityUnit.METERS_PER_SECOND
                    else -> userSettings?.velocityUnit == VelocityUnit.METERS_PER_SECOND || isMetric
                }

                val matchingAmmoPreset = AmmoTrajectoryPreset.entries.find { it.defaultCaliber == selectedCaliber }
                    ?: AmmoTrajectoryPreset.default()

                val rawVelocityFps = when {
                    savedDraft != null -> savedDraft.velocityValue.takeIf { it.isNotBlank() }
                    editingProfile != null -> editingProfile.velocityFps.takeIf { it.isNotBlank() }
                    activeCalibration != null -> activeCalibration.metadata.velocityFps.takeIf { it.isNotBlank() }
                    else -> null
                }
                val rawGrain = when {
                    savedDraft != null -> savedDraft.bulletGrain.takeIf { it.isNotBlank() }
                    editingProfile != null -> editingProfile.bulletGrain.takeIf { it.isNotBlank() }
                    activeCalibration != null -> activeCalibration.metadata.bulletGrain.takeIf { it.isNotBlank() }
                    else -> null
                }

                val bulletGrain = rawGrain ?: matchingAmmoPreset.defaultGrain.toString()
                val rawBc = when {
                    savedDraft != null -> savedDraft.ballisticCoefficient.takeIf { it.isNotBlank() }
                    editingProfile != null -> editingProfile.ballisticCoefficient.toString().takeIf { it.isNotBlank() }
                    activeCalibration != null && (activeCalibration.metadata.bulletGrain.isNotBlank() || activeCalibration.metadata.velocityFps.isNotBlank()) && activeCalibration.metadata.ballisticCoefficient > 0.01f -> activeCalibration.metadata.ballisticCoefficient.toString()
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
                    activeCalibration != null -> activeCalibration.distanceYards
                    else -> 100f
                }
                val rawZeroDistanceYards = when {
                    editingProfile != null -> editingProfile.zeroDistanceYards
                    activeCalibration != null -> activeCalibration.zeroDistanceYards
                    else -> 100f
                }

                val distanceValue = savedDraft?.distanceValue ?: UnitConverterUtil.formatDistanceValue(rawDistanceYards, selectedDistanceUnit)
                val zeroDistanceValue = savedDraft?.zeroDistanceValue ?: UnitConverterUtil.formatDistanceValue(rawZeroDistanceYards, selectedDistanceUnit)
                val notes = savedDraft?.notes ?: editingProfile?.notes ?: activeCalibration?.metadata?.weatherNotes ?: ""
                val selectedImageUri = savedDraft?.selectedImageUri ?: editingProfile?.imageUri

                val selectedAmmoPreset = if (isEditing || savedDraft != null) {
                    AmmoTrajectoryPreset.entries.find {
                        it.defaultCaliber == selectedCaliber &&
                        it.defaultGrain.toString() == bulletGrain &&
                        abs(it.defaultBCG1 - (ballisticCoefficient.toFloatOrNull() ?: 0f)) < 0.001f
                    }
                } else {
                    matchingAmmoPreset
                }

                val baselineState = AddEditProfileUiState(
                    id = editingProfile?.id,
                    isEditing = isEditing,
                    profileTitle = editingProfile?.title ?: "",
                    selectedGunType = when {
                        editingProfile != null -> GunTypePreset.fromValue(editingProfile.gunTypeName)
                        activeCalibration != null -> activeCalibration.gunType
                        else -> GunTypePreset.default()
                    },
                    selectedCaliber = when {
                        editingProfile != null -> CaliberPreset.fromValue(editingProfile.caliberName)
                        activeCalibration != null -> activeCalibration.caliber
                        else -> selectedGunType.defaultCaliber
                    },
                    selectedTurret = when {
                        editingProfile != null -> TurretIncrement.fromString(editingProfile.turretIncrementName)
                        activeCalibration != null -> activeCalibration.turretIncrement
                        else -> selectedGunType.defaultTurret
                    },
                    selectedRiser = when {
                        editingProfile != null -> {
                            RiserPreset.PRESETS.find { abs(it.heightInches - editingProfile.riserHeightInches) < 0.01f }
                                ?: RiserPreset(editingProfile.riserHeightInches)
                        }
                        activeCalibration != null -> {
                            RiserPreset.PRESETS.find { abs(it.heightInches - activeCalibration.riserHeightInches) < 0.01f }
                                ?: RiserPreset(activeCalibration.riserHeightInches)
                        }
                        else -> RiserPreset.PRESETS.first()
                    },
                    selectedAmmoPreset = if (isEditing) {
                        AmmoTrajectoryPreset.entries.find {
                            it.defaultCaliber == selectedCaliber &&
                            it.defaultGrain.toString() == bulletGrain &&
                            abs(it.defaultBCG1 - (ballisticCoefficient.toFloatOrNull() ?: 0f)) < 0.001f
                        }
                    } else matchingAmmoPreset,
                    bulletGrain = (if (editingProfile != null) editingProfile.bulletGrain.takeIf { it.isNotBlank() } else activeCalibration?.metadata?.bulletGrain?.takeIf { it.isNotBlank() }) ?: matchingAmmoPreset.defaultGrain.toString(),
                    velocityValue = (if (editingProfile != null) editingProfile.velocityFps.takeIf { it.isNotBlank() } else activeCalibration?.metadata?.velocityFps?.takeIf { it.isNotBlank() }) ?: (if (isVelocityMps) matchingAmmoPreset.defaultMuzzleVelocityMps.roundToInt().toString() else matchingAmmoPreset.defaultMuzzleVelocityFps.roundToInt().toString()),
                    isVelocityMps = isVelocityMps,
                    isMetric = isMetric,
                    ballisticCoefficient = (if (editingProfile != null) editingProfile.ballisticCoefficient.toString().takeIf { it.isNotBlank() } else activeCalibration?.metadata?.ballisticCoefficient?.toString()?.takeIf { activeCalibration.metadata.ballisticCoefficient > 0.01f }) ?: matchingAmmoPreset.defaultBCG1.toString(),
                    distanceValue = UnitConverterUtil.formatDistanceValue(rawDistanceYards, selectedDistanceUnit),
                    selectedDistanceUnit = selectedDistanceUnit,
                    zeroDistanceValue = UnitConverterUtil.formatDistanceValue(rawZeroDistanceYards, selectedDistanceUnit),
                    selectedUnit = selectedUnit,
                    notes = editingProfile?.notes ?: activeCalibration?.metadata?.weatherNotes ?: "",
                    selectedImageUri = editingProfile?.imageUri
                )

                initialSnapshot = ProfileFormSnapshotMapper.fromState(baselineState)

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
                    isVelocityMps = isVelocityMps,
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
                    velocityErrorResId = useCases.validateProfileInput.validateVelocity(velocityValue, isVelocityMps).asStringRes(),
                    distanceErrorResId = useCases.validateProfileInput.validateDistance(distanceValue, selectedDistanceUnit).asStringRes(),
                    zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(zeroDistanceValue, selectedDistanceUnit).asStringRes(),
                    notesErrorResId = useCases.validateProfileInput.validateNotes(notes).asStringRes(),
                    isModified = savedDraft?.isModified ?: false
                )

                uiState.update { initialState }
            } catch (e: Exception) {
                // Fallback state on error
                val fallbackState = AddEditProfileUiState()
                initialSnapshot = ProfileFormSnapshotMapper.fromState(fallbackState)
                uiState.update { fallbackState }
            }
        }
    }

    private fun persistDraft(state: AddEditProfileUiState) {
        if (state.isModified) {
            val draft = ProfileFormDraft(
                profileId = currentLoadedProfileId,
                profileTitle = state.profileTitle,
                gunTypeName = state.selectedGunType.name,
                caliberName = state.selectedCaliber.name,
                turretName = state.selectedTurret.name,
                riserHeightInches = state.selectedRiser.heightInches,
                bulletGrain = state.bulletGrain,
                ballisticCoefficient = state.ballisticCoefficient,
                velocityValue = state.velocityValue,
                isVelocityMps = state.isVelocityMps,
                isMetric = state.isMetric,
                distanceValue = state.distanceValue,
                distanceUnitName = state.selectedDistanceUnit.name,
                zeroDistanceValue = state.zeroDistanceValue,
                unitSymbol = state.selectedUnit.name,
                notes = state.notes,
                selectedImageUri = state.selectedImageUri,
                isModified = true
            )
            savedStateHandle[DRAFT_KEY] = savedStateJson.encodeToString(draft)
        } else {
            clearSavedDraft()
        }
    }

    private fun clearSavedDraft() {
        savedStateHandle.remove<String>(DRAFT_KEY)
    }

    private inline fun updateFormState(crossinline block: (AddEditProfileUiState) -> AddEditProfileUiState) {
        uiState.update { currentState ->
            val updated = block(currentState)
            val isModified = ProfileFormSnapshotMapper.isModified(initialSnapshot, updated)
            val result = updated.copy(isModified = isModified)
            persistDraft(result)
            result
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
            val convertedVelocity = if (toMps) {
                UnitConverterUtil.fpsToMpsString(state.velocityValue)
            } else {
                UnitConverterUtil.mpsToFpsString(state.velocityValue)
            }
            state.copy(
                isVelocityMps = toMps,
                velocityValue = convertedVelocity,
                velocityErrorResId = useCases.validateProfileInput.validateVelocity(convertedVelocity, toMps).asStringRes()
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
            val velocity = if (state.isVelocityMps != targetMetric) {
                if (targetMetric) {
                    UnitConverterUtil.fpsToMpsString(state.velocityValue)
                } else {
                    UnitConverterUtil.mpsToFpsString(state.velocityValue)
                }
            } else {
                state.velocityValue
            }

            state.copy(
                isMetric = targetMetric,
                selectedDistanceUnit = newDistanceUnit,
                distanceValue = dist,
                zeroDistanceValue = zeroDist,
                selectedUnit = newUnit,
                isVelocityMps = targetMetric,
                velocityValue = velocity,
                distanceErrorResId = useCases.validateProfileInput.validateDistance(dist, newDistanceUnit).asStringRes(),
                zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(zeroDist, newDistanceUnit).asStringRes(),
                velocityErrorResId = useCases.validateProfileInput.validateVelocity(velocity, targetMetric).asStringRes()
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
        if (uiState.value.isSaving || !uiState.value.isSaveEnabled) return
        uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val currentState = uiState.value
                val finalDistanceYards = UnitConverterUtil.parseDistanceToYards(currentState.distanceValue, currentState.selectedDistanceUnit) ?: 100f
                val finalZeroDistanceYards = UnitConverterUtil.parseDistanceToYards(currentState.zeroDistanceValue, currentState.selectedDistanceUnit) ?: finalDistanceYards
                val bc = currentState.ballisticCoefficient.toFloatOrNull() ?: 0.243f

                val finalVelocityFps = currentState.velocityValue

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
                    velocityUnitName = if (currentState.isVelocityMps) VelocityUnit.METERS_PER_SECOND.name else VelocityUnit.FEET_PER_SECOND.name,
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
                            useCases.cleanUpTempImage(uri)
                        }
                        clearSavedDraft()
                        uiState.update {
                            it.copy(
                                isSaving = false,
                                nameErrorResId = null,
                                velocityErrorResId = null,
                                bcErrorResId = null,
                                distanceErrorResId = null,
                                zeroDistanceErrorResId = null,
                                grainErrorResId = null,
                                notesErrorResId = null,
                                isModified = false,
                                saveSuccess = true
                            )
                        }
                    }
                    is Result.Error -> {
                        val err = saveResult.error
                        uiState.update { state ->
                            state.copy(
                                isSaving = false,
                                nameErrorResId = if (err is ProfileSaveError.EmptyTitle || err is ProfileSaveError.DuplicateTitle || err is ProfileSaveError.DatabaseError) err.messageResId else state.nameErrorResId,
                                velocityErrorResId = if (err is ProfileSaveError.InvalidVelocity) err.messageResId else state.velocityErrorResId,
                                bcErrorResId = if (err is ProfileSaveError.InvalidBallisticCoefficient) err.messageResId else state.bcErrorResId,
                                distanceErrorResId = if (err is ProfileSaveError.InvalidDistance) err.messageResId else state.distanceErrorResId,
                                zeroDistanceErrorResId = if (err is ProfileSaveError.InvalidZeroDistance) err.messageResId else state.zeroDistanceErrorResId,
                                grainErrorResId = if (err is ProfileSaveError.InvalidGrain) err.messageResId else state.grainErrorResId,
                                notesErrorResId = if (err is ProfileSaveError.NotesTooLong) err.messageResId else state.notesErrorResId
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                uiState.update { state ->
                    state.copy(
                        isSaving = false,
                        nameErrorResId = com.eli.testai.core.common.R.string.err_profile_save_failed
                    )
                }
            } finally {
                uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    companion object {
        private const val DRAFT_KEY = "profile_form_draft"
    }
}
