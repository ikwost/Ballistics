package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.ShootingProfile

@Composable
fun ShotTimerRifleCard(
    displayRifleName: String?,
    displayCaliberName: String?,
    activeProfile: ShootingProfile?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cdRifle = stringResource(R.string.shot_timer_choose_rifle_prompt)

    BallisticSpecCard(
        onClick = onClick,
        containerColor = if (displayRifleName != null) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (displayRifleName != null) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .semantics { contentDescription = cdRifle }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (activeProfile != null) BallisticIcons.Star else BallisticIcons.Adjust,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (displayRifleName != null) {
                    Text(
                        text = stringResource(R.string.shot_timer_rifle_prefix, displayRifleName),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = if (!displayCaliberName.isNullOrBlank()) {
                        stringResource(R.string.shot_timer_tap_to_change_detail, displayCaliberName)
                    } else {
                        stringResource(R.string.shot_timer_tap_to_change)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                } else {
                    Text(
                        text = stringResource(R.string.shot_timer_choose_rifle_prompt),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Icon(
                imageVector = BallisticIcons.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Preview(name = "Light Mode - Selected Rifle", showBackground = true)
@Composable
private fun ShotTimerRifleCardSelectedLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        ShotTimerRifleCard(
            displayRifleName = "AR-15 Precision",
            displayCaliberName = "5.56 NATO",
            activeProfile = null,
            onClick = {}
        )
    }
}

@Preview(name = "Dark Mode - Unselected", showBackground = true)
@Composable
private fun ShotTimerRifleCardUnselectedDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ShotTimerRifleCard(
            displayRifleName = null,
            displayCaliberName = null,
            activeProfile = null,
            onClick = {}
        )
    }
}
