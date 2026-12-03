package com.eli.ballisticspec.ui.settings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.UnitSynchronizationError
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.UiMessageManager
import com.eli.ballisticspec.core.ui.serializedState
import com.eli.ballisticspec.feature.settings.presentation.AppearanceActionHandler
import com.eli.ballisticspec.feature.settings.presentation.AppearanceHandleOutcome
import com.eli.ballisticspec.ui.settings.localization.AppearanceStringResolver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@AssistedInject
class SettingsViewModel(
    private val useCases: SettingsUseCases,
    private val appearanceActionHandler: AppearanceActionHandler,
    @Assisted savedStateHandle: SavedStateHandle
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(SettingsViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): SettingsViewModel =
            create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): SettingsViewModel
    }

    internal var dialogState: SettingsDialogState by savedStateHandle.serializedState(DIALOG_STATE_KEY) {
        SettingsDialogState.None
    }
        private set

    internal val messageManager = UiMessageManager()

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
    .catch { throwable ->
        messageManager.showMessage(AppSnackbar.Settings.LoadFailed)
        emit(SettingsUiState.Error(throwable.message ?: "Failed to load settings"))
    }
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
            SettingsUiAction.ShowStartScreenPicker -> updateDialogState(SettingsDialogState.StartScreenPicker)
            SettingsUiAction.DismissStartScreenPicker -> updateDialogState(SettingsDialogState.None)
            is SettingsUiAction.MessageConsumed -> messageManager.onMessageConsumed(action.messageId)
            is SettingsUiAction.SelectThemeMode -> selectTheme(action.themeMode)
            is SettingsUiAction.SelectNightVisionColor -> updateSettings { it.copy(nightVisionColor = action.color) }
            is SettingsUiAction.SelectLanguage -> {
                updateAppearance(AppearancePreferenceChange.SelectLanguage(action.language))
                updateDialogState(SettingsDialogState.None)
            }
            is SettingsUiAction.ToggleKeepScreenOn -> updateSettings { it.copy(keepScreenOn = action.enabled) }
            is SettingsUiAction.SelectStartScreen -> {
                updateSettings { it.copy(startScreen = action.startScreen) }
                updateDialogState(SettingsDialogState.None)
            }
            is SettingsUiAction.SelectUnitSystem -> {
                synchronizeUnits { useCases.applyUnitSystemPreset(action.unitSystem) }
            }
            is SettingsUiAction.SelectScaleUnit -> {
                synchronizeUnits { useCases.changeTargetMeasurementUnit(action.scaleUnit) }
            }
            is SettingsUiAction.SelectDistanceUnit -> {
                synchronizeUnits { useCases.changeTargetDistanceUnit(action.distanceUnit) }
            }
            is SettingsUiAction.SelectTurretIncrement -> {
                synchronizeUnits { useCases.changeTargetTurretIncrement(action.turretIncrement) }
            }
            is SettingsUiAction.SelectVelocityUnit -> {
                synchronizeUnits { useCases.changeTargetVelocityUnit(action.velocityUnit) }
            }
            is SettingsUiAction.SelectBulletWeightUnit -> updateSettings { it.copy(bulletWeightUnit = action.bulletWeightUnit) }
            is SettingsUiAction.SelectTemperatureUnit -> updateSettings { it.copy(temperatureUnit = action.temperatureUnit) }
            is SettingsUiAction.SelectPressureUnit -> updateSettings { it.copy(pressureUnit = action.pressureUnit) }
            is SettingsUiAction.SelectAltitudeUnit -> updateSettings { it.copy(altitudeUnit = action.altitudeUnit) }
            is SettingsUiAction.SelectWindSpeedUnit -> updateSettings { it.copy(windSpeedUnit = action.windSpeedUnit) }
            is SettingsUiAction.SelectEnergyUnit -> updateSettings { it.copy(energyUnit = action.energyUnit) }
            is SettingsUiAction.SelectBulletDimensionUnit -> updateSettings { it.copy(bulletDimensionUnit = action.bulletDimensionUnit) }
            is SettingsUiAction.SelectWindReferenceMode -> updateSettings { it.copy(windReference = action.windReference) }
            is SettingsUiAction.SelectTargetDesignationMode -> updateSettings { it.copy(targetDesignation = action.targetDesignation) }
            is SettingsUiAction.SelectHoldIndicatorStyle -> updateSettings { it.copy(holdIndicatorStyle = action.holdIndicatorStyle) }
            is SettingsUiAction.SelectHoldPrecision -> updateSettings { it.copy(holdPrecision = action.holdPrecision) }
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
            is SettingsUiAction.ToggleShowImpactNumbers -> updateSettings { it.copy(showImpactNumbersOnCanvas = action.show) }
            is SettingsUiAction.ToggleHapticFeedback -> updateSettings { it.copy(hapticFeedbackEnabled = action.enabled) }
            is SettingsUiAction.ToggleAutoMagnifier -> updateSettings { it.copy(autoMagnifierEnabled = action.enabled) }
            SettingsUiAction.ConfirmResetToDefaults -> {
                synchronizeUnits(onSuccess = { updateDialogState(SettingsDialogState.None) }) {
                    useCases.resetUserSettings()
                }
            }
        }
    }

    private fun synchronizeUnits(
        onSuccess: () -> Unit = {},
        operation: suspend () -> Result<Unit, UnitSynchronizationError>
    ) {
        viewModelScope.launch {
            try {
                when (operation()) {
                    is Result.Success -> onSuccess()
                    is Result.Error -> messageManager.showMessage(AppSnackbar.Settings.SaveFailed)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messageManager.showMessage(AppSnackbar.Settings.SaveFailed)
            }
        }
    }

    private fun selectTheme(themeMode: ThemeMode) {
        val theme = when (themeMode) {
            ThemeMode.SYSTEM -> ThemeChoice.System
            ThemeMode.LIGHT -> ThemeChoice.Light
            ThemeMode.DARK -> ThemeChoice.Dark
            ThemeMode.NIGHT_VISION -> {
                updateSettings { it.copy(themeMode = themeMode) }
                return
            }
        }
        updateAppearance(AppearancePreferenceChange.SelectTheme(theme))
    }

    private fun updateAppearance(change: AppearancePreferenceChange) {
        viewModelScope.launch {
            val outcome = appearanceActionHandler.handle(change)
            if (outcome is AppearanceHandleOutcome.Failed) {
                messageManager.showMessage(AppearanceStringResolver.toSaveErrorSnackbar(outcome.message.key))
            }
        }
    }

    private fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            try {
                useCases.updateUserSettings(transform)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messageManager.showMessage(AppSnackbar.Settings.SaveFailed)
            }
        }
    }

    companion object {
        private const val DIALOG_STATE_KEY = "dialog_state"
    }
}
