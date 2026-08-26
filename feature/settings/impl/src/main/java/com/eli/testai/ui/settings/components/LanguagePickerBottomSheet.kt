package com.eli.testai.ui.settings.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSelectionListBottomSheet
import com.eli.testai.core.model.AppLanguage
import com.eli.testai.core.ui.mapper.displayName
import com.eli.testai.core.ui.mapper.flagEmoji
import com.eli.testai.core.ui.mapper.nativeName
import kotlinx.collections.immutable.toImmutableList

private val AvailableLanguages = AppLanguage.entries.toImmutableList()

@Composable
fun LanguagePickerBottomSheet(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    BallisticSpecSelectionListBottomSheet(
        title = stringResource(R.string.language_picker_sheet_title),
        subtitle = stringResource(R.string.language_picker_sheet_subtitle),
        items = AvailableLanguages,
        selectedItem = currentLanguage,
        onItemSelected = onSelectLanguage,
        itemLabel = { it.nativeName },
        itemSupportingText = { lang ->
            if (lang.nativeName != lang.displayName && lang != AppLanguage.SYSTEM) lang.displayName else ""
        },
        itemLeadingIcon = { lang ->
            Text(
                text = lang.flagEmoji,
                style = MaterialTheme.typography.titleMedium
            )
        },
        onDismiss = onDismiss
    )
}
