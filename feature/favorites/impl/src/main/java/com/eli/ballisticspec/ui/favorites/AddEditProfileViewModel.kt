package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.eli.ballisticspec.core.model.ProfileSaveError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.ui.savedStateJson
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import com.eli.ballisticspec.ui.favorites.util.ProfileFormSnapshot
import com.eli.ballisticspec.ui.favorites.util.ProfileFormSnapshotMapper
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

@AssistedInject
class AddEditProfileViewModel(
    internal val useCases: AddEditProfileUseCases,
    @Assisted internal val savedStateHandle: SavedStateHandle
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(AddEditProfileViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): AddEditProfileViewModel =
            create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): AddEditProfileViewModel
    }

    val uiState: StateFlow<AddEditProfileUiState>
        field = MutableStateFlow(AddEditProfileUiState())

    internal fun updateTransientUiState(block: (AddEditProfileUiState) -> AddEditProfileUiState) = uiState.update(block)

    internal val weightEditor = lazy {
        com.eli.ballisticspec.ui.favorites.util.ProfileBulletWeightEditor(
            uiState, useCases.observeUserSettings(), viewModelScope, ::onCanonicalGrainChanged
        )
    }
    val bulletWeightEditorState get() = weightEditor.value.state

    internal val dimensionEditor = lazy {
        ProfileBulletDimensionEditor(uiState, useCases.observeUserSettings(), viewModelScope, ::onCanonicalDimensionChanged)
    }
    val bulletDimensionEditorState get() = dimensionEditor.value.state

    internal val environmentEditor = lazy {
        ProfileEnvironmentUnitEditor(
            uiState, useCases.observeUserSettings(), viewModelScope, ::onCanonicalEnvironmentChanged
        )
    }
    val environmentEditorState get() = environmentEditor.value.state

    private var initialSnapshot: ProfileFormSnapshot? = null
    private var initialZeroFingerprint: List<Any>? = null
    private val operationOwnership = ProfileFormOperationOwnership()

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
                updateFormState { it.copy(zeroRelativeHumidityPercent = filtered, zeroHumidityErrorResId = useCases.validateProfileInput.validateZeroHumidity(filtered).asStringRes()) }
            }
            is AddEditProfileUiAction.ZeroPowderTempChanged -> onCanonicalEnvironmentChanged(
                ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE,
                UnitConverterUtil.filterDecimal(action.powderTemp, maxDecimals = 1, allowNegative = true)
            )
            is AddEditProfileUiAction.ZeroLookAngleChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.angle, maxDecimals = 1, allowNegative = true)
                updateFormState { it.copy(zeroLookAngleDegrees = filtered, zeroLookAngleErrorResId = useCases.validateProfileInput.validateZeroLookAngle(filtered).asStringRes()) }
            }
            is AddEditProfileUiAction.ZeroAzimuthChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.azimuth, maxDecimals = 1, allowNegative = false)
                updateFormState { it.copy(zeroAzimuthDegrees = filtered, zeroAzimuthErrorResId = useCases.validateProfileInput.validateZeroAzimuth(filtered).asStringRes()) }
            }
            is AddEditProfileUiAction.ZeroCrosswindChanged -> onCanonicalEnvironmentChanged(
                ProfileEnvironmentUnitEditor.Field.CROSSWIND,
                UnitConverterUtil.filterDecimal(action.crosswind, maxDecimals = 1, allowNegative = true)
            )
            is AddEditProfileUiAction.ZeroOffsetElevationChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.offset, maxDecimals = 2, allowNegative = true)
                updateFormState { it.copy(zeroOffsetElevationCm = filtered, zeroOffsetElevationErrorResId = useCases.validateProfileInput.validateZeroOffsetElevation(filtered).asStringRes()) }
            }
            is AddEditProfileUiAction.ZeroOffsetWindageChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.offset, maxDecimals = 2, allowNegative = true)
                updateFormState { it.copy(zeroOffsetWindageCm = filtered, zeroOffsetWindageErrorResId = useCases.validateProfileInput.validateZeroOffsetWindage(filtered).asStringRes()) }
            }
            is AddEditProfileUiAction.ToggleMvTempTable -> updateFormState { it.copy(isMvTempTableEnabled = action.enabled) }
            is AddEditProfileUiAction.AddMvTempNode -> updateFormState { state ->
                val proposed = state.mvTempTable + action.node
                if (isMvTempTableValid(proposed)) state.copy(mvTempTable = proposed.sortedBy { it.temperatureCelsius }) else state
            }
            is AddEditProfileUiAction.RemoveMvTempNode -> updateFormState { state ->
                val newTable = state.mvTempTable.toMutableList()
                if (action.index in newTable.indices) newTable.removeAt(action.index)
                state.copy(mvTempTable = newTable)
            }
            is AddEditProfileUiAction.TwistDirectionSelected -> updateFormState { it.copy(twistDirection = action.direction) }
            is AddEditProfileUiAction.BarrelTwistChanged -> onCanonicalDimensionChanged(
                ProfileBulletDimensionEditor.Field.TWIST, UnitConverterUtil.filterDecimal(action.twist, maxDecimals = 2, allowNegative = false))
            is AddEditProfileUiAction.BulletLengthChanged -> onCanonicalDimensionChanged(
                ProfileBulletDimensionEditor.Field.LENGTH, UnitConverterUtil.filterDecimal(action.length, maxDecimals = 3, allowNegative = false))
            is AddEditProfileUiAction.ZeroHeightChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.height, maxDecimals = 2, allowNegative = false)
                updateFormState { it.copy(zeroHeightInches = filtered, zeroHeightErrorResId = useCases.validateProfileInput.validateZeroHeight(filtered).asStringRes()) }
            }
            is AddEditProfileUiAction.ZeroHeightDirectionChanged -> updateFormState { it.copy(zeroHeightDirection = action.direction) }
            is AddEditProfileUiAction.ZeroOffsetChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.offset, maxDecimals = 2, allowNegative = false)
                updateFormState { it.copy(zeroOffsetInches = filtered, zeroOffsetErrorResId = useCases.validateProfileInput.validateZeroOffset(filtered).asStringRes()) }
            }
            is AddEditProfileUiAction.ZeroOffsetDirectionChanged -> updateFormState { it.copy(zeroOffsetDirection = action.direction) }
            is AddEditProfileUiAction.SsfElevationChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.ssf, maxDecimals = 4, allowNegative = false)
                updateFormState { it.copy(ssfElevation = filtered, ssfElevationErrorResId = useCases.validateProfileInput.validateSsfElevation(filtered).asStringRes()) }
            }
            is AddEditProfileUiAction.SsfWindageChanged -> {
                val filtered = UnitConverterUtil.filterDecimal(action.ssf, maxDecimals = 4, allowNegative = false)
                updateFormState { it.copy(ssfWindage = filtered, ssfWindageErrorResId = useCases.validateProfileInput.validateSsfWindage(filtered).asStringRes()) }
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
                barrelTwistInches = text, barrelTwistErrorResId = useCases.validateProfileInput.validateBarrelTwist(text).asStringRes())
            ProfileBulletDimensionEditor.Field.LENGTH -> state.copy(
                bulletLengthInches = text, bulletLengthErrorResId = useCases.validateProfileInput.validateBulletLength(text).asStringRes())
        }.withDisplayedStability()
    }

    private fun onCanonicalEnvironmentChanged(
        field: ProfileEnvironmentUnitEditor.Field,
        text: String
    ) = updateFormState { state ->
        when (field) {
            ProfileEnvironmentUnitEditor.Field.TEMPERATURE -> state.copy(
                zeroTemperatureCelsius = text, zeroTemperatureErrorResId = useCases.validateProfileInput.validateZeroTemperature(text).asStringRes())
            ProfileEnvironmentUnitEditor.Field.PRESSURE -> state.copy(
                zeroPressureHpa = text, zeroPressureErrorResId = useCases.validateProfileInput.validateZeroPressure(text).asStringRes())
            ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE -> state.copy(
                zeroPowderTempCelsius = text, zeroPowderTempErrorResId = useCases.validateProfileInput.validateZeroPowderTemp(text).asStringRes())
            ProfileEnvironmentUnitEditor.Field.CROSSWIND -> state.copy(
                zeroCrosswindMps = text, zeroCrosswindErrorResId = useCases.validateProfileInput.validateZeroCrosswind(text).asStringRes())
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
        resetForm()
    }

    fun initWithProfile(profileId: String?) {
        val initializer = operationOwnership.beginInitialization(profileId) ?: return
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
                    } catch (_: Exception) { null }
                } else null

                val editingProfile = profileId?.let { id -> useCases.getProfileById(id) }
                val activeCalibration = if (editingProfile == null) useCases.observeActiveCalibration().value else null
                val userSettings = useCases.observeUserSettings().firstOrNull()

                val (baselineState, initialState) = buildBaselineAndInitialStates(
                    useCases = useCases,
                    editingProfile = editingProfile,
                    activeCalibration = activeCalibration,
                    userSettings = userSettings,
                    savedDraft = savedDraft
                )

                if (!operationOwnership.ownsInitialization(initializer)) return@launch
                initialSnapshot = ProfileFormSnapshotMapper.fromState(baselineState)
                initialZeroFingerprint = zeroFingerprint(baselineState)
                val merged = operationOwnership.completeInitialization(initializer, initialState).withDisplayedStability()
                val published = merged.copy(isModified = isFormModified(merged))
                uiState.value = published
                persistDraft(published)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!operationOwnership.ownsInitialization(initializer)) return@launch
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

    private fun persistDraft(state: AddEditProfileUiState) {
        if (!isMvTempTableValid(state.mvTempTable)) return
        if (state.isModified) {
            val draft = state.toProfileFormDraft(operationOwnership.profileId)
            savedStateHandle[DRAFT_KEY] = savedStateJson.encodeToString(draft)
        } else {
            clearSavedDraft()
        }
    }

    private fun clearSavedDraft() {
        savedStateHandle.remove<String>(DRAFT_KEY)
    }

    private fun isFormModified(state: AddEditProfileUiState): Boolean =
        ProfileFormSnapshotMapper.isModified(initialSnapshot, state) ||
            (initialZeroFingerprint?.let { it != zeroFingerprint(state) } ?: false)

    internal fun updateFormState(block: (AddEditProfileUiState) -> AddEditProfileUiState) {
        operationOwnership.recordEdit(block)
        val result = uiState.updateAndGet { currentState ->
            val updated = block(currentState)
            updated.copy(isModified = isFormModified(updated), saveSuccess = false)
        }
        persistDraft(result)
    }

    fun saveProfile() {
        if (!isMvTempTableValid(uiState.value.mvTempTable)) return
        if (uiState.value.isSaving || !uiState.value.isSaveEnabled) return
        val attempt = operationOwnership.captureSave(uiState.value) ?: return
        uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val input = attempt.state.toProfileInput(attempt.persistenceId)
                when (val saveResult = useCases.saveFavoriteProfile(input)) {
                    is Result.Success -> {
                        if (!operationOwnership.canPublish(attempt)) return@launch
                        clearSavedDraft()
                        operationOwnership.recordSuccess(attempt)
                        uiState.update {
                            it.copy(
                                isSaving = false, nameErrorResId = null, velocityErrorResId = null, bcErrorResId = null,
                                distanceErrorResId = null, zeroDistanceErrorResId = null, grainErrorResId = null,
                                notesErrorResId = null, zeroTemperatureErrorResId = null, zeroPressureErrorResId = null,
                                zeroHumidityErrorResId = null, zeroPowderTempErrorResId = null, zeroLookAngleErrorResId = null,
                                zeroAzimuthErrorResId = null, zeroCrosswindErrorResId = null, zeroOffsetElevationErrorResId = null,
                                zeroOffsetWindageErrorResId = null, isModified = false, saveSuccess = true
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
                    state.copy(isSaving = false, nameErrorResId = com.eli.ballisticspec.core.common.R.string.err_profile_save_failed)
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
