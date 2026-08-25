package com.eli.testai.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.core.model.UserSettings
import com.eli.testai.ui.settings.components.LanguagePickerBottomSheet
import com.eli.testai.ui.settings.components.SettingsAppearanceCard
import com.eli.testai.ui.settings.components.SettingsCanvasCard
import com.eli.testai.ui.settings.components.SettingsSystemCard
import com.eli.testai.ui.settings.components.SettingsTopBarCard
import com.eli.testai.ui.settings.components.SettingsUnitsCard
import com.eli.testai.ui.settings.components.TopBarCustomizationBottomSheet
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsRoute(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        is SettingsUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        is SettingsUiState.Error -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(state.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is SettingsUiState.Success -> {
            SettingsScreen(
                uiState = state,
                onAction = viewModel::onAction,
                onNavigateBack = onNavigateBack,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState.Success,
    onAction: (SettingsUiAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.userSettings
    val snackbarHostState = remember { SnackbarHostState() }

    val context = LocalContext.current
    LaunchedEffect(uiState.userMessages) {
        if (uiState.userMessages.isNotEmpty()) {
            val message = uiState.userMessages.first()
            val text = message.message ?: message.messageResId?.let { context.getString(it, *message.formatArgs.toTypedArray()) } ?: ""
            snackbarHostState.showSnackbar(text)
            onAction(SettingsUiAction.MessageConsumed(message.id))
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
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
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surface)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Appearance & Language
            SettingsAppearanceCard(
                themeMode = settings.themeMode,
                language = settings.language,
                onSelectThemeMode = { onAction(SettingsUiAction.SelectThemeMode(it)) },
                onOpenLanguagePicker = { onAction(SettingsUiAction.ShowLanguagePicker) }
            )

            // Section 2: Measurement Unit System
            SettingsUnitsCard(
                unitSystem = settings.unitSystem,
                scaleUnit = settings.scaleUnit,
                distanceUnit = settings.distanceUnit,
                turretIncrement = settings.turretIncrement,
                velocityUnit = settings.velocityUnit,
                hideInlineMetricButtons = settings.hideInlineMetricButtons,
                onSelectUnitSystem = { onAction(SettingsUiAction.SelectUnitSystem(it)) },
                onSelectScaleUnit = { onAction(SettingsUiAction.SelectScaleUnit(it)) },
                onSelectDistanceUnit = { onAction(SettingsUiAction.SelectDistanceUnit(it)) },
                onSelectTurretIncrement = { onAction(SettingsUiAction.SelectTurretIncrement(it)) },
                onSelectVelocityUnit = { onAction(SettingsUiAction.SelectVelocityUnit(it)) },
                onToggleHideInlineMetric = { onAction(SettingsUiAction.ToggleHideInlineMetricButtons(it)) }
            )

            // Section 3: Top Bar Shortcuts
            SettingsTopBarCard(
                visibleActions = settings.visibleTopBarActions,
                onOpenCustomization = { onAction(SettingsUiAction.ShowTopBarCustomization) }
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

            Spacer(modifier = Modifier.height(24.dp))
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

    if (uiState.showTopBarCustomizationDialog) {
        TopBarCustomizationBottomSheet(
            visibleActions = settings.visibleTopBarActions,
            onSaveActions = { onAction(SettingsUiAction.UpdateVisibleTopBarActions(it)) },
            onDismiss = { onAction(SettingsUiAction.DismissTopBarCustomization) }
        )
    }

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
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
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

@Preview(name = "Settings Screen Light Mode", showBackground = true)
@Composable
private fun SettingsScreenLightPreview() {
    TestAiTheme(darkTheme = false) {
        SettingsScreen(
            uiState = SettingsUiState.Success(userSettings = UserSettings()),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview(name = "Settings Screen Dark Mode", showBackground = true)
@Composable
private fun SettingsScreenDarkPreview() {
    TestAiTheme(darkTheme = true) {
        SettingsScreen(
            uiState = SettingsUiState.Success(userSettings = UserSettings()),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

