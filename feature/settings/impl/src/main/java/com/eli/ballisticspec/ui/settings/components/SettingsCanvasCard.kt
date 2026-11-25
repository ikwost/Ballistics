package com.eli.ballisticspec.ui.settings.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSelectionRow
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSwitchRow
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalSpacing
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.DotColorPreset
import com.eli.ballisticspec.core.model.MoaDotStyle
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.ui.components.BallisticAimDotStyleIcon
import com.eli.ballisticspec.core.ui.components.BallisticCalibrationDotStyleIcon
import com.eli.ballisticspec.core.ui.components.BallisticDotColorGradientSlider
import com.eli.ballisticspec.core.ui.components.BallisticMoaDotStyleIcon
import com.eli.ballisticspec.core.ui.components.BallisticShotDotStyleIcon
import com.eli.ballisticspec.core.ui.mapper.displayNameRes
import kotlinx.collections.immutable.toImmutableList

private val CalibrationDotStyles = CalibrationDotStyle.entries.toImmutableList()
private val AimDotStyles = AimDotStyle.entries.toImmutableList()
private val ShotDotStyles = ShotDotStyle.entries.toImmutableList()
private val MoaDotStyles = MoaDotStyle.entries.toImmutableList()

@Composable
fun SettingsCanvasCard(
    settings: UserSettings,
    onSelectCalibrationDotStyle: (CalibrationDotStyle) -> Unit,
    onSelectCalibrationDotColor: (DotColorPreset) -> Unit,
    onSelectAimDotStyle: (AimDotStyle) -> Unit,
    onSelectAimDotColor: (DotColorPreset) -> Unit,
    onSelectShotDotStyle: (ShotDotStyle) -> Unit,
    onSelectShotDotColor: (DotColorPreset) -> Unit,
    onSelectMoaDotStyle: (MoaDotStyle) -> Unit,
    onSelectMoaDotColor: (DotColorPreset) -> Unit,
    onToggleShowImpactNumbers: (Boolean) -> Unit,
    onToggleHapticFeedback: (Boolean) -> Unit,
    onToggleAutoMagnifier: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    initiallyMarkersExpanded: Boolean = false
) {
    val spacing = LocalSpacing.current
    val calibrationColor = remember(settings.calibrationDotColor) { Color(settings.calibrationDotColor.hex) }
    val aimColor = remember(settings.aimDotColor) { Color(settings.aimDotColor.hex) }
    val shotColor = remember(settings.shotDotColor) { Color(settings.shotDotColor.hex) }
    val moaColor = remember(settings.moaDotColor) { Color(settings.moaDotColor.hex) }
    var isMarkersExpanded by rememberSaveable { mutableStateOf(initiallyMarkersExpanded) }

    BallisticSpecSection(
        title = stringResource(R.string.settings_category_canvas),
        icon = BallisticIcons.Style,
        modifier = modifier
    ) {
        BallisticSpecSwitchRow(
            label = stringResource(R.string.show_impact_numbers_label),
            description = stringResource(R.string.show_impact_numbers_desc),
            checked = settings.showImpactNumbersOnCanvas,
            onCheckedChange = onToggleShowImpactNumbers
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        BallisticSpecSwitchRow(
            label = stringResource(R.string.haptic_feedback_label),
            description = stringResource(R.string.haptic_feedback_desc),
            checked = settings.hapticFeedbackEnabled,
            onCheckedChange = onToggleHapticFeedback
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        BallisticSpecSwitchRow(
            label = stringResource(R.string.auto_magnifier_label),
            description = stringResource(R.string.auto_magnifier_desc),
            checked = settings.autoMagnifierEnabled,
            onCheckedChange = onToggleAutoMagnifier
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Expandable Marker Styles & Colors sub-group
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(
                        if (isMarkersExpanded) R.string.cd_collapse_section else R.string.cd_expand_section
                    ),
                    onClick = { isMarkersExpanded = !isMarkersExpanded }
                )
                .heightIn(min = 56.dp)
                .padding(horizontal = spacing.extraSmall, vertical = spacing.small)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
            ) {
                Text(
                    text = stringResource(R.string.settings_canvas_markers_label),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_canvas_markers_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
            ) {
                listOf(calibrationColor, aimColor, shotColor, moaColor).forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                }
            }
            Icon(
                imageVector = if (isMarkersExpanded) BallisticIcons.ExpandUp else BallisticIcons.ExpandDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = isMarkersExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.medium)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                MarkerStyleAndColorGroup(
                    styleTitle = stringResource(R.string.calibration_dot_style_title),
                    colorTitle = stringResource(R.string.calibration_dot_color_title),
                    options = CalibrationDotStyles,
                    selectedOption = settings.calibrationDotStyle,
                    onOptionSelected = onSelectCalibrationDotStyle,
                    optionTitle = { stringResource(it.displayNameRes) },
                    renderIcon = { style -> BallisticCalibrationDotStyleIcon(style = style, color = calibrationColor) },
                    selectedColor = settings.calibrationDotColor,
                    onColorSelected = onSelectCalibrationDotColor
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                MarkerStyleAndColorGroup(
                    styleTitle = stringResource(R.string.aim_dot_style_title),
                    colorTitle = stringResource(R.string.aim_dot_color_title),
                    options = AimDotStyles,
                    selectedOption = settings.aimDotStyle,
                    onOptionSelected = onSelectAimDotStyle,
                    optionTitle = { stringResource(it.displayNameRes) },
                    renderIcon = { style -> BallisticAimDotStyleIcon(style = style, color = aimColor) },
                    selectedColor = settings.aimDotColor,
                    onColorSelected = onSelectAimDotColor
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                MarkerStyleAndColorGroup(
                    styleTitle = stringResource(R.string.shot_dot_style_title),
                    colorTitle = stringResource(R.string.shot_dot_color_title),
                    options = ShotDotStyles,
                    selectedOption = settings.shotDotStyle,
                    onOptionSelected = onSelectShotDotStyle,
                    optionTitle = { stringResource(it.displayNameRes) },
                    renderIcon = { style -> BallisticShotDotStyleIcon(style = style, color = shotColor) },
                    selectedColor = settings.shotDotColor,
                    onColorSelected = onSelectShotDotColor
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                MarkerStyleAndColorGroup(
                    styleTitle = stringResource(R.string.moa_dot_style_title),
                    colorTitle = stringResource(R.string.moa_dot_color_title),
                    options = MoaDotStyles,
                    selectedOption = settings.moaDotStyle,
                    onOptionSelected = onSelectMoaDotStyle,
                    optionTitle = { stringResource(it.displayNameRes) },
                    renderIcon = { style -> BallisticMoaDotStyleIcon(style = style, color = moaColor) },
                    selectedColor = settings.moaDotColor,
                    onColorSelected = onSelectMoaDotColor
                )
            }
        }
    }
}

@Composable
private fun <T> MarkerStyleAndColorGroup(
    styleTitle: String,
    colorTitle: String,
    options: kotlinx.collections.immutable.ImmutableList<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    optionTitle: @Composable (T) -> String,
    renderIcon: @Composable (T) -> Unit,
    selectedColor: DotColorPreset,
    onColorSelected: (DotColorPreset) -> Unit
) {
    val spacing = LocalSpacing.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.medium)
    ) {
        BallisticSpecSelectionRow(
            title = styleTitle,
            options = options,
            selectedOption = selectedOption,
            onOptionSelected = onOptionSelected,
            optionTitle = optionTitle,
            renderIcon = renderIcon
        )
        BallisticDotColorGradientSlider(
            title = colorTitle,
            selectedColor = selectedColor,
            onColorSelected = onColorSelected
        )
    }
}
