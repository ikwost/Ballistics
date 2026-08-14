package com.eli.testai.ui.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.domain.model.AppLanguage
import com.eli.testai.domain.model.ThemeMode
import com.eli.testai.ui.components.BallisticSegmentedControl

@Composable
fun SettingsAppearanceCard(
    themeMode: ThemeMode,
    language: AppLanguage,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsCard(
        title = stringResource(R.string.settings_category_appearance),
        icon = Icons.Default.Palette,
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.theme_mode_label),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))

        val themeOptions = listOf(
            stringResource(R.string.theme_system),
            stringResource(R.string.theme_light),
            stringResource(R.string.theme_dark)
        )
        val themeSelectedIndex = when (themeMode) {
            ThemeMode.SYSTEM -> 0
            ThemeMode.LIGHT -> 1
            ThemeMode.DARK -> 2
        }

        BallisticSegmentedControl(
            items = themeOptions,
            selectedIndex = themeSelectedIndex,
            onItemSelected = { idx ->
                val selectedMode = when (idx) {
                    0 -> ThemeMode.SYSTEM
                    1 -> ThemeMode.LIGHT
                    else -> ThemeMode.DARK
                }
                onSelectThemeMode(selectedMode)
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        ListItem(
            headlineContent = {
                Text(
                    text = stringResource(R.string.language_label),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            },
            trailingContent = {
                OutlinedButton(
                    onClick = onOpenLanguagePicker,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "${language.flagEmoji} ${language.nativeName}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onOpenLanguagePicker)
        )
    }
}
