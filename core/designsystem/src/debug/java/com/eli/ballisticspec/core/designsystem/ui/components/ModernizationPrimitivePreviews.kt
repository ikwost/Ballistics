package com.eli.ballisticspec.core.designsystem.ui.components

import android.content.res.Configuration
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticNightVisionColorScheme
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticType

/** Pairwise fixtures: all required widths, theme modes, font scales and reading directions. */
@Preview(name = "Compact light 1x", widthDp = 320, heightDp = 1000, fontScale = 1f,
    locale = "en", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Preview(name = "Compact dark German 2x", widthDp = 320, heightDp = 1200, fontScale = 2f,
    locale = "de", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "Expanded light Arabic 1.5x", widthDp = 840, heightDp = 1000, fontScale = 1.5f,
    locale = "ar", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Preview(name = "Expanded dark German 1x", widthDp = 840, heightDp = 1000, fontScale = 1f,
    locale = "de", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
private annotation class ModernizationPrimitivePreviews

@Composable
private fun PrimitivePreview(content: @Composable () -> Unit) {
    val direction = if (LocalConfiguration.current.layoutDirection == View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        BallisticPreviewEnvironment {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) { content() }
        }
    }
}

@ModernizationPrimitivePreviews
@Composable
private fun MetricBadgePresentationPreview() {
    PrimitivePreview {
        BallisticSpecMetricBadge(
            text = "-7.9999",
            unit = stringResource(R.string.unit_meters_label),
            status = stringResource(R.string.tools_wez_description),
            style = BallisticType.targetMetric
        )
        BallisticSpecMetricBadge(text = "+8.0000", style = BallisticType.hitFactorHero)
        BallisticSpecMetricBadge(text = "0.00", style = BallisticType.statMetric)
    }
}

@ModernizationPrimitivePreviews
@Composable
private fun NavigationRowPresentationPreview() {
    PrimitivePreview {
        for (enabled in listOf(true, false)) {
            BallisticSpecNavigationRow(
                title = stringResource(R.string.language_label),
                value = java.util.Locale.getDefault().getDisplayLanguage(java.util.Locale.getDefault()),
                enabled = enabled,
                onClick = {},
                onClickLabel = stringResource(R.string.cd_select_language),
                leadingContent = { Icon(BallisticIcons.Language, contentDescription = null) },
                trailingContent = { Icon(BallisticIcons.ArrowRight, contentDescription = null) }
            )
            BallisticSpecNavigationRow(
                title = stringResource(R.string.tools_wez_title),
                supportingText = stringResource(R.string.tools_wez_description),
                enabled = enabled, onClick = {},
                leadingContent = { Icon(BallisticIcons.Language, contentDescription = null) },
                trailingContent = { Icon(BallisticIcons.ArrowRight, contentDescription = null) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@ModernizationPrimitivePreviews
@Composable
private fun FabFamilyPresentationPreview() {
    PrimitivePreview {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            BallisticSpecFabSize.entries.forEach { size ->
                BallisticSpecFab(onClick = {}, icon = BallisticIcons.AddPhoto,
                    contentDescription = stringResource(R.string.add_picture), size = size)
            }
            BallisticSpecFab(onClick = {}, icon = BallisticIcons.AddPhoto,
                contentDescription = stringResource(R.string.add_picture), enabled = false)
            BallisticSpecFab(onClick = {}, icon = BallisticIcons.AddPhoto,
                contentDescription = stringResource(R.string.add_picture), loading = true)
        }
        BallisticSpecExtendedFab(onClick = {}, text = stringResource(R.string.btn_save_profile), icon = BallisticIcons.AddPhoto)
        BallisticSpecExtendedFab(onClick = {}, text = stringResource(R.string.btn_save_profile), icon = BallisticIcons.AddPhoto,
            enabled = false)
        BallisticSpecExtendedFab(onClick = {}, text = stringResource(R.string.btn_save_profile), icon = BallisticIcons.AddPhoto,
            loading = true)
    }
}

/** Renders the production dialog content inline, without claiming modal or IME behavior. */
@ModernizationPrimitivePreviews
@Composable
private fun InputDialogFieldsPresentationPreview() {
    PreviewInputShell(atEnd = false)
}

@Composable
private fun PreviewInputShell(atEnd: Boolean) {
    val direction = if (LocalConfiguration.current.layoutDirection == View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
      BallisticPreviewEnvironment {
        BallisticSpecDialogContent(
            title = stringResource(R.string.shot_timer_par_title), modifier = Modifier,
            icon = null, message = null, confirmText = stringResource(R.string.btn_apply),
            confirmEnabled = false, onConfirm = {}, dismissText = stringResource(R.string.btn_cancel),
            onDismiss = {}, shape = com.eli.ballisticspec.core.designsystem.ui.theme.DialogShape,
            adaptiveActions = true, scrollState = androidx.compose.foundation.rememberScrollState(if (atEnd) Int.MAX_VALUE else 0),
            content = {
                BallisticSpecInputDialogFields(
                    value = "1,25",
                    onValueChange = {},
                    label = stringResource(R.string.shot_timer_par_label),
                    errorText = stringResource(R.string.cd_out_of_range),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    keyboardActions = KeyboardActions.Default,
                    secondaryAction = {
                        BallisticSpecButton(onClick = {}, text = stringResource(R.string.shot_timer_disable_par),
                            variant = BallisticSpecButtonVariant.TEXT)
                    },
                    additionalFields = {
                        BallisticSpecTextField(value = "7.", onValueChange = {},
                            label = stringResource(R.string.unit_meters_label), isNumericOnly = false)
                    }
                )
            }
        )
      }
    }
}

/** Short-height shell fixture; a preview does not exercise a platform dialog window. */
@Preview(name = "Short landscape dialog 2x", widthDp = 320, heightDp = 160, fontScale = 2f,
    locale = "de", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun ShortLandscapeInputDialogPreview() {
    PreviewInputShell(atEnd = false)
}

@Preview(name = "Short landscape dialog end 2x", widthDp = 320, heightDp = 160, fontScale = 2f,
    locale = "de", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun ShortLandscapeInputDialogEndPreview() {
    PreviewInputShell(atEnd = true)
}

@ModernizationPrimitivePreviews
@Composable
private fun TypographyProfilesPresentationPreview() {
    PrimitivePreview {
        Text(text = "7", style = BallisticType.timerValue)
        Text(text = "7", style = BallisticType.timerHighVisibilityValue)
        Text(text = "7.00", style = BallisticType.timerMetric)
        Text(text = stringResource(R.string.shot_timer_par_time), style = BallisticType.timerMetricLabel)
        Text(text = stringResource(R.string.label_group_size), style = BallisticType.targetMetricLabel)
        Text(text = stringResource(R.string.label_group_size), style = BallisticType.targetStatus)
        Text(text = "7.0000", style = BallisticType.summaryTime)
    }
}

@ModernizationPrimitivePreviews
@Composable
private fun BottomSheetShellPresentationPreview() {
    PrimitivePreview {
        BallisticSpecBottomSheetContent(
            title = stringResource(R.string.label_target_distance),
            showDragHandle = true,
            onDismissRequest = {}
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.tools_wez_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BallisticSpecButton(
                    onClick = {},
                    text = stringResource(R.string.btn_apply),
                    variant = BallisticSpecButtonVariant.PRIMARY,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Preview(name = "Short landscape sheet 2x", widthDp = 320, heightDp = 240, fontScale = 2f,
    locale = "de", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun ShortLandscapeBottomSheetPreview() {
    BallisticPreviewEnvironment {
        BallisticSpecBottomSheetContent(
            title = stringResource(R.string.label_target_distance),
            showDragHandle = true,
            maxHeightRatio = 0.9f,
            onDismissRequest = {}
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.unit_meters_label),
                    style = MaterialTheme.typography.bodySmall
                )
                BallisticSpecButton(
                    onClick = {},
                    text = stringResource(R.string.btn_apply),
                    variant = BallisticSpecButtonVariant.PRIMARY
                )
            }
        }
    }
}

@ModernizationPrimitivePreviews
@Composable
private fun NightPalettePresentationPreview() {
    PrimitivePreview {
        MaterialTheme(colorScheme = BallisticNightVisionColorScheme) {
            Surface {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    BallisticSpecMetricBadge(text = "+7.0000", unit = stringResource(R.string.unit_meters_label))
                    BallisticSpecNavigationRow(title = stringResource(R.string.language_label), enabled = true, onClick = {})
                }
            }
        }
    }
}
