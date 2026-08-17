package com.eli.testai.ui.settings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel

import androidx.lifecycle.viewModelScope
import com.eli.testai.data.repository.UserSettingsRepository
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
class SettingsViewModel (
    private val settingsRepository: UserSettingsRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val DIALOG_STATE_KEY = "dialog_state"

    private val dialogStateFlow = savedStateHandle.getStateFlow<String?>(DIALOG_STATE_KEY, null)
        .map { jsonStr ->
            if (jsonStr != null) {
                try {
                    kotlinx.serialization.json.Json.decodeFromString<SettingsDialogState>(jsonStr)
                } catch (e: Exception) { SettingsDialogState.None }
            } else SettingsDialogState.None
        }

    private val userMessages = MutableStateFlow<List<UserMessage>>(emptyList())

    private fun showMessage(msg: String) {
        userMessages.update { it + UserMessage(id = System.currentTimeMillis(), message = msg) }
    }

    private fun updateDialogState(state: SettingsDialogState) {
        savedStateHandle[DIALOG_STATE_KEY] = kotlinx.serialization.json.Json.encodeToString(state)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.userSettings,
        dialogStateFlow,
        userMessages
    ) { settings, dialog, messages ->
        SettingsUiState.Success(
            userSettings = settings,
            dialogState = dialog,
            userMessages = messages.toImmutableList()
        ) as SettingsUiState
    }
    .onStart { /* Declarative stream initialization */ }
    .catch { showMessage(it.message ?: "An error occurred loading settings") }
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
                userMessages.update { messages ->
                    messages.filterNot { it.id == action.messageId }
                }
            }

            else -> viewModelScope.launch {
                try {
                    when (action) {
                        is SettingsUiAction.SelectThemeMode -> settingsRepository.updateThemeMode(action.themeMode)
                        is SettingsUiAction.SelectLanguage -> {
                            settingsRepository.updateLanguage(action.language)
                            updateDialogState(SettingsDialogState.None)
                        }
                        is SettingsUiAction.SelectUnitSystem -> settingsRepository.updateUnitSystem(action.unitSystem)
                        is SettingsUiAction.SelectScaleUnit -> settingsRepository.updateScaleUnit(action.scaleUnit)
                        is SettingsUiAction.SelectDistanceUnit -> settingsRepository.updateDistanceUnit(action.distanceUnit)
                        is SettingsUiAction.SelectTurretIncrement -> settingsRepository.updateTurretIncrement(action.turretIncrement)
                        is SettingsUiAction.ToggleHideInlineMetricButtons -> settingsRepository.updateHideInlineMetricButtons(action.hide)
                        is SettingsUiAction.UpdateVisibleTopBarActions -> {
                            settingsRepository.updateVisibleTopBarActions(action.actions)
                            updateDialogState(SettingsDialogState.None)
                        }
                        is SettingsUiAction.SelectCalibrationDotStyle -> settingsRepository.updateCalibrationDotStyle(action.style)
                        is SettingsUiAction.SelectCalibrationDotColor -> settingsRepository.updateCalibrationDotColor(action.color)
                        is SettingsUiAction.SelectAimDotStyle -> settingsRepository.updateAimDotStyle(action.style)
                        is SettingsUiAction.SelectAimDotColor -> settingsRepository.updateAimDotColor(action.color)
                        is SettingsUiAction.SelectShotDotStyle -> settingsRepository.updateShotDotStyle(action.style)
                        is SettingsUiAction.SelectShotDotColor -> settingsRepository.updateShotDotColor(action.color)
                        is SettingsUiAction.SelectMoaDotStyle -> settingsRepository.updateMoaDotStyle(action.style)
                        is SettingsUiAction.SelectMoaDotColor -> settingsRepository.updateMoaDotColor(action.color)
                        is SettingsUiAction.SelectImpactMarkerStyle -> settingsRepository.updateImpactMarkerStyle(action.style)
                        is SettingsUiAction.SelectImpactMarkerColor -> settingsRepository.updateImpactMarkerColor(action.color)
                        is SettingsUiAction.ToggleShowImpactNumbers -> settingsRepository.updateShowImpactNumbers(action.show)
                        is SettingsUiAction.ToggleHapticFeedback -> settingsRepository.updateHapticFeedback(action.enabled)
                        is SettingsUiAction.ToggleAutoMagnifier -> settingsRepository.updateAutoMagnifier(action.enabled)
                        SettingsUiAction.ConfirmResetToDefaults -> {
                            settingsRepository.resetToDefaults()
                            updateDialogState(SettingsDialogState.None)
                        }
                        else -> {} // Should not be reached but compiler needs it because else branch is used above
                    }
                } catch (e: Exception) {
                    showMessage(e.message ?: "An error occurred while saving settings")
                }
            }
        }
    }
}

