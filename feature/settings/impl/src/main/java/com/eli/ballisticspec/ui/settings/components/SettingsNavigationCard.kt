package com.eli.ballisticspec.ui.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSwitchRow
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalSpacing
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.ui.mapper.icon
import com.eli.ballisticspec.core.ui.mapper.title

@Composable
fun SettingsNavigationCard(
    startScreen: AppStartScreen,
    visibleActions: List<TopBarAction>,
    hideInlineMetricButtons: Boolean,
    onOpenStartScreenPicker: () -> Unit,
    onOpenTopBarCustomization: () -> Unit,
    onToggleHideInlineMetric: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BallisticSpecSection(
        title = stringResource(R.string.settings_category_navigation),
        icon = BallisticIcons.Tune,
        modifier = modifier
    ) {
        NavigationSettingRow(
            icon = startScreen.icon,
            title = stringResource(R.string.start_screen_label),
            supportingText = stringResource(R.string.start_screen_desc),
            badgeText = startScreen.title,
            onClickLabel = stringResource(R.string.cd_select_start_screen),
            onClick = onOpenStartScreenPicker
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        NavigationSettingRow(
            icon = BallisticIcons.Tune,
            title = stringResource(R.string.customize_top_bar_label),
            supportingText = stringResource(R.string.customize_top_bar_desc),
            badgeText = stringResource(R.string.configure_count_format, visibleActions.size),
            onClickLabel = stringResource(R.string.cd_customize_top_bar),
            onClick = onOpenTopBarCustomization
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        BallisticSpecSwitchRow(
            label = stringResource(R.string.hide_inline_metric_buttons_label),
            description = stringResource(R.string.hide_inline_metric_buttons_desc),
            checked = hideInlineMetricButtons,
            onCheckedChange = onToggleHideInlineMetric
        )
    }
}

@Composable
private fun NavigationSettingRow(
    icon: ImageVector,
    title: String,
    supportingText: String,
    badgeText: String,
    onClickLabel: String,
    onClick: () -> Unit
) {
    val spacing = LocalSpacing.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.medium),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick
            )
            .heightIn(min = 56.dp)
            .padding(horizontal = spacing.extraSmall, vertical = spacing.small)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.padding(top = spacing.extraSmall)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                )
            }
        }
        Icon(
            imageVector = BallisticIcons.ArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
