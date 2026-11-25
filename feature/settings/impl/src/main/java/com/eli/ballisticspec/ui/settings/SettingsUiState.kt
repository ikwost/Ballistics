package com.eli.ballisticspec.ui.settings

import androidx.compose.runtime.Immutable
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.AltitudeUnit
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.BulletDimensionUnit
import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.DotColorPreset
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.HoldIndicatorStyle
import com.eli.ballisticspec.core.model.HoldPrecision
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.MoaDotStyle
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.TargetDesignationMode
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.WindReferenceMode
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.core.ui.UserMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Immutable
sealed interface SettingsDialogState {
    @Serializable
    @SerialName("none")
    data object None : SettingsDialogState

    @Serializable
    @SerialName("reset_confirmation")
    data object ResetConfirmation : SettingsDialogState

    @Serializable
    @SerialName("top_bar_customization")
    data object TopBarCustomization : SettingsDialogState

    @Serializable
    @SerialName("language_picker")
    data object LanguagePicker : SettingsDialogState

    @Serializable
    @SerialName("start_screen_picker")
    data object StartScreenPicker : SettingsDialogState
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

        val showStartScreenPickerDialog: Boolean
            get() = dialogState is SettingsDialogState.StartScreenPicker
    }

    @Immutable
    data class Error(val message: String) : SettingsUiState
}

sealed interface SettingsUiAction {
    data class SelectThemeMode(val themeMode: ThemeMode) : SettingsUiAction
    data class SelectNightVisionColor(val color: NightVisionColor) : SettingsUiAction
    data class SelectLanguage(val language: AppLanguage) : SettingsUiAction
    data class ToggleKeepScreenOn(val enabled: Boolean) : SettingsUiAction
    data class SelectStartScreen(val startScreen: AppStartScreen) : SettingsUiAction
    data class SelectUnitSystem(val unitSystem: MeasurementUnitSystem) : SettingsUiAction
    data class SelectScaleUnit(val scaleUnit: MeasurementUnit) : SettingsUiAction
    data class SelectDistanceUnit(val distanceUnit: DistanceUnit) : SettingsUiAction
    data class SelectTurretIncrement(val turretIncrement: TurretIncrement) : SettingsUiAction
    data class SelectVelocityUnit(val velocityUnit: VelocityUnit) : SettingsUiAction
    data class SelectBulletWeightUnit(val bulletWeightUnit: BulletWeightUnit) : SettingsUiAction
    data class SelectTemperatureUnit(val temperatureUnit: TemperatureUnit) : SettingsUiAction
    data class SelectPressureUnit(val pressureUnit: PressureUnit) : SettingsUiAction
    data class SelectAltitudeUnit(val altitudeUnit: AltitudeUnit) : SettingsUiAction
    data class SelectWindSpeedUnit(val windSpeedUnit: WindSpeedUnit) : SettingsUiAction
    data class SelectEnergyUnit(val energyUnit: EnergyUnit) : SettingsUiAction
    data class SelectBulletDimensionUnit(val bulletDimensionUnit: BulletDimensionUnit) : SettingsUiAction
    data class SelectWindReferenceMode(val windReference: WindReferenceMode) : SettingsUiAction
    data class SelectTargetDesignationMode(val targetDesignation: TargetDesignationMode) : SettingsUiAction
    data class SelectHoldIndicatorStyle(val holdIndicatorStyle: HoldIndicatorStyle) : SettingsUiAction
    data class SelectHoldPrecision(val holdPrecision: HoldPrecision) : SettingsUiAction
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
    data object ShowStartScreenPicker : SettingsUiAction
    data object DismissStartScreenPicker : SettingsUiAction
    data class MessageConsumed(val messageId: Long) : SettingsUiAction
}


