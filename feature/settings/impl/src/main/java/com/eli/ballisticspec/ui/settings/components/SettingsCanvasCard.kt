package com.eli.ballisticspec.ui.settings.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSelectionRow
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSwitchRow
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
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
    modifier: Modifier = Modifier
) {
    val calibrationColor = remember(settings.calibrationDotColor) { Color(settings.calibrationDotColor.hex) }
    val aimColor = remember(settings.aimDotColor) { Color(settings.aimDotColor.hex) }
    val shotColor = remember(settings.shotDotColor) { Color(settings.shotDotColor.hex) }
    val moaColor = remember(settings.moaDotColor) { Color(settings.moaDotColor.hex) }

    BallisticSpecSection(
        title = stringResource(R.string.settings_category_canvas),
        icon = BallisticIcons.Style,
        modifier = modifier
    ) {
        // Calibration Dot Style Cards
        BallisticSpecSelectionRow(
            title = stringResource(R.string.calibration_dot_style_title),
            options = CalibrationDotStyles,
            selectedOption = settings.calibrationDotStyle,
            onOptionSelected = onSelectCalibrationDotStyle,
            optionTitle = { stringResource(it.displayNameRes) },
            renderIcon = { style -> BallisticCalibrationDotStyleIcon(style = style, color = calibrationColor) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Calibration Dot Color Picker
        BallisticDotColorGradientSlider(
            title = stringResource(R.string.calibration_dot_color_title),
            selectedColor = settings.calibrationDotColor,
            onColorSelected = onSelectCalibrationDotColor
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // Aim Point Style Cards
        BallisticSpecSelectionRow(
            title = stringResource(R.string.aim_dot_style_title),
            options = AimDotStyles,
            selectedOption = settings.aimDotStyle,
            onOptionSelected = onSelectAimDotStyle,
            optionTitle = { stringResource(it.displayNameRes) },
            renderIcon = { style -> BallisticAimDotStyleIcon(style = style, color = aimColor) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Aim Point Color Picker
        BallisticDotColorGradientSlider(
            title = stringResource(R.string.aim_dot_color_title),
            selectedColor = settings.aimDotColor,
            onColorSelected = onSelectAimDotColor
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // Bullet Impact Style Cards
        BallisticSpecSelectionRow(
            title = stringResource(R.string.shot_dot_style_title),
            options = ShotDotStyles,
            selectedOption = settings.shotDotStyle,
            onOptionSelected = onSelectShotDotStyle,
            optionTitle = { stringResource(it.displayNameRes) },
            renderIcon = { style -> BallisticShotDotStyleIcon(style = style, color = shotColor) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Bullet Impact Color Picker
        BallisticDotColorGradientSlider(
            title = stringResource(R.string.shot_dot_color_title),
            selectedColor = settings.shotDotColor,
            onColorSelected = onSelectShotDotColor
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // MOA Group Center Style Cards
        BallisticSpecSelectionRow(
            title = stringResource(R.string.moa_dot_style_title),
            options = MoaDotStyles,
            selectedOption = settings.moaDotStyle,
            onOptionSelected = onSelectMoaDotStyle,
            optionTitle = { stringResource(it.displayNameRes) },
            renderIcon = { style -> BallisticMoaDotStyleIcon(style = style, color = moaColor) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // MOA Group Color Picker
        BallisticDotColorGradientSlider(
            title = stringResource(R.string.moa_dot_color_title),
            selectedColor = settings.moaDotColor,
            onColorSelected = onSelectMoaDotColor
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(4.dp))

        // Canvas Interaction Toggles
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
    }
}
