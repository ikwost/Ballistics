package com.eli.testai.ui.settings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.common.R
import com.eli.testai.core.model.UserSettings
import com.eli.testai.core.ui.UiMessageManager
import com.eli.testai.core.ui.serializedState
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val useCases: SettingsUseCases,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    var dialogState: SettingsDialogState by savedStateHandle.serializedState(DIALOG_STATE_KEY) {
        SettingsDialogState.None
    }
        private set

    val messageManager = UiMessageManager()

    private val dialogStateFlow = MutableStateFlow(dialogState)

    private fun updateDialogState(state: SettingsDialogState) {
        dialogState = state
        dialogStateFlow.value = state
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        useCases.observeUserSettings(),
        dialogStateFlow,
        messageManager.messages
    ) { settings, dialog, messages ->
        SettingsUiState.Success(
            userSettings = settings,
            dialogState = dialog,
            userMessages = messages.toImmutableList()
        ) as SettingsUiState
    }
    .onStart { /* Declarative stream initialization */ }
    .catch { messageManager.showMessage(R.string.err_settings_load_failed) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState.Loading
    )

    fun onAction(action: SettingsUiAction) {
        when (action) {
            SettingsUiAction.ShowResetConfirmation -> updateDialogState(SettingsDialogState.ResetConfirmation)
            SettingsUiAction.DismissResetConfirmation -> updateDialogState(SettingsDialogState.None)
            SettingsUiAction.ShowTopBarCustomization -> updateDialogState(SettingsDialogState.TopBarCustomization)
            SettingsUiAction.DismissTopBarCustomization -> updateDialogState(SettingsDialogState.None)
            SettingsUiAction.ShowLanguagePicker -> updateDialogState(SettingsDialogState.LanguagePicker)
            SettingsUiAction.DismissLanguagePicker -> updateDialogState(SettingsDialogState.None)
            is SettingsUiAction.MessageConsumed -> messageManager.onMessageConsumed(action.messageId)
            is SettingsUiAction.SelectThemeMode -> updateSettings { it.copy(themeMode = action.themeMode) }
            is SettingsUiAction.SelectLanguage -> {
                updateSettings { it.copy(language = action.language) }
                updateDialogState(SettingsDialogState.None)
            }
            is SettingsUiAction.SelectUnitSystem -> {
                viewModelScope.launch {
                    try {
                        useCases.applyUnitSystemPreset(action.unitSystem)
                    } catch (_: Exception) {
                        messageManager.showMessage(R.string.err_settings_save_failed)
                    }
                }
            }
            is SettingsUiAction.SelectScaleUnit -> {
                viewModelScope.launch {
                    try {
                        useCases.changeTargetMeasurementUnit(action.scaleUnit)
                    } catch (_: Exception) {
                        messageManager.showMessage(R.string.err_settings_save_failed)
                    }
                }
            }
            is SettingsUiAction.SelectDistanceUnit -> {
                viewModelScope.launch {
                    try {
                        useCases.changeTargetDistanceUnit(action.distanceUnit)
                    } catch (_: Exception) {
                        messageManager.showMessage(R.string.err_settings_save_failed)
                    }
                }
            }
            is SettingsUiAction.SelectTurretIncrement -> {
                viewModelScope.launch {
                    try {
                        useCases.changeTargetTurretIncrement(action.turretIncrement)
                    } catch (_: Exception) {
                        messageManager.showMessage(R.string.err_settings_save_failed)
                    }
                }
            }
            is SettingsUiAction.SelectVelocityUnit -> {
                viewModelScope.launch {
                    try {
                        useCases.changeTargetVelocityUnit(action.velocityUnit)
                    } catch (_: Exception) {
                        messageManager.showMessage(R.string.err_settings_save_failed)
                    }
                }
            }
            is SettingsUiAction.ToggleHideInlineMetricButtons -> updateSettings { it.copy(hideInlineMetricButtons = action.hide) }
            is SettingsUiAction.UpdateVisibleTopBarActions -> {
                updateSettings { it.copy(visibleTopBarActions = action.actions) }
                updateDialogState(SettingsDialogState.None)
            }
            is SettingsUiAction.SelectCalibrationDotStyle -> updateSettings { it.copy(calibrationDotStyle = action.style) }
            is SettingsUiAction.SelectCalibrationDotColor -> updateSettings { it.copy(calibrationDotColor = action.color) }
            is SettingsUiAction.SelectAimDotStyle -> updateSettings { it.copy(aimDotStyle = action.style) }
            is SettingsUiAction.SelectAimDotColor -> updateSettings { it.copy(aimDotColor = action.color) }
            is SettingsUiAction.SelectShotDotStyle -> updateSettings { it.copy(shotDotStyle = action.style) }
            is SettingsUiAction.SelectShotDotColor -> updateSettings { it.copy(shotDotColor = action.color) }
            is SettingsUiAction.SelectMoaDotStyle -> updateSettings { it.copy(moaDotStyle = action.style) }
            is SettingsUiAction.SelectMoaDotColor -> updateSettings { it.copy(moaDotColor = action.color) }
            is SettingsUiAction.SelectImpactMarkerStyle -> updateSettings { it.copy(impactMarkerStyle = action.style) }
            is SettingsUiAction.SelectImpactMarkerColor -> updateSettings { it.copy(impactMarkerColor = action.color) }
            is SettingsUiAction.ToggleShowImpactNumbers -> updateSettings { it.copy(showImpactNumbersOnCanvas = action.show) }
            is SettingsUiAction.ToggleHapticFeedback -> updateSettings { it.copy(hapticFeedbackEnabled = action.enabled) }
            is SettingsUiAction.ToggleAutoMagnifier -> updateSettings { it.copy(autoMagnifierEnabled = action.enabled) }
            SettingsUiAction.ConfirmResetToDefaults -> {
                viewModelScope.launch {
                    try {
                        useCases.resetUserSettings()
                        updateDialogState(SettingsDialogState.None)
                    } catch (_: Exception) {
                        messageManager.showMessage(R.string.err_settings_save_failed)
                    }
                }
            }
        }
    }

    private fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            try {
                useCases.updateUserSettings(transform)
            } catch (_: Exception) {
                messageManager.showMessage(R.string.err_settings_save_failed)
            }
        }
    }

    companion object {
        private const val DIALOG_STATE_KEY = "dialog_state"
    }
}
