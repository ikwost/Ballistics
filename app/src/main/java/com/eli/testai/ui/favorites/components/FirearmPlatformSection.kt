package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.domain.model.GunTypePreset

@Composable
fun FirearmPlatformSection(
    profileTitle: String,
    onTitleChange: (String) -> Unit,
    nameErrorMessage: String?,
    selectedGunType: GunTypePreset,
    onGunTypePickerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    FormSectionContainer(
        title = stringResource(R.string.section_profile_identity),
        icon = Icons.Default.Shield,
        modifier = modifier
    ) {
        OutlinedTextField(
            value = profileTitle,
            onValueChange = onTitleChange,
            label = { Text(stringResource(R.string.profile_name_label)) },
            modifier = Modifier.fillMaxWidth(),
            isError = nameErrorMessage != null,
            supportingText = nameErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        PickerFieldSelector(
            label = stringResource(R.string.firearm_platform_label),
            selectedValue = selectedGunType.displayName,
            onClick = onGunTypePickerClick
        )
    }
}
