package com.eli.testai.ui.settings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.domain.repository.UserSettingsRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel (
    private val settingsRepository: UserSettingsRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val DIALOG_STATE_KEY = "dialog_state"

    val messageManager = com.eli.testai.core.ui.UiMessageManager()

    private val dialogStateFlow = savedStateHandle.getStateFlow<String?>(DIALOG_STATE_KEY, null)
        .map { jsonStr ->
            if (jsonStr != null) {
                try {
                    kotlinx.serialization.json.Json.decodeFromString<SettingsDialogState>(jsonStr)
                } catch (e: Exception) { SettingsDialogState.None }
            } else SettingsDialogState.None
        }

    private fun updateDialogState(state: SettingsDialogState) {
        savedStateHandle[DIALOG_STATE_KEY] = kotlinx.serialization.json.Json.encodeToString(state)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.userSettings,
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
    .catch { messageManager.showMessage(it.message ?: "An error occurred loading settings") }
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
            is SettingsUiAction.MessageConsumed -> {
                messageManager.onMessageConsumed(action.messageId)
            }

            else -> viewModelScope.launch {
                try {
                    when (action) {
                        is SettingsUiAction.SelectThemeMode -> settingsRepository.updateSettings { it.copy(themeMode = action.themeMode) }
                        is SettingsUiAction.SelectLanguage -> {
                            settingsRepository.updateSettings { it.copy(language = action.language) }
                            updateDialogState(SettingsDialogState.None)
                        }
                        is SettingsUiAction.SelectUnitSystem -> settingsRepository.updateSettings { it.copy(unitSystem = action.unitSystem) }
                        is SettingsUiAction.SelectScaleUnit -> settingsRepository.updateSettings { it.copy(scaleUnit = action.scaleUnit) }
                        is SettingsUiAction.SelectDistanceUnit -> settingsRepository.updateSettings { it.copy(distanceUnit = action.distanceUnit) }
                        is SettingsUiAction.SelectTurretIncrement -> settingsRepository.updateSettings { it.copy(turretIncrement = action.turretIncrement) }
                        is SettingsUiAction.ToggleHideInlineMetricButtons -> settingsRepository.updateSettings { it.copy(hideInlineMetricButtons = action.hide) }
                        is SettingsUiAction.UpdateVisibleTopBarActions -> {
                            settingsRepository.updateSettings { it.copy(visibleTopBarActions = action.actions) }
                            updateDialogState(SettingsDialogState.None)
                        }
                        is SettingsUiAction.SelectCalibrationDotStyle -> settingsRepository.updateSettings { it.copy(calibrationDotStyle = action.style) }
                        is SettingsUiAction.SelectCalibrationDotColor -> settingsRepository.updateSettings { it.copy(calibrationDotColor = action.color) }
                        is SettingsUiAction.SelectAimDotStyle -> settingsRepository.updateSettings { it.copy(aimDotStyle = action.style) }
                        is SettingsUiAction.SelectAimDotColor -> settingsRepository.updateSettings { it.copy(aimDotColor = action.color) }
                        is SettingsUiAction.SelectShotDotStyle -> settingsRepository.updateSettings { it.copy(shotDotStyle = action.style) }
                        is SettingsUiAction.SelectShotDotColor -> settingsRepository.updateSettings { it.copy(shotDotColor = action.color) }
                        is SettingsUiAction.SelectMoaDotStyle -> settingsRepository.updateSettings { it.copy(moaDotStyle = action.style) }
                        is SettingsUiAction.SelectMoaDotColor -> settingsRepository.updateSettings { it.copy(moaDotColor = action.color) }
                        is SettingsUiAction.SelectImpactMarkerStyle -> settingsRepository.updateSettings { it.copy(impactMarkerStyle = action.style) }
                        is SettingsUiAction.SelectImpactMarkerColor -> settingsRepository.updateSettings { it.copy(impactMarkerColor = action.color) }
                        is SettingsUiAction.ToggleShowImpactNumbers -> settingsRepository.updateSettings { it.copy(showImpactNumbersOnCanvas = action.show) }
                        is SettingsUiAction.ToggleHapticFeedback -> settingsRepository.updateSettings { it.copy(hapticFeedbackEnabled = action.enabled) }
                        is SettingsUiAction.ToggleAutoMagnifier -> settingsRepository.updateSettings { it.copy(autoMagnifierEnabled = action.enabled) }
                        SettingsUiAction.ConfirmResetToDefaults -> {
                            settingsRepository.resetToDefaults()
                            updateDialogState(SettingsDialogState.None)
                        }
                    }
                } catch (e: Exception) {
                    messageManager.showMessage(e.message ?: "An error occurred while saving settings")
                }
            }
        }
    }
}


