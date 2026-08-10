package com.eli.testai.ui.favorites

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.R
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.ui.components.picker.PickerBottomSheet
import com.eli.testai.ui.favorites.components.AmmunitionBallisticsSection
import com.eli.testai.ui.favorites.components.DistanceSection
import com.eli.testai.ui.favorites.components.FirearmPlatformSection
import com.eli.testai.ui.favorites.components.NotesSection
import com.eli.testai.ui.favorites.components.OpticsMountingSection
import com.eli.testai.ui.favorites.components.ProfilePhotoHeader
import com.eli.testai.ui.favorites.components.SectionExplanationBottomSheet
import com.eli.testai.ui.favorites.components.SectionParamInfoItem
import com.eli.testai.ui.util.UiText
import com.eli.testai.util.TargetImageFileHelper
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProfileScreen(
    editingProfile: ShootingProfile? = null,
    activeCalibration: TargetCalibration? = null,
    onNavigateBack: () -> Unit,
    onProfileSaved: () -> Unit,
    viewModel: AddEditProfileViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(editingProfile, activeCalibration) {
        viewModel.initWithProfile(editingProfile, activeCalibration)
    }

    LaunchedEffect(Unit) {
        viewModel.saveSuccessEvent.collectLatest {
            val title = uiState.profileTitle
            val msg = context.getString(R.string.msg_profile_saved, title)
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            onProfileSaved()
        }
    }

    // Intercept Back Press for Unsaved Changes
    BackHandler(enabled = uiState.isModified) {
        viewModel.setDiscardDialogVisible(true)
    }

    val safeNavigateBack = {
        if (uiState.isModified) {
            viewModel.setDiscardDialogVisible(true)
        } else {
            onNavigateBack()
        }
    }

    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            tempCameraUri?.let { uri ->
                viewModel.onImageUriSelected(uri.toString())
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { sourceUri: Uri? ->
        sourceUri?.let { uri ->
            scope.launch {
                val cachedUri = TargetImageFileHelper.copyUriToCacheFile(context, uri, "profile_photo_")
                viewModel.onImageUriSelected(cachedUri.toString())
            }
        }
    }

    val fallbackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { sourceUri: Uri? ->
        sourceUri?.let { uri ->
            scope.launch {
                val cachedUri = TargetImageFileHelper.copyUriToCacheFile(context, uri, "profile_photo_")
                viewModel.onImageUriSelected(cachedUri.toString())
            }
        }
    }

    val onTakeCameraPhoto = {
        TargetImageFileHelper.createCameraTempUri(context)?.let { (photoFile, photoUri) ->
            tempCameraUri = Uri.fromFile(photoFile)
            cameraLauncher.launch(photoUri)
        }
    }

    val onPickGalleryPhoto = {
        try {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: Exception) {
            try {
                fallbackGalleryLauncher.launch("image/*")
            } catch (_: Exception) {}
        }
    }

    val nameErrorMessage = uiState.nameErrorResId?.let { stringResource(it) }
    val grainErrorMessage = uiState.grainErrorResId?.let { stringResource(it) }
    val bcErrorMessage = uiState.bcErrorResId?.let { stringResource(it) }
    val velocityErrorMessage = uiState.velocityErrorResId?.let { stringResource(it) }
    val distanceErrorMessage = uiState.distanceErrorResId?.let { stringResource(it) }
    val zeroDistanceErrorMessage = uiState.zeroDistanceErrorResId?.let { stringResource(it) }
    val notesErrorMessage = uiState.notesErrorResId?.let { stringResource(it) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditing) stringResource(R.string.edit_profile_title) else stringResource(R.string.add_profile_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { safeNavigateBack() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_undo_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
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
                    Button(
                        onClick = { viewModel.saveProfile() },
                        enabled = uiState.isSaveEnabled,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isEditing) stringResource(R.string.btn_save_changes) else stringResource(R.string.btn_save_profile),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            ProfilePhotoHeader(
                selectedImageUri = uiState.selectedImageUri,
                onRequestImagePicker = { viewModel.setImagePickerSheetVisible(true) },
                onRemoveImage = { viewModel.onRemoveImage() }
            )

            FirearmPlatformSection(
                profileTitle = uiState.profileTitle,
                onTitleChange = viewModel::onTitleChanged,
                nameErrorMessage = nameErrorMessage,
                selectedGunType = uiState.selectedGunType,
                onGunTypePickerClick = { viewModel.setGunTypePickerVisible(true) },
                isMetric = uiState.isMetric,
                onToggleMetric = viewModel::toggleMetricSystem,
                onInfoClick = { viewModel.showSectionInfo(ProfileSectionInfo.PROFILE_IDENTITY) }
            )

            OpticsMountingSection(
                selectedCaliber = uiState.selectedCaliber,
                onCaliberPickerClick = { viewModel.setCaliberPickerVisible(true) },
                selectedTurret = uiState.selectedTurret,
                onTurretPickerClick = { viewModel.setTurretPickerVisible(true) },
                selectedRiser = uiState.selectedRiser,
                onRiserPickerClick = { viewModel.setRiserPickerVisible(true) },
                onInfoClick = { viewModel.showSectionInfo(ProfileSectionInfo.OPTICS_MOUNTING) }
            )

            DistanceSection(
                distanceValue = uiState.distanceValue,
                onDistanceValueChange = viewModel::onDistanceChanged,
                distanceErrorMessage = distanceErrorMessage,
                selectedDistanceUnit = uiState.selectedDistanceUnit,
                zeroDistanceValue = uiState.zeroDistanceValue,
                onZeroDistanceValueChange = viewModel::onZeroDistanceChanged,
                zeroDistanceErrorMessage = zeroDistanceErrorMessage,
                onInfoClick = { viewModel.showSectionInfo(ProfileSectionInfo.DISTANCE_RANGE) }
            )

            AmmunitionBallisticsSection(
                selectedAmmoPreset = uiState.selectedAmmoPreset,
                onAmmoPickerClick = { viewModel.setAmmoPickerVisible(true) },
                bulletGrain = uiState.bulletGrain,
                onBulletGrainChange = viewModel::onGrainChanged,
                grainErrorMessage = grainErrorMessage,
                ballisticCoefficient = uiState.ballisticCoefficient,
                onBallisticCoefficientChange = viewModel::onBcChanged,
                bcErrorMessage = bcErrorMessage,
                velocityValue = uiState.velocityValue,
                onVelocityValueChange = viewModel::onVelocityChanged,
                velocityErrorMessage = velocityErrorMessage,
                isVelocityMps = uiState.isVelocityMps,
                onInfoClick = { viewModel.showSectionInfo(ProfileSectionInfo.AMMUNITION_BALLISTICS) }
            )

            NotesSection(
                notes = uiState.notes,
                onNotesChange = viewModel::onNotesChanged,
                notesErrorMessage = notesErrorMessage,
                onInfoClick = { viewModel.showSectionInfo(ProfileSectionInfo.NOTES) }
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
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.profile_name_label),
                        description = UiText.DynamicString("A unique name identifier for this firearm and ammunition setup in your saved favorites list.")
                    ),
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.firearm_platform_label),
                        description = UiText.StringResource(R.string.exp_gun_type_what),
                        influence = UiText.StringResource(R.string.exp_gun_type_influence)
                    ),
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.unit_system),
                        description = UiText.StringResource(R.string.exp_unit_sys_what),
                        influence = UiText.StringResource(R.string.exp_unit_sys_influence)
                    )
                )
            }
            ProfileSectionInfo.OPTICS_MOUNTING -> {
                stringResource(R.string.section_optics_mounting) to listOf(
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_caliber),
                        description = UiText.StringResource(R.string.exp_caliber_what),
                        influence = UiText.StringResource(R.string.exp_caliber_influence)
                    ),
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_turret_clicks),
                        description = UiText.StringResource(R.string.exp_turret_what),
                        influence = UiText.StringResource(R.string.exp_turret_influence)
                    ),
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.riser_mount_label),
                        description = UiText.StringResource(R.string.exp_riser_what),
                        influence = UiText.StringResource(R.string.exp_riser_influence)
                    )
                )
            }
            ProfileSectionInfo.DISTANCE_RANGE -> {
                stringResource(R.string.section_distance_settings) to listOf(
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_target_distance),
                        description = UiText.StringResource(R.string.exp_target_dist_what),
                        influence = UiText.StringResource(R.string.exp_target_dist_influence)
                    ),
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.optic_zero_distance),
                        description = UiText.StringResource(R.string.exp_zero_dist_what),
                        influence = UiText.StringResource(R.string.exp_zero_dist_influence)
                    )
                )
            }
            ProfileSectionInfo.AMMUNITION_BALLISTICS -> {
                stringResource(R.string.section_ammunition_ballistics) to listOf(
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.quick_ammo_preset_label),
                        description = UiText.StringResource(R.string.exp_ammo_what),
                        influence = UiText.StringResource(R.string.exp_ammo_influence)
                    ),
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_bullet_grain),
                        description = UiText.DynamicString("The total mass of the bullet projectile measured in grains (1 grain = 1/7000 lb)."),
                        influence = UiText.DynamicString("Determines recoil, projectile momentum, kinetic energy, and flight stability.")
                    ),
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.ballistic_coefficient),
                        description = UiText.DynamicString("Aerodynamic efficiency rating (G1 drag model) of the projectile against atmospheric drag."),
                        influence = UiText.DynamicString("Higher BC projectiles maintain speed better and experience less trajectory drop and wind drift.")
                    ),
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.muzzle_velocity),
                        description = UiText.DynamicString("Initial velocity of the projectile upon exiting the gun barrel (FPS or m/s)."),
                        influence = UiText.DynamicString("Directly affects bullet flight time, drop trajectory curvature, and impact energy.")
                    )
                )
            }
            ProfileSectionInfo.NOTES -> {
                stringResource(R.string.section_notes) to listOf(
                    SectionParamInfoItem(
                        title = UiText.StringResource(R.string.label_notes),
                        description = UiText.DynamicString("Custom notes (up to 300 characters) for recording weather conditions, handload details, optic settings, or zero observations.")
                    )
                )
            }
        }

        SectionExplanationBottomSheet(
            title = titleStr,
            items = infoItems,
            onDismiss = { viewModel.dismissSectionInfo() }
        )
    }

    if (uiState.showGunTypePicker) {
        PickerBottomSheet(
            title = stringResource(R.string.firearm_platform_label),
            items = GunTypePreset.entries,
            selectedItem = uiState.selectedGunType,
            itemLabel = { it.displayName },
            onOptionSelected = viewModel::onGunTypeSelected,
            onDismiss = { viewModel.setGunTypePickerVisible(false) }
        )
    }

    if (uiState.showCaliberPicker) {
        PickerBottomSheet(
            title = stringResource(R.string.label_caliber),
            items = CaliberPreset.entries,
            selectedItem = uiState.selectedCaliber,
            itemLabel = { it.displayName },
            onOptionSelected = viewModel::onCaliberSelected,
            onDismiss = { viewModel.setCaliberPickerVisible(false) }
        )
    }

    if (uiState.showTurretPicker) {
        PickerBottomSheet(
            title = stringResource(R.string.label_turret_clicks),
            items = TurretIncrement.entries,
            selectedItem = uiState.selectedTurret,
            itemLabel = { "${it.displayName} (${it.shortLabel})" },
            onOptionSelected = viewModel::onTurretSelected,
            onDismiss = { viewModel.setTurretPickerVisible(false) }
        )
    }

    if (uiState.showRiserPicker) {
        PickerBottomSheet(
            title = stringResource(R.string.riser_mount_label),
            items = RiserPreset.PRESETS,
            selectedItem = uiState.selectedRiser,
            itemLabel = { it.label },
            onOptionSelected = viewModel::onRiserSelected,
            onDismiss = { viewModel.setRiserPickerVisible(false) }
        )
    }

    if (uiState.showAmmoPicker) {
        PickerBottomSheet(
            title = stringResource(R.string.quick_ammo_preset_label),
            items = AmmoTrajectoryPreset.entries,
            selectedItem = uiState.selectedAmmoPreset ?: AmmoTrajectoryPreset.default(),
            itemLabel = { it.displayName },
            onOptionSelected = viewModel::onAmmoPresetSelected,
            onDismiss = { viewModel.setAmmoPickerVisible(false) }
        )
    }

    if (uiState.showImagePickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setImagePickerSheetVisible(false) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.setImagePickerSheetVisible(false)
                            onTakeCameraPhoto()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.take_photo_camera),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            viewModel.setImagePickerSheetVisible(false)
                            onPickGalleryPhoto()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.pick_photo_gallery),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (uiState.selectedImageUri != null) {
                    OutlinedButton(
                        onClick = {
                            viewModel.setImagePickerSheetVisible(false)
                            viewModel.onRemoveImage()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RemoveCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.remove_target_photo),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (uiState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setDiscardDialogVisible(false) },
            title = { Text(stringResource(R.string.discard_changes_title)) },
            text = { Text(stringResource(R.string.discard_changes_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setDiscardDialogVisible(false)
                        onNavigateBack()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setDiscardDialogVisible(false) }) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        )
    }
}
