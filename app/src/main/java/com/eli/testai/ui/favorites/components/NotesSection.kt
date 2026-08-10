package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.eli.testai.R

@Composable
fun NotesSection(
    notes: String,
    onNotesChange: (String) -> Unit,
    notesErrorMessage: String? = null,
    onInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    FormSectionContainer(
        title = stringResource(R.string.section_notes),
        icon = Icons.Default.Description,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = { Text(stringResource(R.string.label_notes)) },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            isError = notesErrorMessage != null || notes.length > 300,
            supportingText = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    notesErrorMessage?.let { msg ->
                        Text(text = msg, color = MaterialTheme.colorScheme.error)
                    } ?: Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${notes.length}/300",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (notes.length >= 300 || notesErrorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
    }
}
