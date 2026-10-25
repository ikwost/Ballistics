package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ProfileInput
import com.eli.ballisticspec.core.model.ProfileSaveError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.defaultDistanceUnit
import com.eli.ballisticspec.core.model.defaultScaleUnit
import com.eli.ballisticspec.core.model.isMetric
import com.eli.ballisticspec.core.model.twistDirection
import com.eli.ballisticspec.core.model.unitSystem
import com.eli.ballisticspec.core.model.velocityUnit
import com.eli.ballisticspec.core.model.zeroHeightDirection
import com.eli.ballisticspec.core.model.zeroOffsetDirection
import com.eli.ballisticspec.core.ui.savedStateJson
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import com.eli.ballisticspec.ui.favorites.util.ProfileFormSnapshot
import com.eli.ballisticspec.ui.favorites.util.ProfileFormSnapshotMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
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
    val isModified: Boolean = false,
    val mvTempTable: List<com.eli.ballisticspec.core.model.MvTempNode> = emptyList(),
    val isMvTempTableEnabled: Boolean = false,
    val twistDirectionName: String = "RIGHT_HAND",
    val barrelTwistInches: String = "10.0",
    val bulletLengthInches: String = "1.25",
    val zeroHeightInches: String = "0.0",
    val zeroHeightDirectionName: String = "UP",
    val zeroOffsetInches: String = "0.0",
    val zeroOffsetDirectionName: String = "RIGHT",
    val ssfElevation: String = "1.0000",
    val ssfWindage: String = "1.0000"
)

