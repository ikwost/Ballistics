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
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProfileScreen(
    profileId: String? = null,
    onNavigateBack: () -> Unit,
    onProfileSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditProfileViewModel = koinViewModel(key = profileId ?: "new_profile")
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val environmentEditor by viewModel.environmentEditorState.collectAsStateWithLifecycle()
    val environmentTemperature = environmentEditor.getValue(ProfileEnvironmentUnitEditor.Field.TEMPERATURE)
    val environmentPressure = environmentEditor.getValue(ProfileEnvironmentUnitEditor.Field.PRESSURE)
    val environmentPowderTemperature = environmentEditor.getValue(ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE)
    val environmentCrosswind = environmentEditor.getValue(ProfileEnvironmentUnitEditor.Field.CROSSWIND)
    val dimensions by viewModel.bulletDimensionEditorState.collectAsStateWithLifecycle()
    val twist = dimensions.getValue(ProfileBulletDimensionEditor.Field.TWIST)
    val length = dimensions.getValue(ProfileBulletDimensionEditor.Field.LENGTH)
    val weightEditor by viewModel.bulletWeightEditorState.collectAsStateWithLifecycle()
    // Capture the represented pair for callbacks retained from this composition.
    val representedWeight = weightEditor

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

    val safeNavigateBack = {
        if (uiState.isModified) {
            viewModel.onAction(AddEditProfileUiAction.SetDiscardDialogVisible(true))
        } else {
            onNavigateBack()
        }
    }

    val imageLaunchers = rememberProfileImageLaunchers(onAction = viewModel::onAction)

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
                            onClick = { viewModel.onAction(AddEditProfileUiAction.SaveProfile) },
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
                    onRequestImagePicker = { viewModel.onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(true)) },
                    onRemoveImage = { viewModel.onAction(AddEditProfileUiAction.RemoveImage) }
                )

                BallisticFirearmPlatformSection(
                    profileTitle = uiState.profileTitle,
                    onTitleChange = { viewModel.onAction(AddEditProfileUiAction.TitleChanged(it)) },
                    nameErrorMessage = nameErrorMessage,
                    selectedGunType = uiState.selectedGunType,
                    onGunTypeSelected = { viewModel.onAction(AddEditProfileUiAction.GunTypeSelected(it)) },
                    isMetric = uiState.isMetric,
                    onToggleMetric = { viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem) },
                    onInfoClick = { viewModel.onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.PROFILE_IDENTITY)) }
                )

                BallisticOpticsMountingSection(
                    selectedCaliber = uiState.selectedCaliber,
                    onCaliberSelected = { viewModel.onAction(AddEditProfileUiAction.CaliberSelected(it)) },
                    selectedTurret = uiState.selectedTurret,
                    onTurretSelected = { viewModel.onAction(AddEditProfileUiAction.TurretSelected(it)) },
                    selectedRiser = uiState.selectedRiser,
                    onRiserSelected = { viewModel.onAction(AddEditProfileUiAction.RiserSelected(it)) },
                    onInfoClick = { viewModel.onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.OPTICS_MOUNTING)) }
                )

                BallisticDistanceSection(
                    distanceValue = uiState.distanceValue,
                    onDistanceValueChange = { viewModel.onAction(AddEditProfileUiAction.DistanceChanged(it)) },
                    distanceErrorMessage = distanceErrorMessage,
                    selectedDistanceUnit = uiState.selectedDistanceUnit,
                    zeroDistanceValue = uiState.zeroDistanceValue,
                    onZeroDistanceValueChange = { viewModel.onAction(AddEditProfileUiAction.ZeroDistanceChanged(it)) },
                    zeroDistanceErrorMessage = zeroDistanceErrorMessage,
                    onInfoClick = { viewModel.onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.DISTANCE_RANGE)) }
                )

                BallisticAmmunitionBallisticsSection(
                    selectedAmmoPreset = uiState.selectedAmmoPreset,
                    onAmmoPresetSelected = { viewModel.onAction(AddEditProfileUiAction.AmmoPresetSelected(it)) },
                    bulletGrain = representedWeight.text,
                    bulletWeightUnit = representedWeight.unit,
                    onBulletGrainChange = { viewModel.onAction(AddEditProfileUiAction.BulletWeightTextChanged(
                        it, representedWeight.unit, representedWeight.generation)) },
                    grainErrorMessage = grainErrorMessage,
                    ballisticCoefficient = uiState.ballisticCoefficient,
                    onBallisticCoefficientChange = { viewModel.onAction(AddEditProfileUiAction.BcChanged(it)) },
                    bcErrorMessage = bcErrorMessage,
                    velocityValue = uiState.velocityValue,
                    onVelocityValueChange = { viewModel.onAction(AddEditProfileUiAction.VelocityChanged(it)) },
                    velocityErrorMessage = velocityErrorMessage,
                    isVelocityMps = uiState.isVelocityMps,
                    temperatureUnit = environmentTemperature.unit as com.eli.ballisticspec.core.model.TemperatureUnit,
                    isMvTempTableEnabled = uiState.isMvTempTableEnabled,
                    onToggleMvTempTable = { viewModel.onAction(AddEditProfileUiAction.ToggleMvTempTable(it)) },
                    mvTempTable = uiState.mvTempTable,
                    onAddMvTempNode = { viewModel.onAction(AddEditProfileUiAction.AddMvTempNode(it)) },
                    onRemoveMvTempNode = { viewModel.onAction(AddEditProfileUiAction.RemoveMvTempNode(it)) },
                    onInfoClick = { viewModel.onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.AMMUNITION_BALLISTICS)) }
                )

                BallisticSniperZeroSection(
                    zeroTemperatureCelsius = environmentTemperature.text,
                    temperatureUnit = environmentTemperature.symbol,
                    onZeroTemperatureChange = { viewModel.onAction(AddEditProfileUiAction.EnvironmentTextChanged(
                        ProfileEnvironmentUnitEditor.Field.TEMPERATURE,
                        it, environmentTemperature.unit, environmentTemperature.generation)) },
                    zeroTemperatureErrorMessage = zeroTemperatureErrorMessage,
                    zeroPressureHpa = environmentPressure.text,
                    pressureUnit = environmentPressure.symbol,
                    onZeroPressureChange = { viewModel.onAction(AddEditProfileUiAction.EnvironmentTextChanged(
                        ProfileEnvironmentUnitEditor.Field.PRESSURE,
                        it, environmentPressure.unit, environmentPressure.generation)) },
                    zeroPressureErrorMessage = zeroPressureErrorMessage,
                    zeroRelativeHumidityPercent = uiState.zeroRelativeHumidityPercent,
                    onZeroRelativeHumidityChange = { viewModel.onAction(AddEditProfileUiAction.ZeroHumidityChanged(it)) },
                    zeroRelativeHumidityErrorMessage = zeroRelativeHumidityErrorMessage,
                    zeroPowderTempCelsius = environmentPowderTemperature.text,
                    powderTemperatureUnit = environmentPowderTemperature.symbol,
                    onZeroPowderTempChange = { viewModel.onAction(AddEditProfileUiAction.EnvironmentTextChanged(
                        ProfileEnvironmentUnitEditor.Field.POWDER_TEMPERATURE,
                        it, environmentPowderTemperature.unit, environmentPowderTemperature.generation)) },
                    zeroPowderTempErrorMessage = zeroPowderTempErrorMessage,
                    zeroLookAngleDegrees = uiState.zeroLookAngleDegrees,
                    onZeroLookAngleChange = { viewModel.onAction(AddEditProfileUiAction.ZeroLookAngleChanged(it)) },
                    zeroLookAngleErrorMessage = zeroLookAngleErrorMessage,
                    zeroAzimuthDegrees = uiState.zeroAzimuthDegrees,
                    onZeroAzimuthChange = { viewModel.onAction(AddEditProfileUiAction.ZeroAzimuthChanged(it)) },
                    zeroAzimuthErrorMessage = zeroAzimuthErrorMessage,
                    zeroCrosswindMps = environmentCrosswind.text,
                    crosswindUnit = environmentCrosswind.symbol,
                    onZeroCrosswindChange = { viewModel.onAction(AddEditProfileUiAction.EnvironmentTextChanged(
                        ProfileEnvironmentUnitEditor.Field.CROSSWIND,
                        it, environmentCrosswind.unit, environmentCrosswind.generation)) },
                    zeroCrosswindErrorMessage = zeroCrosswindErrorMessage,
                    zeroOffsetElevationCm = uiState.zeroOffsetElevationCm,
                    onZeroOffsetElevationChange = { viewModel.onAction(AddEditProfileUiAction.ZeroOffsetElevationChanged(it)) },
                    zeroOffsetElevationErrorMessage = zeroOffsetElevationErrorMessage,
                    zeroOffsetWindageCm = uiState.zeroOffsetWindageCm,
                    onZeroOffsetWindageChange = { viewModel.onAction(AddEditProfileUiAction.ZeroOffsetWindageChanged(it)) },
                    zeroOffsetWindageErrorMessage = zeroOffsetWindageErrorMessage,
                    zeroHeightInches = uiState.zeroHeightInches,
                    onZeroHeightChange = { viewModel.onAction(AddEditProfileUiAction.ZeroHeightChanged(it)) },
                    zeroHeightErrorMessage = zeroHeightErrorMessage,
                    zeroHeightDirection = uiState.zeroHeightDirection,
                    onZeroHeightDirectionChange = { viewModel.onAction(AddEditProfileUiAction.ZeroHeightDirectionChanged(it)) },
                    zeroOffsetInches = uiState.zeroOffsetInches,
                    onZeroOffsetChange = { viewModel.onAction(AddEditProfileUiAction.ZeroOffsetChanged(it)) },
                    zeroOffsetErrorMessage = zeroOffsetErrorMessage,
                    zeroOffsetDirection = uiState.zeroOffsetDirection,
                    onZeroOffsetDirectionChange = { viewModel.onAction(AddEditProfileUiAction.ZeroOffsetDirectionChanged(it)) },
                    twistDirection = uiState.twistDirection,
                    onTwistDirectionSelected = { viewModel.onAction(AddEditProfileUiAction.TwistDirectionSelected(it)) },
                    bulletDimensionUnit = twist.unit,
                    barrelTwistInches = twist.text,
                    onBarrelTwistChange = { viewModel.onAction(AddEditProfileUiAction.BulletDimensionTextChanged(
                        ProfileBulletDimensionEditor.Field.TWIST, it, twist.unit, twist.generation)) },
                    barrelTwistErrorMessage = barrelTwistErrorMessage,
                    bulletLengthInches = length.text,
                    onBulletLengthChange = { viewModel.onAction(AddEditProfileUiAction.BulletDimensionTextChanged(
                        ProfileBulletDimensionEditor.Field.LENGTH, it, length.unit, length.generation)) },
                    bulletLengthErrorMessage = bulletLengthErrorMessage,
                    stabilityFactor = uiState.stabilityFactor,
                    stabilityClassification = uiState.stabilityClassification,
                    ssfElevation = uiState.ssfElevation,
                    onSsfElevationChange = { viewModel.onAction(AddEditProfileUiAction.SsfElevationChanged(it)) },
                    ssfElevationErrorMessage = ssfElevationErrorMessage,
                    ssfWindage = uiState.ssfWindage,
                    onSsfWindageChange = { viewModel.onAction(AddEditProfileUiAction.SsfWindageChanged(it)) },
                    ssfWindageErrorMessage = ssfWindageErrorMessage,
                    onInfoClick = { viewModel.onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.SNIPER_ZERO)) }
                )

                BallisticNotesSection(
                    notes = uiState.notes,
                    onNotesChange = { viewModel.onAction(AddEditProfileUiAction.NotesChanged(it)) },
                    notesErrorMessage = notesErrorMessage,
                    onInfoClick = { viewModel.onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.NOTES)) }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        AddProfileModals(
            uiState = uiState,
            onAction = viewModel::onAction,
            onTakeCameraPhoto = imageLaunchers.onTakeCameraPhoto,
            onPickGalleryPhoto = imageLaunchers.onPickGalleryPhoto,
            onNavigateBack = onNavigateBack
        )
    }
}
