package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalSpacing

/** One action owner; leading/trailing slots must contain display-only content. */
@Composable
fun BallisticSpecNavigationRow(
    title: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    value: String? = null,
    onClickLabel: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val spacing = LocalSpacing.current
    val contentColor = if (enabled) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier = modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(enabled = enabled, role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(horizontal = spacing.small, vertical = spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            leadingContent?.invoke()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
            ) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                if (!supportingText.isNullOrBlank()) {
                    Text(text = supportingText, style = MaterialTheme.typography.bodyMedium)
                }
                if (value != null) {
                    Text(text = value, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.align(Alignment.End))
                }
            }
            trailingContent?.invoke()
        }
    }
}
