package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalSpacing
import com.eli.ballisticspec.core.designsystem.ui.theme.DialogShape

/**
 * Raw-draft layout shell. Parsing, confirmation, disabling a value and passive dismissal stay
 * separate caller actions. Additional fields retain their own raw strings and keyboard policies.
 */
@Composable
fun BallisticSpecInputDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    confirmText: String,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    cancelText: String,
    onCancel: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    secondaryAction: (@Composable () -> Unit)? = null,
    additionalFields: (@Composable ColumnScope.() -> Unit)? = null
) {
    BallisticSpecDialogWindow(
        onDismissRequest = onDismissRequest,
        title = title,
        modifier = modifier,
        icon = null,
        message = null,
        shape = DialogShape,
        adaptiveActions = true,
        scrollState = rememberScrollState(),
        confirmText = confirmText,
        confirmEnabled = confirmEnabled,
        onConfirm = onConfirm,
        dismissText = cancelText,
        onDismiss = onCancel
    ) {
        BallisticSpecInputDialogFields(
            value = value,
            onValueChange = onValueChange,
            label = label,
            errorText = errorText,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            secondaryAction = secondaryAction,
            additionalFields = additionalFields
        )
    }
}

/** Actual dialog field body, also rendered inline by previews without a separate window. */
@Composable
internal fun BallisticSpecInputDialogFields(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    errorText: String?,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    secondaryAction: (@Composable () -> Unit)?,
    additionalFields: (@Composable ColumnScope.() -> Unit)?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.small)
    ) {
        BallisticSpecTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            errorText = errorText,
            isNumericOnly = false,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions
        )
        additionalFields?.invoke(this)
        secondaryAction?.invoke()
    }
}
