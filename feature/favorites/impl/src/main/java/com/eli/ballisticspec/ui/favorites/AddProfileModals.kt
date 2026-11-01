package com.eli.ballisticspec.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.ui.favorites.components.BallisticSpecSectionExplanationBottomSheet
import com.eli.ballisticspec.ui.favorites.components.BallisticSpecSectionParamInfoItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddProfileModals(
    uiState: AddEditProfileUiState,
    onAction: (AddEditProfileUiAction) -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onNavigateBack: () -> Unit
) {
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
            ProfileSectionInfo.SNIPER_ZERO -> {
                stringResource(R.string.section_sniper_zeroing) to listOf(
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.exp_sniper_zero_title),
                        description = UiText.StringResource(R.string.exp_sniper_zero_desc)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.zero_atmosphere_header),
                        description = UiText.StringResource(R.string.exp_zero_env_desc)
                    ),
                    BallisticSpecSectionParamInfoItem(
                        title = UiText.StringResource(R.string.zero_offsets_header),
                        description = UiText.StringResource(R.string.exp_zero_offsets_desc)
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
            onDismiss = { onAction(AddEditProfileUiAction.DismissSectionInfo) }
        )
    }

    if (uiState.showImagePickerSheet) {
        BallisticSpecBottomSheet(
            onDismissRequest = { onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(false)) },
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
                            onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(false))
                            onTakeCameraPhoto()
                        },
                        text = stringResource(R.string.take_photo_camera),
                        icon = BallisticIcons.PhotoCamera,
                        variant = BallisticSpecButtonVariant.PRIMARY,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    )

                    BallisticSpecButton(
                        onClick = {
                            onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(false))
                            onPickGalleryPhoto()
                        },
                        text = stringResource(R.string.pick_photo_gallery),
                        icon = BallisticIcons.PhotoLibrary,
                        variant = BallisticSpecButtonVariant.SECONDARY,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    )
                }

                if (uiState.selectedImageUri != null) {
                    BallisticSpecButton(
                        onClick = {
                            onAction(AddEditProfileUiAction.SetImagePickerSheetVisible(false))
                            onAction(AddEditProfileUiAction.RemoveImage)
                        },
                        text = stringResource(R.string.remove_target_photo),
                        icon = BallisticIcons.RemoveCircle,
                        variant = BallisticSpecButtonVariant.OUTLINED,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (uiState.showDiscardDialog) {
        BallisticSpecDialog(
            onDismissRequest = { onAction(AddEditProfileUiAction.SetDiscardDialogVisible(false)) },
            title = stringResource(R.string.discard_changes_title),
            icon = BallisticIcons.Warning,
            message = stringResource(R.string.discard_changes_message),
            confirmText = stringResource(R.string.action_discard),
            onConfirm = {
                onAction(AddEditProfileUiAction.SetDiscardDialogVisible(false))
                onAction(AddEditProfileUiAction.DiscardDraft)
                onNavigateBack()
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { onAction(AddEditProfileUiAction.SetDiscardDialogVisible(false)) }
        )
    }
}
