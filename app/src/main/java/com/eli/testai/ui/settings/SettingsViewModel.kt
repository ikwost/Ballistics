package com.eli.testai.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.data.repository.UserSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: UserSettingsRepository
) : ViewModel() {

    private val _showResetDialog = MutableStateFlow(false)
    private val _showTopBarDialog = MutableStateFlow(false)
    private val _showLanguageDialog = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.userSettings,
        _showResetDialog,
        _showTopBarDialog,
        _showLanguageDialog
    ) { settings, showReset, showTopBar, showLang ->
        SettingsUiState(
            userSettings = settings,
            showResetConfirmationDialog = showReset,
            showTopBarCustomizationDialog = showTopBar,
            showLanguagePickerDialog = showLang
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun onAction(action: SettingsUiAction) {
        when (action) {
            SettingsUiAction.ShowResetConfirmation -> _showResetDialog.value = true
            SettingsUiAction.DismissResetConfirmation -> _showResetDialog.value = false
            SettingsUiAction.ShowTopBarCustomization -> _showTopBarDialog.value = true
            SettingsUiAction.DismissTopBarCustomization -> _showTopBarDialog.value = false
            SettingsUiAction.ShowLanguagePicker -> _showLanguageDialog.value = true
            SettingsUiAction.DismissLanguagePicker -> _showLanguageDialog.value = false

            else -> viewModelScope.launch {
                when (action) {
                    is SettingsUiAction.SelectThemeMode -> settingsRepository.updateThemeMode(action.themeMode)
                    is SettingsUiAction.SelectLanguage -> {
                        settingsRepository.updateLanguage(action.language)
                        _showLanguageDialog.value = false
                    }
                    is SettingsUiAction.SelectUnitSystem -> settingsRepository.updateUnitSystem(action.unitSystem)
                    is SettingsUiAction.SelectScaleUnit -> settingsRepository.updateScaleUnit(action.scaleUnit)
                    is SettingsUiAction.SelectDistanceUnit -> settingsRepository.updateDistanceUnit(action.distanceUnit)
                    is SettingsUiAction.SelectTurretIncrement -> settingsRepository.updateTurretIncrement(action.turretIncrement)
                    is SettingsUiAction.ToggleHideInlineMetricButtons -> settingsRepository.updateHideInlineMetricButtons(action.hide)
                    is SettingsUiAction.UpdateVisibleTopBarActions -> {
                        settingsRepository.updateVisibleTopBarActions(action.actions)
                        _showTopBarDialog.value = false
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
                        _showResetDialog.value = false
                    }
                }
            }
        }
    }
}
