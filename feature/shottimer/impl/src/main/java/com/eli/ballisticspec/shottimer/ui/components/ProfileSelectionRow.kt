package com.eli.ballisticspec.shottimer.ui.components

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.UnitConverterUtil
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.util.Locale

@Composable
internal fun SavedProfilesSelectionList(
    availableProfiles: ImmutableList<ShootingProfile>,
    currentRifleName: String?,
    bulletWeightUnit: BulletWeightUnit,
    onSelectProfile: (ShootingProfile) -> Unit,
    onDismiss: () -> Unit,
    onNavigateToFavorites: (() -> Unit)?
) {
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
                BallisticSpecButton(
                    onClick = { onDismiss(); onNavigateToFavorites() },
                    text = stringResource(R.string.shot_timer_create_profile),
                    icon = BallisticIcons.Add,
                    variant = BallisticSpecButtonVariant.PRIMARY
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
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
                    modifier = Modifier.fillMaxWidth().clickable { onSelectProfile(profile); onDismiss() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!profile.imageUri.isNullOrBlank()) {
                            AsyncImage(
                                model = profile.imageUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(imageVector = BallisticIcons.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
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
                                text = stringResource(R.string.shot_timer_profile_mass_format, profile.caliberName, profileMassReadout(profile.bulletGrain, bulletWeightUnit)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }

                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelectProfile(profile); onDismiss() }
                        )
                    }
                }
            }
        }
    }
}

/** Invalid legacy strings stay visible in their stored unit rather than becoming a valid mass. */
private fun profileMassReadout(grains: String, unit: BulletWeightUnit): String {
    val parsed = grains.toFloatOrNull()?.takeIf { it.isFinite() && it in 1f..1000f }
    return if (unit == BulletWeightUnit.GRAMS && parsed != null) {
        String.format(Locale.US, "%.2f %s", UnitConverterUtil.grainsToGrams(parsed), unit.symbol)
    } else {
        "$grains ${BulletWeightUnit.GRAINS.symbol}"
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun ProfileSelectionDialogLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        ProfileSelectionDialog(
            availableProfiles = persistentListOf<ShootingProfile>(), currentRifleName = "AR-15 / M4",
            onSelectGunTypePreset = {}, onSetCustomRifle = { _, _ -> },
            onSelectProfile = {}, onClearSelection = {}, onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun ProfileSelectionDialogDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ProfileSelectionDialog(
            availableProfiles = persistentListOf<ShootingProfile>(), currentRifleName = null,
            onSelectGunTypePreset = {}, onSetCustomRifle = { _, _ -> },
            onSelectProfile = {}, onClearSelection = {}, onDismiss = {}
        )
    }
}
