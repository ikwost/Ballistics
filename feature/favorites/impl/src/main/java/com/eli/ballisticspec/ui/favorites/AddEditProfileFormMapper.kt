package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.ProfileInput
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.twistDirection
import com.eli.ballisticspec.core.model.zeroHeightDirection
import com.eli.ballisticspec.core.model.zeroOffsetDirection
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import kotlinx.serialization.Serializable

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

internal fun calculateStability(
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

internal fun AddEditProfileUiState.withDisplayedStability(): AddEditProfileUiState {
    val (sg, classification) = calculateStability(
        bulletGrain, selectedCaliber, bulletLengthInches, barrelTwistInches, velocityValue, isVelocityMps
    )
    return copy(stabilityFactor = sg, stabilityClassification = classification)
}

internal fun AddEditProfileUiState.withStoredZeroFields(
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

internal fun AddEditProfileUiState.withZeroFieldValidation(useCases: AddEditProfileUseCases): AddEditProfileUiState = copy(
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

internal fun zeroFingerprint(state: AddEditProfileUiState): List<Any> = listOf(
    state.zeroingLevel, state.zeroTemperatureCelsius, state.zeroPressureHpa,
    state.zeroRelativeHumidityPercent, state.zeroPowderTempCelsius, state.zeroLookAngleDegrees,
    state.zeroAzimuthDegrees, state.zeroCrosswindMps, state.zeroOffsetElevationCm, state.zeroOffsetWindageCm
)

// Feature-private equivalent: the domain predicate is internal to its module.
internal fun isMvTempTableValid(table: List<com.eli.ballisticspec.core.model.MvTempNode>): Boolean {
    val temperatures = HashSet<Float>()
    return table.all { node ->
        node.temperatureCelsius.isFinite() && node.velocityFps.isFinite() &&
            node.velocityFps > 0f &&
            temperatures.add(if (node.temperatureCelsius == 0f) 0f else node.temperatureCelsius)
    }
}

internal fun AddEditProfileUiState.toProfileFormDraft(profileId: String?): ProfileFormDraft = ProfileFormDraft(
    profileId = profileId,
    profileTitle = profileTitle,
    gunTypeName = selectedGunType.name,
    caliberName = selectedCaliber.name,
    turretName = selectedTurret.name,
    riserHeightInches = selectedRiser.heightInches,
    bulletGrain = bulletGrain,
    ballisticCoefficient = ballisticCoefficient,
    velocityValue = velocityValue,
    isVelocityMps = isVelocityMps,
    isMetric = isMetric,
    distanceValue = distanceValue,
    distanceUnitName = selectedDistanceUnit.name,
    zeroDistanceValue = zeroDistanceValue,
    unitSymbol = selectedUnit.name,
    notes = notes,
    selectedImageUri = selectedImageUri,
    isModified = true,
    mvTempTable = mvTempTable,
    isMvTempTableEnabled = isMvTempTableEnabled,
    twistDirectionName = twistDirection.name,
    barrelTwistInches = barrelTwistInches,
    bulletLengthInches = bulletLengthInches,
    zeroHeightInches = zeroHeightInches,
    zeroHeightDirectionName = zeroHeightDirection.name,
    zeroOffsetInches = zeroOffsetInches,
    zeroOffsetDirectionName = zeroOffsetDirection.name,
    ssfElevation = ssfElevation,
    ssfWindage = ssfWindage
)

internal fun AddEditProfileUiState.toProfileInput(persistenceId: String?): ProfileInput {
    val finalDistanceYards = UnitConverterUtil.parseDistanceToYards(distanceValue, selectedDistanceUnit) ?: 100f
    val finalZeroDistanceYards = UnitConverterUtil.parseDistanceToYards(zeroDistanceValue, selectedDistanceUnit) ?: finalDistanceYards
    val bc = ballisticCoefficient.toFloatOrNull() ?: 0.243f

    return ProfileInput(
        id = persistenceId,
        title = profileTitle,
        distanceYards = finalDistanceYards,
        caliberName = selectedCaliber.name,
        unitSymbol = selectedUnit.name,
        turretIncrementName = selectedTurret.name,
        rifleName = profileTitle,
        bulletGrain = bulletGrain,
        velocityFps = velocityValue,
        gunTypeName = selectedGunType.name,
        riserHeightInches = selectedRiser.heightInches,
        zeroDistanceYards = finalZeroDistanceYards,
        ballisticCoefficient = bc,
        distanceUnitName = selectedDistanceUnit.name,
        velocityUnitName = if (isVelocityMps) VelocityUnit.METERS_PER_SECOND.name else VelocityUnit.FEET_PER_SECOND.name,
        notes = notes,
        imageUri = selectedImageUri,
        zeroRelativeHumidityPercent = zeroRelativeHumidityPercent.toFloatOrNull() ?: 50.0f,
        zeroPowderTempCelsius = zeroPowderTempCelsius.toFloatOrNull() ?: 15.0f,
        zeroLookAngleDegrees = zeroLookAngleDegrees.toFloatOrNull() ?: 0.0f,
        zeroAzimuthDegrees = zeroAzimuthDegrees.toFloatOrNull() ?: 0.0f,
        zeroLatitudeDegrees = zeroLatitudeDegrees.toFloatOrNull() ?: 0.0f,
        zeroCrosswindMps = zeroCrosswindMps.toFloatOrNull() ?: 0.0f,
        zeroOffsetElevationMeters = (zeroOffsetElevationCm.toFloatOrNull() ?: 0.0f) / 100f,
        zeroOffsetWindageMeters = (zeroOffsetWindageCm.toFloatOrNull() ?: 0.0f) / 100f,
        zeroingLevelName = zeroingLevel.name,
        zeroTemperatureCelsius = zeroTemperatureCelsius.toFloatOrNull() ?: 15.0f,
        zeroPressureHpa = zeroPressureHpa.toFloatOrNull() ?: 1013.25f,
        mvTempTable = mvTempTable,
        isMvTempTableEnabled = isMvTempTableEnabled,
        twistDirectionName = twistDirection.name,
        barrelTwistInches = barrelTwistInches.toFloatOrNull() ?: selectedCaliber.defaultTwistInches,
        bulletLengthInches = bulletLengthInches.toFloatOrNull() ?: selectedCaliber.defaultBulletLengthInches,
        zeroHeightInches = zeroHeightInches.toFloatOrNull() ?: 0.0f,
        zeroHeightDirectionName = zeroHeightDirection.name,
        zeroOffsetInches = zeroOffsetInches.toFloatOrNull() ?: 0.0f,
        zeroOffsetDirectionName = zeroOffsetDirection.name,
        ssfElevation = ssfElevation.toFloatOrNull() ?: 1.0f,
        ssfWindage = ssfWindage.toFloatOrNull() ?: 1.0f
    )
}

internal fun buildBaselineAndInitialStates(
    useCases: AddEditProfileUseCases,
    editingProfile: com.eli.ballisticspec.core.model.ShootingProfile?,
    activeCalibration: com.eli.ballisticspec.core.model.TargetCalibration?,
    userSettings: com.eli.ballisticspec.core.model.UserSettings?,
    savedDraft: ProfileFormDraft?
): Pair<AddEditProfileUiState, AddEditProfileUiState> {
    val isEditing = editingProfile != null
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

    val editingTwist = savedDraft?.barrelTwistInches
        ?: editingProfile?.barrelTwistInches?.toString()
        ?: initial.selectedCaliber.defaultTwistInches.toString()
    val editingLength = savedDraft?.bulletLengthInches
        ?: editingProfile?.bulletLengthInches?.toString()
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
    ).withStoredZeroFields(editingProfile).withZeroFieldValidation(useCases)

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
    ).withStoredZeroFields(editingProfile).withZeroFieldValidation(useCases)

    return baselineState to initialState
}
