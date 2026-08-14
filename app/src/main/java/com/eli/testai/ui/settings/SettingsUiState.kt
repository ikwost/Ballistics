package com.eli.testai.ui.settings

import com.eli.testai.domain.model.AppLanguage
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.ImpactMarkerColor
import com.eli.testai.domain.model.ImpactMarkerStyle
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.MeasurementUnitSystem
import com.eli.testai.domain.model.ThemeMode
import com.eli.testai.domain.model.TopBarAction
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.UserSettings

data class SettingsUiState(
    val userSettings: UserSettings = UserSettings(),
    val showResetConfirmationDialog: Boolean = false,
    val showTopBarCustomizationDialog: Boolean = false,
    val showLanguagePickerDialog: Boolean = false
)

sealed interface SettingsUiAction {
    data class SelectThemeMode(val themeMode: ThemeMode) : SettingsUiAction
    data class SelectLanguage(val language: AppLanguage) : SettingsUiAction
    data class SelectUnitSystem(val unitSystem: MeasurementUnitSystem) : SettingsUiAction
    data class SelectScaleUnit(val scaleUnit: MeasurementUnit) : SettingsUiAction
    data class SelectDistanceUnit(val distanceUnit: DistanceUnit) : SettingsUiAction
    data class SelectTurretIncrement(val turretIncrement: TurretIncrement) : SettingsUiAction
    data class ToggleHideInlineMetricButtons(val hide: Boolean) : SettingsUiAction
    data class UpdateVisibleTopBarActions(val actions: List<TopBarAction>) : SettingsUiAction
    data class SelectCalibrationDotStyle(val style: com.eli.testai.domain.model.CalibrationDotStyle) : SettingsUiAction
    data class SelectCalibrationDotColor(val color: com.eli.testai.domain.model.DotColorPreset) : SettingsUiAction
    data class SelectAimDotStyle(val style: com.eli.testai.domain.model.AimDotStyle) : SettingsUiAction
    data class SelectAimDotColor(val color: com.eli.testai.domain.model.DotColorPreset) : SettingsUiAction
    data class SelectShotDotStyle(val style: com.eli.testai.domain.model.ShotDotStyle) : SettingsUiAction
    data class SelectShotDotColor(val color: com.eli.testai.domain.model.DotColorPreset) : SettingsUiAction
    data class SelectMoaDotStyle(val style: com.eli.testai.domain.model.MoaDotStyle) : SettingsUiAction
    data class SelectMoaDotColor(val color: com.eli.testai.domain.model.DotColorPreset) : SettingsUiAction
    data class SelectImpactMarkerStyle(val style: ImpactMarkerStyle) : SettingsUiAction
    data class SelectImpactMarkerColor(val color: ImpactMarkerColor) : SettingsUiAction
    data class ToggleShowImpactNumbers(val show: Boolean) : SettingsUiAction
    data class ToggleHapticFeedback(val enabled: Boolean) : SettingsUiAction
    data class ToggleAutoMagnifier(val enabled: Boolean) : SettingsUiAction
    object ShowResetConfirmation : SettingsUiAction
    object DismissResetConfirmation : SettingsUiAction
    object ConfirmResetToDefaults : SettingsUiAction
    object ShowTopBarCustomization : SettingsUiAction
    object DismissTopBarCustomization : SettingsUiAction
    object ShowLanguagePicker : SettingsUiAction
    object DismissLanguagePicker : SettingsUiAction
}
