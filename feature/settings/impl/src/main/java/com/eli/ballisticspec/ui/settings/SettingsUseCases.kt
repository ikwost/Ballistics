package com.eli.ballisticspec.ui.settings

import com.eli.ballisticspec.domain.usecase.ApplyUnitSystemPresetUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetVelocityUnitUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ResetUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUserSettingsUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Aggregates all Use Cases required by [SettingsViewModel].
 */
@SingleIn(AppScope::class)
@Inject
data class SettingsUseCases(
    val observeUserSettings: ObserveUserSettingsUseCase,
    val updateUserSettings: UpdateUserSettingsUseCase,
    val resetUserSettings: ResetUserSettingsUseCase,
    val changeTargetMeasurementUnit: ChangeTargetMeasurementUnitUseCase,
    val changeTargetDistanceUnit: ChangeTargetDistanceUnitUseCase,
    val changeTargetTurretIncrement: ChangeTargetTurretIncrementUseCase,
    val changeTargetVelocityUnit: ChangeTargetVelocityUnitUseCase,
    val applyUnitSystemPreset: ApplyUnitSystemPresetUseCase
)
