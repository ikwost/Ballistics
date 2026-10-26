package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.ui.mapper.displayNameRes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaveSessionDialog(
    shotCount: Int,
    drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE,
    onSave: (title: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val shotCountSuffix = stringResource(R.string.shot_timer_session_shot_count_format, shotCount)
    val drillName = context.getString(drillPreset.displayNameRes)
    val defaultTitle = "$drillName $shotCountSuffix - ${SimpleDateFormat("MMM dd HH:mm", Locale.getDefault()).format(Date())}"
    var title by rememberSaveable { mutableStateOf(defaultTitle) }
    var notes by rememberSaveable { mutableStateOf("") }

    BallisticSpecDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.shot_timer_save_dialog_title),
        icon = BallisticIcons.Save,
        confirmText = stringResource(R.string.shot_timer_save),
        onConfirm = {
            onSave(title.ifBlank { defaultTitle }, notes)
            onDismiss()
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BallisticSpecTextField(
                value = title,
                onValueChange = { title = it },
                label = stringResource(R.string.shot_timer_session_name),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            BallisticSpecTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = stringResource(R.string.shot_timer_notes_optional),
                singleLine = false,
                maxLines = 3
            )
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun SaveSessionDialogLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        SaveSessionDialog(
            shotCount = 6,
            onSave = { _, _ -> },
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun SaveSessionDialogDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        SaveSessionDialog(
            shotCount = 10,
            onSave = { _, _ -> },
            onDismiss = {}
        )
    }
}

