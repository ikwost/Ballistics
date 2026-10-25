package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.modifier.pulseBeacon
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

/**
 * Universal Empty State Screen Placeholder.
 * Unifies empty list, empty gallery, and empty canvas placeholder views across all feature modules.
 */
@Composable
fun BallisticSpecEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = BallisticIcons.Star,
    primaryActionText: String? = null,
    primaryActionIcon: ImageVector? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActions: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            modifier = Modifier
                .size(88.dp)
                .pulseBeacon(isPulsing = true, minScale = 0.94f, maxScale = 1.05f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(0.85f)
        )

        if (primaryActionText != null && onPrimaryAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            BallisticSpecButton(
                onClick = onPrimaryAction,
                text = primaryActionText,
                icon = primaryActionIcon,
                variant = BallisticSpecButtonVariant.PRIMARY,
                modifier = Modifier.fillMaxWidth(0.85f)
            )
        }

        if (secondaryActions != null) {
            Spacer(modifier = Modifier.height(12.dp))
            secondaryActions()
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecEmptyStateLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticSpecEmptyState(
            title = "No Profiles Saved",
            subtitle = "Create your first shooting profile to store ballistic data and zeroing setups.",
            icon = BallisticIcons.Favorite,
            primaryActionText = "Create Profile",
            primaryActionIcon = BallisticIcons.Add,
            onPrimaryAction = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecEmptyStateDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticSpecEmptyState(
            title = "No Profiles Saved",
            subtitle = "Create your first shooting profile to store ballistic data and zeroing setups.",
            icon = BallisticIcons.Favorite,
            primaryActionText = "Create Profile",
            primaryActionIcon = BallisticIcons.Add,
            onPrimaryAction = {}
        )
    }
}
