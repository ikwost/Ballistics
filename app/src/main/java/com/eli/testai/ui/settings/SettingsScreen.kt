package com.eli.testai.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.R
import com.eli.testai.domain.model.AimDotStyle
import com.eli.testai.domain.model.AppLanguage
import com.eli.testai.domain.model.CalibrationDotStyle
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.DotColorPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.MeasurementUnitSystem
import com.eli.testai.domain.model.ShotDotStyle
import com.eli.testai.domain.model.ThemeMode
import com.eli.testai.domain.model.TopBarAction
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.ui.components.AimDotStyleIcon
import com.eli.testai.ui.components.BallisticBottomSheet
import com.eli.testai.ui.components.BallisticSegmentedControl
import com.eli.testai.ui.components.CalibrationDotStyleIcon
import com.eli.testai.ui.components.ShotDotStyleIcon

@Composable
fun SettingsRoute(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
    onNavigateBack: () -> Unit
) {
    val settings = uiState.userSettings

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- Section 1: Appearance & Language ---
            SettingsCard(title = stringResource(R.string.settings_category_appearance), icon = Icons.Default.Palette) {
                // Theme Mode Selection (Copy: System, Light, Dark)
                Text(
                    text = stringResource(R.string.theme_mode_label),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                val themeOptions = listOf(
                    stringResource(R.string.theme_system),
                    stringResource(R.string.theme_light),
                    stringResource(R.string.theme_dark)
                )
                val themeSelectedIndex = when (settings.themeMode) {
                    ThemeMode.SYSTEM -> 0
                    ThemeMode.LIGHT -> 1
                    ThemeMode.DARK -> 2
                }

                BallisticSegmentedControl(
                    items = themeOptions,
                    selectedIndex = themeSelectedIndex,
                    onItemSelected = { idx ->
                        val selectedMode = when (idx) {
                            0 -> ThemeMode.SYSTEM
                            1 -> ThemeMode.LIGHT
                            else -> ThemeMode.DARK
                        }
                        onAction(SettingsUiAction.SelectThemeMode(selectedMode))
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Language Grid Selector Trigger
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAction(SettingsUiAction.ShowLanguagePicker) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.language_label),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedButton(
                        onClick = { onAction(SettingsUiAction.ShowLanguagePicker) },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "${settings.language.flagEmoji} ${settings.language.nativeName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // --- Section 2: Measurement Unit System ---
            SettingsCard(title = stringResource(R.string.settings_category_units), icon = Icons.Default.Straighten) {
                Text(
                    text = stringResource(R.string.unit_system_global_label),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.unit_system_global_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Segmented Toggle Button for Imperial / Metric
                val unitSystemOptions = listOf("Imperial (yd, in, MOA)", "Metric (m, cm, MIL)")
                val unitSystemSelectedIndex = if (settings.unitSystem == MeasurementUnitSystem.IMPERIAL) 0 else 1

                BallisticSegmentedControl(
                    items = unitSystemOptions,
                    selectedIndex = unitSystemSelectedIndex,
                    onItemSelected = { idx ->
                        val selectedSystem = if (idx == 0) MeasurementUnitSystem.IMPERIAL else MeasurementUnitSystem.METRIC
                        onAction(SettingsUiAction.SelectUnitSystem(selectedSystem))
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Granular Unit Overrides
                SettingRowDropdown(
                    label = stringResource(R.string.scale_unit_override_label),
                    selectedText = if (settings.scaleUnit == MeasurementUnit.INCHES) "Inches (in)" else "Centimeters (cm)",
                    options = MeasurementUnit.entries,
                    optionLabel = { if (it == MeasurementUnit.INCHES) "Inches (in)" else "Centimeters (cm)" },
                    onOptionSelected = { onAction(SettingsUiAction.SelectScaleUnit(it)) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingRowDropdown(
                    label = stringResource(R.string.distance_unit_override_label),
                    selectedText = if (settings.distanceUnit == DistanceUnit.YARDS) "Yards (yd)" else "Meters (m)",
                    options = DistanceUnit.entries,
                    optionLabel = { if (it == DistanceUnit.YARDS) "Yards (yd)" else "Meters (m)" },
                    onOptionSelected = { onAction(SettingsUiAction.SelectDistanceUnit(it)) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingRowDropdown(
                    label = stringResource(R.string.turret_unit_override_label),
                    selectedText = settings.turretIncrement.shortLabel,
                    options = TurretIncrement.entries,
                    optionLabel = { it.shortLabel },
                    onOptionSelected = { onAction(SettingsUiAction.SelectTurretIncrement(it)) }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Hide Inline Metric Buttons Switch
                SettingSwitchRow(
                    label = stringResource(R.string.hide_inline_metric_buttons_label),
                    description = stringResource(R.string.hide_inline_metric_buttons_desc),
                    checked = settings.hideInlineMetricButtons,
                    onCheckedChange = { onAction(SettingsUiAction.ToggleHideInlineMetricButtons(it)) }
                )
            }

            // --- Section 3: Top Bar Shortcuts ---
            SettingsCard(title = stringResource(R.string.settings_category_top_bar), icon = Icons.Default.Tune) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAction(SettingsUiAction.ShowTopBarCustomization) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.customize_top_bar_label),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.customize_top_bar_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = { onAction(SettingsUiAction.ShowTopBarCustomization) },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Configure (${settings.visibleTopBarActions.size})",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            // --- Section 4: Target Canvas & Visual Style ---
            SettingsCard(title = stringResource(R.string.settings_category_canvas), icon = Icons.Default.Style) {
                // Calibration Dot Style Cards
                DotStyleSelectionRow(
                    title = "Calibration Dot Style",
                    options = CalibrationDotStyle.entries,
                    selectedOption = settings.calibrationDotStyle,
                    onOptionSelected = { onAction(SettingsUiAction.SelectCalibrationDotStyle(it)) },
                    optionTitle = { it.displayName },
                    renderIcon = { style -> CalibrationDotStyleIcon(style = style, color = Color(settings.calibrationDotColor.hex)) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Calibration Dot Color Picker
                DotColorPresetPickerRow(
                    title = "Calibration Dot Color",
                    selectedColor = settings.calibrationDotColor,
                    onColorSelected = { onAction(SettingsUiAction.SelectCalibrationDotColor(it)) }
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(14.dp))

                // Aim Point Style Cards
                DotStyleSelectionRow(
                    title = "Aim Point Style (POA)",
                    options = AimDotStyle.entries,
                    selectedOption = settings.aimDotStyle,
                    onOptionSelected = { onAction(SettingsUiAction.SelectAimDotStyle(it)) },
                    optionTitle = { it.displayName },
                    renderIcon = { style -> AimDotStyleIcon(style = style, color = Color(settings.aimDotColor.hex)) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Aim Point Color Picker
                DotColorPresetPickerRow(
                    title = "Aim Point Color",
                    selectedColor = settings.aimDotColor,
                    onColorSelected = { onAction(SettingsUiAction.SelectAimDotColor(it)) }
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(14.dp))

                // Shot Impact Style Cards
                DotStyleSelectionRow(
                    title = "Shot Impact Style",
                    options = ShotDotStyle.entries,
                    selectedOption = settings.shotDotStyle,
                    onOptionSelected = { onAction(SettingsUiAction.SelectShotDotStyle(it)) },
                    optionTitle = { it.displayName },
                    renderIcon = { style -> ShotDotStyleIcon(style = style, color = Color(settings.shotDotColor.hex)) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Shot Impact Color Picker
                DotColorPresetPickerRow(
                    title = "Shot Impact Color",
                    selectedColor = settings.shotDotColor,
                    onColorSelected = { onAction(SettingsUiAction.SelectShotDotColor(it)) }
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Canvas Switches
                SettingSwitchRow(
                    label = stringResource(R.string.show_impact_numbers_label),
                    description = "Display numbered labels on impact markers",
                    checked = settings.showImpactNumbersOnCanvas,
                    onCheckedChange = { onAction(SettingsUiAction.ToggleShowImpactNumbers(it)) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingSwitchRow(
                    label = stringResource(R.string.haptic_feedback_label),
                    description = "Tactile vibration when tapping target canvas",
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = { onAction(SettingsUiAction.ToggleHapticFeedback(it)) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                SettingSwitchRow(
                    label = stringResource(R.string.auto_magnifier_label),
                    description = "Show magnified lens loupe when positioning points",
                    checked = settings.autoMagnifierEnabled,
                    onCheckedChange = { onAction(SettingsUiAction.ToggleAutoMagnifier(it)) }
                )
            }

            // --- Section 5: Export & Sharing ---
            SettingsCard(title = stringResource(R.string.settings_category_export), icon = Icons.Default.Share) {
                SettingSwitchRow(
                    label = stringResource(R.string.include_export_summary_label),
                    description = stringResource(R.string.include_export_summary_desc),
                    checked = settings.includeSummaryCardOnExport,
                    onCheckedChange = { onAction(SettingsUiAction.ToggleIncludeSummaryCardOnExport(it)) }
                )
            }

            // --- Section 6: System & Data ---
            SettingsCard(title = stringResource(R.string.settings_category_system), icon = Icons.Default.Refresh) {
                OutlinedButton(
                    onClick = { onAction(SettingsUiAction.ShowResetConfirmation) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.btn_reset_defaults),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // --- Dialogs & Bottom Sheets ---

    // Language Picker Grid List Dialog
    if (uiState.showLanguagePickerDialog) {
        AlertDialog(
            onDismissRequest = { onAction(SettingsUiAction.DismissLanguagePicker) },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "App Language",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    items(AppLanguage.entries) { lang ->
                        val isSelected = settings.language == lang
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAction(SettingsUiAction.SelectLanguage(lang)) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = lang.flagEmoji,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = lang.nativeName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        if (lang.nativeName != lang.displayName && lang != AppLanguage.SYSTEM) {
                                            Text(
                                                text = lang.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { onAction(SettingsUiAction.DismissLanguagePicker) }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Top Bar Customization Bottom Sheet with Long-Press Drag Reorder & Tap-to-Swap Mode
    if (uiState.showTopBarCustomizationDialog) {
        var currentOrderedList by remember(settings.visibleTopBarActions) {
            val allEntries = TopBarAction.entries
            val active = settings.visibleTopBarActions
            val inactive = allEntries.filter { it !in active }
            mutableStateOf(active + inactive)
        }
        var activeSet by remember(settings.visibleTopBarActions) {
            mutableStateOf(settings.visibleTopBarActions.toSet())
        }

        var selectedSwapAction by remember { mutableStateOf<TopBarAction?>(null) }
        val currentListState = rememberUpdatedState(currentOrderedList)

        var draggedIndex by remember { mutableStateOf<Int?>(null) }
        var dragOffsetY by remember { mutableStateOf(0f) }
        val itemHeightPx = with(LocalDensity.current) { 56.dp.toPx() }

        BallisticBottomSheet(
            onDismissRequest = { onAction(SettingsUiAction.DismissTopBarCustomization) },
            title = stringResource(R.string.customize_top_bar_dialog_title),
            trailingAction = {
                IconButton(onClick = { onAction(SettingsUiAction.DismissTopBarCustomization) }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cancel)
                    )
                }
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Press & hold handle (≡) to drag, tap ▲▼ arrows, or tap items to swap order.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (selectedSwapAction != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tap another item to swap position with '${selectedSwapAction?.title}'",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            TextButton(onClick = { selectedSwapAction = null }) {
                                Text("Cancel", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        currentOrderedList.forEachIndexed { index, action ->
                            val isActive = action in activeSet
                            val isBeingDragged = draggedIndex == index
                            val isSelectedForSwap = selectedSwapAction == action
                            val offsetY = if (isBeingDragged) dragOffsetY else 0f
                            val zIndex = if (isBeingDragged) 10f else 0f
                            val shadow = if (isBeingDragged) 8.dp else 0.dp

                            val actionIcon = when (action) {
                                TopBarAction.PHOTO_DROPDOWN -> Icons.Default.PhotoCamera
                                TopBarAction.BALLISTIC_TABLE -> Icons.Default.TableChart
                                TopBarAction.GRID_TOGGLE -> Icons.Default.GridOn
                                TopBarAction.GROUP_ROW_TOGGLE -> Icons.Default.Layers
                                TopBarAction.FAVORITES -> Icons.Default.Favorite
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isBeingDragged -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f)
                                    isSelectedForSwap -> MaterialTheme.colorScheme.tertiaryContainer
                                    isActive -> MaterialTheme.colorScheme.surfaceContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.5f)
                                },
                                border = BorderStroke(
                                    width = if (isBeingDragged || isSelectedForSwap) 2.dp else 1.dp,
                                    color = if (isBeingDragged) MaterialTheme.colorScheme.primary else if (isSelectedForSwap) MaterialTheme.colorScheme.tertiary else if (isActive) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                ),
                                shadowElevation = shadow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(zIndex)
                                    .graphicsLayer { translationY = offsetY }
                                    .clickable {
                                        if (selectedSwapAction != null) {
                                            if (selectedSwapAction != action) {
                                                val list = currentOrderedList.toMutableList()
                                                val idx1 = list.indexOf(selectedSwapAction)
                                                val idx2 = list.indexOf(action)
                                                if (idx1 != -1 && idx2 != -1) {
                                                    val temp = list[idx1]
                                                    list[idx1] = list[idx2]
                                                    list[idx2] = temp
                                                    currentOrderedList = list
                                                }
                                            }
                                            selectedSwapAction = null
                                        } else {
                                            selectedSwapAction = action
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = isActive,
                                            onCheckedChange = { checked ->
                                                activeSet = if (checked) activeSet + action else activeSet - action
                                            }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = actionIcon,
                                            contentDescription = null,
                                            tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = action.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            val activeIndex = currentOrderedList.filter { it in activeSet }.indexOf(action)
                                            if (isActive && activeIndex >= 0) {
                                                Text(
                                                    text = if (activeIndex < 3) "Top Bar (#${activeIndex + 1})" else "Overflow Menu (#${activeIndex + 1})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (activeIndex < 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                    }

                                    // Quick Tap Chevrons + Long Press Drag Handle
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            IconButton(
                                                onClick = {
                                                    val list = currentOrderedList.toMutableList()
                                                    val idx = list.indexOfFirst { it.id == action.id }
                                                    if (idx > 0) {
                                                        val temp = list[idx]
                                                        list[idx] = list[idx - 1]
                                                        list[idx - 1] = temp
                                                        currentOrderedList = list
                                                    }
                                                },
                                                enabled = index > 0,
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowUp,
                                                    contentDescription = "Move Up",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val list = currentOrderedList.toMutableList()
                                                    val idx = list.indexOfFirst { it.id == action.id }
                                                    if (idx >= 0 && idx < list.lastIndex) {
                                                        val temp = list[idx]
                                                        list[idx] = list[idx + 1]
                                                        list[idx + 1] = temp
                                                        currentOrderedList = list
                                                    }
                                                },
                                                enabled = index < currentOrderedList.lastIndex,
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = "Move Down",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(4.dp))

                                        // Drag Handle with detectDragGesturesAfterLongPress
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .pointerInput(Unit) {
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = {
                                                            val idx = currentListState.value.indexOfFirst { it.id == action.id }
                                                            if (idx != -1) {
                                                                draggedIndex = idx
                                                                dragOffsetY = 0f
                                                            }
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffsetY += dragAmount.y
                                                            val list = currentListState.value
                                                            val idx = list.indexOfFirst { it.id == action.id }
                                                            if (idx != -1) {
                                                                val threshold = itemHeightPx * 0.6f
                                                                if (dragOffsetY > threshold && idx < list.lastIndex) {
                                                                    val newList = list.toMutableList()
                                                                    val temp = newList[idx]
                                                                    newList[idx] = newList[idx + 1]
                                                                    newList[idx + 1] = temp
                                                                    currentOrderedList = newList
                                                                    draggedIndex = idx + 1
                                                                    dragOffsetY -= itemHeightPx
                                                                } else if (dragOffsetY < -threshold && idx > 0) {
                                                                    val newList = list.toMutableList()
                                                                    val temp = newList[idx]
                                                                    newList[idx] = newList[idx - 1]
                                                                    newList[idx - 1] = temp
                                                                    currentOrderedList = newList
                                                                    draggedIndex = idx - 1
                                                                    dragOffsetY += itemHeightPx
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            draggedIndex = null
                                                            dragOffsetY = 0f
                                                        },
                                                        onDragCancel = {
                                                            draggedIndex = null
                                                            dragOffsetY = 0f
                                                        }
                                                    )
                                                }
                                                .padding(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DragHandle,
                                                contentDescription = "Long press and drag to reorder",
                                                tint = if (isBeingDragged) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        val finalActiveOrdered = currentOrderedList.filter { it in activeSet }
                        onAction(SettingsUiAction.UpdateVisibleTopBarActions(finalActiveOrdered))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = stringResource(R.string.btn_save),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Reset Confirmation Dialog
    if (uiState.showResetConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { onAction(SettingsUiAction.DismissResetConfirmation) },
            title = {
                Text(
                    text = stringResource(R.string.reset_defaults_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.reset_defaults_dialog_msg),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { onAction(SettingsUiAction.ConfirmResetToDefaults) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(
                        text = stringResource(R.string.btn_reset_defaults),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onAction(SettingsUiAction.DismissResetConfirmation) }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun <T> SettingRowDropdown(
    label: String,
    selectedText: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        val selectedIndex = options.indexOfFirst { optionLabel(it) == selectedText }.coerceAtLeast(0)
        BallisticSegmentedControl(
            items = options.map { optionLabel(it) },
            selectedIndex = selectedIndex,
            onItemSelected = { idx -> onOptionSelected(options[idx]) },
            modifier = Modifier.width(200.dp)
        )
    }
}

@Composable
private fun <T> DotStyleSelectionRow(
    title: String,
    options: List<T>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    optionTitle: (T) -> String,
    renderIcon: @Composable (T) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.clickable { onOptionSelected(option) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        renderIcon(option)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = optionTitle(option),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DotColorPresetPickerRow(
    title: String,
    selectedColor: DotColorPreset,
    onColorSelected: (DotColorPreset) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DotColorPreset.entries.forEach { colorPreset ->
                val isSelected = selectedColor == colorPreset
                val color = Color(colorPreset.hex)

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(colorPreset) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = if (colorPreset == DotColorPreset.BRIGHT_WHITE || colorPreset == DotColorPreset.SIGNAL_YELLOW) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

