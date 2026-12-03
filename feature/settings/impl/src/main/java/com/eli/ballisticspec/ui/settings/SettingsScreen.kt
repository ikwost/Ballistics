package com.eli.ballisticspec.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSnackbarHost
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecEmptyState
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalSpacing
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.ui.ObserveUserMessages
import com.eli.ballisticspec.ui.settings.components.LanguagePickerBottomSheet
import com.eli.ballisticspec.ui.settings.components.SettingsAppearanceCard
import com.eli.ballisticspec.ui.settings.components.SettingsCanvasCard
import com.eli.ballisticspec.ui.settings.components.SettingsNavigationCard
import com.eli.ballisticspec.ui.settings.components.SettingsSystemCard
import com.eli.ballisticspec.ui.settings.components.SettingsUnitsCard
import com.eli.ballisticspec.ui.settings.components.StartScreenPickerBottomSheet
import com.eli.ballisticspec.ui.settings.components.TopBarCustomizationBottomSheet
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun SettingsRoute(
    onNavigateBack: UnitCallback,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = metroViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsStateContent(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

internal typealias UnitCallback = () -> Unit

@Composable
fun SettingsStateContent(
    uiState: SettingsUiState,
    onAction: (SettingsUiAction) -> Unit,
    onNavigateBack: UnitCallback,
    modifier: Modifier = Modifier
) {
    when (val state = uiState) {
        is SettingsUiState.Loading -> {
            BallisticBackground {
                Box(
                    modifier = modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        is SettingsUiState.Error -> {
            BallisticBackground {
                Scaffold(
                    modifier = modifier,
                    topBar = {
                        BallisticSpecTopAppBar(
                            title = stringResource(R.string.settings_title),
                            onBackClick = onNavigateBack
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        BallisticSpecEmptyState(
                            title = stringResource(R.string.err_settings_load_failed),
                            subtitle = state.message,
                            icon = BallisticIcons.Warning,
                            primaryActionText = stringResource(R.string.btn_reset_defaults),
                            onPrimaryAction = {
                                onAction(SettingsUiAction.ConfirmResetToDefaults)
                            }
                        )
                    }
                }
            }
        }
        is SettingsUiState.Success -> {
            SettingsScreen(
                uiState = state,
                onAction = onAction,
                onNavigateBack = onNavigateBack,
                modifier = modifier
            )
        }
    }
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState.Success,
    onAction: (SettingsUiAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.userSettings
    val snackbarHostState = remember { SnackbarHostState() }
    val spacing = LocalSpacing.current

    ObserveUserMessages(
        messages = uiState.userMessages,
        snackbarHostState = snackbarHostState,
        onMessageConsumed = { onAction(SettingsUiAction.MessageConsumed(it)) }
    )

    BallisticBackground {
        Scaffold(
            modifier = modifier,
            snackbarHost = { BallisticSnackbarHost(hostState = snackbarHostState) },
            topBar = {
                BallisticSpecTopAppBar(
                    title = stringResource(R.string.settings_title),
                    onBackClick = onNavigateBack
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(spacing.regular),
                    verticalArrangement = Arrangement.spacedBy(spacing.regular)
                ) {
                    // Section 1: Appearance & Display
                    SettingsAppearanceCard(
                        themeMode = settings.themeMode,
                        nightVisionColor = settings.nightVisionColor,
                        language = settings.language,
                        keepScreenOn = settings.keepScreenOn,
                        onSelectThemeMode = { onAction(SettingsUiAction.SelectThemeMode(it)) },
                        onSelectNightVisionColor = { onAction(SettingsUiAction.SelectNightVisionColor(it)) },
                        onOpenLanguagePicker = { onAction(SettingsUiAction.ShowLanguagePicker) },
                        onToggleKeepScreenOn = { onAction(SettingsUiAction.ToggleKeepScreenOn(it)) }
                    )

                    // Section 2: Startup & Navigation
                    SettingsNavigationCard(
                        startScreen = settings.startScreen,
                        visibleActions = settings.visibleTopBarActions,
                        hideInlineMetricButtons = settings.hideInlineMetricButtons,
                        onOpenStartScreenPicker = { onAction(SettingsUiAction.ShowStartScreenPicker) },
                        onOpenTopBarCustomization = { onAction(SettingsUiAction.ShowTopBarCustomization) },
                        onToggleHideInlineMetric = { onAction(SettingsUiAction.ToggleHideInlineMetricButtons(it)) }
                    )

                    // Section 3: Measurement Units & Ballistic Display
                    SettingsUnitsCard(
                        unitSystem = settings.unitSystem,
                        scaleUnit = settings.scaleUnit,
                        distanceUnit = settings.distanceUnit,
                        turretIncrement = settings.turretIncrement,
                        velocityUnit = settings.velocityUnit,
                        bulletWeightUnit = settings.bulletWeightUnit,
                        temperatureUnit = settings.temperatureUnit,
                        pressureUnit = settings.pressureUnit,
                        altitudeUnit = settings.altitudeUnit,
                        windSpeedUnit = settings.windSpeedUnit,
                        energyUnit = settings.energyUnit,
                        bulletDimensionUnit = settings.bulletDimensionUnit,
                        windReference = settings.windReference,
                        holdIndicatorStyle = settings.holdIndicatorStyle,
                        holdPrecision = settings.holdPrecision,
                        hideInlineMetricButtons = settings.hideInlineMetricButtons,
                        onSelectUnitSystem = { onAction(SettingsUiAction.SelectUnitSystem(it)) },
                        onSelectScaleUnit = { onAction(SettingsUiAction.SelectScaleUnit(it)) },
                        onSelectDistanceUnit = { onAction(SettingsUiAction.SelectDistanceUnit(it)) },
                        onSelectTurretIncrement = { onAction(SettingsUiAction.SelectTurretIncrement(it)) },
                        onSelectVelocityUnit = { onAction(SettingsUiAction.SelectVelocityUnit(it)) },
                        onSelectBulletWeightUnit = { onAction(SettingsUiAction.SelectBulletWeightUnit(it)) },
                        onSelectTemperatureUnit = { onAction(SettingsUiAction.SelectTemperatureUnit(it)) },
                        onSelectPressureUnit = { onAction(SettingsUiAction.SelectPressureUnit(it)) },
                        onSelectAltitudeUnit = { onAction(SettingsUiAction.SelectAltitudeUnit(it)) },
                        onSelectWindSpeedUnit = { onAction(SettingsUiAction.SelectWindSpeedUnit(it)) },
                        onSelectEnergyUnit = { onAction(SettingsUiAction.SelectEnergyUnit(it)) },
                        onSelectBulletDimensionUnit = { onAction(SettingsUiAction.SelectBulletDimensionUnit(it)) },
                        onSelectWindReferenceMode = { onAction(SettingsUiAction.SelectWindReferenceMode(it)) },
                        onSelectHoldIndicatorStyle = { onAction(SettingsUiAction.SelectHoldIndicatorStyle(it)) },
                        onSelectHoldPrecision = { onAction(SettingsUiAction.SelectHoldPrecision(it)) },
                        onToggleHideInlineMetric = { onAction(SettingsUiAction.ToggleHideInlineMetricButtons(it)) },
                        showHideInlineMetricToggle = false
                    )

                    // Section 4: Target Canvas & Visual Style
                    SettingsCanvasCard(
                        settings = settings,
                        onSelectCalibrationDotStyle = { onAction(SettingsUiAction.SelectCalibrationDotStyle(it)) },
                        onSelectCalibrationDotColor = { onAction(SettingsUiAction.SelectCalibrationDotColor(it)) },
                        onSelectAimDotStyle = { onAction(SettingsUiAction.SelectAimDotStyle(it)) },
                        onSelectAimDotColor = { onAction(SettingsUiAction.SelectAimDotColor(it)) },
                        onSelectShotDotStyle = { onAction(SettingsUiAction.SelectShotDotStyle(it)) },
                        onSelectShotDotColor = { onAction(SettingsUiAction.SelectShotDotColor(it)) },
                        onSelectMoaDotStyle = { onAction(SettingsUiAction.SelectMoaDotStyle(it)) },
                        onSelectMoaDotColor = { onAction(SettingsUiAction.SelectMoaDotColor(it)) },
                        onToggleShowImpactNumbers = { onAction(SettingsUiAction.ToggleShowImpactNumbers(it)) },
                        onToggleHapticFeedback = { onAction(SettingsUiAction.ToggleHapticFeedback(it)) },
                        onToggleAutoMagnifier = { onAction(SettingsUiAction.ToggleAutoMagnifier(it)) }
                    )

                    // Section 5: System & Data Reset
                    SettingsSystemCard(
                        onShowResetConfirmation = { onAction(SettingsUiAction.ShowResetConfirmation) }
                    )

                    Spacer(modifier = Modifier.height(spacing.large))
                }
            }
        }

        // Modal Bottom Sheets & Confirmation Dialogs
        if (uiState.showLanguagePickerDialog) {
            LanguagePickerBottomSheet(
                currentLanguage = settings.language,
                onSelectLanguage = { onAction(SettingsUiAction.SelectLanguage(it)) },
                onDismiss = { onAction(SettingsUiAction.DismissLanguagePicker) }
            )
        }

        if (uiState.showStartScreenPickerDialog) {
            StartScreenPickerBottomSheet(
                currentStartScreen = settings.startScreen,
                onSelectStartScreen = { onAction(SettingsUiAction.SelectStartScreen(it)) },
                onDismiss = { onAction(SettingsUiAction.DismissStartScreenPicker) }
            )
        }

        if (uiState.showTopBarCustomizationDialog) {
            TopBarCustomizationBottomSheet(
                visibleActions = settings.visibleTopBarActions,
                onSaveActions = { onAction(SettingsUiAction.UpdateVisibleTopBarActions(it)) },
                onDismiss = { onAction(SettingsUiAction.DismissTopBarCustomization) }
            )
        }

        if (uiState.showResetConfirmationDialog) {
            BallisticSpecDialog(
                onDismissRequest = { onAction(SettingsUiAction.DismissResetConfirmation) },
                title = stringResource(R.string.reset_defaults_dialog_title),
                icon = BallisticIcons.Warning,
                message = stringResource(R.string.reset_defaults_dialog_msg),
                confirmText = stringResource(R.string.btn_reset_defaults),
                onConfirm = { onAction(SettingsUiAction.ConfirmResetToDefaults) },
                dismissText = stringResource(R.string.cancel),
                onDismiss = { onAction(SettingsUiAction.DismissResetConfirmation) }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        SettingsScreen(
            uiState = SettingsUiState.Success(userSettings = UserSettings()),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        SettingsScreen(
            uiState = SettingsUiState.Success(userSettings = UserSettings()),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
