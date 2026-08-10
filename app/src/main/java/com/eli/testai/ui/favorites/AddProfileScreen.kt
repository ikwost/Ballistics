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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import com.eli.testai.R
import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.ui.components.picker.ActionListBottomSheet
import com.eli.testai.ui.components.picker.BottomSheetActionItem
import com.eli.testai.ui.components.picker.PickerBottomSheet
import com.eli.testai.ui.favorites.components.AmmunitionBallisticsSection
import com.eli.testai.ui.favorites.components.DistanceEnvironmentSection
import com.eli.testai.ui.favorites.components.FirearmPlatformSection
import com.eli.testai.ui.favorites.components.OpticsMountingSection
import com.eli.testai.ui.favorites.components.ProfilePhotoHeader
import com.eli.testai.util.TargetImageFileHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProfileScreen(
    editingProfile: TargetAnalysisEntity? = null,
    activeCalibration: TargetCalibration? = null,
    onNavigateBack: () -> Unit,
    onProfileSaved: () -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val isEditing = editingProfile != null
    val context = LocalContext.current

    // State Tracking & Unsaved Changes Detection
    var isModified by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    // Intercept Back Press for Unsaved Changes
    BackHandler(enabled = isModified) {
        showDiscardDialog = true
    }

    val safeNavigateBack = {
        if (isModified) {
            showDiscardDialog = true
        } else {
            onNavigateBack()
        }
    }

    var selectedImageUri by remember { mutableStateOf(editingProfile?.imageUri) }
    var showImagePickerSheet by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            tempCameraUri?.let { uri ->
                selectedImageUri = uri.toString()
                isModified = true
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { sourceUri: Uri? ->
        sourceUri?.let { uri ->
            scope.launch {
                val cachedUri = TargetImageFileHelper.copyUriToCacheFile(context, uri, "profile_photo_")
                selectedImageUri = cachedUri.toString()
                isModified = true
            }
        }
    }

    val fallbackGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { sourceUri: Uri? ->
        sourceUri?.let { uri ->
            scope.launch {
                val cachedUri = TargetImageFileHelper.copyUriToCacheFile(context, uri, "profile_photo_")
                selectedImageUri = cachedUri.toString()
                isModified = true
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

    // Pre-fill state from editing profile OR active calibration defaults
    var profileTitle by remember {
        mutableStateOf(editingProfile?.title ?: activeCalibration?.metadata?.rifleName ?: "")
    }
    var selectedGunType by remember {
        mutableStateOf(
            editingProfile?.let { entity -> GunTypePreset.entries.find { it.name == entity.gunTypeName } }
                ?: activeCalibration?.gunType
                ?: GunTypePreset.default()
        )
    }
    var selectedCaliber by remember {
        mutableStateOf(
            CaliberPreset.entries.find { it.displayName == editingProfile?.caliberName }
                ?: activeCalibration?.caliber
                ?: selectedGunType.defaultCaliber
        )
    }
    var selectedTurret by remember {
        mutableStateOf(
            editingProfile?.let { TurretIncrement.fromString(it.turretIncrementName) }
                ?: activeCalibration?.turretIncrement
                ?: selectedGunType.defaultTurret
        )
    }
    var selectedRiser by remember {
        mutableStateOf(
            editingProfile?.let { entity -> RiserPreset.PRESETS.find { kotlin.math.abs(it.heightInches - entity.riserHeightInches) < 0.01f } }
                ?: RiserPreset.PRESETS.first()
        )
    }
    var selectedAmmoPreset by remember { mutableStateOf<AmmoTrajectoryPreset?>(null) }
    var bulletGrain by remember {
        mutableStateOf(editingProfile?.bulletGrain ?: activeCalibration?.metadata?.bulletGrain ?: "")
    }

    var isVelocityMps by remember { mutableStateOf(false) }
    var velocityValue by remember {
        mutableStateOf(editingProfile?.velocityFps ?: activeCalibration?.metadata?.velocityFps ?: "")
    }

    var ballisticCoefficient by remember {
        mutableStateOf(editingProfile?.ballisticCoefficient?.toString() ?: "0.243")
    }
    var distanceValue by remember {
        mutableStateOf(editingProfile?.distanceYards?.toInt()?.toString() ?: activeCalibration?.distanceValue?.toInt()?.toString() ?: "100")
    }
    var selectedDistanceUnit by remember {
        mutableStateOf(activeCalibration?.distanceUnit ?: DistanceUnit.YARDS)
    }
    var zeroDistanceValue by remember {
        mutableStateOf(editingProfile?.zeroDistanceYards?.toInt()?.toString() ?: activeCalibration?.zeroDistanceValue?.toInt()?.toString() ?: "100")
    }
    var selectedUnit by remember {
        mutableStateOf(
            MeasurementUnit.entries.find { it.name == editingProfile?.unitSymbol }
                ?: activeCalibration?.unit
                ?: MeasurementUnit.INCHES
        )
    }
    var notes by remember {
        mutableStateOf(editingProfile?.notes ?: activeCalibration?.metadata?.weatherNotes ?: "")
    }

    var nameErrorMessage by remember { mutableStateOf<String?>(null) }

    // BottomSheet Picker Active States
    var showGunTypePicker by remember { mutableStateOf(false) }
    var showCaliberPicker by remember { mutableStateOf(false) }
    var showTurretPicker by remember { mutableStateOf(false) }
    var showRiserPicker by remember { mutableStateOf(false) }
    var showAmmoPicker by remember { mutableStateOf(false) }

    fun calculateTotalSightHeight(): Float {
        return selectedGunType.baseSightHeightInches + selectedRiser.heightInches
    }

    fun handleSave() {
        scope.launch {
            val dist = distanceValue.toFloatOrNull() ?: 100f
            val zeroDist = zeroDistanceValue.toFloatOrNull() ?: dist
            val bc = ballisticCoefficient.toFloatOrNull() ?: 0.243f

            val rawVel = velocityValue.toFloatOrNull() ?: 0f
            val finalVelocityFps = if (isVelocityMps && rawVel > 0f) {
                (rawVel * 3.28084f).toInt().toString()
            } else {
                velocityValue
            }

            val input = ProfileInput(
                id = editingProfile?.id,
                title = profileTitle,
                distanceYards = dist,
                caliberName = selectedCaliber.displayName,
                unitSymbol = selectedUnit.name,
                turretIncrementName = selectedTurret.name,
                rifleName = profileTitle,
                bulletGrain = bulletGrain,
                velocityFps = finalVelocityFps,
                gunTypeName = selectedGunType.name,
                riserHeightInches = selectedRiser.heightInches,
                zeroDistanceYards = zeroDist,
                ballisticCoefficient = bc,
                notes = notes,
                imageUri = selectedImageUri
            )

            val saveResult = viewModel.saveProfile(input)

            when (saveResult) {
                is Result.Success -> {
                    nameErrorMessage = null
                    isModified = false
                    onProfileSaved()
                }
                is Result.Error -> {
                    nameErrorMessage = context.getString(saveResult.error.messageResId)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) stringResource(R.string.edit_profile_title) else stringResource(R.string.add_profile_title),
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
                        onClick = { handleSave() },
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
                            text = if (isEditing) stringResource(R.string.btn_save_changes) else stringResource(R.string.btn_save_profile),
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
                selectedImageUri = selectedImageUri,
                onRequestImagePicker = { showImagePickerSheet = true },
                onRemoveImage = {
                    selectedImageUri = null
                    isModified = true
                }
            )

            FirearmPlatformSection(
                profileTitle = profileTitle,
                onTitleChange = {
                    profileTitle = it
                    nameErrorMessage = null
                    isModified = true
                },
                nameErrorMessage = nameErrorMessage,
                selectedGunType = selectedGunType,
                onGunTypePickerClick = { showGunTypePicker = true }
            )

            OpticsMountingSection(
                selectedCaliber = selectedCaliber,
                onCaliberPickerClick = { showCaliberPicker = true },
                selectedTurret = selectedTurret,
                onTurretPickerClick = { showTurretPicker = true },
                selectedRiser = selectedRiser,
                onRiserPickerClick = { showRiserPicker = true },
                totalSightHeightInches = calculateTotalSightHeight()
            )

            AmmunitionBallisticsSection(
                selectedAmmoPreset = selectedAmmoPreset,
                onAmmoPickerClick = { showAmmoPicker = true },
                bulletGrain = bulletGrain,
                onBulletGrainChange = {
                    bulletGrain = it
                    isModified = true
                },
                ballisticCoefficient = ballisticCoefficient,
                onBallisticCoefficientChange = {
                    ballisticCoefficient = it
                    isModified = true
                },
                velocityValue = velocityValue,
                onVelocityValueChange = {
                    velocityValue = it
                    isModified = true
                },
                isVelocityMps = isVelocityMps,
                onVelocityMpsToggle = { toMps ->
                    val velNum = velocityValue.toFloatOrNull()
                    if (toMps && !isVelocityMps && velNum != null) {
                        velocityValue = (velNum / 3.28084f).toInt().toString()
                    } else if (!toMps && isVelocityMps && velNum != null) {
                        velocityValue = (velNum * 3.28084f).toInt().toString()
                    }
                    isVelocityMps = toMps
                    isModified = true
                }
            )

            DistanceEnvironmentSection(
                distanceValue = distanceValue,
                onDistanceValueChange = {
                    distanceValue = it
                    isModified = true
                },
                selectedDistanceUnit = selectedDistanceUnit,
                onDistanceUnitChange = {
                    selectedDistanceUnit = it
                    isModified = true
                },
                zeroDistanceValue = zeroDistanceValue,
                onZeroDistanceValueChange = {
                    zeroDistanceValue = it
                    isModified = true
                },
                selectedUnit = selectedUnit,
                onUnitChange = {
                    selectedUnit = it
                    isModified = true
                },
                notes = notes,
                onNotesChange = {
                    notes = it
                    isModified = true
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // --- BottomSheet Pickers ---

    if (showGunTypePicker) {
        PickerBottomSheet(
            title = stringResource(R.string.firearm_platform_label),
            items = GunTypePreset.entries,
            selectedItem = selectedGunType,
            itemLabel = { it.displayName },
            onOptionSelected = { preset ->
                selectedGunType = preset
                if (selectedCaliber == CaliberPreset.default()) {
                    selectedCaliber = preset.defaultCaliber
                }
                if (selectedTurret == TurretIncrement.MOA_QUARTER) {
                    selectedTurret = preset.defaultTurret
                }
                isModified = true
                showGunTypePicker = false
            },
            onDismiss = { showGunTypePicker = false }
        )
    }

    if (showCaliberPicker) {
        PickerBottomSheet(
            title = stringResource(R.string.label_caliber),
            items = CaliberPreset.entries,
            selectedItem = selectedCaliber,
            itemLabel = { it.displayName },
            onOptionSelected = { caliber ->
                selectedCaliber = caliber
                isModified = true
                showCaliberPicker = false
            },
            onDismiss = { showCaliberPicker = false }
        )
    }

    if (showTurretPicker) {
        PickerBottomSheet(
            title = stringResource(R.string.label_turret_clicks),
            items = TurretIncrement.entries,
            selectedItem = selectedTurret,
            itemLabel = { "${it.displayName} (${it.shortLabel})" },
            onOptionSelected = { turret ->
                selectedTurret = turret
                isModified = true
                showTurretPicker = false
            },
            onDismiss = { showTurretPicker = false }
        )
    }

    if (showRiserPicker) {
        PickerBottomSheet(
            title = stringResource(R.string.riser_mount_label),
            items = RiserPreset.PRESETS,
            selectedItem = selectedRiser,
            itemLabel = { it.label },
            onOptionSelected = { riser ->
                selectedRiser = riser
                isModified = true
                showRiserPicker = false
            },
            onDismiss = { showRiserPicker = false }
        )
    }

    if (showAmmoPicker) {
        PickerBottomSheet(
            title = stringResource(R.string.quick_ammo_preset_label),
            items = AmmoTrajectoryPreset.entries,
            selectedItem = selectedAmmoPreset ?: AmmoTrajectoryPreset.default(),
            itemLabel = { it.displayName },
            onOptionSelected = { preset ->
                selectedAmmoPreset = preset
                selectedCaliber = preset.defaultCaliber
                velocityValue = if (isVelocityMps) preset.defaultMuzzleVelocityMps.toInt().toString() else preset.defaultMuzzleVelocityFps.toInt().toString()
                ballisticCoefficient = preset.defaultBCG1.toString()
                isModified = true
                showAmmoPicker = false
            },
            onDismiss = { showAmmoPicker = false }
        )
    }

    if (showImagePickerSheet) {
        val photoActions = buildList {
            add(
                BottomSheetActionItem(
                    title = stringResource(R.string.take_photo_camera),
                    icon = Icons.Default.PhotoCamera,
                    onClick = {
                        showImagePickerSheet = false
                        onTakeCameraPhoto()
                    }
                )
            )
            add(
                BottomSheetActionItem(
                    title = stringResource(R.string.pick_photo_gallery),
                    icon = Icons.Default.PhotoLibrary,
                    onClick = {
                        showImagePickerSheet = false
                        onPickGalleryPhoto()
                    }
                )
            )
            if (selectedImageUri != null) {
                add(
                    BottomSheetActionItem(
                        title = stringResource(R.string.remove_target_photo),
                        icon = Icons.Default.RemoveCircleOutline,
                        isDestructive = true,
                        onClick = {
                            selectedImageUri = null
                            isModified = true
                            showImagePickerSheet = false
                        }
                    )
                )
            }
        }

        ActionListBottomSheet(
            title = stringResource(R.string.target_photo_options),
            actions = photoActions,
            onDismiss = { showImagePickerSheet = false }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard Unsaved Changes?") },
            text = { Text("You have unsaved edits in this profile. Are you sure you want to leave without saving?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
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
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        )
    }
}
