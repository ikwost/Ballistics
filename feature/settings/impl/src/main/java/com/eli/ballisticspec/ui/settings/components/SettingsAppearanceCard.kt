package com.eli.ballisticspec.ui.settings.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNavigationRow
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSwitchRow
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalSpacing
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.ui.components.BallisticNightVisionColorSlider
import com.eli.ballisticspec.core.ui.mapper.flagEmoji
import com.eli.ballisticspec.core.ui.mapper.nativeName
import kotlinx.collections.immutable.persistentListOf

private val ThemeModes = persistentListOf(
    ThemeMode.SYSTEM,
    ThemeMode.LIGHT,
    ThemeMode.DARK,
    ThemeMode.NIGHT_VISION
)

@Composable
fun SettingsAppearanceCard(
    themeMode: ThemeMode,
    language: AppLanguage,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    modifier: Modifier = Modifier,
    nightVisionColor: NightVisionColor = NightVisionColor.RED,
    onSelectNightVisionColor: (NightVisionColor) -> Unit = {},
    keepScreenOn: Boolean = false,
    onToggleKeepScreenOn: (Boolean) -> Unit = {}
) {
    val spacing = LocalSpacing.current

    BallisticSpecSection(
        title = stringResource(R.string.settings_category_appearance),
        icon = BallisticIcons.Palette,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            Text(
                text = stringResource(R.string.theme_mode_label),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            val themeSelectedIndex = ThemeModes.indexOf(themeMode).coerceAtLeast(0)

            BallisticSpecSegmentedControl(
                items = ThemeModes,
                selectedIndex = themeSelectedIndex,
                itemLabel = { mode ->
                    when (mode) {
                        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                        ThemeMode.DARK -> stringResource(R.string.theme_dark)
                        ThemeMode.NIGHT_VISION -> stringResource(R.string.theme_night_vision)
                    }
                },
                onItemSelected = { idx ->
                    onSelectThemeMode(ThemeModes[idx])
                },
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = themeMode == ThemeMode.NIGHT_VISION,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                BallisticNightVisionColorSlider(
                    title = stringResource(R.string.night_vision_color_title),
                    selectedColor = nightVisionColor,
                    onColorSelected = onSelectNightVisionColor,
                    modifier = Modifier.padding(top = spacing.extraSmall)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        BallisticSpecNavigationRow(
            title = stringResource(R.string.language_label),
            enabled = true,
            onClick = onOpenLanguagePicker,
            onClickLabel = stringResource(R.string.cd_select_language),
            leadingContent = {
                Icon(
                    imageVector = BallisticIcons.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            },
            trailingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "${language.flagEmoji} ${language.nativeName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 160.dp)
                                .padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                        )
                    }
                    Icon(
                        imageVector = BallisticIcons.ArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        BallisticSpecSwitchRow(
            label = stringResource(R.string.keep_screen_on_label),
            description = stringResource(R.string.keep_screen_on_desc),
            checked = keepScreenOn,
            onCheckedChange = onToggleKeepScreenOn
        )
    }
}
