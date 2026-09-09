package com.eli.ballisticspec.ui.settings.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSelectionListBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.ui.mapper.displayName
import com.eli.ballisticspec.core.ui.mapper.flagEmoji
import com.eli.ballisticspec.core.ui.mapper.matchesLanguageSearch
import com.eli.ballisticspec.core.ui.mapper.nativeName
import com.eli.ballisticspec.core.ui.mapper.searchRelevance
import kotlinx.collections.immutable.toImmutableList

private val AvailableLanguages = AppLanguage.entries.toImmutableList()

@Composable
fun LanguagePickerBottomSheet(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredLanguages = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            AvailableLanguages
        } else {
            AvailableLanguages
                .filter { it.matchesLanguageSearch(searchQuery) }
                .sortedByDescending { it.searchRelevance(searchQuery) }
                .toImmutableList()
        }
    }

    BallisticSpecSelectionListBottomSheet(
        title = stringResource(R.string.language_picker_sheet_title),
        subtitle = stringResource(R.string.language_picker_sheet_subtitle),
        items = filteredLanguages,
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
        headerContent = {
            BallisticSpecTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = stringResource(R.string.language_search_hint),
                leadingIcon = BallisticIcons.Search,
                showClearButton = true,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Search
                ),
                modifier = Modifier.fillMaxWidth(),
                textFieldModifier = Modifier.testTag("language_search_field")
            )
        },
        emptyContent = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.language_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        onDismiss = onDismiss
    )
}
