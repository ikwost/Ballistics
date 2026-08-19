package com.eli.testai.ui.favorites

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Save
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
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.testai.core.designsystem.ui.components.BallisticSpecButton
import com.eli.testai.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.testai.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.testai.core.designsystem.ui.util.UiText
import com.eli.testai.core.ui.components.picker.BallisticPickerBottomSheet
import com.eli.testai.core.ui.displayName
import com.eli.testai.core.ui.label
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.ui.favorites.components.BallisticAmmunitionBallisticsSection
import com.eli.testai.ui.favorites.components.BallisticDistanceSection
import com.eli.testai.ui.favorites.components.BallisticFirearmPlatformSection
import com.eli.testai.ui.favorites.components.BallisticNotesSection
import com.eli.testai.ui.favorites.components.BallisticOpticsMountingSection
import com.eli.testai.ui.favorites.components.BallisticProfilePhotoHeader
import com.eli.testai.ui.favorites.components.BallisticSpecSectionExplanationBottomSheet
import com.eli.testai.ui.favorites.components.BallisticSpecSectionParamInfoItem
import com.eli.testai.ui.favorites.util.rememberProfileImageLaunchers
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProfileScreen(
    profileId: String? = null,
    activeCalibration: TargetCalibration? = null,
    onNavigateBack: () -> Unit,
    onProfileSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditProfileViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(profileId, activeCalibration) {
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(profileId, activeCalibration))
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
                        icon = Icons.Default.Save,
                        enabled = uiState.isSaveEnabled,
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
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                }
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            BallisticProfilePhotoHeader(
                selectedImageUri = uiState.selectedImageUri,
                onRequestImagePicker = { viewModel.onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(true)) },
                onRemoveImage = { viewModel.onAction(AddEditProfileUiAction.RemoveImage) }
            )

            BallisticFirearmPlatformSection(
                profileTitle = uiState.profileTitle,
                onTitleChange = { viewModel.onAction(AddEditProfileUiAction.TitleChanged(it)) },
                nameErrorMessage = nameErrorMessage,
                selectedGunType = uiState.selectedGunType,
                onGunTypePickerClick = { viewModel.onAction(AddEditProfileUiAction.SetGunTypePickerVisible(true)) },
                isMetric = uiState.isMetric,
                onToggleMetric = { viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem) },
                onInfoClick = { viewModel.onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.PROFILE_IDENTITY)) }
            )

            BallisticOpticsMountingSection(
                selectedCaliber = uiState.selectedCaliber,
                onCaliberPickerClick = { viewModel.onAction(AddEditProfileUiAction.SetCaliberPickerVisible(true)) },
                selectedTurret = uiState.selectedTurret,
                onTurretPickerClick = { viewModel.onAction(AddEditProfileUiAction.SetTurretPickerVisible(true)) },
                selectedRiser = uiState.selectedRiser,
                onRiserPickerClick = { viewModel.onAction(AddEditProfileUiAction.SetRiserPickerVisible(true)) },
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
                onAmmoPickerClick = { viewModel.onAction(AddEditProfileUiAction.SetAmmoPickerVisible(true)) },
                bulletGrain = uiState.bulletGrain,
                onBulletGrainChange = { viewModel.onAction(AddEditProfileUiAction.GrainChanged(it)) },
                grainErrorMessage = grainErrorMessage,
                ballisticCoefficient = uiState.ballisticCoefficient,
                onBallisticCoefficientChange = { viewModel.onAction(AddEditProfileUiAction.BcChanged(it)) },
                bcErrorMessage = bcErrorMessage,
                velocityValue = uiState.velocityValue,
                onVelocityValueChange = { viewModel.onAction(AddEditProfileUiAction.VelocityChanged(it)) },
                velocityErrorMessage = velocityErrorMessage,
                isVelocityMps = uiState.isVelocityMps,
                onToggleVelocityUnit = { viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(!uiState.isVelocityMps)) },
                onInfoClick = { viewModel.onAction(AddEditProfileUiAction.ShowSectionInfo(ProfileSectionInfo.AMMUNITION_BALLISTICS)) }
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

    // --- BottomSheet Pickers & Info ---

    val activeSectionInfo = uiState.activeSectionInfo
    if (activeSectionInfo != null) {
        val (titleStr, infoItems) = when (activeSectionInfo) {
            ProfileSectionInfo.PROFILE_IDENTITY -> {
                stringResource(R.string.section_profile_identity) to listOf(
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.profile_name_label),
                        description = UiText.StringResource(R.string.exp_profile_identity_desc)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.firearm_platform_label),
                        description = UiText.StringResource(R.string.exp_gun_type_what),
                        influence = UiText.StringResource(R.string.exp_gun_type_influence)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.unit_system),
                        description = UiText.StringResource(R.string.exp_unit_sys_what),
                        influence = UiText.StringResource(R.string.exp_unit_sys_influence)
                    )
                )
            }
            ProfileSectionInfo.OPTICS_MOUNTING -> {
                stringResource(R.string.section_optics_mounting) to listOf(
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_caliber),
                        description = UiText.StringResource(R.string.exp_caliber_what),
                        influence = UiText.StringResource(R.string.exp_caliber_influence)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_turret_clicks),
                        description = UiText.StringResource(R.string.exp_turret_what),
                        influence = UiText.StringResource(R.string.exp_turret_influence)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.riser_mount_label),
                        description = UiText.StringResource(R.string.exp_riser_what),
                        influence = UiText.StringResource(R.string.exp_riser_influence)
                    )
                )
            }
            ProfileSectionInfo.DISTANCE_RANGE -> {
                stringResource(R.string.section_distance_settings) to listOf(
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_target_distance),
                        description = UiText.StringResource(R.string.exp_target_dist_what),
                        influence = UiText.StringResource(R.string.exp_target_dist_influence)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.optic_zero_distance),
                        description = UiText.StringResource(R.string.exp_zero_dist_what),
                        influence = UiText.StringResource(R.string.exp_zero_dist_influence)
                    )
                )
            }
            ProfileSectionInfo.AMMUNITION_BALLISTICS -> {
                stringResource(R.string.section_ammunition_ballistics) to listOf(
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.quick_ammo_preset_label),
                        description = UiText.StringResource(R.string.exp_ammo_what),
                        influence = UiText.StringResource(R.string.exp_ammo_influence)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_bullet_grain),
                        description = UiText.StringResource(R.string.exp_bullet_grain_desc),
                        influence = UiText.StringResource(R.string.exp_bullet_grain_influence)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.ballistic_coefficient),
                        description = UiText.StringResource(R.string.exp_bc_desc),
                        influence = UiText.StringResource(R.string.exp_bc_influence)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.muzzle_velocity),
                        description = UiText.StringResource(R.string.exp_muzzle_velocity_desc),
                        influence = UiText.StringResource(R.string.exp_muzzle_velocity_influence)
                    )
                )
            }
            ProfileSectionInfo.NOTES -> {
                stringResource(R.string.section_notes) to listOf(
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_notes),
                        description = UiText.StringResource(R.string.exp_notes_desc)
                    )
                )
            }
        }

        BallisticSpecSectionExplanationBottomSheet(
            title = titleStr,
            items = infoItems,
            onDismiss = { viewModel.onAction(AddEditProfileUiAction.DismissSectionInfo) }
        )
    }

    if (uiState.showGunTypePicker) {
        BallisticPickerBottomSheet(
            title = stringResource(R.string.firearm_platform_label),
            items = GunTypePreset.entries,
            selectedItem = uiState.selectedGunType,
            itemLabel = { it.displayName },
            onOptionSelected = { viewModel.onAction(AddEditProfileUiAction.GunTypeSelected(it)) },
            onDismiss = { viewModel.onAction(AddEditProfileUiAction.SetGunTypePickerVisible(false)) }
        )
    }

    if (uiState.showCaliberPicker) {
        BallisticPickerBottomSheet(
            title = stringResource(R.string.label_caliber),
            items = CaliberPreset.entries,
            selectedItem = uiState.selectedCaliber,
            itemLabel = { it.displayName },
            onOptionSelected = { viewModel.onAction(AddEditProfileUiAction.CaliberSelected(it)) },
            onDismiss = { viewModel.onAction(AddEditProfileUiAction.SetCaliberPickerVisible(false)) }
        )
    }

    if (uiState.showTurretPicker) {
        BallisticPickerBottomSheet(
            title = stringResource(R.string.label_turret_clicks),
            items = TurretIncrement.entries,
            selectedItem = uiState.selectedTurret,
            itemLabel = { "${it.displayName} (${it.shortLabel})" },
            onOptionSelected = { viewModel.onAction(AddEditProfileUiAction.TurretSelected(it)) },
            onDismiss = { viewModel.onAction(AddEditProfileUiAction.SetTurretPickerVisible(false)) }
        )
    }

    if (uiState.showRiserPicker) {
        BallisticPickerBottomSheet(
            title = stringResource(R.string.riser_mount_label),
            items = RiserPreset.PRESETS,
            selectedItem = uiState.selectedRiser,
            itemLabel = { it.label },
            onOptionSelected = { viewModel.onAction(AddEditProfileUiAction.RiserSelected(it)) },
            onDismiss = { viewModel.onAction(AddEditProfileUiAction.SetRiserPickerVisible(false)) }
        )
    }

    if (uiState.showAmmoPicker) {
        BallisticPickerBottomSheet(
            title = stringResource(R.string.quick_ammo_preset_label),
            items = AmmoTrajectoryPreset.entries,
            selectedItem = uiState.selectedAmmoPreset ?: AmmoTrajectoryPreset.default(),
            itemLabel = { it.displayName },
            onOptionSelected = { viewModel.onAction(AddEditProfileUiAction.AmmoPresetSelected(it)) },
            onDismiss = { viewModel.onAction(AddEditProfileUiAction.SetAmmoPickerVisible(false)) }
        )
    }

    if (uiState.showImagePickerSheet) {
        BallisticSpecBottomSheet(
            onDismissRequest = { viewModel.onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(false)) },
            title = stringResource(R.string.add_picture)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BallisticSpecButton(
                        onClick = {
                            viewModel.onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(false))
                            imageLaunchers.onTakeCameraPhoto()
                        },
                        text = stringResource(R.string.take_photo_camera),
                        icon = Icons.Default.PhotoCamera,
                        variant = BallisticSpecButtonVariant.PRIMARY,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    )

                    BallisticSpecButton(
                        onClick = {
                            viewModel.onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(false))
                            imageLaunchers.onPickGalleryPhoto()
                        },
                        text = stringResource(R.string.pick_photo_gallery),
                        icon = Icons.Default.PhotoLibrary,
                        variant = BallisticSpecButtonVariant.SECONDARY,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    )
                }

                if (uiState.selectedImageUri != null) {
                    BallisticSpecButton(
                        onClick = {
                            viewModel.onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(false))
                            viewModel.onAction(AddEditProfileUiAction.RemoveImage)
                        },
                        text = stringResource(R.string.remove_target_photo),
                        icon = Icons.Default.RemoveCircleOutline,
                        variant = BallisticSpecButtonVariant.OUTLINED,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (uiState.showDiscardDialog) {
        BallisticSpecDialog(
            onDismissRequest = { viewModel.onAction(AddEditProfileUiAction.SetDiscardDialogVisible(false)) },
            title = stringResource(R.string.discard_changes_title),
            message = stringResource(R.string.discard_changes_message),
            confirmText = stringResource(R.string.delete),
            onConfirm = {
                viewModel.onAction(AddEditProfileUiAction.SetDiscardDialogVisible(false))
                onNavigateBack()
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { viewModel.onAction(AddEditProfileUiAction.SetDiscardDialogVisible(false)) }
        )
    }
}



