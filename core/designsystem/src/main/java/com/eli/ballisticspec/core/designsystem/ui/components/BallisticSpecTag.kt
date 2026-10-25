package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits

enum class BallisticSpecTagVariant {
    TONAL,
    OUTLINED,
    PRIMARY,
    SUCCESS,
    WARNING,
    ERROR
}

/**
 * Universal tactical badge / tag component for metadata, calibers, unit counts, and status indicators.
 */
@Composable
fun BallisticSpecTag(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    variant: BallisticSpecTagVariant = BallisticSpecTagVariant.TONAL,
    containerColorOverride: Color? = null,
    contentColorOverride: Color? = null
) {
    val containerColor = containerColorOverride ?: when (variant) {
        BallisticSpecTagVariant.TONAL -> MaterialTheme.colorScheme.surfaceContainerHigh
        BallisticSpecTagVariant.OUTLINED -> Color.Transparent
        BallisticSpecTagVariant.PRIMARY -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        BallisticSpecTagVariant.SUCCESS -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        BallisticSpecTagVariant.WARNING -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
        BallisticSpecTagVariant.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
    }

    val contentColor = contentColorOverride ?: when (variant) {
        BallisticSpecTagVariant.TONAL -> MaterialTheme.colorScheme.onSurfaceVariant
        BallisticSpecTagVariant.OUTLINED -> MaterialTheme.colorScheme.primary
        BallisticSpecTagVariant.PRIMARY -> MaterialTheme.colorScheme.primary
        BallisticSpecTagVariant.SUCCESS -> MaterialTheme.colorScheme.onPrimaryContainer
        BallisticSpecTagVariant.WARNING -> MaterialTheme.colorScheme.onTertiaryContainer
        BallisticSpecTagVariant.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }

    val border = when (variant) {
        BallisticSpecTagVariant.OUTLINED -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        BallisticSpecTagVariant.PRIMARY -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
    }

    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecTagLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BallisticSpecTag(label = ".223 Rem", icon = BallisticIcons.Shield, variant = BallisticSpecTagVariant.PRIMARY)
            BallisticSpecTag(label = "5 Shots", variant = BallisticSpecTagVariant.TONAL)
            BallisticSpecTag(label = "Active", variant = BallisticSpecTagVariant.OUTLINED)
        }
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecTagDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BallisticSpecTag(label = ".223 Rem", icon = BallisticIcons.Shield, variant = BallisticSpecTagVariant.PRIMARY)
            BallisticSpecTag(label = "5 Shots", variant = BallisticSpecTagVariant.TONAL)
            BallisticSpecTag(label = "Active", variant = BallisticSpecTagVariant.OUTLINED)
        }
    }
}
