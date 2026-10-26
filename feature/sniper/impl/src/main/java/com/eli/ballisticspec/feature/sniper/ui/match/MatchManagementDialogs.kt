package com.eli.ballisticspec.feature.sniper.ui.match

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.util.UnitConverterUtil

@Composable
internal fun CreateSectorDialog(
    onConfirm: (name: String) -> Unit,
    onDismiss: () -> Unit
) {
    var matchName by remember { mutableStateOf("") }
    var touched by remember { mutableStateOf(false) }
    val isBlank = matchName.isBlank()
    val errorText = if (touched && isBlank) stringResource(R.string.match_name_empty_error) else null

    BallisticSpecDialog(
        title = stringResource(R.string.match_create_match_title),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.match_create_button),
        confirmEnabled = !isBlank,
        onConfirm = { if (!isBlank) onConfirm(matchName.trim()) else touched = true },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BallisticSpecTextField(
                value = matchName,
                onValueChange = {
                    matchName = it
                    touched = true
                },
                errorText = errorText,
                label = stringResource(R.string.match_name_label),
                placeholder = stringResource(R.string.match_name_placeholder),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun CreateStageDialog(
    sectorId: String,
    suggestedStageName: String = "",
    onConfirm: (sectorId: String, name: String, timeLimitSeconds: Int, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var stageName by remember { mutableStateOf(suggestedStageName) }
    var timeLimitText by remember { mutableStateOf("90") }
    var description by remember { mutableStateOf("") }
    var touched by remember { mutableStateOf(false) }

    val isStageNameValid = stageName.isNotBlank()
    val stageNameError = if (touched && !isStageNameValid) stringResource(R.string.match_stage_name_empty_error) else null

    val timeLimit = timeLimitText.toIntOrNull()
    val timeLimitError = when {
        timeLimitText.isBlank() -> stringResource(R.string.match_time_limit_required_error)
        timeLimit == null -> stringResource(R.string.match_invalid_number_error)
        timeLimit <= 0 || timeLimit > 3600 -> stringResource(R.string.match_time_limit_range_error)
        else -> null
    }

    val isFormValid = isStageNameValid && timeLimitError == null

    BallisticSpecDialog(
        title = stringResource(R.string.match_add_stage_title),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.match_add_button),
        confirmEnabled = isFormValid,
        onConfirm = {
            if (isFormValid && timeLimit != null) onConfirm(sectorId, stageName.trim(), timeLimit, description.trim()) else touched = true
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BallisticSpecTextField(
                value = stageName,
                onValueChange = {
                    stageName = it
                    touched = true
                },
                errorText = stageNameError,
                label = stringResource(R.string.match_stage_name_label),
                placeholder = stringResource(R.string.match_stage_name_placeholder),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = timeLimitText,
                onValueChange = { timeLimitText = it },
                label = stringResource(R.string.match_time_limit_label),
                unit = "s",
                isNumericOnly = true,
                allowDecimals = false,
                errorText = timeLimitError,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = description,
                onValueChange = { description = it },
                label = stringResource(R.string.match_stage_description_label),
                placeholder = stringResource(R.string.match_stage_description_placeholder),
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun CreateTargetDialog(
    cardId: String,
    suggestedLabel: String = "Target A",
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    onConfirm: (cardId: String, label: String, dist: Float, inc: Float, az: Float, windSpd: Float?, windDir: Float?) -> Unit,
    onDismiss: () -> Unit
) = key(cardId) {
    CreateTargetDialogContent(cardId, suggestedLabel, isMetric, windSpeedUnit, onConfirm, onDismiss)
}

@Composable
private fun CreateTargetDialogContent(
    cardId: String,
    suggestedLabel: String,
    isMetric: Boolean,
    windSpeedUnit: WindSpeedUnit,
    onConfirm: (String, String, Float, Float, Float, Float?, Float?) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf(suggestedLabel) }
    var distText by remember { mutableStateOf(if (isMetric) "500" else "550") }
    var incText by remember { mutableStateOf("0") }
    var azText by remember { mutableStateOf("0") }
    val windDraft = remember { MatchWindDraft(windSpeedUnit) }
    windDraft.represent(windSpeedUnit)
    DisposableEffect(windDraft) { onDispose { windDraft.invalidate() } }
    val windSnapshot = windDraft.snapshot
    val windToken = windDraft.token()
    var touched by remember { mutableStateOf(false) }

    val distUnit = if (isMetric) "m" else "yd"

    val isLabelValid = label.isNotBlank()
    val labelError = if (touched && !isLabelValid) stringResource(R.string.match_target_empty_error) else null

    val distVal = distText.toFloatOrNull()
    val distError = when {
        distText.isBlank() -> stringResource(R.string.match_distance_required_error)
        distVal == null -> stringResource(R.string.match_invalid_number_error)
        distVal < 1f || distVal > 5000f -> stringResource(R.string.match_distance_range_format, distUnit)
        else -> null
    }

    val incVal = incText.toFloatOrNull()
    val incError = when {
        incText.isBlank() -> stringResource(R.string.match_incline_required_error)
        incVal == null -> stringResource(R.string.match_invalid_number_error)
        incVal < -89f || incVal > 89f -> stringResource(R.string.match_incline_range_error)
        else -> null
    }

    val azVal = azText.toFloatOrNull()
    val azError = when {
        azText.isBlank() -> stringResource(R.string.match_azimuth_required_error)
        azVal == null -> stringResource(R.string.match_invalid_number_error)
        azVal < 0f || azVal > 360f -> stringResource(R.string.match_azimuth_range_error)
        else -> null
    }

    val windError = if (windSnapshot.valid) null else stringResource(R.string.match_wind_range_error)

    val isFormValid = isLabelValid && distError == null && incError == null && azError == null && windError == null

    BallisticSpecDialog(
        title = stringResource(R.string.match_add_target_title),
        onDismissRequest = { windDraft.invalidate(); onDismiss() },
        confirmText = stringResource(R.string.match_add_button),
        confirmEnabled = isFormValid,
        onConfirm = {
            if (isFormValid && distVal != null && incVal != null && azVal != null) {
                val distMeters = if (isMetric) distVal else UnitConverterUtil.convertYardsToMeters(distVal)
                windDraft.confirm(windToken) { canonicalMps ->
                    onConfirm(cardId, label.trim(), distMeters, incVal, azVal, canonicalMps, null)
                }
            } else {
                touched = true
            }
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { windDraft.invalidate(); onDismiss() }
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BallisticSpecTextField(
                value = label,
                onValueChange = {
                    label = it
                    touched = true
                },
                errorText = labelError,
                label = stringResource(R.string.match_target_label),
                placeholder = stringResource(R.string.match_target_placeholder),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = distText,
                onValueChange = { distText = it },
                errorText = distError,
                label = if (isMetric) stringResource(R.string.match_distance_meters_label) else stringResource(R.string.match_distance_yards_label),
                unit = distUnit,
                isNumericOnly = true,
                allowDecimals = true,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BallisticSpecTextField(
                    value = incText,
                    onValueChange = { incText = it },
                    errorText = incError,
                    label = stringResource(R.string.match_incline_label),
                    unit = "°",
                    isNumericOnly = true,
                    allowDecimals = true,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                BallisticSpecTextField(
                    value = azText,
                    onValueChange = { azText = it },
                    errorText = azError,
                    label = stringResource(R.string.match_azimuth_label),
                    unit = "°",
                    isNumericOnly = true,
                    allowDecimals = true,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            BallisticSpecTextField(
                value = windSnapshot.rawText,
                onValueChange = { windDraft.edit(it, windToken) },
                errorText = windError,
                label = stringResource(R.string.unit_wind_speed),
                unit = windSpeedUnit.symbol,
                placeholder = stringResource(R.string.match_wind_optional_placeholder),
                isNumericOnly = true,
                allowDecimals = true,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun ExportQrDialog(
    qrBitmap: android.graphics.Bitmap,
    payload: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    BallisticSpecDialog(
        title = stringResource(R.string.match_qr_dialog_title),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.match_qr_copy_button),
        onConfirm = onCopy,
        dismissText = stringResource(R.string.shot_timer_close),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.match_qr_clipboard_label),
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.match_qr_instructions),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun ImportMatchDialog(
    onImport: (payload: String) -> Unit,
    onDismiss: () -> Unit
) {
    var payloadText by remember { mutableStateOf("") }
    val trimmed = payloadText.trim()
    val isPayloadValid = trimmed.startsWith("BSPEC1:")
    val payloadError = when {
        trimmed.isEmpty() -> null
        !isPayloadValid -> stringResource(R.string.match_import_prefix_error)
        else -> null
    }

    BallisticSpecDialog(
        title = stringResource(R.string.match_import_dialog_title),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.match_import_button),
        confirmEnabled = isPayloadValid,
        onConfirm = { if (isPayloadValid) onImport(trimmed) },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.match_import_instructions),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            BallisticSpecTextField(
                value = payloadText,
                onValueChange = { payloadText = it },
                errorText = payloadError,
                label = stringResource(R.string.match_import_code_label),
                placeholder = "BSPEC1:H4sIC...",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
