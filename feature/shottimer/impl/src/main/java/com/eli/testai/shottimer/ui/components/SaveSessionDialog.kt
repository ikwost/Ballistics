package com.eli.testai.shottimer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTextField
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaveSessionDialog(
    shotCount: Int,
    onSave: (title: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultTitle = "Drill ($shotCount shots) - ${SimpleDateFormat("MMM dd HH:mm", Locale.getDefault()).format(Date())}"
    var title by remember { mutableStateOf(defaultTitle) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Save Shot Timer Drill",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                BallisticSpecTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Drill / Session Name",
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(12.dp))
                BallisticSpecTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes (Optional)",
                    singleLine = false,
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(title.ifBlank { defaultTitle }, notes)
                    onDismiss()
                }
            ) {
                Text("Save Drill")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
