package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.modifier.bounceClick
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment

/**
 * Standardized navigation drawer destination item.
 */
@Composable
fun BallisticSpecDrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false
) {
    val iconColor = when {
        isDestructive -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val textColor = when {
        isDestructive -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface
    }

    val interactionSource = remember { MutableInteractionSource() }

    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
        },
        selected = selected,
        onClick = onClick,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.medium,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            unselectedContainerColor = Color.Transparent
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .bounceClick(interactionSource = interactionSource, enabled = true)
    )
}

/**
 * Standardized expandable navigation drawer group item.
 */
@Composable
fun BallisticSpecDrawerExpandableItem(
    label: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        },
        badge = {
            Icon(
                imageVector = if (isExpanded) BallisticIcons.ExpandUp else BallisticIcons.ExpandDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        },
        selected = false,
        onClick = onToggleExpand,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.medium,
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .bounceClick(interactionSource = interactionSource, enabled = true)
    )
}

@BallisticThemePreviews
@Composable
private fun BallisticSpecDrawerItem_Active_Preview() {
    BallisticPreviewEnvironment(darkTheme = false, fullScreen = false) {
        Column(modifier = Modifier.padding(16.dp)) {
            BallisticSpecDrawerItem(
                label = "Target Analysis",
                icon = BallisticIcons.Target,
                selected = true,
                onClick = {}
            )
            BallisticSpecDrawerItem(
                label = "Ballistic Table",
                icon = BallisticIcons.TableChart,
                selected = false,
                onClick = {}
            )
        }
    }
}

@BallisticThemePreviews
@Composable
private fun BallisticSpecDrawerExpandableItem_Expanded_Preview() {
    BallisticPreviewEnvironment(darkTheme = false, fullScreen = false) {
        Column(modifier = Modifier.padding(16.dp)) {
            BallisticSpecDrawerExpandableItem(
                label = "Ballistic Tools",
                icon = BallisticIcons.Tune,
                isExpanded = true,
                onToggleExpand = {}
            )
        }
    }
}
