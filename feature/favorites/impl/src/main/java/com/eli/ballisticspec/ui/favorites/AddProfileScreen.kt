package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.ui.components.BallisticPhotoAttachmentHeader
import com.eli.ballisticspec.ui.favorites.components.BallisticAmmunitionBallisticsSection
import com.eli.ballisticspec.ui.favorites.components.BallisticDistanceSection
import com.eli.ballisticspec.ui.favorites.components.BallisticFirearmPlatformSection
import com.eli.ballisticspec.ui.favorites.components.BallisticNotesSection
import com.eli.ballisticspec.ui.favorites.components.BallisticOpticsMountingSection
import com.eli.ballisticspec.ui.favorites.components.BallisticSniperZeroSection
import com.eli.ballisticspec.ui.favorites.util.rememberProfileImageLaunchers
import dev.zacsweers.metrox.viewmodel.metroViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProfileScreen(
    profileId: String? = null,
    onNavigateBack: () -> Unit,
    onProfileSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditProfileViewModel = metroViewModel(key = profileId ?: "new_profile")
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val environmentEditor by viewModel.environmentEditorState.collectAsStateWithLifecycle()
    val dimensions by viewModel.bulletDimensionEditorState.collectAsStateWithLifecycle()
    val weightEditor by viewModel.bulletWeightEditorState.collectAsStateWithLifecycle()

    LaunchedEffect(profileId) {
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(profileId))
    }

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            val title = uiState.profileTitle
            val msg = context.getString(R.string.msg_profile_saved, title)
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.onAction(AddEditProfileUiAction.SaveSuccessConsumed)
            onProfileSaved()
        }
    }

    BackHandler(enabled = uiState.isModified) {
        viewModel.onAction(AddEditProfileUiAction.SetDiscardDialogVisible(true))
    }



    val imageLaunchers = rememberProfileImageLaunchers(onAction = viewModel::onAction)

    AddProfileContent(
        uiState = uiState,
        environmentEditor = environmentEditor,
        dimensions = dimensions,
        weightEditor = weightEditor,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onTakeCameraPhoto = imageLaunchers.onTakeCameraPhoto,
        onPickGalleryPhoto = imageLaunchers.onPickGalleryPhoto,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProfileContent(
    uiState: AddEditProfileUiState,
    environmentEditor: Map<ProfileEnvironmentUnitEditor.Field, ProfileEnvironmentUnitEditor.Value>,
    dimensions: Map<ProfileBulletDimensionEditor.Field, ProfileBulletDimensionEditor.Value>,
    weightEditor: com.eli.ballisticspec.ui.favorites.util.ProfileBulletWeightEditor.State,
    onAction: (AddEditProfileUiAction) -> Unit,
    onNavigateBack: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    modifier: Modifier = Modifier,
    imagePainter: androidx.compose.ui.graphics.painter.Painter? = null
) {
    val focusManager = LocalFocusManager.current
    val environmentTemperature = environmentEditor.getValue(ProfileEnvironmentUnitEditor.Field.TEMPERATURE)
    val environmentPressure = environmentEditor.getValue(ProfileEnvironmentUnitEditor.Field.PRESSURE)
    val environmentPowderTemperature = environmentEditor.getValue(ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE)
    val environmentCrosswind = environmentEditor.getValue(ProfileEnvironmentUnitEditor.Field.CROSSWIND)
    val twist = dimensions.getValue(ProfileBulletDimensionEditor.Field.TWIST)
    val length = dimensions.getValue(ProfileBulletDimensionEditor.Field.LENGTH)
    // Capture the represented pair for callbacks retained from this composition.
    val representedWeight = weightEditor

    val safeNavigateBack = {
        if (uiState.isModified) {
            onAction(AddEditProfileUiAction.SetDiscardDialogVisible(true))
        } else {
            onNavigateBack()
        }
    }

    val nameErrorMessage = uiState.nameErrorResId?.let { stringResource(it) }
    val grainErrorMessage = uiState.grainErrorResId?.let { stringResource(it) }
    val bcErrorMessage = uiState.bcErrorResId?.let { stringResource(it) }
    val velocityErrorMessage = uiState.velocityErrorResId?.let { stringResource(it) }
    val distanceErrorMessage = uiState.distanceErrorResId?.let { stringResource(it) }
    val zeroDistanceErrorMessage = uiState.zeroDistanceErrorResId?.let { stringResource(it) }
    val notesErrorMessage = uiState.notesErrorResId?.let { stringResource(it) }
    val zeroTemperatureErrorMessage = uiState.zeroTemperatureErrorResId?.let { stringResource(it) }
    val zeroPressureErrorMessage = uiState.zeroPressureErrorResId?.let { stringResource(it) }
    val zeroRelativeHumidityErrorMessage = uiState.zeroHumidityErrorResId?.let { stringResource(it) }
    val zeroPowderTempErrorMessage = uiState.zeroPowderTempErrorResId?.let { stringResource(it) }
    val zeroLookAngleErrorMessage = uiState.zeroLookAngleErrorResId?.let { stringResource(it) }
    val zeroAzimuthErrorMessage = uiState.zeroAzimuthErrorResId?.let { stringResource(it) }
    val zeroCrosswindErrorMessage = uiState.zeroCrosswindErrorResId?.let { stringResource(it) }
    val zeroOffsetElevationErrorMessage = uiState.zeroOffsetElevationErrorResId?.let { stringResource(it) }
    val zeroOffsetWindageErrorMessage = uiState.zeroOffsetWindageErrorResId?.let { stringResource(it) }
    val zeroHeightErrorMessage = uiState.zeroHeightErrorResId?.let { stringResource(it) }
    val zeroOffsetErrorMessage = uiState.zeroOffsetErrorResId?.let { stringResource(it) }
    val barrelTwistErrorMessage = uiState.barrelTwistErrorResId?.let { stringResource(it) }
    val bulletLengthErrorMessage = uiState.bulletLengthErrorResId?.let { stringResource(it) }
    val ssfElevationErrorMessage = uiState.ssfElevationErrorResId?.let { stringResource(it) }
    val ssfWindageErrorMessage = uiState.ssfWindageErrorResId?.let { stringResource(it) }

    BallisticBackground {
        Scaffold(
            modifier = modifier,
            topBar = {
                BallisticSpecTopAppBar(
                    title = if (uiState.isEditing) stringResource(R.string.edit_profile_title) else stringResource(R.string.add_profile_title),
                    onBackClick = { safeNavigateBack() }
                )
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        BallisticSpecButton(
                            onClick = { onAction(AddEditProfileUiAction.SaveProfile) },
                            text = if (uiState.isEditing) stringResource(R.string.btn_save_changes) else stringResource(R.string.btn_save_profile),
                            icon = BallisticIcons.Save,
                            enabled = uiState.isSaveEnabled,
                            loading = uiState.isSaving,
                            variant = BallisticSpecButtonVariant.PRIMARY,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { focusManager.clearFocus() })
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                BallisticPhotoAttachmentHeader(
                    selectedImageUri = uiState.selectedImageUri,
                    imagePainter = imagePainter,
                    onRequestImagePicker = { onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(true)) },
                    onRemoveImage = { onAction(AddEditProfileUiAction.RemoveImage) }
                )

                BallisticFirearmPlatformSection(
                    profileTitle = uiState.profileTitle,
                    onTitleChange = { onAction(AddEditProfileUiAction.TitleChanged(it)) },
                    nameErrorMessage = nameErrorMessage,
                    selectedGunType = uiState.selectedGunType,
                    onGunTypeSelected = { onAction(AddEditProfileUiAction.GunTypeSelected(it)) },
                    isMetric = uiState.isMetric,
                    onToggleMetric = { onAction(AddEditProfileUiAction.ToggleMetricSystem) },
                    onInfoClick = { onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.PROFILE_IDENTITY)) }
                )

                BallisticOpticsMountingSection(
                    selectedCaliber = uiState.selectedCaliber,
                    onCaliberSelected = { onAction(AddEditProfileUiAction.CaliberSelected(it)) },
                    selectedTurret = uiState.selectedTurret,
                    onTurretSelected = { onAction(AddEditProfileUiAction.TurretSelected(it)) },
                    selectedRiser = uiState.selectedRiser,
                    onRiserSelected = { onAction(AddEditProfileUiAction.RiserSelected(it)) },
                    onInfoClick = { onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.OPTICS_MOUNTING)) }
                )

                BallisticDistanceSection(
                    distanceValue = uiState.distanceValue,
                    onDistanceValueChange = { onAction(AddEditProfileUiAction.DistanceChanged(it)) },
                    distanceErrorMessage = distanceErrorMessage,
                    selectedDistanceUnit = uiState.selectedDistanceUnit,
                    zeroDistanceValue = uiState.zeroDistanceValue,
                    onZeroDistanceValueChange = { onAction(AddEditProfileUiAction.ZeroDistanceChanged(it)) },
                    zeroDistanceErrorMessage = zeroDistanceErrorMessage,
                    onInfoClick = { onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.DISTANCE_RANGE)) }
                )

                BallisticAmmunitionBallisticsSection(
                    selectedAmmoPreset = uiState.selectedAmmoPreset,
                    onAmmoPresetSelected = { onAction(AddEditProfileUiAction.AmmoPresetSelected(it)) },
                    bulletGrain = representedWeight.text,
                    bulletWeightUnit = representedWeight.unit,
                    onBulletGrainChange = { onAction(AddEditProfileUiAction.BulletWeightTextChanged(
                        it, representedWeight.unit, representedWeight.generation)) },
                    grainErrorMessage = grainErrorMessage,
                    ballisticCoefficient = uiState.ballisticCoefficient,
                    onBallisticCoefficientChange = { onAction(AddEditProfileUiAction.BcChanged(it)) },
                    bcErrorMessage = bcErrorMessage,
                    velocityValue = uiState.velocityValue,
                    onVelocityValueChange = { onAction(AddEditProfileUiAction.VelocityChanged(it)) },
                    velocityErrorMessage = velocityErrorMessage,
                    isVelocityMps = uiState.isVelocityMps,
                    temperatureUnit = environmentTemperature.unit as com.eli.ballisticspec.core.model.TemperatureUnit,
                    isMvTempTableEnabled = uiState.isMvTempTableEnabled,
                    onToggleMvTempTable = { onAction(AddEditProfileUiAction.ToggleMvTempTable(it)) },
                    mvTempTable = uiState.mvTempTable,
                    onAddMvTempNode = { onAction(AddEditProfileUiAction.AddMvTempNode(it)) },
                    onRemoveMvTempNode = { onAction(AddEditProfileUiAction.RemoveMvTempNode(it)) },
                    onInfoClick = { onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.AMMUNITION_BALLISTICS)) }
                )

                BallisticSniperZeroSection(
                    zeroTemperatureCelsius = environmentTemperature.text,
                    temperatureUnit = environmentTemperature.symbol,
                    onZeroTemperatureChange = { onAction(AddEditProfileUiAction.EnvironmentTextChanged(
                        ProfileEnvironmentUnitEditor.Field.TEMPERATURE,
                        it, environmentTemperature.unit, environmentTemperature.generation)) },
                    zeroTemperatureErrorMessage = zeroTemperatureErrorMessage,
                    zeroPressureHpa = environmentPressure.text,
                    pressureUnit = environmentPressure.symbol,
                    onZeroPressureChange = { onAction(AddEditProfileUiAction.EnvironmentTextChanged(
                        ProfileEnvironmentUnitEditor.Field.PRESSURE,
                        it, environmentPressure.unit, environmentPressure.generation)) },
                    zeroPressureErrorMessage = zeroPressureErrorMessage,
                    zeroRelativeHumidityPercent = uiState.zeroRelativeHumidityPercent,
                    onZeroRelativeHumidityChange = { onAction(AddEditProfileUiAction.ZeroHumidityChanged(it)) },
                    zeroRelativeHumidityErrorMessage = zeroRelativeHumidityErrorMessage,
                    zeroPowderTempCelsius = environmentPowderTemperature.text,
                    powderTemperatureUnit = environmentPowderTemperature.symbol,
                    onZeroPowderTempChange = { onAction(AddEditProfileUiAction.EnvironmentTextChanged(
                        ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE,
                        it, environmentPowderTemperature.unit, environmentPowderTemperature.generation)) },
                    zeroPowderTempErrorMessage = zeroPowderTempErrorMessage,
                    zeroLookAngleDegrees = uiState.zeroLookAngleDegrees,
                    onZeroLookAngleChange = { onAction(AddEditProfileUiAction.ZeroLookAngleChanged(it)) },
                    zeroLookAngleErrorMessage = zeroLookAngleErrorMessage,
                    zeroAzimuthDegrees = uiState.zeroAzimuthDegrees,
                    onZeroAzimuthChange = { onAction(AddEditProfileUiAction.ZeroAzimuthChanged(it)) },
                    zeroAzimuthErrorMessage = zeroAzimuthErrorMessage,
                    zeroCrosswindMps = environmentCrosswind.text,
                    crosswindUnit = environmentCrosswind.symbol,
                    onZeroCrosswindChange = { onAction(AddEditProfileUiAction.EnvironmentTextChanged(
                        ProfileEnvironmentUnitEditor.Field.CROSSWIND,
                        it, environmentCrosswind.unit, environmentCrosswind.generation)) },
                    zeroCrosswindErrorMessage = zeroCrosswindErrorMessage,
                    zeroOffsetElevationCm = uiState.zeroOffsetElevationCm,
                    onZeroOffsetElevationChange = { onAction(AddEditProfileUiAction.ZeroOffsetElevationChanged(it)) },
                    zeroOffsetElevationErrorMessage = zeroOffsetElevationErrorMessage,
                    zeroOffsetWindageCm = uiState.zeroOffsetWindageCm,
                    onZeroOffsetWindageChange = { onAction(AddEditProfileUiAction.ZeroOffsetWindageChanged(it)) },
                    zeroOffsetWindageErrorMessage = zeroOffsetWindageErrorMessage,
                    zeroHeightInches = uiState.zeroHeightInches,
                    onZeroHeightChange = { onAction(AddEditProfileUiAction.ZeroHeightChanged(it)) },
                    zeroHeightErrorMessage = zeroHeightErrorMessage,
                    zeroHeightDirection = uiState.zeroHeightDirection,
                    onZeroHeightDirectionChange = { onAction(AddEditProfileUiAction.ZeroHeightDirectionChanged(it)) },
                    zeroOffsetInches = uiState.zeroOffsetInches,
                    onZeroOffsetChange = { onAction(AddEditProfileUiAction.ZeroOffsetChanged(it)) },
                    zeroOffsetErrorMessage = zeroOffsetErrorMessage,
                    zeroOffsetDirection = uiState.zeroOffsetDirection,
                    onZeroOffsetDirectionChange = { onAction(AddEditProfileUiAction.ZeroOffsetDirectionChanged(it)) },
                    twistDirection = uiState.twistDirection,
                    onTwistDirectionSelected = { onAction(AddEditProfileUiAction.TwistDirectionSelected(it)) },
                    bulletDimensionUnit = twist.unit,
                    barrelTwistInches = twist.text,
                    onBarrelTwistChange = { onAction(AddEditProfileUiAction.BulletDimensionTextChanged(
                        ProfileBulletDimensionEditor.Field.TWIST, it, twist.unit, twist.generation)) },
                    barrelTwistErrorMessage = barrelTwistErrorMessage,
                    bulletLengthInches = length.text,
                    onBulletLengthChange = { onAction(AddEditProfileUiAction.BulletDimensionTextChanged(
                        ProfileBulletDimensionEditor.Field.LENGTH, it, length.unit, length.generation)) },
                    bulletLengthErrorMessage = bulletLengthErrorMessage,
                    stabilityFactor = uiState.stabilityFactor,
                    stabilityClassification = uiState.stabilityClassification,
                    ssfElevation = uiState.ssfElevation,
                    onSsfElevationChange = { onAction(AddEditProfileUiAction.SsfElevationChanged(it)) },
                    ssfElevationErrorMessage = ssfElevationErrorMessage,
                    ssfWindage = uiState.ssfWindage,
                    onSsfWindageChange = { onAction(AddEditProfileUiAction.SsfWindageChanged(it)) },
                    ssfWindageErrorMessage = ssfWindageErrorMessage,
                    onInfoClick = { onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.SNIPER_ZERO)) }
                )

                BallisticNotesSection(
                    notes = uiState.notes,
                    onNotesChange = { onAction(AddEditProfileUiAction.NotesChanged(it)) },
                    notesErrorMessage = notesErrorMessage,
                    onInfoClick = { onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.NOTES)) }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        AddProfileModals(
            uiState = uiState,
            onAction = onAction,
            onTakeCameraPhoto = onTakeCameraPhoto,
            onPickGalleryPhoto = onPickGalleryPhoto,
            onNavigateBack = onNavigateBack
        )
    }
}
