package com.eli.testai.shottimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.ui.components.picker.BallisticSpecPickerField
import com.eli.testai.core.ui.mapper.displayName
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

private val GunTypes = GunTypePreset.entries.toImmutableList()
private val CaliberPresets = CaliberPreset.entries.toImmutableList()

@Composable
fun ProfileSelectionDialog(
    availableProfiles: ImmutableList<ShootingProfile>,
    currentRifleName: String?,
    onSelectGunTypePreset: (GunTypePreset) -> Unit,
    onSetCustomRifle: (name: String, caliber: String) -> Unit,
    onSelectProfile: (ShootingProfile) -> Unit,
    onClearSelection: () -> Unit,
    onNavigateToFavorites: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedGunType by rememberSaveable { mutableStateOf(GunTypePreset.AR15) }
    var selectedCaliber by rememberSaveable { mutableStateOf(CaliberPreset.CAL_223_REM) }
    var customRifleInput by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = BallisticIcons.Adjust,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.shot_timer_choose_firearm_title), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.shot_timer_tab_presets), style = MaterialTheme.typography.labelMedium) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.shot_timer_tab_custom), style = MaterialTheme.typography.labelMedium) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text(stringResource(R.string.shot_timer_tab_profiles, availableProfiles.size), style = MaterialTheme.typography.labelMedium) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (selectedTab) {
                    0 -> {
                        // Presets List
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(
                                items = GunTypePreset.entries,
                                key = { it.name },
                                contentType = { "gun_type_preset_item" }
                            ) { preset ->
                                val presetName = when (preset) {
                                    GunTypePreset.AR15 -> "AR-15 / M4"
                                    GunTypePreset.AR10 -> "AR-10 / SR-25"
                                    GunTypePreset.BOLT_ACTION -> "Bolt-Action Precision"
                                    GunTypePreset.AK47 -> "AK-47 / AKM"
                                    GunTypePreset.HANDGUN -> "Handgun / Pistol"
                                    GunTypePreset.HANDGUN_RMR -> "Handgun + RDS"
                                    GunTypePreset.PCC -> "Pistol Caliber Carbine"
                                    GunTypePreset.RIMFIRE -> "Rimfire .22 LR"
                                    GunTypePreset.SHOTGUN_SLUG -> "Shotgun"
                                }
                                val caliberName = preset.defaultCaliber.name.replace("CAL_", "").replace("_", " ")
                                val isSelected = currentRifleName == presetName

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectGunTypePreset(preset)
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = BallisticIcons.Adjust,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = presetName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.shot_timer_default_caliber_format, caliberName),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = {
                                                onSelectGunTypePreset(preset)
                                                onDismiss()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        // Quick Custom Ad-Hoc Form with Standard App Pickers
                        val currentPlatformName = selectedGunType.displayName
                        val currentCaliberName = selectedCaliber.displayName

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shot_timer_custom_instructions),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Firearm Platform Picker Field
                            BallisticSpecPickerField(
                                label = stringResource(R.string.label_gun),
                                selectedValueText = currentPlatformName,
                                options = GunTypes,
                                selectedItem = selectedGunType,
                                optionLabel = { it.displayName },
                                onOptionSelected = {
                                    selectedGunType = it
                                    selectedCaliber = it.defaultCaliber
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Caliber / Cartridge Picker Field
                            BallisticSpecPickerField(
                                label = stringResource(R.string.label_caliber),
                                selectedValueText = currentCaliberName,
                                options = CaliberPresets,
                                selectedItem = selectedCaliber,
                                optionLabel = { it.displayName },
                                onOptionSelected = {
                                    selectedCaliber = it
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Custom Nickname / Name (Optional)
                            BallisticSpecTextField(
                                value = customRifleInput,
                                onValueChange = { customRifleInput = it },
                                label = stringResource(R.string.shot_timer_custom_notes_label),
                                placeholder = currentPlatformName,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = {
                                    val finalName = customRifleInput.trim().ifBlank { currentPlatformName }
                                    onSetCustomRifle(finalName, currentCaliberName)
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(imageVector = BallisticIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.shot_timer_use_for_drill))
                            }
                        }
                    }
                    2 -> {
                        // Saved Profiles List
                        if (availableProfiles.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.shot_timer_no_profiles),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                if (onNavigateToFavorites != null) {
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onNavigateToFavorites()
                                        }
                                    ) {
                                        Icon(imageVector = BallisticIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.shot_timer_create_profile))
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 340.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    items = availableProfiles,
                                    key = { it.id },
                                    contentType = { "saved_profile_item" }
                                ) { profile ->
                                    val isSelected = currentRifleName == profile.title
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectProfile(profile)
                                                onDismiss()
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!profile.imageUri.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = profile.imageUri,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                )
                                            } else {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = BallisticIcons.Star,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(12.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = profile.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${profile.caliberName} • ${profile.bulletGrain} gr",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }

                                            RadioButton(
                                                selected = isSelected,
                                                onClick = {
                                                    onSelectProfile(profile)
                                                    onDismiss()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (currentRifleName != null) {
                TextButton(
                    onClick = {
                        onClearSelection()
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.shot_timer_clear_selection))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.shot_timer_close))
            }
        }
    )
}

