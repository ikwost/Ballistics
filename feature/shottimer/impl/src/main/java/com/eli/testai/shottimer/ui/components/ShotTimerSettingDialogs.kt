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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.StartDelayMode
import com.eli.testai.core.model.TimerOperatingMode
import com.eli.testai.core.ui.components.picker.BallisticSpecPickerField
import com.eli.testai.core.ui.mapper.displayName
import kotlinx.collections.immutable.toImmutableList
import java.util.Locale

private val GunTypes = GunTypePreset.entries.toImmutableList()
private val CaliberPresets = CaliberPreset.entries.toImmutableList()




@Composable
fun DelayModeDialog(
    currentMode: StartDelayMode,
    onSelectMode: (StartDelayMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = listOf(
        StartDelayMode.RANDOM_1_3S to "Random (1.0s – 3.0s)",
        StartDelayMode.FIXED_2S to "Fixed 2.0s Delay",
        StartDelayMode.FIXED_3S to "Fixed 3.0s Delay",
        StartDelayMode.INSTANT_0S to "Instant (0.0s Delay)"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Start Delay Mode", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                modes.forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = mode == currentMode,
                                onClick = {
                                    onSelectMode(mode)
                                    onDismiss()
                                }
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == currentMode,
                            onClick = {
                                onSelectMode(mode)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun OperatingModeDialog(
    currentMode: TimerOperatingMode,
    onSelectMode: (TimerOperatingMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = listOf(
        TimerOperatingMode.LIVE_FIRE to "Live Fire (Acoustic Shockwave)",
        TimerOperatingMode.DRY_FIRE to "Dry Fire (Striker / Hammer Click)"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Operating Mode", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                modes.forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = mode == currentMode,
                                onClick = {
                                    onSelectMode(mode)
                                    onDismiss()
                                }
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == currentMode,
                            onClick = {
                                onSelectMode(mode)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun RangeEnvDialog(
    currentEnv: RangeEnvironment,
    onSelectEnv: (RangeEnvironment) -> Unit,
    onDismiss: () -> Unit
) {
    val environments = listOf(
        RangeEnvironment.OUTDOOR_FAST to "Outdoor Fast (80ms lockout, fast recovery)",
        RangeEnvironment.INDOOR_REVERB to "Indoor Reverb (160ms lockout, high echo damping)",
        RangeEnvironment.SUPPRESSED_22LR to "Suppressed / .22 LR (Low threshold, high gain)"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Shooting Range Environment", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                environments.forEach { (env, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = env == currentEnv,
                                onClick = {
                                    onSelectEnv(env)
                                    onDismiss()
                                }
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = env == currentEnv,
                            onClick = {
                                onSelectEnv(env)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SensitivityDialog(
    currentThreshold: Float,
    onSelectThreshold: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var threshold by remember { mutableFloatStateOf(currentThreshold) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Mic Sensitivity Threshold", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = String.format(Locale.US, "Threshold: %.2f", threshold),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Higher value rejects distant gunfire; lower value detects suppressed rounds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Slider(
                    value = threshold,
                    onValueChange = { threshold = it },
                    valueRange = 0.20f..0.99f,
                    steps = 15
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSelectThreshold(threshold)
                onDismiss()
            }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun LockoutDialog(
    currentLockoutMs: Int,
    onSelectLockout: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val lockouts = listOf(50, 80, 100, 120, 150, 200)
    var selectedLockout by remember { mutableIntStateOf(currentLockoutMs) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Echo Lockout Window", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Minimum duration between consecutive shots to prevent reverberation double-triggers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                lockouts.forEach { ms ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = ms == selectedLockout,
                                onClick = { selectedLockout = ms }
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = ms == selectedLockout,
                            onClick = { selectedLockout = ms }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "${ms} ms", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSelectLockout(selectedLockout)
                onDismiss()
            }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ParTimeDialog(
    currentParTimeMillis: Long?,
    onSelectParTime: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var textValue by remember {
        mutableStateOf(if (currentParTimeMillis != null) String.format(Locale.US, "%.2f", currentParTimeMillis / 1000.0) else "")
    }

    val presets = listOf(1.5, 2.0, 2.5, 3.0, 4.0, 5.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Par Time Target", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Set drill target time in seconds. When time expires, a stop beep sounds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                BallisticSpecTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    label = "Par Time (seconds)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Quick Presets:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    textValue = String.format(Locale.US, "%.1f", preset)
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${preset}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleaned = textValue.replace(',', '.').trim()
                val parsed = cleaned.toDoubleOrNull()
                val parMs = if (parsed != null && parsed > 0.0) (parsed * 1000).toLong() else null
                onSelectParTime(parMs)
                onDismiss()
            }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onSelectParTime(null)
                onDismiss()
            }) {
                Text("Disable Par")
            }
        }
    )
}

@Composable
fun ProfileSelectionDialog(

    availableProfiles: List<ShootingProfile>,
    currentRifleName: String?,
    onSelectGunTypePreset: (GunTypePreset) -> Unit,
    onSetCustomRifle: (name: String, caliber: String) -> Unit,
    onSelectProfile: (ShootingProfile) -> Unit,
    onClearSelection: () -> Unit,
    onNavigateToFavorites: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedGunType by remember { mutableStateOf(GunTypePreset.AR15) }
    var selectedCaliber by remember { mutableStateOf(CaliberPreset.CAL_223_REM) }
    var customRifleInput by remember { mutableStateOf("") }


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
                Text(text = "Choose Firearm / Rifle", fontWeight = FontWeight.Bold)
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
                        text = { Text("Presets", style = MaterialTheme.typography.labelMedium) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Custom", style = MaterialTheme.typography.labelMedium) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Profiles (${availableProfiles.size})", style = MaterialTheme.typography.labelMedium) }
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
                            items(GunTypePreset.entries) { preset ->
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
                                                text = "Default: $caliberName",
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
                                text = "Select firearm platform and caliber with pickers, or type a custom rifle name.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Firearm Platform Picker Field
                            BallisticSpecPickerField(
                                label = "Firearm Platform",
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
                                label = "Caliber / Cartridge",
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
                                label = "Custom Rifle Name / Notes (Optional)",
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
                                Text("Use for this Drill")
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
                                    text = "No saved profiles found.",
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
                                        Text("Create Profile in Favorites")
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
                                items(availableProfiles, key = { it.id }) { profile ->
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
                    Text("Clear Selection")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}


