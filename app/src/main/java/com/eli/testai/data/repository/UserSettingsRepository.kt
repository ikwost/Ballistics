package com.eli.testai.data.repository

import com.eli.testai.domain.model.AimDotStyle
import com.eli.testai.domain.model.AppLanguage
import com.eli.testai.domain.model.CalibrationDotStyle
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.ImpactMarkerColor
import com.eli.testai.domain.model.ImpactMarkerStyle
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.MeasurementUnitSystem
import com.eli.testai.domain.model.ShotDotStyle
import com.eli.testai.domain.model.ThemeMode
import com.eli.testai.domain.model.TopBarAction
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.UserSettings
import kotlinx.coroutines.flow.StateFlow

interface UserSettingsRepository {
    val userSettings: StateFlow<UserSettings>
    suspend fun updateThemeMode(themeMode: ThemeMode)
    suspend fun updateLanguage(language: AppLanguage)
    suspend fun updateUnitSystem(unitSystem: MeasurementUnitSystem)
    suspend fun updateScaleUnit(scaleUnit: MeasurementUnit)
    suspend fun updateDistanceUnit(distanceUnit: DistanceUnit)
    suspend fun updateTurretIncrement(turretIncrement: TurretIncrement)
    suspend fun updateHideInlineMetricButtons(hide: Boolean)
    suspend fun updateVisibleTopBarActions(actions: List<TopBarAction>)
    suspend fun updateCalibrationDotStyle(style: CalibrationDotStyle)
    suspend fun updateCalibrationDotColor(color: com.eli.testai.domain.model.DotColorPreset)
    suspend fun updateAimDotStyle(style: AimDotStyle)
    suspend fun updateAimDotColor(color: com.eli.testai.domain.model.DotColorPreset)
    suspend fun updateShotDotStyle(style: ShotDotStyle)
    suspend fun updateShotDotColor(color: com.eli.testai.domain.model.DotColorPreset)
    suspend fun updateMoaDotStyle(style: com.eli.testai.domain.model.MoaDotStyle)
    suspend fun updateMoaDotColor(color: com.eli.testai.domain.model.DotColorPreset)
    suspend fun updateImpactMarkerStyle(style: ImpactMarkerStyle)
    suspend fun updateImpactMarkerColor(color: ImpactMarkerColor)
    suspend fun updateShowImpactNumbers(show: Boolean)
    suspend fun updateHapticFeedback(enabled: Boolean)
    suspend fun updateAutoMagnifier(enabled: Boolean)
    suspend fun resetToDefaults()
}
