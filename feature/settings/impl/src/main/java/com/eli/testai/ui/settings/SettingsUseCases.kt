package com.eli.testai.ui.settings

import com.eli.testai.domain.usecase.ApplyUnitSystemPresetUseCase
import com.eli.testai.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.testai.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.testai.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.testai.domain.usecase.ChangeTargetVelocityUnitUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.ResetUserSettingsUseCase
import com.eli.testai.domain.usecase.UpdateUserSettingsUseCase

/**
 * Aggregates all Use Cases required by [SettingsViewModel].
 */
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