class AddEditProfileViewModel(
    private val useCases: AddEditProfileUseCases,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val uiState: StateFlow<AddEditProfileUiState>
        field = MutableStateFlow(AddEditProfileUiState())

    private val weightEditor = lazy {
        com.eli.ballisticspec.ui.favorites.util.ProfileBulletWeightEditor(
            uiState, useCases.observeUserSettings(), viewModelScope, ::onCanonicalGrainChanged
        )
    }
    val bulletWeightEditorState get() = weightEditor.value.state
    private val dimensionEditor = lazy {
        ProfileBulletDimensionEditor(uiState, useCases.observeUserSettings(), viewModelScope, ::onCanonicalDimensionChanged)
    }
    val bulletDimensionEditorState get() = dimensionEditor.value.state
    private val environmentEditor = lazy {
        ProfileEnvironmentUnitEditor(
            uiState, useCases.observeUserSettings(), viewModelScope, ::onCanonicalEnvironmentChanged
        )
    }
    val environmentEditorState get() = environmentEditor.value.state


    private var initialSnapshot: ProfileFormSnapshot? = null
    private var initialZeroFingerprint: List<Any>? = null
    private val operationOwnership = ProfileFormOperationOwnership()

    private fun calculateStability(
        bulletGrain: String,
        caliberPreset: CaliberPreset,
        bulletLengthInches: String,
        barrelTwistInches: String,
        velocityValue: String,
        isVelocityMps: Boolean
    ): Pair<Float?, com.eli.ballisticspec.core.model.StabilityClassification?> {
        val grain = bulletGrain.toFloatOrNull() ?: return null to null
        val length = bulletLengthInches.toFloatOrNull() ?: return null to null
        val twist = barrelTwistInches.toFloatOrNull() ?: return null to null
        val velocityFps = if (isVelocityMps) {
            velocityValue.toFloatOrNull()?.let { UnitConverterUtil.mpsToFps(it) } ?: 2800f
        } else {
            velocityValue.toFloatOrNull() ?: 2800f
        }
        val sg = com.eli.ballisticspec.domain.util.StabilityCalculator.calculateStabilityFactor(
            bulletWeightGrains = grain,
            bulletDiameterInches = caliberPreset.diameterInches,
            bulletLengthInches = length,
            barrelTwistInches = twist,
            muzzleVelocityFps = velocityFps
        )
        return sg to com.eli.ballisticspec.domain.util.StabilityCalculator.classify(sg)
    }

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
            is AddEditProfileUiAction.BulletWeightTextChanged -> weightEditor.value.edit(action.text, action.unit, action.generation)
            is AddEditProfileUiAction.BulletDimensionTextChanged -> dimensionEditor.value.edit(action.field, action.text, action.unit, action.generation)
            is AddEditProfileUiAction.EnvironmentTextChanged -> environmentEditor.value.edit(
                action.field, action.text, action.unit, action.generation
            )
            is AddEditProfileUiAction.BcChanged -> onBcChanged(action.bc)
            is AddEditProfileUiAction.VelocityChanged -> onVelocityChanged(action.velocity)
            is AddEditProfileUiAction.VelocityUnitToggled -> onVelocityUnitToggled(action.toMps)
            is AddEditProfileUiAction.ToggleMetricSystem -> toggleMetricSystem()
            is AddEditProfileUiAction.DistanceChanged -> onDistanceChanged(action.distance)
            is AddEditProfileUiAction.ZeroDistanceChanged -> onZeroDistanceChanged(action.zeroDistance)
            is AddEditProfileUiAction.DistanceUnitChanged -> onDistanceUnitChanged(action.unit)
            is AddEditProfileUiAction.UnitChanged -> onUnitChanged(action.unit)
            is AddEditProfileUiAction.NotesChanged -> onNotesChanged(action.notes)
            is AddEditProfileUiAction.ZeroingLevelChanged -> updateFormState { it.copy(zeroingLevel = action.level) }
            is AddEditProfileUiAction.ZeroTempChanged -> onCanonicalEnvironmentChanged(
                ProfileEnvironmentUnitEditor.Field.TEMPERATURE,
                UnitConverterUtil.filterDecimal(action.temp, maxDecimals = 1, allowNegative = true)
            )
            is AddEditProfileUiAction.ZeroPressureChanged -> onCanonicalEnvironmentChanged(
                ProfileEnvironmentUnitEditor.Field.PRESSURE,
                UnitConverterUtil.filterDecimal(action.pressure, maxDecimals = 2, allowNegative = false)
            )
            is AddEditProfileUiAction.ZeroHumidityChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.humidity, maxDecimals = 1, allowNegative = false)
                updateFormState { state ->
                    state.copy(
                        zeroRelativeHumidityPercent = filtered,
                        zeroHumidityErrorResId = useCases.validateProfileInput.validateZeroHumidity(filtered).asStringRes()
                    )
                }
            }
            is AddEditProfileUiAction.ZeroPowderTempChanged -> onCanonicalEnvironmentChanged(
                ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE,
                UnitConverterUtil.filterDecimal(action.powderTemp, maxDecimals = 1, allowNegative = true)
            )
            is AddEditProfileUiAction.ZeroLookAngleChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.angle, maxDecimals = 1, allowNegative = true)
                updateFormState { state ->
                    state.copy(
                        zeroLookAngleDegrees = filtered,
                        zeroLookAngleErrorResId = useCases.validateProfileInput.validateZeroLookAngle(filtered).asStringRes()
                    )
                }
            }
            is AddEditProfileUiAction.ZeroAzimuthChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.azimuth, maxDecimals = 1, allowNegative = false)
                updateFormState { state ->
                    state.copy(
                        zeroAzimuthDegrees = filtered,
                        zeroAzimuthErrorResId = useCases.validateProfileInput.validateZeroAzimuth(filtered).asStringRes()
                    )
                }
            }
            is AddEditProfileUiAction.ZeroCrosswindChanged -> onCanonicalEnvironmentChanged(
                ProfileEnvironmentUnitEditor.Field.CROSSWIND,
                UnitConverterUtil.filterDecimal(action.crosswind, maxDecimals = 1, allowNegative = true)
            )
            is AddEditProfileUiAction.ZeroOffsetElevationChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.offset, maxDecimals = 2, allowNegative = true)
                updateFormState { state ->
                    state.copy(
                        zeroOffsetElevationCm = filtered,
                        zeroOffsetElevationErrorResId = useCases.validateProfileInput.validateZeroOffsetElevation(filtered).asStringRes()
                    )
                }
            }
            is AddEditProfileUiAction.ZeroOffsetWindageChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.offset, maxDecimals = 2, allowNegative = true)
                updateFormState { state ->
                    state.copy(
                        zeroOffsetWindageCm = filtered,
                        zeroOffsetWindageErrorResId = useCases.validateProfileInput.validateZeroOffsetWindage(filtered).asStringRes()
                    )
                }
            }
            is AddEditProfileUiAction.ToggleMvTempTable -> updateFormState { it.copy(isMvTempTableEnabled = action.enabled) }
            is AddEditProfileUiAction.AddMvTempNode -> updateFormState { state ->
                val proposed = state.mvTempTable + action.node
                if (isMvTempTableValid(proposed)) {
                    state.copy(mvTempTable = proposed.sortedBy { it.temperatureCelsius })
                } else state
            }
            is AddEditProfileUiAction.RemoveMvTempNode -> updateFormState { state ->
                val newTable = state.mvTempTable.toMutableList()
                if (action.index in newTable.indices) {
                    newTable.removeAt(action.index)
                }
                state.copy(mvTempTable = newTable)
            }
            is AddEditProfileUiAction.TwistDirectionSelected -> updateFormState { it.copy(twistDirection = action.direction) }
            is AddEditProfileUiAction.BarrelTwistChanged -> onCanonicalDimensionChanged(
                ProfileBulletDimensionEditor.Field.TWIST,
                UnitConverterUtil.filterDecimal(action.twist, maxDecimals = 2, allowNegative = false))
            is AddEditProfileUiAction.BulletLengthChanged -> onCanonicalDimensionChanged(
                ProfileBulletDimensionEditor.Field.LENGTH,
                UnitConverterUtil.filterDecimal(action.length, maxDecimals = 3, allowNegative = false))
            is AddEditProfileUiAction.ZeroHeightChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.height, maxDecimals = 2, allowNegative = false)
                updateFormState {
                    it.copy(
                        zeroHeightInches = filtered,
                        zeroHeightErrorResId = useCases.validateProfileInput.validateZeroHeight(filtered).asStringRes()
                    )
                }
            }
            is AddEditProfileUiAction.ZeroHeightDirectionChanged -> updateFormState { it.copy(zeroHeightDirection = action.direction) }
            is AddEditProfileUiAction.ZeroOffsetChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.offset, maxDecimals = 2, allowNegative = false)
                updateFormState {
                    it.copy(
                        zeroOffsetInches = filtered,
                        zeroOffsetErrorResId = useCases.validateProfileInput.validateZeroOffset(filtered).asStringRes()
                    )
                }
            }
            is AddEditProfileUiAction.ZeroOffsetDirectionChanged -> updateFormState { it.copy(zeroOffsetDirection = action.direction) }
            is AddEditProfileUiAction.SsfElevationChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.ssf, maxDecimals = 4, allowNegative = false)
                updateFormState {
                    it.copy(
                        ssfElevation = filtered,
                        ssfElevationErrorResId = useCases.validateProfileInput.validateSsfElevation(filtered).asStringRes()
                    )
                }
            }
            is AddEditProfileUiAction.SsfWindageChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.ssf, maxDecimals = 4, allowNegative = false)
                updateFormState {
                    it.copy(
                        ssfWindage = filtered,
                        ssfWindageErrorResId = useCases.validateProfileInput.validateSsfWindage(filtered).asStringRes()
                    )
                }
            }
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
                if (uiState.value.saveSuccess && operationOwnership.canConsumeSuccess()) resetForm()
            }
            is AddEditProfileUiAction.DiscardDraft -> discardDraft()
            is AddEditProfileUiAction.ResetForm -> resetForm()
        }
    }

    private fun onCanonicalDimensionChanged(field: ProfileBulletDimensionEditor.Field, text: String) = updateFormState { state ->
        when (field) {
            ProfileBulletDimensionEditor.Field.TWIST -> state.copy(
                barrelTwistInches = text,
                barrelTwistErrorResId = useCases.validateProfileInput.validateBarrelTwist(text).asStringRes())
            ProfileBulletDimensionEditor.Field.LENGTH -> state.copy(
                bulletLengthInches = text,
                bulletLengthErrorResId = useCases.validateProfileInput.validateBulletLength(text).asStringRes())
        }.withDisplayedStability()
    }

    private fun onCanonicalEnvironmentChanged(
        field: ProfileEnvironmentUnitEditor.Field,
        text: String
    ) = updateFormState { state ->
        when (field) {
            ProfileEnvironmentUnitEditor.Field.TEMPERATURE -> state.copy(
                zeroTemperatureCelsius = text,
                zeroTemperatureErrorResId = useCases.validateProfileInput.validateZeroTemperature(text).asStringRes())
            ProfileEnvironmentUnitEditor.Field.PRESSURE -> state.copy(
                zeroPressureHpa = text,
                zeroPressureErrorResId = useCases.validateProfileInput.validateZeroPressure(text).asStringRes())
            ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE -> state.copy(
                zeroPowderTempCelsius = text,
                zeroPowderTempErrorResId = useCases.validateProfileInput.validateZeroPowderTemp(text).asStringRes())
            ProfileEnvironmentUnitEditor.Field.CROSSWIND -> state.copy(
                zeroCrosswindMps = text,
                zeroCrosswindErrorResId = useCases.validateProfileInput.validateZeroCrosswind(text).asStringRes())
        }
    }

    fun resetForm() {
        operationOwnership.reset()
        initialSnapshot = null
        initialZeroFingerprint = null
        clearSavedDraft()
        uiState.update { AddEditProfileUiState() }
        if (dimensionEditor.isInitialized()) dimensionEditor.value.reset()
        if (weightEditor.isInitialized()) weightEditor.value.reset()
        if (environmentEditor.isInitialized()) environmentEditor.value.reset()
    }

    fun discardDraft() {
        clearSavedDraft()
        // URI strings do not prove exclusive temporary ownership. Retain images;
        // unused cache files are preferable to deleting another form/profile's bytes.
        resetForm()
    }

    fun initWithProfile(
        profileId: String?
    ) {
        val initializer = operationOwnership.beginInitialization(profileId) ?: return
        // Capture restoration input before dispatching work or accepting early edits.
        val savedDraftJson = savedStateHandle.get<String>(DRAFT_KEY)
        initialSnapshot = null
        initialZeroFingerprint = null
        uiState.value = AddEditProfileUiState()
        if (dimensionEditor.isInitialized()) dimensionEditor.value.reset()
        if (weightEditor.isInitialized()) weightEditor.value.reset()
        if (environmentEditor.isInitialized()) environmentEditor.value.reset()

        viewModelScope.launch {
            try {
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
                val userSettings = useCases.observeUserSettings().firstOrNull()

                val savedDraftData = savedDraft?.let {
                    com.eli.ballisticspec.domain.usecase.ProfileDraftData(
                        profileTitle = it.profileTitle,
                        gunTypeName = it.gunTypeName,
                        caliberName = it.caliberName,
                        turretName = it.turretName,
                        riserHeightInches = it.riserHeightInches,
                        bulletGrain = it.bulletGrain,
                        ballisticCoefficient = it.ballisticCoefficient,
                        velocityValue = it.velocityValue,
                        isVelocityMps = it.isVelocityMps,
                        isMetric = it.isMetric,
                        distanceValue = it.distanceValue,
                        distanceUnitName = it.distanceUnitName,
                        zeroDistanceValue = it.zeroDistanceValue,
                        unitSymbol = it.unitSymbol,
                        notes = it.notes,
                        selectedImageUri = it.selectedImageUri
                    )
                }

                val baseline = useCases.prepareProfileDraft(
                    editingProfile = editingProfile,
                    activeCalibration = activeCalibration,
                    userSettings = userSettings,
                    draft = null
                )

                val initial = if (savedDraftData != null) {
                    useCases.prepareProfileDraft(
                        editingProfile = editingProfile,
                        activeCalibration = activeCalibration,
                        userSettings = userSettings,
                        draft = savedDraftData
                    )
                } else baseline

                val baselineTwist = editingProfile?.barrelTwistInches?.toString() ?: baseline.selectedCaliber.defaultTwistInches.toString()
                val baselineLength = editingProfile?.bulletLengthInches?.toString() ?: baseline.selectedCaliber.defaultBulletLengthInches.toString()
                val (baselineSg, baselineClassification) = calculateStability(
                    bulletGrain = baseline.bulletGrain,
                    caliberPreset = baseline.selectedCaliber,
                    bulletLengthInches = baselineLength,
                    barrelTwistInches = baselineTwist,
                    velocityValue = baseline.velocityValue,
                    isVelocityMps = baseline.isVelocityMps
                )

                val editingTwist = editingProfile?.barrelTwistInches?.toString()
                    ?: savedDraft?.barrelTwistInches
                    ?: initial.selectedCaliber.defaultTwistInches.toString()
                val editingLength = editingProfile?.bulletLengthInches?.toString()
                    ?: savedDraft?.bulletLengthInches
                    ?: initial.selectedCaliber.defaultBulletLengthInches.toString()
                val (sg, classification) = calculateStability(
                    bulletGrain = initial.bulletGrain,
                    caliberPreset = initial.selectedCaliber,
                    bulletLengthInches = editingLength,
                    barrelTwistInches = editingTwist,
                    velocityValue = initial.velocityValue,
                    isVelocityMps = initial.isVelocityMps
                )

                val baselineState = AddEditProfileUiState(
                    id = editingProfile?.id,
                    isEditing = isEditing,
                    profileTitle = baseline.profileTitle,
                    selectedGunType = baseline.selectedGunType,
                    selectedCaliber = baseline.selectedCaliber,
                    selectedTurret = baseline.selectedTurret,
                    selectedRiser = baseline.selectedRiser,
                    selectedAmmoPreset = baseline.selectedAmmoPreset,
                    bulletGrain = baseline.bulletGrain,
                    velocityValue = baseline.velocityValue,
                    isVelocityMps = baseline.isVelocityMps,
                    isMetric = baseline.isMetric,
                    ballisticCoefficient = baseline.ballisticCoefficient,
                    distanceValue = baseline.distanceValue,
                    selectedDistanceUnit = baseline.selectedDistanceUnit,
                    zeroDistanceValue = baseline.zeroDistanceValue,
                    selectedUnit = baseline.selectedUnit,
                    notes = baseline.notes,
                    zeroLatitudeDegrees = editingProfile?.zeroLatitudeDegrees?.toString() ?: "0.0",
                    selectedImageUri = baseline.selectedImageUri,
                    mvTempTable = editingProfile?.mvTempTable ?: emptyList(),
                    isMvTempTableEnabled = editingProfile?.isMvTempTableEnabled ?: false,
                    twistDirection = editingProfile?.twistDirection ?: com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND,
                    barrelTwistInches = baselineTwist,
                    bulletLengthInches = baselineLength,
                    zeroHeightInches = editingProfile?.zeroHeightInches?.toString() ?: "0.0",
                    zeroHeightDirection = editingProfile?.zeroHeightDirection ?: com.eli.ballisticspec.core.model.VerticalDirection.UP,
                    zeroOffsetInches = editingProfile?.zeroOffsetInches?.toString() ?: "0.0",
                    zeroOffsetDirection = editingProfile?.zeroOffsetDirection ?: com.eli.ballisticspec.core.model.HorizontalDirection.RIGHT,
                    ssfElevation = editingProfile?.let { String.format(java.util.Locale.US, "%.4f", it.ssfElevation) } ?: "1.0000",
                    ssfWindage = editingProfile?.let { String.format(java.util.Locale.US, "%.4f", it.ssfWindage) } ?: "1.0000",
                    stabilityFactor = baselineSg,
                    stabilityClassification = baselineClassification
                ).withStoredZeroFields(editingProfile).withZeroFieldValidation()

                val initialState = AddEditProfileUiState(
                    id = editingProfile?.id,
                    isEditing = isEditing,
                    profileTitle = initial.profileTitle,
                    selectedGunType = initial.selectedGunType,
                    selectedCaliber = initial.selectedCaliber,
                    selectedTurret = initial.selectedTurret,
                    selectedRiser = initial.selectedRiser,
                    selectedAmmoPreset = initial.selectedAmmoPreset,
                    bulletGrain = initial.bulletGrain,
                    velocityValue = initial.velocityValue,
                    isVelocityMps = initial.isVelocityMps,
                    isMetric = initial.isMetric,
                    ballisticCoefficient = initial.ballisticCoefficient,
                    distanceValue = initial.distanceValue,
                    selectedDistanceUnit = initial.selectedDistanceUnit,
                    zeroDistanceValue = initial.zeroDistanceValue,
                    selectedUnit = initial.selectedUnit,
                    notes = initial.notes,
                    zeroLatitudeDegrees = editingProfile?.zeroLatitudeDegrees?.toString() ?: "0.0",
                    selectedImageUri = initial.selectedImageUri,
                    mvTempTable = savedDraft?.mvTempTable ?: editingProfile?.mvTempTable ?: emptyList(),
                    isMvTempTableEnabled = savedDraft?.isMvTempTableEnabled ?: editingProfile?.isMvTempTableEnabled ?: false,
                    twistDirection = savedDraft?.let { com.eli.ballisticspec.core.model.TwistDirection.fromValue(it.twistDirectionName) } ?: editingProfile?.twistDirection ?: com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND,
                    barrelTwistInches = savedDraft?.barrelTwistInches ?: editingTwist,
                    bulletLengthInches = savedDraft?.bulletLengthInches ?: editingLength,
                    zeroHeightInches = savedDraft?.zeroHeightInches ?: editingProfile?.zeroHeightInches?.toString() ?: "0.0",
                    zeroHeightDirection = savedDraft?.let { com.eli.ballisticspec.core.model.VerticalDirection.fromValue(it.zeroHeightDirectionName) } ?: editingProfile?.zeroHeightDirection ?: com.eli.ballisticspec.core.model.VerticalDirection.UP,
                    zeroOffsetInches = savedDraft?.zeroOffsetInches ?: editingProfile?.zeroOffsetInches?.toString() ?: "0.0",
                    zeroOffsetDirection = savedDraft?.let { com.eli.ballisticspec.core.model.HorizontalDirection.fromValue(it.zeroOffsetDirectionName) } ?: editingProfile?.zeroOffsetDirection ?: com.eli.ballisticspec.core.model.HorizontalDirection.RIGHT,
                    ssfElevation = savedDraft?.ssfElevation ?: editingProfile?.let { String.format(java.util.Locale.US, "%.4f", it.ssfElevation) } ?: "1.0000",
                    ssfWindage = savedDraft?.ssfWindage ?: editingProfile?.let { String.format(java.util.Locale.US, "%.4f", it.ssfWindage) } ?: "1.0000",
                    stabilityFactor = sg,
                    stabilityClassification = classification,
                    nameErrorResId = if (initial.profileTitle.isBlank()) null else useCases.validateProfileInput.validateTitle(initial.profileTitle).asStringRes(),
                    grainErrorResId = if (initial.bulletGrain.isBlank()) null else useCases.validateProfileInput.validateGrain(initial.bulletGrain).asStringRes(),
                    bcErrorResId = useCases.validateProfileInput.validateBc(initial.ballisticCoefficient).asStringRes(),
                    velocityErrorResId = useCases.validateProfileInput.validateVelocity(initial.velocityValue, initial.isVelocityMps).asStringRes(),
                    distanceErrorResId = useCases.validateProfileInput.validateDistance(initial.distanceValue, initial.selectedDistanceUnit).asStringRes(),
                    zeroDistanceErrorResId = useCases.validateProfileInput.validateZeroDistance(initial.zeroDistanceValue, initial.selectedDistanceUnit).asStringRes(),
                    notesErrorResId = useCases.validateProfileInput.validateNotes(initial.notes).asStringRes(),
                    barrelTwistErrorResId = useCases.validateProfileInput.validateBarrelTwist(savedDraft?.barrelTwistInches ?: editingTwist).asStringRes(),
                    bulletLengthErrorResId = useCases.validateProfileInput.validateBulletLength(savedDraft?.bulletLengthInches ?: editingLength).asStringRes(),
                    zeroHeightErrorResId = useCases.validateProfileInput.validateZeroHeight(savedDraft?.zeroHeightInches ?: editingProfile?.zeroHeightInches?.toString() ?: "0.0").asStringRes(),
                    zeroOffsetErrorResId = useCases.validateProfileInput.validateZeroOffset(savedDraft?.zeroOffsetInches ?: editingProfile?.zeroOffsetInches?.toString() ?: "0.0").asStringRes(),
                    ssfElevationErrorResId = useCases.validateProfileInput.validateSsfElevation(savedDraft?.ssfElevation ?: editingProfile?.let { String.format(java.util.Locale.US, "%.4f", it.ssfElevation) } ?: "1.0000").asStringRes(),
                    ssfWindageErrorResId = useCases.validateProfileInput.validateSsfWindage(savedDraft?.ssfWindage ?: editingProfile?.let { String.format(java.util.Locale.US, "%.4f", it.ssfWindage) } ?: "1.0000").asStringRes(),
                    isModified = savedDraft?.isModified ?: false
                ).withStoredZeroFields(editingProfile).withZeroFieldValidation()

                if (!operationOwnership.ownsInitialization(initializer)) return@launch
                initialSnapshot = ProfileFormSnapshotMapper.fromState(baselineState)
                initialZeroFingerprint = zeroFingerprint(baselineState)
                val merged = operationOwnership.completeInitialization(initializer, initialState).withDisplayedStability()
                val published = merged.copy(isModified = isFormModified(merged))
                uiState.value = published
                persistDraft(published)
            } catch (e: Exception) {
                if (!operationOwnership.ownsInitialization(initializer)) return@launch
                // Fallback state on error
                val fallbackState = AddEditProfileUiState()
                initialSnapshot = ProfileFormSnapshotMapper.fromState(fallbackState)
                initialZeroFingerprint = zeroFingerprint(fallbackState)
                val merged = operationOwnership.completeInitialization(initializer, fallbackState).withDisplayedStability()
                val published = merged.copy(isModified = isFormModified(merged))
                uiState.value = published
                persistDraft(published)
            }
        }
    }

    private fun AddEditProfileUiState.withStoredZeroFields(
        profile: com.eli.ballisticspec.core.model.ShootingProfile?
    ): AddEditProfileUiState {
        if (profile == null) return this
        return copy(
            zeroingLevel = runCatching { com.eli.ballisticspec.core.model.ZeroingLevel.valueOf(profile.zeroingLevelName) }
                .getOrDefault(com.eli.ballisticspec.core.model.ZeroingLevel.SIMPLE),
            zeroTemperatureCelsius = profile.zeroTemperatureCelsius.toString(),
            zeroPressureHpa = profile.zeroPressureHpa.toString(),
            zeroRelativeHumidityPercent = profile.zeroRelativeHumidityPercent.toString(),
            zeroPowderTempCelsius = profile.zeroPowderTempCelsius.toString(),
            zeroLookAngleDegrees = profile.zeroLookAngleDegrees.toString(),
            zeroAzimuthDegrees = profile.zeroAzimuthDegrees.toString(),
            zeroCrosswindMps = profile.zeroCrosswindMps.toString(),
            zeroOffsetElevationCm = (profile.zeroOffsetElevationMeters * 100f).toString(),
            zeroOffsetWindageCm = (profile.zeroOffsetWindageMeters * 100f).toString()
        )
    }

    private fun AddEditProfileUiState.withZeroFieldValidation(): AddEditProfileUiState = copy(
        zeroTemperatureErrorResId = useCases.validateProfileInput.validateZeroTemperature(zeroTemperatureCelsius).asStringRes(),
        zeroPressureErrorResId = useCases.validateProfileInput.validateZeroPressure(zeroPressureHpa).asStringRes(),
        zeroHumidityErrorResId = useCases.validateProfileInput.validateZeroHumidity(zeroRelativeHumidityPercent).asStringRes(),
        zeroPowderTempErrorResId = useCases.validateProfileInput.validateZeroPowderTemp(zeroPowderTempCelsius).asStringRes(),
        zeroLookAngleErrorResId = useCases.validateProfileInput.validateZeroLookAngle(zeroLookAngleDegrees).asStringRes(),
        zeroAzimuthErrorResId = useCases.validateProfileInput.validateZeroAzimuth(zeroAzimuthDegrees).asStringRes(),
        zeroCrosswindErrorResId = useCases.validateProfileInput.validateZeroCrosswind(zeroCrosswindMps).asStringRes(),
        zeroOffsetElevationErrorResId = useCases.validateProfileInput.validateZeroOffsetElevation(zeroOffsetElevationCm).asStringRes(),
        zeroOffsetWindageErrorResId = useCases.validateProfileInput.validateZeroOffsetWindage(zeroOffsetWindageCm).asStringRes()
    )

    private fun zeroFingerprint(state: AddEditProfileUiState): List<Any> = listOf(
        state.zeroingLevel, state.zeroTemperatureCelsius, state.zeroPressureHpa,
        state.zeroRelativeHumidityPercent, state.zeroPowderTempCelsius, state.zeroLookAngleDegrees,
        state.zeroAzimuthDegrees, state.zeroCrosswindMps, state.zeroOffsetElevationCm, state.zeroOffsetWindageCm
    )

    // Feature-private equivalent: the domain predicate is internal to its module.
    private fun isMvTempTableValid(table: List<com.eli.ballisticspec.core.model.MvTempNode>): Boolean {
        val temperatures = HashSet<Float>()
        return table.all { node ->
            node.temperatureCelsius.isFinite() && node.velocityFps.isFinite() &&
                node.velocityFps > 0f &&
                temperatures.add(if (node.temperatureCelsius == 0f) 0f else node.temperatureCelsius)
        }
    }

    private fun persistDraft(state: AddEditProfileUiState) {
        if (!isMvTempTableValid(state.mvTempTable)) return
        if (state.isModified) {
            val draft = ProfileFormDraft(
                profileId = operationOwnership.profileId,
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
                isModified = true,
                mvTempTable = state.mvTempTable,
                isMvTempTableEnabled = state.isMvTempTableEnabled,
                twistDirectionName = state.twistDirection.name,
                barrelTwistInches = state.barrelTwistInches,
                bulletLengthInches = state.bulletLengthInches,
                zeroHeightInches = state.zeroHeightInches,
                zeroHeightDirectionName = state.zeroHeightDirection.name,
                zeroOffsetInches = state.zeroOffsetInches,
                zeroOffsetDirectionName = state.zeroOffsetDirection.name,
                ssfElevation = state.ssfElevation,
                ssfWindage = state.ssfWindage
            )
            savedStateHandle[DRAFT_KEY] = savedStateJson.encodeToString(draft)
        } else {
            clearSavedDraft()
        }
    }

    private fun clearSavedDraft() {
        savedStateHandle.remove<String>(DRAFT_KEY)
    }

    private fun AddEditProfileUiState.withDisplayedStability(): AddEditProfileUiState {
        val (sg, classification) = calculateStability(
            bulletGrain, selectedCaliber, bulletLengthInches, barrelTwistInches, velocityValue, isVelocityMps
        )
        return copy(stabilityFactor = sg, stabilityClassification = classification)
    }

    private fun isFormModified(state: AddEditProfileUiState): Boolean =
        ProfileFormSnapshotMapper.isModified(initialSnapshot, state) ||
            (initialZeroFingerprint?.let { it != zeroFingerprint(state) } ?: false)

    private fun updateFormState(block: (AddEditProfileUiState) -> AddEditProfileUiState) {
        operationOwnership.recordEdit(block)
        val currentState = uiState.value
        val updated = block(currentState)
        val result = updated.copy(isModified = isFormModified(updated), saveSuccess = false)
        uiState.value = result
        persistDraft(result)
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

    fun onCaliberSelected(caliber: CaliberPreset) {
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

    fun onTurretSelected(turret: TurretIncrement) {
        updateFormState { it.copy(selectedTurret = turret, showTurretPicker = false) }
    }

    fun onRiserSelected(riser: RiserPreset) {
        updateFormState { it.copy(selectedRiser = riser, showRiserPicker = false) }
    }

    fun onAmmoPresetSelected(preset: AmmoTrajectoryPreset) {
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

    fun onGrainChanged(grain: String) {
        onCanonicalGrainChanged(UnitConverterUtil.filterDecimal(grain, maxDecimals = 1))
    }

    private fun onCanonicalGrainChanged(filtered: String) {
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

    fun onVelocityUnitToggled(toMps: Boolean) {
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

    fun toggleMetricSystem() {
        updateFormState { state ->
            val targetMetric = !state.isMetric
            val targetSys = if (targetMetric) MeasurementUnitSystem.METRIC else MeasurementUnitSystem.IMPERIAL
            val newDistanceUnit = targetSys.defaultDistanceUnit
            val newUnit = targetSys.defaultScaleUnit

            val dist = state.distanceValue
            val zeroDist = state.zeroDistanceValue
            val convertedVelocity = if (state.isVelocityMps != targetMetric) {
                if (targetMetric) {
                    UnitConverterUtil.fpsToMpsString(state.velocityValue)
                } else {
                    UnitConverterUtil.mpsToFpsString(state.velocityValue)
                }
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
        updateFormState { state ->
            state.copy(selectedImageUri = uri, showImagePickerSheet = false)
        }
    }

    fun onRemoveImage() {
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
        if (!isMvTempTableValid(uiState.value.mvTempTable)) return
        if (uiState.value.isSaving || !uiState.value.isSaveEnabled) return
        val attempt = operationOwnership.captureSave(uiState.value) ?: return
        uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val currentState = attempt.state
                val finalDistanceYards = UnitConverterUtil.parseDistanceToYards(currentState.distanceValue, currentState.selectedDistanceUnit) ?: 100f
                val finalZeroDistanceYards = UnitConverterUtil.parseDistanceToYards(currentState.zeroDistanceValue, currentState.selectedDistanceUnit) ?: finalDistanceYards
                val bc = currentState.ballisticCoefficient.toFloatOrNull() ?: 0.243f

                val finalVelocityFps = currentState.velocityValue

                val input = ProfileInput(
                    id = attempt.persistenceId,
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
                    imageUri = currentState.selectedImageUri,
                    zeroRelativeHumidityPercent = currentState.zeroRelativeHumidityPercent.toFloatOrNull() ?: 50.0f,
                    zeroPowderTempCelsius = currentState.zeroPowderTempCelsius.toFloatOrNull() ?: 15.0f,
                    zeroLookAngleDegrees = currentState.zeroLookAngleDegrees.toFloatOrNull() ?: 0.0f,
                    zeroAzimuthDegrees = currentState.zeroAzimuthDegrees.toFloatOrNull() ?: 0.0f,
                    zeroLatitudeDegrees = currentState.zeroLatitudeDegrees.toFloatOrNull() ?: 0.0f,
                    zeroCrosswindMps = currentState.zeroCrosswindMps.toFloatOrNull() ?: 0.0f,
                    zeroOffsetElevationMeters = (currentState.zeroOffsetElevationCm.toFloatOrNull() ?: 0.0f) / 100f,
                    zeroOffsetWindageMeters = (currentState.zeroOffsetWindageCm.toFloatOrNull() ?: 0.0f) / 100f,
                    zeroingLevelName = currentState.zeroingLevel.name,
                    zeroTemperatureCelsius = currentState.zeroTemperatureCelsius.toFloatOrNull() ?: 15.0f,
                    zeroPressureHpa = currentState.zeroPressureHpa.toFloatOrNull() ?: 1013.25f,
                    mvTempTable = currentState.mvTempTable,
                    isMvTempTableEnabled = currentState.isMvTempTableEnabled,
                    twistDirectionName = currentState.twistDirection.name,
                    barrelTwistInches = currentState.barrelTwistInches.toFloatOrNull() ?: currentState.selectedCaliber.defaultTwistInches,
                    bulletLengthInches = currentState.bulletLengthInches.toFloatOrNull() ?: currentState.selectedCaliber.defaultBulletLengthInches,
                    zeroHeightInches = currentState.zeroHeightInches.toFloatOrNull() ?: 0.0f,
                    zeroHeightDirectionName = currentState.zeroHeightDirection.name,
                    zeroOffsetInches = currentState.zeroOffsetInches.toFloatOrNull() ?: 0.0f,
                    zeroOffsetDirectionName = currentState.zeroOffsetDirection.name,
                    ssfElevation = currentState.ssfElevation.toFloatOrNull() ?: 1.0f,
                    ssfWindage = currentState.ssfWindage.toFloatOrNull() ?: 1.0f
                )

                val saveResult = useCases.saveFavoriteProfile(input)

                when (saveResult) {
                    is Result.Success -> {
                        // Saving a URI does not grant ownership of replaced images.
                        if (!operationOwnership.canPublish(attempt)) return@launch
                        clearSavedDraft()
                        operationOwnership.recordSuccess(attempt)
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
                                zeroTemperatureErrorResId = null,
                                zeroPressureErrorResId = null,
                                zeroHumidityErrorResId = null,
                                zeroPowderTempErrorResId = null,
                                zeroLookAngleErrorResId = null,
                                zeroAzimuthErrorResId = null,
                                zeroCrosswindErrorResId = null,
                                zeroOffsetElevationErrorResId = null,
                                zeroOffsetWindageErrorResId = null,
                                isModified = false,
                                saveSuccess = true
                            )
                        }
                    }
                    is Result.Error -> {
                        if (!operationOwnership.canPublish(attempt)) return@launch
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
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (operationOwnership.canPublish(attempt)) uiState.update { state ->
                    state.copy(
                        isSaving = false,
                        nameErrorResId = com.eli.ballisticspec.core.common.R.string.err_profile_save_failed
                    )
                }
            } finally {
                if (operationOwnership.finishSave(attempt)) uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    companion object {
        private const val DRAFT_KEY = "profile_form_draft"
    }
}
