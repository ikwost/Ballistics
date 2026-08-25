package com.eli.testai.ui.settings

import androidx.compose.runtime.Immutable
import com.eli.testai.core.model.AimDotStyle
import com.eli.testai.core.model.AppLanguage
import com.eli.testai.core.model.CalibrationDotStyle
import com.eli.testai.core.model.DistanceUnit
import com.eli.testai.core.model.DotColorPreset
import com.eli.testai.core.model.ImpactMarkerColor
import com.eli.testai.core.model.ImpactMarkerStyle
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.MeasurementUnitSystem
import com.eli.testai.core.model.MoaDotStyle
import com.eli.testai.core.model.ShotDotStyle
import com.eli.testai.core.model.ThemeMode
import com.eli.testai.core.model.TopBarAction
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.core.model.UserSettings
import com.eli.testai.core.ui.UserMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

@Serializable
@Immutable
sealed interface SettingsDialogState {
    @Serializable
    data object None : SettingsDialogState
    @Serializable
    data object ResetConfirmation : SettingsDialogState
    @Serializable
    data object TopBarCustomization : SettingsDialogState
    @Serializable
    data object LanguagePicker : SettingsDialogState
}

@Immutable
sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    @Immutable
    data class Success(
        val userSettings: UserSettings = UserSettings(),
        val dialogState: SettingsDialogState = SettingsDialogState.None,
        val userMessages: ImmutableList<UserMessage> = persistentListOf()
    ) : SettingsUiState {
        val showResetConfirmationDialog: Boolean
            get() = dialogState is SettingsDialogState.ResetConfirmation

        val showTopBarCustomizationDialog: Boolean
            get() = dialogState is SettingsDialogState.TopBarCustomization

        val showLanguagePickerDialog: Boolean
            get() = dialogState is SettingsDialogState.LanguagePicker
    }

    @Immutable
    data class Error(val message: String) : SettingsUiState
}

sealed interface SettingsUiAction {
    data class SelectThemeMode(val themeMode: ThemeMode) : SettingsUiAction
    data class SelectLanguage(val language: AppLanguage) : SettingsUiAction
    data class SelectUnitSystem(val unitSystem: MeasurementUnitSystem) : SettingsUiAction
    data class SelectScaleUnit(val scaleUnit: MeasurementUnit) : SettingsUiAction
    data class SelectDistanceUnit(val distanceUnit: DistanceUnit) : SettingsUiAction
    data class SelectTurretIncrement(val turretIncrement: TurretIncrement) : SettingsUiAction
    data class SelectVelocityUnit(val velocityUnit: com.eli.testai.core.model.VelocityUnit) : SettingsUiAction
    data class ToggleHideInlineMetricButtons(val hide: Boolean) : SettingsUiAction
    data class UpdateVisibleTopBarActions(val actions: List<TopBarAction>) : SettingsUiAction
    data class SelectCalibrationDotStyle(val style: CalibrationDotStyle) : SettingsUiAction
    data class SelectCalibrationDotColor(val color: DotColorPreset) : SettingsUiAction
    data class SelectAimDotStyle(val style: AimDotStyle) : SettingsUiAction
    data class SelectAimDotColor(val color: DotColorPreset) : SettingsUiAction
    data class SelectShotDotStyle(val style: ShotDotStyle) : SettingsUiAction
    data class SelectShotDotColor(val color: DotColorPreset) : SettingsUiAction
    data class SelectMoaDotStyle(val style: MoaDotStyle) : SettingsUiAction
    data class SelectMoaDotColor(val color: DotColorPreset) : SettingsUiAction
    data class SelectImpactMarkerStyle(val style: ImpactMarkerStyle) : SettingsUiAction
    data class SelectImpactMarkerColor(val color: ImpactMarkerColor) : SettingsUiAction
    data class ToggleShowImpactNumbers(val show: Boolean) : SettingsUiAction
    data class ToggleHapticFeedback(val enabled: Boolean) : SettingsUiAction
    data class ToggleAutoMagnifier(val enabled: Boolean) : SettingsUiAction
    data object ShowResetConfirmation : SettingsUiAction
    data object DismissResetConfirmation : SettingsUiAction
    data object ConfirmResetToDefaults : SettingsUiAction
    data object ShowTopBarCustomization : SettingsUiAction
    data object DismissTopBarCustomization : SettingsUiAction
    data object ShowLanguagePicker : SettingsUiAction
    data object DismissLanguagePicker : SettingsUiAction
    data class MessageConsumed(val messageId: Long) : SettingsUiAction
}


