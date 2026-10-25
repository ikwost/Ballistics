package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

@Composable
fun BallisticNotesSection(
    notes: String,
    onNotesChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    notesErrorMessage: String? = null,
    onInfoClick: (() -> Unit)? = null
) {
    val focusManager = LocalFocusManager.current

    BallisticSpecSection(
        title = stringResource(R.string.section_notes),
        icon = Icons.Default.Description,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticSpecTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = stringResource(R.string.label_notes),
            errorText = notesErrorMessage,
            singleLine = false,
            minLines = 3,
            maxLines = 5,
            showClearButton = false,
            counterText = stringResource(R.string.notes_counter_format, notes.length),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticNotesSectionLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticNotesSection(
            notes = "Range session notes for match barrel setup.",
            onNotesChange = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticNotesSectionDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticNotesSection(
            notes = "Range session notes for match barrel setup.",
            onNotesChange = {}
        )
    }
}

